package com.huidiandian.lowcode.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;

/**
 * 数据服务草稿 Mapper
 */
public interface SysLcDataServiceDraftMapper {

    SysLcDataServiceDraft selectById(Long id);

    /**
     * 查询同会话同页同批次同码的 pending 草稿（禁止跨会话覆盖）
     */
    SysLcDataServiceDraft selectPendingBySessionPageBatchAndCode(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId, @Param("batchId") String batchId,
            @Param("serviceCode") String serviceCode);

    /**
     * 查询同 scope 任意状态最新一条（用于终态后拒绝迟到 upsert）。
     */
    SysLcDataServiceDraft selectBySessionPageBatchAndCode(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId, @Param("batchId") String batchId,
            @Param("serviceCode") String serviceCode);

    /**
     * 查询同会话同页同码的 pending（兼容旧调用；多版本下取最新一条）
     */
    SysLcDataServiceDraft selectPendingBySessionPageCode(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId, @Param("serviceCode") String serviceCode);

    List<SysLcDataServiceDraft> selectPendingBySessionAndPage(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId);

    List<SysLcDataServiceDraft> selectPendingBySessionPageBatch(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId, @Param("batchId") String batchId);

    /**
     * Accept 用：按批次锁住 pending 行，与条件更新串行化。
     */
    List<SysLcDataServiceDraft> selectPendingBySessionPageBatchForUpdate(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId, @Param("batchId") String batchId);

    /**
     * 查询指定批次全部状态草稿（含 accepted/rejected 历史）；ownerUserId 非空时附加所有者条件。
     */
    List<SysLcDataServiceDraft> selectBySessionPageBatch(@Param("sessionId") String sessionId,
            @Param("pageId") Long pageId, @Param("batchId") String batchId,
            @Param("ownerUserId") Long ownerUserId);

    Integer selectMaxVersionNo(@Param("sessionId") String sessionId, @Param("pageId") Long pageId,
            @Param("serviceCode") String serviceCode);

    int insert(SysLcDataServiceDraft draft);

    int update(SysLcDataServiceDraft draft);

    /**
     * 仅当 status 仍为 pending 时更新，防止终态行被 stale upsert 重新激活。
     */
    int updatePendingById(SysLcDataServiceDraft draft);

    int updateStatusBySessionPageBatch(@Param("sessionId") String sessionId, @Param("pageId") Long pageId,
            @Param("batchId") String batchId, @Param("fromStatus") String fromStatus,
            @Param("toStatus") String toStatus, @Param("ownerUserId") Long ownerUserId);

    int updateStatusBySessionAndPage(@Param("sessionId") String sessionId, @Param("pageId") Long pageId,
            @Param("fromStatus") String fromStatus, @Param("toStatus") String toStatus,
            @Param("ownerUserId") Long ownerUserId);
}
