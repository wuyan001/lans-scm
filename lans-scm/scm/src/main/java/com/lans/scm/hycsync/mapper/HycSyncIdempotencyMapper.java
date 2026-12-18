package com.lans.scm.hycsync.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface HycSyncIdempotencyMapper extends BaseMapper<HycSyncIdempotency> {
}
