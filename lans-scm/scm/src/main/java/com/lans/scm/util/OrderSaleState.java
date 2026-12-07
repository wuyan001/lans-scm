package com.lans.scm.util;

public class OrderSaleState {
    //采购的
    // 新建销售单--默认是未采购
    //销售出库单---->下推采购---->采购中
    //采购订单--->进行入库---->生成采购入库单----->全部入库
    //然后销售出库单中---->选择--->进行出库------->全部出库
    public static final String PURCHASE_INIT = "未采购";
    public static final String PURCHASE_PUSHED = "采购申请";
    public static final String PURCHASE_ING = "采购订单";
    public static final String PURCHASE_ALL_IN_STORE = "采购入库";
    public static final String PURCHASE_ALL_OUT_STORE = "全部出库";

    //生产的
    //新建销售单---->默认是未生产
    //销售出库单--->下推生产计划单---->计划单,派工,领料--->下推生产工单
    //生产工单(任意工单--包含子工单)---点击启动时-------->生产中
    //小程序-->报工----->这里报工的就需要是和销售订单一致的货品才可以(子部件不行了)----部分报工,全部报工
    //报工后--->入库----->部分入库,全部入库
    //入库后--->回到销售出库单---->部分出库,全部出库
    public static final String PROCESS_INIT = "未生产";
    public static final String PROCESS_PUSHED_PRE = "生产计划";
    public static final String PROCESS_PUSHED = "生产工单"; //下推的是工单
    public static final String PROCESS_ING = "生产中";
    public static final String PROCESS_PART_REPORT = "部分报工";
    public static final String PROCESS_ALL_REPORT = "全部报工";
    public static final String PROCESS_PARE_IN_STORE = "部分入库";
    public static final String PROCESS_ALL_IN_STORE = "全部入库";
    public static final String PROCESS_PART_OUT_STORE = "部分出库";
    public static final String PROCESS_ALL_OUT_STORE = "全部出库";



}
