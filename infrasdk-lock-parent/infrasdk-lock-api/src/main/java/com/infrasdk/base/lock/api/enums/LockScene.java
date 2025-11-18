package com.infrasdk.base.lock.api.enums;

/**
 * 锁场景枚举
 * 用于标识当前锁是用于哪一种业务场景，方便统一管理 key、统计和配置。
 */
public enum LockScene {

    /**
     * 支付场景：按订单维度加锁，防止同一订单被重复支付。
     */
    PAY_ORDER,

    /**
     * 支付场景：按“用户 + 订单”维度加锁，防止多个设备或账号对同一订单并发支付。
     */
    PAY_USER_ORDER,

    /**
     * 库存场景：按 SKU 维度加锁，防止超卖。
     */
    INVENTORY_SKU,

    /**
     * 其它业务场景：业务方自定义 key 规则，自由使用。
     */
    CUSTOM
}
