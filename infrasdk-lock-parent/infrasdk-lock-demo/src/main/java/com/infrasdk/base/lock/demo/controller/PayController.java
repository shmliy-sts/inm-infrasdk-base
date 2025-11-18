package com.infrasdk.base.lock.demo.controller;


import com.infrasdk.base.lock.demo.service.PayService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 支付接口 Controller
 * 访问方式：
 * GET http://localhost:8080/pay?orderId=123
 * 多开几个浏览器窗口或 JMeter 并发访问，可以看到同一个 orderId 会被串行化处理。
 */
@RestController
public class PayController {

    private final PayService payService;

    public PayController(PayService payService) {
        this.payService = payService;
    }

    @GetMapping("/pay")
    public String pay(@RequestParam("orderId") Long orderId) {
        return payService.pay(orderId);
    }
}
