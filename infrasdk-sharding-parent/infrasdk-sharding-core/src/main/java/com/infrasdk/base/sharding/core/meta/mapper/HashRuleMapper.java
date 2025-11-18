package com.infrasdk.base.sharding.core.meta.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.infrasdk.base.sharding.core.meta.entity.ShardingHashRule;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface HashRuleMapper extends BaseMapper<ShardingHashRule> {
}
