package com.infrasdk.base.sharding.jdbc.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 逻辑表：t_order（ShardingSphere 负责路由到 t_order_XX）
 */
@TableName("t_order")
@Data
public class OrderDO {

    /**
     * 主键：用 MP 的雪花算法，避免跨分片自增冲突
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 分片键（拦截器从这里解析 userId 注入 Hint）
     */
    @TableField("user_id")
    private Long userId;

    //    private BigDecimal amount;
    private String status;

    @TableField("create_time")
    private LocalDateTime createTime;

}
