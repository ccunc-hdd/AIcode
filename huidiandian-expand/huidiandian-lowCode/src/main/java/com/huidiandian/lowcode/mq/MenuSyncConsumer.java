package com.huidiandian.lowcode.mq;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.MenuSyncDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 自动创建/同步菜单消息消费者
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.menuSyncTopic:lc_menu_sync}", consumerGroup = "lc_menu_sync_group")
public class MenuSyncConsumer implements RocketMQListener<MenuSyncDTO> {
    private static final Logger log = LoggerFactory.getLogger(MenuSyncConsumer.class);

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Override
    public void onMessage(MenuSyncDTO syncDTO) {
        log.info("接收到自动同步菜单异步消息: sourceId={}, routePath={}", syncDTO.getSourceId(), syncDTO.getRoutePath());

        try {
            // 1. 还原上下文环境 (数据源)
            if (StringUtils.isNotEmpty(syncDTO.getDataSource())) {
                DynamicDataSourceContextHolder.push(syncDTO.getDataSource());
            }

            // 2. 获取最新的 Source 并执行创建菜单
            SysLcPageSource source = dynamicPageService.selectSourceById(syncDTO.getSourceId());
            if (source != null) {
                dynamicPageService.autoCreateMenu(source, syncDTO.getRoutePath(), syncDTO.getOldRoutePath());
                log.info("自动同步菜单执行成功: sourceId={}", syncDTO.getSourceId());
            } else {
                log.warn("未能找到对应的页面源码, 无法执行菜单同步: sourceId={}", syncDTO.getSourceId());
            }

        } catch (Exception e) {
            log.error("自动同步菜单异步执行失败: sourceId={}, error={}", syncDTO.getSourceId(), e.getMessage(), e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }
}
