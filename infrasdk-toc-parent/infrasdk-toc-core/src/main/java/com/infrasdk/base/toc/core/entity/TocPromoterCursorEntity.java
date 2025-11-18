package com.infrasdk.base.toc.core.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 每 (topic,slot) 推进游标（记录已推进到的 action_time）
 */
@Data
@TableName("toc_promoter_cursor")
public class TocPromoterCursorEntity {
    @TableId
    private Long id;
    private String topic;
    private Integer slot;
    private Long cursorActionTime;
}
