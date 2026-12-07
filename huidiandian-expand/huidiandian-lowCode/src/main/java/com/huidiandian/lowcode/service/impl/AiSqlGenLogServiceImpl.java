package com.huidiandian.lowcode.service.impl;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.mapper.AiSqlGenLogMapper;
import com.huidiandian.lowcode.service.IAiSqlGenLogService;

/**
 * AI SQL 生成日志 Service 实现
 */
@Service
public class AiSqlGenLogServiceImpl implements IAiSqlGenLogService {

    @Autowired
    private AiSqlGenLogMapper aiSqlGenLogMapper;

    @Override
    public int insert(AiSqlGenLog log) {
        if (log == null) {
            return 0;
        }
        if (log.getId() == null) {
            log.setId(IdUtils.getSnowflakeId());
        }
        if (log.getCreateTime() == null) {
            log.setCreateTime(new Date());
        }
        if (log.getFinalPass() == null) {
            log.setFinalPass(0);
        }
        // 强制 pending：禁止 insert 直接写成 accepted/rejected
        log.setReviewStatus(AiSqlGenLog.REVIEW_PENDING);
        return aiSqlGenLogMapper.insert(log);
    }

    @Override
    public List<AiSqlGenLog> selectReviewList(AiSqlGenLog query) {
        List<AiSqlGenLog> rows = aiSqlGenLogMapper.selectReviewList(query);
        return rows != null ? rows : Collections.emptyList();
    }

    @Override
    public List<AiSqlGenLog> selectAcceptedGoldenCandidates(String tableName, String dbDialect,
            String schemaFingerprint, int limit) {
        if (StringUtils.isEmpty(tableName) || StringUtils.isEmpty(dbDialect)
                || StringUtils.isEmpty(schemaFingerprint) || limit <= 0) {
            return Collections.emptyList();
        }
        List<AiSqlGenLog> rows = aiSqlGenLogMapper.selectAcceptedGoldenCandidates(
                tableName, dbDialect, schemaFingerprint, limit);
        return rows != null ? rows : Collections.emptyList();
    }

    @Override
    public int updateReviewStatus(Long id, String reviewStatus, String reviewBy) {
        if (id == null || StringUtils.isEmpty(reviewStatus)) {
            return 0;
        }
        if (!AiSqlGenLog.REVIEW_PENDING.equals(reviewStatus)
                && !AiSqlGenLog.REVIEW_ACCEPTED.equals(reviewStatus)
                && !AiSqlGenLog.REVIEW_REJECTED.equals(reviewStatus)) {
            return 0;
        }
        if (AiSqlGenLog.REVIEW_ACCEPTED.equals(reviewStatus)) {
            AiSqlGenLog existing = aiSqlGenLogMapper.selectById(id);
            if (existing == null) {
                throw new ServiceException("SQL 生成日志不存在，无法采纳为 Golden: id=" + id);
            }
            if (existing.getFinalPass() == null || existing.getFinalPass() != 1) {
                throw new ServiceException("仅 final_pass=1 的记录可采纳为 Golden");
            }
            if (existing.getRetryCount() == null || existing.getRetryCount() > 1) {
                throw new ServiceException("仅 retry_count<=1 的记录可采纳为 Golden");
            }
            if (StringUtils.isEmpty(existing.getSchemaFingerprint())) {
                throw new ServiceException("schema_fingerprint 为空的记录不可采纳为 Golden");
            }
        }
        return aiSqlGenLogMapper.updateReviewStatus(id, reviewStatus, reviewBy, new Date());
    }
}
