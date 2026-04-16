package com.huidiandian.ai.mq;

import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.dto.PromptSyncDTO;
import com.huidiandian.ai.mapper.PromptMapper;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI提示词同步消息消费者
 * 当主应用(master)修改提示词时，同步广播给所有子应用
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.promptSyncTopic:ai_prompt_sync}", consumerGroup = "ai_prompt_sync_group")
public class PromptSyncConsumer implements RocketMQListener<PromptSyncDTO> {
    private static final Logger log = LoggerFactory.getLogger(PromptSyncConsumer.class);

    @Autowired
    private IPromptService promptService;

    @Autowired
    private PromptMapper aiPromptMapper;

    @Autowired
    private ISysAppService sysAppService;

    @Override
    public void onMessage(PromptSyncDTO syncDTO) {
        log.info("接收到提示词同步消息: type={}, sender={}", syncDTO.getType(), syncDTO.getDataSource());

        // 1. 如果指定了特定目标应用，则只同步该应用 (如：应用创建时的全量同步)
        if (StringUtils.isNotEmpty(syncDTO.getTargetAppKey())) {
            doSyncToApp(syncDTO.getTargetAppKey(), syncDTO);
            return;
        }

        // 2. 否则获取所有子应用列表，广播同步更新（如：主库修改提示词后的同步）
        List<SysApp> apps = sysAppService.selectActiveAppList();
        if (apps == null || apps.isEmpty()) {
            log.info("没有活跃的子应用，跳过广播同步");
            return;
        }

        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            if (StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
                continue;
            }
            doSyncToApp(appKey, syncDTO);
        }
    }

    /**
     * 对特定应用执行同步
     */
    private void doSyncToApp(String appKey, PromptSyncDTO dto) {
        try {
            if ("init".equals(dto.getType())) {
                // 特殊逻辑：初始化同步（全量拷贝），复用 Service 层逻辑
                promptService.syncPromptToApp(appKey);
            } else {
                // 普通增量同步
                DynamicDataSourceContextHolder.push(appKey);
                try {
                    executeSync(dto);
                } finally {
                    DynamicDataSourceContextHolder.poll();
                }
            }
        } catch (Exception e) {
            log.error("同步提示词到子应用 [{}] 失败: {}", appKey, e.getMessage());
        }
    }

    /**
     * 执行具体增量同步逻辑
     */
    private void executeSync(PromptSyncDTO dto) {
        String type = dto.getType();
        if ("add".equals(type) || "update".equals(type)) {
            Prompt prompt = dto.getPrompt();
            if (prompt == null) return;

            // 先物理删除（确保无主键冲突），再同步插入
            aiPromptMapper.realDeletePromptByIds(new Long[]{prompt.getId()});
            aiPromptMapper.insertPrompt(prompt);
            
            log.debug("子应用提示词 {} 已同步", prompt.getId());
        } else if ("delete".equals(type)) {
            if (dto.getIds() != null && dto.getIds().length > 0) {
                // 物理删除以彻底清理同步数据
                aiPromptMapper.realDeletePromptByIds(dto.getIds());
                log.debug("子应用提示词 {} 已删除同步", StringUtils.join(dto.getIds(), ","));
            }
        }
    }
}
