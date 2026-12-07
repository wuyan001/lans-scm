package com.lans.scm.json.mobile;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.Supplier;
import lombok.Data;

import java.util.List;

@Data
public class DeptSuppliersBean {
    private Dept dept;
    private Supplier supplier;
    private Order order;
    private OrderPojo orderPojo;
    private List<Supplier> list_suppliers;
}
