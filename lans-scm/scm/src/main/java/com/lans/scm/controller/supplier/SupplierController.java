package com.lans.scm.controller.supplier;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.service.*;
import com.lans.scm.util.AddressUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import com.lans.scm.util.UUIDUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import static cn.hutool.core.lang.Console.log;

@RestController
@RequestMapping("supplier")
public class SupplierController {
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    SupplierShopsService supplierShopsService;
    @Autowired
    UserService userService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    RoleService roleService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierTypeService supplierTypeService;

    @GetMapping("/page")
    public Result page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "20") Long pageSize,
                       @RequestParam(value = "supplierName", required = false) String supplierName,
                       @RequestParam(value = "goodsName", required = false) String goodsName,
                       @RequestParam(value = "supplierId", required = false) int supplierId,
                       @RequestParam(value = "filter", required = false) boolean filter, //过滤搜索--
                       @RequestParam(value = "mdId", required = false) long mdId,
                       @RequestParam(value = "type", required = false) int type,
                       @RequestParam(value = "supplierTypeId", required = false) int supplierTypeId

    ) {
        // 去掉配送中心
        QueryWrapper<Supplier> queryWrapper = new QueryWrapper<Supplier>()
                .eq("enterpriseId", LansTools.getEnterPriseId())
                .ne("type", SupplierType.PSZX)
                .orderByDesc("id");
        if (StrUtil.isNotEmpty(supplierName)) {
            queryWrapper.like("supplierName", supplierName);
        }
        if (type > 0) { //总部供应商
            queryWrapper.eq("type", type);
        }
        if (supplierId > 0) {
            queryWrapper.eq("id", supplierId);
        }
        //类别---获取所有类别
        if (supplierTypeId > 0) {
            //获取path
            SupplierTypes supplierTypes = supplierTypeService.getById(supplierTypeId);
            List<Integer> list_supplierType_ids = Arrays.stream(supplierTypes.getPath().split(",")).map(Integer::parseInt).toList();
            queryWrapper.in("supplierTypeId", list_supplierType_ids);
        }
        if (filter) {
            pageSize = 9999L;
        }

        Page<Supplier> page = supplierService.page(new Page<>(currentPage, pageSize), queryWrapper);
        List<Supplier> list = page.getRecords();
        if (StrUtil.isNotEmpty(goodsName)) {
            List<Goods> list_goods = goodsService.list(new QueryWrapper<Goods>().like("name", goodsName));
            if (list_goods.isEmpty()) return Result.success(); //如果为null就直接返回
            String list_goodsIds = list_goods.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
            Iterator<Supplier> iterator = list.iterator();
            while (iterator.hasNext()) {
                Supplier supplier = iterator.next();
                //查询此供应商清单中是否有此商品
                int goods_count = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("supplierid", supplier.getId()).inSql("goodsid", list_goodsIds)).size();
                if (goods_count == 0) iterator.remove(); //没有此商品就移除
            }
        }

        if (mdId > 0) {
            Iterator<Supplier> iterator = list.iterator();
            while (iterator.hasNext()) {
                Supplier supplier = iterator.next();
                //获取此供应商支持的门店

                List<SupplierGoodsShopBean> list_supplier_mds = supplierShopsService.list_shops_pojo(supplier.getId());
                List<Long> list_supplier_mdIds = list_supplier_mds.stream().map(SupplierGoodsShopBean::getShopid).toList();

                if (!list_supplier_mdIds.contains(mdId)) {
                    iterator.remove();//不包含就移除
                }

            }
        }

        page.getRecords().forEach(item -> {

            SupplierTypes supplierTypes = supplierTypeService.getById(item.getSupplierTypeId());
            if (supplierTypes != null) {
                item.setSupplierTypeName(supplierTypes.getName());
            }
            //查找关联商品数量
            long relaCount = supplierGoodsService.count(new QueryWrapper<SupplierGoods>().eq("supplierid", item.getId()));
            item.setRelaGoodsCount(relaCount);
            //查找关联门店
            List<Dept> list_shops = supplierShopsService.list_shops(item.getId());
            item.setRelaShopCount(list_shops.size());
            List<Integer> list_shop_ids = list_shops.stream().map(Dept::getId).distinct().toList();
            item.setList_shop_ids(list_shop_ids);
        });
        //依据供应商名称进行排序---排序--不考虑了----每页获取内容不一样,排序无意义
