package com.huidiandian.framework.datasource;

import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.core.datasource.DatasourceSyncMessage;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.mapper.SysAppMapper;
import com.huidiandian.system.service.IAppDatabaseService;

/**
 * 集群数据源动态同步订阅器
 * 所有集群节点均启动监听，收到广播后热挂载新数据源或卸载数据源，确保全集群连接池实时一致
 * 
 * @author huidiandian
 */
@Component
public class DatasourceSyncSubscriber implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(DatasourceSyncSubscriber.class);

    @Autowired
    private IAppDatabaseService appDatabaseService;

    @Autowired
    private SysAppMapper sysAppMapper;

    @Autowired
    private DynamicDataSource dynamicDataSource;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            if (StringUtils.isEmpty(body)) {
                return;
            }
            DatasourceSyncMessage msg = JSON.parseObject(body, DatasourceSyncMessage.class);
            if (msg == null || StringUtils.isEmpty(msg.getAction()) || StringUtils.isEmpty(msg.getAppKey())) {
                return;
            }

            log.info("[集群同步] 收到数据源广播事件: action={}, appKey={}, appId={}", 
                    msg.getAction(), msg.getAppKey(), msg.getAppId());

            if ("LOAD".equalsIgnoreCase(msg.getAction())) {
                // 查询主库获取最新的完整应用配置
                SysApp app = null;
                if (msg.getAppId() != null) {
                    app = sysAppMapper.selectSysAppByAppId(msg.getAppId());
                }
                if (app == null) {
                    app = sysAppMapper.checkAppKeyUnique(msg.getAppKey());
                }

                if (app != null && "1".equals(app.getStatus())) {
                    appDatabaseService.loadAppDatasource(app);
                    log.info("[集群同步] 本节点已成功响应广播并挂载应用 [{}] 数据源", msg.getAppKey());
                } else {
                    log.warn("[集群同步] 收到加载广播，但应用 [{}] 在主库中不存在或未处于正常状态，暂不挂载", msg.getAppKey());
                }
            } else if ("REMOVE".equalsIgnoreCase(msg.getAction())) {
                dynamicDataSource.removeDataSource(msg.getAppKey());
                dynamicDataSource.removeDataSource(msg.getAppKey() + "_slave");
                log.info("[集群同步] 本节点已成功响应广播并卸载应用 [{}] 数据源连接池", msg.getAppKey());
            }
        } catch (Exception e) {
            log.error("[集群同步] 处理数据源广播消息发生异常", e);
        }
    }
}
