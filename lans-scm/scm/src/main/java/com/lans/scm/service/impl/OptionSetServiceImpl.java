package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OptionSet;
import com.lans.scm.bean.OptionValue;
import com.lans.scm.mapper.OptionSetMapper;
import com.lans.scm.service.OptionSetService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author lsg
* @description 针对表【option_set】的数据库操作Service实现
* @createDate 2025-12-09 09:55:49
*/
@Service
public class OptionSetServiceImpl extends ServiceImpl<OptionSetMapper, OptionSet>
    implements OptionSetService{
    
    @Override
    public List<OptionSet> getByEnterpriseIdWithValues(int enterpriseId) {
        return this.baseMapper.selectByEnterpriseIdWithValues(enterpriseId);
    }

    @Override
    public List<OptionSet> getByEnterpriseIdWithValues2(int enterpriseId) {
        return this.baseMapper.selectByEnterpriseIdWithValues2(enterpriseId);
    }
    @Override
    public List<OptionSet> getByEnterpriseIdWithValues3(int enterpriseId) {
        return this.baseMapper.selectByEnterpriseIdWithValues3(enterpriseId);
    }
    @Override
    public List<OptionSet> getByEnterpriseIdWithValues4(int enterpriseId) {
        return this.baseMapper.selectByEnterpriseIdWithValues4(enterpriseId);
    }
}