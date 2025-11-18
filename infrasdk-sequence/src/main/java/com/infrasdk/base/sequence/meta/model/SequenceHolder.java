package com.infrasdk.base.sequence.meta.model;

import com.infrasdk.base.sequence.meta.entity.SequenceDO;
import com.infrasdk.base.sequence.meta.mapper.TableSequenceDAO;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;


public class SequenceHolder {
    private final Lock lock = new ReentrantLock();
    private String seqName;
    private TableSequenceDAO sequenceDAO;
    private SequenceDO sequenceBo;
    private SequenceRange sequenceRange;
    private volatile boolean isInitialize = false;
    private int initRetryNum;
    private int getRetryNum;

    public SequenceHolder(TableSequenceDAO sequenceDAO, SequenceDO sequenceBo, int initRetryNum, int getRetryNum) {
        this.sequenceDAO = sequenceDAO;
        this.sequenceBo = sequenceBo;
        this.initRetryNum = initRetryNum;
        this.getRetryNum = getRetryNum;
        if (sequenceBo != null) {
            this.seqName = sequenceBo.getSeqName();
        }

    }

    public void init() {
        if (this.isInitialize) {
            throw new RuntimeException("[" + this.seqName + "] the MysqlSequenceHolder has inited");
        } else if (this.sequenceDAO == null) {
            throw new RuntimeException("[" + this.seqName + "] the sequenceDao is null");
        } else if (this.seqName != null && this.seqName.trim().length() != 0) {
            if (this.sequenceBo == null) {
                throw new RuntimeException("[" + this.seqName + "] the sequenceBo is null");
            } else if (!this.sequenceBo.validate()) {
                String var10002 = this.seqName;
                throw new RuntimeException("[" + var10002 + "] the sequenceBo validate fail. BO:" + String.valueOf(this.sequenceBo));
            } else {
                try {
                    this.initSequenceRecord(this.sequenceBo);
                } catch (RuntimeException var2) {
                    RuntimeException e = var2;
                    throw e;
                }

                this.isInitialize = true;
            }
        } else {
            throw new RuntimeException("[" + this.seqName + "] the sequenceName is null");
        }
    }

    public long getNextVal() {
        if (!this.isInitialize) {
            throw new RuntimeException("[" + this.seqName + "] the MysqlSequenceHolder not inited");
        } else if (this.sequenceRange == null) {
            throw new RuntimeException("[" + this.seqName + "] the sequenceRange is null");
        } else {
            long curValue = this.sequenceRange.getAndIncrement();
            if (curValue == -1L) {
                try {
                    this.lock.lock();
                    curValue = this.sequenceRange.getAndIncrement();
                    if (curValue != -1L) {
                        long var3 = curValue;
                        return var3;
                    }

                    this.sequenceRange = this.retryRange();
                    curValue = this.sequenceRange.getAndIncrement();
                } finally {
                    this.lock.unlock();
                }
            }

            return curValue;
        }
    }

    private void initSequenceRecord(SequenceDO sequenceBo) {
        for (int i = 1; i < this.initRetryNum; ++i) {
            SequenceDO curBo = this.sequenceDAO.getSequence(sequenceBo.getSeqName());
            if (curBo == null) {
                throw new RuntimeException("[" + this.seqName + "] the current sequenceBo is null");
            }

            if (!curBo.validate()) {
                throw new RuntimeException("[" + this.seqName + "] the current sequenceBo validate fail");
            }

            long newValue = curBo.getSeqValue() + curBo.getStep();
            if (!this.checkCurrentValue(newValue, curBo)) {
                newValue = this.resetCurrentValue(curBo);
            }

            int result = this.sequenceDAO.updSequence(sequenceBo.getSeqName(), curBo.getSeqValue(), newValue);
            if (result > 0) {
                this.sequenceRange = new SequenceRange(curBo.getSeqValue(), newValue - 1L);
                curBo.setSeqValue(newValue);
                this.sequenceBo = curBo;
                return;
            }
        }

        throw new RuntimeException("[" + this.seqName + "] sequenceBo update error");
    }

    private boolean checkCurrentValue(long curValue, SequenceDO curBo) {
        return curValue > curBo.getMinValue() && curValue <= curBo.getMaxValue();
    }

    private long resetCurrentValue(SequenceDO curBo) {
        return curBo.getMinValue();
    }

    private SequenceRange retryRange() {
        for (int i = 1; i < this.getRetryNum; ++i) {
            SequenceDO curBo = this.sequenceDAO.getSequence(this.sequenceBo.getSeqName());
            if (curBo == null) {
                throw new RuntimeException("[" + this.seqName + "] the current sequenceBo is null");
            }

            if (!curBo.validate()) {
                throw new RuntimeException("[" + this.seqName + "] the current sequenceBo validate fail");
            }

            long newValue = curBo.getSeqValue() + curBo.getStep();
            if (!this.checkCurrentValue(newValue, curBo)) {
                newValue = this.resetCurrentValue(curBo);
            }

            int result = this.sequenceDAO.updSequence(this.sequenceBo.getSeqName(), curBo.getSeqValue(), newValue);
            if (result > 0) {
                this.sequenceRange = new SequenceRange(curBo.getSeqValue(), newValue - 1L);
                curBo.setSeqValue(newValue);
                this.sequenceBo = curBo;
                return this.sequenceRange;
            }
        }

        throw new RuntimeException("[" + this.seqName + "] sequenceBo update error");
    }
}
