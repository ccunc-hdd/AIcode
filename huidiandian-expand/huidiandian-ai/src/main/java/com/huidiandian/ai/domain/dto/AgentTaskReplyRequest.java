package com.huidiandian.ai.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Agent 待答问题回复请求。
 *
 * @author huidiandian
 */
public class AgentTaskReplyRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "questionId 不能为空")
    @Pattern(regexp = "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}",
            message = "questionId 必须是标准 UUID")
    private String questionId;

    @NotNull(message = "answer 不能为空")
    private Object answer;

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public Object getAnswer() {
        return answer;
    }

    public void setAnswer(Object answer) {
        this.answer = answer;
    }
}
