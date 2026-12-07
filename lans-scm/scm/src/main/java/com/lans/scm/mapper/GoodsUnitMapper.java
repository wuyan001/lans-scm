package com.lans.scm.mapper;

import java.util.List;

import com.lans.scm.bean.Unit;
import org.apache.ibatis.annotations.Param;

import com.lans.scm.bean.GoodsUnit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
 * @author HP
 * @description 针对表【goods_unit】的数据库操作Mapper
 * @createDate 2024-02-04 16:18:45
 * @Entity com.lans.scm.bean.GoodsUnit
 */
public interface GoodsUnitMapper extends BaseMapper<GoodsUnit> {
    @Select(" select  gu.*," +
            " u1.name as currUnitName," +
            " u2.name as baseUnitName" +
            " from goods_unit gu" +
            "  left join unit u1 on  gu.unit_id = u1.id" +
            "  left join unit u2 on  gu.unit_base_id = u2.id" +
            " where gu.goodId = #{goodId}")
    List<GoodsUnit> queryByGoodId(@Param("goodId") long goodId);

    int deleteByGoodId(@Param("goodId") Integer goodId);

    @Select("SELECT  u.*,gu.ratio FROM unit  u " +
            "INNER JOIN goods_unit gu" +
            " ON gu.type = #{unitType} AND gu.goodId = #{goodsId} AND  gu.unit_id = u.id ")
    Unit findUnitByType(@Param("goodsId") long goodsId, @Param("unitType") int unitType);

    @Select(" select  gu.*," +
            " u1.name as currUnitName," +
            " u2.name as baseUnitName" +
            " from goods_unit gu" +
            "  left join unit u1 on  gu.unit_id = u1.id" +
            "  left join unit u2 on  gu.unit_base_id = u2.id" +
            " where gu.goodId = #{goodId} and gu.type = #{unitType}")
    GoodsUnit findGoodsUnitByType(@Param("goodId") long goodId,@Param("unitType") int unitType);

    @Select("SELECT * FROM goods_unit WHERE goodId = #{goodId} AND unit_id = (SELECT id FROM unit WHERE NAME = #{unitName}) LIMIT 1")
    GoodsUnit findUnitByUnitName(@Param("goodId")Integer goodsId,@Param("unitName") String unitName);
}




