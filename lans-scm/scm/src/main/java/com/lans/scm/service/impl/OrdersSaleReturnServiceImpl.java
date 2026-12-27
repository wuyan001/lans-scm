package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrdersSaleReturn;
import com.lans.scm.service.OrdersSaleReturnService;
import com.lans.scm.mapper.OrdersSaleReturnMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【orders_sale_return】的数据库操作Service实现
 */
@Service
public class OrdersSaleReturnServiceImpl extends ServiceImpl<OrdersSaleReturnMapper, OrdersSaleReturn>
        implements OrdersSaleReturnService {

}
