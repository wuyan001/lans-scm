package com.lans.scm.common;

public class ReconcileItemState {
    public static final int UNSTART = 0;  //未开始
    public static final int AWAITOTHERSURE = 1;//待对方确认
    public static final int AWAITSELFSURE = 2;//待自己确认
    public static final int FINISHED = 3;//已对账
}
