package com.infrasdk.base.toc.core.core.queue;

import java.util.List;

/**
 * TOC 的 Redis 队列抽象。
 * <p>
 * Key 约定（配合 Keys 工具类生成）：
 * - Store：   toc:{topic:slot}:store        （score=actionTime）
 * - Prepare： toc:{topic:slot}:prepare      （score=“进入准备态的时间”，一般=now）
 * <p>
 * 典型流程：
 * 1) moveDue      ：从 Store 迁移“到期”（score<=now）的成员到 Prepare（score=now）
 * 2) claimFromPrepare：从 Prepare 原子“抢占并删除”（ZREM）一批到期成员
 * 3) 业务消费      ：成功→标记成功；失败→计算下次时间 next，重新 ZADD 到 Store（score=next）
 * 4) rollbackStuck：将 Prepare 中“滞留超时”的成员回滚到 Store（score=retryScore）
 */
public interface TocQueue {

    /**
     * 向 Store 写入/重入队（score 通常是 actionTime 或 retryAt）。
     */
    void addToStore(String storeKey, String member, long score);

    /**
     * 到期迁移：Store → Prepare（Lua，限流，返回本次迁移的成员列表）。
     */
    List<String> moveDue(String storeKey, String prepareKey, long now, int limit);

    /**
     * 批量抢占：从 Prepare 原子取出并删除（Lua，限流，返回已抢占成员列表）。
     */
    List<String> claimFromPrepare(String prepareKey, long now, int limit);

    /**
     * 滞留回滚：Prepare → Store（Lua，限流，返回本次回滚成员列表）。
     */
    List<String> rollbackStuck(String prepareKey, String storeKey, long cutoff, long retryScore, int limit);

    /**
     * 便捷：ZSET 按分数范围 + LIMIT（大多数情况下优先用 Lua 上面的原子方法）。
     */
    List<String> rangeByScoreLimit(String key, long min, long max, int limit);

    /**
     * 删除单个成员（ZREM）。
     */
    boolean remove(String key, String member);
}
