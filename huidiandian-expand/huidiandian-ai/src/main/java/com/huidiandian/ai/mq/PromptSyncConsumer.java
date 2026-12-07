package com.huidiandian.ai.mq;

import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.dto.PromptSyncDTO;
import com.huidiandian.ai.mapper.PromptMapper;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI提示词同步消息消费者 — 单机版（CLUSTERING 模式）
 *
 * <p>当 {@code huidiandian.cluster.enabled=false}（默认）时激活。
 * 使用 RocketMQ CLUSTERING 模式：同一 consumerGroup 内只有一个节点消费消息，适合单机部署。
 * </p>
 *
 * <p>集群部署时请将 {@code huidiandian.cluster.enabled} 设置为 {@code true}，
 * 本 Bean 将被卸载，{@link PromptSyncConsumerCluster} 将被加载为 BROADCASTING 广播模式。
 * </p>
 */
@Service
// rocketmq 开启 且 集群开关关闭（默认单机）时注册此 Bean
@ConditionalOnExpression("'${rocketmq.enabled:false}'.equals('true') and !'${huidiandian.cluster.enabled:false}'.equals('true')")
@RocketMQMessageListener(
        topic = "${huidiandian.mq.promptSyncTopic:ai_prompt_sync}",
        consumerGroup = "ai_prompt_sync_group",
        messageModel = MessageModel.CLUSTERING
)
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
        log.info("接收到提示词同步消息(单机): type={}, sender={}", syncDTO.getType(), syncDTO.getDataSource());
        doDispatch(syncDTO);
    }

    /**
     * 分发同步逻辑（单机/集群共用，供子类复用）
     */
    protected void doDispatch(PromptSyncDTO syncDTO) {
        // 1. 如果指定了特定目标应用，则只同步该应用 (如：应用创建时的全量同步)
        if (StringUtils.isNotEmpty(syncDTO.getTargetAppKey())) {
            SysApp targetApp = sysAppService.selectSysAppByAppKey(syncDTO.getTargetAppKey());
            if (targetApp != null) {
                doSyncToApp(targetApp, syncDTO);
            }
            return;
        }

        // 2. 否则获取所有子应用列表，逐个同步（如：主库修改提示词后的同步）
        List<SysApp> apps = sysAppService.selectActiveAppList();
        if (apps == null || apps.isEmpty()) {
            log.info("没有活跃的子应用，跳过同步");
            return;
        }

        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            if (StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
                continue;
            }
            doSyncToApp(app, syncDTO);
        }
    }

    /**
     * 对特定应用执行同步
     */
    protected void doSyncToApp(SysApp app, PromptSyncDTO dto) {
        String appKey = app.getAppKey();
        try {
            if ("init".equals(dto.getType())) {
                // 特殊逻辑：初始化同步（全量拷贝），复用 Service 层逻辑
                promptService.syncPromptToApp(appKey);
            } else {
                // 需求：修改提示词时，配置了独立提示词的子应用不做修改；增加提示词时，子应用也要增加
                if ("update".equals(dto.getType()) && "1".equals(app.getIsIndependentPrompt())) {
                    log.info("子应用 [{}] 已开启独立提示词，跳过修改同步", appKey);
                    return;
                }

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
     * 执行具体增量同步逻辑（幂等：先删后插，节点重启重放消息不影响数据一致性）
     */
    protected void executeSync(PromptSyncDTO dto) {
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
