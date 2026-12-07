package com.lans.scm.mapper;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.SupplierShops;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_shops】的数据库操作Mapper
* @createDate 2024-04-01 21:37:24
* @Entity com.lans.scm.bean.SupplierShops
*/
public interface SupplierShopsMapper extends BaseMapper<SupplierShops> {
    @Select("select * from dept where id in (select shopid from supplier_shops where supplierid = #{supplierId})")
    List<Dept> list_shops(int supplierId);

    @Select("select  * from supplier_shops  where supplierid = #{supplierId}")
    List<SupplierGoodsShopBean> list_shops_pojo(int supplierId);
}




