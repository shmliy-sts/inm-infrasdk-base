package com.infrasdk.base.sequence.meta.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.infrasdk.base.sequence.meta.entity.SequenceDO;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface SequenceMapper extends BaseMapper<SequenceDO> {
}