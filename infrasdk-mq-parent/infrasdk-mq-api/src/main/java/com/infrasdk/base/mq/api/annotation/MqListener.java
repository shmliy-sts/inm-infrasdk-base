package com.infrasdk.base.mq.api.annotation;

import com.infrasdk.base.mq.api.consumer.MqType;

import java.lang.annotation.*;

/**
 * 统一的 MQ 监听注解。
 * 标在“处理类”上（该类需要实现 MqMessageHandler<T>）。
 * <p>
 * 说明：
 * - 不新增 YAML 前缀。底层绑定 RocketMQ 或 Kafka 由“classpath + 原生配置”决定。
 * - 如果两套都存在，可通过 type 指定。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface MqListener {

    /**
     * 主题（Kafka topic / RocketMQ topic）
     */
    String topic();

    /**
     * 消费组（Kafka group.id / RocketMQ consumerGroup）
     */
    String group();

    /**
     * RocketMQ 的 tag 过滤；Kafka 忽略该字段。默认 "*"
     */
    String tag() default "*";

    /**
     * 是否按 bizKey 顺序消费。Kafka 将按 key 固定到同一分区；RocketMQ 用有序监听。
     */
    boolean ordered() default false;

    /**
     * 并发度；RocketMQ = 消费线程数；Kafka = container concurrency
     */
    int concurrency() default 1;

    /**
     * 最大重试次数（包含首次消费）。超过后进入 DLQ（启用时）。
     */
    int maxAttempts() default 5;

    /**
     * 重试退避毫秒（Kafka 有效；RocketMQ 由 broker 调度，这里仅用于记录/打印）
     */
    long retryBackoffMs() default 1000;

    /**
     * 是否启用 DLQ。RocketMQ 默认转发到 {topic}.DLQ；Kafka 默认发到 {topic}.DLQ
     */
    boolean dlq() default true;

    /**
     * 指定绑定类型；默认 AUTO（按环境自动选择）
     */
    MqType type() default MqType.AUTO;
}
