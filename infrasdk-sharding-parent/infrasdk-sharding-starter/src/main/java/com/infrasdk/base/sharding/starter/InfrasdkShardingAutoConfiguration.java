package com.infrasdk.base.sharding.starter;


import com.infrasdk.base.sharding.api.ShardKeyResolver;
import com.infrasdk.base.sharding.api.ShardingContext;
import com.infrasdk.base.sharding.core.ds.DataSourceRegistry;
import com.infrasdk.base.sharding.core.ds.ShardingRoutingDataSource;
import com.infrasdk.base.sharding.core.meta.mapper.*;
import com.infrasdk.base.sharding.core.mybatis.ShardingMybatisInterceptor;
import com.infrasdk.base.sharding.core.resolve.ResolverChain;
import com.infrasdk.base.sharding.core.route.RoutingEngine;
import com.infrasdk.base.sharding.core.rule.RuleCache;
import com.infrasdk.base.sharding.core.rule.RuleLoader;
import com.infrasdk.base.sharding.core.sql.SqlRewriter;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.ibatis.plugin.Interceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


@EnableConfigurationProperties(InfrasdkShardingProperties.class)
@AutoConfiguration(before = DataSourceAutoConfiguration.class)
@MapperScan(basePackages = "com.infrasdk.base.sharding.core.meta.mapper", sqlSessionFactoryRef = "shardingMetaSqlSessionFactory")
@ConditionalOnProperty(prefix = "infrasdk.sharding", name = "enabled", havingValue = "true", matchIfMissing = true)
public class InfrasdkShardingAutoConfiguration {


    @Bean("shardingMetaDataSource")
    public DataSource shardingMetaDataSource(InfrasdkShardingProperties props) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(props.getMetaDatasource().getJdbcUrl());
        cfg.setUsername(props.getMetaDatasource().getUsername());
        cfg.setPassword(props.getMetaDatasource().getPassword());
        cfg.setMaximumPoolSize(5);
        cfg.setPoolName("sharding-meta");
        return new HikariDataSource(cfg);
    }

    @Bean(name = "shardingMetaSqlSessionFactory")
    @ConditionalOnClass(name = "com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean")
    public Object shardingMetaSqlSessionFactoryPlus(
            @org.springframework.beans.factory.annotation.Qualifier("shardingMetaDataSource") DataSource metaDs
    ) throws Exception {
        Class<?> clazz = Class.forName("com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean");
        Object bean = clazz.getConstructor().newInstance();
        clazz.getMethod("setDataSource", javax.sql.DataSource.class).invoke(bean, metaDs);
        return bean;
    }

    @Bean(name = "shardingMetaSqlSessionFactory")
    @ConditionalOnMissingBean(name = "shardingMetaSqlSessionFactory")
    public org.mybatis.spring.SqlSessionFactoryBean shardingMetaSqlSessionFactoryPlain(
            @org.springframework.beans.factory.annotation.Qualifier("shardingMetaDataSource") DataSource metaDs
    ) {
        org.mybatis.spring.SqlSessionFactoryBean b = new org.mybatis.spring.SqlSessionFactoryBean();
        b.setDataSource(metaDs);
        return b;
    }


    /* ------------ 规则缓存与加载 -------------- */
    @Bean
    public RuleCache ruleCache() {
        return new RuleCache();
    }

    @Bean
    public RuleLoader ruleLoader(
            RuleCache cache,
            RuleMapper r,
            HashRuleMapper hr,
            ListRuleMapper lr,
            DbNameMapper dn,
            DbInstanceMapper di
    ) {
        RuleLoader loader = new RuleLoader(cache, r, hr, lr, dn, di);
        loader.loadAll();
        return loader;
    }


    /* ------------ 解析器链 -------------- */
    @Bean
    public ResolverChain resolverChain(InfrasdkShardingProperties props, ObjectProvider<ShardKeyResolver> externals) {
        List<ShardKeyResolver> rs = new ArrayList<>();
        rs.add(new ResolverChain.ParamMapResolver(props.getKeyCandidates()));
        rs.add(new ResolverChain.BeanFieldResolver(props.getKeyCandidates()));
        rs.add(new ResolverChain.ThreadLocalResolver());
        externals.orderedStream().forEach(rs::add); // 允许业务自定义
        return new ResolverChain(rs);
    }

    @Bean
    public SqlRewriter sqlRewriter() {
        return new SqlRewriter();
    }

    /* ------------ 路由引擎 -------------- */
    @Bean
    public RoutingEngine routingEngine(RuleCache cache, ResolverChain chain, SqlRewriter rewriter, InfrasdkShardingProperties props) {
        return new RoutingEngine(cache, chain, rewriter, props.isDenyMissingShardKey(), props.getFallbackDb(), props.getLogicTables());
    }

    /* ------------ 动态数据源（业务库） -------------- */
    @Bean
    public DataSourceRegistry dataSourceRegistry(RuleCache cache) {
        return new DataSourceRegistry(cache);
    }

    @Bean("shardingRoutingDataSource")
    @Primary
    @org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean(name = "shardingRoutingDataSource")
    public DataSource shardingRoutingDataSource(DataSourceRegistry registry) {
        return new ShardingRoutingDataSource(registry, null);
    }


    /* ------------ MyBatis 插件（SQL 改写 + dbKey 绑定） -------------- */
    @Bean
    public Interceptor shardingMybatisInterceptor(RoutingEngine engine, SqlRewriter rewriter) {
        return new ShardingMybatisInterceptor(engine, rewriter);
    }

    /* ------------ 可选：请求结束清理上下文（Web 场景） -------------- */

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnClass(name = "org.springframework.web.filter.OncePerRequestFilter")
    public org.springframework.web.filter.OncePerRequestFilter shardingContextCleanupFilter() {
        return new org.springframework.web.filter.OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain filterChain)
                    throws IOException, ServletException {
                try {
                    String uid = request.getHeader("X-UID");
                    if (uid != null && !uid.isEmpty()) {
                        ShardingContext.setUserId(uid);
                    }
                    filterChain.doFilter(request, response);
                } finally {
                    ShardingContext.clear();
                }
            }
        };
    }

    @Bean("shardingMetaSqlSessionTemplate")
    public org.mybatis.spring.SqlSessionTemplate shardingMetaSqlSessionTemplate(
            @org.springframework.beans.factory.annotation.Qualifier("shardingMetaSqlSessionFactory")
            org.apache.ibatis.session.SqlSessionFactory f) {
        return new org.mybatis.spring.SqlSessionTemplate(f);
    }

}
