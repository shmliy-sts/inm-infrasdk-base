package com.infrasdk.base.mq.core.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.model.MqMessageEnvelope;
import com.infrasdk.base.mq.api.model.SendResult;
import com.infrasdk.base.mq.api.producer.MqProducer;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

/**
 * 基于 KafkaTemplate 的 MQ 生产者实现。
 * <p>
 * 说明：
 * - Kafka 本身没有 Tag 概念，这里忽略 tag 字段。
 * - 延迟消息（delayMillis）当前版本不支持，只打印 WARN。
 */
public class KafkaMqProducer implements MqProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaMqProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaMqProducer(KafkaTemplate<String, String> kafkaTemplate,
                           ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public SendResult send(MqMessageEnvelope<?> envelope) {
        Objects.requireNonNull(envelope, "MqMessageEnvelope must not be null");
        Objects.requireNonNull(envelope.getTopic(), "topic must not be null");

        if (envelope.getMessageId() == null) {
            envelope.setMessageId(UUID.randomUUID().toString());
        }

        if (envelope.getDelayMillis() != null && envelope.getDelayMillis() > 0) {
            // 简单提示：Kafka 默认不支持延迟消息，需要靠额外组件（如定时任务）实现
            log.warn("KafkaMqProducer delayMillis={} is ignored, topic={}",
                    envelope.getDelayMillis(), envelope.getTopic());
        }

        try {
            String body = objectMapper.writeValueAsString(envelope);

            // 使用 bizKey 作为 key，保证同一个 key 的消息落在同一个 partition，有利于顺序消费
            String key = envelope.getBizKey();

            RecordMetadata metadata = kafkaTemplate
                    .send(envelope.getTopic(), key, body)
                    .get()
                    .getRecordMetadata();

            String raw = String.format("topic=%s, partition=%d, offset=%d",
                    metadata.topic(), metadata.partition(), metadata.offset());

            return SendResult.success(envelope.getMessageId(), raw);
        } catch (JsonProcessingException e) {
            log.error("Kafka send failed due to JSON error, topic={}", envelope.getTopic(), e);
            return SendResult.failure(envelope.getMessageId(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Kafka send interrupted, topic={}", envelope.getTopic(), e);
            return SendResult.failure(envelope.getMessageId(), e);
        } catch (ExecutionException e) {
            log.error("Kafka send failed, topic={}", envelope.getTopic(), e);
            return SendResult.failure(envelope.getMessageId(), e.getCause());
        }
    }
}
