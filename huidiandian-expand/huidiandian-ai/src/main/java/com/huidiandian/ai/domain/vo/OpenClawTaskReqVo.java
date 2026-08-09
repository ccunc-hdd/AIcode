package com.huidiandian.ai.domain.vo;

/**
 * OpenClaw 技能执行任务操作请求参数 VO（当前用于手动结束执行）
 *
 * <p>支持多人同时请求：每个执行请求在 SSE 首个事件中下发 {@code taskId}，
 * 前端结束执行时回传 taskId 可精确定位任务；未传 taskId 时按页面取消其全部运行中任务。</p>
 *
 * @author huidiandian
 */
public class OpenClawTaskReqVo {

    /** 页面模板 ID（sys_lc_page_source.id） */
    private String templateId;

    /** 任务 ID（可选；不传则取消该页面全部运行中任务） */
    private String taskId;

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }
}
