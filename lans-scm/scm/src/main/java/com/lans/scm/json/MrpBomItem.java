package com.lans.scm.json;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class MrpBomItem {
    private Integer goodsId;
    private  String goodsName;
    private String unit;
    private String spec;
    private String spuspecs;
    private Long pid;
    private Long id;
    private  BigDecimal taskCount;//任务量
    private  BigDecimal upperTaskFinishCount = new BigDecimal("0");//任务量2----就是将上级的库存+上级已下推的数量
    private  BigDecimal inventoryCount;//库存量
    //需求量:要不是0,要不就是库存(不能超过最大任务量)
    //因为mrp的结果--只下发一次
    private BigDecimal requiredCount;
    private BigDecimal lyCount;//领用量

    //储备数量----上级可用的库存数量+上级的已下推的数量+自己的库存数量+自己的已下推数量
    private BigDecimal stockedCount;
    private BigDecimal producedCount;//已完工数量
    private BigDecimal availableCount;//可用量
    private BigDecimal purchaseCount;//采购量
    private BigDecimal transitCount;//在途量
    private BigDecimal transitUsageCount;//在途占用量
    private String bomItemIdPath;//
    private List<MrpBomItem> children;


}
