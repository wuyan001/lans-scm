package com.lans.scm.json;

import com.lans.scm.bean.Dept;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class DeptOptionPojo {
    private List<Dept> list_application_depts = new ArrayList<>(); //可申购的 部门
    private List<Dept> list_owner_depts= new ArrayList<>();//可拥有的部门
    private List<Dept> list_settlement_depts= new ArrayList<>();//可结算你的部门
}
