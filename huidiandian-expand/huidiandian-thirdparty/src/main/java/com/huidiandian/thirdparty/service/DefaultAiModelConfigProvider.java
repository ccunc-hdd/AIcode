package com.huidiandian.thirdparty.service;

import com.huidiandian.thirdparty.domain.DefaultAiModelConfig;

/**
 * 默认AI模型配置提供者接口（依赖倒置，由 huidiandian-ai 模块实现）
 */
public interface DefaultAiModelConfigProvider {

    /**
     * 获取默认AI模型配置
     *
     * @return 默认模型配置（modelName、apiKey、baseUrl）
     * @throws com.huidiandian.common.exception.ServiceException 未配置有效的大模型时抛出
     */
    DefaultAiModelConfig getDefaultConfig();
}
