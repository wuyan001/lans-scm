package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Unit;
import com.lans.scm.service.UnitService;
import com.lans.scm.mapper.UnitMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
* @author HP
* @description 针对表【unit】的数据库操作Service实现
* @createDate 2024-02-02 11:51:45
*/
@Service
public class UnitServiceImpl extends ServiceImpl<UnitMapper, Unit> implements UnitService{

    @Autowired
    UnitMapper unitMapper;
    @Override
    public int findIdByName(String wd) {
        return unitMapper.findIdByName(wd);
    }


}




