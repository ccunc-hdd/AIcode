package com.huidiandian.lowcode.service;

/**
 * 资源分配表业务字段设计器
 * <p>
 * lowCode 模块不依赖 ai 模块（ai 依赖 lowCode），因此在此定义接口，
 * 由 ai 模块提供实现来调用大模型。
 */
public interface IResourceAllocFieldDesigner {

    /**
     * 调用大模型，根据提示词返回分配表业务字段设计结果（JSON 文本）
     *
     * @param userPrompt 已替换占位符的提示词
     * @return 大模型返回的原始文本
     */
    String designFields(String userPrompt);
}
