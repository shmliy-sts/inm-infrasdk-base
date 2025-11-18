package com.infrasdk.base.mq.api.model;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 统一的 MQ 消息“信封”模型。
 * <p>
 * 所有 MQ（RocketMQ / Kafka）都通过这个对象来传递业务数据，
 * 方便 TraceId 透传、统一日志、后续扩展重试/顺序/延迟等能力。
 *
 * @param <T> 业务消息体类型（一般是一个 DTO）
 */
public class MqMessageEnvelope<T> implements Serializable {

    /**
     * 全局唯一消息 ID（可以来自你的 sequence 组件，也可以先用 UUID）
     */
    private String messageId;

    /**
     * MQ 主题（Topic），必须。
     */
    private String topic;

    /**
     * RocketMQ 的 Tag，Kafka 一般忽略（可选）。
     */
    private String tag;

    /**
     * 业务主键，例如：orderId / payId / demandId，用于幂等、顺序路由等。
     */
    private String bizKey;

    /**
     * 事件类型，例如：OrderCreated / PaySuccess / StockLocked。
     */
    private String eventType;

    /**
     * 自定义头信息：traceId、app、env 等都可以放这里。
     */
    private Map<String, String> headers = new HashMap<>();

    /**
     * 真正的业务负载。
     */
    private T payload;

    /**
     * 是否按 bizKey 顺序投递/消费（RocketMQ 会用到）。
     */
    private boolean ordered;

    /**
     * 延迟毫秒数（RocketMQ 将映射到 delayLevel，Kafka 当前直接忽略延迟）。
     */
    private Long delayMillis;

    public MqMessageEnvelope() {
    }

    public String getMessageId() {
        return messageId;
    }

    public MqMessageEnvelope<T> setMessageId(String messageId) {
        this.messageId = messageId;
        return this;
    }

    public String getTopic() {
        return topic;
    }

    public MqMessageEnvelope<T> setTopic(String topic) {
        this.topic = topic;
        return this;
    }

    public String getTag() {
        return tag;
    }

    public MqMessageEnvelope<T> setTag(String tag) {
        this.tag = tag;
        return this;
    }

    public String getBizKey() {
        return bizKey;
    }

    public MqMessageEnvelope<T> setBizKey(String bizKey) {
        this.bizKey = bizKey;
        return this;
    }

    public String getEventType() {
        return eventType;
    }

    public MqMessageEnvelope<T> setEventType(String eventType) {
        this.eventType = eventType;
        return this;
    }

    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }

    public MqMessageEnvelope<T> putHeader(String key, String value) {
        if (key != null && value != null) {
            this.headers.put(key, value);
        }
        return this;
    }

    public MqMessageEnvelope<T> putHeaders(Map<String, String> headers) {
        if (headers != null) {
            this.headers.putAll(headers);
        }
        return this;
    }

    public T getPayload() {
        return payload;
    }

    public MqMessageEnvelope<T> setPayload(T payload) {
        this.payload = payload;
        return this;
    }

    public boolean isOrdered() {
        return ordered;
    }

    public MqMessageEnvelope<T> setOrdered(boolean ordered) {
        this.ordered = ordered;
        return this;
    }

    public Long getDelayMillis() {
        return delayMillis;
    }

    public MqMessageEnvelope<T> setDelayMillis(Long delayMillis) {
        this.delayMillis = delayMillis;
        return this;
    }
}
