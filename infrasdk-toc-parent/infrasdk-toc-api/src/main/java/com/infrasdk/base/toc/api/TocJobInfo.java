package com.infrasdk.base.toc.api;

import lombok.Data;

@Data
public class TocJobInfo {
    private Long jobId;
    private String topic;
    private Long bizId;
    private String bizType;
    private Long actionTime;
    private TocStatus status;
    private Integer retryCnt;
    private String payload;
}
