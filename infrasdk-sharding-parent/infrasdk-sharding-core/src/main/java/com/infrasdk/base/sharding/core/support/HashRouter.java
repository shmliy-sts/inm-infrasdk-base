package com.infrasdk.base.sharding.core.support;

public final class HashRouter {
    private HashRouter() {
    }

    public static int evalDbIndex(long slot, int dbMod) {
        return (int) (slot % dbMod);
    }

    public static int evalTableIndex(long slot, int tblMod) {
        return (int) (slot % tblMod);
    }
}
