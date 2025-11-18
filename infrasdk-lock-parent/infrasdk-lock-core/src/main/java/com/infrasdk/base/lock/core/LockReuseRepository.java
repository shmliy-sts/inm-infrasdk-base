package com.infrasdk.base.lock.core;


import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;

import java.time.Duration;

/**
 * 锁复用仓库
 * 用于记录某个锁 key 在“租约期内”已经成功获取过锁，从而实现 REUSE_IF_EXIST 策略。
 * <p>
 * 底层使用 Redis 的字符串（RBucket）存储：
 * key   : infrasdk:lock:reuse:{lockKey}
 * value : 首次成功加锁的时间戳（毫秒）
 */
public class LockReuseRepository {

    /**
     * 复用记录的 key 前缀，后面会拼接实际的锁 key
     */
    private static final String REUSE_KEY_PREFIX = "infrasdk:lock:reuse:";

    /**
     * Redisson 客户端，用于操作 Redis。
     */
    private final RedissonClient redissonClient;

    /**
     * 构造方法，注入 RedissonClient。
     *
     * @param redissonClient Redisson 客户端
     */
    public LockReuseRepository(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * 判断指定锁 key 是否在复用记录中存在（即在租约期内）。
     *
     * @param lockKey 实际的锁 key（已经包含前缀）
     * @return true 表示存在复用记录，可视为可以“复用”；false 表示不存在
     */
    public boolean exists(String lockKey) {
        RBucket<Long> bucket = redissonClient.getBucket(buildReuseKey(lockKey));
        return bucket.isExists();
    }

    /**
     * 记录指定锁 key 的复用信息，并设置过期时间为租约期。
     *
     * @param lockKey 锁 key
     * @param ttl     复用记录的有效期（通常与锁租约时间一致）
     */
    public void mark(String lockKey, Duration ttl) {
        RBucket<Long> bucket = redissonClient.getBucket(buildReuseKey(lockKey));
        bucket.set(System.currentTimeMillis(), ttl);
    }

    /**
     * 删除指定锁 key 的复用记录。
     *
     * @param lockKey 锁 key
     */
    public void unmark(String lockKey) {
        RBucket<Long> bucket = redissonClient.getBucket(buildReuseKey(lockKey));
        bucket.delete();
    }

    /**
     * 构建复用记录使用的 Redis key。
     *
     * @param lockKey 实际锁 key
     * @return 复用记录的 Redis key
     */
    private String buildReuseKey(String lockKey) {
        return REUSE_KEY_PREFIX + lockKey;
    }
}
