package com.infrasdk.base.sharding.starter;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "infrasdk.sharding")
public class InfrasdkShardingProperties {
    private boolean enabled = true;
    private MetaDatasource metaDatasource = new MetaDatasource();
    private List<String> keyCandidates = List.of("userId", "uid", "customerId");
    private boolean denyMissingShardKey = true;
    private String fallbackDb;
    private List<String> logicTables;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public MetaDatasource getMetaDatasource() {
        return metaDatasource;
    }

    public void setMetaDatasource(MetaDatasource metaDatasource) {
        this.metaDatasource = metaDatasource;
    }

    public List<String> getKeyCandidates() {
        return keyCandidates;
    }

    public void setKeyCandidates(List<String> keyCandidates) {
        this.keyCandidates = keyCandidates;
    }

    public boolean isDenyMissingShardKey() {
        return denyMissingShardKey;
    }

    public void setDenyMissingShardKey(boolean denyMissingShardKey) {
        this.denyMissingShardKey = denyMissingShardKey;
    }

    public String getFallbackDb() {
        return fallbackDb;
    }

    public void setFallbackDb(String fallbackDb) {
        this.fallbackDb = fallbackDb;
    }

    public List<String> getLogicTables() {
        return logicTables;
    }

    public void setLogicTables(List<String> logicTables) {
        this.logicTables = logicTables;
    }

    public static class MetaDatasource {
        private String jdbcUrl;
        private String username;
        private String password;

        public String getJdbcUrl() {
            return jdbcUrl;
        }

        public void setJdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
