package com.infrasdk.base.sharding.jdbc.core.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 规则库表：sharding_hash_rule（DB/TABLE 两种 scope）
 */
@TableName("sharding_hash_rule")
public class ShardingHashRule {
    @TableId
    private Long id;

    @TableField("rule_code")
    private String ruleCode;

    // DB / TABLE
    @TableField("scope")
    private String scope;

    // 4 / 16
    @TableField("mod_value")
    private Integer mod_value;

    @TableField("pad_width")
    private Integer padWidth;

    @TableField("enabled")
    private Integer enabled;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public void setRuleCode(String ruleCode) {
        this.ruleCode = ruleCode;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public Integer getMod_value() {
        return mod_value;
    }

    public void setMod_value(Integer mod_value) {
        this.mod_value = mod_value;
    }

    public Integer getPadWidth() {
        return padWidth;
    }

    public void setPadWidth(Integer padWidth) {
        this.padWidth = padWidth;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }
}
