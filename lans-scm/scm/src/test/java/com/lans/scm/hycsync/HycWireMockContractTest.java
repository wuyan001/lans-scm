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

import com.lans.scm.hycsync.adapter.HycHttp;
import com.lans.scm.hycsync.auth.*;
import com.lans.scm.hycsync.boundary.ChanjetWireParser;
import com.lans.scm.hycsync.exception.HycOutboundUncertainException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HycWireMockContractTest {
    private final WireMockServer server = new WireMockServer(WireMockConfiguration.options().dynamicPort());
    private final ObjectMapper mapper = new ObjectMapper();
    private final ChanjetWireParser wire = new ChanjetWireParser(mapper);
    private final HycPayloadParser parser = new HycPayloadParser(wire);
    private final HycHttp http = new HycHttp(HycSyncAutoConfig.createRestClient(2000, 2000));
    private final ChanjetAuthProtocol auth = new ChanjetAuthProtocol(http);
    private final ChanjetTokenProvider tokens = new ChanjetTokenProvider(null, auth, parser);
    private final RealHttpHycClient client = new RealHttpHycClient(http, parser, wire, tokens, mapper);
    private HycConnectionSpec spec;

    @BeforeEach void start() {
        server.start();
        spec = new HycConnectionSpec(1, server.baseUrl(), "42", "key", "secret", HycAdapterMode.REAL,
                400, 3, HycTokenMode.STATIC, null, null, "access", 1L, false);
    }
    @AfterEach void stop() { server.stop(); }

    @Test void connectionProbeAcceptsChanjetProductListSuccess() {
        server.stubFor(get(urlPathEqualTo(RealHttpHycClient.PATH_BOOKS))
                .willReturn(okJson("""
                    [{"tenant":{"id":42}}]
                    """)));
        String path = RealHttpHycClient.PATH_PRODUCT_LIST + "42";
        server.stubFor(post(path).withRequestBody(equalToJson("""
                    {"pageNo":1,"pageSize":1}
                    """)).willReturn(okJson("""
                    {"success":"true","errCode":"000000","errMessage":"000000",
                     "data":{"count":1,"totalPage":1,"rows":[
                        {"code":"0000001","name":"商品","baseUomId":{"uomName":"盒"},
                         "isSalable":true,"statusEnum":{"value":"A","label":"启用"}}]}}
                    """)));

        var result = client.testConnection(spec);
        assertTrue(result.ok(), result::message);
        assertTrue(result.bookVerified());
        server.verify(1, postRequestedFor(urlEqualTo(path)));
    }

    @Test void sixZerosDoNotOverrideFailureOrMissingRows() {
        assertEquals("HYC_ERROR_000000", assertThrows(HycBoundaryException.class,
                () -> parser.parseGoodsPage("""
                    {"success":false,"errCode":"000000","data":{"rows":[]}}
                    """, 1, 1)).getCode());
        assertEquals("HYC_ERROR_50111", assertThrows(HycBoundaryException.class,
                () -> parser.parseGoodsPage("""
                    {"success":true,"code":"000000","errCode":"50111","data":{"rows":[]}}
                    """, 1, 1)).getCode());
        assertEquals("MISSING_ROWS", assertThrows(HycBoundaryException.class,
                () -> parser.parseGoodsPage("""
                    {"success":true,"errCode":"000000","data":{}}
                    """, 1, 1)).getCode());
    }

    @ParameterizedTest
    @ValueSource(strings={"500", "timeout", "{}", "not json", "{\"success\":true,\"code\":\"openapi.e0000\",\"data\":{}}"})
    void ambiguousWritesNeverRepeat(String fault) {
        String path = RealHttpHycClient.PATH_STOCKOUT_ADD + "42";
        server.stubFor(post(path).willReturn(aResponse().withStatus(fault.equals("500") ? 500 : 200)
                .withFixedDelay(fault.equals("timeout") ? 1200 : 0).withBody(fault)));
        var request = new HycSaleOutboundPushRequest("42","IO1","SO1","123","HYC1","C","C","W",null,
                "2026-12-18",null,List.of());
        assertThrows(HycOutboundUncertainException.class, () -> client.pushSaleOutbound(spec, request));
        server.verify(1, postRequestedFor(urlEqualTo(path)).withHeader("openToken", equalTo("access")));
    }

    @Test void refreshUsesEncodedQueryAndIndependentEnvelope() {
        server.stubFor(get(urlPathEqualTo(ChanjetAuthProtocol.PATH_REFRESH_TOKEN))
                .withQueryParam("grantType",equalTo("refresh_token")).withQueryParam("refreshToken",equalTo("r+&="))
                .willReturn(okJson("""
                    {"code":"200","result":{"access_token":"a2","refresh_token":"r2","expires_in":3601,"refresh_expires_in":86400}}
                    """)));
        String reply = auth.refreshToken(spec,"r+&=").body();
        assertEquals(new HycToken("a2",3601,"r2",86400,null,null),parser.parseRefreshedToken(reply));
        assertThrows(HycBoundaryException.class, () -> parser.parseGeneratedToken(reply));
    }

    @ParameterizedTest @ValueSource(strings={"4041","4047","4048"})
    void authErrorsDoNotEchoResponse(String code) {
        var ex = assertThrows(HycBoundaryException.class, () -> parser.parseGeneratedToken(
                "{\"result\":false,\"errorCode\":\""+code+"\",\"message\":\"sensitive\"}"));
        assertEquals("AUTH_"+code, ex.getCode());
        assertFalse(ex.getMessage().contains("sensitive"));
    }

    @Test void invalidGoodsNeverDefaultToSalable() throws IOException {
        try (var in = getClass().getResourceAsStream("/com/lans/scm/hyc-sync/cassettes/error-invalid-goods.json")) {
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals("GOODS_USAGE_EMPTY",assertThrows(HycBoundaryException.class,
                    () -> parser.parseGoodsPage(json,1,20)).getCode());
        }
    }
}
