package com.infrasdk.base.mq.api.consumer;

import com.infrasdk.base.mq.api.model.MqMessageEnvelope;

/**
 * 统一消费者接口；业务实现该接口，并配合 @MqListener 注解。
 *
 * @param <T> 业务载荷类型
 */
@FunctionalInterface
public interface MqMessageHandler<T> {

    /**
     * 处理消息。若抛出异常，组件将按“重试/DLQ”策略处理。
     * 也可主动返回 RETRY / DROP。
     */
    MqConsumeStatus onMessage(MqMessageEnvelope<T> message) throws Exception;
}
