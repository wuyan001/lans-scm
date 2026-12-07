package com.lans.scm.service;

import com.lans.scm.bean.Goods;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.InventoryItems;

import java.util.List;

/**
* @author HP
* @description 针对表【goods】的数据库操作Service
* @createDate 2024-02-04 16:12:52
*/
public interface GoodsService extends IService<Goods> {

    /**增加单位,类别*/
    public void  addAttr(Goods goods);
    public void addBaseAttr(Goods goods);
    public void addCartAttr_md(List<Goods> list, int uid);
    public void addCartAttr_pszx(List<Goods> list, int uid);
//    public void setUnitAndRatio(Goods goods);
    public boolean isDayCare(int mdId,Goods goods);
    List<Goods>listBygoodsNameDim(String goodsName,int enterpriseId);
//    List<Goods>listByGoodsNameDimWithTypeName(String goodsName,int enterpriseId);
    List<InventoryItems> listInventoryItemsBygoodsNameDim(String goodsName, Integer mdId, int enterpriseId);

}
