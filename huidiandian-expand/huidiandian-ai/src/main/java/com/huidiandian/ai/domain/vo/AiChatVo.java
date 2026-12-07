package com.huidiandian.ai.domain.vo;

/**
 * AI对话请求VO
 * 
 * @author huidiandian
 */
public class AiChatVo {
    /** 提问内容 */
    private String content;

    /** 任务ID */
    private String taskId;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }
}