//        List<Supplier> list_sorted_suppliers = page.getRecords().stream().sorted(Comparator.comparing(Supplier::getSupplierName)).toList();
//        page.setRecords(list_sorted_suppliers);
        return Result.success(page);
    }


    @GetMapping("/list")
    public Result list() {
        List<Supplier> list = supplierService.list(new QueryWrapper<Supplier>().eq("enterpriseId", LansTools.getEnterPriseId()));
        //将供应商涉及到的门店下发下来
        list.forEach(item -> {
            List<Dept> list_shops = supplierShopsService.list_shops(item.getId());
            item.setList_shops(list_shops);
        });
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody Supplier supplier) {

        //1.先查询账号是否已存在
        List<User> list_user = userService.list(new LambdaQueryWrapper<User>().eq(User::getUsername, supplier.getAccount()));
        if (supplier.getId() == null) {//新建
            if (!list_user.isEmpty()) {
                return Result.error("账号已存在,请重新创建");
            }
        } else {//修改---需要允许自己进行修改----一个账号默认是只有一个用户
            if (!list_user.isEmpty()) {
                User user_local = list_user.get(0);
                if (user_local.getSupplierId() == null || !user_local.getSupplierId().equals(supplier.getId())) {
                    return Result.error("账号已存在,请重新创建");
                }
            }
        }


        Dept dept_pszx = null;
        int enterPriseId = LansTools.getEnterPriseId();
        //1.配送中心只能有一个
        if (supplier.getType() == SupplierType.PSZX) {
            Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
            if (supplier_pszx != null) {
                if (supplier.getId().intValue() != supplier_pszx.getId()) {
                    return Result.error("配送中心已存在,不可重新创建");
                }
            }
            //找配送中心的机构
            dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        } else if (supplier.getType() == SupplierType.ZB) { //总部的供应商---也绑定到配送中心
            //找配送中心的机构
            dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        } else if (supplier.getType() == SupplierType.NORMAL) { //普通供应商--对应门店--但是是多家门店

        }

        supplier.setEnterpriseId(enterPriseId);

        //设置编码---没有二维码时---手动设置编码-----前端生成的编码都是base64
        if (StrUtil.isEmptyIfStr(supplier.getCode())) {
            String code_8 = UUIDUtils.generateUuid(8);
            supplier.setCode(code_8);
        }
        supplierService.saveOrUpdate(supplier);

        //如果supplier不是普通供应商,那么就将他绑定的门店全部删除掉
//        if (supplier.getType() != SupplierType.NORMAL){
//            //将供应商,门店的关系全部删除掉
//            supplierShopsService.remove(new QueryWrapper<SupplierShops>().eq("supplierid", supplier.getId()));
//        }


        User user = userService.getOne(new QueryWrapper<User>().eq("supplierId", supplier.getId()));
        if (user == null) {
            user = new User();
            user.setEnterpriseId(enterPriseId);
        }
        user.setEnabled(true);
        user.setSupplierId(supplier.getId());
        user.setNickname(supplier.getSupplierName());
        user.setUsername(supplier.getAccount());
        user.setPassword(supplier.getPassword());
        user.setMobile(supplier.getMobile());
        if (dept_pszx != null) { //将配送中心,总部的供应商--绑定到配送中心机构上---去掉总部供应商
//            if (supplier.getType() == SupplierType.ZB || supplier.getType() == SupplierType.PSZX) {
            if (supplier.getType() == SupplierType.PSZX) {
                user.setDeptId(dept_pszx.getId()); //给user设置deptId
            }
        }
        userService.saveOrUpdate(user);
        //绑定角色--只能是供应商--新增---现在多了一个配送中心

        //1.先将用户的角色---都去掉
        userRoleService.remove(new QueryWrapper<UserRole>().eq("userId", user.getId()));
        //2.重新添加角色
        Role role;
        if (supplier.getType() == SupplierType.PSZX) {
            role = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.PSZX));
        } else { //这里的供应商
            role = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.GYS));
        }
        UserRole userRole = new UserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRole.setEnterpriseId(enterPriseId);
        userRoleService.save(userRole);


        //门店绑定
        //1.先删除供应商下的所有门店,然后,重新绑定
        supplierShopsService.remove(new QueryWrapper<SupplierShops>().eq("supplierId", supplier.getId()));
        supplier.getList_shop_ids().forEach(shopid -> {
            supplierShopsService.save(new SupplierShops(shopid, supplier.getId()));
        });
        return Result.success();
    }


    @PostMapping("uploadSuppliersFile")
    @Transactional(rollbackFor = Exception.class)
    public Result uploadSuppliersFile(@RequestBody List<Supplier> list) {
        int enterPriseId = LansTools.getEnterPriseId();

        for (Supplier supplier : list) {
            //设置账号,密码
            //默认是集团供应商
            supplier.setEnterpriseId(enterPriseId);
            supplier.setType(SupplierType.ZB);//默认是集团供应商


            //1.先查询账号密码是否存在
            if (!StrUtil.isEmptyIfStr(supplier.getAccount())) {
                Supplier supplier_local = supplierService.getOneOpt(new LambdaQueryWrapper<Supplier>()
                        .eq(Supplier::getAccount, supplier.getAccount())).orElse(null);
                if (supplier_local != null) {
                    //回退并返回
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return Result.error(supplier.getSupplierName() + "账号" + supplier_local.getAccount() + "已存在,请修改后重新上传!");
                }


                //2.类别绑定
                SupplierTypes supplierType_local = supplierTypeService.getOneOpt(new LambdaQueryWrapper<SupplierTypes>()
                                .eq(SupplierTypes::getName, supplier.getSupplierTypeName()).eq(SupplierTypes::getEnterpriseId, enterPriseId))
                        .orElse(null);
                if (supplierType_local != null) {
                    supplier.setSupplierTypeId(supplierType_local.getId());
                } else {//本地不存在,进行创建
                    SupplierTypes supplierType = new SupplierTypes();
                    supplierType.setName(supplier.getSupplierTypeName());
                    supplierType.setEnterpriseId(enterPriseId);
                    supplierTypeService.save(supplierType);
                    supplierType.setPath(supplierType.getId() + "");
                    supplierTypeService.updateById(supplierType); //更新path

                    supplier.setSupplierTypeId(supplierType.getId());

                }

            }

            //3.地址拆分
             List<String> list_address = AddressUtils.getAddressSplit(supplier.getAddress());
              if (list_address != null && !list.isEmpty()){
                  if (list_address.size()==4){
                      //前3个是   省市区县
                      //前3个值是需要的,第四个是详细地址
                      String address_detail = list_address.remove(3);
                      String address = String.join(",", list_address);
                      supplier.setAddress(address);
                      supplier.setDetailAddress(address_detail);
                  }else {
                      String address = String.join(",", list_address);
                      supplier.setAddress(address);
                  }
              }






            //4.保存供应商
            supplierService.save(supplier);

            //5.用户表
            User user = new User();
            user.setEnterpriseId(enterPriseId);
            user.setEnabled(true);
            user.setSupplierId(supplier.getId());
            user.setNickname(supplier.getSupplierName());
            user.setUsername(supplier.getAccount());
            user.setPassword(supplier.getPassword());
            user.setMobile(supplier.getMobile());
            userService.save(user);

            //6.用户角色表---获取供应商角色
            Role role = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.GYS));
            UserRole userRole = new UserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(role.getId());
            userRole.setEnterpriseId(enterPriseId);
            userRoleService.save(userRole);

        }

        return Result.success();
    }


    @PostMapping("/delById")
    @Transactional
    public Result delById(@RequestBody Supplier supplier) {
//        //删除关联关系
//        boolean remove = supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("supplierid", supplier.getId()));
//        boolean remove2 = supplierShopsService.remove(new QueryWrapper<SupplierShops>().eq("supplierid", supplier.getId()));
//        //删除账号
//        boolean remove3 = userService.remove(new QueryWrapper<User>().eq("supplierId", supplier.getId()));
//        //删除本身
//        supplierService.removeById(supplier.getId());
        return Result.success(supplierService.delById(supplier.getId()));
    }

    /**
     * 获取供应商下属中的商品
     */
    @RequestMapping("/listGoods")
    public Result listGoods(Integer supplierId) {
        List<SupplierGoods> list = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("supplierId", supplierId));
        List<Goods> list_result = new ArrayList<>();
        list.forEach(item -> {
            Goods goods = goodsService.getOne(new QueryWrapper<Goods>().eq("id", item.getGoodsid()));
            if (goods == null) return;
            goods.setPrice(item.getGoodsPrice());
            goodsService.addAttr(goods);
            list_result.add(goods);
        });
        return Result.success(list_result);
    }


    @GetMapping("listBySupplierNameDim_pszx")
    public Result listBySupplierNameDim_pszx(String supplierName) {
        List<Supplier> list = supplierService.list(new QueryWrapper<Supplier>()
                .eq("enterpriseId", LansTools.getEnterPriseId())
                .eq("type", SupplierType.ZB)
                .like("supplierName", supplierName));
        return Result.success(list);
    }

    @GetMapping("listSuppliersByType")
    public Result listSuppliersByType(int type) {
        List<Supplier> list = supplierService.list(new QueryWrapper<Supplier>()
                .eq("type", type)
                .eq("enterpriseId", LansTools.getEnterPriseId()));
        return Result.success(list);
    }


    @RequestMapping("/listMdSuppliersWithPszx")
    public Result listMdSuppliersWithPszx() {
//        List<SupplierShops> list_shops = supplierShopsService.list(new LambdaQueryWrapper<SupplierShops>()
//                .eq(SupplierShops::getShopid, LansTools.getUser().getMdId()));
//        List<Integer> list_supplier_ids = list_shops.stream().map(SupplierShops::getSupplierid).toList();
//        List<Supplier> list = new ArrayList<>();
//        //1.获取配送中心
//        if (!list_supplier_ids.isEmpty()) {
//            list = supplierService.list( new LambdaQueryWrapper<Supplier>()
//                    .eq(Supplier::getType, SupplierType.NORMAL)
//                    .in(Supplier::getId, list_supplier_ids));
//        }
//        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());

        List<Supplier> list = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getEnterpriseId, LansTools.getEnterPriseId()));
//        list.add(supplier_pszx);
        return Result.success(list);
    }


    @RequestMapping("/listZbSuppliersWithPszx")
    public Result listZbSuppliersWithPszx() {
        List<Supplier> list = supplierService.list(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getType, SupplierType.ZB)
                .in(Supplier::getEnterpriseId, LansTools.getEnterPriseId()));
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        list.add(supplier_pszx);
        return Result.success(list);
    }
}
