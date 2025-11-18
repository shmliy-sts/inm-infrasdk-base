package com.infrasdk.base.sharding.jdbc.core.algo;

import com.infrasdk.base.sharding.jdbc.core.rule.RuleCache;
import com.infrasdk.base.sharding.jdbc.core.utils.HashUtil;
import org.apache.shardingsphere.sharding.api.sharding.hint.HintShardingAlgorithm;
import org.apache.shardingsphere.sharding.api.sharding.hint.HintShardingValue;

import java.util.Collection;
import java.util.Collections;
import java.util.Properties;

/**
 * TABLE 级 Hint 算法：uid % tableMod -> 匹配后缀 _00.._15
 * <p> 表路由：uid % tableMod -> 匹配数据表
 */
public final class TableHintShardingAlgorithm implements HintShardingAlgorithm<Long> {

    private MissingPolicy onMissingHint = MissingPolicy.FAIL;
    private boolean keepLegacy = false;

    @Override
    public void init(Properties props) {
        if (props == null) return;
        keepLegacy = Boolean.parseBoolean(props.getProperty("compat.keepLegacy", "false"));
        String p = props.getProperty("on-missing-hint", "FAIL");
        try {
            onMissingHint = MissingPolicy.valueOf(p.trim().toUpperCase());
        } catch (Exception ignore) {
        }
    }

    @Override
    public Collection<String> doSharding(Collection<String> availableTargetNames,
                                         HintShardingValue<Long> shardingValue) {
        if (availableTargetNames == null || availableTargetNames.isEmpty()) return availableTargetNames;

        String logicTable = shardingValue.getLogicTableName();
        RuleCache.TableRule rule = RuleCache.getRule(logicTable);
        if (rule == null) return availableTargetNames;

        Collection<Long> values = shardingValue.getValues();
        if (values == null || values.isEmpty()) {
            if (onMissingHint == MissingPolicy.ALL) return availableTargetNames;
            throw new IllegalStateException("Missing hint userId for logicTable=" + logicTable);
        }

        long uid = values.iterator().next();
        final int tableMod = rule.tableMod;
        final int padWidth = rule.padWidth;
        int idx;
        if (keepLegacy) {
            idx = Math.floorMod((int) (uid & 0x7fffffff), tableMod);
        } else {
            int h2 = HashUtil.mix32WithSalt(uid, HashUtil.GOLDEN_SALT);
            idx = Math.floorMod(h2, tableMod);
        }

        String targetSuffix = (padWidth <= 1)
                ? String.valueOf(idx)
                : String.format("%0" + padWidth + "d", idx);

        /** 精确匹配：_9 或 _09 风格都尽量兼容 */
        for (String actual : availableTargetNames) {
            if (actual.endsWith("_" + targetSuffix)) {
                return Collections.singletonList(actual);
            }
        }
        // 如果表是两位后缀而 padWidth=1，则尝试补零再找
        String altSuffix = (padWidth <= 1) ? String.format("%02d", idx) : String.valueOf(idx);
        for (String actual : availableTargetNames) {
            if (actual.endsWith("_" + altSuffix)) {
                return Collections.singletonList(actual);
            }
        }
        // 找不到就返回所有，交给上层报错，避免误路由
        return availableTargetNames;

//        int suffix = (int) Math.floorMod(uid, rule.tableMod);
//        String targetSuffix = String.format("%0" + rule.padWidth + "d", suffix);
//
//        for (String actual : availableTargetNames) {
//            if (actual.endsWith("_" + targetSuffix)) return Collections.singletonList(actual);
//        }
//        return availableTargetNames;
    }

    @Override
    public String getType() {
        return "TBL_HINT";
    }

    private enum MissingPolicy {FAIL, ALL}
}
