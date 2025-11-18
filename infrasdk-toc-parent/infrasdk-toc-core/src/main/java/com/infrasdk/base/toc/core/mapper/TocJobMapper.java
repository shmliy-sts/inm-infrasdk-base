package com.infrasdk.base.toc.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.infrasdk.base.toc.core.entity.TocJobEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface TocJobMapper extends BaseMapper<TocJobEntity> {
    @Select("SELECT * FROM toc_job WHERE job_id=#{jobId}")
    TocJobEntity findByJobId(@Param("jobId") long jobId);

    @Select("""
              SELECT * FROM toc_job WHERE topic=#{topic} AND biz_id=#{bizId}
              ORDER BY id DESC LIMIT 1
            """)
    TocJobEntity findLatestByTopicAndBizId(@Param("topic") String topic, @Param("bizId") long bizId);

    @Update("UPDATE toc_job SET status=2, updated_at=NOW() WHERE job_id=#{jobId} AND status IN (0,1,4)")
    int markSuccess(@Param("jobId") long jobId);

    @Update("UPDATE toc_job SET status=3, updated_at=NOW() WHERE job_id=#{jobId} AND status IN (0,1,4)")
    int markCanceled(@Param("jobId") long jobId);

    @Update("""
              UPDATE toc_job SET status=4, retry_cnt=IFNULL(retry_cnt,0)+1, action_time=#{nextTime}, updated_at=NOW()
              WHERE job_id=#{jobId} AND status IN (0,1,4)
            """)
    int markRetryAt(@Param("jobId") long jobId, @Param("nextTime") long nextTime);

    @Update("UPDATE toc_job SET action_time=#{newTime}, updated_at=NOW() WHERE job_id=#{jobId} AND status IN (0,1,4)")
    int reschedule(@Param("jobId") long jobId, @Param("newTime") long newTime);
}
