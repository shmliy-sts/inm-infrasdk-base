package com.infrasdk.base.toc.core.core.internal;


import com.infrasdk.base.toc.api.TocHandler;
import com.infrasdk.base.toc.api.TocHandlerMapping;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotationUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TocTopicRegistry {
    private final Map<String, TocHandler> handlers = new ConcurrentHashMap<>();

    public TocTopicRegistry(ApplicationContext ctx) {
        var beans = ctx.getBeansWithAnnotation(TocHandlerMapping.class);
        for (Object bean : beans.values()) {
            Class<?> target = AopUtils.getTargetClass(bean);
            TocHandlerMapping m = AnnotationUtils.findAnnotation(target, TocHandlerMapping.class);
            if (m != null && bean instanceof TocHandler h) {
                handlers.put(m.topic(), h);
            }
        }
    }

    public TocHandler get(String topic) {
        return handlers.get(topic);
    }

    public Map<String, TocHandler> all() {
        return Map.copyOf(handlers);
    }
}
