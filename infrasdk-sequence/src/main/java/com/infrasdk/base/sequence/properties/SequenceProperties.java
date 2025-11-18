package com.infrasdk.base.sequence.properties;

import lombok.Generated;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Service;

@Service("sequenceProperties")
@ConfigurationProperties(
        prefix = "infrasdk.sequence"
)
public class SequenceProperties implements InitializingBean {
    private static SequenceProperties instance;
    private long step = 5000L;

    public SequenceProperties() {
    }

    @Generated
    public static SequenceProperties getInstance() {
        return instance;
    }

    public void afterPropertiesSet() throws Exception {
        instance = this;
    }

    @Generated
    public long getStep() {
        return this.step;
    }

    @Generated
    public void setStep(long step) {
        this.step = step;
    }
}
