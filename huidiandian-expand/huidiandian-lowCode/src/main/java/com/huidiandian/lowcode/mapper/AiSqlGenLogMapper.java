package com.huidiandian.lowcode.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.AiSqlGenLog;

/**
 * AI SQL 生成日志 Mapper
 */
public interface AiSqlGenLogMapper {

    /**
     * 新增一条生成日志
     *
     * @param log 日志实体
     * @return 影响行数
     */
    int insert(AiSqlGenLog log);

    /**
     * 按主键查询（审核门禁用）
     *
     * @param id 日志 ID
     * @return 实体；不存在时 null
     */
    AiSqlGenLog selectById(@Param("id") Long id);

    /**
     * 查询 SQL 生成日志审核列表。
     *
     * @param query 查询条件
     * @return 生成日志列表
     */
    List<AiSqlGenLog> selectReviewList(AiSqlGenLog query);

    /**
     * 查询可作 Golden 候选的最近记录（尚未 Java 去重）。
     * <p>
     * 条件：final_pass=1、retry_count&lt;=1、review_status=accepted，
     * 且 table_name / db_dialect / schema_fingerprint 精确匹配。
     *
     * @param tableName          主表
     * @param dbDialect          方言
     * @param schemaFingerprint  Schema 指纹
     * @param limit              查询上限（建议 20）
     * @return 按 create_time 降序
     */
    List<AiSqlGenLog> selectAcceptedGoldenCandidates(@Param("tableName") String tableName,
            @Param("dbDialect") String dbDialect,
            @Param("schemaFingerprint") String schemaFingerprint,
            @Param("limit") int limit);

    /**
     * 更新审核状态（服务层审核入口；页面不提供采纳/拒绝操作）。
     *
     * @param id           日志 ID
     * @param reviewStatus pending / accepted / rejected
     * @param reviewBy     审核人
     * @param reviewTime   审核时间
     * @return 影响行数
     */
    int updateReviewStatus(@Param("id") Long id,
            @Param("reviewStatus") String reviewStatus,
            @Param("reviewBy") String reviewBy,
            @Param("reviewTime") Date reviewTime);
}
