package com.huidiandian.lowcode.service.impl;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Date;
import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;
import com.huidiandian.lowcode.mapper.SysLcDataServiceDraftMapper;
import com.huidiandian.lowcode.service.ISysLcDataServiceDraftService;

/**
 * 数据服务草稿 Service 实现（多版本 + 批次幂等 + session/page 作用域）
 */
@Service
public class SysLcDataServiceDraftServiceImpl implements ISysLcDataServiceDraftService {

    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_ACCEPTED = "accepted";
    private static final String STATUS_REJECTED = "rejected";
    private static final int UPSERT_MAX_RETRY = 3;

    @Autowired
    private SysLcDataServiceDraftMapper draftMapper;

    @Override
    public SysLcDataServiceDraft selectPendingBySessionPageBatchAndCode(String sessionId, Long pageId,
            String batchId, String serviceCode) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)
                || StringUtils.isEmpty(serviceCode)) {
            return null;
        }
        return draftMapper.selectPendingBySessionPageBatchAndCode(sessionId, pageId, batchId, serviceCode);
    }

    @Override
    public SysLcDataServiceDraft selectPendingBySessionPageCode(String sessionId, Long pageId, String serviceCode) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(serviceCode)) {
            return null;
        }
        return draftMapper.selectPendingBySessionPageCode(sessionId, pageId, serviceCode);
    }

    @Override
    public List<SysLcDataServiceDraft> selectPendingBySessionAndPage(String sessionId, Long pageId) {
        return draftMapper.selectPendingBySessionAndPage(sessionId, pageId);
    }

    @Override
    public List<SysLcDataServiceDraft> selectPendingBySessionPageBatch(String sessionId, Long pageId, String batchId) {
        return draftMapper.selectPendingBySessionPageBatch(sessionId, pageId, batchId);
    }

    @Override
    public List<SysLcDataServiceDraft> selectPendingBySessionPageBatchForUpdate(String sessionId, Long pageId,
            String batchId) {
        return draftMapper.selectPendingBySessionPageBatchForUpdate(sessionId, pageId, batchId);
    }

    @Override
    public List<SysLcDataServiceDraft> selectBySessionPageBatch(String sessionId, Long pageId, String batchId) {
        return selectBySessionPageBatch(sessionId, pageId, batchId, null);
    }

    @Override
    public List<SysLcDataServiceDraft> selectBySessionPageBatch(String sessionId, Long pageId, String batchId,
            Long ownerUserId) {
        return draftMapper.selectBySessionPageBatch(sessionId, pageId, batchId, ownerUserId);
    }

    @Override
    public int insert(SysLcDataServiceDraft draft) {
        return draftMapper.insert(draft);
    }

    @Override
    public int update(SysLcDataServiceDraft draft) {
        return draftMapper.update(draft);
    }

    @Override
    public int upsertPending(SysLcDataServiceDraft draft) {
        if (draft == null || StringUtils.isEmpty(draft.getSessionId()) || draft.getPageId() == null
                || StringUtils.isEmpty(draft.getBatchId()) || StringUtils.isEmpty(draft.getServiceCode())) {
            throw new ServiceException("草稿 upsert 缺少 sessionId/pageId/batchId/serviceCode");
        }
        Date now = new Date();
        // 预分配 ID；若因主键冲突重试，必须重新生成，避免把主键冲突当成版本竞争
        if (draft.getId() == null) {
            draft.setId(IdUtils.getSnowflakeId());
        }
        Long originalId = draft.getId();
        for (int attempt = 0; attempt < UPSERT_MAX_RETRY; attempt++) {
            SysLcDataServiceDraft existing = draftMapper.selectPendingBySessionPageBatchAndCode(
                    draft.getSessionId(), draft.getPageId(), draft.getBatchId(), draft.getServiceCode());
            if (existing != null) {
                return updateExistingPending(draft, existing, now);
            }
            SysLcDataServiceDraft terminal = draftMapper.selectBySessionPageBatchAndCode(
                    draft.getSessionId(), draft.getPageId(), draft.getBatchId(), draft.getServiceCode());
            if (terminal != null && !STATUS_PENDING.equals(terminal.getStatus())) {
                throw new ServiceException("数据服务草稿已终态，拒绝覆盖: code=" + draft.getServiceCode()
                        + ", batchId=" + draft.getBatchId() + ", status=" + terminal.getStatus());
            }
            try {
                draft.setId(attempt == 0 ? originalId : IdUtils.getSnowflakeId());
                return insertNewPending(draft, now);
            } catch (DuplicateKeyException | PersistenceException ex) {
                if (!isDuplicateKey(ex)) {
                    throw ex instanceof PersistenceException pe ? pe : (DuplicateKeyException) ex;
                }
                SysLcDataServiceDraft afterConflict = draftMapper.selectPendingBySessionPageBatchAndCode(
                        draft.getSessionId(), draft.getPageId(), draft.getBatchId(), draft.getServiceCode());
                if (afterConflict != null) {
                    continue;
                }
                SysLcDataServiceDraft afterTerminal = draftMapper.selectBySessionPageBatchAndCode(
                        draft.getSessionId(), draft.getPageId(), draft.getBatchId(), draft.getServiceCode());
                if (afterTerminal != null && !STATUS_PENDING.equals(afterTerminal.getStatus())) {
                    throw new ServiceException("数据服务草稿已终态，拒绝覆盖: code=" + draft.getServiceCode()
                            + ", batchId=" + draft.getBatchId() + ", status=" + afterTerminal.getStatus());
                }
            }
        }
        SysLcDataServiceDraft raced = draftMapper.selectPendingBySessionPageBatchAndCode(
                draft.getSessionId(), draft.getPageId(), draft.getBatchId(), draft.getServiceCode());
        if (raced != null) {
            return updateExistingPending(draft, raced, now);
        }
        throw new ServiceException("数据服务草稿写入冲突，重试已耗尽: code=" + draft.getServiceCode()
                + ", batchId=" + draft.getBatchId());
    }

    @Override
    public int markAcceptedBySessionPageBatch(String sessionId, Long pageId, String batchId) {
        return markAcceptedBySessionPageBatch(sessionId, pageId, batchId, null);
    }

    @Override
    public int markAcceptedBySessionPageBatch(String sessionId, Long pageId, String batchId, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            return 0;
        }
        return draftMapper.updateStatusBySessionPageBatch(
                sessionId, pageId, batchId, STATUS_PENDING, STATUS_ACCEPTED, ownerUserId);
    }

    @Override
    public int markRejectedBySessionPageBatch(String sessionId, Long pageId, String batchId) {
        return markRejectedBySessionPageBatch(sessionId, pageId, batchId, null);
    }

    @Override
    public int markRejectedBySessionPageBatch(String sessionId, Long pageId, String batchId, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            return 0;
        }
        return draftMapper.updateStatusBySessionPageBatch(
                sessionId, pageId, batchId, STATUS_PENDING, STATUS_REJECTED, ownerUserId);
    }

    @Override
    public int markRejectedBySessionAndPage(String sessionId, Long pageId) {
        return markRejectedBySessionAndPage(sessionId, pageId, null);
    }

    @Override
    public int markRejectedBySessionAndPage(String sessionId, Long pageId, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null) {
            return 0;
        }
        return draftMapper.updateStatusBySessionAndPage(sessionId, pageId, STATUS_PENDING, STATUS_REJECTED,
                ownerUserId);
    }

    private int updateExistingPending(SysLcDataServiceDraft draft, SysLcDataServiceDraft existing, Date now) {
        draft.setId(existing.getId());
        draft.setVersionNo(existing.getVersionNo());
        draft.setStatus(STATUS_PENDING);
        draft.setUpdateTime(now);
        // 同 batch 重试覆盖时保留首轮 base_json，避免正式表已变后污染 Diff before
        draft.setBaseJson(existing.getBaseJson());
        if (draft.getCreateTime() == null) {
            draft.setCreateTime(existing.getCreateTime());
        }
        if (StringUtils.isEmpty(draft.getCreateBy())) {
            draft.setCreateBy(existing.getCreateBy());
        }
        if (draft.getOwnerUserId() == null) {
            draft.setOwnerUserId(existing.getOwnerUserId());
        }
        int rows = draftMapper.updatePendingById(draft);
        if (rows <= 0) {
            throw new ServiceException("数据服务草稿已终态，拒绝覆盖: code=" + draft.getServiceCode()
                    + ", batchId=" + draft.getBatchId());
        }
        return rows;
    }

    private int insertNewPending(SysLcDataServiceDraft draft, Date now) {
        Integer maxVersion = draftMapper.selectMaxVersionNo(
                draft.getSessionId(), draft.getPageId(), draft.getServiceCode());
        draft.setVersionNo(maxVersion == null ? 1 : maxVersion + 1);
        if (draft.getId() == null) {
            draft.setId(IdUtils.getSnowflakeId());
        }
        draft.setStatus(STATUS_PENDING);
        draft.setCreateTime(now);
        draft.setUpdateTime(now);
        return draftMapper.insert(draft);
    }

    private static boolean isDuplicateKey(Throwable ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof DuplicateKeyException
                    || cur instanceof SQLIntegrityConstraintViolationException) {
                return true;
            }
            String msg = cur.getMessage();
            if (msg != null && (msg.contains("Duplicate entry") || msg.contains("DuplicateKey"))) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }
}
