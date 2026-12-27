package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.LendOrderItem;
import com.lans.scm.service.LendOrderItemService;
import com.lans.scm.mapper.LendOrderItemMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【order_item_lend】的数据库操作Service实现
 */
@Service
public class LendOrderItemServiceImpl extends ServiceImpl<LendOrderItemMapper, LendOrderItem>
        implements LendOrderItemService {

}
