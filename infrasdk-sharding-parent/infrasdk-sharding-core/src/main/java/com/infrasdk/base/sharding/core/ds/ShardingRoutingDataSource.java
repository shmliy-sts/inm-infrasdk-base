package com.infrasdk.base.sharding.core.ds;

import com.infrasdk.base.sharding.api.ShardingContext;
import org.springframework.jdbc.datasource.AbstractDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class ShardingRoutingDataSource extends AbstractDataSource {
    private final DataSourceRegistry registry;
    private final DataSource fallback;

    public ShardingRoutingDataSource(DataSourceRegistry registry, DataSource fallback) {
        this.registry = registry;
        this.fallback = fallback;
    }

    private DataSource determine() {
        Object k = ShardingContext.get("dbKey");
        if (k == null) {
            if (fallback != null) return fallback;
            throw new IllegalStateException("No dbKey bound in ShardingContext and no fallback datasource.");
        }
        return registry.getOrCreate(String.valueOf(k));
    }

    @Override
    public Connection getConnection() throws SQLException {
        return determine().getConnection();
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return determine().getConnection(username, password);
    }
}
