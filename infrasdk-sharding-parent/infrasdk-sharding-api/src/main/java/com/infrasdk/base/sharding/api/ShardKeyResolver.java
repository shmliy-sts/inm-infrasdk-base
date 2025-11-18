package com.infrasdk.base.sharding.api;

import java.util.Optional;

public interface ShardKeyResolver {
    Optional<Object> resolveShardKey(ShardKeyResolveContext ctx);
}
