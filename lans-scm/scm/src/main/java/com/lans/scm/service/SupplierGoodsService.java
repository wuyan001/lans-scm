package com.lans.scm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.SupplierGoods;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import org.apache.ibatis.annotations.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
* @author HP
* @description 针对表【goods_supplier】的数据库操作Service
* @createDate 2024-02-20 10:25:45
*/
public interface SupplierGoodsService extends IService<SupplierGoods> {

    List<SupplierGoodsShopBean> listMdGoodsShopSuppByGoodsIdMdId(long goodsid, long shopid);


    List<SupplierGoodsShopBean> listGoodsShopSuppByGoodsId(long goodsid);
    List<SupplierGoodsShopBean> listSuppGoodsPszx(int enterpriseId);
    boolean  isInPszxGoodsList(long goodsId,int enterpriseId);


//    boolean  isInSupplierGoodsList(long goodsId,int supplierId);





    /**获取供应商供应商的门店数---携带供应的商品*/
    List<SupplierGoodsShopBean> listShopGoodsSuppByGoodsIdSupplierId(long goodsid, int supplierid);
    List<SupplierGoodsShopBean> listGoodsShopSuppByGoodsIdMdIdSupplierId(long goodsid, int supplierid, int mdId);

    List<SupplierGoods> listZbSupplierByGoodsId(int enterpriseId, int goodsId);
    SupplierGoods getZbDefaultSupplier(int enterpriseId, int goodsId);

    List<SupplierGoods> listZbSupplierByGoodsId2(int goodsId);
    /**获取供应商供应的这个商品的数据---一个供应商只能供应一个商品---供应商对应的商品都是统一的*/
    SupplierGoodsShopBean getMdSupplierGoodsByGoodsIdSupplierId(boolean isPszxGl, int supplierPszxId, int goodsid, int mdId);

    SupplierGoods getMdSupplierByGoodsIdAndMdId( int supplierPszxId, int goodsid, int mdId);


    SupplierGoods getZbSupplierGoodsByGoodsIdSupplierId(int supplierPszxId, long goodsid);


    List<SupplierGoods> listSuppliersByGoodsIdAndSupplierType(int goodsId, int supplierType);
    boolean deleteByGoodsIdAndSupplierType(int goodsId,int supplierType);


    boolean isPszxGlExcludeMd(int supplierPszxId,long mdId,long goodsId);


   SupplierGoods getSuggestSupplier(int mdId, int goodsId, int enterpriseId);



   @Transactional
   void changeZbDefaultSupplierGoods(int goodsid, int defaultSupplierId, String goodsPrice);





    Page<SupplierGoods> selectSupplierGoodsPage(IPage<SupplierGoods> page,  Integer supplierId, String goodsName);


    boolean updateZbSupplierGoods(int goodsId, long supplierId, String goodsPrice);

}
