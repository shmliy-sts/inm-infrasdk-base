package com.infrasdk.base.lock.starter.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 分布式锁组件配置属性
 * <p>
 * 配置前缀：infrasdk.lock
 * <p>
 * 说明：
 * - Redis 连接信息（host/port/password/database）全部使用 Spring Boot 自带的
 * spring.data.redis.* 进行配置；
 * - 本类只负责锁组件本身的配置，例如 key 前缀等。
 * <p>
 * 示例：
 * infrasdk:
 * lock:
 * key-prefix: "infrasdk:lock:"
 */
@ConfigurationProperties(prefix = "infrasdk.lock")
public class InfrasdkLockProperties {

    /**
     * 锁 key 前缀
     * 最终锁 key 形如：${keyPrefix}${scene}:${bizKey}
     * 例如：infrasdk:lock:pay_order:123456
     */
    private String keyPrefix = "infrasdk:lock:";

    // ===== Getter / Setter =====

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }
}