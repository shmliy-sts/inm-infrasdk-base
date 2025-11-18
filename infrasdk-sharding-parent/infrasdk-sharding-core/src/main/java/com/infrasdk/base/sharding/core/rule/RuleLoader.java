package com.infrasdk.base.sharding.core.rule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.infrasdk.base.sharding.core.meta.entity.ShardingDbName;
import com.infrasdk.base.sharding.core.meta.entity.ShardingHashRule;
import com.infrasdk.base.sharding.core.meta.entity.ShardingListRule;
import com.infrasdk.base.sharding.core.meta.entity.ShardingRule;
import com.infrasdk.base.sharding.core.meta.mapper.*;

import java.util.Comparator;

public class RuleLoader {
    private final RuleCache cache;
    private final RuleMapper ruleMapper;
    private final HashRuleMapper hashRuleMapper;
    private final ListRuleMapper listRuleMapper;
    private final DbNameMapper dbNameMapper;
    private final DbInstanceMapper dbInstanceMapper;

    public RuleLoader(RuleCache cache, RuleMapper ruleMapper, HashRuleMapper hashRuleMapper,
                      ListRuleMapper listRuleMapper, DbNameMapper dbNameMapper, DbInstanceMapper dbInstanceMapper) {
        this.cache = cache;
        this.ruleMapper = ruleMapper;
        this.hashRuleMapper = hashRuleMapper;
        this.listRuleMapper = listRuleMapper;
        this.dbNameMapper = dbNameMapper;
        this.dbInstanceMapper = dbInstanceMapper;
    }

    public void loadAll() {
        dbInstanceMapper.selectList(null).forEach(cache::putInstance);
        dbNameMapper.selectList(new LambdaQueryWrapper<ShardingDbName>().eq(ShardingDbName::getIsEnabled, 1)).forEach(cache::putDbIndex);
        hashRuleMapper.selectList(new LambdaQueryWrapper<ShardingHashRule>().eq(ShardingHashRule::getIsEnabled, 1)).forEach(cache::putHash);
        ruleMapper.selectList(new LambdaQueryWrapper<ShardingRule>().eq(ShardingRule::getIsEnabled, 1)).forEach(cache::putRule);
        listRuleMapper.selectList(new LambdaQueryWrapper<ShardingListRule>().eq(ShardingListRule::getIsEnabled, 1))
                .stream().collect(java.util.stream.Collectors.groupingBy(ShardingListRule::getLogicTable))
                .forEach((k, v) -> {
                    v.sort(Comparator.comparingInt(ShardingListRule::getPriority));
                    cache.putList(k, v);
                });
    }
}
