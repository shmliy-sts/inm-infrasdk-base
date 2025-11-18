package com.infrasdk.base.sequence.meta.impl;

import com.infrasdk.base.sequence.meta.MySqlSequenceFactory;
import com.infrasdk.base.sequence.meta.SequenceGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class TableSequenceGenerator implements SequenceGenerator {
    @Autowired
    private MySqlSequenceFactory mySqlSequenceFactory;

    public TableSequenceGenerator() {
    }

    public String nextVal(String seqName) {
        return Objects.toString(this.mySqlSequenceFactory.getNextVal(seqName));
    }
}
