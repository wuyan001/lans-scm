package com.lans.scm.hycsync.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * One row of the official {@code salesstockout/list} response, used by the compensation
 * verification of {@code VERIFY_REQUIRED} write-backs.
 */
public record HycSaleOutboundRecord(
        String hycBillId,
        String code,
        String externalCode,
        LocalDate bizDate,
        String soldToCustCode,
        String soldToCustName,
        String refVoucherId,
        String refVoucherCode,
        String voucherStatus,
        String redBlueFlag,
        List<Line> lines
) {
    public HycSaleOutboundRecord {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    public record Line(String productCode, String warehouseCode, BigDecimal quantity, BigDecimal amount) {
    }
}
