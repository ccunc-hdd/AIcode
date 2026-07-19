package com.huidiandian.lowcode.service;

import java.util.List;

import com.huidiandian.lowcode.domain.AiSqlGenLog;

/**
 * AI SQL 生成日志 Service
 */
public interface IAiSqlGenLogService {

    /**
     * 写入一条 SQL 生成日志（成功或失败）。
     * <p>
     * 实现必须强制 {@code review_status=pending}，忽略调用方传入的 accepted/rejected。
     *
     * @param log 日志实体；id / createTime 可空，由实现补齐
     * @return 影响行数
     */
    int insert(AiSqlGenLog log);

    /**
     * 查询 SQL 生成日志审核列表。
     *
     * @param query 查询条件
     * @return 生成日志列表
     */
    List<AiSqlGenLog> selectReviewList(AiSqlGenLog query);

    /**
     * 查询已审核采纳的 Golden 候选（DB 限量，尚未 Java 归一化去重）。
     *
     * @param tableName         主表
     * @param dbDialect         方言
     * @param schemaFingerprint Schema 指纹
     * @param limit             查询上限
     * @return 按时间降序的候选列表
     */
    List<AiSqlGenLog> selectAcceptedGoldenCandidates(String tableName, String dbDialect,
            String schemaFingerprint, int limit);

    /**
     * 更新审核状态。仅服务层入口；不暴露页面审核操作接口。
     * <p>
     * 标为 accepted 时要求记录已满足：final_pass=1、retry_count&lt;=1、schema_fingerprint 非空；
     * 否则抛出业务异常。rejected/pending 无此前置约束。
     *
     * @param id           日志 ID
     * @param reviewStatus pending / accepted / rejected
     * @param reviewBy     审核人
     * @return 影响行数
     */
    int updateReviewStatus(Long id, String reviewStatus, String reviewBy);
}

