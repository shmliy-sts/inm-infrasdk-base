package com.infrasdk.base.toc.api;

import java.lang.annotation.*;


@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface TocHandlerMapping {
    // 该 Handler 绑定的 Topic
    String topic();
}
