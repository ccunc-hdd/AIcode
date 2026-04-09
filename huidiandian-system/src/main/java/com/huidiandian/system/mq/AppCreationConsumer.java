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
import org.springframework.stereotype.Service;

@Service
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
        log.info("接收到应用创建消息: {}", message);
        SysApp sysApp = JSON.parseObject(message, SysApp.class);
        String appKey = sysApp.getAppKey();
        String appName = sysApp.getAppName();
        Long appId = sysApp.getAppId();

        try {
            // 1. 调用物理建库程序
            appDatabaseService.createAndMountAppDatabase(appKey, appName, initSqlPath);

            // 2. 初始化子库配置
            try {
                DynamicDataSourceContextHolder.push(appKey);
                SysConfig config = new SysConfig();
                config.setConfigKey("sys.index.title");
                config.setConfigValue(appName);
                configService.updateConfig(config);
                log.info("已通过 SysConfig 对象同步子库 [{}] 的系统标题为: {}", appKey, appName);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            
            // 3. 将创建者信息同步到子库，并设为超管
            if (sysApp.getOwnerId() != null) {
                // 在主库查询创建者信息
                SysUser owner = sysUserMapper.selectUserById(sysApp.getOwnerId());
                if (owner != null) {
                    try {
                        DynamicDataSourceContextHolder.push(appKey);
                        // 3.1 确保用户在子库中存在
                        if (sysUserMapper.selectUserById(owner.getId()) == null) {
                            sysUserMapper.insertUser(owner);
                            log.info("用户 [{}] 在子库 [{}] 不存在，已执行插入", owner.getUserName(), appKey);
                        }
                        
                        // 3.2 绑定为超级管理员角色 (role_id = 1)
                        // 先清除旧角色关联，确保只有超管角色（或者保留原有逻辑视情况而定，这里根据要求直接设为超管）
                        sysUserRoleMapper.deleteUserRoleByUserId(owner.getId());
                        SysUserRole userRole = new SysUserRole();
                        userRole.setUserId(owner.getId());
                        userRole.setRoleId(1L);
                        sysUserRoleMapper.batchUserRole(Collections.singletonList(userRole));
                        
                        log.info("已同步创建者 [{}] 到子库 [{}] 并绑定超管角色", owner.getUserName(), appKey);
                    } catch (Exception e) {
                        log.error("同步创建者到子库过程出错: {}", appKey, e);
                    } finally {
                        DynamicDataSourceContextHolder.poll();
                    }
                }
            }

            // 4. 更新应用状态为正常
            SysApp okApp = new SysApp();
            okApp.setAppId(appId);
            okApp.setStatus("1"); // 1=正常
            sysAppMapper.updateSysApp(okApp);
            
            // 4. 重置应用缓存
            appService.resetAppCache();
            
            log.info("应用 [{}] 创建并初始化成功", appKey);
        } catch (Exception e) {
            log.error("处理应用创建消息失败: {}", appKey, e);
            // 更新应用状态为异常
            try {
                SysApp failApp = new SysApp();
                failApp.setAppId(appId);
                failApp.setStatus("2"); // 2=异常
                sysAppMapper.updateSysApp(failApp);
            } catch (Exception inner) {
                log.error("更新应用 [{}] 状态为异常失败", appKey, inner);
            }
        }
    }
}
