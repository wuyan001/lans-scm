package com.lans.scm.controller.system;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("dept")
public class DeptController {
//  @Autowired
//    DeptMapper deptMapper;

    @Autowired
    EnterpriseService enterpriseService;

    @Autowired
    DeptService deptService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsDaycareService goodsDaycareService;

    @GetMapping("/getDeptList")
    public Result getDeptList() {
        int enterPriseId = LansTools.getEnterPriseId();
        List<Dept> list = deptService.list(new QueryWrapper<Dept>().eq("enterpriseId", enterPriseId));
        return Result.success(list);
    }

    @GetMapping("/getDeptList_md")
    public Result getDeptList_md() {
        int enterPriseId = LansTools.getEnterPriseId();
        //1.先查找门店,然后再添加档口----可以将删除的门店过滤掉----改进
        List<Dept> list = deptService.list(new QueryWrapper<Dept>().eq("enterpriseId", enterPriseId)
                .and(wrapper -> wrapper.eq("type", DeptType.MD).or( ).eq("type", DeptType.DK)));
        return Result.success(list);
    }

    @GetMapping("/getMdList")
    public Result getMdList() {
        int enterPriseId = LansTools.getEnterPriseId();
        List<Dept> list = deptService.list(new QueryWrapper<Dept>().eq("enterpriseId", enterPriseId).eq("type", DeptType.MD));
//        List<Dept> list = deptService.list().stream().filter(item -> item.getType() == DeptType.MD).toList();
        return Result.success(list);
    }


    @GetMapping("/getMdList2")
    public Result getMdList2(@RequestParam(value = "deptId", required = false, defaultValue = "0") int deptId) {
        int enterPriseId = LansTools.getEnterPriseId();
        Dept dept = deptService.getById(deptId); //
        if (dept ==null || dept.getType() == DeptType.QY){//获取所有门店--deptId=0
            List<Dept> list = deptService.list(new QueryWrapper<Dept>().eq("enterpriseId", enterPriseId).eq("type", DeptType.MD));
            return Result.success(list);
        }else{//获取当个门店
            List<Dept> list = deptService.list(new LambdaQueryWrapper<Dept>().eq(Dept::getId, deptId));
            return  Result.success(list);
        }
    }




    @GetMapping("/getDkList")
    public Result getDkList(@RequestParam(value = "parentId", required = false, defaultValue = "0") Integer parentId) {

        QueryWrapper<Dept> query = new QueryWrapper<Dept>().eq("type", DeptType.DK).eq("enterpriseId", LansTools.getEnterPriseId());
        if (parentId > 0) {
            query.eq("parent_id", parentId);
        }
        List<Dept> list = deptService.list(query);
        list.forEach(item -> {
            Dept dept_parent = deptService.getById(item.getParentId());
            item.setParentDeptName(dept_parent == null ? "" : dept_parent.getDeptName());
        });
        list.sort(Comparator.comparing(Dept::getParentId));
        return Result.success(list);
    }

    @GetMapping("/getDkList2")
    public Result getDkList2(int deptId) {
        Dept dept = deptService.getById(deptId);
        if (dept.getType() == DeptType.MD){
            List<Dept> list = deptService.list(new LambdaQueryWrapper<Dept>().eq(Dept::getParentId, deptId).eq(Dept::getType, DeptType.DK));
            return  Result.success(list);
        }else{
            ArrayList<Dept> list = new ArrayList<>();
            list.add(dept);
            return  Result.success(list);
        }
    }

