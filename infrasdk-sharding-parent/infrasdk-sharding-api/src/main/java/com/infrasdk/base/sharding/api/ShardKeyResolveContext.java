package com.infrasdk.base.sharding.api;

import java.util.Map;

public class ShardKeyResolveContext {
    private final Object paramObject;
    private final Map<String, Object> attachments;

    public ShardKeyResolveContext(Object paramObject, Map<String, Object> attachments) {
        this.paramObject = paramObject;
        this.attachments = attachments;
    }

    public Object getParamObject() {
        return paramObject;
    }

    public Map<String, Object> getAttachments() {
        return attachments;
    }
}
