package com.infrasdk.base.sharding.jdbc.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.infrasdk.base.sharding.jdbc.demo.entity.OrderDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 业务 Mapper：演示 XML、@Select、Wrapper 三类写法的路由
 */
@Mapper
public interface OrderMapper extends BaseMapper<OrderDO> {

    /**
     * XML 方式（参数显式命名为 userId 让拦截器能解析）
     */
    List<OrderDO> selectByXml(@Param("userId") Long userId, @Param("limit") int limit);

    /**
     * 注解 SQL 方式（同样命名为 userId）
     */
    @Select("SELECT id,user_id,status,create_time FROM t_order WHERE user_id = #{userId} ORDER BY id DESC LIMIT #{limit}")
    List<OrderDO> selectByAnno(@Param("userId") Long userId, @Param("limit") int limit);
}
