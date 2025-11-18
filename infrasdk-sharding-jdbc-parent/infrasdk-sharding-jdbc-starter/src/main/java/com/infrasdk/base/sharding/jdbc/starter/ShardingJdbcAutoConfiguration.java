package com.infrasdk.base.sharding.jdbc.starter;

import com.infrasdk.base.sharding.jdbc.core.algo.DbHintShardingAlgorithm;
import com.infrasdk.base.sharding.jdbc.core.algo.TableHintShardingAlgorithm;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingDbInstance;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingDbName;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingHashRule;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingRuleEntity;
import com.infrasdk.base.sharding.jdbc.core.meta.service.ShardingMetaService;
import com.infrasdk.base.sharding.jdbc.core.rule.RuleCache;
import com.infrasdk.base.sharding.jdbc.starter.config.InfrasdkShardingProperties;
import com.infrasdk.base.sharding.jdbc.starter.config.ShardingHintInterceptor;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.shardingsphere.driver.api.ShardingSphereDataSourceFactory;
import org.apache.shardingsphere.infra.algorithm.core.config.AlgorithmConfiguration;
import org.apache.shardingsphere.sharding.api.config.ShardingRuleConfiguration;
import org.apache.shardingsphere.sharding.api.config.rule.ShardingTableRuleConfiguration;
import org.apache.shardingsphere.sharding.api.config.strategy.sharding.HintShardingStrategyConfiguration;
import org.apache.shardingsphere.single.config.SingleRuleConfiguration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Starter 自动装配：
 * - 构造 metaDataSource / ShardingMetaService；
 * - 加载规则并填充 RuleCache；
 * - 以 CLASS_BASED + HINT 配置分片算法；
 * - 通过 SingleRuleConfiguration 指定“未分片表默认数据源”；
 * - 暴露 @Primary ShardingSphere DataSource 与 MyBatis 拦截器。
 */

@AutoConfiguration
@EnableConfigurationProperties(InfrasdkShardingProperties.class)
@ConditionalOnClass(ShardingSphereDataSourceFactory.class)
public class ShardingJdbcAutoConfiguration {


//      /**
//       *  从 spring.datasource.* 读取数据源配置，用于创建规则元库的 DataSourceProperties。
//       */
//    @Bean
//    @ConfigurationProperties("spring.datasource")
//    public DataSourceProperties metaDataSourceProperties() {
//        return new DataSourceProperties();
//    }


    /**
     * 基于 spring.datasource.* 创建 metaDataSource
     * 连接信息与业务库一致，你只需要保证规则表建在同一个库即可。
     */
    @Bean(name = "metaDataSource")
    public DataSource metaDataSource(DataSourceProperties metaDataSourceProperties) {
        com.zaxxer.hikari.HikariDataSource ds = metaDataSourceProperties
                .initializeDataSourceBuilder()
                .type(com.zaxxer.hikari.HikariDataSource.class)
                .build();
        ds.setMaximumPoolSize(5);
        ds.setPoolName("meta-ds");
        return ds;
    }


    @Bean
    public com.infrasdk.base.sharding.jdbc.core.meta.service.ShardingMetaService shardingMetaService(
            @Qualifier("metaDataSource") DataSource metaDataSource) {
        return new com.infrasdk.base.sharding.jdbc.core.meta.service.ShardingMetaService(metaDataSource);
    }

