package com.lans.scm.service;

import cn.hutool.core.lang.Pair;
import com.lans.scm.bean.OrderItemPurchase;
import com.lans.scm.bean.Pretask;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【pretask】的数据库操作Service
* @createDate 2025-12-25 18:35:03
*/
public interface PretaskService extends IService<Pretask> {

    Pair<String,String> getPairSaleRelaitonIds(List<Pretask>  list);

}
