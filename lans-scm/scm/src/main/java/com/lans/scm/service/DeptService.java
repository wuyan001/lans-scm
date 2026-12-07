package com.lans.scm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.Dept;

import java.util.List;

/**
* @author HP
* @description 针对表【dept(部门)】的数据库操作Service
* @createDate 2024-01-25 16:14:20
*/
public interface DeptService extends IService<Dept> {

    public String queryFullDeptNames(long deptId);
    public List<Dept> query_sub_dks(long deptId);
//    public List<Dept> queryAllMD(long deptId);
    public List<Dept> queryAllMDByEnterId(int enterpriseId);
    public Dept querySuperDept(long deptId);
    public Dept queryUpperMD(long deptDKId);
    public Dept queryMdByUid(long uid);
    public List<Dept> queryAllSubDepts(long deptId);

    List<Dept> getByType(int type, int enterpriseId);
    List<Integer> getDeptIdsByTypes(int enterpriseId, int ...deptTypes);
    Dept getPszxDept(int enterpriseId);

}
