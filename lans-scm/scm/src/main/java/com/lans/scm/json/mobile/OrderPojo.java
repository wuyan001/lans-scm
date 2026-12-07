package com.lans.scm.json.mobile;

import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.Supplier;
import lombok.Data;

import java.util.List;

/**
 * 门店单据---由档口单据整合完成
 */
@Data
public class OrderPojo{
    //门店名称
    private  String mdName;
    //门店id
    private long mdId;
    //门店联系人
    private String linkman;
    //门店联系人电话
    private String linkmanmobile;
    //订货金额
    private String sum;
    //进货金额
    private String sum2;
    //单据数量
    private  String count_order;

    //这个单据是否是配送中心的订单
    private boolean isPszx;


    //这个单据是否是配送中心的代送单据
    private boolean exterpurchase;
    //是否已处理(配了供应商等操作---都可以使用)
    private boolean isHandler;
    //是否需要每日询价
    private boolean dailyXj = false;
    //询价是否结束
    private boolean xjEnd;

    //门店数量
    private  String count_md;
    //供应商数量
    private  String count_supplier;
    //到货日期
    private  String plainTime;
    //单据的时间跨度
    private  String timeLength;
    //当前单据的供应商
    private  String supplierName;
    private  String supplierName2;
    //当前单据的供应商的id--或者总部供应商的id
    private  int supplierId;
    private  int supplierId2;
    //单据的各种状态---不是固定唯一的状态
    private String state;
    private  int orderType;

    //详单数量
    private  String count_orderitem;

    //订单id
    private long orderId;

    private String goodsTypeName;



    /**
     * 单据下的供应商:这个单据会拆分给几个供应商
     */
    private List<Supplier> list_suppliers;
    //当前单据下的合并时的orderid
    private String list_hb_order_ids;

    //详单
    private  List<OrderItem> list_orderitems;

}




















