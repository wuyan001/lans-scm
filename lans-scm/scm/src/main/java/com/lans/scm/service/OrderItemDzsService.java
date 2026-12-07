package com.lans.scm.service;

import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.OrderItemDzs;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author HP
* @description 针对表【order_item_dzs】的数据库操作Service
* @createDate 2024-05-29 09:43:10
*/
public interface OrderItemDzsService extends IService<OrderItemDzs> {
    public void generateByOrderItem(OrderItem orderItem,int uid);

    public  OrderItemDzs getOtherLastDzItem(Long ysItemId, int roleType);
    public  OrderItemDzs getLastDzItem(Long ysItemId, int roleType);
    public  OrderItemDzs getFirstCyDzItem(Long ysItemId,int roleType);

    int getDzState(int roleType, Long orderItemId);
}
