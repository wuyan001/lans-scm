package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.LendOrder;
import com.lans.scm.service.LendOrderService;
import com.lans.scm.mapper.LendOrderMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【orders_lend】的数据库操作Service实现
 */
@Service
public class LendOrderServiceImpl extends ServiceImpl<LendOrderMapper, LendOrder>
        implements LendOrderService {

}
