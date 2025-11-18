package com.infrasdk.base.sharding.jdbc.starter.config;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.infrasdk.base.sharding.jdbc.api.ShardingContext;
import com.infrasdk.base.sharding.jdbc.core.rule.RuleCache;
import org.apache.ibatis.binding.BindingException;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.apache.shardingsphere.infra.hint.HintManager;

import java.lang.reflect.Field;
import java.util.*;
import java.util.regex.Pattern;

/**
 * MyBatis 拦截器：
 * 1) 提取 userId（Map/Object/Wrapper/ThreadLocal）；
 * 2) 命中白名单表则写入 Hint；未命中走默认库。
 */
@Intercepts({
        @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
        @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class})
})
public class ShardingHintInterceptor implements Interceptor {

    private static final List<String> UID_KEYS = Arrays.asList("userId", "uid", "buyerId", "memberId");

    /**
     * 可能承载 Wrapper 的典型 key
     */
    private static final List<String> WRAPPER_KEYS = Arrays.asList(
            "ew", "wrapper", "queryWrapper", "lambdaWrapper", "lambdaQueryWrapper", "param1", "param2", "arg0"
    );

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Object[] args = invocation.getArgs();
        MappedStatement ms = (MappedStatement) args[0];
        Object parameter = args.length > 1 ? args[1] : null;
        BoundSql boundSql = ms.getBoundSql(parameter);
        String sql = boundSql.getSql();

        Long uid = tryExtractUserId(parameter);
        if (uid == null) {
            uid = tryExtractFromBoundSql(parameter, boundSql);
        }
        if (uid == null) {
            uid = ShardingContext.getUserId();
        }

        // 命中白名单表
        Set<String> hitTables = hitWhiteListTables(sql);

        HintManager hm = null;
        try {
            if (uid != null && !hitTables.isEmpty()) {
                hm = HintManager.getInstance();
                for (String logicTable : hitTables) {
                    hm.addDatabaseShardingValue(logicTable, uid);
                    hm.addTableShardingValue(logicTable, uid);
                }
            }
            return invocation.proceed();
        } finally {
            if (hm != null) {
                hm.close();
            }
        }
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
    }

    /**
     * 从 SQL 文本中匹配白名单表名（t_order / `t_order` / 带别名都兼容）
     */
    private Set<String> hitWhiteListTables(String sql) {
        if (sql == null) return Collections.emptySet();
        String norm = sql.toLowerCase(Locale.ROOT);
        Set<String> hit = new LinkedHashSet<>();
        for (String t : RuleCache.allLogicTables()) {
            Pattern p = Pattern.compile("\\b" + Pattern.quote(t.toLowerCase(Locale.ROOT)) + "\\b");
            if (p.matcher(norm).find()) {
                RuleCache.TableRule r = RuleCache.getRule(t);
                if (r != null && r.whiteListed) hit.add(t);
            }
        }
        return hit;
    }


    private Long tryExtractUserId(Object parameter) {
        if (parameter == null) return null;

        if (parameter instanceof Map<?, ?> m) {
            for (String k : UID_KEYS) {
                Long parsed = parseLong(safeMapGet(m, k));
                if (parsed != null) return parsed;
            }
            for (String wk : WRAPPER_KEYS) {
                Object w = safeMapGet(m, wk);
                Long v = extractFromWrapper(w);
                if (v != null) return v;
            }
        }


        for (String k : UID_KEYS) {
            String getter = "get" + Character.toUpperCase(k.charAt(0)) + k.substring(1);
            try {
                Object v = parameter.getClass().getMethod(getter).invoke(parameter);
                Long parsed = parseLong(v);
                if (parsed != null) return parsed;
            } catch (Exception ignore) {
            }
        }

        // 直接就是 Wrapper
        Long w = extractFromWrapper(parameter);
        return w;
    }

    /**
     * Map 安全读取：兼容 MapperMethod.ParamMap 覆盖 get() 会抛 BindingException 的行为
     */
    private Object safeMapGet(Map<?, ?> m, String key) {
        if (m == null || key == null) return null;
        try {
            return m.getOrDefault(key, null);
        } catch (BindingException ignore) {
            return null;
        }
    }

    private Long extractFromWrapper(Object wrapper) {
        if (wrapper == null) return null;
        String name = wrapper.getClass().getName();
        if (!name.startsWith("com.baomidou.mybatisplus.core.conditions")) return null;
        try {
            Field f = AbstractWrapper.class.getDeclaredField("paramNameValuePairs");
            f.setAccessible(true);
            Map<String, Object> params = (Map<String, Object>) f.get(wrapper);
            if (params != null && !params.isEmpty()) {
                for (Object v : params.values()) {
                    Long parsed = parseLong(v);
                    if (parsed != null) return parsed;
                }
            }
        } catch (Exception ignore) {
        }
        return null;
    }

    /**
     * 兜底：从 BoundSql 的 ParameterMappings 提取（支持 ew.paramNameValuePairs.*）
     */
    private Long tryExtractFromBoundSql(Object parameterObject, BoundSql boundSql) {
        if (boundSql == null) return null;
        List<ParameterMapping> mappings = boundSql.getParameterMappings();
        if (mappings == null || mappings.isEmpty()) return null;

        MetaObject metaObject = (parameterObject == null) ? null : SystemMetaObject.forObject(parameterObject);

        for (ParameterMapping pm : mappings) {
            String prop = pm.getProperty(); // 例如：ew.paramNameValuePairs.MPGENVAL1
            Object val;
            if (boundSql.hasAdditionalParameter(prop)) {
                val = boundSql.getAdditionalParameter(prop);
            } else if (metaObject != null) {
                try {
                    val = metaObject.getValue(prop);
                } catch (Exception e) {
                    val = null;
                }
            } else {
                val = null;
            }
            Long parsed = parseLong(val);
            if (parsed != null) return parsed;
        }
        return null;
    }

    /**
     * 任意对象转 Long（Number/String）
     */
    private Long parseLong(Object v) {
        if (v == null) return null;
        try {
            if (v instanceof Number n) return n.longValue();
            String s = String.valueOf(v).trim();
            if (s.isEmpty()) return null;
            if (!s.matches("-?\\d+")) return null;
            return Long.parseLong(s);
        } catch (Exception e) {
            return null;
        }
    }
}
