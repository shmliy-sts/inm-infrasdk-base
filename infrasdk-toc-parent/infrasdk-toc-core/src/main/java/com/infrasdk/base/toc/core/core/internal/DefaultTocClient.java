package com.infrasdk.base.toc.core.core.internal;


import com.infrasdk.base.toc.api.TocClient;
import com.infrasdk.base.toc.api.TocJobRequest;
import com.infrasdk.base.toc.core.core.config.TocProperties;
import com.infrasdk.base.toc.core.core.queue.TocQueue;
import com.infrasdk.base.toc.core.entity.TocJobEntity;
import com.infrasdk.base.toc.core.mapper.TocJobMapper;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@RequiredArgsConstructor
public class DefaultTocClient implements TocClient {
    private final TocProperties props;
    private final TocJobMapper jobMapper;
    private final TocQueue queue;

    private long newJobId() {
        return Instant.now().toEpochMilli() * 1000 + ThreadLocalRandom.current().nextInt(1000);
    }

    @Override
    public long schedule(TocJobRequest req) {
        long jobId = newJobId();
        int slot = Hashes.slot(jobId, props.getSlotCount());
        long at = req.getActionTime();

        TocJobEntity e = new TocJobEntity();
        e.setJobId(jobId);
        e.setTopic(req.getTopic());
        e.setBizId(req.getBizId());
        e.setSlot(slot);
        e.setActionTime(at);
        // INIT
        e.setStatus(0);
        e.setRetryCnt(0);
        e.setCreatedAt(LocalDateTime.now());
        e.setUpdatedAt(e.getCreatedAt());
        jobMapper.insert(e);

        if (props.isEnqueueOnSchedule()) {
            String skey = Keys.store(props.getRedisKeyPrefix(), req.getTopic(), slot, props.getBucketSeconds(), at);
            queue.addToStore(skey, Long.toString(jobId), at);
        }
        return jobId;
    }

    @Override
    public boolean cancel(long jobId) {
        var e = jobMapper.findByJobId(jobId);
        if (e == null) {
            return true;
        }
        int n = jobMapper.markCanceled(jobId);

        String skey = Keys.store(props.getRedisKeyPrefix(), e.getTopic(), e.getSlot(), props.getBucketSeconds(), e.getActionTime());
        String pkey = Keys.prepare(props.getRedisKeyPrefix(), e.getTopic(), e.getSlot(), props.getBucketSeconds(), e.getActionTime());
        queue.remove(skey, Long.toString(jobId));
        queue.remove(pkey, Long.toString(jobId));
        return n > 0;
    }

    @Override
    public boolean cancelByBiz(String topic, long bizId) {
        var e = jobMapper.findLatestByTopicAndBizId(topic, bizId);
        return e == null || cancel(e.getJobId());
    }

    @Override
    public boolean reschedule(long jobId, long newActionTime) {
        var e = jobMapper.findByJobId(jobId);
        if (e == null) {
            return false;
        }
        // 从旧 store/prepare 清理
        String oldS = Keys.store(props.getRedisKeyPrefix(), e.getTopic(), e.getSlot(), props.getBucketSeconds(), e.getActionTime());
        String oldP = Keys.prepare(props.getRedisKeyPrefix(), e.getTopic(), e.getSlot(), props.getBucketSeconds(), e.getActionTime());
        queue.remove(oldS, Long.toString(jobId));
        queue.remove(oldP, Long.toString(jobId));
        // 更新 DB
        int n = jobMapper.reschedule(jobId, newActionTime);
        // 重新入队（若配置为 schedule 即入队）
        if (props.isEnqueueOnSchedule()) {
            String skey = Keys.store(props.getRedisKeyPrefix(), e.getTopic(), e.getSlot(), props.getBucketSeconds(), newActionTime);
            queue.addToStore(skey, Long.toString(jobId), newActionTime);
        }
        return n > 0;
    }
}
