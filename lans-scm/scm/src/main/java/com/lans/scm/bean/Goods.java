package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.common.SaleTypes;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName goods
 */
@TableName(value ="goods")
@Data
public class Goods implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    /**
     * 名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 编码
     */
    @TableField(value = "code")
    private String code;

    /**
     * HYC外部业务编码
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField(value = "hycCode")
    private String hycCode;

    /**
     * 简拼
     */
    @TableField(value = "jp")
    private String jp;

    /**
     * 类别id
     */
    @TableField(value = "goodsTypeId")
    private Integer goodsTypeId;



    /**
     * 类别路径
     */
    @TableField(value = "goodsTypePath")
    private String goodsTypePath;

    /**
     * 保质期(天数)
     */
    @TableField(value = "expiration")
    private float expiration;

    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private java.util.Date createTime;

    /** 更新时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private java.util.Date updateTime;


    /** 创建者 **/
    @TableField(value = "create_by",fill = FieldFill.INSERT)
    private String createBy;

    /** 更新者 **/
    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 序号
     */
    @TableField(value = "order_num")
    private Integer order_num;

    /**
     * 税率
     */
    @TableField(value = "taxrate")
    private String taxrate;

    /**
     * 加工说明(process-instruction)
     */
    @TableField(value = "pi")
    private String pi;

    /**
     * 存储方式(storage-mode)
     */
    @TableField(value = "sm")
    private String sm;

    /**
     * 物料属性
     * 1:自加工,2:外加工,3:销售,采购
     */
    @TableField(value = "materialTypes")
    private String materialTypes;

    /**
     * 是否是日配商品
     * 日配的话---小程序下单---》电子秤称重----》这个商品不入门店库存---》自动生成一个单据，这个单据相当于出库---需要入库的时候---空入空出了一下
     */
    @TableField(value = "daycare")
    private boolean daycare;


    /**
     *  条码
     */
    @TableField(value = "barCode")
    private String barCode;



    /**
     * 规格
     */
    @TableField(value = "spec")
    private String spec;


    @TableField(value = "fullSpec")
    private String fullSpec;




//    @TableField(value = "spuId")
//    private Long spuId;

//    @TableField(value = "spuSpecs")
//    private String spuSpecs;

    @TableField(value = "spuProduct")
    private boolean spuProduct;

    @TableField(value = "pid")
    private Integer pid; //spu的id

    @TableField(value = "optionValueIds")
    private String optionValueIds;

    /**
     * 工时
     */
    @TableField(value = "workHour")
    private BigDecimal workHour;

    /**
     * 是否有序列号
     */
    @TableField(value = "sn")
    private boolean sn;



    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;

    /**
     * 是否是多计量
     * 1.有多个单位
     * 2.并且多个单位中---既有称重的单位,又有非称重的单位
     * 满足上述条件--才是多计量(双单位)
     */
    @TableField(value = "multiUnit")
    private boolean multiUnit;



    /**
     * 实际这里就是product
     * 1.产成品  3.半成品  5:其他
     * 2.配件---4.赠品----是销售时候动态创建的
     */
    @TableField(value = "saleType")
    private Integer saleType = SaleTypes.CCP; //这里应当是物料属性--product----配件和赠品是销售单中动态设置的

    /**
     * 单价
     */
    @TableField(exist = false)
    private String price="0"; //如果为空，在有些计算的地方就会报错---后续处理


    @TableField(exist = false)
    private Long tempId; //创建销售订单----配件时使用----
    @TableField(exist = false)
    private Long tempPid; //创建销售订单----配件时使用----

    /**
     * 状态（1正常 0停用）
     */
    @TableField(value = "status")
    private Integer status;
    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    /**
     * 商品对应的单位
     */
    @TableField(exist = false)
    private List<GoodsUnit> list_units;

    /**
     * 标准单位
     */
    @TableField(exist = false)
    private String unit_base;


    @TableField(exist = false)
    private boolean daycareCus = false;


    /**
     * 订货单位/验收单位
     */
    @TableField(exist = false)
    private BigDecimal ratio =BigDecimal.ONE;

    /**
     * 采购单位
     */
    @TableField(exist = false)
    private String unit_weight;

    /**
     * 订货单位
     */
    @TableField(exist = false)
    private String unit_order;


//    @TableField(exist = false)
//    private GoodsSpu goodsSpu;


    @TableField(exist = false)
    private String inventoryCount;


    /**
     * 验收单位---电子秤用的单位
     */
    @TableField(exist = false)
    private String unit_ys;

//    @TableField(exist = false)
//    private Integer orderUnitId;


    @TableField(exist = false)
    private String materialTypesStr;

    /**
     * 财务单位
     */
    @TableField(exist = false)
    private String unit_fina;

    /**
     * 当前使用的单位
     */
    @TableField(exist = false)
    private String unit_curr;

    /**
     * 订货数量
     */
    @TableField(exist = false)
    private BigDecimal order_count;

    //配件品时候使用
    @TableField(exist = false)
    private BigDecimal countRatio;




    @TableField(exist = false)
    private BigDecimal sum;

    @TableField(exist = false)
    private BigDecimal totalNestedWorkHour;


    /**
     * 对应的类别
     */
    @TableField(exist = false)
    private String goodsType;

    /**
     * 标准单位id---回传时携带
     */
    @TableField(exist = false)
    private int unit_base_id;

    @TableField(exist = false)
    private int goodsSource = GoodsSourceType.WAREHOUSE;



    /**
     * 是否收藏了
     * 0:未收藏
     * 1:已收藏
     */
    @TableField(exist = false)
    private boolean favourite;


    /**
     * 是否是配送中心供应
     * 0:不是
     * 1:是
     */
    @TableField(exist = false)
    private boolean pszxgoods;


    /**
     * 涉及到的供应商id
     */
    @TableField(exist = false)
    private List<Integer> list_supplier_ids;

    @TableField(exist = false)
    private List<Integer> list_mdSupplier_ids;

    @TableField(exist = false)
    private List<Integer> list_zbSupplier_ids;

    /**
     * 临时使用供应商Id---更换供应商时使用---小程序上传上来的id
     */
    @TableField(exist = false)
    private int supplierId;

    /**
     * 针对门店，小程序下发的供应商名称---正常应当是一个名称
     * 要是一个本地供应商对应对家门店的话，这里就是多个名称
     */
    @TableField(exist = false)
    private String supplierName;

    @TableField(exist = false)
    private boolean hasBom;



    @TableField(exist = false)
    private static final long serialVersionUID = 1L;

    @TableField(exist = false)
    private List<GoodsSaleAttach> listSaleAttachGoods;

    @TableField(exist = false)
    private List<Goods> listSaleAttachGoods2;

    @TableField(exist = false)
    private List<Goods> list_skus;

}