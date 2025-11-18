package com.infrasdk.base.mq.starter.rocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.common.message.Message;

/**
 * “消费端发送 DLQ”的轻量级 sender。
 * 说明：
 * - 复用 consumer 所在进程的一个临时 Producer（group 使用 {group}_DLQ_SENDER）。
 * - 由 RocketMqListenerRegistrar 初始化并注入 nameServer。
 */
public final class RocketMqSenderHolder {

    private static volatile DefaultMQProducer producer;

    private RocketMqSenderHolder() {
    }

    public static void init(String nameServer, String group) throws Exception {
        if (producer != null) return;
        DefaultMQProducer p = new DefaultMQProducer(group + "_DLQ_SENDER");
        p.setNamesrvAddr(nameServer);
        p.start();
        producer = p;
    }

    public static SendResult sendJson(String topic, Object obj, ObjectMapper mapper) throws Exception {
        if (producer == null) throw new IllegalStateException("RocketMqSenderHolder not initialized");
        String body = mapper.writeValueAsString(obj);
        Message message = new Message(topic, body.getBytes());
        return producer.send(message);
    }

    static void shutdown() {
        if (producer != null) {
            producer.shutdown();
            producer = null;
        }
    }
}
