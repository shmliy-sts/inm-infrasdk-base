package com.infrasdk.base.sharding.jdbc.core.utils;

public final class HashUtil {
    /**
     * 黄金分割常量作为默认盐
     */
    public static final long GOLDEN_SALT = 0x9e3779b97f4a7c15L;

    private HashUtil() {
    }

    /**
     * 对 long 做一次强混淆（fmix64 变体），把高低位信息充分打散；
     * 返回非负 int（& 0x7fffffff），便于后续取模。
     */
    public static int mix32(long x) {
        long h = x;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= (h >>> 33);
        int r = (int) (h ^ (h >>> 32));
        return r & 0x7fffffff;
    }

    /**
     * 给同一个 userId 再加盐做第二次混淆，用于“表路由”，
     * 避免 DB/TABLE 两次取模高度相关（更均匀）。
     */
    public static int mix32WithSalt(long x, long salt) {
        return mix32(x ^ salt);
    }

    public static void main(String[] args) {
        long x = 10010L;
        for (int i = 0; i < 10; i++) {
            int v = mix32WithSalt(x, GOLDEN_SALT);
            System.out.println("v = " + v);
            int i1 = Math.floorMod(v, 16);
            System.out.println("i1 = " + i1);
            int i2 = Math.floorMod((int) (x & 0x7fffffff), 16);
            System.out.println("i2 = " + i2);
        }

    }
}
