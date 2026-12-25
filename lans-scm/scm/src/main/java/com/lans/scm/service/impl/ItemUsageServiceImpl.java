package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.ItemUsage;
import com.lans.scm.mapper.ItemUsageMapper;
import com.lans.scm.service.ItemUsageService;
import org.springframework.stereotype.Service;

/**
 * 针对表【item_usage(菜品销售耗用主表)】的数据库操作Service实现
 */
@Service
public class ItemUsageServiceImpl extends ServiceImpl<ItemUsageMapper, ItemUsage>
    implements ItemUsageService {
}
