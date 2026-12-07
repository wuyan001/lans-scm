package com.lans.scm.mapper;

import com.lans.scm.bean.Task;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
* @author lsg
* @description 针对表【task】的数据库操作Mapper
* @createDate 2025-12-31 19:42:35
* @Entity com.lans.scm.bean.Task
*/
public interface TaskMapper extends BaseMapper<Task> {

    @Select("select * from task where id = #{taskId}")
    public Task getTaskById(@Param("taskId") Long taskId);
}




