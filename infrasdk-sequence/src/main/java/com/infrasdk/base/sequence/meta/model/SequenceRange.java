package com.infrasdk.base.sequence.meta.model;

import lombok.Generated;

import java.util.concurrent.atomic.AtomicLong;

public class SequenceRange {
    private final long min;
    private final long max;
    private final AtomicLong value;
    private volatile boolean over = false;

    public SequenceRange(long min, long max) {
        this.min = min;
        this.max = max;
        this.value = new AtomicLong(min);
    }

    public long getAndIncrement() {
        long currentValue = this.value.getAndIncrement();
        if (currentValue > this.max) {
            this.over = true;
            return -1L;
        } else {
            return currentValue;
        }
    }

    @Generated
    public long getMin() {
        return this.min;
    }

    @Generated
    public long getMax() {
        return this.max;
    }

    @Generated
    public AtomicLong getValue() {
        return this.value;
    }

    @Generated
    public boolean isOver() {
        return this.over;
    }

    @Generated
    public void setOver(boolean over) {
        this.over = over;
    }

    @Generated
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        } else if (!(o instanceof SequenceRange)) {
            return false;
        } else {
            SequenceRange other = (SequenceRange) o;
            if (!other.canEqual(this)) {
                return false;
            } else if (this.getMin() != other.getMin()) {
                return false;
            } else if (this.getMax() != other.getMax()) {
                return false;
            } else if (this.isOver() != other.isOver()) {
                return false;
            } else {
                Object this$value = this.getValue();
                Object other$value = other.getValue();
                if (this$value == null) {
                    if (other$value != null) {
                        return false;
                    }
                } else if (!this$value.equals(other$value)) {
                    return false;
                }

                return true;
            }
        }
    }

    @Generated
    protected boolean canEqual(Object other) {
        return other instanceof SequenceRange;
    }

    @Generated
    public int hashCode() {
        boolean PRIME = true;
        int result = 1;
        long $min = this.getMin();
        result = result * 59 + Long.hashCode($min);
        long $max = this.getMax();
        result = result * 59 + Long.hashCode($max);
        result = result * 59 + (this.isOver() ? 79 : 97);
        Object $value = this.getValue();
        result = result * 59 + ($value == null ? 43 : $value.hashCode());
        return result;
    }

    @Generated
    public String toString() {
        long var10000 = this.getMin();
        return "SequenceRange(min=" + var10000 + ", max=" + this.getMax() + ", value=" + String.valueOf(this.getValue()) + ", over=" + this.isOver() + ")";
    }
}
