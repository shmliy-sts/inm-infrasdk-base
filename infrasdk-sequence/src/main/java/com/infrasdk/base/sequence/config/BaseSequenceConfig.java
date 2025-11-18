package com.infrasdk.base.sequence.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;


@ComponentScan({"com.infrasdk.base.sequence"})
@AutoConfiguration
public class BaseSequenceConfig {
    public BaseSequenceConfig() {
    }
}