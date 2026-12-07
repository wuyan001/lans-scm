package com.lans.scm.service;

import com.lans.scm.bean.Order;
import com.baomidou.mybatisplus.extension.service.IService;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

/**
* @author HP
* @description 针对表【order】的数据库操作Service
* @createDate 2024-03-05 20:45:12
*/
public interface OrderService extends IService<Order> {

    int  getDzState(Order order);
}
