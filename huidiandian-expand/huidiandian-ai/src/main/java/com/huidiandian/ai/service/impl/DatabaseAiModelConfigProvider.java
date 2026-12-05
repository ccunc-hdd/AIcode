package com.huidiandian.ai.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiModelConfigService;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.thirdparty.domain.DefaultAiModelConfig;
import com.huidiandian.thirdparty.service.DefaultAiModelConfigProvider;

/**
 * 从数据库读取默认AI模型配置的实现
 */
@Component
public class DatabaseAiModelConfigProvider implements DefaultAiModelConfigProvider {

    @Autowired
    private IAiModelConfigService aiModelConfigService;

    @Override
    public DefaultAiModelConfig getDefaultConfig() {
        AiModelConfig config = aiModelConfigService.selectDefaultConfig();
        if (config == null) {
            throw new ServiceException("未配置有效的大模型");
        }
        return new DefaultAiModelConfig(config.getModelName(), config.getApiKey(), config.getBaseUrl());
    }
}
