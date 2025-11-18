package com.infrasdk.base.sharding.jdbc.core.rule;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 规则本地缓存：算法与拦截器均从这里读取白名单与模数。
 */
public final class RuleCache {

    private static final Map<String, TableRule> TABLE_RULES = new ConcurrentHashMap<>();
    private static volatile String defaultDataSourceName;

    private RuleCache() {
    }

    /**
     * 放入规则
     */
    public static void putRule(String logicTable, TableRule rule) {
        TABLE_RULES.put(logicTable.toLowerCase(Locale.ROOT), rule);
    }

    /**
     * 获取单表规则
     */
    public static TableRule getRule(String logicTable) {
        return TABLE_RULES.get(logicTable.toLowerCase(Locale.ROOT));
    }

    /**
     * 返回所有逻辑表（用于拦截扫描匹配）
     */
    public static Set<String> allLogicTables() {
        return Collections.unmodifiableSet(TABLE_RULES.keySet());
    }

    public static String getDefaultDataSourceName() {
        return defaultDataSourceName;
    }

    /**
     * 设定默认数据源名（非白名单走这里）
     */
    public static void setDefaultDataSourceName(String ds) {
        defaultDataSourceName = ds;
    }

    /**
     * 清空
     */
    public static void clear() {
        TABLE_RULES.clear();
        defaultDataSourceName = null;
    }

    /**
     * 单表规则（供算法/拦截器读）
     */
    public static final class TableRule {
        public final int dbMod;
        public final int tableMod;
        public final int padWidth;
        public final boolean whiteListed;

        public TableRule(int dbMod, int tableMod, int padWidth, boolean whiteListed) {
            this.dbMod = dbMod;
            this.tableMod = tableMod;
            this.padWidth = padWidth;
            this.whiteListed = whiteListed;
        }
    }
}
