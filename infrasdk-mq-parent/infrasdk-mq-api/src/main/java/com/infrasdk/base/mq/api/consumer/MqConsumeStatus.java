package com.infrasdk.base.mq.api.consumer;

/**
 * 统一消费结果。
 * - SUCCESS：成功，正常提交 offset/ack。
 * - RETRY：失败但希望稍后重试（进入重试逻辑）。
 * - DROP：丢弃，不再重试（可由组件送 DLQ）。
 */
public enum MqConsumeStatus {
    SUCCESS,
    RETRY,
    DROP
}
