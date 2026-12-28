package com.lans.scm.servicedesk;

public enum ServiceAction {
    CREATE("创建工单"),
    UPDATE_INFO("修改基本信息"),
    ASSIGN("派发"),
    PROCESS("处理记录"),
    CHANGE_MEASURE("选择或更换对策"),
    SHIP("登记寄出"),
    RETURN_NODE("登记返厂节点"),
    NEW_ROUND("再来一轮"),
    VOID_ROUND("作废当前轮"),
    FINISH("处理完成"),
    REOPEN("退回处理"),
    SUMMARY("暂存总结"),
    CLOSE("关闭"),
    CORRECT("追加更正"),
    VOID_ORDER("作废工单"),
    LINK_DOC("关联单据"),
    UNLINK_DOC("撤销关联单据");

    public final String label;

    ServiceAction(String label) {
        this.label = label;
    }
}
