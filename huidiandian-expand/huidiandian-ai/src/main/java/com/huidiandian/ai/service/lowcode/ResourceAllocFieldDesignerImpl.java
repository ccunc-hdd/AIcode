package com.huidiandian.ai.service.lowcode;

import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiModelConfigService;
import com.huidiandian.lowcode.service.IResourceAllocFieldDesigner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 资源分配表业务字段设计器实现：调用大模型生成分配表业务字段
 */
@Service
public class ResourceAllocFieldDesignerImpl implements IResourceAllocFieldDesigner {

    private static final Logger log = LoggerFactory.getLogger(ResourceAllocFieldDesignerImpl.class);

    private static final String SYSTEM_PROMPT =
            "你是一位资深的数据库设计与低代码平台业务建模专家，善于把业务需求转化为数据表字段定义。";

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private IAiModelConfigService aiModelConfigService;

    @Override
    public String designFields(String userPrompt) {
        log.info("[ResourceAlloc] 调用大模型设计分配表业务字段，提示词长度: {}",
                userPrompt == null ? 0 : userPrompt.length());
        String text;
        AiModelConfig modelConfig = aiModelConfigService.selectDefaultConfig();
        if (modelConfig != null && modelConfig.getApiKey() != null && !modelConfig.getApiKey().trim().isEmpty()) {
            text = deepSeekAiAdapter.generateText(SYSTEM_PROMPT, userPrompt, modelConfig.getModelName(),
                    modelConfig.getApiKey(), modelConfig.getBaseUrl(), null);
        } else {
            text = deepSeekAiAdapter.generateText(SYSTEM_PROMPT, userPrompt);
        }
        log.info("[ResourceAlloc] 大模型返回内容长度: {}", text == null ? 0 : text.length());
        return text;
    }
}
