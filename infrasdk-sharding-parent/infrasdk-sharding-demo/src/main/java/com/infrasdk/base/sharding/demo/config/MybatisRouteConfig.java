package com.infrasdk.base.sharding.demo.config;

import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class MybatisRouteConfig {

    @Bean("sqlSessionFactory")
    public SqlSessionFactory sqlSessionFactory(
            @Qualifier("shardingRoutingDataSource") DataSource ds,
            ObjectProvider<Interceptor[]> interceptors) throws Exception {
        com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean bean =
                new com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean();
        bean.setDataSource(ds);
        Interceptor[] plugins = interceptors.getIfAvailable();
        if (plugins != null && plugins.length > 0) bean.setPlugins(plugins);
        return bean.getObject();
    }

}