    /**
     * 主 DataSource：4 库 16 表 + 未白名单走默认库
     */
    @Bean
    @Primary
    public DataSource shardingSphereDataSource(InfrasdkShardingProperties props,
                                               ShardingMetaService meta) throws Exception {

        //  读取实例 / 库映射
        List<ShardingDbInstance> instances = meta.loadInstances();
        Map<Long, ShardingDbInstance> instById =
                instances.stream().collect(Collectors.toMap(ShardingDbInstance::getId, x -> x));
        List<ShardingDbName> dbNames = meta.loadDbNames();

        //  组装真实数据源 dsName -> HikariDataSource，并确定默认库
        Map<String, DataSource> dsMap = new LinkedHashMap<>();
        String defaultDs = null;
        for (ShardingDbName db : dbNames) {
            ShardingDbInstance inst = instById.get(db.getInstanceId());
            if (inst == null) continue;

            HikariDataSource ds = new HikariDataSource();
            String url = inst.getJdbcUrl();
            if (!url.endsWith("/" + db.getDbName())) {
                url = (url.endsWith("/") ? url : url + "/") + db.getDbName();
            }
            ds.setJdbcUrl(url);
            ds.setUsername(inst.getUsername());
            ds.setPassword(inst.getPassword());
            ds.setPoolName(db.getDsName());
            dsMap.put(db.getDsName(), ds);

            if (inst.isDefaultInstance() && defaultDs == null) {
                /**  选择第一个“默认实例”的库作为默认数据源名 */
                defaultDs = db.getDsName();
            }
        }
        if (defaultDs == null && !dsMap.isEmpty()) {
            /**  如果没标默认实例，就取第一个 dsName */
            defaultDs = dsMap.keySet().iterator().next();
        }
        RuleCache.setDefaultDataSourceName(defaultDs);

        //  把元规则加载进 RuleCache（白名单 + 模数 + 后缀宽度）
        Map<String, ShardingHashRule> hashRules = meta.loadHashRules();
        for (ShardingRuleEntity r : meta.loadShardingRules()) {
            ShardingHashRule dbHash = hashRules.get(r.getDbRuleCode());
            ShardingHashRule tbHash = hashRules.get(r.getTableRuleCode());
            if (dbHash == null || tbHash == null) continue;
            int pad = (tbHash.getPadWidth() == null || tbHash.getPadWidth() < 1) ? 1 : tbHash.getPadWidth();
            RuleCache.putRule(r.getLogicTable(),
                    new RuleCache.TableRule(dbHash.getMod_value(), tbHash.getMod_value(), pad, r.isWhiteListed()));
        }

        //  组装 Sharding 规则（使用 AlgorithmConfiguration + HINT）
        ShardingRuleConfiguration ruleCfg = new ShardingRuleConfiguration();

        /**  注册“类实现”的 Hint 算法（DB/TABLE 共用 CLASS_BASED） */
        Properties dbProps = new Properties();
        dbProps.setProperty("strategy", "HINT");
        dbProps.setProperty("compat.keepLegacy", "false");// 灰度
        dbProps.setProperty("on-missing-hint", "FAIL");
        dbProps.setProperty("algorithmClassName", DbHintShardingAlgorithm.class.getName());
        Properties tblProps = new Properties();
        tblProps.setProperty("strategy", "HINT");
        tblProps.setProperty("compat.keepLegacy", "false");
        tblProps.setProperty("on-missing-hint", "FAIL");
        tblProps.setProperty("algorithmClassName", TableHintShardingAlgorithm.class.getName());

        String DB_ALG = "DB_HINT_ALG";
        String TBL_ALG = "TBL_HINT_ALG";
        ruleCfg.getShardingAlgorithms().put(DB_ALG, new AlgorithmConfiguration("CLASS_BASED", dbProps));
        ruleCfg.getShardingAlgorithms().put(TBL_ALG, new AlgorithmConfiguration("CLASS_BASED", tblProps));

        /**  默认分片策略也走 Hint（以便拦截器注入 Hint 时对所有分片表生效） */
        ruleCfg.setDefaultDatabaseShardingStrategy(new HintShardingStrategyConfiguration(DB_ALG));
        ruleCfg.setDefaultTableShardingStrategy(new HintShardingStrategyConfiguration(TBL_ALG));

        // 为每个白名单表声明 actualDataNodes：ds_*.t_xxx_00..15
        List<String> sortedDs = new ArrayList<>(dsMap.keySet());
        Collections.sort(sortedDs);
        for (String logicTable : RuleCache.allLogicTables()) {
            RuleCache.TableRule tr = RuleCache.getRule(logicTable);
            if (tr == null || !tr.whiteListed) continue;

            List<String> nodes = new ArrayList<>(sortedDs.size() * tr.tableMod);
            for (String dsName : sortedDs) {
                for (int i = 0; i < tr.tableMod; i++) {
                    nodes.add(dsName + "." + logicTable + "_" + String.format("%0" + tr.padWidth + "d", i));
                }
            }
            ShardingTableRuleConfiguration tblCfg =
                    new ShardingTableRuleConfiguration(logicTable, String.join(",", nodes));
            tblCfg.setDatabaseShardingStrategy(new HintShardingStrategyConfiguration(DB_ALG));
            tblCfg.setTableShardingStrategy(new HintShardingStrategyConfiguration(TBL_ALG));
            ruleCfg.getTables().add(tblCfg);
        }

        /** -------------------------------------------
         *  指定“未分片表默认数据源”：
         *    需通过 SingleRuleConfiguration#setDefaultDataSource
         *    来声明；不再是 ShardingRuleConfiguration 的属性。
         * ------------------------------------------- */
        SingleRuleConfiguration single = new SingleRuleConfiguration();
        single.setDefaultDataSource(defaultDs);   /** 未在白名单中的表与 SQL -> 走这个默认库 */

        //  全局属性
        Properties props0 = new Properties();
        props0.setProperty("sql-show", String.valueOf(props.isSqlShow()));
        props0.setProperty("check-table-metadata-enabled", "false");

        /** 参工厂方法仍可用：Map, Collection<RuleConfiguration>, Properties */
        return ShardingSphereDataSourceFactory.createDataSource(
                dsMap,
                Arrays.asList(ruleCfg, single),   /** 传入 Sharding + Single 两种规则 */
                props0
        );
    }

    /**
     * 注册 MyBatis 拦截器：解析 userId -> 注入 Hint（DB/TBL）
     */
    @Bean
    public ShardingHintInterceptor shardingHintInterceptor() {
        return new ShardingHintInterceptor();
    }
}
