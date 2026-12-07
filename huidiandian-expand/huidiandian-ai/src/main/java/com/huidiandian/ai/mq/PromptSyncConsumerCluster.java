package com.huidiandian.ai.mq;

import com.huidiandian.ai.dto.PromptSyncDTO;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

/**
 * AI提示词同步消息消费者 — 集群版（BROADCASTING 广播模式）
 *
 * <p>当 {@code huidiandian.cluster.enabled=true} 时激活，此时 {@link PromptSyncConsumer}（单机版）不会被加载。
 *
 * <p>使用 BROADCASTING 广播模式确保集群中每个应用节点都能收到消息，
 * 各节点独立执行同步逻辑，使自身内存缓存保持最新状态。
 *
 * <p>广播模式注意事项：RocketMQ 不追踪消费 offset，节点重启后会重新消费部分历史消息。
 * 父类 {@link PromptSyncConsumer#executeSync} 中的"先删后插"幂等设计可安全应对重放。
 *
 * <p>consumerGroup 使用 instance-id 动态后缀，避免多个节点共享同一 group 名称导致注册冲突。
 *
 * @author huidiandian
 * @see PromptSyncConsumer
 */
@Service
// rocketmq 开启 且 集群开关打开时注册此 Bean，单机版 Bean 不会被注册
@ConditionalOnExpression("'${rocketmq.enabled:false}'.equals('true') and '${huidiandian.cluster.enabled:false}'.equals('true')")
@RocketMQMessageListener(
        topic = "${huidiandian.mq.promptSyncTopic:ai_prompt_sync}",
        consumerGroup = "ai_prompt_sync_group_${spring.application.instance-id:default}",
        // 广播模式：集群中所有节点均收到消息，确保各节点内存缓存一致
        messageModel = MessageModel.BROADCASTING
)
public class PromptSyncConsumerCluster extends PromptSyncConsumer implements RocketMQListener<PromptSyncDTO> {

    private static final Logger log = LoggerFactory.getLogger(PromptSyncConsumerCluster.class);

    @Override
    public void onMessage(PromptSyncDTO syncDTO) {
        log.info("接收到提示词同步消息(集群广播): type={}, sender={}", syncDTO.getType(), syncDTO.getDataSource());
        // 复用父类分发逻辑，业务代码无需重复
        doDispatch(syncDTO);
    }
}
