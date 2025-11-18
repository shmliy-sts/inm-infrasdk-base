//package com.infrasdk.base.sharding.jdbc.core.meta.mapper;
//
//import com.baomidou.mybatisplus.core.mapper.BaseMapper;
//import com.infrasdk.base.sharding.jdbc.core.domain.ShardingHashRule;
//import org.apache.ibatis.annotations.Mapper;
//import org.apache.ibatis.annotations.Select;
//
//import java.util.List;
//
// ** 读取启用的 HASH 规则 */
//@Mapper
//public interface ShardingHashRuleMapper extends BaseMapper<ShardingHashRule> {
//    @Select("select id,rule_code,scope,mod,pad_width,enabled from sharding_hash_rule where enabled=1")
//    List<ShardingHashRule> selectEnabled();
//}
