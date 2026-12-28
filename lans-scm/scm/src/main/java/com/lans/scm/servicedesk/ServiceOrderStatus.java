package com.lans.scm.servicedesk;

public enum ServiceOrderStatus {
    PROCESSING("处理中"),
    SUMMARIZING("待总结"),
    CLOSED("已关闭"),
    VOIDED("已作废");

    public final String label;

    ServiceOrderStatus(String label) {
        this.label = label;
    }
}
