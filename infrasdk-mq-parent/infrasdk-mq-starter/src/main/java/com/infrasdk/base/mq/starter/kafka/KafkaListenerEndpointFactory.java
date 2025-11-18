package com.infrasdk.base.mq.starter.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.annotation.MqListener;
import com.infrasdk.base.mq.api.consumer.MqConsumeStatus;
import com.infrasdk.base.mq.api.consumer.MqMessageHandler;
import com.infrasdk.base.mq.api.model.MqHeaders;
import com.infrasdk.base.mq.api.model.MqMessageEnvelope;
import com.infrasdk.base.mq.core.common.MqMetrics;
import com.infrasdk.base.mq.core.common.TraceMdc;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.*;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

/**
 * 基于 Spring-Kafka 的消费容器工厂（编程式创建）。
 * - Manual Ack + DefaultErrorHandler（重试 + DLT）
 * - DLT 主题：{topic}.DLQ
 */
public class KafkaListenerEndpointFactory {

    private static final Logger log = LoggerFactory.getLogger(KafkaListenerEndpointFactory.class);

    private final ConsumerFactory<String, String> consumerFactoryBase;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final MqMetrics metrics;

    public KafkaListenerEndpointFactory(ConsumerFactory<String, String> consumerFactoryBase,
                                        KafkaTemplate<String, String> kafkaTemplate,
                                        ObjectMapper objectMapper,
                                        MqMetrics metrics) {
        this.consumerFactoryBase = consumerFactoryBase;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.metrics = metrics;
    }

    /**
     * 为一个 @MqListener 处理器创建并启动容器。
     */
    public ConcurrentMessageListenerContainer<String, String> createAndStart(MqListener anno,
                                                                             MqMessageHandler<?> handler) {
        // 复制基础配置，覆盖 group.id
        Map<String, Object> props = new HashMap<>(consumerFactoryBase.getConfigurationProperties());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, anno.group());
        // 强制 ErrorHandlingDeserializer 包裹，避免坏消息导致线程退出
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, StringDeserializer.class);

        ConsumerFactory<String, String> cf = new DefaultKafkaConsumerFactory<>(props);

        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(cf);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        factory.setConcurrency(Math.max(1, anno.concurrency()));

        // 错误处理：固定退避 + DLT
        String dlqTopic = anno.topic() + ".DLQ";
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> {
                    // 发送到 {topic}.DLQ，按原分区
                    return new TopicPartition(dlqTopic, record.partition());
                });
        FixedBackOff backoff = new FixedBackOff(Math.max(0, anno.retryBackoffMs()),
                Math.max(0, anno.maxAttempts() - 1L)); // 剩余重试次数
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backoff);
        // 反序列化异常也交给 recoverer
        errorHandler.addNotRetryableExceptions(DeserializationException.class);
        factory.setCommonErrorHandler(errorHandler);

        // 监听器
        factory.setRecordMessageConverter(null); // 我们自己处理 JSON

        ConcurrentMessageListenerContainer<String, String> container =
                factory.createContainer(anno.topic());
        container.getContainerProperties().setGroupId(anno.group());
        container.getContainerProperties().setMessageListener((AcknowledgingMessageListener<String, String>) (record, ack) -> {
            String topic = record.topic();
            String group = anno.group();
            String value = record.value();

            try {
                @SuppressWarnings("unchecked")
                MqMessageEnvelope<Object> envelope = objectMapper.readValue(value, MqMessageEnvelope.class);

                // TraceId -> MDC
                String traceId = envelope.getHeaders() == null ? null : envelope.getHeaders().get(MqHeaders.TRACE_ID);
                TraceMdc.putTraceId(traceId);

                MqConsumeStatus status = MqConsumeStatus.SUCCESS;
                try {
                    @SuppressWarnings("unchecked")
                    MqMessageHandler<Object> h = (MqMessageHandler<Object>) handler;
                    status = h.onMessage(envelope);
                } catch (Exception e) {
                    log.warn("[Kafka] handler exception, will RETRY: topic={}, group={}, msgId={}",
                            topic, group, envelope.getMessageId(), e);
                    // 抛给 errorHandler -> 重试/进 DLT
                    throw e;
                }

                if (status == MqConsumeStatus.SUCCESS) {
                    ack.acknowledge();
                    metrics.consumeSuccess(topic, group);
                    return;
                }

                if (status == MqConsumeStatus.DROP) {
                    // 业务要求直接丢弃；若开启 DLQ，则主动发到 DLQ
                    if (anno.dlq()) {
                        kafkaTemplate.send(dlqTopic, envelope.getBizKey(), value);
                        metrics.consumeDlq(topic, group);
                        log.warn("[Kafka] drop to DLQ: topic={}, group={}, msgId={}", topic, group, envelope.getMessageId());
                    } else {
                        log.warn("[Kafka] drop without DLQ: topic={}, group={}, msgId={}", topic, group, envelope.getMessageId());
                    }
                    ack.acknowledge();
                    return;
                }

                // RETRY：抛出异常交给 errorHandler（会按 backoff 重试，超过进入 DLT）
                throw new RuntimeException("RETRY requested by handler");
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                TraceMdc.clear();
            }
        });

        container.start();
        return container;
    }
}
