package com.infrasdk.base.sharding.jdbc.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.infrasdk.base.sharding.jdbc.demo.entity.OrderDO;
import com.infrasdk.base.sharding.jdbc.demo.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/demo")
@RequiredArgsConstructor
public class DemoController {

    private final OrderMapper orderMapper;


    @GetMapping("/q/save")
    public void queryByXml() {
        long[] userIds = {10034L, 10043L, 20045L};
        for (long uid : userIds) {
            for (int i = 0; i < 3; i++) {
                OrderDO o = new OrderDO();
                o.setUserId(uid);                                                 // /** 分片键，拦截器会解析 */
//                o.setAmount(BigDecimal.valueOf(r.nextInt(10000, 50000) / 100.0));
                o.setStatus(i % 2 == 0 ? "PAID" : "CREATED");
                o.setCreateTime(LocalDateTime.now());
                orderMapper.insert(o);
            }
        }
    }

    @GetMapping("/q/xml")
    public Map<String, Object> queryByXml(@RequestParam("uid") Long uid,
                                          @RequestParam(value = "limit", defaultValue = "5") Integer limit) {
        List<OrderDO> list = orderMapper.selectByXml(uid, limit);
        Map<String, Object> resp = new HashMap<>();
        resp.put("mode", "XML");
        resp.put("uid", uid);
        resp.put("size", list.size());
        resp.put("data", list);
        return resp;
    }


    @GetMapping("/q/eq")
    public Map<String, Object> queryByEq(@RequestParam("uid") Long uid,
                                         @RequestParam(value = "limit", defaultValue = "5") Integer limit) {
        List<OrderDO> list = orderMapper.selectList(
                new QueryWrapper<OrderDO>().eq("user_id", uid).last("limit " + limit));
        Map<String, Object> resp = new HashMap<>();
        resp.put("mode", "EQ");
        resp.put("uid", uid);
        resp.put("size", list.size());
        resp.put("data", list);
        return resp;
    }


    @GetMapping("/q/lambda")
    public Map<String, Object> queryByLambda(@RequestParam("uid") Long uid,
                                             @RequestParam(value = "limit", defaultValue = "5") Integer limit) {
        List<OrderDO> list = orderMapper.selectList(
                new LambdaQueryWrapper<OrderDO>().eq(OrderDO::getUserId, uid).last("limit " + limit));
        Map<String, Object> resp = new HashMap<>();
        resp.put("mode", "LAMBDA");
        resp.put("uid", uid);
        resp.put("size", list.size());
        resp.put("data", list);
        return resp;
    }
}
