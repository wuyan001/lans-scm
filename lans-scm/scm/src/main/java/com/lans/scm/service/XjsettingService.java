package com.lans.scm.service;

import com.lans.scm.bean.Xjsetting;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author HP
* @description 针对表【xjsetting】的数据库操作Service
* @createDate 2024-07-11 16:02:19
*/
public interface XjsettingService extends IService<Xjsetting> {

    List<Xjsetting> listByMdId(Integer mdId);
}
