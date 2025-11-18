//package com.infrasdk.base.sharding.jdbc.core.meta.service;
//
//import com.infrasdk.base.sharding.jdbc.core.domain.*;
//import com.infrasdk.base.sharding.jdbc.core.meta.mapper.*;
//
//import java.util.*;
//import java.util.stream.Collectors;
//
/// **
// * /** 规则元数据读取服务（不加 @Service，starter 里用 @Bean 构造） */
//public class ShardingMetaService {
//
//    private final ShardingDbInstanceMapper instanceMapper;
//    private final ShardingDbNameMapper dbNameMapper;
//    private final ShardingHashRuleMapper hashRuleMapper;
//    private final ShardingRuleMapper ruleMapper;
//
//    public ShardingMetaService(ShardingDbInstanceMapper instanceMapper,
//                               ShardingDbNameMapper dbNameMapper,
//                               ShardingHashRuleMapper hashRuleMapper,
//                               ShardingRuleMapper ruleMapper) {
//        this.instanceMapper = instanceMapper;
//        this.dbNameMapper = dbNameMapper;
//        this.hashRuleMapper = hashRuleMapper;
//        this.ruleMapper = ruleMapper;
//    }
//
//    /** /** 实例列表（enabled=1） */
//    public List<ShardingDbInstance> loadInstances() { return instanceMapper.selectEnabled(); }
//
//    /** /** 库名映射（enabled=1） */
//    public List<ShardingDbName> loadDbNames() { return dbNameMapper.selectEnabled(); }
//
//    /** /** HASH 规则：ruleCode -> 规则 */
//    public Map<String, ShardingHashRule> loadHashRules() {
//        return hashRuleMapper.selectEnabled().stream()
//                .collect(Collectors.toMap(ShardingHashRule::getRuleCode, x -> x));
//    }
//
//    /** /** 表级规则（enabled=1） */
//    public List<ShardingRuleEntity> loadShardingRules() { return ruleMapper.selectEnabled(); }
//}

package com.infrasdk.base.sharding.jdbc.core.meta.service;

import com.infrasdk.base.sharding.jdbc.core.domain.ShardingDbInstance;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingDbName;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingHashRule;
import com.infrasdk.base.sharding.jdbc.core.domain.ShardingRuleEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 这段代码的作用：
 * 以纯 JDBC（JdbcTemplate）读取规则库元数据，避免依赖 MyBatis，
 * 从而打断循环依赖链路。
 */
public class ShardingMetaService {

    private final JdbcTemplate jdbc;

    public ShardingMetaService(DataSource metaDataSource) {
        this.jdbc = new JdbcTemplate(metaDataSource);
    }

    /**
     * 从 sharding_db_instance 读取启用的实例
     */
    public List<ShardingDbInstance> loadInstances() {
        String sql = "select id,instance_name,jdbc_url,username,password,is_default,enabled "
                + "from sharding_db_instance where enabled=1";
        return jdbc.query(sql, (rs, i) -> mapInstance(rs));
    }

    /**
     * 从 sharding_db_name 读取启用的库名映射
     */
    public List<ShardingDbName> loadDbNames() {
        String sql = "select id,instance_id,ds_name,db_name,enabled from sharding_db_name where enabled=1";
        return jdbc.query(sql, (rs, i) -> mapDbName(rs));
    }

    /**
     * 从 sharding_hash_rule 读取启用的 hash 规则，转为 ruleCode->rule
     */
    public Map<String, ShardingHashRule> loadHashRules() {
        String sql = "select id,rule_code,scope,mod_value,pad_width,enabled from sharding_hash_rule where enabled=1";
        return jdbc.query(sql, (rs, i) -> mapHashRule(rs))
                .stream()
                .collect(Collectors.toMap(ShardingHashRule::getRuleCode, x -> x));
    }

    /**
     * 从 sharding_rule 读取启用的表级规则
     */
    public List<ShardingRuleEntity> loadShardingRules() {
        String sql = "select id,logic_table,db_rule_code,table_rule_code,white_listed,enabled "
                + "from sharding_rule where enabled=1";
        return jdbc.query(sql, (rs, i) -> mapTableRule(rs));
    }

    private ShardingDbInstance mapInstance(ResultSet rs) throws java.sql.SQLException {
        ShardingDbInstance o = new ShardingDbInstance();
        o.setId(rs.getLong("id"));
        o.setInstanceName(rs.getString("instance_name"));
        o.setJdbcUrl(rs.getString("jdbc_url"));
        o.setUsername(rs.getString("username"));
        o.setPassword(rs.getString("password"));
        o.setDefaultInstance(rs.getBoolean("is_default"));
        o.setEnabled(rs.getInt("enabled"));
        return o;
    }

    private ShardingDbName mapDbName(ResultSet rs) throws java.sql.SQLException {
        ShardingDbName o = new ShardingDbName();
        o.setId(rs.getLong("id"));
        o.setInstanceId(rs.getLong("instance_id"));
        o.setDsName(rs.getString("ds_name"));
        o.setDbName(rs.getString("db_name"));
        o.setEnabled(rs.getInt("enabled"));
        return o;
    }

    private ShardingHashRule mapHashRule(ResultSet rs) throws java.sql.SQLException {
        ShardingHashRule o = new ShardingHashRule();
        o.setId(rs.getLong("id"));
        o.setRuleCode(rs.getString("rule_code"));
        o.setScope(rs.getString("scope"));
        o.setMod_value(rs.getInt("mod_value"));
        o.setPadWidth(rs.getInt("pad_width"));
        o.setEnabled(rs.getInt("enabled"));
        return o;
    }

    private ShardingRuleEntity mapTableRule(ResultSet rs) throws java.sql.SQLException {
        ShardingRuleEntity o = new ShardingRuleEntity();
        o.setId(rs.getLong("id"));
        o.setLogicTable(rs.getString("logic_table"));
        o.setDbRuleCode(rs.getString("db_rule_code"));
        o.setTableRuleCode(rs.getString("table_rule_code"));
        o.setWhiteListed(rs.getInt("white_listed"));
        o.setEnabled(rs.getInt("enabled"));
        return o;
    }
}

