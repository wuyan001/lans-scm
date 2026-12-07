package com.lans.scm.service;

import cn.hutool.core.lang.Pair;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderItem;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.json.OrderActualPojo;
import com.lans.scm.json.mobile.OrderPojo;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

/**
* @author HP
* @description 针对表【order_item】的数据库操作Service
* @createDate 2024-03-05 19:55:38
*/
public interface OrderItemService extends IService<OrderItem> {

    /**
     * list集合中有多个同一个商品的详单,合并成一个
     */
  List<OrderItem> handler_hb_bygoodsid(List<OrderItem> list);

  /**
   * list集合中有多个同一个商品的详单,合并成一个
   */
  List<OrderItem> handler_hb_bygoodsid2(List<OrderItem> list);
  List<OrderItem> handler_hb_bygoodsid3(List<OrderItem> list);


  /**
   * list集合中过滤获取未生成电子秤单据之前的所有详单--方便统一管理
   */
  List<OrderItem> getUnweightItems(List<OrderItem> list);

  /**
   * list集合中获取已关单的单据
   */
  List<OrderItem> getWeightItems(List<OrderItem> list);

    /**'
     * 计算金额
     */
  String calTotalMoney(List<OrderItem> list);
  String calTotalMoney2(List<OrderItem> list);

  String calActualTotalMoney(List<OrderItem> list);
  Pair<String,String> calActualCountAndMoney(List<OrderItem> list);
    OrderActualPojo calOrderAndActualCountAndMoney(List<OrderItem> list);

    /**
     * 依据详单获取订单上的时间跨度
     * @param list
     * @return
     */
  String calTimeLengthByItems(List<OrderItem> list);


  int deleteByOrderId_real(long orderId);

  int deleteByOrderIds_real(String orderIds);

  /**
   * 配送中心视角----小程序上接单给单据依据总部供应商显示
   */
  List<OrderPojo> buildZbGysPszxOrder(List<OrderItem> list);

    void addMultiUnitAttr(OrderItem item);

}
