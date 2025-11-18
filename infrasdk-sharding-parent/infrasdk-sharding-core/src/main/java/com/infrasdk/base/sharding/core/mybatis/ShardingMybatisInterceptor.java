//package com.infrasdk.base.sharding.core.mybatis;
//
//import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
//import com.infrasdk.base.sharding.api.RoutingDecision;
//import com.infrasdk.base.sharding.api.ShardingContext;
//import com.infrasdk.base.sharding.core.route.RoutingEngine;
//import com.infrasdk.base.sharding.core.sql.SqlRewriter;
//import org.apache.ibatis.executor.statement.StatementHandler;
//import org.apache.ibatis.mapping.BoundSql;
//import org.apache.ibatis.plugin.*;
//
//import java.sql.Connection;
//import java.util.Properties;
//
//@Intercepts(@Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}))
//public class ShardingMybatisInterceptor implements Interceptor {
//    private final RoutingEngine routingEngine;
//    private final SqlRewriter sqlRewriter;
//
//    public ShardingMybatisInterceptor(RoutingEngine engine, SqlRewriter rewriter) {
//        this.routingEngine = engine;
//        this.sqlRewriter = rewriter;
//    }
//
//    @Override
//    public Object intercept(Invocation invocation) throws Throwable {
//        StatementHandler sh = (StatementHandler) PluginUtils.realTarget(invocation.getTarget());
//        BoundSql bs = sh.getBoundSql();
//        String sql = bs.getSql();
//
//        RoutingDecision decision = routingEngine.decide(sql, bs.getParameterObject());
//        if (!decision.isIntercepted()) {
//            return invocation.proceed();
//        }
//        // 表名改写
//        String newSql = sqlRewriter.rewrite(sql, decision.getTableMapping());
//        // 反射写回 SQL
//        java.lang.reflect.Field f = bs.getClass().getDeclaredField("sql");
//        f.setAccessible(true);
//        f.set(bs, newSql);
//        // 保存 dbKey
//        ShardingContext.put("dbKey", decision.getDbKey());
//        return invocation.proceed();
//    }
//
//    @Override
//    public Object plugin(Object target) {
//        return Plugin.wrap(target, this);
//    }
//
//    @Override
//    public void setProperties(Properties properties) {
//    }
//}

package com.infrasdk.base.sharding.core.mybatis;

import com.infrasdk.base.sharding.api.ShardingContext;
import com.infrasdk.base.sharding.core.route.RoutingEngine;
import com.infrasdk.base.sharding.core.sql.SqlRewriter;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlSource;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

@Intercepts({
        @Signature(type = Executor.class, method = "update",
                args = {MappedStatement.class, Object.class}),
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class, CacheKey.class, BoundSql.class})
})
public class ShardingMybatisInterceptor implements Interceptor {

    private final RoutingEngine engine;
    private final SqlRewriter rewriter;

    public ShardingMybatisInterceptor(RoutingEngine engine, SqlRewriter rewriter) {
        this.engine = engine;
        this.rewriter = rewriter;
    }

    /**
     * 复制 BoundSql，并把 additionalParameters 一并带上。
     */
    @SuppressWarnings("unchecked")
    private static BoundSql copyBoundSql(Configuration cfg, BoundSql old, String newSql) {
        BoundSql bs = new BoundSql(cfg, newSql, old.getParameterMappings(), old.getParameterObject());
        try {
            Field f = BoundSql.class.getDeclaredField("additionalParameters");
            f.setAccessible(true);
            Map<String, Object> oldMap = (Map<String, Object>) f.get(old);
            Map<String, Object> newMap = new HashMap<>(oldMap);
            f.set(bs, newMap);
        } catch (Exception ignore) {
        }
        return bs;
    }

    /**
     * 复制 MappedStatement 的关键信息，替换成新的 SqlSource。
     */
    private static MappedStatement copyMappedStatement(MappedStatement ms, SqlSource newSqlSource) {
        MappedStatement.Builder b = new MappedStatement.Builder(
                ms.getConfiguration(), ms.getId(), newSqlSource, ms.getSqlCommandType());
        b.resource(ms.getResource());
        b.fetchSize(ms.getFetchSize());
        b.statementType(ms.getStatementType());
        b.keyGenerator(ms.getKeyGenerator());
        if (ms.getKeyProperties() != null && ms.getKeyProperties().length > 0) {
            b.keyProperty(String.join(",", ms.getKeyProperties()));
        }
        if (ms.getKeyColumns() != null && ms.getKeyColumns().length > 0) {
            b.keyColumn(String.join(",", ms.getKeyColumns()));
        }
        b.timeout(ms.getTimeout());
        b.parameterMap(ms.getParameterMap());
        b.resultMaps(ms.getResultMaps());
        b.resultSetType(ms.getResultSetType());
        b.cache(ms.getCache());
        b.flushCacheRequired(ms.isFlushCacheRequired());
        b.useCache(ms.isUseCache());
        return b.build();
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        final Object[] args = invocation.getArgs();
        final MappedStatement ms = (MappedStatement) args[0];
        final Object paramObj = args[1];

        final BoundSql boundSql = (args.length == 6 && args[5] instanceof BoundSql)
                ? (BoundSql) args[5]
                : ms.getBoundSql(paramObj);

        final String originalSql = boundSql.getSql();

        // 用你现有的 RoutingDecision 类型（这里用 var 避免类型名不一致）
        final var decision = engine.decide(originalSql, paramObj);
        if (decision == null || decision.getDbKey() == null) {
            return invocation.proceed();
        }

        final Map<String, String> mapping = decision.getTableMapping();
        final String newSql = (mapping == null || mapping.isEmpty())
                ? originalSql
                : rewriter.rewrite(originalSql, mapping);

        final BoundSql newBs = copyBoundSql(ms.getConfiguration(), boundSql, newSql);
        final SqlSource newSqlSource = new BoundSqlSqlSource(newBs);
        final MappedStatement newMs = copyMappedStatement(ms, newSqlSource);

        args[0] = newMs;

        // 在 getConnection 之前绑定 dbKey
        ShardingContext.bindDbKey(decision.getDbKey());
        try {
            return invocation.proceed();
        } finally {
            try {
                ShardingContext.clearDbKey();
            } catch (Throwable ignore) {
            }
        }
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // no-op
    }

    /**
     * 让 SqlSource 直接返回我们改写后的 BoundSql（包含 additionalParameters）。
     */
    static class BoundSqlSqlSource implements SqlSource {
        private final BoundSql boundSql;

        BoundSqlSqlSource(BoundSql boundSql) {
            this.boundSql = boundSql;
        }

        @Override
        public BoundSql getBoundSql(Object parameterObject) {
            return boundSql;
        }
    }
}


