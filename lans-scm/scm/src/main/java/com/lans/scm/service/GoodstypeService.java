package com.lans.scm.service;

import com.lans.scm.bean.Goods;
import com.lans.scm.bean.Goodstype;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

/**
* @author HP
* @description 针对表【goodstype】的数据库操作Service
* @createDate 2024-02-03 17:09:36
*/
public interface GoodstypeService extends IService<Goodstype> {
       List<Integer> getIdsByParentId(int parentId);
       //查询最上层的类别
       Goodstype getUpperGoodsType(int id);

       //查询次层id---第二层
       Goodstype getUpperSecondGoodsType(int id);


}
