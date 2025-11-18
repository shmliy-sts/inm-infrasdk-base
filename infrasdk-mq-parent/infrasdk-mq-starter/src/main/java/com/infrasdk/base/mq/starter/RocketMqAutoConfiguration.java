package com.infrasdk.base.mq.starter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.producer.MqProducer;
import com.infrasdk.base.mq.core.rocketmq.RocketMqProducer;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * RocketMQ 的自动装配：
 * <p>
 * 条件：
 * - classpath 中存在 RocketMQTemplate
 * - 配置中存在 rocketmq.name-server
 * <p>
 * 作用：
 * - 基于 RocketMQTemplate + ObjectMapper 创建一个 MqProducer 实现（RocketMqProducer）。
 * - 业务项目只需要注入 MqProducer 即可发送消息。
 */
@AutoConfiguration
@ConditionalOnClass(RocketMQTemplate.class)
@ConditionalOnProperty(prefix = "rocketmq", name = "name-server")
public class RocketMqAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "rocketMqProducer")
    public MqProducer rocketMqProducer(RocketMQTemplate rocketMQTemplate,
                                       ObjectMapper objectMapper) {
        return new RocketMqProducer(rocketMQTemplate, objectMapper);
    }

}
