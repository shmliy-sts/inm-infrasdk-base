package com.infrasdk.base.sharding.core.meta.entity;

public class ShardingHashRule {
    private Long id;
    private String logicTable;
    private String slotAlgo;
    private Integer dbMod;
    private Integer tableMod;
    private String dbExpr;
    private String tableExpr;
    private String tableSuffixFmt;
    private Integer isEnabled;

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

    public String getSlotAlgo() {
        return slotAlgo;
    }

    public void setSlotAlgo(String slotAlgo) {
        this.slotAlgo = slotAlgo;
    }

    public Integer getDbMod() {
        return dbMod;
    }

    public void setDbMod(Integer dbMod) {
        this.dbMod = dbMod;
    }

    public Integer getTableMod() {
        return tableMod;
    }

    public void setTableMod(Integer tableMod) {
        this.tableMod = tableMod;
    }

    public String getDbExpr() {
        return dbExpr;
    }

    public void setDbExpr(String dbExpr) {
        this.dbExpr = dbExpr;
    }

    public String getTableExpr() {
        return tableExpr;
    }

    public void setTableExpr(String tableExpr) {
        this.tableExpr = tableExpr;
    }

    public String getTableSuffixFmt() {
        return tableSuffixFmt;
    }

    public void setTableSuffixFmt(String tableSuffixFmt) {
        this.tableSuffixFmt = tableSuffixFmt;
    }

    public Integer getIsEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Integer isEnabled) {
        this.isEnabled = isEnabled;
    }
}
