package com.lans.scm.util;

import com.lans.scm.bean.GoodsUnit;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.service.GoodsUnitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class UnitCheckUtils {
    @Autowired
    private GoodsUnitService goodsUnitService;

    public   boolean isWeightType(String unit) {
        if (unit == null){
            return  false;
        }
        return unit.contains("k") || unit.contains("g") || unit.contains("斤");
    }

    public BigDecimal getBaseActualCountByOrderItem(OrderItem item){
        //1.只有一个单位--那么实收就是主数量
        if (item.getUnit().equals(item.getBaseUnitName())){
            System.out.println("11111111111111");
//            item.setBaseActualCount(new BigDecimal(item.getActualCount()));
            return  new BigDecimal(item.getActualCount());
        }else{
            //可能有多个单位---下单的单位和主单位不一样
            //2.既要重量,又要数量----白条:斤/kg/头
            if (item.isMultiUnit()){
                //即使是多计量---下单是kg--那么这里是需要计算比例的
                System.out.println("2222222222222222222");
                if (isWeightType(item.getUnit())){ //下单是kg---主单位是斤---那么这里就需要查找比例--计算后再设置
                    GoodsUnit goodsUnit = goodsUnitService.findUnitByUnitName(item.getGoodsId(), item.getUnit());
                    if (goodsUnit != null){
                        System.out.println("333333333333333333");
                        //计算实收量
                        BigDecimal baseActualCount = goodsUnit.getRatio().multiply(new BigDecimal(item.getActualCount()));
//                        item.setBaseActualCount(baseActualCount);
                        return  baseActualCount;

                    }else{ //找不到比例--就按照1来处理
                        System.out.println("4444444444444444444");

//                        item.setBaseActualCount(new BigDecimal(item.getActualCount()));
                        return new BigDecimal(item.getActualCount());

                    }
                }else{ //下单是1头----电子秤验收那里--是依据主单位进行称重的---所以这里直接用实收就可以
//                    item.setBaseActualCount(new BigDecimal(item.getActualCount()));
                    return  new BigDecimal(item.getActualCount());
                }
            }else{
                //3.不是既要重量又要数量---但是下单的单位和主单位还不一样---那么就是: 斤/kg ;  个/件的关系
                //此种情况下---actualCount就是对应着下单的单位---所以需要找出比例来
                GoodsUnit goodsUnit = goodsUnitService.findUnitByUnitName(item.getGoodsId(), item.getUnit());
                if (goodsUnit != null){
                    System.out.println("333333333333333333");
                    //计算实收量
                    BigDecimal baseActualCount = goodsUnit.getRatio().multiply(new BigDecimal(item.getActualCount()));
//                    item.setBaseActualCount(baseActualCount);
                    return  baseActualCount;

                }else{ //找不到比例--就按照1来处理
//                    item.setBaseActualCount(new BigDecimal(item.getActualCount()));
                    return  new BigDecimal(item.getActualCount());

                }
            }

        }
    }
}
