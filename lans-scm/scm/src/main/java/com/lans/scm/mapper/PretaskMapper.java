package com.lans.scm.mapper;

import com.lans.scm.bean.OrdersSale;
import com.lans.scm.bean.Pretask;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author lsg
* @description 针对表【pretask】的数据库操作Mapper
* @createDate 2025-12-25 18:35:03
* @Entity com.lans.scm.bean.Pretask
*/
public interface PretaskMapper extends BaseMapper<Pretask> {

    @Select("select * from pretask where id in (${ids})")
    public List<Pretask> listByIds(@Param("ids") String ids);

    @Select("select * from pretask where ptmId in (${ptmIds})")
    public List<Pretask> listByPtmIds(@Param("ptmIds") String ptmIds);
}




