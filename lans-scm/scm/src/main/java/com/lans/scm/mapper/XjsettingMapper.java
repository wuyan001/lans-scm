package com.lans.scm.mapper;

import com.lans.scm.bean.Xjsetting;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【xjsetting】的数据库操作Mapper
* @createDate 2024-07-11 16:02:19
* @Entity com.lans.scm.bean.Xjsetting
*/
public interface XjsettingMapper extends BaseMapper<Xjsetting> {

    @Select("SELECT xj.*,u.nickname FROM xjsetting xj INNER JOIN USER u ON xj.`uid` = u.`id` WHERE xj.mdId = #{mdId}")
    List<Xjsetting> listByMdId(Integer mdId);
}




