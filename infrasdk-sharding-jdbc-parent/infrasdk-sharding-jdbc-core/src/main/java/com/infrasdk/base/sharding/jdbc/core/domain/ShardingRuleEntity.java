package com.infrasdk.base.sharding.jdbc.core.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 规则库表：sharding_rule（白名单 + 表级规则绑定）
 */
@TableName("sharding_rule")
public class ShardingRuleEntity {
    @TableId
    private Long id;

    @TableField("logic_table")
    private String logicTable;

    @TableField("db_rule_code")
    private String dbRuleCode;

    @TableField("table_rule_code")
    private String tableRuleCode;

    @TableField("white_listed")
    private Integer whiteListed;

    @TableField("enabled")
    private Integer enabled;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLogicTable() {
        return logicTable;
    }

    public void setLogicTable(String logicTable) {
        this.logicTable = logicTable;
    }

    public String getDbRuleCode() {
        return dbRuleCode;
    }

    public void setDbRuleCode(String dbRuleCode) {
        this.dbRuleCode = dbRuleCode;
    }

    public String getTableRuleCode() {
        return tableRuleCode;
    }

    public void setTableRuleCode(String tableRuleCode) {
        this.tableRuleCode = tableRuleCode;
    }

    public Integer getWhiteListed() {
        return whiteListed;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    /**
     * 是否白名单
     */
    public boolean isWhiteListed() {
        return Integer.valueOf(1).equals(whiteListed);
    }

    public void setWhiteListed(Integer whiteListed) {
        this.whiteListed = whiteListed;
    }
}
