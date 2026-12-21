package com.lans.scm.hycsync.mapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class MappedModels {
    private MappedModels() {
    }

    public record MappedGoods(
            String code,
            String name,
            String spec,
            String barCode,
            String categoryName,
            String unitName,
            String materialTypes,
            int saleType,
            String taxRate,
            int status
    ) {
    }

    public record MappedSupplier(
            String code,
            String supplierName,
            int supplierType,
            String supplierClassName,
            String linkman,
            String mobile,
            String address,
            int status
    ) {
    }

    public record MappedWarehouse(
            String code,
            String inventoryName,
            String warehouseClass,
            String orgName,
            Integer deptType,
            String linkman,
            String mobile,
            int status
    ) {
    }

    public record MappedCustomer(
            String code,
            String name,
            String customerClass,
            String linkman,
            String mobile,
            String address,
            String ps,
            int status
    ) {
    }

    public record CustomerRef(
            Integer id,
            String code,
            String name,
            Integer custTypeId,
            String linkman,
            String mobile,
            String address
    ) {
    }

    public record WarehouseRef(
            Integer id,
            String code,
            String name,
            Integer deptId
    ) {
    }

    public record GoodsRef(
            Integer id,
            String code,
            String name,
            String spec,
            String materialTypes,
            int saleType,
            boolean sn,
            Integer pid
    ) {
    }

    public record MappedSaleOrderItem(
            int lineNo,
            Integer goodsId,
            String goodsCode,
            String goodsName,
            String goodsSpec,
            String goodsUnit,
            String materialTypes,
            int saleType,
            boolean sn,
            BigDecimal orderCount,
            BigDecimal price,
            BigDecimal itemSum,
            String purchaseState,
            String processState,
            BigDecimal outInvTotalCount,
            boolean outInvClosed,
            LocalDate deliveryDate,
            String hycOrderDetailId
    ) {
    }

    public record MappedSaleOrder(
            String orderSource,
            String hycOrderId,
            String hycOrderCode,
            String code,
            Integer customerId,
            String customerCode,
            String customerName,
            Integer settleCustomerId,
            String settleCustomerName,
            Integer custTypeId,
            String linkman,
            String linkphone,
            String customerAddress,
            Integer warehouseId,
            String warehouseCode,
            LocalDate orderDate,
            LocalDate deliveryDate,
            String ps,
            String materialTypes,
            BigDecimal count,
            BigDecimal countBcp,
            BigDecimal countGift,
            long countTotal,
            BigDecimal sum,
            int executeState,
            boolean allToChuku,
            List<MappedSaleOrderItem> items
    ) {
        public MappedSaleOrder {
            items = List.copyOf(items);
        }
    }

    /** Header data of one LANS outbound bill, resolved against HYC identities. */
    public record OutboundHeaderRef(
            String outboundCode,
            String lansSaleOrderCode,
            String hycOrderId,
            String hycOrderCode,
            String customerCode,
            String billToCustomerCode,
            String warehouseCode,
            String departmentCode,
            LocalDate billDate,
            String comments
    ) {
    }

    /** One outbound line, resolved against HYC identities. */
    public record OutboundLineRef(
            String inventoryCode,
            String warehouseCode,
            String unitName,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal amount,
            BigDecimal taxPct,
            String lotNo,
            List<String> serialNos,
            String refVoucherDetailId,
            boolean freeGift
    ) {
        public OutboundLineRef {
            serialNos = serialNos == null ? List.of() : List.copyOf(serialNos);
        }
    }
}
