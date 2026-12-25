package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.ItemUsageDetail;
import com.lans.scm.mapper.ItemUsageDetailMapper;
import com.lans.scm.service.ItemUsageDetailService;
import org.springframework.stereotype.Service;

/**
 * 针对表【item_usage_detail(菜品耗用明细表)】的数据库操作Service实现
 */
@Service
public class ItemUsageDetailServiceImpl extends ServiceImpl<ItemUsageDetailMapper, ItemUsageDetail>
    implements ItemUsageDetailService {
}
