package com.infrasdk.base.lock.demo.controller;


import com.infrasdk.base.lock.demo.service.InventoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 库存接口 Controller
 * 访问方式：
 * GET http://localhost:8080/stock/decrease?skuId=1001&amount=1
 * 并发访问同一个 skuId，可以看到被分布式锁串行化。
 */
@RestController
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/stock/decrease")
    public String decrease(@RequestParam("skuId") Long skuId,
                           @RequestParam("amount") int amount) {
        return inventoryService.decreaseStock(skuId, amount);
    }
}
