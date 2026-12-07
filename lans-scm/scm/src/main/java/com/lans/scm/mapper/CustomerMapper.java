package com.lans.scm.mapper;

import com.lans.scm.bean.Customer;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer】的数据库操作Mapper
* @createDate 2026-01-22 08:32:20
* @Entity com.lans.scm.bean.Customer
*/
public interface CustomerMapper extends BaseMapper<Customer> {

    @Select("select * from customer where id=#{id}")
    Customer getById(Integer id);

    @Select("with recursive result as ( select * from customer where id = #{customerId}" +
            " union all select c2.* from customer c2,result r2 where c2.parentId = r2.id)" +
            " select * from result  where id != #{customerId}"
    )
    List<Customer> queryChildCustomerByParentId(Integer customerId);
}




