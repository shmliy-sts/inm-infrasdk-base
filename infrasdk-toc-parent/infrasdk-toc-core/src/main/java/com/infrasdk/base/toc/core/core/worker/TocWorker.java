package com.infrasdk.base.toc.core.core.worker;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.infrasdk.base.toc.api.TocHandler;
import com.infrasdk.base.toc.api.TocJobContext;
import com.infrasdk.base.toc.core.core.config.TocProperties;
import com.infrasdk.base.toc.core.core.internal.Keys;
import com.infrasdk.base.toc.core.core.internal.RedisClock;
import com.infrasdk.base.toc.core.core.internal.TocTopicRegistry;
import com.infrasdk.base.toc.core.core.queue.TocQueue;
import com.infrasdk.base.toc.core.entity.TocJobEntity;
import com.infrasdk.base.toc.core.mapper.TocJobMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Worker：扫描 Redis，迁移到期任务（Store→Prepare），并从 Prepare 抢占消费。
 * 特点：
 * - 统一时钟：使用 RedisClock（Redis TIME）判断“是否到期”，避免本机时钟漂移。
 * - 公平限流：迁移/抢占均限流；slot 起点随机，避免永远从 0 槽开始。
 * - 正确性兜底：消费前“到期强校验”；重试/改时按 next/actionTime 重新计算 Store key（支持分桶）。
 * - 自适应退避：空转时指数退避，有活时恢复到最小间隔，显著降低空转 QPS。
 */
@Slf4j
@RequiredArgsConstructor
public class TocWorker {

    private final TocProperties props;
    private final TocQueue queue;
    private final TocJobMapper jobMapper;
    private final TocTopicRegistry registry;
    private final RedisClock clock;

    // 自适应空转退避（简单指数退避）
    private final AtomicLong nextTick = new AtomicLong(0);
    private volatile long idleDelayMs;

    @PostConstruct
    void initWorkerDelays() {
        // 初始为最小轮询间隔（下限不小于 50ms）
        this.idleDelayMs = Math.max(50, props.getWorkerPollMs());
    }

