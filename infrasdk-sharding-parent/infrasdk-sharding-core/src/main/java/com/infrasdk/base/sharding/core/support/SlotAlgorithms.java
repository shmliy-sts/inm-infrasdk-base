package com.infrasdk.base.sharding.core.support;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

public final class SlotAlgorithms {
    private SlotAlgorithms() {
    }

    public static long crc32(Object key) {
        CRC32 c = new CRC32();
        c.update(String.valueOf(key).getBytes(StandardCharsets.UTF_8));
        return c.getValue();
    }
}
