CREATE TABLE `hf_pub_sequence`
(
    `SEQ_NAME`   varchar(128) CHARACTER SET utf8 NOT NULL COMMENT '序列名称',
    `SEQ_VALUE`  bigint(20) NOT NULL COMMENT '目前序列值',
    `MIN_VALUE`  bigint(20) NOT NULL COMMENT '最小值',
    `MAX_VALUE`  bigint(20) NOT NULL COMMENT '最大值',
    `STEP`       bigint(20) NOT NULL COMMENT '每次取值的数量',
    `GMT_CREATE` datetime                        NOT NULL COMMENT '创建时间',
    `GMT_MODIFY` datetime                        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`SEQ_NAME`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流水号生成表';