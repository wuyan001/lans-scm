package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 *
 * @TableName pretaskbom
 */
@TableName(value = "pretaskbomitem")
@Data
public class PretaskbomItem {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     *
     */
    @TableField(value = "ptId")
    private Long ptId;
    @TableField(value = "ptmId")
    private Long ptmId;

    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "originGoodsId")
    private Integer originGoodsId;

    /**
     * 拆分替换：所属原始行(锚点)id----NULL表示原始行本身
     * 可替换节点(hasReplace=true)拆分数量给多个物料时,每个额外物料对应一行,replaceGroupId指向原始行id
     */
    @TableField(value = "replaceGroupId")
    private Long replaceGroupId;


    /**
     * 默认bom中的货品id---当替换后--goodsId会替换成新的货品ID--所以这里保留旧的goodsId
     * 不用下面这个也可以找到替换的-----因为寻找替换逻辑是:先找到bomItemId--然后依据bomItemId寻找替换物
     */
//    @TableField(value = "defaultGoodsId")
//    private Integer defaultGoodsId;

    /**
     * 总任务量
     */
    @TableField(value = "taskCount")
    private BigDecimal taskCount;

    /**
     *
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     *
     */
    @TableField(value = "unit")
    private String unit;

    /**
     * 当前表中层级的父级ID
     */
    @TableField(value = "pid")
    private Long pid;

    /**
     *
     */
    @TableField(value = "spec")
    private String spec;

    //注意:设置为hasChildren--前端无法显示树形结构
    @TableField(value = "hasNodes")
    private boolean hasNodes;


    @TableField(value = "hasReplace")
    private boolean hasReplace;

    @TableField(value = "level")
    private int level;







    @TableField(value = "materialTypes")
    private String materialTypes;

    @TableField(value = "sn")
    private boolean sn;

    @TableField(value = "bomItemIdPath")
    private String bomItemIdPath;
    @TableField(value = "bomItemRatio")
    private String bomItemRatio;




    @TableField(exist = false)
    private List<PretaskbomItem> children;

    @TableField(exist = false)
    private List<Long> childrenIds;


//    @TableField(exist = false)
//    private BigDecimal countTotalTask;//虚拟合并后----当前部件的总任务量----多任务合并后

    @TableField(exist = false)
    private BigDecimal lyCount = new BigDecimal("0");//当前领用的

    @TableField(exist = false)
    private BigDecimal requireCount = new BigDecimal("0");//需求量---要生产的量----当前任务量
    @TableField(exist = false)
    private BigDecimal purchaseCount;//物料的话,是采购量

    @TableField(exist = false)
    private BigDecimal upperSockedCount = new BigDecimal("0");//由于上级使用了库存或者已经下了单的---导致这个部件或者物料----少需要的数量

    @TableField(exist = false)
    private BigDecimal inventoryCount;//库存量



    @TableField(exist = false)
    private BigDecimal purchaseInTransitCount = new BigDecimal("0");//采购在途量

    @TableField(exist = false)
    private BigDecimal purchaseInTransitZyCount = new BigDecimal("0");//采购在途占用量




    @TableField(exist = false)
    private BigDecimal taskPushedCount = new BigDecimal("0");//已下推的任务量----不包含领用的-------部件
    @TableField(exist = false)
    private BigDecimal taskLyCount = new BigDecimal("0");//下推任务中领用的数量----------部件

    @TableField(exist = false)
    private BigDecimal inventoryZyCount = new BigDecimal("0");//当前物料或者部件----库存的占用量

    @TableField(exist = false)
    private BigDecimal inventoryCanUseCount = new BigDecimal("0");//库存可用量-----最小为0---不可为负数---计算时可以是负数


    @TableField(exist = false)
    private List<Goods> list_replace_goods;

    /**
     * 该可替换节点已经拆分出去的物料行(不含原始行自身)----虚拟字段,不落库
     */
    @TableField(exist = false)
    private List<PretaskbomItem> list_replace_items;

    /**
     * 该可替换节点的原始总量(原始行+已拆分行数量之和)----虚拟字段,不落库
     */
    @TableField(exist = false)
    private BigDecimal originTaskCount;

    @TableField(exist = false)
    private Integer replaceGoodsId;
}
























