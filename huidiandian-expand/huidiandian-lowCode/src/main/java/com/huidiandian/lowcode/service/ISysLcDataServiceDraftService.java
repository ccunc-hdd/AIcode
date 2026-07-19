package com.huidiandian.lowcode.service;

import java.util.List;

import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;

/**
 * 数据服务草稿 Service
 */
public interface ISysLcDataServiceDraftService {

    /**
     * 查询同会话同页同批次同码的 pending（禁止跨会话覆盖）
     */
    SysLcDataServiceDraft selectPendingBySessionPageBatchAndCode(String sessionId, Long pageId, String batchId,
            String serviceCode);

    SysLcDataServiceDraft selectPendingBySessionPageCode(String sessionId, Long pageId, String serviceCode);

    List<SysLcDataServiceDraft> selectPendingBySessionAndPage(String sessionId, Long pageId);

    List<SysLcDataServiceDraft> selectPendingBySessionPageBatch(String sessionId, Long pageId, String batchId);

    /**
     * Accept 用：锁定批次 pending 行。
     */
    List<SysLcDataServiceDraft> selectPendingBySessionPageBatchForUpdate(String sessionId, Long pageId,
            String batchId);

    List<SysLcDataServiceDraft> selectBySessionPageBatch(String sessionId, Long pageId, String batchId);

    /**
     * 带所有者过滤的批次查询（页面优化资源级鉴权）。
     */
    List<SysLcDataServiceDraft> selectBySessionPageBatch(String sessionId, Long pageId, String batchId,
            Long ownerUserId);

    int insert(SysLcDataServiceDraft draft);

    int update(SysLcDataServiceDraft draft);

    /**
     * 同 session+page+batch+code 若已有 pending 则覆盖（版本不变、base_json 保留），否则按 next version 新增。
     * 依赖 DB 唯一约束；冲突时短暂重试；重试耗尽抛异常。
     * 若同 scope 已终态（accepted/rejected），迟到 upsert 失败，不自动开新版本。
     */
    int upsertPending(SysLcDataServiceDraft draft);

    int markAcceptedBySessionPageBatch(String sessionId, Long pageId, String batchId);

    int markAcceptedBySessionPageBatch(String sessionId, Long pageId, String batchId, Long ownerUserId);

    int markRejectedBySessionPageBatch(String sessionId, Long pageId, String batchId);

    int markRejectedBySessionPageBatch(String sessionId, Long pageId, String batchId, Long ownerUserId);

    /**
     * 将会话下全部 pending 标记为 rejected（结束会话 / 失败清理）。
     */
    int markRejectedBySessionAndPage(String sessionId, Long pageId);

    int markRejectedBySessionAndPage(String sessionId, Long pageId, Long ownerUserId);
}
