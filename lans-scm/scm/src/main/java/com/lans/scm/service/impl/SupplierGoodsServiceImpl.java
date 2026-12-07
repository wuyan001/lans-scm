package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Supplier;
import com.lans.scm.bean.SupplierGoods;
import com.lans.scm.bean.SupplierGoodsMd;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.mapper.SupplierGoodsMdMapper;
import com.lans.scm.mapper.SupplierMapper;
import com.lans.scm.service.SupplierGoodsMdService;
import com.lans.scm.service.SupplierGoodsService;
import com.lans.scm.mapper.GoodsSupplierMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author HP
 * @description 针对表【goods_supplier】的数据库操作Service实现
 * @createDate 2024-02-20 10:25:45
 */
@Service
public class SupplierGoodsServiceImpl extends ServiceImpl<GoodsSupplierMapper, SupplierGoods>
        implements SupplierGoodsService {

    @Autowired
    GoodsSupplierMapper goodsSupplierMapper;

    @Autowired
    SupplierMapper supplierMapper;

    @Autowired
    SupplierGoodsMdMapper supplierGoodsMdMapper;
    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;



    @Override
    public List<SupplierGoodsShopBean> listMdGoodsShopSuppByGoodsIdMdId(long goodsid, long shopid) {
        return goodsSupplierMapper.listMdGoodsShopSuppByGoodsIdMdId(goodsid, shopid);
    }



    @Override
    public List<SupplierGoodsShopBean> listGoodsShopSuppByGoodsId(long goodsid) {
        return goodsSupplierMapper.listGoodsShopSuppByGoodsId(goodsid);
    }

    @Override
    public List<SupplierGoodsShopBean> listSuppGoodsPszx(int enterpriseId) {
        List<Supplier> list_suppliers = supplierMapper.getByType(SupplierType.PSZX, enterpriseId);
        if (!list_suppliers.isEmpty()) {
            //配送名称----只能有一个
            return goodsSupplierMapper.listSuppGoodsBySupplierId(list_suppliers.get(0).getId());
        }
        return new ArrayList<>();
    }

    @Override
    public List<SupplierGoods> listZbSupplierByGoodsId(int enterpriseId, int goodsId) {
        //将配送中心的供应商找出来

        List<Supplier> list_suppliers = supplierMapper.getByType(SupplierType.ZB, enterpriseId);
        if (!list_suppliers.isEmpty()) {
            String list_supplierIds = list_suppliers.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
            List<SupplierGoods> list_supplier_goods = list(new QueryWrapper<SupplierGoods>()
                    .eq("goodsid", goodsId)
                    .inSql("supplierid", list_supplierIds));
            return list_supplier_goods;
        }
        return new ArrayList<>();
    }

    @Override
    public SupplierGoods getZbDefaultSupplier(int enterpriseId, int goodsId) {
        List<SupplierGoods> list = goodsSupplierMapper.getZbDefaultSupplier(enterpriseId, goodsId);
        if (!list.isEmpty()){
            return list.get(0);
        }
        return null;
    }

    @Override
    public List<SupplierGoods> listZbSupplierByGoodsId2(int goodsId) {

        return  goodsSupplierMapper.listZbSupplierByGoodsId2(goodsId);
    }

    @Override
    public SupplierGoodsShopBean getMdSupplierGoodsByGoodsIdSupplierId(boolean isPszxGl, int supplierPszxId, int goodsid, int mdId) {
        //配送中心供货
        if (isPszxGl) {
            //查找配送中心清单中的那个货品
            List<SupplierGoods> list_pszx_goods = list(new LambdaQueryWrapper<SupplierGoods>()
                    .eq(SupplierGoods::getGoodsid, goodsid)
                    .eq(SupplierGoods::getSupplierid, supplierPszxId));
            //理论只有一个
            if (!list_pszx_goods.isEmpty()) {
                SupplierGoods supplierGoods = list_pszx_goods.get(0);
                SupplierGoodsShopBean bean = new SupplierGoodsShopBean();
                bean.setSupplierGoodsId(supplierGoods.getId());
                bean.setSupplierid(supplierGoods.getSupplierid());
                bean.setGoodsPrice(supplierGoods.getGoodsPrice());
               //配送中心针对不同门店可能有不同的价格
                SupplierGoodsMd supplierGoodsMd = supplierGoodsMdService.getSupplierGoodsMd(supplierGoods.getId(), mdId);
                if (supplierGoodsMd != null){
                    bean.setGoodsPrice(supplierGoodsMd.getGoodsPrice());
                }
                return bean;
            }


        }else{//普通供应商供货
            List<SupplierGoodsShopBean> list_supplier_goods_shops = listMdGoodsShopSuppByGoodsIdMdId(goodsid, mdId);
            if (!list_supplier_goods_shops.isEmpty()){
                return   list_supplier_goods_shops.get(0);
            }
        }
        return null;
    }

    @Override
    public SupplierGoods getMdSupplierByGoodsIdAndMdId(int supplierPszxId, int goodsid, int mdId) {
        //1.查看配送中心是否有此门店下的货品
        List<SupplierGoods> list_pszx_supplier_goods = lambdaQuery()
                .eq(SupplierGoods::getGoodsid, goodsid)
                .eq(SupplierGoods::getSupplierid, supplierPszxId)
                .apply("find_in_set({0},excludeMdIds) = 0", mdId) //没有排除此门店
                .list();
       if(!list_pszx_supplier_goods.isEmpty()){
           SupplierGoods supplierGoods = list_pszx_supplier_goods.get(0);
           //配送中心管---但是针对不同门店会有不同的价格
         List<SupplierGoodsMd> list_supplier_md_goods  =  supplierGoodsMdMapper.getMdPrice(supplierGoods.getId(), mdId);
           if (!list_supplier_md_goods.isEmpty()) {
               supplierGoods.setGoodsPrice(list_supplier_md_goods.get(0).getGoodsPrice());
           }else{
               return supplierGoods;

           }
       }else{ //普通供应商
           List<SupplierGoodsShopBean> list_result = listMdGoodsShopSuppByGoodsIdMdId(goodsid, mdId);
           if (!list_result.isEmpty()){
               return list_result.get(0);
           }
       }
        return null;
    }

    @Override
    public SupplierGoods getZbSupplierGoodsByGoodsIdSupplierId(int supplierPszxId, long goodsid) {
        List<SupplierGoods> list = goodsSupplierMapper.listPszxGoodsShopSuppByGoodsId(goodsid);
        if (!list.isEmpty()){
            return list.get(0);
        }
        return null;
    }


    @Override
    public List<SupplierGoods> listSuppliersByGoodsIdAndSupplierType(int goodsId, int supplierType) {
        return goodsSupplierMapper.listSuppliersByGoodsIdAndSupplierType(goodsId, supplierType);
    }

    @Override
    public boolean deleteByGoodsIdAndSupplierType(int goodsId, int supplierType) {
        return goodsSupplierMapper.deleteByGoodsIdAndSupplierType(goodsId, supplierType);

    }

    @Override
    public boolean isPszxGlExcludeMd(int supplierPszxId, long mdId, long goodsId) {
        List<SupplierGoods> list_pszx_goods = list(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getGoodsid, goodsId).eq(SupplierGoods::getSupplierid, supplierPszxId));
        if (list_pszx_goods.isEmpty()) {
            return false;
        } else {
            SupplierGoods supplierGoods_pszx = list_pszx_goods.get(0);
            if (!StrUtil.isEmptyIfStr(supplierGoods_pszx.getExcludeMdIds())) {
                String[] split = supplierGoods_pszx.getExcludeMdIds().split(",");
                List<String> list_excludeMdIds = Arrays.asList(split);
                if (!list_excludeMdIds.contains(mdId + "")) {//---排除门店中不包含,那么就需要管理
                    System.out.println("没有排除,需要管理");
                    return true;
                } else {//排除门店中包含,就需要管理
                    System.out.println("排除了,不需要管理");
                    return false;
                }
            } else { //排除门店是空---那么就可以直接管理
                System.out.println("没有排除,需要管理");
                return true;
            }
        }
    }

    @Override
    public SupplierGoods getSuggestSupplier(int mdId, int goodsId, int enterpriseId) {
        Supplier supplier_pszx = supplierMapper.getByType(SupplierType.PSZX, enterpriseId).get(0);
        //判断配送中心是否要管理
        boolean isPszxGl = isPszxGlExcludeMd(supplier_pszx.getId(), mdId, goodsId);
        if (isPszxGl) {
            //从配送中心的清单中选出这个商品---应当只有一个
            return getOneOpt(new QueryWrapper<SupplierGoods>().eq("supplierid", supplier_pszx.getId()).eq("goodsid", goodsId)).orElse(null);
        }else{
            List<SupplierGoodsShopBean> list_supplier_goods_shops = listMdGoodsShopSuppByGoodsIdMdId(goodsId, mdId);
            if (!list_supplier_goods_shops.isEmpty()){
                return list_supplier_goods_shops.get(0);
            }
        }
        return null;
    }

    @Override
    @Transactional
    public void changeZbDefaultSupplierGoods(int goodsid, int defaultSupplierId, String goodsPrice) {
        List<SupplierGoods> list_zb_suppliergoods = listZbSupplierByGoodsId2(goodsid);
        boolean has_default = false;
        for (SupplierGoods zbSuppliergood : list_zb_suppliergoods) {
            if (zbSuppliergood.getSupplierid() == defaultSupplierId){
                zbSuppliergood.setDefault(true);
                zbSuppliergood.setGoodsPrice(goodsPrice);
                has_default = true;
            }else{
                zbSuppliergood.setDefault(false);
            }
        }
        updateBatchById(list_zb_suppliergoods);
        if (!has_default){
            SupplierGoods supplierGoods = new SupplierGoods();
            supplierGoods.setGoodsid(goodsid);
            supplierGoods.setGoodsPrice(goodsPrice);
            supplierGoods.setSupplierid(defaultSupplierId);
            supplierGoods.setDefault(true);
            save(supplierGoods);
        }
    }

    @Override
    public Page<SupplierGoods> selectSupplierGoodsPage(IPage<SupplierGoods> page, Integer supplierId, String goodsName) {
        return    goodsSupplierMapper.selectSupplierGoodsPage(page, supplierId, goodsName);
    }

    @Override
    @Transactional
    public boolean updateZbSupplierGoods(int goodsId, long supplierId, String goodsPrice) {
        //a.总部供应商才可以
        List<SupplierGoods> list_supplier_goods = listSuppliersByGoodsIdAndSupplierType(goodsId, SupplierType.ZB);
        //b.将旧的删除
        removeBatchByIds(list_supplier_goods);
        //c.直接新增即可---总部的供应商
        SupplierGoods supplierGoods = new SupplierGoods();
        supplierGoods.setGoodsid(goodsId);
        supplierGoods.setSupplierid(Math.toIntExact(supplierId));
        supplierGoods.setDefault(true);
        supplierGoods.setGoodsPrice(goodsPrice);
        return save(supplierGoods);
    }


    @Override
    public boolean isInPszxGoodsList(long goodsId, int enterpriseId) {
        List<SupplierGoodsShopBean> list = listSuppGoodsPszx(enterpriseId);
        List<Long> list_pszx_goodsIds = list.stream().map(SupplierGoodsShopBean::getGoodsid).toList();
        return list_pszx_goodsIds.contains(goodsId);
    }

//    @Override
//    public boolean isInSupplierGoodsList(long goodsId, int supplierId) {
//        List<SupplierGoods> list_supplier_goods = list(new QueryWrapper<SupplierGoods>().eq("goodsid", goodsId).eq("supplierid", supplierId));
//
//        return !list_supplier_goods.isEmpty();
//    }

    @Override
    public List<SupplierGoodsShopBean> listShopGoodsSuppByGoodsIdSupplierId(long goodsid, int supplierid) {
        return goodsSupplierMapper.listShopGoodsSuppByGoodsIdSupplierId(goodsid, supplierid);

    }

    @Override
    public List<SupplierGoodsShopBean> listGoodsShopSuppByGoodsIdMdIdSupplierId(long goodsid, int supplierid, int mdId) {
        return goodsSupplierMapper.listGoodsShopSuppByGoodsIdMdIdSupplierId(goodsid, supplierid, mdId);

    }


}




