package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Goods;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.bean.Supplier;
import com.lans.scm.mapper.SupplierMapper;
import com.lans.scm.service.GoodstypeService;
import com.lans.scm.mapper.GoodstypeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【goodstype】的数据库操作Service实现
* @createDate 2024-02-03 17:09:36
*/
@Service
public class GoodstypeServiceImpl extends ServiceImpl<GoodstypeMapper, Goodstype> implements GoodstypeService{

    @Autowired
    GoodstypeMapper goodstypeMapper;
    @Autowired
    SupplierMapper supplierMapper;
    @Override
    public List<Integer> getIdsByParentId(int parentId) {
        return goodstypeMapper.getIdsByParentId(parentId);
    }

    @Override
    public Goodstype getUpperGoodsType(int id) {
        return recycle(getById(id));
    }

    @Override
    public Goodstype getUpperSecondGoodsType(int id) {
        Goodstype goodstype = getById(id);
        if (goodstype.getParentId() == 0){
            return  goodstype;
        }
        return recycle_second(goodstype);
    }

    private Goodstype recycle(Goodstype goodstype) {
        if (goodstype.getParentId() == 0 ){
            return   goodstype;
        }else{
            //getById--类别被删除后,这里会报空指针异常
          return   recycle(getById(goodstype.getParentId()));
        }
    }
    private Goodstype recycle_second(Goodstype second_goodstype) {
        Goodstype goodstype_up = getById(second_goodstype.getParentId());
        if (goodstype_up.getParentId() == 0){
            return   second_goodstype;
        }else{
            return recycle_second(goodstype_up);
        }
    }
}




