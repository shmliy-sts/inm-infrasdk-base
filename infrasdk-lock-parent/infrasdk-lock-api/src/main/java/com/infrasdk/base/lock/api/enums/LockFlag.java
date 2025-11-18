package com.infrasdk.base.lock.api.enums;

/**
 * 锁复用策略枚举（lockFlag）
 * 用于控制同一个业务 key 在锁有效期内的“可复用行为”。
 */
public enum LockFlag {

    /**
     * 每次都新建锁（默认行为）。
     * 典型场景：库存扣减、一次性任务等，需要严格串行。
     */
    ALWAYS_NEW,

    /**
     * 如果在锁有效期内发现已有锁记录，则直接复用，不再重复加锁。
     * 典型场景：同一个订单的多次点击支付，认为同一支付会话。
     */
    REUSE_IF_EXIST,

    /**
     * 禁止同一线程/上下文对同一 key 进行重入加锁，发现重入则直接抛出异常。
     * 典型场景：防御编程，避免代码错误导致重复进入。
     */
    FORBID_REENTRANT
}
