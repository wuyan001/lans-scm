package com.lans.scm.service;

import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderChuku;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.OrdersReturn;

/**
* @author HP
* @description 针对表【orderschuku】的数据库操作Service
* @createDate 2025-01-04 10:07:17
*/
public interface OrderChukuService extends IService<OrderChuku> {


   void saveMdPickChuKuOrder(Order order);
   void saveMdTuiHuoChuKuOrder(OrdersReturn order);
   //日配的---自动建立出库单--并有流水
   void saveMdAutoChukuOrder(Order order);
   //门店下单--->从仓库中进行出库
   void savePsChuKuOrder(Order order);
}
