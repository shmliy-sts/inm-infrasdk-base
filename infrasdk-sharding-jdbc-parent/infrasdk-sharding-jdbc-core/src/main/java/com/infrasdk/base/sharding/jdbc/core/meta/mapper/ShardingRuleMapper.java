//package com.infrasdk.base.sharding.jdbc.core.meta.mapper;
//
//import com.baomidou.mybatisplus.core.mapper.BaseMapper;
//import com.infrasdk.base.sharding.jdbc.core.domain.ShardingRuleEntity;
//import org.apache.ibatis.annotations.Mapper;
//import org.apache.ibatis.annotations.Select;
//
//import java.util.List;
//
// **  读取启用的表级规则（含白名单） */
//@Mapper
//public interface ShardingRuleMapper extends BaseMapper<ShardingRuleEntity> {
//    @Select("select id,logic_table,db_rule_code,table_rule_code,white_listed,enabled from sharding_rule where enabled=1")
//    List<ShardingRuleEntity> selectEnabled();
//}
