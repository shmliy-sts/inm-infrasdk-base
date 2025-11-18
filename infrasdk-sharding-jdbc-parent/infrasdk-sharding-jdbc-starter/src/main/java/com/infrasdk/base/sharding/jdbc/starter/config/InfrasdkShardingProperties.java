package com.infrasdk.base.sharding.jdbc.starter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 业务只配置“规则元库连接 + 是否打印 SQL”
 */
@ConfigurationProperties(prefix = "infrasdk.sharding")
public class InfrasdkShardingProperties {

    /**
     * sql-show 透传给 ShardingSphere
     */
    private boolean sqlShow = false;

    public boolean isSqlShow() {
        return sqlShow;
    }

    public void setSqlShow(boolean sqlShow) {
        this.sqlShow = sqlShow;
    }
}