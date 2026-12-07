package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.User;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.DeptService;
import com.lans.scm.mapper.DeptMapper;
import com.lans.scm.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
* @author HP
* @description 针对表【dept(部门)】的数据库操作Service实现
* @createDate 2024-01-25 16:14:20
*/
@Service
public class DeptServiceImpl extends ServiceImpl<DeptMapper, Dept> implements DeptService{

    @Autowired
    DeptMapper deptMapper;
    @Autowired
    UserService userService;

    /**
     * 1.查询当前部门及他的所有上级部门
     */
    @Override
    public String queryFullDeptNames(long deptId){
        List<String> list_names = new ArrayList<>();
        querySuperNames(list_names, deptId);
        return  String.join(",", list_names);

    }
    private void querySuperNames( List<String> list_names,long deptId){
        Dept dept = getById(deptId);
        list_names.add(0, dept.getDeptName());
        if (dept.getParentId() != 0){
            querySuperNames(list_names,dept.getParentId());
        }
    }

    /**
     * 2.查询当前门店下的所有档口
     */
    @Override
    public List<Dept> query_sub_dks(long deptId){
        List<Dept> list = new ArrayList<>();
        query_sub(deptId, list);
          return list;
    }
    private void query_sub(long parentId,List<Dept> list){
        Dept dept = getById(parentId);
        if (dept.getType() == DeptType.MD){
            List<Dept> list_dept = list(new QueryWrapper<Dept>().eq("parent_id", parentId));
            list_dept.forEach(item ->{
                query_sub(item.getId(),list);
            });
        }else if (dept.getType() == DeptType.DK){
            list.add(dept);
        }
    }
    /**
     * 3.查询总店下的所有门店
     */
//    @Override
//    public List<Dept> queryAllMD(long deptCgId) {
//        //查到最上层
//        Dept dept = querySuperDept(deptCgId);
//        //查询顶层下的所有节点
//        List<Dept> list = deptMapper.queryAllChildrenDepts(dept.getId());
//        return  list.stream().filter(item -> item.getType() == DeptType.MD).toList();
//    }

    @Override
    public List<Dept> queryAllMDByEnterId(int enterpriseId) {
        List<Dept> list = list(new QueryWrapper<Dept>().eq("enterpriseId", enterpriseId).eq("type", DeptType.MD));
        return list;
    }

    /**
     * 查找最上层的部门--查找总店
     * @param deptCgId
     * @return
     */
    @Override
    public   Dept querySuperDept(long deptCgId){
        Dept dept = getById(deptCgId);
        if (dept.getParentId() != 0 ){
           return querySuperDept(dept.getParentId());
        }else{
            return dept;
        }
    }

    /**
     * 4.查询上方的门店--临近上方的门店
     */
    @Override
    public Dept queryUpperMD(long deptDKId) {
        if (deptDKId == 0 ){ //查到总店--也没有查到
            return  null;
        }
        Dept dept = getById(deptDKId);
        if (dept.getType() == DeptType.MD){
            return  dept;
        }else{
            return  queryUpperMD(dept.getParentId());
        }

    }

    @Override
    public Dept queryMdByUid(long uid) {
        User user = userService.getById(uid);
        if (user.getDeptId() == null) {
            return null;
        }
        return queryUpperMD(user.getDeptId());
    }

    /**
     * 5.查找下属所有部门
     */
    @Override
    public List<Dept> queryAllSubDepts(long deptId) {
        List<Dept> list = deptMapper.queryAllChildrenDepts(deptId);
        return list;
    }

    @Override
    public List<Dept> getByType(int type, int enterpriseId) {
       return  list(new QueryWrapper<Dept>().eq("type", type).eq("enterpriseId", enterpriseId));
    }



    @Override
    public List<Integer> getDeptIdsByTypes(int enterpriseId, int... deptTypes) {
        if (deptTypes ==null || deptTypes.length == 0){
            return List.of();
        }else{
            List<Integer> dpetIds = Arrays.stream(deptTypes).distinct().boxed().toList();
            List<Dept> list = lambdaQuery().eq(Dept::getEnterpriseId, enterpriseId).in(Dept::getType,dpetIds ).list();
            return  list.stream().map(Dept::getId).toList();
        }
    }

    @Override
    public Dept getPszxDept(int enterpriseId) {
        Dept dept_pszx = getOne(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getEnterpriseId, enterpriseId)
                .eq(Dept::getType, DeptType.PSZX));
        return dept_pszx;
    }

}




