package com.infrasdk.base.toc.core.core.promote;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.infrasdk.base.toc.core.core.config.TocProperties;
import com.infrasdk.base.toc.core.core.internal.Keys;
import com.infrasdk.base.toc.core.core.internal.RedisClock;
import com.infrasdk.base.toc.core.core.queue.TocQueue;
import com.infrasdk.base.toc.core.entity.TocJobEntity;
import com.infrasdk.base.toc.core.mapper.TocJobMapper;
import com.infrasdk.base.toc.core.mapper.TocPromoterCursorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

/**
 * Promoter：DB→Redis 按 topic×slot 游标推进近窗任务，降低 Redis 占用并可快速重建
 */
@Slf4j
@RequiredArgsConstructor
public class TocPromoter {
    private static final List<Integer> PROMOTABLE_STATUS = List.of(
            0, /* INIT  */
            1, /* READY 可选 */
            4  /* RETRY */
            // 不包括 SUCCESS(2), CANCELED(3), DEAD(5) 等终态
    );
    private final TocProperties props;
    private final TocJobMapper jobMapper;
    private final TocPromoterCursorMapper cursorMapper;
    private final TocQueue queue;
    private final StringRedisTemplate redis;
    private final RedisClock clock;

    /**
     * 定时推进（多实例可并行；按 slot 轻锁避免冲突）
     */
    @Scheduled(fixedDelayString = "${toc.promoter-tick-ms:200}")
    public void scheduled() {
        runOnce(); //  修改为代理
    }

    /**
     * 单次推进（便于测试/手工）
     */
    @Transactional
    public void runOnce() {
        if (!props.isPromoterEnabled()) {
            return;
        }
        long now = clock.now();

        long winEnd = now + props.getPromoterWindowMillis();

        List<String> topics = jobMapper.selectList(
                        new LambdaQueryWrapper<TocJobEntity>().select(TocJobEntity::getTopic).last("GROUP BY topic"))
                .stream().map(TocJobEntity::getTopic).toList();

        for (String topic : topics) {
            for (int slot = 0; slot < props.getSlotCount(); slot++) {
                String lockKey = "toc:promoter:lock:{" + topic + ":" + slot + "}";
                Boolean ok = redis.opsForValue().setIfAbsent(lockKey, Long.toString(now), Duration.ofMillis(props.getPromoterLockTtlMs()));
                if (ok == null || !ok) {
                    continue;
                }
                try {
                    promoteTopicSlot(topic, slot, winEnd);
                } finally {
                    redis.delete(lockKey);
                }
            }
        }
    }

    /**
     * 推进单个 (topic,slot) 槽位：分页扫描 INIT → ZADD Store → 推进游标
     */
    private void promoteTopicSlot(String topic, int slot, long winEnd) {
        Long cursor = cursorMapper.getCursor(topic, slot);
        long from = (cursor == null ? 0L : Math.max(0L, cursor - 5_000));
        boolean advanced = false;
        long advancedTo = (cursor == null ? 0L : cursor);

        while (true) {
            var batch = jobMapper.selectList(new LambdaQueryWrapper<TocJobEntity>()
                    .eq(TocJobEntity::getTopic, topic)
                    .eq(TocJobEntity::getSlot, slot)
                    .in(TocJobEntity::getStatus, PROMOTABLE_STATUS)
                    .gt(TocJobEntity::getActionTime, from)
                    .le(TocJobEntity::getActionTime, winEnd)
                    .orderByAsc(TocJobEntity::getActionTime)
                    .last("LIMIT " + props.getPromoterBatchSize()));
            if (batch.isEmpty()) {
                break;
            }

            long last = from;
            for (TocJobEntity e : batch) {
                String skey = Keys.store(props.getRedisKeyPrefix(), e.getTopic(), slot,
                        props.getBucketSeconds(), e.getActionTime());
                queue.addToStore(skey, Long.toString(e.getJobId()), e.getActionTime());
                last = e.getActionTime();
            }
            advanced = true;
            advancedTo = last;
            from = last;
        }

        if (advanced) {
            cursorMapper.upsert(topic, slot, advancedTo);
        }
    }
}
