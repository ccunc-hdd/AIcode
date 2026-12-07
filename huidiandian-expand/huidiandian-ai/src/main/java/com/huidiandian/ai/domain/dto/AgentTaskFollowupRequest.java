package com.huidiandian.ai.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Agent 会话续轮请求。
 *
 * @author huidiandian
 */
public class AgentTaskFollowupRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "sessionId 不能为空")
    @Pattern(regexp = "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}",
            message = "sessionId 必须是标准 UUID")
    private String sessionId;

    @NotBlank(message = "message 不能为空")
    @Size(max = 20000, message = "message 长度不能超过 20000")
    private String message;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
