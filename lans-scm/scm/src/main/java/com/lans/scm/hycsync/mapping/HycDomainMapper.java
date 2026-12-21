package com.lans.scm.hycsync.mapping;

import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.MappedModels.*;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.util.OrderSaleState;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public final class HycDomainMapper {
    public static final String ORDER_SOURCE_CHANJET_SYNC = "CHANJET_SYNC";

    private HycDomainMapper() {
    }

    public static MappedGoods mapGoods(HycGoodsRecord record, HycMappingTable table) {
        if (record.usages() == null || record.usages().isEmpty()) {
            throw new HycSyncException("GOODS_USAGE_EMPTY",
                    "Goods " + record.inventoryCode() + " carries no usage flag; enable at least one of "
                            + "isSalable/isPurchasable/isMadeBySelf/isConsumedByProd in Chanjet");
        }
        TreeSet<Integer> typeCodes = new TreeSet<>();
        for (String usage : record.usages()) {
            String mapped = table.lookup(HycMappingType.GOODS_USAGE, usage)
                    .orElseThrow(() -> new HycSyncException(
                            "UNMAPPED_GOODS_USAGE",
                            "No GOODS_USAGE mapping for HYC usage: " + usage
                    ));
            // A mapping target may be a comma-separated list ("3,4"); every
            // segment is flattened into the goods material types.
            try {
                typeCodes.addAll(HycCodeMappings.parseCodes(HycMappingType.GOODS_USAGE, mapped));
            } catch (HycBoundaryException ex) {
                throw new HycSyncException(
                        "INVALID_GOODS_USAGE_MAPPING",
                        "GOODS_USAGE mapping value must be material-type codes, got: " + mapped,
                        ex
                );
            }
        }
        String materialTypes = typeCodes.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        int saleType = (typeCodes.size() == 1 && typeCodes.contains(MaterialTypes.SALE_ATTACH))
                ? SaleTypes.ATTACH
                : SaleTypes.CCP;
        return new MappedGoods(
                record.inventoryCode(),
                record.inventoryName(),
                record.specification(),
                record.barCode(),
                record.categoryName(),
                table.resolveUnit(record.unitName()),
                materialTypes,
                saleType,
                record.taxRate(),
                record.status().toLansStatus()
        );
    }

    public static MappedSupplier mapSupplier(HycSupplierRecord record, HycMappingTable table) {
        String mappedType = table.lookup(HycMappingType.SUPPLIER_CLASS, record.supplierClass())
                .orElseThrow(() -> new HycSyncException(
                        "UNMAPPED_SUPPLIER_CLASS",
                        "No SUPPLIER_CLASS mapping for HYC class: " + record.supplierClass()
                ));
        int supplierType;
        try {
            supplierType = HycCodeMappings.parseSingleCode(HycMappingType.SUPPLIER_CLASS, mappedType);
        } catch (HycBoundaryException ex) {
            throw new HycSyncException(
                    "INVALID_SUPPLIER_CLASS_MAPPING",
                    "SUPPLIER_CLASS mapping value must be a supplier type code, got: " + mappedType,
                    ex
            );
        }
        return new MappedSupplier(
                record.supplierCode(),
                record.supplierName(),
                supplierType,
                record.supplierClass(),
                record.linkman(),
                record.mobile(),
                record.address(),
                record.status().toLansStatus()
        );
    }

    public static MappedWarehouse mapWarehouse(HycWarehouseRecord record, HycMappingTable table) {
        HycMappingTable.WarehouseOrgTarget orgTarget = table.resolveWarehouseOrg(record.warehouseClass())
                .orElseThrow(() -> new HycSyncException(
                        "UNMAPPED_WAREHOUSE_CLASS",
                        "No WAREHOUSE_CLASS mapping for HYC class: " + record.warehouseClass()
                ));
        return new MappedWarehouse(
                record.warehouseCode(),
                record.warehouseName(),
                record.warehouseClass(),
                orgTarget.orgName(),
                orgTarget.deptType(),
                record.linkman(),
                record.mobile(),
                record.status().toLansStatus()
        );
    }

    public static MappedCustomer mapCustomer(HycCustomerRecord record, HycMappingTable table) {
        return new MappedCustomer(
                record.customerCode(),
                record.customerName(),
                record.customerClass(),
                record.linkman(),
                record.mobile(),
                record.address(),
                record.remark(),
                record.status().toLansStatus()
        );
    }

    public static boolean isSaleOrderEligible(HycSaleOrderRecord record, HycMappingTable table) {
        return table.isOrderStatusEligible(record.orderStatus());
    }

    public static MappedSaleOrder mapSaleOrder(
            HycSaleOrderRecord record,
            CustomerRef customer,
            WarehouseRef warehouse,
            Map<String, GoodsRef> goodsByCode,
            HycMappingTable table
    ) {
        // Null semantics: a missing upstream deliveryDate means "not promised",
        // so it is kept null and clears any previously imported value. It is
        // never replaced by the order date.
        LocalDate deliveryDate = record.deliveryDate();
        TreeSet<Integer> orderMaterialTypeCodes = new TreeSet<>();
        BigDecimal countCcp = BigDecimal.ZERO;
        BigDecimal countBcp = BigDecimal.ZERO;
        BigDecimal countGift = BigDecimal.ZERO;
        BigDecimal sum = BigDecimal.ZERO;
        List<MappedSaleOrderItem> items = new ArrayList<>(record.details().size());

        for (HycSaleOrderDetailRecord detail : record.details()) {
            GoodsRef goods = goodsByCode.get(detail.inventoryCode());
            if (goods == null) {
                throw new HycSyncException(
                        "MISSING_GOODS",
                        "Goods not synced in LANS for inventoryCode=" + detail.inventoryCode()
                );
            }
            String mt = goods.materialTypes() == null ? "" : goods.materialTypes();
            if (!mt.isBlank()) {
                for (String token : mt.split(",")) {
                    String trimmed = token.trim();
                    if (!trimmed.isEmpty()) {
                        orderMaterialTypeCodes.add(Integer.parseInt(trimmed));
                    }
                }
            }
            if (goods.saleType() == SaleTypes.CCP) {
                countCcp = countCcp.add(detail.quantity());
            } else if (goods.saleType() == SaleTypes.BCP) {
                countBcp = countBcp.add(detail.quantity());
            } else if (goods.saleType() == SaleTypes.GIFT) {
                countGift = countGift.add(detail.quantity());
            } else if (detail.freeGift()) {
                countGift = countGift.add(detail.quantity());
            }
            sum = sum.add(detail.amount());

            String purchaseState = MaterialTypes.isPurchase(mt) ? OrderSaleState.PURCHASE_INIT : null;
            String processState = MaterialTypes.isProcess(mt) ? OrderSaleState.PROCESS_INIT : null;
            items.add(new MappedSaleOrderItem(
                    detail.lineNo(),
                    goods.id(),
                    goods.code(),
                    goods.name(),
                    goods.spec(),
                    table.resolveUnit(detail.unitName()),
                    mt,
                    goods.saleType(),
                    goods.sn(),
                    detail.quantity(),
                    detail.unitPrice(),
                    detail.amount(),
                    purchaseState,
                    processState,
                    BigDecimal.ZERO,
                    false,
                    deliveryDate,
                    detail.hycOrderDetailId()
            ));
        }

        String orderMaterialTypes = orderMaterialTypeCodes.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        return new MappedSaleOrder(
                ORDER_SOURCE_CHANJET_SYNC,
                record.orderId(),
                record.orderCode(),
                record.orderCode(),
                customer.id(),
                customer.code(),
                customer.name(),
                customer.id(),
                customer.name(),
                customer.custTypeId(),
                customer.linkman(),
                customer.mobile(),
                customer.address(),
                warehouse.id(),
                warehouse.code(),
                record.orderDate(),
                deliveryDate,
                record.remark(),
                orderMaterialTypes,
                countCcp,
                countBcp,
                countGift,
                items.size(),
                sum,
                OrderExecuteState.NOT,
                false,
                items
        );
    }

    /**
     * Internal outbound model. The unit is resolved with the reverse (LANS → HYC) resolver, which
     * is strict: an ambiguous reverse mapping is an error, never a guess.
     */
    public static HycSaleOutboundPushRequest buildOutboundPushRequest(
            String bookId,
            OutboundHeaderRef header,
            List<OutboundLineRef> lines,
            HycMappingTable table
    ) {
        List<HycSaleOutboundDetailPushRequest> details = lines.stream()
                .map(line -> new HycSaleOutboundDetailPushRequest(
                        line.inventoryCode(),
                        line.warehouseCode(),
                        table.resolveOutboundUnit(line.unitName()),
                        line.quantity(),
                        line.unitPrice(),
                        line.amount(),
                        line.unitPrice(),
                        BigDecimal.ONE,
                        line.taxPct() == null ? BigDecimal.ZERO : line.taxPct(),
                        line.lotNo(),
                        line.serialNos(),
                        line.refVoucherDetailId(),
                        line.freeGift()
                ))
                .toList();
        return new HycSaleOutboundPushRequest(
                bookId,
                header.outboundCode(),
                header.lansSaleOrderCode(),
                header.hycOrderId(),
                header.hycOrderCode(),
                header.customerCode(),
                header.billToCustomerCode(),
                header.warehouseCode(),
                header.departmentCode(),
                header.billDate().toString(),
                header.comments(),
                details
        );
    }
}
