package com.lans.scm.service;

import com.lans.scm.bean.Goods;
import com.lans.scm.bean.Supplier;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.SupplierGoods;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier】的数据库操作Service
* @createDate 2024-02-13 12:59:04
*/
public interface SupplierService extends IService<Supplier> {

    Supplier getPszx(int enterpriseId);
    List<Supplier> listByMdId(int mdId);

    boolean delById(int supplierId);

    Supplier getByUid(int uid);

    //配送中心的总部供应商-------哪些供应商可以供应这个商品

    List<Supplier> listZbSupplierByGoodsId(int goodsId);

}
