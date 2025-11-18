package com.infrasdk.base.sharding.core.ds;

import com.infrasdk.base.sharding.core.meta.entity.ShardingDbInstance;
import com.infrasdk.base.sharding.core.meta.entity.ShardingDbName;
import com.infrasdk.base.sharding.core.rule.RuleCache;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DataSourceRegistry {
    private final RuleCache cache;
    private final Map<String, DataSource> pool = new ConcurrentHashMap<>();

    public DataSourceRegistry(RuleCache cache) {
        this.cache = cache;
    }

    static String joinJdbcUrl(String base, String dbName) {
        if (base == null || base.isEmpty()) return base;
        int q = base.indexOf('?');
        if (q < 0) {
            return base.endsWith("/") ? (base + dbName) : (base + "/" + dbName);
        }
        String prefix = base.substring(0, q);
        String suffix = base.substring(q); // 包含 '?'
        if (!prefix.endsWith("/")) prefix = prefix + "/";
        return prefix + dbName + suffix;
    }

    public DataSource getOrCreate(String dbCode) {
        return pool.computeIfAbsent(dbCode, k -> {
            ShardingDbName db = cache.getDbByCode(dbCode).orElseThrow(() -> new IllegalStateException("dbCode not found: " + dbCode));
            ShardingDbInstance inst = cache.getInstance(db.getInstanceCode()).orElseThrow(() -> new IllegalStateException("instance not found: " + db.getInstanceCode()));
            HikariConfig cfg = new HikariConfig();
            cfg.setJdbcUrl(joinJdbcUrl(inst.getJdbcUrl(), db.getDbName()));
            cfg.setUsername(inst.getUsername());
            cfg.setPassword(inst.getPassword());
            cfg.setMaximumPoolSize(20);
            cfg.setMinimumIdle(1);
            cfg.setPoolName("sharding-" + dbCode);
            return new HikariDataSource(cfg);
        });
    }
}
