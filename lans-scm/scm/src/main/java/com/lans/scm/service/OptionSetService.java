package com.lans.scm.service;

import com.lans.scm.bean.OptionSet;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【option_set】的数据库操作Service
* @createDate 2025-12-09 09:55:49
*/
public interface OptionSetService extends IService<OptionSet> {
    /**
     * 根据企业ID获取所有选项集及其选项值
     * @param enterpriseId 企业ID
     * @return 选项集列表
     */
    List<OptionSet> getByEnterpriseIdWithValues(int enterpriseId);
    List<OptionSet> getByEnterpriseIdWithValues2(int enterpriseId);
    List<OptionSet> getByEnterpriseIdWithValues3(int enterpriseId);
    List<OptionSet> getByEnterpriseIdWithValues4(int enterpriseId);
}