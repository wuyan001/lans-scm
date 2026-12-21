package com.lans.scm.hycsync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.lans.scm.hycsync.adapter.FakeCassetteHycClient;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.adapter.RealHttpHycClient;
import com.lans.scm.hycsync.boundary.HycConfigValidator;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.config.HycSyncAutoConfig;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.model.*;
import org.junit.jupiter.api.*;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

class HycWireMockContractTest {
    private static final String APP_KEY = "hyc-app-key-demo";
    private static final String APP_SECRET = "hyc-app-secret-demo";
    private static final String BOOK_ID = "BOOK-9001";
    private static final String TOKEN = "hyc-tok-recorded-20261218-v2";

    private WireMockServer wireMock;
    private ObjectMapper objectMapper;
    private HycPayloadParser parser;
    private RealHttpHycClient realClient;
    private FakeCassetteHycClient fakeClient;
    private HycConnectionSpec spec;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();

        objectMapper = new ObjectMapper();
        parser = new HycPayloadParser(objectMapper);
        RestClient restClient = HycSyncAutoConfig.createRestClient(5_000, 5_000);
        realClient = new RealHttpHycClient(restClient, parser, objectMapper);
        fakeClient = new FakeCassetteHycClient(parser);
        spec = new HycConnectionSpec(
                wireMock.baseUrl(),
                BOOK_ID,
                APP_KEY,
                APP_SECRET,
                HycAdapterMode.REAL,
                5_000,
                3
        );
    }

    @AfterEach
    void tearDown() {
        if (wireMock != null) {
            wireMock.stop();
        }
    }

    @Test
    void realClientExercisesAllSevenHycEndpointsWithHeadersAndTokenReuse() {
        stubAuthOk();
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_GOODS_QUERY))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("X-Hyc-AppKey", equalTo(APP_KEY))
                .withHeader("X-Hyc-BookId", equalTo(BOOK_ID))
                .withRequestBody(matchingJsonPath("$.bookId", equalTo(BOOK_ID)))
                .withRequestBody(matchingJsonPath("$.pageIndex", equalTo("1")))
                .willReturn(okJson(loadCassette("goods-page1.json"))));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_GOODS_QUERY))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withRequestBody(matchingJsonPath("$.pageIndex", equalTo("2")))
                .willReturn(okJson(loadCassette("goods-page2.json"))));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_SUPPLIERS_QUERY))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("X-Hyc-AppKey", equalTo(APP_KEY))
                .withHeader("X-Hyc-BookId", equalTo(BOOK_ID))
                .willReturn(okJson(loadCassette("suppliers-page1.json"))));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_WAREHOUSES_QUERY))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .willReturn(okJson(loadCassette("warehouses-page1.json"))));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_CUSTOMERS_QUERY))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .willReturn(okJson(loadCassette("customers-page1.json"))));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_SALE_ORDERS_QUERY))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .willReturn(okJson(loadCassette("sale-orders-page1.json"))));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_SALE_OUTBOUNDS_CREATE))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("X-Hyc-AppKey", equalTo(APP_KEY))
                .withHeader("X-Hyc-BookId", equalTo(BOOK_ID))
                .withRequestBody(matchingJsonPath("$.bookId", equalTo(BOOK_ID)))
                .withRequestBody(matchingJsonPath("$.idempotencyKey", equalTo("IO-20261218100001")))
                .withRequestBody(matchingJsonPath("$.hycOrderId", equalTo("HYC-ORD-1001")))
                .withRequestBody(matchingJsonPath("$.details[0].inventoryCode", equalTo("HYC-G001")))
                .withRequestBody(matchingJsonPath("$.details[0].warehouseCode", equalTo("HYC-WH01")))
                .willReturn(okJson(loadCassette("sale-outbound-create-ok.json"))));

        HycConnectionTestResult conn = realClient.testConnection(spec);
        assertTrue(conn.ok());
        assertEquals(HycAdapterMode.REAL, conn.adapterMode());

        HycPage<HycGoodsRecord> goods1 = realClient.fetchGoods(spec, HycPageRequest.of(1, 4, null));
        assertEquals(4, goods1.list().size());
        assertTrue(goods1.hasMore());
        assertEquals(5, goods1.totalCount());
        assertEquals("HYC-G001", goods1.list().get(0).inventoryCode());
        assertEquals(HycRecordStatus.DISABLED, goods1.list().get(3).status());

        HycPage<HycGoodsRecord> goods2 = realClient.fetchGoods(spec, HycPageRequest.of(2, 4, null));
        assertEquals(1, goods2.list().size());
        assertFalse(goods2.hasMore());
        assertEquals("HYC-G005", goods2.list().get(0).inventoryCode());

        HycPage<HycSupplierRecord> suppliers = realClient.fetchSuppliers(spec, HycPageRequest.of(1, 50, null));
        assertEquals(3, suppliers.list().size());
        assertEquals(HycRecordStatus.DISABLED, suppliers.list().get(2).status());

        HycPage<HycWarehouseRecord> warehouses = realClient.fetchWarehouses(spec, HycPageRequest.of(1, 50, null));
        assertEquals(2, warehouses.list().size());
        assertEquals("加工中心(门店仓库)", warehouses.list().get(0).warehouseClass());

        HycPage<HycCustomerRecord> customers = realClient.fetchCustomers(spec, HycPageRequest.of(1, 50, null));
        assertEquals(2, customers.list().size());
        assertEquals("HYC-C001", customers.list().get(0).customerCode());

        HycPage<HycSaleOrderRecord> orders = realClient.fetchSaleOrders(spec, HycPageRequest.of(1, 50, null));
        assertEquals(2, orders.list().size());
        HycSaleOrderRecord audited = orders.list().get(0);
        assertEquals("AUDITED", audited.orderStatus());
        assertEquals(LocalDate.of(2026, 12, 18), audited.orderDate());
        assertEquals(2, audited.details().size());

        HycSaleOutboundPushRequest outboundReq = new HycSaleOutboundPushRequest(
                BOOK_ID,
                "IO-20261218100001",
                "IO-20261218100001",
                "HYC-SO-20261218-001",
                "HYC-ORD-1001",
                "HYC-SO-20261218-001",
                "HYC-C001",
                "2026-12-18",
                List.of(new HycSaleOutboundDetailPushRequest(
                        "HYC-G001",
                        "HYC-WH01",
                        "件",
                        new BigDecimal("10"),
                        new BigDecimal("120.00"),
                        new BigDecimal("1200.00")
                ))
        );
        HycSaleOutboundAck ack = realClient.pushSaleOutbound(spec, outboundReq);
        assertEquals("HYC-OUT-90001", ack.hycBillId());
        assertEquals("XSD-20261218-0001", ack.hycBillNo());
        assertFalse(ack.duplicate());

        wireMock.verify(1, postRequestedFor(urlEqualTo(RealHttpHycClient.PATH_AUTH_TOKEN)));
    }

    @Test
    void realClientRetriesTransient503UpToConfiguredMaxRetries() {
        stubAuthOk();
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_WAREHOUSES_QUERY))
                .inScenario("retry-503")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(503).withBody("{\"code\":\"503\",\"message\":\"busy\"}"))
                .willSetStateTo("SECOND_503"));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_WAREHOUSES_QUERY))
                .inScenario("retry-503")
                .whenScenarioStateIs("SECOND_503")
                .willReturn(aResponse().withStatus(503).withBody("{\"code\":\"503\",\"message\":\"busy\"}"))
                .willSetStateTo("OK"));
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_WAREHOUSES_QUERY))
                .inScenario("retry-503")
                .whenScenarioStateIs("OK")
                .willReturn(okJson(loadCassette("warehouses-page1.json"))));

        HycPage<HycWarehouseRecord> page = realClient.fetchWarehouses(spec, HycPageRequest.of(1, 50, null));
        assertEquals(2, page.list().size());
        wireMock.verify(3, postRequestedFor(urlEqualTo(RealHttpHycClient.PATH_WAREHOUSES_QUERY)));
    }

    @Test
    void realClientRejectsMalformedGoodsCassetteAtIngressBoundary() {
        stubAuthOk();
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_GOODS_QUERY))
                .willReturn(okJson(loadCassette("error-invalid-goods.json"))));

        HycBoundaryException ex = assertThrows(
                HycBoundaryException.class,
                () -> realClient.fetchGoods(spec, HycPageRequest.of(1, 50, null))
        );
        assertEquals("BLANK_FIELD", ex.getCode());
    }

    @Test
    void fakeClientAndRouterSupportPaginationModifiedSinceAndIdempotentOutbound() {
        HycClientRouter router = new HycClientRouter(List.of(realClient, fakeClient));
        assertSame(realClient, router.route(HycAdapterMode.REAL));
        assertSame(fakeClient, router.route(HycAdapterMode.FAKE));

        HycConnectionSpec fakeSpec = new HycConnectionSpec(
                "https://fake.hyc.local",
                BOOK_ID,
                APP_KEY,
                APP_SECRET,
                HycAdapterMode.FAKE,
                5_000,
                1
        );
        assertTrue(fakeClient.testConnection(fakeSpec).ok());

        HycPage<HycGoodsRecord> p1 = fakeClient.fetchGoods(fakeSpec, HycPageRequest.of(1, 4, null));
        HycPage<HycGoodsRecord> p2 = fakeClient.fetchGoods(fakeSpec, HycPageRequest.of(2, 4, null));
        assertEquals(4, p1.list().size());
        assertTrue(p1.hasMore());
        assertEquals(1, p2.list().size());
        assertFalse(p2.hasMore());

        HycPage<HycGoodsRecord> filtered = fakeClient.fetchGoods(fakeSpec, HycPageRequest.of(1, 50, "2026-12-18 09:12:00"));
        assertEquals(2, filtered.list().size());

        HycSaleOutboundPushRequest req = new HycSaleOutboundPushRequest(
                BOOK_ID,
                "IO-20261218100001",
                "IO-20261218100001",
                "HYC-SO-20261218-001",
                "HYC-ORD-1001",
                "HYC-SO-20261218-001",
                "HYC-C001",
                "2026-12-18",
                List.of(new HycSaleOutboundDetailPushRequest(
                        "HYC-G001", "HYC-WH01", "盒", BigDecimal.TEN, new BigDecimal("68.00"), new BigDecimal("680.00")
                ))
        );
        HycSaleOutboundAck first = fakeClient.pushSaleOutbound(fakeSpec, req);
        HycSaleOutboundAck second = fakeClient.pushSaleOutbound(fakeSpec, req);
        assertFalse(first.duplicate());
        assertTrue(second.duplicate());
        assertEquals(first.hycBillNo(), second.hycBillNo());
    }

    @Test
    void configValidatorEnforcesBoundaryConstraints() {
        HycConfigValidator validator = new HycConfigValidator();
        assertEquals("https://open.chanjet.com", validator.validateBaseUrl("https://open.chanjet.com/"));
        assertEquals(500, validator.validateTimeoutMs(500));
        assertEquals(5, validator.validateMaxRetries(5));
        assertEquals("0 */30 * * * ?", validator.validateCron("0 */30 * * * ?", "masterCron"));

        assertThrows(HycBoundaryException.class, () -> validator.validateBaseUrl("ftp://bad.host"));
        assertThrows(HycBoundaryException.class, () -> validator.validateTimeoutMs(100));
        assertThrows(HycBoundaryException.class, () -> validator.validateMaxRetries(6));
        assertThrows(HycBoundaryException.class, () -> validator.validateCron("not a cron", "orderCron"));
        assertThrows(HycBoundaryException.class, () -> validator.validateMapping("GOODS_USAGE", " ", "3"));
    }

    private void stubAuthOk() {
        wireMock.stubFor(post(urlEqualTo(RealHttpHycClient.PATH_AUTH_TOKEN))
                .withRequestBody(matchingJsonPath("$.appKey", equalTo(APP_KEY)))
                .withRequestBody(matchingJsonPath("$.appSecret", equalTo(APP_SECRET)))
                .withRequestBody(matchingJsonPath("$.bookId", equalTo(BOOK_ID)))
                .willReturn(okJson(loadCassette("auth-token.json"))));
    }

    private String loadCassette(String fileName) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("com/lans/scm/hyc-sync/cassettes/" + fileName)) {
            assertNotNull(is, "Missing cassette on test classpath: com/lans/scm/hyc-sync/cassettes/" + fileName);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read cassette " + fileName, ex);
        }
    }
}
