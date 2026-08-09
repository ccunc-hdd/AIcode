package com.huidiandian.ai.domain.dto;

import java.io.Serializable;

/**
 * AI Agent 任务提交请求
 *
 * @author huidiandian
 */
public class AgentTaskSubmitRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String appKey;

    private String pageCode;

    private String vuePath;

    private String taskType;

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getVuePath() {
        return vuePath;
    }

    public void setVuePath(String vuePath) {
        this.vuePath = vuePath;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }
}
