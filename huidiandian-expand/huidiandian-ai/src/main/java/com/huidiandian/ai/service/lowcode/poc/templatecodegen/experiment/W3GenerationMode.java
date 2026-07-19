package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

/**
 * W3 对照实验生成模式。
 */
public enum W3GenerationMode {
    /** 纯模型 W3（生产默认） */
    PURE_MODEL,
    /** 确定性模板骨架 + 模型局部填充 */
    TEMPLATE_ASSISTED
}
