package com.infrasdk.base.lock.api.annotation;

import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.api.enums.LockScene;
import com.infrasdk.base.lock.api.enums.LockType;

import java.lang.annotation.*;

/**
 * 分布式锁注解
 * 通过 AOP 在方法调用前后自动加锁和解锁。
 * <p>
 * 使用示例：
 *
 * @DistLock(scene = LockScene.PAY_ORDER, key = "#orderId", lockType = LockType.REENTRANT, flag = LockFlag.REUSE_IF_EXIST)
 * public void pay(Long orderId) { ... }
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DistLock {

    /**
     * 锁场景，用于区分业务用途（支付、库存等）。
     */
    LockScene scene() default LockScene.CUSTOM;

    /**
     * 业务 key，支持 SpEL 表达式，例如 "#orderId"、"#user.id"。
     * 该 key 最终会参与组合成 Redis 的锁 key。
     */
    String key();

    /**
     * 锁类型：普通锁、公平锁、读锁、写锁。
     */
    LockType lockType() default LockType.REENTRANT;

    /**
     * 复用策略：是否可复用、是否禁止重入等。
     */
    LockFlag flag() default LockFlag.ALWAYS_NEW;

    /**
     * 锁的租约时间（毫秒），超过该时间后锁会自动过期释放。
     * 注意：时间过短可能导致业务未执行完锁就释放。
     */
    long leaseMillis() default 30000L;

    /**
     * 等待时间（毫秒），在获取锁失败时最长等待多久。
     * - 0 表示不等待，立即返回失败。
     */
    long waitMillis() default 0L;
}