    /**
     * 主循环：按 topic × slot（跨桶）迁移到期任务，并批量抢占消费。
     * fixedDelay 取配置 worker-poll-ms；若开启自适应，则在 nextTick 之前直接跳过。
     */
    @Scheduled(fixedDelayString = "${toc.worker-poll-ms:200}")
    public void pullAndConsume() {
        long now = clock.now();

        // 自适应：退避窗口内直接跳过（节省空转 QPS）
        if (props.isWorkerAdaptive() && now < nextTick.get()) {
            return;
        }

        boolean changed = false; // 标记“本轮是否发生迁移/消费”，用于退避策略

        // 1) 主题集合（按 topic 分组）
        List<String> topics = jobMapper.selectList(
                        new LambdaQueryWrapper<TocJobEntity>().select(TocJobEntity::getTopic).last("GROUP BY topic"))
                .stream().map(TocJobEntity::getTopic).toList();

        //  构造“桶基准”数组（不开分桶仅扫 now；分桶时扫“当前 + 上一桶”）
        long bucketMs = props.getBucketSeconds() > 0 ? props.getBucketSeconds() * 1000L : 0L;
        long[] bases = (bucketMs > 0) ? new long[]{now, now - bucketMs} : new long[]{now};

        for (String topic : topics) {
            //每轮随机化 slot 起点；再取模环扫完所有槽
            int slotCount = props.getSlotCount();
            int start = ThreadLocalRandom.current().nextInt(slotCount);

            for (int i = 0; i < slotCount; i++) {
                int slot = (start + i) % slotCount;

                try {
                    for (long base : bases) {
                        String skey = Keys.store(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), base);
                        String pkey = Keys.prepare(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), base);

                        // 到期迁移（Store→Prepare，限流；返回迁移成员用于打点）
                        var moved = queue.moveDue(skey, pkey, now, props.getBatchSize());
                        if (moved != null && !moved.isEmpty()) {
                            changed = true;
                        }

                        // 批量抢占（Prepare 原子取出，限流；返回已抢占成员）
                        int remain = props.getBatchSize();
                        while (remain > 0) {
                            var claimed = queue.claimFromPrepare(pkey, now, Math.min(remain, props.getBatchSize()));
                            if (claimed == null || claimed.isEmpty()) {
                                break;
                            }

                            for (String j : claimed) {
                                long jobId = Long.parseLong(j);
                                // 到期强校验 & 正确重入队
                                consume(topic, slot, jobId, now);
                                changed = true;
                                if (--remain == 0) {
                                    break;
                                }
                            }
                        }
                    }
                } catch (Exception ex) {
                    log.error("pull topic {} slot {} error", topic, slot, ex);
                }
            }
        }

        //  自适应退避：有活→恢复最小；无活→指数退避到上限
        if (props.isWorkerAdaptive()) {
            if (changed) {
                idleDelayMs = Math.max(50, props.getWorkerPollMs());
            } else {
                long next = idleDelayMs << 1;
                long max = Math.max(props.getWorkerPollMs(), props.getWorkerIdleMaxMs());
                long min = Math.max(50, props.getWorkerIdleMinMs());
                idleDelayMs = Math.min(Math.max(next, min), max);
                log.debug("TOC worker idle, next in {} ms", idleDelayMs);
            }
            nextTick.set(now + idleDelayMs);
        }
    }

    /**
     * 滞留回滚：将 Prepare 中“滞留超过 prepareTimeoutMs 的成员”回滚到 Store。
     * 分桶时同样扫“当前 + 上一桶”的 Prepare Key，避免错桶导致回滚生效晚。
     */
    @Scheduled(fixedDelayString = "${toc.worker-rollback-ms:1000}")
    public void rollbackStuckPrepares() {
        long now = clock.now();

        List<String> topics = jobMapper.selectList(
                        new LambdaQueryWrapper<TocJobEntity>().select(TocJobEntity::getTopic).last("GROUP BY topic"))
                .stream().map(TocJobEntity::getTopic).toList();

        long bucketMs = props.getBucketSeconds() > 0 ? props.getBucketSeconds() * 1000L : 0L;
        long[] bases = (bucketMs > 0) ? new long[]{now, now - bucketMs} : new long[]{now};

        for (String topic : topics) {
            for (int slot = 0; slot < props.getSlotCount(); slot++) {
                for (long base : bases) {
                    String pkey = Keys.prepare(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), base);
                    String skey = Keys.store(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), base);

                    long cutoff = now - props.getPrepareTimeoutMs();
                    // 兜底回滚时间max(actionTime, now+1000)
                    long retryAt = now + 1000;

                    var rolled = queue.rollbackStuck(pkey, skey, cutoff, retryAt, props.getBatchSize());
                    if (rolled != null && !rolled.isEmpty()) {
                        log.warn("rollback {} stuck jobs, topic={}, slot={}", rolled.size(), topic, slot);
                    }
                }
            }
        }
    }

    /**
     * 消费单条任务：
     * - 到期强校验：job.actionTime > now → 放回 Store 等到期；
     * - 业务处理：成功→SUCCESS；失败/异常→按指数退避重试（score=next，按 next 重新计算桶）。
     */
    private void consume(String topic, int loopSlot, long jobId, long now) {
        TocJobEntity job = jobMapper.findByJobId(jobId);
        if (job == null || job.getStatus() == 2 || job.getStatus() == 3) {
            return;
        }

        int slot = job.getSlot() != null ? job.getSlot() : loopSlot;

        //  到期强校验：没到执行时间就放回 Store（score=actionTime）
        if (job.getActionTime() - now > 1000) { // 允许 1s 抖动
            String skey = Keys.store(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), job.getActionTime());
            queue.addToStore(skey, Long.toString(jobId), job.getActionTime());
            return;
        }

        TocHandler handler = registry.get(topic);
        if (handler == null) {
            // 没有业务处理器，标记取消以避免重复
            jobMapper.markCanceled(jobId);
            return;
        }

        try {
            boolean ok = handler.handle(new TocJobContext(jobId, topic, job.getBizId(), job.getActionTime()));
            if (ok) {
                jobMapper.markSuccess(jobId);
            } else {
                long next = backoff(job.getRetryCnt() == null ? 0 : job.getRetryCnt(), now);
                jobMapper.markRetryAt(jobId, next);
                //  重入队按 next 重新计算 Store key（支持分桶）
                String skeyNext = Keys.store(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), next);
                queue.addToStore(skeyNext, Long.toString(jobId), next);
            }
        } catch (Throwable t) {
            long next = backoff(job.getRetryCnt() == null ? 0 : job.getRetryCnt(), now);
            jobMapper.markRetryAt(jobId, next);
            String skeyNext = Keys.store(props.getRedisKeyPrefix(), topic, slot, props.getBucketSeconds(), next);
            queue.addToStore(skeyNext, Long.toString(jobId), next);
            log.warn("consume error jobId={} topic={} slot={}", jobId, topic, slot, t);
        }
    }

    /**
     * 指数退避：1s, 2s, 4s, ...，上限 5 分钟。
     */
    private long backoff(int retryCnt, long now) {
        long wait = Math.min(300_000L, (1L << Math.min(16, retryCnt)) * 1000L);
        return now + wait;
    }
}
