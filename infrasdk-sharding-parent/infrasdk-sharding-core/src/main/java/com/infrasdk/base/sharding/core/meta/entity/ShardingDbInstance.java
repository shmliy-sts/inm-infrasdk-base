package com.infrasdk.base.sharding.core.meta.entity;

public class ShardingDbInstance {
    private Long id;
    private String instanceCode;
    private String jdbcUrl;
    private String username;
    private String password;
    private String poolPropsJson;
    private Integer isEnabled;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInstanceCode() {
        return instanceCode;
    }

    public void setInstanceCode(String instanceCode) {
        this.instanceCode = instanceCode;
    }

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

    public String getPoolPropsJson() {
        return poolPropsJson;
    }

    public void setPoolPropsJson(String poolPropsJson) {
        this.poolPropsJson = poolPropsJson;
    }

    public Integer getIsEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Integer isEnabled) {
        this.isEnabled = isEnabled;
    }
}
