package com.infrasdk.base.mq.starter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.producer.MqProducer;
import com.infrasdk.base.mq.core.kafka.KafkaMqProducer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Kafka 的自动装配：
 * <p>
 * 条件：
 * - classpath 中存在 KafkaTemplate
 * - 配置中存在 spring.kafka.bootstrap-servers
 * <p>
 * 作用：
 * - 基于 KafkaTemplate + ObjectMapper 创建一个 MqProducer 实现（KafkaMqProducer）。
 */
@AutoConfiguration
@ConditionalOnClass(KafkaTemplate.class)
@ConditionalOnProperty(prefix = "spring.kafka", name = "bootstrap-servers")
public class KafkaMqAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "kafkaMqProducer")
    public MqProducer kafkaMqProducer(KafkaTemplate<String, String> kafkaTemplate,
                                      ObjectMapper objectMapper) {
        return new KafkaMqProducer(kafkaTemplate, objectMapper);
    }

}
