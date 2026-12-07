package com.lans.scm.controller.mobile.xcx.info;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.RoleTags;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RequestMapping("xcx/info/supplier")
@RestController
public class SupplierMdController {
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierShopsService supplierShopsService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    UserService userService;
    @Autowired
    RoleService roleService;
    @Autowired
    UserRoleService userRoleService;

    @RequestMapping("/listMdSuppliers")
    public Result listMdSuppliers(int mdId) {
        List<SupplierShops> list_shops = supplierShopsService.list(new LambdaQueryWrapper<SupplierShops>().eq(SupplierShops::getShopid, mdId));
        List<Integer> list_supplier_ids = list_shops.stream().map(SupplierShops::getSupplierid).toList();
        List<Supplier> list = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getType, SupplierType.NORMAL).in(Supplier::getId, list_supplier_ids));
        list.forEach(supplier -> {
            long count_goods = supplierGoodsService.count(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getSupplierid, supplier.getId()));
            supplier.setRelaGoodsCount(count_goods);
        });
        return Result.success(list);
    }


    @GetMapping("/listSupplierGoods")
    public Result listSupplierGoods(int supplierId) {
        List<SupplierGoods> list_supplier_goods = supplierGoodsService.list(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getSupplierid, supplierId));
        List<Goods> list_goods = new ArrayList<>();
        list_supplier_goods.forEach(item -> {
            Goods goods = goodsService.getById(item.getGoodsid());
            goodsService.addBaseAttr(goods);
            list_goods.add(goods);
        });
        return Result.success(list_goods);
    }

    @PostMapping("/bindSupplierGoods")
    @Transactional
    public Result bindSupplierGoods(@RequestParam("mdId") int mdId, @RequestParam("pre_supplierId") int pre_supplierId, @RequestBody Goods goods) {
        //1.这个供应商必须是本地供应商
        Supplier supplier = supplierService.getById(pre_supplierId);
        if (supplier != null && supplier.getType() != SupplierType.NORMAL) {
            return Result.error("该供应商不是本地供应商，无权限更换");
        }
        //2.查询这个门店下可以提供这个货品的供应商有哪些
        List<SupplierGoodsShopBean> list_goods_md_suppliers = supplierGoodsService.listMdGoodsShopSuppByGoodsIdMdId(goods.getId(), mdId);
        //3.只要这些供应商只负责一个门店，那么就从清单中删除这个货品
        list_goods_md_suppliers.forEach(supplierGoodsShop -> {
            long count_shop = supplierShopsService.count(new LambdaQueryWrapper<SupplierShops>().eq(SupplierShops::getSupplierid, supplierGoodsShop.getSupplierid()));
            if (count_shop == 1) { //进行删除
                supplierGoodsService.remove(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getGoodsid, goods.getId()).eq(SupplierGoods::getSupplierid, supplierGoodsShop.getSupplierid()));
            }
        });
        //4.进行新增就可以
        SupplierGoods supplierGoods = new SupplierGoods();
        supplierGoods.setGoodsid(goods.getId());
        supplierGoods.setSupplierid(goods.getSupplierId());
        supplierGoodsService.save(supplierGoods);
        return Result.success();
    }

    @RequestMapping("/searchGoodsDim")
    public Result searchGoodsDim(String goodsName, int mdId, int enterpriseId) {
        String goodsName_ = goodsName.trim();
        String regex = "^\\w+";
        List<Goods> list = null;
        if (goodsName_.matches(regex)) { //简拼
            list = goodsService.list(new QueryWrapper<Goods>().like("jp", goodsName_).eq("enterpriseId", enterpriseId));
        } else {//名称
            list = goodsService.list(new QueryWrapper<Goods>().like("name", goodsName_).eq("enterpriseId", enterpriseId));
        }

        //1.获取配送中心
        Supplier pszx = supplierService.getPszx(enterpriseId);
        list.forEach(goods -> {
            //1.查看配送中心是否有此商品
            SupplierGoods supplierGoods_pszx = supplierGoodsService.getOneOpt(new QueryWrapper<SupplierGoods>().eq("supplierid", pszx.getId()).eq("goodsid", goods.getId())).orElse(null);
            if (supplierGoods_pszx != null) { //这个商品是配送中心的
                goods.setSupplierName(pszx.getSupplierName());
                goods.setSupplierId(pszx.getId());
            } else { //不是配送中心的货品
                //获取此商品，门店对应的供应商--总部供应商，配送中心--不关联门店
                List<SupplierGoodsShopBean> list_supplier_goods_shop = supplierGoodsService.listMdGoodsShopSuppByGoodsIdMdId(goods.getId(), mdId);
                List<Integer> list_supplierIds = list_supplier_goods_shop.stream().map(SupplierGoodsShopBean::getSupplierid).toList();
                if (!list_supplierIds.isEmpty()) {//设置供应商名称
                    List<Supplier> list_suppliers = supplierService.list(new LambdaQueryWrapper<Supplier>().in(Supplier::getId, list_supplierIds));
                    String supplier_names = list_suppliers.stream().map(Supplier::getSupplierName).collect(Collectors.joining(","));
                    goods.setSupplierName(supplier_names);
                    goods.setSupplierId(list_supplierIds.get(0));
                }
            }
            goodsService.addBaseAttr(goods);
        });
        return Result.success(list);
    }


    @GetMapping("/querySupplierById")
    public Result querySupplierById(int supplierId){
        Supplier supplier = supplierService.getById(supplierId);
        return  Result.success(supplier);
    }

    @PostMapping("/editSupplier")
    @Transactional
    public Result editSupplier(@RequestParam("mdId")int mdId,@RequestBody Supplier supplier){
      //1.验证账号---是否重复
        User user_account = userService.getOneOpt(new LambdaQueryWrapper<User>().eq(User::getUsername, supplier.getAccount())).orElse(null);
        if (user_account != null){ //账号存在
          //如果是新增---那么账号就重复
            if (supplier.getId() ==null || supplier.getId() ==0){ //新增
                return  Result.error("账号已存在，请重新创建");
            }else {//编辑---只要不是自己就报错
                if (!supplier.getId().equals(user_account.getSupplierId())){
                    return  Result.error("账号已存在，请重新创建2");
                }
            }
        }
        //2.要是关联多家门店--那么就不允许修改
        if (supplier.getId() != null && supplier.getId() > 0){ //编辑---可修改名称，账号，密码
            long count_supplier_shop = supplierShopsService.count(new LambdaQueryWrapper<SupplierShops>().eq(SupplierShops::getSupplierid, supplier.getId()));
            if (count_supplier_shop > 1){
                return  Result.error("此供应商关联多家门店，无权限编辑！");
            }


            supplierService.updateById(supplier);
           userService.update(new LambdaUpdateWrapper<User>()
                   .set(User::getUsername,supplier.getAccount())
                   .set(User::getNickname,supplier.getSupplierName( ))
                   .set(User::getPassword,supplier.getPassword())
                   .eq(User::getSupplierId,supplier.getId()));
       }else{//新增
          supplierService.save(supplier);
          //1.给此供应商绑定门店
           SupplierShops supplierShops = new SupplierShops();
           supplierShops.setSupplierid(supplier.getId());
           supplierShops.setShopid(mdId);
           supplierShopsService.save(supplierShops);
           //2.新增user
           User user = new User();
           user.setUsername(supplier.getAccount());
           user.setPassword(supplier.getPassword());
            user.setSupplierId(supplier.getId());
           user.setEnterpriseId(supplier.getEnterpriseId());
           user.setNickname(supplier.getSupplierName());
           user.setEnabled(true);
           userService.save(user);
           //3.绑定角色
         Role  role_supplier = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.GYS));
           UserRole userRole = new UserRole();
           userRole.setUserId(user.getId());
           userRole.setRoleId(role_supplier.getId());
           userRole.setEnterpriseId(supplier.getEnterpriseId());
           userRoleService.save(userRole);
       }
     return  Result.success();
    }
}
