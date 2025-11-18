package com.infrasdk.base.sharding.jdbc.core.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 规则库表：sharding_db_instance
 */
@TableName("sharding_db_instance")
public class ShardingDbInstance {

    /**
     * 主键
     */
    @TableId
    private Long id;

    /**
     * 实例名（唯一标识）
     */
    @TableField("instance_name")
    private String instanceName;

    /**
     * 实例 JDBC 前缀
     */
    @TableField("jdbc_url")
    private String jdbcUrl;

    /**
     * 用户名
     */
    @TableField("username")
    private String username;

    /**
     * 密码（建议密文）
     */
    @TableField("password")
    private String password;

    /**
     * 是否默认实例
     */
    @TableField("is_default")
    private Boolean defaultInstance;

    /**
     * 启用标记
     */
    @TableField("enabled")
    private Integer enabled;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInstanceName() {
        return instanceName;
    }

    public void setInstanceName(String instanceName) {
        this.instanceName = instanceName;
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

    public Boolean getDefaultInstance() {
        return defaultInstance;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    /**
     * 是否默认实例
     */
    public boolean isDefaultInstance() {
        return Boolean.TRUE.equals(defaultInstance);
    }

    public void setDefaultInstance(Boolean defaultInstance) {
        this.defaultInstance = defaultInstance;
    }
}
