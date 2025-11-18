package com.infrasdk.base.toc.api;

import lombok.Data;

@Data
public class TocJobRequest {
    /**
     * 业务主题：如 "order.close", "campaign.start", "order.autocomplete"
     */
    private String topic;
    /**
     * 业务ID：如订单ID/活动ID
     */
    private Long bizId;
    /**
     * 触发时间（毫秒时间戳）
     */
    private long actionTime;
}
