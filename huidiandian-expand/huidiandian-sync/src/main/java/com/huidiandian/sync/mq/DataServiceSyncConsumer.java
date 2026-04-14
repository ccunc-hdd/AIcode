package com.huidiandian.sync.mq;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.sync.dto.DataServiceSyncDTO;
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
 * 跨实例数据同步: 数据服务 (DataService) 消费者
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.dataServiceSyncTopic:lc_data_service_sync}", consumerGroup = "lc_data_service_sync_group")
public class DataServiceSyncConsumer implements RocketMQListener<DataServiceSyncDTO> {
    private static final Logger log = LoggerFactory.getLogger(DataServiceSyncConsumer.class);

    @Autowired
    private SysLcDataServiceMapper sysLcDataServiceMapper;

    @Autowired
    private ISysAppService sysAppService;

    @Override
    public void onMessage(DataServiceSyncDTO syncDTO) {
        log.info("【跨实例数据同步】接收到数据服务同步消息: action={}, sender={}", syncDTO.getActionType(), syncDTO.getDataSource());

        String currentAppId = DynamicDataSourceContextHolder.getDataSourceType();
        String senderAppId = syncDTO.getDataSource();

        // 避免自己消费自己发送的消息
        if (currentAppId != null && currentAppId.equals(senderAppId)) {
            log.debug("【跨实例数据同步】忽略本地发送的消息");
            return;
        }

        // 1. 获取所有子应用列表
        List<SysApp> apps = sysAppService.selectActiveAppList();
        if (apps == null || apps.isEmpty()) {
            log.info("【跨实例数据同步】没有活跃的子应用，跳过数据服务同步");
            return;
        }

        // 2. 遍历子应用，切换数据源并同步
        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            if (com.huidiandian.common.utils.StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
                continue;
            }

            try {
                DynamicDataSourceContextHolder.push(appKey);
                log.debug("【跨实例数据同步】正在同步数据服务到子应用: {}", appKey);
                executeSync(syncDTO);
            } catch (Exception e) {
                log.error("【跨实例数据同步】同步数据服务到子应用 [{}] 失败: {}", appKey, e.getMessage());
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    private void executeSync(DataServiceSyncDTO syncDTO) {
        String actionType = syncDTO.getActionType();
        
        switch (actionType) {
            case "add":
            case "update":
                if (syncDTO.getDataService() != null) {
                    sysLcDataServiceMapper.deleteSysLcDataServiceById(syncDTO.getDataService().getId());
                    sysLcDataServiceMapper.insertSysLcDataService(syncDTO.getDataService());
                }
                break;
            case "batchAdd":
                if (syncDTO.getDataServiceList() != null && !syncDTO.getDataServiceList().isEmpty()) {
                    for (SysLcDataService service : syncDTO.getDataServiceList()) {
                        // 先物理删除再插入
                        sysLcDataServiceMapper.deleteSysLcDataServiceById(service.getId());
                        sysLcDataServiceMapper.insertSysLcDataService(service);
                    }
                }
                break;
            case "delete":
                if (syncDTO.getIds() != null && syncDTO.getIds().length > 0) {
                    sysLcDataServiceMapper.deleteSysLcDataServiceByIds(syncDTO.getIds());
                }
                break;
            default:
                log.warn("【跨实例数据同步】未知的数据服务同步动作类型: {}", actionType);
                break;
        }
    }
}
