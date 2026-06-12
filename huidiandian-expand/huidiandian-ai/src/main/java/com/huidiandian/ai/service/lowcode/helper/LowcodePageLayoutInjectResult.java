package com.huidiandian.ai.service.lowcode.helper;

/**
 * 布局注入结果：Template 与解析后的 page-layout JSON（含 subTable/varPrefix 等补全字段）。
 */
public class LowcodePageLayoutInjectResult {

    private final String template;
    private final String resolvedLayoutJson;

    public LowcodePageLayoutInjectResult(String template, String resolvedLayoutJson) {
        this.template = template;
        this.resolvedLayoutJson = resolvedLayoutJson;
    }

    public String getTemplate() {
        return template;
    }

    public String getResolvedLayoutJson() {
        return resolvedLayoutJson;
    }
}
