package com.lans.scm.json;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.bean.Inventory;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class InventoryReportArg {
    private List<Integer> deptIds;
    private List<Integer> goodsTypeIds;
    private List<Integer> inventoryFlowTypes;
    private List<Integer> inventoryIds;
    private List<Integer> supplierIds;
    private List<String> dateRange;
    private Integer goodsId;

}
