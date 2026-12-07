package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Xjsetting;
import com.lans.scm.service.XjsettingService;
import com.lans.scm.mapper.XjsettingMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【xjsetting】的数据库操作Service实现
* @createDate 2024-07-11 16:02:19
*/
@Service
public class XjsettingServiceImpl extends ServiceImpl<XjsettingMapper, Xjsetting>
    implements XjsettingService{
    @Autowired
    XjsettingMapper xjsettingMapper;
    @Override
    public List<Xjsetting> listByMdId(Integer mdId) {
        return xjsettingMapper.listByMdId(mdId);
    }
}




