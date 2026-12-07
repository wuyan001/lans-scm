package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.OrderItemDzs;
import com.lans.scm.bean.User;
import com.lans.scm.common.DzState;
import com.lans.scm.service.*;
import com.lans.scm.mapper.OrderItemDzsMapper;
import com.lans.scm.util.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author HP
 * @description 针对表【order_item_dzs】的数据库操作Service实现
 * @createDate 2024-05-29 09:43:10
 */
@Service
public class OrderItemDzsServiceImpl extends ServiceImpl<OrderItemDzsMapper, OrderItemDzs>
        implements OrderItemDzsService {

    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrderService orderService;
    @Autowired
    RoleService roleService;
    @Autowired
    UserService userService;

    @Override
    public void generateByOrderItem(OrderItem orderItem,int uid) {
       int roleType = roleService.getRoleTypeByUid(uid);
        User user = userService.getById(uid);
        //生成记录
        OrderItemDzs dzs = new OrderItemDzs();
        dzs.setYsItemId(orderItem.getId());
        dzs.setDzTime(DateUtils.get_hms2());
        dzs.setYsOrderId(orderItem.getOrderId());
        dzs.setUname(user.getNickname());
        dzs.setActualPrice(orderItem.getActualPrice());
        dzs.setDzPs(orderItem.getDzPs());
        dzs.setDzOrderCount(orderItem.getOrderCount());
        dzs.setType(orderItem.getOrderItemDzType());
        dzs.setDzPrice(orderItem.getDzPrice());
        dzs.setUid(uid);
        dzs.setRoleType(roleType);
        save(dzs);
    }

    @Override
    public OrderItemDzs getOtherLastDzItem(Long ysItemId, int roleType) {
        //获取最新的数据
        OrderItemDzs dzs = lambdaQuery()
                .eq(OrderItemDzs::getYsItemId, ysItemId)
                .ne(OrderItemDzs::getRoleType, roleType)
                .orderByDesc(OrderItemDzs::getId)
                .last("limit 1")
                .one();
        return dzs;
    }

    @Override
    public OrderItemDzs getLastDzItem(Long ysItemId, int roleType) {
        //获取最新的数据
        OrderItemDzs dzs = lambdaQuery()
                .eq(OrderItemDzs::getYsItemId, ysItemId)
                .eq(OrderItemDzs::getRoleType, roleType)
                .orderByDesc(OrderItemDzs::getId)
                .last("limit 1")
                .one();
        return dzs;
    }

    @Override
    public OrderItemDzs getFirstCyDzItem(Long ysItemId, int roleType) {
        //1.获取第一条有差异的数据
        OrderItemDzs dzs = lambdaQuery()
                .eq(OrderItemDzs::getYsItemId, ysItemId)
                .eq(OrderItemDzs::getRoleType, roleType)
                .apply("dzPrice != actualPrice")
                .orderByAsc(OrderItemDzs::getId)
                .last("limit 1")
                .one();
        return  dzs;
    }

    @Override
    public int getDzState(int roleType, Long ysItemId) {
        int dzState = DzState.NORMAL;
        OrderItemDzs lastItem = getLastDzItem(ysItemId, roleType);
        if (lastItem != null){
             String dzPrice = lastItem.getDzPrice();
             if (dzPrice == null || dzPrice.isEmpty()){
                 dzState=  DzState.REJECT;
             }else{
                 float price_dz = Float.parseFloat(lastItem.getDzPrice());
                 float price_actual = Float.parseFloat(lastItem.getActualPrice());
                 if (price_dz == price_actual){
                     dzState=  DzState.AGREEN;
                 }else {
                     dzState=  DzState.REJECT;
                 }
             }

        }
        return dzState;
    }
}




