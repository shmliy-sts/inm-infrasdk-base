package com.infrasdk.base.sharding.jdbc.demo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


@SpringBootApplication
@MapperScan(
        basePackages = "com.infrasdk.base.sharding.jdbc.demo.mapper",
        sqlSessionFactoryRef = "sqlSessionFactory"
)
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
