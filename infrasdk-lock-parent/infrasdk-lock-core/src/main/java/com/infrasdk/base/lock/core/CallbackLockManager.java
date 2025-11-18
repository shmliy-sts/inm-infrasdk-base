package com.infrasdk.base.lock.core;

import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.core.exception.LockAcquireTimeoutException;
import org.redisson.api.RMapCache;
import org.redisson.api.RPermitExpirableSemaphore;
import org.redisson.api.RedissonClient;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 支付回调互斥锁管理器
 * <p>
 * 场景：
 * 1. 用户发起支付时加锁（lockForPay）；
 * 2. 支付渠道异步回调时解锁（unlockOnCallback）；
 * 3. 锁与线程无关，可跨请求、跨服务释放；
 * 4. 内部基于 RPermitExpirableSemaphore + RMapCache 实现。
 * <p>
 * 约定：
 * - 每个订单只允许一个“支付会话”持有锁（semaphore permits = 1）；
 * - 支持 LockFlag.REUSE_IF_EXIST：同一个用户短时间内重复发起支付时复用之前的 permitId；
 * - 锁有租约时间 lease，超时自动过期，即使没有回调也不会永久占用。
 */
public class CallbackLockManager {

    /**
     * Redisson 客户端
     */
    private final RedissonClient redissonClient;

    /**
     * key 前缀，来自配置 infrasdk.lock.key-prefix
     * 示例：infrasdk:lock:
     */
    private final String keyPrefix;

    /**
     * 构造方法
     *
     * @param redissonClient Redisson 客户端
     * @param keyPrefix      锁 key 前缀
     */
    public CallbackLockManager(RedissonClient redissonClient, String keyPrefix) {
        this.redissonClient = Objects.requireNonNull(redissonClient, "redissonClient cannot be null");
        this.keyPrefix = (keyPrefix == null || keyPrefix.isEmpty()) ? "infrasdk:lock:" : keyPrefix;
    }

    /**
     * 发起支付时加锁：尝试为某个订单 + 用户 获取支付互斥锁。
     *
     * @param orderNo 订单号（业务唯一标识）
     * @param userId  用户ID（可选，如果传 null 则使用 "default" 标识）
     * @param flag    复用策略：
     *                - REUSE_IF_EXIST：存在记录则直接复用，不重新申请 permit；
     *                - ALWAYS_NEW：每次都重新申请 permit；
     *                - FORBID_REENTRANT：与 ALWAYS_NEW 类似，可用于做额外校验；
     * @param lease   锁租约时间，超时自动释放（同时 Map 缓存也会过期）
     * @return permitId 字符串，用于内部追踪（一般业务方不需要关心，除非想记录）
     * @throws LockAcquireTimeoutException 在当前已经被其他支付持有时抛出
     */
    public String lockForPay(String orderNo, Long userId, LockFlag flag, Duration lease) {
        if (orderNo == null || orderNo.isEmpty()) {
            throw new IllegalArgumentException("orderNo cannot be null or empty");
        }
        if (lease == null || lease.isNegative() || lease.isZero()) {
            lease = Duration.ofMinutes(30);
        }

        String semaphoreKey = buildSemaphoreKey(orderNo);
        String permitMapKey = buildPermitMapKey(orderNo);
        String userKey = buildUserKey(userId);

        RMapCache<String, String> permitMap = redissonClient.getMapCache(permitMapKey);

        if (flag == LockFlag.REUSE_IF_EXIST) {
            String existingPermit = permitMap.get(userKey);
            if (existingPermit != null) {
                permitMap.put(userKey, existingPermit, lease.toMillis(), TimeUnit.MILLISECONDS);
                return existingPermit;
            }
        }

        RPermitExpirableSemaphore semaphore = redissonClient.getPermitExpirableSemaphore(semaphoreKey);
        semaphore.trySetPermits(1);

        try {
            String permitId = semaphore.tryAcquire(0, lease.toMillis(), TimeUnit.MILLISECONDS);
            if (permitId == null) {
                throw new LockAcquireTimeoutException(semaphoreKey);
            }

            permitMap.put(userKey, permitId, lease.toMillis(), TimeUnit.MILLISECONDS);
            return permitId;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while acquiring pay lock, orderNo = " + orderNo, e);
        }
    }

    /**
     * 支付回调时解锁：根据订单号 + 用户ID 释放互斥锁。
     * <p>
     * 一般流程：
     * - 根据支付回调中的订单号和用户ID（或者只用订单号）调用本方法；
     * - 找到之前 lockForPay 时保存的 permitId；
     * - 调用 semaphore.release(permitId) 释放；
     * - 删除 Map 中对应记录。
     *
     * @param orderNo 订单号
     * @param userId  用户ID（与加锁时传入的 userId 一致）
     */
    public void unlockOnCallback(String orderNo, Long userId) {
        if (orderNo == null || orderNo.isEmpty()) {
            return;
        }
        String semaphoreKey = buildSemaphoreKey(orderNo);
        String permitMapKey = buildPermitMapKey(orderNo);
        String userKey = buildUserKey(userId);

        RPermitExpirableSemaphore semaphore = redissonClient.getPermitExpirableSemaphore(semaphoreKey);
        RMapCache<String, String> permitMap = redissonClient.getMapCache(permitMapKey);

        String permitId = permitMap.get(userKey);
        if (permitId == null) {
            return;
        }

        try {
            semaphore.release(permitId);
        } catch (Exception ignore) {
        } finally {
            permitMap.remove(userKey);
        }
    }

    /**
     * 手动强制释放某个订单的支付锁（例如人工干预、运维脚本）。
     * 会释放该订单下所有用户对应的 permitId。
     *
     * @param orderNo 订单号
     */
    public void forceReleaseAll(String orderNo) {
        if (orderNo == null || orderNo.isEmpty()) {
            return;
        }
        String semaphoreKey = buildSemaphoreKey(orderNo);
        String permitMapKey = buildPermitMapKey(orderNo);

        RPermitExpirableSemaphore semaphore = redissonClient.getPermitExpirableSemaphore(semaphoreKey);
        RMapCache<String, String> permitMap = redissonClient.getMapCache(permitMapKey);

        Map<String, String> all = permitMap.readAllMap();
        for (String permitId : all.values()) {
            try {
                semaphore.release(permitId);
            } catch (Exception ignore) {
            }
        }
        permitMap.delete();
    }

    /**
     * 构建信号量 key
     *
     * @param orderNo 订单号
     * @return Redis 键，例如：infrasdk:lock:pay:mutex:202511070001
     */
    private String buildSemaphoreKey(String orderNo) {
        return keyPrefix + "pay:mutex:" + orderNo;
    }

    /**
     * 构建 permit 映射表 key
     *
     * @param orderNo 订单号
     * @return Redis 键，例如：infrasdk:lock:pay:permit:202511070001
     */
    private String buildPermitMapKey(String orderNo) {
        return keyPrefix + "pay:permit:" + orderNo;
    }

    /**
     * 将 userId 转换为 Map 的 key 字符串。
     * 如果 userId 为空，则使用 "default" 标记。
     *
     * @param userId 用户ID
     * @return 用户 key 字符串
     */
    private String buildUserKey(Long userId) {
        return (userId == null) ? "default" : userId.toString();
    }
}
