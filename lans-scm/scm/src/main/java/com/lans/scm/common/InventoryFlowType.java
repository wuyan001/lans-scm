package com.lans.scm.common;

public class InventoryFlowType {
    //验收入库
    public final static  int  YSRK = 1;

    //领料出库-----门店内部领料出库
    public final static  int  PICK = 2;
    //盘点
    public final static  int  PD = 3;    //有触发源
    //退货
    public final static  int  TUIHUO = 4;
    //日配的自动出库---门店的
    public final static  int  DayilCareChuku = 5;



    //销售出库
    public final static  int  SALECHUKU = 6;   //有触发源---门店的没有
    //采购入库
    public final static  int  PURCHASERUKU = 7; //有触发源---门店的没有
    //生产领料出库
    public final static  int  SCLLCK = 8; //有触发源
    //生产入库
    public final static  int  SCRk = 9; //有触发源
    //销售退货---客户退货入库
    public final static  int  SALETUIHUO = 10; //有触发源
    //借出出库---借出时库存减少
    public final static  int  LENDCHUKU = 11; //有触发源
    //借出归还入库---归还时库存增加
    public final static  int  LENDRUKU = 12; //有触发源
    //换货退回入库---旧货退回库存增加
    public final static  int  EXCHANGEIN = 13; //有触发源
    //换货出库---新货出库库存减少
    public final static  int  EXCHANGEOUT = 14; //有触发源
    //领料退料入库---退料时库存增加
    public final static  int  PICKRETURN = 15; //有触发源


    public static String getType(int type){
        switch (type){
            case YSRK:
                return "验收入库";
//            case PICK:
//                return "领料出库";
            case PD:
                return "盘点";
//            case TUIHUO:
//                return "退货";
//            case DayilCareChuku:
//                return "日配的自动出库";
            case SALECHUKU:
                return "销售出库";
            case PURCHASERUKU:
                return "采购入库";
            case SCLLCK:
                return "生产领料出库";
            case SCRk:
                return "生产入库";
            case SALETUIHUO:
                return "销售退货";
            case LENDCHUKU:
                return "借出出库";
            case LENDRUKU:
                return "借出归还入库";
            case EXCHANGEIN:
                return "换货退回入库";
            case EXCHANGEOUT:
                return "换货出库";
            case PICKRETURN:
                return "领料退料入库";
            default:
                return "未知";
        }
    }
}




























