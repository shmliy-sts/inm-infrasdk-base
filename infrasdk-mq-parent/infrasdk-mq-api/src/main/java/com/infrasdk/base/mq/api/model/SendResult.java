package com.infrasdk.base.mq.api.model;

import java.io.Serializable;

/**
 * 统一的发送结果封装。
 * <p>
 * 不暴露底层 MQ 实现细节，只给业务成功/失败 + 简单信息。
 */
public class SendResult implements Serializable {

    /**
     * 是否发送成功。
     */
    private final boolean success;

    /**
     * MQ 返回的消息 ID（如果有）。
     */
    private final String messageId;

    /**
     * 底层 MQ 的原始结果字符串（可用于调试/日志）。
     */
    private final String rawResult;

    /**
     * 异常信息（发送失败时）。
     */
    private final Throwable exception;

    private SendResult(boolean success, String messageId, String rawResult, Throwable exception) {
        this.success = success;
        this.messageId = messageId;
        this.rawResult = rawResult;
        this.exception = exception;
    }

    public static SendResult success(String messageId, String rawResult) {
        return new SendResult(true, messageId, rawResult, null);
    }

    public static SendResult failure(String messageId, Throwable exception) {
        return new SendResult(false, messageId, null, exception);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessageId() {
        return messageId;
    }

    public String getRawResult() {
        return rawResult;
    }

    public Throwable getException() {
        return exception;
    }
}
