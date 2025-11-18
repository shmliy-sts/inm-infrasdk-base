package com.infrasdk.base.mq.core.rocketmq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.model.MqMessageEnvelope;
import com.infrasdk.base.mq.api.model.SendResult;
import com.infrasdk.base.mq.api.producer.MqProducer;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * 基于 RocketMQTemplate 的 MQ 生产者实现。
 * <p>
 * 负责：
 * - 将 MqMessageEnvelope 序列化为 JSON
 * - 填充消息头（bizKey、eventType、自定义 headers）
 * - 支持简单的顺序消息和延迟消息（delayMillis -> delayLevel 的粗略映射）
 */
public class RocketMqProducer implements MqProducer {

    private static final Logger log = LoggerFactory.getLogger(RocketMqProducer.class);

    private final RocketMQTemplate rocketMQTemplate;
    private final ObjectMapper objectMapper;

    public RocketMqProducer(RocketMQTemplate rocketMQTemplate,
                            ObjectMapper objectMapper) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public SendResult send(MqMessageEnvelope<?> envelope) {
        Objects.requireNonNull(envelope, "MqMessageEnvelope must not be null");
        Objects.requireNonNull(envelope.getTopic(), "topic must not be null");

        // 如果业务没有设置 messageId，这里默认生成一个 UUID
        if (envelope.getMessageId() == null) {
            envelope.setMessageId(UUID.randomUUID().toString());
        }

        String destination = buildDestination(envelope.getTopic(), envelope.getTag());

        try {
            // 默认将整个 envelope 序列化，方便消费者拿到完整上下文
            String body = objectMapper.writeValueAsString(envelope);

            MessageBuilder<String> builder = MessageBuilder.withPayload(body);

            if (envelope.getBizKey() != null) {
                builder.setHeader("bizKey", envelope.getBizKey());
            }
            if (envelope.getEventType() != null) {
                builder.setHeader("eventType", envelope.getEventType());
            }

            // 自定义 headers 一并放入
            for (Map.Entry<String, String> entry : envelope.getHeaders().entrySet()) {
                builder.setHeader(entry.getKey(), entry.getValue());
            }

            Message<String> message = builder.build();

            org.apache.rocketmq.client.producer.SendResult rocketResult;

            // 简单实现：优先判断是否为顺序消息
            if (envelope.isOrdered() && envelope.getBizKey() != null) {
                // 顺序消息：按 bizKey 做分片键
                rocketResult = rocketMQTemplate.syncSendOrderly(destination, message, envelope.getBizKey());
            } else if (envelope.getDelayMillis() != null && envelope.getDelayMillis() > 0) {
                // 延迟消息：根据 delayMillis 粗略映射到 delayLevel
                int delayLevel = mapDelayMillisToLevel(envelope.getDelayMillis());
                rocketResult = rocketMQTemplate.syncSend(destination, message, 3000, delayLevel);
            } else {
                // 普通消息
                rocketResult = rocketMQTemplate.syncSend(destination, message);
            }

            boolean ok = rocketResult.getSendStatus() == SendStatus.SEND_OK;
            if (!ok) {
                log.warn("RocketMQ send not OK, destination={}, result={}", destination, rocketResult);
            }

            return SendResult.success(rocketResult.getMsgId(), rocketResult.toString());
        } catch (JsonProcessingException e) {
            log.error("RocketMQ send failed due to JSON error, topic={}", envelope.getTopic(), e);
            return SendResult.failure(envelope.getMessageId(), e);
        } catch (Exception e) {
            log.error("RocketMQ send failed, topic={}", envelope.getTopic(), e);
            return SendResult.failure(envelope.getMessageId(), e);
        }
    }

    /**
     * 构造 RocketMQ 的 destination 格式：topic:tag（tag 为空时只用 topic）。
     */
    private String buildDestination(String topic, String tag) {
        if (tag == null || tag.isEmpty()) {
            return topic;
        }
        return topic + ":" + tag;
    }

    /**
     * 将期望的延迟毫秒数粗略映射到 RocketMQ 的 delayLevel。
     * 实际的 level 定义需要和 broker 配置保持一致
     */
    private int mapDelayMillisToLevel(Long delayMillis) {
        long seconds = delayMillis / 1000;
        if (seconds <= 1) return 1;          // 1s
        if (seconds <= 5) return 2;          // 5s
        if (seconds <= 10) return 3;         // 10s
        if (seconds <= 30) return 4;         // 30s
        if (seconds <= 60) return 5;         // 1m
        if (seconds <= 120) return 6;        // 2m
        if (seconds <= 180) return 7;        // 3m
        if (seconds <= 240) return 8;        // 4m
        if (seconds <= 300) return 9;        // 5m
        if (seconds <= 600) return 10;       // 10m
        if (seconds <= 1800) return 13;      // 30m
        if (seconds <= 3600) return 16;      // 1h
        return 18;                           // 2h
    }
}
