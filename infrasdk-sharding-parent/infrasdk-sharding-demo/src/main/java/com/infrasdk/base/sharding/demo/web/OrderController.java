package com.infrasdk.base.sharding.demo.web;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.infrasdk.base.sharding.demo.entity.OrderDO;
import com.infrasdk.base.sharding.demo.mapper.OrderMapper;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderMapper mapper;

    public OrderController(OrderMapper mapper) {
        this.mapper = mapper;
    }

    @PostMapping("/create")
    public Map<String, Object> create(@RequestParam Long userId,
                                      @RequestParam BigDecimal amount) {
        OrderDO o = new OrderDO();
        o.setUserId(userId);
        o.setAmount(amount);
        o.setCreatedAt(LocalDateTime.now());
        mapper.insert(o); // SQL: insert into t_order (...) values (...) -> 被改写
        return Map.of("ok", true, "id", o.getId());
    }

    @GetMapping("/listByUser")
    public List<OrderDO> list(@RequestParam Long userId) {
        return mapper.selectList(new LambdaQueryWrapper<OrderDO>().eq(OrderDO::getUserId, userId));
        // SQL: select ... from t_order where user_id=? -> 被改写到具体分表
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP");
    }
}
