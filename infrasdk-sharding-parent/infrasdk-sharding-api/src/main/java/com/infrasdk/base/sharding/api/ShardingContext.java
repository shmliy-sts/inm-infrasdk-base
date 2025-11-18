package com.infrasdk.base.sharding.api;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class ShardingContext {
    private static final ThreadLocal<Map<String, Object>> TL = ThreadLocal.withInitial(HashMap::new);
    private static final String K_DBKEY = "dbKey";

    public static void put(String k, Object v) {
        TL.get().put(k, v);
    }

    public static Object get(String k) {
        return TL.get().get(k);
    }

    public static void remove(String k) {
        TL.get().remove(k);
    }

    public static Optional<Object> getUserId() {
        return Optional.ofNullable(get("userId"));
    }

    public static void setUserId(Object uid) {
        put("userId", uid);
    }

    /**
     * —— 新增：dbKey 便捷方法 ——
     */
    public static Optional<String> getDbKey() {
        Object v = get(K_DBKEY);
        return (v == null) ? Optional.empty() : Optional.of(v.toString());
    }

    public static void bindDbKey(String dbKey) {
        put(K_DBKEY, dbKey);
    }

    public static void clearDbKey() {
        remove(K_DBKEY);
    }

    /**
     * —— 新增结束 ——
     */

    public static void clear() {
        TL.remove();
    }
}
