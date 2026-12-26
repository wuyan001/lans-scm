package com.lans.scm.common;

public class OrderType {
    /**
     * 档口,厨师长下的单
     */
    public final static  int SG = 1 ;
    public final static  int CG = 2 ;
    public final static  int YS = 33 ;
    /**
     * 们带你的采购单----同时也是们带你的验收单
     */
    public final static  int CGYS = 3 ;

    //配送中心的采购验收单---下发到电子秤的----
    public final static  int CGYS_P = 7 ;
    /**
     * 入库单----pc上直接生成的给仓库进货的单据----pc上手动生成的单据
     */
    public final static  int RK = 5 ;
    /**
     * 历史领料单类型，新领料单在 orders_pick 表
     */
    public final static  int PICK = 6 ;


}
