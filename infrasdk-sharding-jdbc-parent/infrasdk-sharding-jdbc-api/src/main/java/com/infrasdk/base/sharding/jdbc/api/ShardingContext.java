package com.infrasdk.base.sharding.jdbc.api;

/**
 * 业务可选使用：手动覆盖 ThreadLocal 的 userId（极端场景备用）
 */
public final class ShardingContext {
    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    private ShardingContext() {
    }

    public static Long getUserId() {
        return USER_ID_HOLDER.get();
    }

    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
