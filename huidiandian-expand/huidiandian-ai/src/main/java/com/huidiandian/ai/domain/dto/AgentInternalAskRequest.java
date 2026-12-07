package com.huidiandian.ai.domain.dto;

import java.io.Serializable;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Agent 工作容器内部提问请求。
 *
 * @author huidiandian
 */
public class AgentInternalAskRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "taskId 不能为空")
    @Pattern(regexp = "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}",
            message = "taskId 必须是标准 UUID")
    private String taskId;

    @NotBlank(message = "question 不能为空")
    @Size(max = 4000, message = "question 长度不能超过 4000")
    private String question;

    @Pattern(regexp = "select|multi_select|text|confirm", message = "type 格式非法")
    private String type;

    @Size(max = 100, message = "options 不能超过 100 项")
    private List<Object> options;

    @Min(value = 1, message = "timeoutSeconds 不能小于 1")
    @Max(value = 3600, message = "timeoutSeconds 不能超过 3600")
    @NotNull(message = "timeoutSeconds 不能为空")
    private Integer timeoutSeconds = 300;

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<Object> getOptions() {
        return options;
    }

    public void setOptions(List<Object> options) {
        this.options = options;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }
}
