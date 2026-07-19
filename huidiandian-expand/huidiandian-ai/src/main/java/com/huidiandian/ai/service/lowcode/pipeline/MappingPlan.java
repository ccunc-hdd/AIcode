package com.huidiandian.ai.service.lowcode.pipeline;

import com.alibaba.fastjson2.JSONObject;

/**
 * W1 类型化中间表示：原始分析文本 + 已解析 mapping_json。
 */
public class MappingPlan {

    /** 含 &lt;analysis&gt; 与 &lt;mapping_json&gt; 的完整 W1 文本 */
    private String rawText;

    /** 已解析的 mapping_json */
    private JSONObject mappingJson;

    /** pageType 快捷字段 */
    private String pageType;

    /** W0/W1 输入身份（规范化 JSON 指纹） */
    private String producerInputDigest;

    /** mapping_json 输出身份 */
    private String outputDigest;

    public MappingPlan() {
    }

    public MappingPlan(String rawText, JSONObject mappingJson) {
        this.rawText = rawText;
        this.mappingJson = mappingJson;
        if (mappingJson != null) {
            this.pageType = mappingJson.getString("pageType");
        }
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }

    public JSONObject getMappingJson() {
        return mappingJson;
    }

    public void setMappingJson(JSONObject mappingJson) {
        this.mappingJson = mappingJson;
        if (mappingJson != null) {
            this.pageType = mappingJson.getString("pageType");
        }
    }

    public String getPageType() {
        return pageType;
    }

    public void setPageType(String pageType) {
        this.pageType = pageType;
    }

    public String getProducerInputDigest() {
        return producerInputDigest;
    }

    public void setProducerInputDigest(String producerInputDigest) {
        this.producerInputDigest = producerInputDigest;
    }

    public String getOutputDigest() {
        return outputDigest;
    }

    public void setOutputDigest(String outputDigest) {
        this.outputDigest = outputDigest;
    }
}
