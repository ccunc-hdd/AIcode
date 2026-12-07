/*
 *    Copyright 2024-2025, Warm-Flow (290631660@qq.com).
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package com.huidiandian.system.listener;

import com.huidiandian.flow.assign.handler.CustomSqlAssignHandler;
import org.dromara.warm.flow.core.constant.FlowCons;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.listener.Listener;
import org.dromara.warm.flow.core.listener.ListenerVariable;
import org.dromara.warm.flow.core.utils.CollUtil;
import org.dromara.warm.flow.core.utils.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 分派监听器（自定义SQL解析）
 *
 * 功能：
 * 1. 替换发起人占位符
 * 2. 解析 permissionList 中的 custom:{assignId} 格式，从 flow_node_assign 配置表
 *    读取SQL模板，替换占位符后执行查询，用实际用户ID替换
 *
 * @author huidiandian
 */
@Component
public class AssignmentListener implements Listener {

    private static final Logger log = LoggerFactory.getLogger(AssignmentListener.class);

    @Resource
    private CustomSqlAssignHandler customSqlAssignHandler;

    @Override
    public void notify(ListenerVariable listenerVariable) {
        log.info("分派监听器开始执行......");
        List<Task> tasks = listenerVariable.getNextTasks();
        Instance instance = listenerVariable.getInstance();
        if (CollUtil.isEmpty(tasks)) {
            return;
        }

        for (Task task : tasks) {
            List<String> permissionList = task.getPermissionList();
            if (CollUtil.isEmpty(permissionList)) {
                continue;
            }

            // 第一步：替换发起人占位符
            replaceInitiatorPlaceholder(permissionList, instance);

            // 第二步：解析自定义SQL占位符 custom:{assignId}
            resolveCustomSqlPermissions(permissionList, instance);

            task.setPermissionList(permissionList);
        }
        log.info("分派监听器执行结束......");
    }

    /**
     * 替换permissionList中的发起人占位符
     */
    private void replaceInitiatorPlaceholder(List<String> permissionList, Instance instance) {
        for (int i = 0; i < permissionList.size(); i++) {
            String permission = permissionList.get(i);
            if (StringUtils.isNotEmpty(permission)
                    && permission.contains(FlowCons.WARMFLOWINITIATOR)) {
                permissionList.set(i,
                        permission.replace(FlowCons.WARMFLOWINITIATOR, instance.getCreateBy()));
            }
        }
    }

    /**
     * 解析 permissionList 中的自定义SQL配置
     * 格式: custom:{assignId}
     * 将其替换为SQL查询出的实际用户ID列表
     */
    private void resolveCustomSqlPermissions(List<String> permissionList, Instance instance) {
        List<String> resolvedPermissions = new ArrayList<>();
        boolean hasCustomSql = false;

        for (String permission : permissionList) {
            if (permission != null && permission.startsWith("custom:")) {
                hasCustomSql = true;
                String assignIdStr = permission.substring("custom:".length());
                try {
                    Long assignId = Long.valueOf(assignIdStr);
                    String userId = instance != null ? instance.getCreateBy() : null;
                    List<String> userIds = customSqlAssignHandler.resolveByAssignId(
                            assignId, instance, userId, null);
                    if (CollUtil.isNotEmpty(userIds)) {
                        resolvedPermissions.addAll(userIds);
                        log.info("自定义SQL[{}]解析到[{}]个审核人: {}", assignId, userIds.size(), userIds);
                    }
                } catch (NumberFormatException e) {
                    log.warn("自定义SQL配置ID格式错误: {}", assignIdStr);
                }
            } else {
                resolvedPermissions.add(permission);
            }
        }

        if (hasCustomSql) {
            permissionList.clear();
            permissionList.addAll(resolvedPermissions);
        }
    }
}
