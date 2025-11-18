package com.infrasdk.base.toc.core.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TocPromoterCursorMapper {
    @Select("SELECT cursor_ms FROM toc_promoter_cursor WHERE topic=#{topic} AND slot=#{slot}")
    Long getCursor(@Param("topic") String topic, @Param("slot") int slot);

    @Insert("""
              INSERT INTO toc_promoter_cursor(topic,slot,cursor_ms)
              VALUES(#{topic},#{slot},#{cursor})
              ON DUPLICATE KEY UPDATE cursor_ms=VALUES(cursor_ms), updated_at=CURRENT_TIMESTAMP
            """)
    int upsert(@Param("topic") String topic, @Param("slot") int slot, @Param("cursor") long cursor);
}
