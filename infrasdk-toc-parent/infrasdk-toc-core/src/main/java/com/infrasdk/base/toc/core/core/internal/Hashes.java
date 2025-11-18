package com.infrasdk.base.toc.core.core.internal;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;
import java.util.zip.CRC32;

/**
 * 槽位哈希：CRC32(jobId) % slotCount（持久化，避免扩槽漂移）
 */
public class Hashes {
    private Hashes() {
    }

    public static int slot(long jobId, int slotCount) {
        CRC32 c = new CRC32();
        c.update(Long.toString(jobId).getBytes());
        return (int) (c.getValue() % slotCount);
    }

    public static void main(String[] args) {
        long l = Instant.now().toEpochMilli() * 1000 + ThreadLocalRandom.current().nextInt(1000);
        System.out.println("l = " + l);
        int slot = slot(l, 512);
        System.out.println("slot = " + slot);
    }
}
