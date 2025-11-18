package com.infrasdk.base.lock.api.enums;

/**
 * 锁类型枚举
 * 用于选择 Redisson 的不同锁实现：普通锁、公平锁、读锁、写锁。
 */
public enum LockType {

    /**
     * 可重入普通锁，对应 Redisson 的 RLock。
     * 一般业务场景默认使用此类型。
     */
    REENTRANT,

    /**
     * 公平锁，对应 Redisson 的 RLock（Fair）。
     * 保证获取锁的顺序与请求顺序一致，牺牲部分性能换公平性。
     */
    FAIR,

    /**
     * 读锁，对应 Redisson 的 RReadWriteLock.readLock()。
     * 可多个线程同时持有读锁，但与写锁互斥。
     */
    READ,

    /**
     * 写锁，对应 Redisson 的 RReadWriteLock.writeLock()。
     * 写锁独占，同一时刻只能有一个线程持有。
     */
    WRITE
}
