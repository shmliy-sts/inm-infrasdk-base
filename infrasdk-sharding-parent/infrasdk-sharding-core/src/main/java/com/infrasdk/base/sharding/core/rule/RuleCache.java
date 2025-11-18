package com.infrasdk.base.sharding.core.rule;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.infrasdk.base.sharding.core.meta.entity.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class RuleCache {
    private final Cache<String, ShardingRule> ruleByLogic = Caffeine.newBuilder().expireAfterWrite(Duration.ofSeconds(60)).maximumSize(5000).build();
    private final Cache<String, ShardingHashRule> hashByLogic = Caffeine.newBuilder().expireAfterWrite(Duration.ofSeconds(60)).maximumSize(5000).build();
    private final Map<String, List<ShardingListRule>> listByLogic = new ConcurrentHashMap<>();
    private final Map<Integer, ShardingDbName> dbIndexMap = new ConcurrentHashMap<>();
    private final Map<String, ShardingDbName> dbCodeMap = new ConcurrentHashMap<>();
    private final Map<String, ShardingDbInstance> instByCode = new ConcurrentHashMap<>();

    public void putRule(ShardingRule r) {
        if (r != null) ruleByLogic.put(r.getLogicTable(), r);
    }

    public Optional<ShardingRule> getRule(String logic) {
        return Optional.ofNullable(ruleByLogic.getIfPresent(logic));
    }

    public void putHash(ShardingHashRule r) {
        if (r != null) hashByLogic.put(r.getLogicTable(), r);
    }

    public Optional<ShardingHashRule> getHash(String logic) {
        return Optional.ofNullable(hashByLogic.getIfPresent(logic));
    }

    public void putList(String logic, List<ShardingListRule> rules) {
        listByLogic.put(logic, rules == null ? List.of() : rules);
    }

    public List<ShardingListRule> getList(String logic) {
        return listByLogic.getOrDefault(logic, List.of());
    }

    public void putDbIndex(ShardingDbName db) {
        dbIndexMap.put(db.getDbIndex(), db);
        dbCodeMap.put(db.getDbCode(), db);
    }

    public Optional<ShardingDbName> getDbByIndex(int index) {
        return Optional.ofNullable(dbIndexMap.get(index));
    }

    public Optional<ShardingDbName> getDbByCode(String code) {
        return Optional.ofNullable(dbCodeMap.get(code));
    }

    public void putInstance(ShardingDbInstance i) {
        instByCode.put(i.getInstanceCode(), i);
    }

    public Optional<ShardingDbInstance> getInstance(String code) {
        return Optional.ofNullable(instByCode.get(code));
    }
}
