package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.DeliveryType;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.common.YsType;
import com.lans.scm.json.BuhuoPojo;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName order_item
 */
@TableName(value ="order_item")
@Data
public class OrderItem implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 货品名称
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 货品规格
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     * 货品价格
     */
    @TableField(value = "goodsPrice")
    private String goodsPrice;

    /**
     * 货品编码
     */
    @TableField(value = "goodsCode")
    private String goodsCode;



    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;


    /**
     * 货品ID
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 订单量
     */
    @TableField(value = "orderCount")
    private String orderCount;

    /**
     * 验收时间
     */
    @TableField(value = "ysTime")
    private  String ysTime;


    @TableField(value = "inventoryZyIds")
    private  String inventoryZyIds;


    @TableField(value = "deliveryType")
    private  Integer deliveryType = DeliveryType.NOSETTING;
    /**
     * 订单ID
     */
    @TableField(value = "orderId")
    private Long orderId;

    //订货单位id
//    @TableField(value = "orderUnitId")
//    private Integer orderUnitId;


    /**
     * 一对一采购验收单使用
     * 总部采购验收详单------总部采购详单
     * 门店采购验收详单-----总部采购详单
     */
    @TableField(value = "relationItemId")
    private Long relationItemId;



    /**
     * 更改时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 商品类别
     */
    @TableField(value = "goodsType")
    private String goodsType;



    /**
     * 更改人
     */
    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 订货单位
     */
    @TableField(value = "unit")
    private String unit;

    /**
     * 电子秤验收单位----验收单位
     */
    @TableField(value = "unit_weight")
    private String unitWeight;
    /**
     * 订货单位/验收单位
     */
    @TableField(value = "ratio")
//    private float ratio =1;
    private BigDecimal ratio =BigDecimal.ONE;
    /**
     * 验收图片
     */
    @TableField(value = "image64")
    private String image64;
    /**
     * 实收量
     */
    @TableField(value = "actualCount")
    private String actualCount;

    /**
     * 称重数量
     * 下单1条,实收2条,称重数量是3斤----2条-----电子秤单位是3斤
     */
    @TableField(value = "weightCount")
    private String weightCount;
    /**
     * 实收单价
     */
    @TableField(value = "actualPrice")
    private String actualPrice;

    /**
     * 订单的类别
     */
    @TableField(value = "orderType")
    private Integer orderType;



    /**
     * 下级子订单id
     * 数组形式,orderids
     */
    @TableField(value = "subids")
    private String subids;

    /**
     * 门店id
     */
    @TableField(value = "mdId")
    private int mdId;

    /**
     * 这个详单的状态---对应OrderItemState
     */
    @TableField(value = "state")
    private int state = OrderItemState.INIT;


    /**
     * 当前对账单价
     */
    @TableField(value = "dzPrice")
    private String dzPrice ;

    /**
     * 配送数量
     */
    @TableField(value = "psCount")
    private String psCount ;



    /**
     * 供应商id
     */
    @TableField(value = "supplierId")
    private int supplierId;






    /**
     * 总部供应商的id-----门店下单--->对应配送中心id---->配送中心对应总部供应商id
     */
    @TableField(value = "supplierId2")
    private int supplierId2;
    /**
     * 总部供应商的报价---就是进价
     */
    @TableField(value = "goodsPrice2")
    private String goodsPrice2;



    /**
     * 运输方式:直送,代送---档口,门店下单给配送中心--->是配送中心自己送呢还是配送中心转发出去让总部供应商送呢
     */
    @TableField(value = "goodsSource")
    private int goodsSource = GoodsSourceType.WAREHOUSE;


    /**
     * 是否是日询价
     */
    @TableField(value = "dailyXj")
    private boolean dailyXj;


    /**
     * 采购id
     */
    @TableField(value = "cgId")
    private int cgId;

    @TableField(value = "deptId")
    private long deptId;

    @TableField(value = "money")
    private BigDecimal money;

    @TableField(value = "baseOrderCount")
    private BigDecimal baseOrderCount;

    @TableField(value = "baseActualCount")
    private BigDecimal baseActualCount;

    @TableField(value = "basePrice")
    private BigDecimal basePrice;

