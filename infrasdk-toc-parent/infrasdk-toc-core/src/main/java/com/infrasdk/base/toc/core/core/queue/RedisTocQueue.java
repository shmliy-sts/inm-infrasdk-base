package com.infrasdk.base.toc.core.core.queue;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 基于 Redis 的 TOC 队列实现。
 * - 将 Lua 脚本放在 classpath：src/main/resources/scripts/*.lua
 * - 启动时缓存脚本，执行时仅传 KEYS/ARGV，避免反复加载。
 */
@Component
@RequiredArgsConstructor
public class RedisTocQueue implements TocQueue {

    private final StringRedisTemplate redis;


    private DefaultRedisScript<List> MOVE_DUE;
    private DefaultRedisScript<List> CLAIM_PREPARE;
    private DefaultRedisScript<List> ROLLBACK_STUCK;
    private DefaultRedisScript<Long> RESCHEDULE;

    @PostConstruct
    void loadScripts() {
        MOVE_DUE = script("scripts/move_due.lua", List.class);
        CLAIM_PREPARE = script("scripts/claim_prepare.lua", List.class);
        ROLLBACK_STUCK = script("scripts/rollback_stuck.lua", List.class);
        RESCHEDULE = script("scripts/reschedule.lua", Long.class);

    }

    private <T> DefaultRedisScript<T> script(String path, Class<T> rt) {
        DefaultRedisScript<T> s = new DefaultRedisScript<>();
        s.setLocation(new ClassPathResource(path));
        s.setResultType(rt);
        return s;
    }

    @Override
    public void addToStore(String storeKey, String member, long score) {
        // ZADD store score member
        redis.opsForZSet().add(storeKey, member, score);
    }

    @Override
    public List<String> moveDue(String storeKey, String prepareKey, long now, int limit) {
        // 执行 move_due.lua：将 store 中 score<=now 的成员迁到 prepare，并返回成员列表
        return (List<String>) redis.execute(
                MOVE_DUE,
                List.of(storeKey, prepareKey),
                Long.toString(now), Integer.toString(limit)
        );
    }

    @Override
    public List<String> claimFromPrepare(String prepareKey, long now, int limit) {
        // 执行 claim_prepare.lua：从 prepare 原子“取出并删除”到期成员，返回成员列表
        return (List<String>) redis.execute(
                CLAIM_PREPARE,
                List.of(prepareKey),
                Long.toString(now), Integer.toString(limit)
        );
    }

    @Override
    public List<String> rollbackStuck(String prepareKey, String storeKey, long cutoff, long retryScore, int limit) {
        // 执行 rollback_stuck.lua：将 prepare 中“score<=cutoff”的滞留成员回滚到 store（score=retryScore）
        return (List<String>) redis.execute(
                ROLLBACK_STUCK,
                List.of(prepareKey, storeKey),
                Long.toString(cutoff), Long.toString(retryScore), Integer.toString(limit)
        );
    }

    @Override
    public List<String> rangeByScoreLimit(String key, long min, long max, int limit) {
        // 仅用于少量“观测/补充场景”，常规消费优先用 Lua 的原子方法
        Set<String> set = redis.opsForZSet().rangeByScore(key, min, max, 0L, limit);
        if (set == null || set.isEmpty()) return List.of();
        return new ArrayList<>(set);
    }

    @Override
    public boolean remove(String key, String member) {
        Long r = redis.opsForZSet().remove(key, member);
        return r != null && r > 0;
    }

    /**
     * 原子改时（用于业务侧“改时间/取消后重排”）。需要提供 scripts/reschedule.lua。
     */
    public long rescheduleAtomically(String oldStoreKey, String oldPrepareKey, String newStoreKey,
                                     String member, long newScore) {
        if (RESCHEDULE == null) {
            return 0L;
        }
        Long ok = (Long) redis.execute(
                RESCHEDULE,
                List.of(oldStoreKey, oldPrepareKey, newStoreKey),
                member, Long.toString(newScore)
        );
        return ok == null ? 0L : ok;
    }
}
