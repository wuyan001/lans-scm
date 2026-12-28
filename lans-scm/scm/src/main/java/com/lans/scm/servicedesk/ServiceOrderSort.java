package com.lans.scm.servicedesk;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.ServiceOrder;

import java.time.LocalDate;

/**
 * 列表排序,常量名即请求参数值
 */
public enum ServiceOrderSort {
    urgent,
    updated_desc,
    updated_asc,
    code_desc,
    code_asc;

    public void apply(QueryWrapper<ServiceOrder> wrapper, LocalDate today) {
        switch (this) {
            // 超期未寄、今天到期、其余未关闭、已关闭和已作废;同级里最久没动的在前
            case urgent -> {
                String openShip = "status = 'PROCESSING' AND shippedTime IS NULL AND shipDueDate";
                wrapper.orderByAsc("CASE WHEN status IN ('CLOSED', 'VOIDED') THEN 3 "
                                + "WHEN " + openShip + " < '" + today + "' THEN 0 "
                                + "WHEN " + openShip + " = '" + today + "' THEN 1 ELSE 2 END")
                        .orderByAsc("updateTime", "id");
            }
            case updated_desc -> wrapper.orderByDesc("updateTime", "id");
            case updated_asc -> wrapper.orderByAsc("updateTime", "id");
            case code_desc -> wrapper.orderByDesc("id");
            case code_asc -> wrapper.orderByAsc("id");
        }
    }
}
