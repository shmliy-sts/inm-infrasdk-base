package com.infrasdk.base.sharding.jdbc.core.algo;

import com.infrasdk.base.sharding.jdbc.core.rule.RuleCache;
import com.infrasdk.base.sharding.jdbc.core.utils.HashUtil;
import org.apache.shardingsphere.sharding.api.sharding.hint.HintShardingAlgorithm;
import org.apache.shardingsphere.sharding.api.sharding.hint.HintShardingValue;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DB 级 Hint 算法：uid % dbMod -> 选中数据源
 * <p> 库路由：uid % dbMod -> 匹配数据源
 */
public final class DbHintShardingAlgorithm implements HintShardingAlgorithm<Long> {

    /**
     * 缺 Hint 时：FAIL=抛错；ALL=返回可选集合(广播)
     */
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
        /** 先“扰动哈希”，再取模；如需回退，兼容走旧逻辑 */
        final int dbMod = rule.dbMod;

        int idx;
        if (keepLegacy) {
            idx = Math.floorMod((int) (uid & 0x7fffffff), dbMod);
        } else {
            int h = HashUtil.mix32(uid);
            idx = Math.floorMod(h, dbMod);
        }

        /** 优先按“末尾数字 = idx”匹配（对 ds 命名如 order_0..3 更稳） */
        Pattern tailNum = Pattern.compile(".*_(\\d+)$");
        for (String name : availableTargetNames) {
            Matcher m = tailNum.matcher(name);
            if (m.matches()) {
                try {
                    int n = Integer.parseInt(m.group(1));
                    if (n == idx) {
                        return Collections.singletonList(name);
                    }
                } catch (NumberFormatException ignore) {
                }
            }
        }

        /** 字典序排序 + 下标挑选，避免因命名差异导致空路由 */
        List<String> sorted = new ArrayList<>(availableTargetNames);
        Collections.sort(sorted);
        String chosen = sorted.get(Math.min(idx, sorted.size() - 1));
        return Collections.singletonList(chosen);
//        int idx = (int) Math.floorMod(uid, rule.dbMod);
//
//        List<String> sorted = new ArrayList<>(availableTargetNames);
//        Collections.sort(sorted);
//        String chosen = sorted.get(Math.min(idx, sorted.size() - 1));
//        return Collections.singletonList(chosen);
    }

    @Override
    public String getType() {
        return "DB_HINT";
    }

    private enum MissingPolicy {FAIL, ALL}
}
