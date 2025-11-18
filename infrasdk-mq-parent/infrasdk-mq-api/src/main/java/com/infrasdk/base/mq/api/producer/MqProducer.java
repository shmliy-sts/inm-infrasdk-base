package com.infrasdk.base.mq.api.producer;

import com.infrasdk.base.mq.api.model.MqMessageEnvelope;
import com.infrasdk.base.mq.api.model.SendResult;

/**
 * 统一 MQ 生产者抽象。
 * <p>
 * 业务代码只依赖这个接口，不关心到底是 RocketMQ 还是 Kafka。
 */
public interface MqProducer {

    /**
     * 同步发送一条消息。
     *
     * @param envelope 统一消息封装（topic、bizKey、payload 等）
     * @return 发送结果
     */
    SendResult send(MqMessageEnvelope<?> envelope);

}
