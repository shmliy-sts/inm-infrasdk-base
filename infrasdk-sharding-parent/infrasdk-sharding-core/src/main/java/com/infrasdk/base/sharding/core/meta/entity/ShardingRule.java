package com.infrasdk.base.sharding.core.meta.entity;

public class ShardingRule {
    private Long id;
    private String logicTable;
    private String routeType;       // HASH | LIST
    private String shardKeyExpr;    // userId / ctx.userId / header.X-UID
    private Integer whitelistEnabled;
    private Long ruleRefId;
    private Integer isEnabled;
    private String remark;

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

    public String getRouteType() {
        return routeType;
    }

    public void setRouteType(String routeType) {
        this.routeType = routeType;
    }

    public String getShardKeyExpr() {
        return shardKeyExpr;
    }

    public void setShardKeyExpr(String shardKeyExpr) {
        this.shardKeyExpr = shardKeyExpr;
    }

    public Integer getWhitelistEnabled() {
        return whitelistEnabled;
    }

    public void setWhitelistEnabled(Integer whitelistEnabled) {
        this.whitelistEnabled = whitelistEnabled;
    }

    public Long getRuleRefId() {
        return ruleRefId;
    }

    public void setRuleRefId(Long ruleRefId) {
        this.ruleRefId = ruleRefId;
    }

    public Integer getIsEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Integer isEnabled) {
        this.isEnabled = isEnabled;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
