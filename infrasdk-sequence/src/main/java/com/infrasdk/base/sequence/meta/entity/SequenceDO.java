package com.infrasdk.base.sequence.meta.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.infrasdk.base.sequence.properties.SequenceProperties;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

import java.util.Date;


@Data
@TableName("infra_sequence")
public class SequenceDO {
    @TableId(
            value = "SEQ_NAME",
            type = IdType.ASSIGN_ID
    )
    private String seqName;
    @TableField("SEQ_VALUE")
    private Long seqValue = 1L;
    @TableField("MIN_VALUE")
    private Long minValue = 1L;
    @TableField("MAX_VALUE")
    private Long maxValue = Long.MAX_VALUE;
    @TableField("STEP")
    private Long step = SequenceProperties.getInstance().getStep();
    @TableField(
            value = "GMT_CREATE",
            fill = FieldFill.INSERT
    )
    private Date createTime = new Date();
    @TableField(
            value = "GMT_MODIFY",
            fill = FieldFill.UPDATE
    )
    private Date modifyTime;

    public boolean validate() {
        return !StringUtils.isBlank(this.seqName) && this.minValue >= 0L && this.maxValue > 0L && this.step > 0L && this.minValue < this.maxValue && this.maxValue - this.minValue > this.step && this.seqValue >= this.minValue && this.seqValue <= this.maxValue;
    }

}
