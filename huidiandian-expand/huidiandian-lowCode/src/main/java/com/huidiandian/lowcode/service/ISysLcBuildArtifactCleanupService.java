package com.huidiandian.lowcode.service;

/**
 * 构建产物事务回滚补偿清理
 */
public interface ISysLcBuildArtifactCleanupService {

    /**
     * 写入一条 pending 补偿记录（删除失败时调用）。
     *
     * @param artifactId 产物 ID
     * @param modulePath 模块路径，可空
     * @param lastError  错误信息，可空
     * @return 影响行数
     */
    int insertPending(String artifactId, String modulePath, String lastError);

    /**
     * 标记清理完成
     *
     * @param id 主键
     * @return 影响行数
     */
    int markDone(Long id);

    /**
     * 调用构建服务精确删除产物目录（DELETE /artifacts/{artifactId}）。
     *
     * @param artifactId 产物 ID
     * @throws Exception 删除失败时抛出
     */
    void deleteRemoteArtifact(String artifactId) throws Exception;

    /**
     * 重试 pending 清理。
     *
     * @param limit 最多处理条数
     * @return 成功标记 done 的条数
     */
    int retryPendingCleanups(int limit);
}
