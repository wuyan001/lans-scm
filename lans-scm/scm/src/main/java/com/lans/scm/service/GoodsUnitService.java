package com.lans.scm.service;

import com.lans.scm.bean.GoodsUnit;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.Unit;

import java.util.List;

/**
* @author HP
* @description 针对表【goods_unit】的数据库操作Service
* @createDate 2024-02-04 16:18:45
*/
public interface GoodsUnitService extends IService<GoodsUnit> {
    Unit findUnitByType(long goodsId, int unitType);
    GoodsUnit findGoodsUnitByType(long goodsId, int unitType);

    List<GoodsUnit> queryListUnits(Integer goodsId);

    void removeByGoodsId(Integer goodsId);

    GoodsUnit findUnitByUnitName(Integer goodsId,String unitName);
}
