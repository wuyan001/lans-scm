package com.lans.scm.common;

public class ReconcileOrderState {
    public static final int UNSTART = 0;  //未开始 //只要供应商没有都点完同意，那么就是未开始
    public static final int DOING = 1;//对账中  //供应商都点了同意，但是nc还没全部签完字
    public static final int FINISHED = 2;//已对账  //供应商都点了同意，nc全部签完字
}
