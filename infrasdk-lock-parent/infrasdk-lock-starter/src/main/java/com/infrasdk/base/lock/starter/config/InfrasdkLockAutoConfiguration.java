package com.infrasdk.base.lock.starter.config;

import com.infrasdk.base.lock.api.template.LockTemplate;
import com.infrasdk.base.lock.core.CallbackLockManager;
import com.infrasdk.base.lock.core.LockManager;
import com.infrasdk.base.lock.core.LockReuseRepository;
import com.infrasdk.base.lock.starter.aop.DistLockAspect;
import com.infrasdk.base.lock.starter.properties.InfrasdkLockProperties;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * 分布式锁自动配置类
 * 负责：
 * 1. 创建 RedissonClient；
 * 2. 创建 LockReuseRepository；
 * 3. 创建 LockManager 并以 LockTemplate 暴露；
 * 4. 注册 AOP 切面 DistLockAspect。
 */
@AutoConfiguration
@ConditionalOnClass(RedissonClient.class)
@EnableConfigurationProperties(InfrasdkLockProperties.class)
public class InfrasdkLockAutoConfiguration {

    /**
     * RedissonClient Bean：
     * - 如果业务方没有自己声明 RedissonClient，则根据 Spring 的 RedisProperties 生成一份；
     * - 如果业务方已经声明了 RedissonClient，则本方法不会生效，直接复用业务方的。
     *
     * @param redisProperties Spring Boot 自动绑定的 redis 配置（spring.data.redis.*）
     * @return RedissonClient 实例
     */
    @Bean
    @ConditionalOnMissingBean
    public RedissonClient redissonClient(RedisProperties redisProperties) {
        Config config = new Config();

        String address;
        if (redisProperties.getUrl() != null && !redisProperties.getUrl().isEmpty()) {
            address = redisProperties.getUrl();
        } else {
            boolean sslEnabled = redisProperties.getSsl() != null
                    && redisProperties.getSsl().isEnabled();

            String schema = sslEnabled ? "rediss://" : "redis://";
            address = schema + redisProperties.getHost() + ":" + redisProperties.getPort();
        }

        config.useSingleServer()
                .setAddress(address)
                .setDatabase(redisProperties.getDatabase());

        if (redisProperties.getPassword() != null && !redisProperties.getPassword().isEmpty()) {
            config.useSingleServer().setPassword(redisProperties.getPassword());
        }

        if (redisProperties.getClientName() != null && !redisProperties.getClientName().isEmpty()) {
            config.useSingleServer().setClientName(redisProperties.getClientName());
        }

        return Redisson.create(config);
    }

    /**
     * 锁复用仓库 Bean。
     * 用于支持 LockFlag.REUSE_IF_EXIST 策略。
     */
    @Bean
    @ConditionalOnMissingBean
    public LockReuseRepository lockReuseRepository(RedissonClient redissonClient) {
        return new LockReuseRepository(redissonClient);
    }

    /**
     * LockTemplate Bean（具体实现为 LockManager）。
     * 对外暴露为接口，方便业务仅依赖 LockTemplate，而不关心实现细节。
     */
    @Bean
    @ConditionalOnMissingBean(LockTemplate.class)
    public LockTemplate lockTemplate(RedissonClient redissonClient,
                                     LockReuseRepository lockReuseRepository,
                                     InfrasdkLockProperties properties) {
        return new LockManager(redissonClient, lockReuseRepository, properties.getKeyPrefix());
    }

    /**
     * 支付回调互斥锁管理器 Bean。
     * 支持“发起支付时加锁，支付回调时解锁”的跨请求互斥场景。
     */
    @Bean
    @ConditionalOnMissingBean
    public CallbackLockManager payCallbackLockManager(RedissonClient redissonClient,
                                                      InfrasdkLockProperties properties) {
        return new CallbackLockManager(redissonClient, properties.getKeyPrefix());
    }

    /**
     * DistLock 注解切面，用于解析 @DistLock 并调用 LockTemplate 执行“加锁+解锁”。
     */
    @Bean
    @ConditionalOnMissingBean
    public DistLockAspect distLockAspect(LockTemplate lockTemplate) {
        return new DistLockAspect(lockTemplate);
    }
}