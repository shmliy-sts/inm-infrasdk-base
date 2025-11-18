package com.infrasdk.base.sharding.api;

import java.util.Collections;
import java.util.Map;

public class RoutingDecision {
    private final boolean intercepted;
    private final String dbKey;
    private final Map<String, String> tableMapping;

    public RoutingDecision(boolean intercepted, String dbKey, Map<String, String> tableMapping) {
        this.intercepted = intercepted;
        this.dbKey = dbKey;
        this.tableMapping = tableMapping == null ? Collections.emptyMap() : tableMapping;
    }

    public static RoutingDecision pass() {
        return new RoutingDecision(false, null, null);
    }

    public boolean isIntercepted() {
        return intercepted;
    }

    public String getDbKey() {
        return dbKey;
    }

    public Map<String, String> getTableMapping() {
        return tableMapping;
    }
}
