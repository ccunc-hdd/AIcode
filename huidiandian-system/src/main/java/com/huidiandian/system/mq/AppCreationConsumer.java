package com.huidiandian.system.mq;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.domain.SysConfig;
import com.huidiandian.system.domain.SysUserRole;
import com.huidiandian.system.mapper.SysAppMapper;
import com.huidiandian.system.mapper.SysUserMapper;
import com.huidiandian.system.mapper.SysUserRoleMapper;
import com.huidiandian.system.service.IAppDatabaseService;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.system.service.ISysConfigService;
import java.util.Collections;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.topic}", selectorExpression = "${huidiandian.mq.tag}", consumerGroup = "huidiandian_app_consumer_group")
public class AppCreationConsumer implements RocketMQListener<String> {
    private static final Logger log = LoggerFactory.getLogger(AppCreationConsumer.class);

    @Autowired
    private IAppDatabaseService appDatabaseService;

    @Autowired
    private ISysAppService appService;

    @Autowired
    private SysAppMapper sysAppMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Value("${huidiandian.initSqlPath:classpath:sql/init.sql}")
    private String initSqlPath;

    @Override
    public void onMessage(String message) {
        log.info("接收到应用创建异步消息: {}", message);
        try {
            SysApp sysApp = JSON.parseObject(message, SysApp.class);
            // 复用 service 层统一的初始化逻辑
            appService.initAppDatabase(sysApp);
        } catch (Exception e) {
            log.error("解析应用创建消息失败: {}", message, e);
        }
    }
}
