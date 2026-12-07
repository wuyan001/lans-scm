package com.lans.scm.json;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.Supplier;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ReportInfoPojo {
    private List<Dept> list_md;
    private List<Dept> list_ps = new ArrayList<>();
    private List<Dept> list_jgzx = new ArrayList<>();
    private List<Inventory> list_inventory_mds;
    private List<Inventory> list_inventory_pszx;
    private List<Inventory> list_inventory_jgzx;
    private List<Goodstype> list_goodsType;
    private List<Supplier> list_suppliers_mds;
    private List<Supplier> list_suppliers_pszx;

}
