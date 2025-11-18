package com.infrasdk.base.mq.starter.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infrasdk.base.mq.api.annotation.MqListener;
import com.infrasdk.base.mq.api.consumer.MqMessageHandler;
import com.infrasdk.base.mq.api.consumer.MqType;
import com.infrasdk.base.mq.core.common.MqMetrics;
import com.infrasdk.base.mq.starter.rocket.RocketMqListenerEndpoint;
import com.infrasdk.base.mq.starter.rocket.RocketMqSenderHolder;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.ClassUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 扫描容器中的 @MqListener + MqMessageHandler，实现自动注册消费者。
 * - 若 classpath/配置支持 RocketMQ，则注册 RocketMQ 端点
 * - 若 classpath/配置支持 Kafka，则注册 Kafka 容器
 * - 若两者都可用且 @MqListener.type=AUTO，则默认 RocketMQ 优先
 */
@Configuration
public class MqListenerRegistrar implements SmartInitializingSingleton, ApplicationContextAware {

    private final Environment env;
    private final ObjectMapper objectMapper;
    private final MqMetrics metrics;
    // Kafka 相关（可为空）
    private final ConsumerFactory<String, String> kafkaConsumerFactory;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private ApplicationContext ctx;

    public MqListenerRegistrar(Environment env,
                               ObjectMapper objectMapper,
                               MqMetrics metrics,
                               // 这些 Bean 可能不存在（业务没引入 spring-kafka）
                               ConsumerFactory<String, String> kafkaConsumerFactory,
                               KafkaTemplate<String, String> kafkaTemplate) {
        this.env = env;
        this.objectMapper = objectMapper;
        this.metrics = metrics;
        this.kafkaConsumerFactory = kafkaConsumerFactory;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.ctx = applicationContext;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Map<String, Object> beans = ctx.getBeansWithAnnotation(MqListener.class);
        if (beans.isEmpty()) return;

        boolean rocketAvailable = isRocketAvailable();
        boolean kafkaAvailable = isKafkaAvailable();

        String nameServer = env.getProperty("rocketmq.name-server");

        List<SmartLifecycle> lifecycles = new ArrayList<>();

        for (Object bean : beans.values()) {
            MqListener anno = bean.getClass().getAnnotation(MqListener.class);
            if (!(bean instanceof MqMessageHandler<?> handler)) {
                throw new IllegalStateException("@MqListener must annotate a bean implementing MqMessageHandler: " + bean.getClass());
            }

            MqType type = anno.type();
            if (type == MqType.AUTO) {
                // 默认优先 RocketMQ
                type = rocketAvailable ? MqType.ROCKETMQ : (kafkaAvailable ? MqType.KAFKA : MqType.AUTO);
            }

            switch (type) {
                case ROCKETMQ -> {
                    if (!rocketAvailable) throw new IllegalStateException("RocketMQ not available/configured");
                    // 初始化 DLQ sender（复用一个临时 producer）
                    try {
                        RocketMqSenderHolder.init(nameServer, anno.group());
                    } catch (Exception e) {
                        throw new IllegalStateException("Init RocketMQ DLQ sender failed", e);
                    }
                    RocketMqListenerEndpoint endpoint =
                            new RocketMqListenerEndpoint(nameServer, anno, handler, objectMapper, metrics);
                    // 注册成生命周期 bean，随容器启动/停止
                    ctx.getAutowireCapableBeanFactory().initializeBean(endpoint,
                            "rocketMqListenerEndpoint-" + anno.group() + "-" + anno.topic());
                    lifecycles.add(endpoint);
                }
                case KAFKA -> {
                    if (!kafkaAvailable) throw new IllegalStateException("Kafka not available/configured");
                    KafkaListenerEndpointFactory factory =
                            new KafkaListenerEndpointFactory(kafkaConsumerFactory, kafkaTemplate, objectMapper, metrics);
                    factory.createAndStart(anno, handler);
                }
                default ->
                        throw new IllegalStateException("No MQ available. Please configure rocketmq.name-server or spring.kafka.bootstrap-servers");
            }
        }
    }

    private boolean isRocketAvailable() {
        boolean hasClass = ClassUtils.isPresent("org.apache.rocketmq.client.consumer.DefaultMQPushConsumer",
                this.getClass().getClassLoader());
        String ns = env.getProperty("rocketmq.name-server");
        return hasClass && ns != null && !ns.isEmpty();
    }

    private boolean isKafkaAvailable() {
        boolean hasClass = ClassUtils.isPresent("org.springframework.kafka.core.KafkaTemplate",
                this.getClass().getClassLoader());
        String bs = env.getProperty("spring.kafka.bootstrap-servers");
        return hasClass && bs != null && !bs.isEmpty() && kafkaConsumerFactory != null && kafkaTemplate != null;
    }
}
