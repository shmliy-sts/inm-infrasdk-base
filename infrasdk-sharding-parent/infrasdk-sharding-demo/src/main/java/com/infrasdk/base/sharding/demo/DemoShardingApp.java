package com.infrasdk.base.sharding.demo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan(basePackages = "com.infrasdk.base.sharding.demo.mapper", sqlSessionFactoryRef = "sqlSessionFactory")
public class DemoShardingApp {
    public static void main(String[] args) {
        SpringApplication.run(DemoShardingApp.class, args);
    }
}
