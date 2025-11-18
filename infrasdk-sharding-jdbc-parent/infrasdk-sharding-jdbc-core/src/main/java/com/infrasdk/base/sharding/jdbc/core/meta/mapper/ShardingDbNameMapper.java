//package com.infrasdk.base.sharding.jdbc.core.meta.mapper;
//
//import com.baomidou.mybatisplus.core.mapper.BaseMapper;
//import com.infrasdk.base.sharding.jdbc.core.domain.ShardingDbName;
//import org.apache.ibatis.annotations.Mapper;
//import org.apache.ibatis.annotations.Select;
//
//import java.util.List;
//
//** 读取启用的库名映射 */
//@Mapper
//public interface ShardingDbNameMapper extends BaseMapper<ShardingDbName> {
//    @Select("select id,instance_id,ds_name,db_name,enabled from sharding_db_name where enabled=1")
//    List<ShardingDbName> selectEnabled();
//}
