package com.infrasdk.base.lock.api.template;

import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.api.enums.LockScene;
import com.infrasdk.base.lock.api.enums.LockType;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * 分布式锁执行模板接口
 * 统一通过该接口执行带锁的业务逻辑，屏蔽掉 Redisson 细节。
 */
public interface LockTemplate {

    /**
     * 在分布式锁保护下执行一段业务逻辑。
     *
     * @param scene    锁场景（支付、库存等）
     * @param key      业务 key（如订单号、用户ID等），内部会自动拼接前缀
     * @param lockType 锁类型（普通锁、公平锁、读锁、写锁）
     * @param flag     复用策略（是否可复用）
     * @param lease    锁的租约时间（执行超时后自动释放）
     * @param wait     获取锁的最长等待时间
     * @param supplier 业务逻辑（Lambda），只有成功获取到锁才会执行
     * @param <T>      返回值类型
     * @return 业务逻辑执行结果
     * @throws RuntimeException 获取锁失败或执行过程中抛出异常时包装为 RuntimeException
     */
    <T> T execute(LockScene scene,
                  String key,
                  LockType lockType,
                  LockFlag flag,
                  Duration lease,
                  Duration wait,
                  Supplier<T> supplier);
}
