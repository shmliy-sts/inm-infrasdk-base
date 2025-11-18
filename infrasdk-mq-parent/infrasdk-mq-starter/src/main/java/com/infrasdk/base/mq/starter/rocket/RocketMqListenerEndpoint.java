package com.infrasdk.base.mq.starter.rocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.annotation.MqListener;
import com.infrasdk.base.mq.api.consumer.MqConsumeStatus;
import com.infrasdk.base.mq.api.consumer.MqMessageHandler;
import com.infrasdk.base.mq.api.model.MqHeaders;
import com.infrasdk.base.mq.api.model.MqMessageEnvelope;
import com.infrasdk.base.mq.core.common.MqMetrics;
import com.infrasdk.base.mq.core.common.TraceMdc;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.MessageSelector;
import org.apache.rocketmq.client.consumer.listener.*;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.MessageExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 基于 RocketMQ 原生 client 的消费端点（编程式注册）。
 * - 支持：有序/并发、最大重试、DLQ（自定义 topic）、TraceId 透传、指标。
 * - 需要业务配置好 rocketmq.name-server；topic/DLQ 需预先创建。
 */
public class RocketMqListenerEndpoint implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(RocketMqListenerEndpoint.class);
    private final String nameServer;
    private final MqListener listenerAnno;
    private final MqMessageHandler<?> handler;
    private final ObjectMapper objectMapper;
    private final MqMetrics metrics;
    private volatile boolean running = false;
    private DefaultMQPushConsumer consumer;

    public RocketMqListenerEndpoint(String nameServer,
                                    MqListener listenerAnno,
                                    MqMessageHandler<?> handler,
                                    ObjectMapper objectMapper,
                                    MqMetrics metrics) {
        this.nameServer = nameServer;
        this.listenerAnno = listenerAnno;
        this.handler = handler;
        this.objectMapper = objectMapper;
        this.metrics = metrics;
    }

    private static String headerOf(Map<String, String> headers, String key) {
        if (headers == null) return null;
        String v = headers.get(key);
        if (!StringUtils.hasText(v)) return null;
        return v;
    }

    @Override
    public void start() {
        if (running) return;

        try {
            consumer = new DefaultMQPushConsumer(listenerAnno.group());
            consumer.setNamesrvAddr(nameServer);
            consumer.setVipChannelEnabled(false);
            consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
            // 并发度（线程）
            consumer.setConsumeThreadMin(Math.max(1, listenerAnno.concurrency()));
            consumer.setConsumeThreadMax(Math.max(1, listenerAnno.concurrency()));

            // 订阅（tag 过滤）
            String tag = (listenerAnno.tag() == null || listenerAnno.tag().isEmpty()) ? "*" : listenerAnno.tag();
            consumer.subscribe(listenerAnno.topic(), MessageSelector.byTag(tag));

            // 监听器
            if (listenerAnno.ordered()) {
                consumer.registerMessageListener((MessageListenerOrderly) this::onOrderedMessages);
            } else {
                consumer.registerMessageListener((MessageListenerConcurrently) this::onConcurrentMessages);
            }

            consumer.start();
            running = true;
            log.info("[RocketMQ] consumer started, group={}, topic={}, tag={}, concurrency={}, ordered={}",
                    listenerAnno.group(), listenerAnno.topic(), tag, listenerAnno.concurrency(), listenerAnno.ordered());
        } catch (Exception e) {
            log.error("[RocketMQ] consumer start failed: group={}, topic={}", listenerAnno.group(), listenerAnno.topic(), e);
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void stop() {
        if (!running) return;
        consumer.shutdown();
        running = false;
        log.info("[RocketMQ] consumer stopped, group={}, topic={}", listenerAnno.group(), listenerAnno.topic());
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    // --- 消费逻辑（并发） ---
    private ConsumeConcurrentlyStatus onConcurrentMessages(List<MessageExt> msgs, ConsumeConcurrentlyContext ctx) {
        for (MessageExt msg : msgs) {
            if (!handleOne(msg)) {
                // 返回 RECONSUME_LATER 交给 broker 统一退避重试
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    // --- 消费逻辑（有序） ---
    private ConsumeOrderlyStatus onOrderedMessages(List<MessageExt> msgs, ConsumeOrderlyContext ctx) {
        for (MessageExt msg : msgs) {
            if (!handleOne(msg)) {
                return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
            }
        }
        return ConsumeOrderlyStatus.SUCCESS;
    }

    /**
     * 处理单条消息；true=成功，false=需要重试。
     */
    private boolean handleOne(MessageExt msg) {
        String topic = listenerAnno.topic();
        String group = listenerAnno.group();
        String body = new String(msg.getBody(), StandardCharsets.UTF_8);

        try {
            @SuppressWarnings("unchecked")
            MqMessageEnvelope<Object> envelope = objectMapper.readValue(body, MqMessageEnvelope.class);

            // TraceId -> MDC
            String traceId = headerOf(envelope.getHeaders(), "traceId");
            TraceMdc.putTraceId(traceId);

            // 调用业务处理
            MqConsumeStatus status = MqConsumeStatus.SUCCESS;
            try {
                @SuppressWarnings("unchecked")
                MqMessageHandler<Object> h = (MqMessageHandler<Object>) handler;
                status = h.onMessage(envelope);
            } catch (Exception ex) {
                log.warn("[RocketMQ] handler exception, will RETRY: topic={}, group={}, msgId={}",
                        topic, group, envelope.getMessageId(), ex);
                status = MqConsumeStatus.RETRY;
            }

            if (status == MqConsumeStatus.SUCCESS) {
                metrics.consumeSuccess(topic, group);
                return true;
            }

            int reconsumeTimes = msg.getReconsumeTimes(); // 已重投次数
            int maxAttempts = Math.max(1, listenerAnno.maxAttempts());

            if (status == MqConsumeStatus.DROP || reconsumeTimes + 1 >= maxAttempts) {
                // 超过最大次数 or 业务要求 DROP：进 DLQ（启用时）
                if (listenerAnno.dlq()) {
                    String dlqTopic = topic + ".DLQ"; // 约定：需提前创建
                    // 附加原始元数据
                    envelope.putHeader(MqHeaders.ORIGINAL_TOPIC, topic)
                            .putHeader(MqHeaders.ORIGINAL_GROUP, group);
                    // 直接使用 RocketMQ 原生 producer 发送 DLQ（用内置重试即可）
                    // 这里采用同进程的生产者发送，避免循环消费
                    org.apache.rocketmq.client.producer.SendResult r =
                            com.infrasdk.base.mq.starter.rocket.RocketMqSenderHolder
                                    .sendJson(dlqTopic, envelope, objectMapper);
                    log.warn("[RocketMQ] send to DLQ: topic={}, group={}, dlqTopic={}, msgId={}, result={}",
                            topic, group, dlqTopic, envelope.getMessageId(), r);
                    metrics.consumeDlq(topic, group);
                } else {
                    log.warn("[RocketMQ] drop message without DLQ: topic={}, group={}, msgId={}",
                            topic, group, envelope.getMessageId());
                }
                //  broker “成功”以终止后续重试
                return true;
            }

            //  broker 重试（RocketMQ 的退避由 broker 决定）
            metrics.consumeFail(topic, group);
            return false;
        } catch (Exception e) {
            log.error("[RocketMQ] decode or handle error, body={}", body, e);
            metrics.consumeFail(topic, group);
            return false;
        } finally {
            TraceMdc.clear();
        }
    }
}
