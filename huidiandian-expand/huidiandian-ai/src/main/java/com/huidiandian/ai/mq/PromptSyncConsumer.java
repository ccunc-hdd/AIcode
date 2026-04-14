package com.huidiandian.ai.mq;

import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.dto.PromptSyncDTO;
import com.huidiandian.ai.mapper.PromptMapper;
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
    private PromptMapper aiPromptMapper;

    @Autowired
    private ISysAppService sysAppService;

    @Override
    public void onMessage(PromptSyncDTO syncDTO) {
        log.info("接收到提示词同步消息: type={}, sender={}", syncDTO.getType(), syncDTO.getDataSource());

        // 1. 获取所有子应用列表
        List<SysApp> apps = sysAppService.selectActiveAppList();
        if (apps == null || apps.isEmpty()) {
            log.info("没有活跃的子应用，跳过同步");
            return;
        }

        // 2. 遍历子应用，切换数据源并同步
        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            if (StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
                continue;
            }

            try {
                DynamicDataSourceContextHolder.push(appKey);
                log.debug("正在同步提示词到子应用: {}", appKey);
                executeSync(syncDTO);
            } catch (Exception e) {
                log.error("同步提示词到子应用 [{}] 失败: {}", appKey, e.getMessage());
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    /**
     * 执行具体同步逻辑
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
                // 删除操作保持逻辑删除一致性即可，或者物理删除也可以，这里采用物理删除以彻底清理同步数据
                aiPromptMapper.realDeletePromptByIds(dto.getIds());
                log.debug("子应用提示词 {} 已删除同步", StringUtils.join(dto.getIds(), ","));
            }
        }
    }
}
