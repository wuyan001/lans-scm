package com.lans.scm.mapper;

import com.lans.scm.bean.SupplierGoodsMd;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_goodsprice】的数据库操作Mapper
* @createDate 2025-01-11 17:35:01
* @Entity com.lans.scm.bean.SupplierGoodsprice
*/
public interface SupplierGoodsMdMapper extends BaseMapper<SupplierGoodsMd> {

    @Select("select * from supplier_goodsmd where supplierGoodsId = #{supplierGoodsId} and mdId = #{mdId}")
    List<SupplierGoodsMd> getMdPrice(@Param("supplierGoodsId") Long supplierGoodsId, @Param("mdId") int mdId);
}




