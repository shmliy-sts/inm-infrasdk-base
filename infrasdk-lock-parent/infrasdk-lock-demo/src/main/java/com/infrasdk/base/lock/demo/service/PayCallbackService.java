package com.infrasdk.base.lock.demo.service;

import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.core.CallbackLockManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 支付 + 回调互斥示例
 * <p>
 * 发起支付时调用 lockForPay() 加锁；
 * 支付渠道回调时调用 unlockOnCallback() 解锁。
 */
@Service
public class PayCallbackService {

    private static final Logger log = LoggerFactory.getLogger(PayCallbackService.class);

    /**
     * 支付回调互斥锁管理器，
     * 由 infrasdk-lock-jdbc-starter 自动配置注入。
     */
    private final CallbackLockManager callbackLockManager;

    public PayCallbackService(CallbackLockManager callbackLockManager) {
        this.callbackLockManager = callbackLockManager;
    }

    /**
     * 发起支付前先尝试对“订单 + 用户”加锁。
     *
     * @param orderNo 订单号
     * @param userId  用户ID
     * @return 简单的结果字符串
     */
    public String startPay(String orderNo, Long userId) {
        // 加锁：如果同一个订单已经在支付中（别的用户；不重入---自己重复点），会抛 LockAcquireTimeoutException
        String permitId = callbackLockManager.lockForPay(
                orderNo,
                userId,
                LockFlag.REUSE_IF_EXIST,      // 可以复用，用户重复发起不重新占用 permit
                Duration.ofMinutes(30)        // 支付互斥锁 30 分钟
        );
        log.info("开始支付，orderNo = {}, userId = {}, permitId = {}", orderNo, userId, permitId);

        return "支付受理成功，orderNo=" + orderNo + ", userId=" + userId;
    }

    /**
     * 支付回调时解锁。
     * 一般在支付渠道的异步通知接口中调用。
     *
     * @param orderNo 订单号
     * @param userId  用户ID（如果回调中拿得到，也可以只用 orderNo）
     * @return 简单的结果字符串
     */
    public String onPayCallback(String orderNo, Long userId, boolean success) {
        log.info("收到支付回调，orderNo = {}, userId = {}, success = {}", orderNo, userId, success);

        // 这里根据 success 更新订单状态、记录支付流水等
        // ...

        // 回调完成后解锁
        callbackLockManager.unlockOnCallback(orderNo, userId);

        return "回调处理完成，orderNo=" + orderNo + ", userId=" + userId + ", success=" + success;
    }
}
