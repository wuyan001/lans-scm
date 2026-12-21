package com.lans.scm.hycsync.adapter;

import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Simulated adapter replaying the official Chanjet cassettes shipped inside the JAR. It exercises
 * the same parsers and the same internal models as the real adapter without any network. Its
 * write-back bookkeeping lives in memory only and the caller keeps it under the {@code FAKE:}
 * idempotency namespace.
 */
@Component
public class FakeCassetteHycClient implements HycClient {
    private static final String CASSETTE_CLASSPATH_PREFIX = "com/lans/scm/hyc-sync/cassettes/";

    private final HycPayloadParser parser;
    private final ConcurrentHashMap<String, HycSaleOutboundAck> outboundStore = new ConcurrentHashMap<>();
    private final AtomicInteger outboundSeq = new AtomicInteger(0);

    public FakeCassetteHycClient(HycPayloadParser parser) {
        this.parser = parser;
    }

    @Override
    public HycAdapterMode adapterMode() {
        return HycAdapterMode.FAKE;
    }

    @Override
    public HycConnectionTestResult testConnection(HycConnectionSpec spec) {
        long start = System.currentTimeMillis();
        HycToken token = parser.parseGeneratedToken(readCassette("auth-token.json"));
        long latency = System.currentTimeMillis() - start;
        HycTokenMode mode = spec.tokenMode() == null ? HycTokenMode.AUTO : spec.tokenMode();
        return new HycConnectionTestResult(true, latency,
                "Fake cassette adapter verified the official auth envelope (token valid " + token.expiresIn() + "s)",
                HycAdapterMode.FAKE, mode, "PROBE", null, null, true);
    }

    @Override
    public HycPage<HycGoodsRecord> fetchGoods(HycConnectionSpec spec, HycPageRequest request) {
        List<HycGoodsRecord> all = new ArrayList<>();
        all.addAll(parser.parseGoodsPage(readCassette("goods-page1.json"), 1, 4).list());
        all.addAll(parser.parseGoodsPage(readCassette("goods-page2.json"), 2, 4).list());
        return paginate(all, request, HycGoodsRecord::inventoryCode, HycGoodsRecord::updatedAt);
    }

    @Override
    public HycPage<HycSupplierRecord> fetchSuppliers(HycConnectionSpec spec, HycPageRequest request) {
        List<HycSupplierRecord> all = parser.parseSuppliersPage(readCassette("suppliers-page1.json"), 1, 500).list();
        return paginate(all, request, HycSupplierRecord::supplierCode, HycSupplierRecord::updatedAt);
    }

    @Override
    public HycPage<HycWarehouseRecord> fetchWarehouses(HycConnectionSpec spec, HycPageRequest request) {
        List<HycWarehouseRecord> all = parser.parseWarehousesPage(readCassette("warehouses-page1.json"), 1, 20).list();
        return paginate(all, request, HycWarehouseRecord::warehouseCode, HycWarehouseRecord::updatedAt);
    }

    @Override
    public HycPage<HycCustomerRecord> fetchCustomers(HycConnectionSpec spec, HycPageRequest request) {
        List<HycCustomerRecord> all = parser.parseCustomersPage(readCassette("customers-page1.json"), 1, 500).list();
        return paginate(all, request, HycCustomerRecord::customerCode, HycCustomerRecord::updatedAt);
    }

    @Override
    public HycPage<HycSaleOrderRecord> fetchSaleOrders(HycConnectionSpec spec, HycPageRequest request) {
        List<HycSaleOrderRecord> all = parser.parseSaleOrdersPage(readCassette("sale-orders-page1.json"), 1, 20).list();
        return paginate(all, request, HycSaleOrderRecord::orderCode, HycSaleOrderRecord::updatedAt);
    }

