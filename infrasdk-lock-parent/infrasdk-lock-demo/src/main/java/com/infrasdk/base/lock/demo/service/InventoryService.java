package com.infrasdk.base.lock.demo.service;

import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.api.enums.LockScene;
import com.infrasdk.base.lock.api.enums.LockType;
import com.infrasdk.base.lock.api.template.LockTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;


@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    /**
     *
     */
    private final LockTemplate lockTemplate;

    public InventoryService(LockTemplate lockTemplate) {
        this.lockTemplate = lockTemplate;
    }

    /**
     * 扣减库存示例。
     * 对同一 skuId 使用写锁（WRITE），保证只有一个线程能修改库存。
     */
    public String decreaseStock(Long skuId, int amount) {
        return lockTemplate.execute(
                LockScene.INVENTORY_SKU,           // 库存场景
                String.valueOf(skuId),            // 业务 key：skuId
                LockType.WRITE,                   // 写锁
                LockFlag.ALWAYS_NEW,              // 每次都加锁，不复用
                Duration.ofSeconds(5),            // 租约时间 5 秒
                Duration.ZERO,                    // 不等待，拿不到锁直接失败
                () -> {
                    log.info("开始扣减库存，skuId = {}, amount = {}", skuId, amount);
                    try {
                        Thread.sleep(2000L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    log.info("扣减库存完成，skuId = {}, amount = {}", skuId, amount);
                    return "扣减库存成功，skuId=" + skuId + ", amount=" + amount;
                }
        );
    }
}
