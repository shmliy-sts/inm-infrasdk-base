//package com.infrasdk.base.sharding.jdbc.core.meta.mapper;
//
//import com.baomidou.mybatisplus.core.mapper.BaseMapper;
//import com.infrasdk.base.sharding.jdbc.core.domain.ShardingDbInstance;
//import org.apache.ibatis.annotations.Mapper;
//import org.apache.ibatis.annotations.Select;
//
//import java.util.List;
//
// ** 读取启用的实例 */
//@Mapper
//public interface ShardingDbInstanceMapper extends BaseMapper<ShardingDbInstance> {
//    @Select("select id,instance_name,jdbc_url,username,password,is_default,enabled from sharding_db_instance where enabled=1")
//    List<ShardingDbInstance> selectEnabled();
//}
