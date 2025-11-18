package com.infrasdk.base.sharding.core.route;


import com.infrasdk.base.sharding.api.RoutingDecision;
import com.infrasdk.base.sharding.api.ShardKeyResolveContext;
import com.infrasdk.base.sharding.api.ShardingContext;
import com.infrasdk.base.sharding.core.meta.entity.ShardingDbName;
import com.infrasdk.base.sharding.core.meta.entity.ShardingHashRule;
import com.infrasdk.base.sharding.core.meta.entity.ShardingRule;
import com.infrasdk.base.sharding.core.resolve.ResolverChain;
import com.infrasdk.base.sharding.core.rule.RuleCache;
import com.infrasdk.base.sharding.core.sql.SqlRewriter;
import com.infrasdk.base.sharding.core.support.HashRouter;
import com.infrasdk.base.sharding.core.support.SlotAlgorithms;

import java.util.*;

public class RoutingEngine {

    private final RuleCache cache;
    private final ResolverChain resolverChain;
    private final SqlRewriter sqlRewriter;
    private final List<String> logicTablesWhitelist; // optional strict list, null = use DB whitelist (sharding_rule)

    private final boolean denyMissingShardKey;
    private final String fallbackDb; // optional

    public RoutingEngine(RuleCache cache, ResolverChain resolverChain, SqlRewriter rewriter,
                         boolean denyMissingShardKey, String fallbackDb, List<String> logicTablesWhitelist) {
        this.cache = cache;
        this.resolverChain = resolverChain;
        this.sqlRewriter = rewriter;
        this.denyMissingShardKey = denyMissingShardKey;
        this.fallbackDb = fallbackDb;
        this.logicTablesWhitelist = logicTablesWhitelist;
    }

    private static Map<String, String> lowerKey(Map<String, String> in) {
        Map<String, String> m = new HashMap<>();
        in.forEach((k, v) -> m.put(k.toLowerCase(), v));
        return m;
    }

    @SuppressWarnings("unchecked")
    public RoutingDecision decide(String sql, Object paramObject) {
        // 找出 SQL 中出现的逻辑表名集合（通过 TablesNamesFinder 更严谨，这里简单靠规则缓存命中）
        // 为减少解析开销，这里依据 sharding_rule 中配置的 logicTable 来判定是否需要改写
        // 只要 SQL 中包含任一 whitelisted 表，就进入路由。
        Set<String> candidateLogicTables = new HashSet<>();
        for (String logic : getAllLogicTablesFromCache()) {
            if (containsIgnoreCase(sql, logic)) candidateLogicTables.add(logic);
        }
        if (candidateLogicTables.isEmpty()) return RoutingDecision.pass();

        // 仅拦截白名单
        Map<String, String> tableMapping = new HashMap<>();
        String dbKey = null;

        // 解析 shardKey
        Map<String, Object> att = new HashMap<>();
        ShardingContext.getUserId().ifPresent(u -> att.put("ctx.userId", u));
        Object shardKey = resolverChain.resolve(new ShardKeyResolveContext(paramObject, att)).orElse(null);

        for (String logic : candidateLogicTables) {
            Optional<ShardingRule> ruleOpt = cache.getRule(logic);
            if (ruleOpt.isEmpty()) continue; // 非白名单 -> 不拦截
            ShardingRule rule = ruleOpt.get();
            if (!(rule.getWhitelistEnabled() != null && rule.getWhitelistEnabled() == 1 && rule.getIsEnabled() == 1))
                continue;

            if ("LIST".equalsIgnoreCase(rule.getRouteType())) {
                continue;
            }

            if (shardKey == null) {
                if (denyMissingShardKey) {
                    throw new IllegalStateException("Missing shardKey for logic table: " + logic);
                } else if (fallbackDb != null) {
                    dbKey = fallbackDb;
                    // 不改表名（或可拼接默认后缀）
                    continue;
                } else {
                    return RoutingDecision.pass();
                }
            }

            ShardingHashRule h = cache.getHash(logic).orElseThrow(() -> new IllegalStateException("No hash rule for " + logic));
            long slot = "CRC32".equalsIgnoreCase(h.getSlotAlgo()) ? SlotAlgorithms.crc32(shardKey) : Math.abs(shardKey.hashCode());
            int dbIdx = HashRouter.evalDbIndex(slot, h.getDbMod());
            int tblIdx = HashRouter.evalTableIndex(slot, h.getTableMod());
            String tblSuffix = String.format(h.getTableSuffixFmt(), tblIdx);

            ShardingDbName db = cache.getDbByIndex(dbIdx).orElseThrow(() -> new IllegalStateException("No db by index: " + dbIdx));
            dbKey = db.getDbCode(); // 事务内多表需同库，实际使用中建议限制同事务单表或明确同 shardKey

            tableMapping.put(logic.toLowerCase(), logic + "_" + tblSuffix);
        }

        if (dbKey == null) return RoutingDecision.pass();

        String newSql = sqlRewriter.rewrite(sql, lowerKey(tableMapping));
        // SQL 重写在拦截器里做，这里只返回 mapping；为了简洁仍返回 mapping。
        return new RoutingDecision(true, dbKey, tableMapping);
    }

    private boolean containsIgnoreCase(String sql, String logic) {
        return sql.toLowerCase().contains((" " + logic + " ").toLowerCase()) || sql.toLowerCase().contains(("`" + logic + "`").toLowerCase());
    }

    private Set<String> getAllLogicTablesFromCache() {
        // 简化：从规则缓存不可直接遍历，这里可以放一个外部注入集合；为可用性，使用 whitelist 传入
        return logicTablesWhitelist == null ? Set.of() : new HashSet<>(logicTablesWhitelist);
    }
}
