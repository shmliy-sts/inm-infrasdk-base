package com.infrasdk.base.sequence.meta;

import com.infrasdk.base.sequence.meta.entity.SequenceDO;
import com.infrasdk.base.sequence.meta.mapper.TableSequenceDAO;
import com.infrasdk.base.sequence.meta.model.SequenceHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

@Repository
public class MySqlSequenceFactory {
    private final Lock lock = new ReentrantLock();
    private Map<String, SequenceHolder> holderMap = new ConcurrentHashMap();
    @Autowired
    private TableSequenceDAO tableSequenceDAO;
    private int initRetryNum = 5;
    private int getRetryNum = 20;

    public MySqlSequenceFactory() {
    }

    private void initAll() {
    }

    public long getNextVal(String seqName) {
        SequenceHolder holder = (SequenceHolder) this.holderMap.get(seqName);
        if (holder == null) {
            long var3;
            try {
                this.lock.lock();
                holder = (SequenceHolder) this.holderMap.get(seqName);
                if (holder == null) {
                    SequenceDO bo = this.tableSequenceDAO.getSequence(seqName);
                    if (null == bo) {
                        Class var4 = MySqlSequenceFactory.class;
                        synchronized (MySqlSequenceFactory.class) {
                            if (null == bo) {
                                bo = new SequenceDO();
                                bo.setSeqName(seqName);
                                this.tableSequenceDAO.createSequence(bo);
                            }
                        }
                    }

                    holder = new SequenceHolder(this.tableSequenceDAO, bo, this.initRetryNum, this.getRetryNum);
                    holder.init();
                    this.holderMap.put(seqName, holder);
                    return holder.getNextVal();
                }

                var3 = holder.getNextVal();
            } finally {
                this.lock.unlock();
            }

            return var3;
        } else {
            return holder.getNextVal();
        }
    }
}
