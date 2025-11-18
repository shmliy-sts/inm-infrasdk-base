package com.infrasdk.base.sharding.core.resolve;

import com.infrasdk.base.sharding.api.ShardKeyResolveContext;
import com.infrasdk.base.sharding.api.ShardKeyResolver;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ResolverChain {
    private final List<ShardKeyResolver> resolvers = new ArrayList<>();

    public ResolverChain(List<ShardKeyResolver> rs) {
        if (rs != null) resolvers.addAll(rs);
    }

    public Optional<Object> resolve(ShardKeyResolveContext ctx) {
        for (ShardKeyResolver r : resolvers) {
            Optional<Object> v = r.resolveShardKey(ctx);
            if (v.isPresent()) return v;
        }
        return Optional.empty();
    }


    public static class ParamMapResolver implements ShardKeyResolver {
        private final List<String> keys;             // 例如 ["userId","uid","customerId"]
        private final List<String> keysWithSnake;    // 自动加 ["user_id","uid","customer_id"]

        public ParamMapResolver(List<String> keys) {
            this.keys = (keys == null) ? List.of() : keys;
            List<String> all = new ArrayList<>(this.keys.size() * 2);
            for (String k : this.keys) {
                all.add(k);
                all.add(toSnake(k));
            }
            this.keysWithSnake = all;
        }

        private static Object safeGet(Map<?, ?> m, String k) {
            try {
                return m.get(k);
            } catch (Throwable ignore) {
                return null;
            } // 避免 ParamMap 抛 BindingException
        }

        private static Object fromWrapperOrPojo(Object obj, List<String> keys) {
            if (obj == null) return null;

            // a) MyBatis-Plus Wrapper（反射，避免强依赖）
            //    先看 SQL 片段是否提到 user_id，再从 paramNameValuePairs 拿“最后一个值”（eq 的 ? 对应这个值）
            try {
                // wrapper.getSqlSegment()
                String seg = null;
                try {
                    var mSeg = obj.getClass().getMethod("getSqlSegment");
                    seg = String.valueOf(mSeg.invoke(obj));
                } catch (NoSuchMethodException ignore) {
                }

                boolean mentionsKey = false;
                if (seg != null) {
                    for (String k : keys) {
                        if (seg.contains(k)) {
                            mentionsKey = true;
                            break;
                        }
                    }
                }

                // wrapper.getParamNameValuePairs()
                var mPairs = obj.getClass().getMethod("getParamNameValuePairs");
                Object pairsObj = mPairs.invoke(obj);
                if (pairsObj instanceof Map<?, ?> pairs && !pairs.isEmpty()) {
                    if (mentionsKey || pairs.size() == 1) {
                        // 取最后一个值（eq("user_id", ?) 常见场景可命中）
                        Object last = null;
                        for (Object v : pairs.values()) last = v;
                        if (last != null) return last;
                    }
                }

                // wrapper.getEntity() → 从实体取 userId 字段/Getter
                var mEntity = obj.getClass().getMethod("getEntity");
                Object entity = mEntity.invoke(obj);
                Object v = fromPojo(entity, keys);
                if (v != null) return v;
            } catch (NoSuchMethodException ignore) {
                // 不是 Wrapper，继续 POJO
            } catch (Throwable ignore) {
                // 反射失败直接忽略
            }

            // b) 普通 POJO
            return fromPojo(obj, keys);
        }

        private static Object fromPojo(Object bean, List<String> keys) {
            if (bean == null) return null;
            Class<?> c = bean.getClass();
            for (String k : keys) {
                // getter
                String getter = "get" + Character.toUpperCase(k.charAt(0)) + k.substring(1);
                try {
                    var m = c.getMethod(getter);
                    Object v = m.invoke(bean);
                    if (v != null) return v;
                } catch (NoSuchMethodException ignore) {
                } catch (Throwable ignore) {
                }
                // field
                try {
                    var f = c.getDeclaredField(k);
                    f.setAccessible(true);
                    Object v = f.get(bean);
                    if (v != null) return v;
                } catch (NoSuchFieldException ignore) {
                } catch (Throwable ignore) {
                }
            }
            return null;
        }

        private static String toSnake(String camel) {
            StringBuilder sb = new StringBuilder(camel.length() + 4);
            for (char ch : camel.toCharArray()) {
                if (Character.isUpperCase(ch)) sb.append('_').append(Character.toLowerCase(ch));
                else sb.append(ch);
            }
            return sb.toString();
        }

        @Override
        @SuppressWarnings("unchecked")
        public Optional<Object> resolveShardKey(ShardKeyResolveContext ctx) {
            Object p = ctx.getParamObject();
            if (!(p instanceof Map<?, ?> map)) return Optional.empty();

            // 1) 顶层 Map 命中（@Param("userId") 或自己传 Map）
            for (String k : keysWithSnake) {
                if (map.containsKey(k)) {
                    Object v = safeGet(map, k);
                    if (v != null) return Optional.of(v);
                }
            }

            // 2) 常见参数名（MyBatis）：param1/arg0/param2/arg1/ew
            Object[] poss = {
                    map.containsKey("param1") ? safeGet(map, "param1") : null,
                    map.containsKey("arg0") ? safeGet(map, "arg0") : null,
                    map.containsKey("param2") ? safeGet(map, "param2") : null,
                    map.containsKey("arg1") ? safeGet(map, "arg1") : null,
                    map.containsKey("ew") ? safeGet(map, "ew") : null
            };
            for (Object o : poss) {
                Object v = fromWrapperOrPojo(o, keysWithSnake);
                if (v != null) return Optional.of(v);
            }

            // 3) 兜底：遍历所有值
            for (Object v : map.values()) {
                Object r = fromWrapperOrPojo(v, keysWithSnake);
                if (r != null) return Optional.of(r);
            }
            return Optional.empty();
        }
    }


    public static class BeanFieldResolver implements ShardKeyResolver {
        private final List<String> fields;

        public BeanFieldResolver(List<String> fields) {
            this.fields = fields == null ? List.of("userId", "uid", "customerId") : fields;
        }

        public Optional<Object> resolveShardKey(ShardKeyResolveContext ctx) {
            Object p = ctx.getParamObject();
            if (p == null) return Optional.empty();
            if (p instanceof Map) return Optional.empty();
            Class<?> c = p.getClass();
            for (String f : fields) {
                try {
                    Field field = c.getDeclaredField(f);
                    field.setAccessible(true);
                    Object v = field.get(p);
                    if (v != null) return Optional.of(v);
                } catch (NoSuchFieldException ignore) {
                } catch (IllegalAccessException ignore) {
                }
            }
            return Optional.empty();
        }
    }

    public static class ThreadLocalResolver implements ShardKeyResolver {
        public Optional<Object> resolveShardKey(ShardKeyResolveContext ctx) {
            Object v = ctx.getAttachments().get("ctx.userId");
            if (v != null) return Optional.of(v);
            return Optional.empty();
        }
    }
}
