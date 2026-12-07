package com.lans.scm.service;

import com.lans.scm.bean.Bom;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.BomItem;
import com.lans.scm.bean.Pretask;

import java.math.BigDecimal;
import java.util.List;

/**
* @author lsg
* @description 针对表【bom】的数据库操作Service
* @createDate 2025-12-16 08:36:54
*/
public interface BomService extends IService<Bom> {
  List<BomItem> listItemsByGoodsId(long goodsId);
  List<BomItem> listNestedProcessItemsByGoodsId(long goodsId);
//  void buildNestBomItemByPretask(Pretask pretask);
}
