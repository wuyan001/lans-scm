package com.lans.scm.json;

import lombok.Data;

@Data
public class InventoryItemReportPojo {
    
    private  String goodsName;
    private  String goodsSpec;
    private  String goodsUnit;
    private  String count_store; //验收入库
    private  String count_ysrk; //验收入库
    private  String count_pick; //领料出库
    private  String count_pd_add; //盘盈
    private  String count_pd_sub; //盘亏
    private  String count_tuihuo; //退货
    //周转率
    private String rate_turnover;//仓库周转率 = 累计出库金额 / ((期初金额+期末金额)/2)
}
