package com.infrasdk.base.sequence.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan({"com.infrasdk.base.sequence.meta.mapper"})
public class SequenceMapperConfig {
    public SequenceMapperConfig() {
    }
}