//   //当前下单的是否是主计量单位
//    @TableField(value = "baseUnitFlag")
//    private boolean baseUnitFlag = true;
//当前货品是否支持多单位
    @TableField(value = "multiUnit")
    private boolean multiUnit;



    @TableField(value = "baseUnitName")
    private String baseUnitName;

    /**
     * 预计到货时间
     */
    @TableField(value = "plainTime")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private java.util.Date plainTime;

    @TableField(value = "purchaseItemId")
    private Long purchaseItemId;

    /**
     *
     * 实质含义是:直耗商品与仓库商品
     *
     * 是否是日配:针对的是小程序端下的订单
     * 日配:电子秤称重后,不进入门店的仓库
     * 不是日配:电子秤称重后,进入门店的仓库
     */
    @TableField(value = "daycare")
    private boolean daycare;

    /**
     * 当前的库存数量
     */
    @TableField(exist = false)
    private String storeCount;

    /**
     * 有几家店定这个货了
     */
    @TableField(exist = false)
    private String mdCount;

    /**
     * 门店名称
     */
    @TableField(exist = false)
    private String temp_shopName;

    @TableField(exist = false)
    private BigDecimal averagePrice;

    /**
     * 订单金额
     */
    @TableField(exist = false)
    private String sum;






    @TableField(exist = false)
    private int placeOrderCount;



    @TableField(exist = false)
    private String orderCountWithRaio;

    /**
     * 价格是财务单位---单位最小的价格
     * 1条鱼5斤    单价:6元/斤
     * 下单2条鱼---订货也是10斤-----订货金额是:60元
     * 订货单价就是:  30元/斤
     *
     */
    @TableField(exist = false)
    private String dhGoodsPrice;

    /**
     * 分拣信息
     */
    @TableField(exist = false)
    private OrderItemFj fjInfo;

    /**
     * 实收金额
     */
    @TableField(exist = false)
    private String actualSum;

    @TableField(exist = false)
    private Goods goods;




    /**
     * 达成率: 订单金额/实际收货金额
     */
    @TableField(exist = false)
    private String percentSumMatch;

    /**
     * 金额占比:一段周期内,此货品针对所有货品验收金额的占比
     */
    @TableField(exist = false)
    private String percentActualSum;

    /**
     * 对账备注
     */
    @TableField(exist = false)
    private String dzPs;

    @TableField(exist = false)
    private String mdName;
    @TableField(exist = false)
    private String mdLinkman;
    @TableField(exist = false)
    private String mdLinMobile;

    /**
     * 对账状态---临时的---供应商,门店,采购--都可使用
     */
    @TableField(exist = false)
    private int dzState;


    @TableField(exist = false)
    private String buhuoCount; //库存不够进行补货

    /**
     * 分拣匹配进度
     */
    @TableField(exist = false)
    private String matchProgressFj;


    /**
     *对应对账单的类型---对应OrderItemDzType
     */
    @TableField(exist = false)
    private int orderItemDzType;

    @TableField(exist = false)
    private XyItem xyItem;

    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;


    /**
     * 物料属性
     * 1:自加工,2:外加工,3:销售,采购
     */
    @TableField(value = "materialTypes")
    private String materialTypes;

    @TableField(value = "ptId")
    private Long ptId;

    @TableField(value = "saleType")
    private Integer saleType;


//    @TableField(value = "lyCount")
//    private BigDecimal lyCount;

    @TableField(value = "sn")
    private boolean sn;

    /**
     * 差异发起方
     */
    @TableField(exist = false)
    private int cyStarter;


    /**
     * 分拣人id
     */
    @TableField(exist = false)
    private int fjUserId;

    /**
     * 分拣单id
     */
    @TableField(exist = false)
    private int fjId;



    /**
     * 供应商名称
     */
    @TableField(exist = false)
    private String temp_supplierName;

    @TableField(exist = false)
    private String supplierName;

    @TableField(exist = false)
    private String actualMoney;

    @TableField(exist = false)
    private String orderCode;

    @TableField(exist = false)
    private String supplierName2;

    /**
     * 门店分拣信息
     */
    @TableField(exist = false)
    private OrderItemFj itemFj;
    /**
     * 出库信息
     */
    @TableField(exist = false)
    private OrderItemChuku itemChuku;

    /**
     * 是否可替换供应商
     */
    @TableField(exist = false)
    private boolean replaceSupplier = true;





    /**
     * 多供应商时的id
     */
    @TableField(exist = false)
    private List<Integer> list_supplierIds;

    /**
     * 多采购员
     */
    @TableField(exist = false)
    private List<Integer> list_cgIds;

    /**
     * 虚拟构建时候,会合单,这里指合单的详单id
     */
    @TableField(exist = false)
    private String list_hb_oi_ids;


    @TableField(exist = false)
    private String dept_name;






    @TableField(exist = false)
    private InventoryItems inventoryItems;



    @TableField(exist = false)
    private BuhuoPojo buhuoPojo;


    /**
     * 门店-订单量
     * 龙湖店-2,平阳银泰店-3
     */
    @TableField(exist = false)
    private String list_md_count_info;



    /**
     * 仓库名称
     */
    @TableField(exist = false)
    private String inventoryName;



    // mrp计算用到的字段
    @TableField(exist = false)
    private int inventoryId;


    @TableField(exist = false)
    private BigDecimal inventoryCount;

    @TableField(exist = false)
    private BigDecimal inventoryZyCount = new BigDecimal("0");//当前物料或者部件----库存的占用量

    @TableField(exist = false)
    private BigDecimal inventoryAvailableCount = new BigDecimal("0");//当前物料或者部件----库存可用量

    @TableField(exist = false)
    private BigDecimal suggestProcessCount = new BigDecimal("0");//建议生产量
    @TableField(exist = false)
    private BigDecimal suggestPurchaseCount = new BigDecimal("0");//建议采购量


    @TableField(exist = false)
    private List<OrderItem> list_children;

    @TableField(exist = false)
    private List<GoodsUnit> list_units;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}