package com.infrasdk.base.lock.demo.service;

import com.infrasdk.base.lock.api.annotation.DistLock;
import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.api.enums.LockScene;
import com.infrasdk.base.lock.api.enums.LockType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PayService {

    private static final Logger log = LoggerFactory.getLogger(PayService.class);

    /**
     * - scene: PAY_ORDER，表示是“按订单”维度的支付场景
     * - key:   "#orderId"，使用方法参数 orderId 作为业务 key
     * - lockType: REENTRANT 普通可重入锁
     * - flag: REUSE_IF_EXIST 表示在租约期内可以复用支付会话（比如连续多次点击支付按钮）
     * - leaseMillis: 1800000 = 30 分钟
     */
    @DistLock(
            scene = LockScene.PAY_ORDER,
            key = "#orderId",
            lockType = LockType.REENTRANT,
            flag = LockFlag.REUSE_IF_EXIST,
            leaseMillis = 30 * 60 * 1000L,
            waitMillis = 0
    )
    public String pay(Long orderId) {
        log.info("开始处理支付，orderId = {}", orderId);
        try {
            Thread.sleep(3000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.info("支付完成，orderId = {}", orderId);
        return "支付成功，订单：" + orderId;
    }
}
