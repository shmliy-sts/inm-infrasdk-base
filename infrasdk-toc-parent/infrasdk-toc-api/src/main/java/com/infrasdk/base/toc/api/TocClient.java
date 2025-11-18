package com.infrasdk.base.toc.api;

public interface TocClient {
    /**
     * 新建延时任务
     */
    long schedule(TocJobRequest req);

    /**
     * 取消任务（幂等）：DB 标记 CANCELED，Redis ZREM
     */
    boolean cancel(long jobId);

    /**
     * 根据 topic+bizId 取消最近一条（便于业务侧无 jobId 时操作）
     */
    boolean cancelByBiz(String topic, long bizId);

    /**
     * 改时：更新 actionTime，并同步 Redis
     */
    boolean reschedule(long jobId, long newActionTime);
}
