package com.huidiandian.ai.domain.dto;

import java.io.Serializable;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * AI Agent 任务提交请求。
 * <p>
 * skill 与提示词均由前端决定，后端仅校验、留痕和调度。
 * pageId 为页面主键：同一 pageCode 可对应 pc/mobile 等多条记录，快照与补偿必须按主键定位。
 *
 * @author huidiandian
 */
public class AgentTaskSubmitRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 64, message = "appKey 长度不能超过 64")
    @Pattern(regexp = "[A-Za-z0-9_-]*", message = "appKey 格式非法")
    private String appKey;

    @NotNull(message = "pageId 不能为空")
    private Long pageId;

    @NotBlank(message = "pageCode 不能为空")
    @Pattern(regexp = "[A-Za-z0-9_-]+", message = "pageCode 格式非法")
    @Size(max = 128, message = "pageCode 长度不能超过 128")
    private String pageCode;

    @NotBlank(message = "skillCode 不能为空")
    @Pattern(regexp = "[A-Za-z0-9_-]+", message = "skillCode 格式非法")
    @Size(max = 128, message = "skillCode 长度不能超过 128")
    private String skillCode;

    @NotBlank(message = "prompt 不能为空")
    @Size(max = 20000, message = "prompt 长度不能超过 20000")
    private String prompt;

    @Size(max = 50, message = "componentCodes 不能超过 50 个")
    private List<@Pattern(regexp = "[A-Za-z][A-Za-z0-9_-]{0,127}",
            message = "componentCode 格式非法") String> componentCodes;

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getSkillCode() {
        return skillCode;
    }

    public void setSkillCode(String skillCode) {
        this.skillCode = skillCode;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public List<String> getComponentCodes() {
        return componentCodes;
    }

    public void setComponentCodes(List<String> componentCodes) {
        this.componentCodes = componentCodes;
    }
}
