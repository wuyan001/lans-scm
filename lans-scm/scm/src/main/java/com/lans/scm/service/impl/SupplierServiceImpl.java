package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.service.*;
import com.lans.scm.mapper.SupplierMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author HP
* @description 针对表【supplier】的数据库操作Service实现
* @createDate 2024-02-13 12:59:04
*/
@Service
public class SupplierServiceImpl extends ServiceImpl<SupplierMapper, Supplier>
    implements SupplierService{
  @Autowired
    OrderService orderService;
  @Autowired
    OrderItemService orderItemService;
  @Autowired
    SupplierGoodsService supplierGoodsService;
  @Autowired
    SupplierShopsService supplierShopsService;
  @Autowired
  SupplierMapper supplierMapper;
  @Autowired
  UserService userService;


    @Override
    public Supplier getPszx(int enterpriseId) {
        List<Supplier>  list_supplier =   supplierMapper.getByType(SupplierType.PSZX,enterpriseId);
//        Supplier supplier = getOneOpt(new QueryWrapper<Supplier>().eq("type", SupplierType.PSZX).eq("enterpriseId",enterpriseId)).orElse(null);
        if (!list_supplier.isEmpty()){
            return   list_supplier.get(0);
        }
        return  null;
    }

    @Override
    public List<Supplier> listByMdId(int mdId) {
        List<SupplierShops> list = supplierShopsService.list(new QueryWrapper<SupplierShops>().eq("shopid", mdId));
        List<Supplier> list_result = new ArrayList<>();
        list.forEach(supplierShops -> {
            Supplier supplier = getById(supplierShops.getSupplierid());
            list_result.add(supplier);
        });
        return list_result;
    }

    @Override
    @Transactional
    public boolean delById(int supplierId) {
        //删除关联关系
        boolean remove = supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("supplierid", supplierId));
        boolean remove2 = supplierShopsService.remove(new QueryWrapper<SupplierShops>().eq("supplierid", supplierId));
        //删除账号
        boolean remove3 = userService.remove(new QueryWrapper<User>().eq("supplierId", supplierId));
        //删除本身
       return    removeById(supplierId);
    }

    @Override
    public Supplier getByUid(int uid) {
        User user = userService.getById(uid);
        if (user != null && user.getSupplierId() !=null){
            Supplier supplier = getById(user.getSupplierId());
            return supplier;
        }
        return null;
    }

    @Override
    public List<Supplier> listZbSupplierByGoodsId(int goodsId) {
        List<Supplier> list = lambdaQuery().eq(Supplier::getType, SupplierType.ZB)
                .exists("select 1 from supplier_goods where supplier.id = supplier_goods.supplierid and goodsid = " + goodsId).list();
        return list;
    }


//    private void  rebindSupplier(List<OrderItem> list_supplier_items){
//        //重新绑定供应商
//        list_supplier_items.forEach(item -> {
//            List<SupplierGoodsShopBean> list_supplier_goods_shops = supplierGoodsService.listMdGoodsShopSuppByGoodsIdMdId(item.getGoodsId(), item.getMdId());
//            if (list_supplier_goods_shops.isEmpty()){
//                item.setSupplierId(0); //没有供应商
//                item.setGoodsPrice("0");
//            } else if (list_supplier_goods_shops.size() == 1) {
//                //有确切供应商
//                SupplierGoodsShopBean select_supplier = list_supplier_goods_shops.get(0);
//                item.setSupplierId(select_supplier.getSupplierid());
//                item.setGoodsPrice(select_supplier.getGoodsPriceDb()+"");
//            }else{//多个供应商时选择价格低的供应商
//                //如果价格为空，则过滤掉
//                List<SupplierGoodsShopBean>  list_supplier_goods_shops_price = list_supplier_goods_shops.stream().filter(supplierGoodsShopBean -> supplierGoodsShopBean.getGoodsPriceDb() > 0 ).collect(Collectors.toList());
//                if (!list_supplier_goods_shops_price.isEmpty()){ //得需要有报价才可以绑定
//                    list_supplier_goods_shops_price = list_supplier_goods_shops_price.stream().sorted(Comparator.comparing(SupplierGoodsShopBean::getGoodsPriceDb)).toList();
//                    SupplierGoodsShopBean select_supplier = list_supplier_goods_shops_price.get(0);
//                    item.setSupplierId(select_supplier.getSupplierid());
//                    item.setGoodsPrice(select_supplier.getGoodsPriceDb()+"");
//                }else{
//                    //获取第一个即可---没有价格，也是获取第一个
//                    SupplierGoodsShopBean select_supplier = list_supplier_goods_shops.get(0);
//                    item.setSupplierId(select_supplier.getSupplierid());
//                    item.setGoodsPrice("0");
//
//                }
//            }
//        });
//        //更改供应商和价格
//        orderItemService.updateBatchById(list_supplier_items);
//    }
}




