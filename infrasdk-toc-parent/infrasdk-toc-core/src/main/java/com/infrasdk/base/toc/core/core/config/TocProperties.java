package com.infrasdk.base.toc.core.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;


@Data
//@Validated
@ConfigurationProperties(prefix = "toc")
public class TocProperties {

    // ========================= 核心分片/Redis Key =========================

    /**
     * 槽位数量（slot 个数），用于将 topic 进一步分片，降低单 Key 热点。
     * 建议取 2 的幂（如 512/1024）。值越大，单槽压力越小，但 Worker 扫描开销线性增加。
     */
//    @Min(1)
    private int slotCount = 512;

    /**
     * Redis Key 前缀；内部会构造成：
     * toc:{topic:slot}:store  /  toc:{topic:slot}:prepare
     * 建议保持简短，且包含哈希标签 {} 以保证同槽 Key 亲和（单分片）。
     */
//    @NotBlank
    private String redisKeyPrefix = "toc";

    /**
     * 是否按时间做“桶分片”（单位：秒）。
     * 0 表示不分桶（所有任务落在同一对 store/prepare Key）。
     * >0 时，Key 会根据“基准时间”所在的时间桶生成（更利于大跨度定时任务均摊 Key 压力）。
     * <p>
     * 典型取值：0（本地/联调）、60（分钟桶）、300（5 分钟桶）。
     */
//    @PositiveOrZero
//    @Max(86_400)
    private int bucketSeconds = 0;

    // ========================= Worker 扫描与消费 =========================

    /**
     * Worker 每批拉取量（一次迁移或一次抢占的最大条数）。
     * 数值越大，吞吐越高，但单轮耗时也越长。
     */
//    @Min(1)
//    @Max(10_000)
    private int batchSize = 500;

    /**
     * Worker 忙时最小轮询间隔（ms）。固定轮询用作 fixedDelay，
     * 同时也是“自适应空转退避”恢复时的下限。
     * 越小触发越及时，但 Redis QPS 越高。
     * 经验：200~300ms（秒级 SLA），1000~2000ms（5s 级 SLA）。
     */
//    @Min(50)
    private long workerPollMs = 200;

    /**
     * 回滚扫描间隔（ms）。用于将 prepare 中“滞留超过 prepareTimeoutMs”的任务回滚到 store。
     * 影响“自愈速度”，不影响正常准时触发。
     * 经验：1s~5s；可设为 min(1000, prepareTimeoutMs/4)。
     */
//    @Min(200)
    private long workerRollbackMs = 1_000;

    /**
     * 是否开启自适应空转退避：无活时指数退避（idleMin → idleMax），有活时立即恢复到 workerPollMs。
     * 开启可显著降低空转 QPS。
     */
    private boolean workerAdaptive = true;

    /**
     * 自适应空转退避下限（ms）。无活时的最小退避步长。
     * 实际运行时会取 max(50, workerPollMs, workerIdleMinMs) 作为下限。
     */
//    @Min(50)
    private long workerIdleMinMs = 200;

    /**
     * 自适应空转退避上限（ms）。无活时指数增长的封顶值。
     * 例如设为 2000 表示空转到最多每 ~2s 扫一次。
     */
//    @Min(100)
    private long workerIdleMaxMs = 2000;

    // ========================= Prepare 及回滚 =========================

    /**
     * Prepare 滞留回滚阈值（ms）。任务在 prepare 中超过该时长仍未被消费，
     * 视为滞留，将被回滚到 store（由回滚线程处理）。
     * <p>
     * 一般设置为 60s 左右；值越大，容忍并发/重试时间越长，但“自愈”越慢。
     */
//    @Positive
    private long prepareTimeoutMs = 60_000;

    // ========================= Promoter（DB → Redis 近窗推进） =========================

    /**
     * 是否启用 Promoter。开启后，schedule 仅写 DB（或可选立即入 Redis），
     * Promoter 会周期性将“近窗内（promoterWindowMillis）且未终态”的任务推进到 Redis。
     * 好处：Redis 占用更低，重建更快。
     */
    private boolean promoterEnabled = true;

    /**
     * 推进“近窗”大小（ms）。Promoter 会把 [now, now + 窗口] 内的任务推进到 Redis。
     * 典型取值：5 min = 300_000。
     */
//    @Positive
    private long promoterWindowMillis = 300_000;

    /**
     * Promoter 每次 SQL 扫描的批量大小。影响单次推进的数据量与 DB 压力。
     */
//    @Min(1)
//    @Max(10_000)
    private int promoterBatchSize = 1000;

    /**
     * Promoter 扫描周期（ms）。越小推进越及时，但 DB/Redis QPS 越高。
     * 一般 200~1000ms。
     */
//    @Min(50)
    private long promoterTickMs = 200;

    /**
     * schedule（提交任务）时是否立即入 Redis：
     * - false（默认）：仅写 DB，由 Promoter 按窗推进（推荐生产）；
     * - true：同时写入 Redis（低延迟联调/小规模业务可用）。
     */
    private boolean enqueueOnSchedule = false;

    /**
     * Promoter 在 (topic, slot) 维度的轻锁 TTL（ms），避免多实例同时推进同一槽位产生抖动。
     * 一般 500~2000ms。
     */
//    @Min(100)
    private long promoterLockTtlMs = 1_000;

    // ========================= 校验：复合约束（给出友好报错） =========================

    /**
     * 复合校验：空转退避上限必须 >= 下限，且下限不应小于忙时最小间隔。
     */
//    @AssertTrue(message = "toc.worker-idle-max-ms 必须 ≥ worker-idle-min-ms，且 worker-idle-min-ms 不应小于 worker-poll-ms")
    public boolean isIdleBoundsValid() {
        long minBound = Math.max(50, workerPollMs);
        return workerIdleMaxMs >= workerIdleMinMs && workerIdleMinMs >= minBound;
    }
}
