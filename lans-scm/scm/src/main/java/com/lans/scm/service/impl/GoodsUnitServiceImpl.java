package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.GoodsUnit;
import com.lans.scm.bean.Unit;
import com.lans.scm.service.GoodsUnitService;
import com.lans.scm.mapper.GoodsUnitMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【goods_unit】的数据库操作Service实现
* @createDate 2024-02-04 16:18:45
*/
@Service
public class GoodsUnitServiceImpl extends ServiceImpl<GoodsUnitMapper, GoodsUnit>
    implements GoodsUnitService{
    @Autowired
    GoodsUnitMapper goodsUnitMapper;

    @Override
    public Unit findUnitByType(long goodsId, int unitType) {return goodsUnitMapper.findUnitByType(goodsId,unitType);}
    @Override
    public GoodsUnit findGoodsUnitByType(long goodsId, int unitType) {return goodsUnitMapper.findGoodsUnitByType(goodsId,unitType);}
    @Override
    public List<GoodsUnit> queryListUnits(Integer goodsId) {
        return goodsUnitMapper.queryByGoodId(goodsId);
    }



    @Override
    public void removeByGoodsId(Integer goodsId) {
        goodsUnitMapper.deleteByGoodId(goodsId);
    }

    @Override
    public GoodsUnit findUnitByUnitName(Integer goodsId, String unitName) {
        return goodsUnitMapper.findUnitByUnitName(goodsId,unitName);
    }
}




