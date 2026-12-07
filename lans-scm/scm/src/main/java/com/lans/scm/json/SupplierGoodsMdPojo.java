package com.lans.scm.json;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Goods;
import com.lans.scm.bean.Supplier;
import com.lans.scm.bean.SupplierGoods;
import lombok.Data;

import java.util.List;

@Data
public class SupplierGoodsMdPojo {
    private Goods goods;
    private Supplier supplier;
    private SupplierGoods supplierGoods;
    private List<Dept> list_mds;
}
