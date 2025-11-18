package com.infrasdk.base.mq.starter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.core.common.MqMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * MQ 通用自动装配。
 * <p>
 *  ObjectMapper ：容器中没有 ObjectMapper，则创建一个默认的，
 */
@AutoConfiguration
public class MqCommonAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper mqObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    @ConditionalOnMissingBean(MqMetrics.class)
    public MqMetrics mqMetrics(MeterRegistry registry) {
        return new MqMetrics(registry);
    }
}
