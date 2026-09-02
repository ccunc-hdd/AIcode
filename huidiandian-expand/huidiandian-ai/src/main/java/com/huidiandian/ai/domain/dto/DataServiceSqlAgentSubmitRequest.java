package com.huidiandian.ai.domain.dto;

import java.io.Serializable;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 数据服务 SQL CLI Agent 提交请求。
 *
 * @author huidiandian
 */
public class DataServiceSqlAgentSubmitRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 64, message = "appKey 长度不能超过 64")
    @Pattern(regexp = "[A-Za-z0-9_-]*", message = "appKey 格式非法")
    private String appKey;

    /** 数据服务主键，用于任务锁；新建时可空 */
    private Long serviceId;

    /** 关联页面主键（可选） */
    private Long pageId;

    @NotBlank(message = "serviceCode 不能为空")
    @Pattern(regexp = "[A-Za-z0-9_-]+", message = "serviceCode 格式非法")
    @Size(max = 128, message = "serviceCode 长度不能超过 128")
    private String serviceCode;

    @NotBlank(message = "prompt 不能为空")
    @Size(max = 20000, message = "prompt 长度不能超过 20000")
    private String prompt;

    @Size(max = 30, message = "selectedModelIds 不能超过 30 个")
    private List<Long> selectedModelIds;

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public List<Long> getSelectedModelIds() {
        return selectedModelIds;
    }

    public void setSelectedModelIds(List<Long> selectedModelIds) {
        this.selectedModelIds = selectedModelIds;
    }
}
