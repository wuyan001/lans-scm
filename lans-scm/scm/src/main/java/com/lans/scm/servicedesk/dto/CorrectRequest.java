package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceWarranty;

import java.math.BigDecimal;
import java.util.List;

/**
 * 追加更正,content 是更正原因。省略的标签和统计项不改
 *
 * @param amend 只限管理员。省略表示总结、故障原因、保修和费用都不改
 */
public record CorrectRequest(Long id, Integer version, String content, List<String> images, Long tagId,
                             Boolean statQuality, Boolean statTraining, Boolean statCalibration,
                             Boolean statRepair, Amend amend) implements OrderCommand {

    /**按整块提交:故障原因、保修、费用、费用说明省略即清空,总结必填*/
    public record Amend(String faultCause, String summary, ServiceWarranty warranty, BigDecimal feeAmount,
                        String feeRemark) {
    }
}
