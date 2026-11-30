package com.huidiandian.system.service;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.core.datasource.DatasourceSyncMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 集群数据源广播发布器
 * 当本节点完成应用物理建库/导入/删除/变更后，向 Redis 广播通知所有集群节点动态挂载或卸载连接池
 * 
 * @author huidiandian
 */
@Component
public class DatasourceSyncPublisher {

    private static final Logger log = LoggerFactory.getLogger(DatasourceSyncPublisher.class);

    public static final String SYNC_CHANNEL = "topic:datasource:sync";

    @Autowired(required = false)
    private StringRedisTemplate stringRedisTemplate;

    public void publishLoad(String appKey, Long appId) {
        publish("LOAD", appKey, appId);
    }

    public void publishRemove(String appKey) {
        publish("REMOVE", appKey, null);
    }

    private void publish(String action, String appKey, Long appId) {
        if (stringRedisTemplate == null) {
            log.warn("[集群同步] StringRedisTemplate 未就绪，跳过数据源广播: action={}, appKey={}", action, appKey);
            return;
        }
        try {
            DatasourceSyncMessage msg = new DatasourceSyncMessage(action, appKey, appId);
            String payload = JSON.toJSONString(msg);
            stringRedisTemplate.convertAndSend(SYNC_CHANNEL, payload);
            log.info("[集群同步] 已向 Redis 频道 [{}] 广播数据源事件: action={}, appKey={}, appId={}", 
                    SYNC_CHANNEL, action, appKey, appId);
        } catch (Exception e) {
            log.error("[集群同步] 广播数据源同步消息失败: action={}, appKey={}", action, appKey, e);
        }
    }
}
