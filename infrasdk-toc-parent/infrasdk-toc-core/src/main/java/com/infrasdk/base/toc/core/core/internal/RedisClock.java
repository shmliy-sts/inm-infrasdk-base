package com.infrasdk.base.toc.core.core.internal;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RedisClock {

    private final StringRedisTemplate redis;

    private static String toStringUtf8(Object o) {
        if (o instanceof byte[] b) {
            return new String(b, StandardCharsets.UTF_8);
        }
        return String.valueOf(o);
    }

    /**
     * 使用 Redis TIME 作为统一时钟（毫秒）；失败时回退到 System.currentTimeMillis()
     */
    public long now() {
        Long ts = redis.execute((RedisCallback<Long>) connection -> {
            Object raw = connection.execute("TIME"); // 返回通常是 List<byte[]>{ seconds, microseconds }
            if (raw instanceof List<?> list && list.size() >= 2) {
                Object secObj = list.get(0);
                Object usecObj = list.get(1);
                long sec = Long.parseLong(toStringUtf8(secObj));
                long usec = Long.parseLong(toStringUtf8(usecObj));
                return sec * 1000L + (usec / 1000L);
            }
            return null; // 回退
        });
        return ts != null ? ts : System.currentTimeMillis();
    }
}
