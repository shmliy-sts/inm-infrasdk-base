package com.infrasdk.base.toc.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("toc_job")
public class TocJobEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long jobId;
    private String topic;
    private Long bizId;
    private Integer slot;
    private Long actionTime;
    /**
     * 0=INIT,1=READY,2=SUCCESS,3=CANCELED,4=RETRY,5=DEAD
     */
    private Integer status;
    private Integer retryCnt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
