package com.lans.scm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.SupplierGoods;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【goods_supplier】的数据库操作Mapper
* @createDate 2024-02-20 10:25:45
* @Entity com.lans.scm.bean.GoodsSupplier
*/
public interface GoodsSupplierMapper extends BaseMapper<SupplierGoods> {

    @Select("select  * from supplier_goods sg inner join supplier_shops ss on sg.supplierid = ss.supplierid where sg.goodsid = #{goodsid} and ss.shopid = #{shopid}")
    List<SupplierGoodsShopBean> listMdGoodsShopSuppByGoodsIdMdId(@Param("goodsid") long goodsid, @Param("shopid") long shopid);


    @Select("SELECT * FROM supplier_goods WHERE  EXISTS (SELECT 1 FROM supplier WHERE supplier.`type` = 3 AND supplier.`id` = supplier_goods.`supplierid` AND supplier_goods.`goodsid` = #{goodsid})")
    List<SupplierGoods> listPszxGoodsShopSuppByGoodsId(@Param("goodsid") long goodsid);



    @Select("SELECT * FROM supplier_goods sg LEFT JOIN supplier_shops ss ON ss.supplierid = sg.supplierid WHERE sg.goodsid = #{goodsid}")
    List<SupplierGoodsShopBean> listGoodsShopSuppByGoodsId(long goodsid);

    @Select("SELECT * FROM supplier_shops ss INNER JOIN supplier_goods sg ON ss.supplierid = sg.supplierid WHERE sg.goodsid = #{goodsid} and ss.supplierid = #{supplierid}")
    List<SupplierGoodsShopBean> listShopGoodsSuppByGoodsIdSupplierId(@Param("goodsid") long goodsid, @Param("supplierid") int supplierid);


    @Select("select sg.goodsid,sg.goodsPrice,sg.supplierid,ss.shopid from supplier_goods sg inner join supplier_shops ss on sg.supplierid = ss.supplierid where sg.goodsid = #{goodsid} and ss.shopid = #{shopid} and ss.supplierid = #{supplierid}")
    List<SupplierGoodsShopBean> listGoodsShopSuppByGoodsIdMdIdSupplierId(@Param("goodsid") long goodsid, @Param("supplierid") int supplierid, @Param("shopid") int shopid);


    @Select("select * from supplier_goods where supplierid = #{supplierid}")
    List<SupplierGoodsShopBean> listSuppGoodsBySupplierId(@Param("supplierid") int supplierid);


    @Select("select * from supplier_goods sg inner join supplier s on sg.supplierid = s.id AND s.type = #{supplierType} where sg.goodsid = #{goodsId}")
    List<SupplierGoods> listSuppliersByGoodsIdAndSupplierType(int goodsId, int supplierType);


    @Delete("DELETE FROM supplier_goods sg  WHERE sg.goodsid = #{goodsId} AND EXISTS (SELECT 1 FROM supplier s WHERE sg.supplierid = s.id AND s.type = #{supplierType})")
    boolean deleteByGoodsIdAndSupplierType(int goodsId, int supplierType);


    @Select("SELECT * FROM supplier_goods WHERE goodsid = #{goodsId} AND EXISTS (SELECT 1 FROM supplier WHERE supplier.`type` = 3 AND supplier.`id` = supplier_goods.`supplierid`)")
    List<SupplierGoods> listZbSupplierByGoodsId2(@Param("goodsId") int goodsId);


    @Select("SELECT * FROM supplier_goods WHERE EXISTS (SELECT 1 FROM supplier WHERE supplier.`type` = 3 AND  supplier.`enterpriseId` = #{enterpriseId} AND supplier_goods.`goodsid` = #{goodsid} AND supplier_goods.`supplierid` = supplier.`id` )")
    List<SupplierGoods> getZbDefaultSupplier(@Param("enterpriseId") int enterpriseId,@Param("goodsid") long goodsid);


        // 自定义分页查询（需关联 Goods 表）
        Page<SupplierGoods> selectSupplierGoodsPage(
                IPage<SupplierGoods> page,
                @Param("supplierId") Integer supplierId,
                @Param("goodsName") String goodsName
        );


}




