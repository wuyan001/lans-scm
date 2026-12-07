package com.lans.scm.mapper;

import com.lans.scm.bean.OptionSet;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.bean.OptionValue;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
* @author lsg
* @description 针对表【option_set】的数据库操作Mapper
* @createDate 2025-12-09 09:55:49
* @Entity com.lans.scm.bean.OptionSet
*/
public interface OptionSetMapper extends BaseMapper<OptionSet> {
    /**
     * 根据企业ID查询OptionSet及其关联的OptionValue
     * @param enterpriseId 企业ID
     * @return OptionSet列表
     */

    @Select("SELECT  os.*,ov.* FROM option_set os LEFT  JOIN option_value ov ON ov.`pid` = os.`id`")
    @ResultMap("OptionSetWithValuesResultMap")
    List<OptionSet> selectByEnterpriseIdWithValues(int enterpriseId);



    @Select("SELECT os.*, ov.pid as values_pid, ov.text as values_text, ov.id as values_id " +
            "FROM option_set os " +
            "LEFT JOIN option_value ov ON os.id = ov.pid " +
            "WHERE os.enterpriseId = #{enterpriseId}")
    @ResultMap("OptionSetWithValuesResultMap2")
    List<OptionSet> selectByEnterpriseIdWithValues2(int enterpriseId);


    @Select("SELECT * FROM option_set WHERE enterpriseId = #{enterpriseId}")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "label", column = "label"),
            @Result(property = "enterpriseId", column = "enterpriseId"),
            @Result(property = "values", column = "id",
                    many = @Many(select = "findOptionValuesByPid"))
    })
    List<OptionSet> selectByEnterpriseIdWithValues3(int enterpriseId);


    @Select("SELECT id, pid, text FROM option_value WHERE pid = #{pid}")
    List<OptionValue> findOptionValuesByPid(@Param("pid") int pid);


    List<OptionSet> selectByEnterpriseIdWithValues4(int enterpriseId);
}