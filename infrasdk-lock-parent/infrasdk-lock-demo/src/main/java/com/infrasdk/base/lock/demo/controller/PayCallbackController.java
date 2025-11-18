package com.infrasdk.base.lock.demo.controller;

import com.infrasdk.base.lock.demo.service.PayCallbackService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


/**
 * 支付/回调互斥锁 Demo 控制器
 * <p>
 * 示例：
 * 1）发起支付加锁：
 * GET http://localhost:8080/pay/start?orderNo=202511070001&userId=10
 * <p>
 * 2）模拟支付回调解锁：
 * GET http://localhost:8080/pay/callback?orderNo=202511070001&userId=10&success=true
 */
@RestController
public class PayCallbackController {

    private final PayCallbackService payCallbackService;

    public PayCallbackController(PayCallbackService payCallbackService) {
        this.payCallbackService = payCallbackService;
    }

    /**
     * 发起支付，内部会加“支付互斥锁”。
     */
    @GetMapping("/pay/start")
    public String startPay(@RequestParam("orderNo") String orderNo,
                           @RequestParam("userId") Long userId) {
        return payCallbackService.startPay(orderNo, userId);
    }

    /**
     * 模拟支付渠道的异步回调，内部会解锁。
     */
    @GetMapping("/pay/callback")
    public String callback(@RequestParam("orderNo") String orderNo,
                           @RequestParam("userId") Long userId,
                           @RequestParam("success") boolean success) {
        return payCallbackService.onPayCallback(orderNo, userId, success);
    }
}
