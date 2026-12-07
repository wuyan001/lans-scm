package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.OrderState;
import com.lans.scm.common.YsType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName order
 */
@TableName(value ="orders")
@Data
public class Order implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 创建时间
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private java.util.Date createTime;

    /**
     * 编码
     */
    @TableField(value = "code")
    private String code;

    /**
     * 订单种类
     */
    @TableField(value = "count")
    private String count;

    /**
     * 是否经过询价后的单据
     */
    @TableField(value = "dailyXj")
    private boolean dailyXj;


    /**
     * 下级子订单id
     * 数组形式,orderids
     */
    @TableField(value = "subids")
    private String subids;

    /**
     * 是否已出库：配送中心出库，门店领料出库
     */
//    @TableField(value = "shipped")
//    private boolean shipped;

    @TableField(value = "orderChukuId")
    private Long orderChukuId;

    /**
     * 是否已入库：门店验收单
     */
//    @TableField(value = "inbound")
//    private boolean inbound;

    @TableField(value = "orderRukuId")
    private Long orderRukuId;

    /**
     * 是否生成派送单
     */
//    @TableField(value = "deled")
//    private boolean deled;

    /**
     * 预计到货时间
     */
    @TableField(value = "plainTime")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private java.util.Date plainTime;

    /**
     * 联系人
     */
    @TableField(value = "linkman")
    private String linkman;

    /**
     * 所属部门id
     */
    @TableField(value = "deptId")
    private long deptId;
    /**
     * 所属部门门店id
     */
    @TableField(value = "mdId")
    private long mdId;

    /**
     * 门店与总部是否有结算关系----
     * 有的话,门店自己付钱,入门店自己的仓库
     * 没有的话,就是总部付钱,入总部的昂库
     */
    @TableField(value = "md2ZbSettleFlag")
    private boolean md2ZbSettleFlag = true;
    /**
     * 供应商id
     */
    @TableField(value = "supplierId")
    private int supplierId;

    /**
     * 代送时总部供应商id
     */
    @TableField(value = "supplierId2")
    private int supplierId2;

    /**
     * 供应商名称
     */
    @TableField(value = "supplierName")
    private String supplierName;

    /**
     * 代送时总部供应商名称
     */
    @TableField(value = "supplierName2")
    private String supplierName2;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 联系人电话
     */
    @TableField(value = "likmanmobile")
    private String likmanmobile;

    /**
     * 下单人id
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 下单人部门
     */
    @TableField(value = "deptName")
    private String deptName;

    /**
     * 下单人
     */
    @TableField(value = "createBy")
    private String createBy;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;
    /**
     * 订单不是一对一的,是一对多或者多对1---状态复杂
     * 订单状态
     * 0:待提交----------移动端使用的
     * 1:已提交(待审核)
     * 2:已审核(已通过)
     * 3:已撤回
     * 4:已驳回
     * 订单进度---审核之后的状态
     * 5:待采购---采购未审核--订单已审核后
     * 6:接单中--供应商
     * 7:分拣中--供应商
     * 8:分拣中
     * 9:配送中
     * 10.分拣中
     * 11.已入库
     */
    @TableField(value = "state")
    private int state = OrderState.INIT;


    /**
     * 订单类型：
     * 1、档口订单
     * 2.门店订单(合起来后的)
     * 3.采购单(门店单合起来的)
     * 4.供应商订单
     * 5.门店配送单(验收app使用的)
     * 6.档口配送单(验收app使用的)
     */
    @TableField(value = "type")
    private Integer type;

    @TableField(value = "orderReconcileId")
    private Long orderReconcileId;



    /**
     * 验收订单时候使用---指的是他的上一级采购订单----是一一对应的
     */
//    @TableField(value = "pid")
//    private Long pid;

    /**
     * 更新人
     */
    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private  String updateBy;

    /**
     * 验收时间
     */
    @TableField(value = "ysTime")
    private  String ysTime;

    /**
     * 对账状态
     */
    @TableField(value = "dzTime")
    private  String dzTime;


    @TableField(value = "money")
    private BigDecimal money;

    @TableField(value = "ysType")
    private int ysType = YsType.INIT;

//    @TableField(value = "mrpId")
//    private  Long mrpId;
//
//    @TableField(value = "mrpCode")
//    private  String mrpCode;


    /** 更新时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private java.util.Date updateTime;



    /**
     * 单据是否可以关闭
     */
    @TableField(exist = false)
    private  boolean temp_close;


    @TableField(exist = false)
    private List<OrderItem> list_items;

//    @TableField(exist = false)
//    private List<Goods> list_goods;

    @TableField(exist = false)
    private List<OrderItem> list_items_daycare;
    /**
     * 金额
     */
    @TableField(exist = false)
    private String sum;

    /**
     * 分拣匹配进度
     */
    @TableField(exist = false)
    private String matchProgressFj;

    /**
     * 已出库的数量
     */
    @TableField(exist = false)
    private long countChuKu;



    @TableField(exist = false)
    private String actualSum;

    @TableField(exist = false)
    private int placeOrderCount;

    @TableField(exist = false)
    private String percentActualSum;

    @TableField(exist = false)
    private String dzSum;


    /**
     * 某一个商品的数量
     */
    @TableField(exist = false)
    private String count_goods_total;

    /**
     * 门店
     */
    @TableField(exist = false)
    private String mdName;

    /**
     * 已下发的数量
     */
    @TableField(exist = false)
    private long count_weight;



    /**
     * 已验收的数量
     */
    @TableField(exist = false)
    private long count_weight_back;

    /**
     * 一对一采购验收单使用
     * 总部采购验收详单------总部采购详单
     * 门店采购验收详单-----总部采购详单
     */
    @TableField(value = "relationId")
    private Long relationId;

    /**
     * 已核对的数量
     */
    @TableField(exist = false)
    private long count_dz_hd;
    /**
     * 有差异的数量
     */
    @TableField(exist = false)
    private long count_dz_cy;

    /**
     * 总的差异量---包含供应商的,采购方的,门店方的
     */
    @TableField(exist = false)
    private long count_dz_cy_all;

    /**
     * 一个标题--即可表示门店名称,也可表示供应商名称
     */
    @TableField(exist = false)
    private String djTitle;


    @TableField(exist = false)
    private int dzState;


    /**
     * 门店地址
     */
    @TableField(exist = false)
    private String address;

    /**
     * 订单类型--string类型
     */
    @TableField(exist = false)
    private String type_str;

    /**
     * 这个单据会拆分给几个供应商
     */
    @TableField(exist = false)
    private List<Supplier> list_suppliers;





    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}