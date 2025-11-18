package com.infrasdk.base.toc.starter;

import com.infrasdk.base.toc.api.TocClient;
import com.infrasdk.base.toc.core.core.config.TocProperties;
import com.infrasdk.base.toc.core.core.internal.DefaultTocClient;
import com.infrasdk.base.toc.core.core.internal.RedisClock;
import com.infrasdk.base.toc.core.core.internal.TocTopicRegistry;
import com.infrasdk.base.toc.core.core.promote.TocPromoter;
import com.infrasdk.base.toc.core.core.queue.TocQueue;
import com.infrasdk.base.toc.core.core.worker.TocWorker;
import com.infrasdk.base.toc.core.mapper.TocJobMapper;
import com.infrasdk.base.toc.core.mapper.TocPromoterCursorMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;


@AutoConfiguration
@EnableConfigurationProperties(TocProperties.class)
@EnableScheduling
@MapperScan(basePackages = "com.infrasdk.base.toc.core.mapper")
public class TocAutoConfiguration {
    @Bean
    public TocTopicRegistry tocTopicRegistry(ApplicationContext ctx) {
        return new TocTopicRegistry(ctx);
    }

    @Bean
    public TocPromoter tocPromoter(TocProperties p, TocJobMapper jm, TocPromoterCursorMapper cm, TocQueue q, StringRedisTemplate redis, RedisClock clock) {
        return new TocPromoter(p, jm, cm, q, redis, clock);
    }

    @Bean
    public TocWorker tocWorker(TocProperties p, TocQueue q, TocJobMapper jm, TocTopicRegistry reg, RedisClock clock) {
        return new TocWorker(p, q, jm, reg, clock);
    }

    @Bean
    public TocClient tocClient(TocProperties p, TocJobMapper jm, TocQueue q) {
        return new DefaultTocClient(p, jm, q);
    }
}
