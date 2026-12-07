package com.lans.scm.service;

import com.lans.scm.bean.GoodsSpuOptionValue;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author lsg
* @description 针对表【goods_spu_option_value】的数据库操作Service
* @createDate 2025-12-11 10:44:33
*/
public interface GoodsSpuOptionValueService extends IService<GoodsSpuOptionValue> {

    String getSimpleOptionValue(Long goodsId);
}
