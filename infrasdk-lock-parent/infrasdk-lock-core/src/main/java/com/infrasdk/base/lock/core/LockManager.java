package com.infrasdk.base.lock.core;

import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.api.enums.LockScene;
import com.infrasdk.base.lock.api.enums.LockType;
import com.infrasdk.base.lock.api.template.LockTemplate;
import com.infrasdk.base.lock.core.exception.LockAcquireTimeoutException;
import org.redisson.api.RLock;
import org.redisson.api.RReadWriteLock;
import org.redisson.api.RSemaphore;
import org.redisson.api.RedissonClient;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * LockManager：基于 Redisson 的分布式锁实现
 * <p>
 * 主要职责：
 * 1. 根据 LockType 选择普通锁、公平锁、读写锁等具体实现；
 * 2. 支持 LockFlag 的复用策略（REUSE_IF_EXIST）；
 * 3. 提供语义清晰的 execute(...) 模板方法给上层使用；
 * 4. 扩展信号量（RSemaphore）相关操作。
 */
public class LockManager implements LockTemplate {

    /**
     * Redisson 客户端，用于创建各种分布式锁。
     */
    private final RedissonClient redissonClient;

    /**
     * 锁复用仓库，用于支持 REUSE_IF_EXIST 策略。
     */
    private final LockReuseRepository lockReuseRepository;

    /**
     * 锁 key 的统一前缀，方便区分不同项目或环境。
     * 例如：infrasdk:lock:
     */
    private final String keyPrefix;

    /**
     * 构造方法。
     *
     * @param redissonClient      Redisson 客户端
     * @param lockReuseRepository 复用记录仓库
     * @param keyPrefix           锁 key 前缀（例如 "infrasdk:lock:"）
     */
    public LockManager(RedissonClient redissonClient,
                       LockReuseRepository lockReuseRepository,
                       String keyPrefix) {
        this.redissonClient = Objects.requireNonNull(redissonClient, "redissonClient cannot be null");
        this.lockReuseRepository = Objects.requireNonNull(lockReuseRepository, "lockReuseRepository cannot be null");
        this.keyPrefix = (keyPrefix == null || keyPrefix.isEmpty()) ? "infrasdk:lock:" : keyPrefix;
    }

    /**
     * 在分布式锁保护下执行一段业务逻辑。
     */
    @Override
    public <T> T execute(LockScene scene,
                         String key,
                         LockType lockType,
                         LockFlag flag,
                         Duration lease,
                         Duration wait,
                         Supplier<T> supplier) {

        Objects.requireNonNull(scene, "LockScene cannot be null");
        Objects.requireNonNull(lockType, "LockType cannot be null");
        Objects.requireNonNull(flag, "LockFlag cannot be null");
        Objects.requireNonNull(supplier, "Supplier cannot be null");

        if (lease == null || lease.isNegative() || lease.isZero()) {
            lease = Duration.ofSeconds(30);
        }
        if (wait == null || wait.isNegative()) {
            wait = Duration.ZERO;
        }

        String lockKey = buildLockKey(scene, key);

        if (flag == LockFlag.REUSE_IF_EXIST && lockReuseRepository.exists(lockKey)) {
            return supplier.get();
        }

        RLock lock = createLock(lockType, lockKey);
        boolean locked = false;
        try {
            if (flag == LockFlag.FORBID_REENTRANT && lock.isHeldByCurrentThread()) {
                throw new IllegalStateException("Reentrant lock is not allowed for key = " + lockKey);
            }

            // 尝试在指定时间内获取锁
            locked = lock.tryLock(wait.toMillis(), lease.toMillis(), TimeUnit.MILLISECONDS);
            if (!locked) {
                // 获取锁失败，抛出超时异常
                throw new LockAcquireTimeoutException(lockKey);
            }

            // 如果是复用策略，记录复用信息
            if (flag == LockFlag.REUSE_IF_EXIST) {
                lockReuseRepository.mark(lockKey, lease);
            }
            return supplier.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Thread interrupted while acquiring lock, key = " + lockKey, e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                try {
                    lock.unlock();
                } catch (IllegalMonitorStateException ignore) {
                }
            }
            if (flag == LockFlag.REUSE_IF_EXIST) {
                lockReuseRepository.unmark(lockKey);
            }
        }
    }

    /**
     * 构建 Redis 锁 key。
     *
     * @param scene 业务场景
     * @param key   业务 key（订单号、用户ID等）
     * @return 实际用于 Redis 的锁 key
     */
    protected String buildLockKey(LockScene scene, String key) {
        String scenePart = scene.name().toLowerCase();
        String keyPart = (key == null) ? "" : key;
        return keyPrefix + scenePart + ":" + keyPart;
    }

    /**
     * 根据锁类型创建对应的 Redisson 锁实例。
     *
     * @param lockType 锁类型（普通、公平、读、写）
     * @param lockKey  锁 key
     * @return 对应的 RLock 实例
     */
    protected RLock createLock(LockType lockType, String lockKey) {
        switch (lockType) {
            case REENTRANT:
                // 普通可重入锁
                return redissonClient.getLock(lockKey);
            case FAIR:
                return redissonClient.getFairLock(lockKey);
            case READ: {
                RReadWriteLock rwLock = redissonClient.getReadWriteLock(lockKey);
                return rwLock.readLock();
            }
            case WRITE: {
                RReadWriteLock rwLock = redissonClient.getReadWriteLock(lockKey);
                return rwLock.writeLock();
            }
            default:
                return redissonClient.getLock(lockKey);
        }
    }

    /**
     * 信号量（RSemaphore）- 尝试获取指定数量的许可。
     * 注意：这不是通过 LockTemplate，而是 LockManager 提供的额外能力。
     *
     * @param key     业务 key，用于区分不同的信号量，如某个接口、某个资源
     * @param permits 需要获取的许可数量
     * @param wait    等待获取许可的最大时间
     * @return true 表示成功获取到许可，false 表示在等待时间内未获取到
     */
    public boolean tryAcquireSemaphore(String key, int permits, Duration wait) {
        if (wait == null || wait.isNegative()) {
            wait = Duration.ZERO;
        }
        if (permits <= 0) {
            permits = 1;
        }
        String semaphoreKey = keyPrefix + "semaphore:" + key;
        RSemaphore semaphore = redissonClient.getSemaphore(semaphoreKey);
        try {
            return semaphore.tryAcquire(permits, wait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Thread interrupted while acquiring semaphore, key = " + semaphoreKey, e);
        }
    }

    /**
     * 信号量（RSemaphore）- 释放指定数量的许可。
     *
     * @param key     业务 key
     * @param permits 释放的许可数量
     */
    public void releaseSemaphore(String key, int permits) {
        if (permits <= 0) {
            permits = 1;
        }
        String semaphoreKey = keyPrefix + "semaphore:" + key;
        RSemaphore semaphore = redissonClient.getSemaphore(semaphoreKey);
        semaphore.release(permits);
    }
}
