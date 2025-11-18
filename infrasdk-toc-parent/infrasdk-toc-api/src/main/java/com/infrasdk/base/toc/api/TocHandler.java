package com.infrasdk.base.toc.api;

/**
 * 业务回调：幂等（返回 true 提交删除；false/异常则回滚+重试）
 */
public interface TocHandler {
    /**
     * 处理成功返回 true；返回 false 或抛异常将重试（指数退避）
     */
    boolean handle(TocJobContext ctx) throws Exception;
}
