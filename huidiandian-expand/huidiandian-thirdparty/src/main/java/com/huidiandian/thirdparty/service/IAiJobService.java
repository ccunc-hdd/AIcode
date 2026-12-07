package com.huidiandian.thirdparty.service;

import com.huidiandian.thirdparty.domain.KgTask;

/**
 * AI 异步任务处理 Service
 */
public interface IAiJobService {

    /**
     * 创建并提交语音转写任务
     * @param bizId 业务ID (如课程视频ID)
     * @param fileUrl 视频/音频文件URL
     * @return 任务记录
     */
    public KgTask createAsrJob(String bizId, String fileUrl);

    /**
     * 创建并提交数字人视频合成任务
     * @param bizId 业务ID
     * @param modelId 本地数字人模型ID
     * @param text 播报内容
     * @return 任务记录
     */
    public KgTask createDhSynthesisJob(String bizId, Long modelId, String text);

    /**
     * 同步任务状态 (供定时任务或手动刷新调用)
     * @param taskId 本地任务ID
     */
    public void syncJobStatus(Long taskId);

    /**
     * 内容安全审计接口
     * @param content 待审核文本
     * @return 审核结果
     */
    public boolean auditContent(String content);

    /**
     * 下载远程文件并保存到本地服务器
     * @param remoteUrl 远程链接
     * @param taskName 任务名称
     * @param subDir 子目录 (matting/dh_video)
     * @return 本地访问路径
     */
    public String downloadAndSaveFile(String remoteUrl, String taskName, String subDir);
}
