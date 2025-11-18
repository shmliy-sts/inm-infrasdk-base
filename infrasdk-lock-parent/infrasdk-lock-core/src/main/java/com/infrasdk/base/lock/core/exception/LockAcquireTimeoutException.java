package com.infrasdk.base.lock.core.exception;

/**
 * 获取分布式锁超时异常
 * 当在指定等待时间内未成功获取到锁时抛出，用于上层识别“加锁失败”的情况。
 */
public class LockAcquireTimeoutException extends RuntimeException {

    /**
     * 触发超时的锁 key
     */
    private final String lockKey;

    public LockAcquireTimeoutException(String lockKey) {
        super("Failed to acquire lock within wait timeout, key = " + lockKey);
        this.lockKey = lockKey;
    }

    public String getLockKey() {
        return lockKey;
    }
}
