package com.lans.scm.hycsync;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.crypto.HycSecretCipher;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapping.MappedModels.*;
import com.lans.scm.hycsync.model.*;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HycMappingApprovalTest {
    private static final ObjectWriter CANONICAL_WRITER = buildCanonicalWriter();

    private static ObjectWriter buildCanonicalWriter() {
        ObjectMapper mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true)
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
                .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                .build();
        DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter()
                .withObjectIndenter(indenter)
                .withArrayIndenter(indenter);
        return mapper.writer(printer);
    }

    private final HycPayloadParser parser = new HycPayloadParser(new com.lans.scm.hycsync.boundary.ChanjetWireParser(new ObjectMapper()));
    private final HycMappingTable defaults = HycMappingTable.defaultsOnly();

    @Test
    void goodsMappingMatchesApprovedBaseline() throws IOException {
        List<HycGoodsRecord> all = new ArrayList<>();
        all.addAll(parser.parseGoodsPage(loadCassette("goods-page1.json"), 1, 20).list());
        all.addAll(parser.parseGoodsPage(loadCassette("goods-page2.json"), 2, 20).list());

        List<MappedGoods> mapped = all.stream()
                .map(rec -> HycDomainMapper.mapGoods(rec, defaults))
                .toList();
        assertMatchesApproval("goods-mapping", mapped);
    }

    @Test
    void consumableOnlyGoodsMapsToAttachAndUnitAliasOverridesApply() {
        HycMappingTable custom = HycMappingTable.withOverrides(List.of(
                new HycMappingTable.Rule(HycMappingType.UNIT, "大箱", "箱", true)
        ));
        HycGoodsRecord attachOnly = new HycGoodsRecord(
                "HYC-G099", "一次性餐具", "套", null, "大箱", "耗材",
                List.of("耗用"), "13", HycRecordStatus.ENABLED, "2026-12-18 10:00:00", false);
        MappedGoods mapped = HycDomainMapper.mapGoods(attachOnly, custom);
        assertEquals("5", mapped.materialTypes());
        assertEquals(SaleTypes.ATTACH, mapped.saleType());
        assertEquals("箱", mapped.unitName());

        HycGoodsRecord kgAlias = new HycGoodsRecord(
                "HYC-G100", "大米", "50kg", null, "千克", "粮油",
                List.of("采购"), "9", HycRecordStatus.ENABLED, "2026-12-18 10:00:00", false);
        assertEquals("kg", HycDomainMapper.mapGoods(kgAlias, custom).unitName());
    }

    @Test
    void suppliersMappingMatchesApprovedBaseline() throws IOException {
        List<HycSupplierRecord> records = parser.parseSuppliersPage(loadCassette("suppliers-page1.json"), 1, 20).list();
        List<MappedSupplier> mapped = records.stream()
                .map(rec -> HycDomainMapper.mapSupplier(rec, defaults))
                .toList();
        assertMatchesApproval("suppliers-mapping", mapped);
    }

    @Test
    void warehousesMappingMatchesApprovedBaseline() throws IOException {
        List<HycWarehouseRecord> records = parser.parseWarehousesPage(loadCassette("warehouses-page1.json"), 1, 20).list();
        List<MappedWarehouse> mapped = records.stream()
                .map(rec -> HycDomainMapper.mapWarehouse(rec, defaults))
                .toList();
        assertMatchesApproval("warehouses-mapping", mapped);
    }

    @Test
    void customersMappingMatchesApprovedBaseline() throws IOException {
        List<HycCustomerRecord> records = parser.parseCustomersPage(loadCassette("customers-page1.json"), 1, 20).list();
        List<MappedCustomer> mapped = records.stream()
                .map(rec -> HycDomainMapper.mapCustomer(rec, defaults))
                .toList();
        assertMatchesApproval("customers-mapping", mapped);
    }

    @Test
    void saleOrderMappingMatchesApprovedBaselineAndSkipsDraft() throws IOException {
        List<HycSaleOrderRecord> orders = parser.parseSaleOrdersPage(loadCassette("sale-orders-page1.json"), 1, 20).list();
        assertEquals(2, orders.size());
        assertTrue(HycDomainMapper.isSaleOrderEligible(orders.get(0), defaults));
        assertFalse(HycDomainMapper.isSaleOrderEligible(orders.get(1), defaults));

        CustomerRef customer = new CustomerRef(
                1001, "HYC-C001", "蓝海连锁餐饮徐汇店", 301,
                "陈店长", "13700003001", "上海市徐汇区漕溪北路88号"
        );
        WarehouseRef warehouse = new WarehouseRef(502, "HYC-WH02", "总部配送中心总仓", 30);
        Map<String, GoodsRef> goodsByCode = new LinkedHashMap<>();
        goodsByCode.put("HYC-G001", new GoodsRef(2001, "HYC-G001", "招牌卤牛肉礼盒", "500g/盒", "1,3", 1, false, null));
        goodsByCode.put("HYC-G005", new GoodsRef(2005, "HYC-G005", "秘制麻辣底料", "2kg/桶", "3,4", 1, false, null));

        MappedSaleOrder mapped = HycDomainMapper.mapSaleOrder(orders.get(0), customer, warehouse, goodsByCode, defaults);
        assertMatchesApproval("sale-order-mapping", mapped);
    }

    @Test
    void saleOutboundPushRequestMatchesApprovedBaseline() throws IOException {
        OutboundHeaderRef header = new OutboundHeaderRef(
                "IO-20261218100001",
                "HYC-SO-20261218-001",
                "HYC-ORD-1001",
                "HYC-SO-20261218-001",
                "HYC-C001", "HYC-C001", "HYC-WH02", null,
                LocalDate.of(2026, 12, 18), null
        );
        List<OutboundLineRef> lines = List.of(
                new OutboundLineRef("HYC-G001", "HYC-WH02", "盒", new BigDecimal("10"), new BigDecimal("68.00"), new BigDecimal("680.00"), BigDecimal.ZERO, null, List.of(), "123", false),
                new OutboundLineRef("HYC-G005", "HYC-WH02", "桶", new BigDecimal("5"), new BigDecimal("120.00"), new BigDecimal("600.00"), BigDecimal.ZERO, null, List.of(), "123", false)
        );

        HycSaleOutboundPushRequest request = HycDomainMapper.buildOutboundPushRequest("BOOK-9001", header, lines, defaults);
        assertMatchesApproval("sale-outbound-push", com.lans.scm.hycsync.adapter.ChanjetSalesStockoutBuilder.toWireMap(request));
    }

    @Test
    void secretCipherEncryptsDecryptsAndMasksDeterministically() {
        HycSecretCipher cipher = new HycSecretCipher("test-master-key-hyc");
        String encrypted1 = cipher.encrypt("hyc-app-secret-demo");
        String encrypted2 = cipher.encrypt("hyc-app-secret-demo");

        assertTrue(encrypted1.startsWith(HycSecretCipher.PREFIX));
        assertNotEquals(encrypted1, encrypted2);
        assertEquals("hyc-app-secret-demo", cipher.decrypt(encrypted1));
        assertEquals("hyc-app-secret-demo", cipher.decrypt(encrypted2));

        String masked = cipher.mask("hyc-app-secret-demo");
        assertEquals("hy****mo", masked);
        assertTrue(cipher.isMaskedPlaceholder(masked));
        assertFalse(cipher.isMaskedPlaceholder("hyc-app-secret-demo"));
    }

    private void assertMatchesApproval(String baselineName, Object actual) throws IOException {
        String received = normalizeLineEndings(CANONICAL_WRITER.writeValueAsString(actual)).trim() + "\n";
        String resourcePath = "com/lans/scm/hyc-sync/approvals/" + baselineName + ".approved.json";
        String approved;
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                writeReceivedFile(baselineName, received);
                fail("Missing approved baseline on test classpath: " + resourcePath);
                return;
            }
            approved = normalizeLineEndings(new String(is.readAllBytes(), StandardCharsets.UTF_8)).trim() + "\n";
        }
        if (!approved.equals(received)) {
            Path receivedPath = writeReceivedFile(baselineName, received);
            assertEquals(approved, received, "Approval mismatch for " + baselineName + " (received written to " + receivedPath + ")");
        }
    }

    private Path writeReceivedFile(String baselineName, String content) throws IOException {
        Path outDir = Path.of("target/hyc-approvals");
        Files.createDirectories(outDir);
        Path receivedPath = outDir.resolve(baselineName + ".received.json");
        Files.writeString(receivedPath, content, StandardCharsets.UTF_8);
        return receivedPath;
    }

    private String loadCassette(String fileName) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("com/lans/scm/hyc-sync/cassettes/" + fileName)) {
            assertNotNull(is, "Missing cassette on test classpath: com/lans/scm/hyc-sync/cassettes/" + fileName);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String normalizeLineEndings(String text) {
        return text.replace("\r\n", "\n");
    }
}
