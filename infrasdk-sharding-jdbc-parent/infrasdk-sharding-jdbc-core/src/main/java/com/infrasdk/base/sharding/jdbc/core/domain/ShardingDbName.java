package com.infrasdk.base.sharding.jdbc.core.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * /** 规则库表：sharding_db_name（dsName -> 物理库）
 */
@TableName("sharding_db_name")
public class ShardingDbName {
    @TableId
    private Long id;

    /**
     * 归属实例ID
     */
    @TableField("instance_id")
    private Long instanceId;

    /**
     * 逻辑数据源名 ds_0..ds_3
     */
    @TableField("ds_name")
    private String dsName;

    /**
     * 物理库名 schema
     */
    @TableField("db_name")
    private String dbName;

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

    public Long getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(Long instanceId) {
        this.instanceId = instanceId;
    }

    public String getDsName() {
        return dsName;
    }

    public void setDsName(String dsName) {
        this.dsName = dsName;
    }

    public String getDbName() {
        return dbName;
    }

    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }
}
