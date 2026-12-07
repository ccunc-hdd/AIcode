package com.huidiandian.sysintro.domain.dto;

import java.io.Serializable;

/**
 * 生成测试数据请求对象
 * 
 * @author huidiandian
 */
public class GenerateTestDataDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 生成数据条数，默认10条 */
    private Integer count = 10;

    /** AI生成的测试用例JSON数组字符串 */
    private String aiPrompt;

    public Long getModuleId() {
        return moduleId;
    }

    public void setModuleId(Long moduleId) {
        this.moduleId = moduleId;
    }

    public Integer getCount() {
        return count;
    }

    public void setCount(Integer count) {
        this.count = count;
    }

    public String getAiPrompt() {
        return aiPrompt;
    }

    public void setAiPrompt(String aiPrompt) {
        this.aiPrompt = aiPrompt;
    }
}