    @Override
    public List<HycSaleOrderDetailRecord> fetchSaleOrderDetail(HycConnectionSpec spec, String orderId) {
        HycSaleOrderRecord order = parser.parseSaleOrdersPage(readCassette("sale-orders-page1.json"), 1, 20).list()
                .stream().filter(o -> orderId.equals(o.orderId())).findFirst().orElse(null);
        if (order == null) {
            throw new HycSyncException("HYC_RECORD_NOT_FOUND", "Sale order not found in cassette: " + orderId);
        }
        List<HycSaleOrderDetailRecord> out = new ArrayList<>(order.details().size());
        int seq = 0;
        for (HycSaleOrderDetailRecord d : order.details()) {
            // Official orderItems[].id is a 64-bit integer; the cassette derives a stable stand-in.
            out.add(d.withHycOrderDetailId(orderId + "000" + (++seq)));
        }
        return out;
    }

    @Override
    public HycSaleOutboundAck pushSaleOutbound(HycConnectionSpec spec, HycSaleOutboundPushRequest request) {
        String key = request.idempotencyKey();
        HycSaleOutboundAck existing = outboundStore.get(key);
        if (existing != null) {
            return new HycSaleOutboundAck(existing.hycBillId(), existing.hycBillNo(), true);
        }
        HycSaleOutboundAck template = parser.parseSaleOutboundAck(readCassette("sale-outbound-create-ok.json"));
        int seq = outboundSeq.incrementAndGet();
        HycSaleOutboundAck created = seq == 1
                ? template
                : new HycSaleOutboundAck(template.hycBillId() + "-" + seq, null, false);
        HycSaleOutboundAck raced = outboundStore.putIfAbsent(key, created);
        if (raced != null) {
            return new HycSaleOutboundAck(raced.hycBillId(), raced.hycBillNo(), true);
        }
        return created;
    }

    @Override
    public List<HycSaleOutboundRecord> querySaleOutbounds(HycConnectionSpec spec, String voucherCode) {
        HycSaleOutboundAck ack = outboundStore.get(voucherCode);
        if (ack == null) {
            return List.of();
        }
        return List.of(new HycSaleOutboundRecord(ack.hycBillId(), voucherCode, null, null, null, null,
                null, null, "EFFECTIVE", "BLUE", List.of()));
    }

    public void resetOutboundStore() {
        outboundStore.clear();
        outboundSeq.set(0);
    }

    private <T> HycPage<T> paginate(List<T> all, HycPageRequest request, Function<T, String> codeExtractor,
                                    Function<T, String> updatedAtExtractor) {
        List<T> filtered = all;
        if (request.codeFilter() != null) {
            filtered = all.stream().filter(item -> request.codeFilter().equals(codeExtractor.apply(item))).toList();
        } else if (request.modifiedSince() != null && !request.modifiedSince().isBlank()) {
            String trimmedSince = request.modifiedSince().trim();
            filtered = all.stream()
                    .filter(item -> {
                        String updatedAt = updatedAtExtractor.apply(item);
                        return updatedAt == null || updatedAt.compareTo(trimmedSince) >= 0;
                    })
                    .toList();
        }
        int pageIndex = Math.max(1, request.pageIndex());
        int pageSize = Math.max(1, request.pageSize());
        int fromIndex = (pageIndex - 1) * pageSize;
        if (fromIndex >= filtered.size()) {
            return new HycPage<>(pageIndex, pageSize, filtered.size(), false, List.of());
        }
        int toIndex = Math.min(fromIndex + pageSize, filtered.size());
        boolean hasMore = toIndex < filtered.size();
        return new HycPage<>(pageIndex, pageSize, filtered.size(), hasMore, filtered.subList(fromIndex, toIndex));
    }

    private String readCassette(String fileName) {
        String resourcePath = CASSETTE_CLASSPATH_PREFIX + fileName;
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = FakeCassetteHycClient.class.getClassLoader();
        }
        try (InputStream is = cl.getResourceAsStream(resourcePath)) {
            if (is != null) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            throw new HycSyncException("CASSETTE_READ_ERROR", "Failed to read cassette resource " + resourcePath, ex);
        }
        throw new HycSyncException("CASSETTE_NOT_FOUND", "Cassette not found: " + resourcePath);
    }
}
