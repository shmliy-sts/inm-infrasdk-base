package com.infrasdk.base.sequence.meta.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.infrasdk.base.sequence.meta.entity.SequenceDO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TableSequenceDAO {
    @Autowired
    private SequenceMapper sequenceMapper;

    public TableSequenceDAO() {
    }

    public void createSequence(SequenceDO sequenceDO) {
        this.sequenceMapper.insert(sequenceDO);
    }

    public int updSequence(String seqName, long oldValue, long newValue) {
        UpdateWrapper<SequenceDO> updateWrapper = new UpdateWrapper();
        ((UpdateWrapper) ((UpdateWrapper) updateWrapper.eq("SEQ_NAME", seqName)).eq("SEQ_VALUE", oldValue)).set("SEQ_VALUE", newValue);
        return this.sequenceMapper.update((SequenceDO) null, updateWrapper);
    }

    public int delSequence(String seqName) {
        QueryWrapper<SequenceDO> queryWrapper = new QueryWrapper();
        queryWrapper.eq("SEQ_NAME", seqName);
        return this.sequenceMapper.delete(queryWrapper);
    }

    public SequenceDO getSequence(String seqName) {
        QueryWrapper<SequenceDO> queryWrapper = new QueryWrapper();
        queryWrapper.eq("SEQ_NAME", seqName);
        return (SequenceDO) this.sequenceMapper.selectOne(queryWrapper);
    }

    public List<SequenceDO> getAll() {
        return this.sequenceMapper.selectList((Wrapper) null);
    }
}
