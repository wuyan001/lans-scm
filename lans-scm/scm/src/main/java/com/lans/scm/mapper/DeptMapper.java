package com.lans.scm.mapper;
import java.util.List;
import org.apache.ibatis.annotations.Param;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.bean.Dept;
import org.apache.ibatis.annotations.Select;

/**
* @author HP
* @description 针对表【dept(部门)】的数据库操作Mapper
* @createDate 2024-01-25 16:14:20
* @Entity com.lans.scm.bean.Dept
*/
public interface DeptMapper extends BaseMapper<Dept> {
    List<Dept> queryAllChildrenDepts(@Param("id") long deptId);
    List<Dept> queryAllSuperDepts(@Param("id") long deptId);

    @Select("select * from dept where enterpriseId=#{enterpriseId} and type in (${deptTypes})")
    List<Dept> getByTypes(@Param("enterpriseId") Integer enterpriseId, @Param("deptTypes") String deptTypes);

    @Select("select * from dept where id= #{id}")
    Dept getById(@Param("id") long id);
}