    /**
     * 门店，档口，配送中心，企业---都会进入到这里
     */
    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody Dept dept) {
        boolean addMode = dept.getId() == null ||dept.getId() == 0 ;
        int enterPriseId = LansTools.getEnterPriseId();
        dept.setEnterpriseId(enterPriseId);
        //绑定企业机构信息
        if (addMode && dept.getType() == DeptType.MD){
            Dept dept_qy = deptService.getByType(DeptType.QY, enterPriseId).get(0);
            dept.setParentId(dept_qy.getId());
        }
        deptService.saveOrUpdate(dept);
        //创建门店对应的仓库
        if (addMode && dept.getType() == DeptType.MD){ //新增时候-----区分门店,档口
            String ckName = dept.getDeptName()+"默认仓库";
            Inventory inventory = new Inventory();
            inventory.setInventoryName(ckName);
            inventory.setDeptId(dept.getId());
            inventory.setEnterpriseId(enterPriseId);
            inventoryService.save(inventory);






        }



        return Result.success();
    }

    @PostMapping("/delById")
    public Result delById(@RequestBody Dept dept) {
        return Result.success(deptService.removeById(dept.getId()));
    }



    @GetMapping("listDeptTree")
    public  Result listDeptTree(){
        List<Dept> list_result = new ArrayList<>();
        int enterPriseId = LansTools.getEnterPriseId();
        //先获取企业
        Dept dept_qy = deptService.getByType(DeptType.QY, enterPriseId).get(0);

        list_result.add(dept_qy);
        //获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        list_result.add(dept_pszx);

        //获取配送中心仓库
        List<Inventory> list_pszx_inventory = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_pszx.getId()));
        list_pszx_inventory.forEach(inventory -> {
            Dept dept_inventory = new Dept();
            dept_inventory.setId(-9998);
            dept_inventory.setInventoryId(inventory.getId());
            dept_inventory.setDeptName(inventory.getInventoryName());
            dept_inventory.setParentId(dept_pszx.getId());
            dept_inventory.setType(DeptType.CK);

            list_result.add(dept_inventory);
        });


        //获取采购中心
        Dept dept_cgzx = deptService.list(new LambdaQueryWrapper<Dept>().eq(Dept::getType, DeptType.CGZX).eq(Dept::getEnterpriseId,enterPriseId)).get(0);
        list_result.add(dept_cgzx);

        //获取加工中心
        Dept dept_processingCenter = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
        list_result.add(dept_processingCenter);
        //获取加工车间
        List<Dept> list_processworkshop = deptService.getByType(DeptType.ProcessingWorkshop, enterPriseId);
        list_result.addAll(list_processworkshop);
        //获取加工车间仓库
        List<Inventory> list_jgzx_inventory = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_processingCenter.getId()));
        list_jgzx_inventory.forEach(inventory -> {
            Dept dept_inventory = new Dept();
            dept_inventory.setId(-9996);
            dept_inventory.setInventoryId(inventory.getId());
            dept_inventory.setDeptName(inventory.getInventoryName());
            dept_inventory.setParentId(dept_processingCenter.getId());
            dept_inventory.setType(DeptType.CK);

            list_result.add(dept_inventory);
        });


        //获取门店
        List<Dept> list_md = deptService.getByType(DeptType.MD, enterPriseId);
        list_result.addAll(list_md);
        list_md.forEach(md->{

            //获取档口
            List<Dept> list_dk = deptService.list(new LambdaQueryWrapper<Dept>().eq(Dept::getParentId, md.getId()));
            list_result.addAll(list_dk);


            //获取门店仓库
            Inventory inventory = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, md.getId())).get(0);
            Dept dept_inventory = new Dept();
            dept_inventory.setDeptName(inventory.getInventoryName());
            dept_inventory.setParentId(md.getId());
            dept_inventory.setInventoryId(inventory.getId());
            dept_inventory.setId(-9997);
            dept_inventory.setType(DeptType.CK);
            list_result.add(dept_inventory);
        });



        return Result.success(list_result);

    }
    @GetMapping("listJgzxDept")
    public Result listJgzxDept(){
        int enterPriseId = LansTools.getEnterPriseId();
        List<Dept> list_result = new ArrayList<>();
        //获取加工中心
        Dept dept_processingCenter = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
        list_result.add(dept_processingCenter);
        //获取加工车间
        List<Dept> list_processworkshop = deptService.getByType(DeptType.ProcessingWorkshop, enterPriseId);
        list_result.addAll(list_processworkshop);
        return Result.success(list_result);
    }


    @GetMapping("getPszx")
    public Result getPszx(){
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        return  Result.success(dept_pszx);
    }
    @GetMapping("getProcessCenter")
    public Result getProcessCenter(){
        Dept dept_processcenter = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);
        return  Result.success(dept_processcenter);
    }
    @GetMapping("/getProcessWorkshop")
    public Result getProcessWorkshop(int deptId) {
        Dept dept = deptService.getById(deptId);
        if (dept.getType() == DeptType.ProcessingCenter){//加工中心
            List<Dept> list = deptService.list(new LambdaQueryWrapper<Dept>().eq(Dept::getParentId, deptId).eq(Dept::getType, DeptType.ProcessingWorkshop));
            return  Result.success(list);
        }else{
            ArrayList<Dept> list = new ArrayList<>();
            list.add(dept);
            return  Result.success(list);
        }
    }
    @GetMapping("getCaigou")
    public Result getCaigou(){
        Dept dept_pszx = deptService.getByType(DeptType.CGZX, LansTools.getEnterPriseId()).get(0);
        return  Result.success(dept_pszx);
    }


    @GetMapping("listGlobalDeptByDeptId")
    public Result listGlobalDeptByDeptId(int enterpriseId){
        List<Dept> list = deptService.list(new LambdaQueryWrapper<Dept>().eq(Dept::getEnterpriseId, enterpriseId));
        return Result.success(list);
    }



    @GetMapping("getMdAndPszx")
    public Result getMdAndPszx(){
        int enterPriseId = LansTools.getEnterPriseId();
        List<Dept> list_depts = deptService.list(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getEnterpriseId, enterPriseId)
                .and(wrapper -> wrapper.eq(Dept::getType, DeptType.PSZX).or().eq(Dept::getType, DeptType.MD)));
        return  Result.success(list_depts);
    }
}
