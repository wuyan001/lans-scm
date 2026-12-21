package com.lans.scm.hycsync.adapter;

import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

@Component
public class FakeCassetteHycClient implements HycClient {
    private static final String CASSETTE_CLASSPATH_PREFIX = "hyc/cassettes/";
    private static final List<Path> CASSETTE_FALLBACK_DIRS = List.of(
            Path.of("../hyc-sync/cassettes"),
            Path.of("lans-scm/hyc-sync/cassettes")
    );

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
        HycToken token = parser.parseToken(readCassette("auth-token.json"));
        long latency = System.currentTimeMillis() - start;
        return new HycConnectionTestResult(
                true,
                latency,
                "Fake cassette adapter verified (token=" + token.openToken() + ")",
                HycAdapterMode.FAKE
        );
    }

    @Override
    public HycPage<HycGoodsRecord> fetchGoods(HycConnectionSpec spec, HycPageRequest request) {
        List<HycGoodsRecord> all = new ArrayList<>();
        all.addAll(parser.parseGoodsPage(readCassette("goods-page1.json")).list());
        all.addAll(parser.parseGoodsPage(readCassette("goods-page2.json")).list());
        return paginate(all, request, HycGoodsRecord::updatedAt);
    }

    @Override
    public HycPage<HycSupplierRecord> fetchSuppliers(HycConnectionSpec spec, HycPageRequest request) {
        List<HycSupplierRecord> all = parser.parseSuppliersPage(readCassette("suppliers-page1.json")).list();
        return paginate(all, request, HycSupplierRecord::updatedAt);
    }

    @Override
    public HycPage<HycWarehouseRecord> fetchWarehouses(HycConnectionSpec spec, HycPageRequest request) {
        List<HycWarehouseRecord> all = parser.parseWarehousesPage(readCassette("warehouses-page1.json")).list();
        return paginate(all, request, HycWarehouseRecord::updatedAt);
    }

    @Override
    public HycPage<HycCustomerRecord> fetchCustomers(HycConnectionSpec spec, HycPageRequest request) {
        List<HycCustomerRecord> all = parser.parseCustomersPage(readCassette("customers-page1.json")).list();
        return paginate(all, request, HycCustomerRecord::updatedAt);
    }

    @Override
    public HycPage<HycSaleOrderRecord> fetchSaleOrders(HycConnectionSpec spec, HycPageRequest request) {
        List<HycSaleOrderRecord> all = parser.parseSaleOrdersPage(readCassette("sale-orders-page1.json")).list();
        return paginate(all, request, HycSaleOrderRecord::updatedAt);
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
                ? new HycSaleOutboundAck(template.hycBillId(), template.hycBillNo(), false)
                : new HycSaleOutboundAck(
                        template.hycBillId() + "-" + seq,
                        template.hycBillNo() + "-" + seq,
                        false
                );
        HycSaleOutboundAck raced = outboundStore.putIfAbsent(key, created);
        if (raced != null) {
            return new HycSaleOutboundAck(raced.hycBillId(), raced.hycBillNo(), true);
        }
        return created;
    }

    public void resetOutboundStore() {
        outboundStore.clear();
        outboundSeq.set(0);
    }

    private <T> HycPage<T> paginate(List<T> all, HycPageRequest request, Function<T, String> updatedAtExtractor) {
        String since = request.modifiedSince();
        List<T> filtered;
        if (since == null || since.isBlank()) {
            filtered = all;
        } else {
            String trimmedSince = since.trim();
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
        for (Path dir : CASSETTE_FALLBACK_DIRS) {
            Path candidate = dir.resolve(fileName);
            if (Files.isRegularFile(candidate)) {
                try {
                    return Files.readString(candidate, StandardCharsets.UTF_8);
                } catch (IOException ex) {
                    throw new HycSyncException("CASSETTE_READ_ERROR", "Failed to read cassette file " + candidate, ex);
                }
            }
        }
        throw new HycSyncException("CASSETTE_NOT_FOUND", "Cassette not found: " + resourcePath);
    }
}
