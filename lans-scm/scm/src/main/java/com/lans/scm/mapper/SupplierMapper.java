package com.lans.scm.mapper;

import com.lans.scm.bean.Supplier;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier】的数据库操作Mapper
* @createDate 2024-02-13 12:59:04
* @Entity com.lans.scm.bean.Supplier
*/
public interface SupplierMapper extends BaseMapper<Supplier> {
    @Select("select * from supplier where type = #{type} and enterpriseId = #{enterpriseId}")
    List<Supplier> getByType(@Param("type") int type, @Param("enterpriseId") int enterpriseId);

    @Select("select * from supplier where id = #{supplierId}")
    Supplier getById(int supplierId);
}




