package com.infrasdk.base.toc.api;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TocJobContext {
    private long jobId;
    private String topic;
    private long bizId;
    private long actionTime;
}
