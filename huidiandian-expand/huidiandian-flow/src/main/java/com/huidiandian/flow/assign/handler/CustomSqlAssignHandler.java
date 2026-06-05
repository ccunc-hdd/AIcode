package com.huidiandian.flow.assign.handler;

import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.flow.entity.FlowNodeAssign;
import com.huidiandian.flow.mapper.FlowNodeAssignMapper;
import com.huidiandian.flow.mapper.WarmFlowMapper;
import org.dromara.warm.flow.core.entity.Instance;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 自定义审核人(SQL查询)处理器
 * 从 flow_node_assign 配置表中读取SQL模板执行查询
 *
 * 占位符支持:
 *   {startUserId}      - 流程发起者编号
 *   {currentApproverId} - 当前审核人编号
 *   {businessId}       - 审核数据编号
 *
 * @author huidiandian
 */
@Component
public class CustomSqlAssignHandler {

    private final WarmFlowMapper warmFlowMapper;
    private final FlowNodeAssignMapper flowNodeAssignMapper;

    public CustomSqlAssignHandler(WarmFlowMapper warmFlowMapper, FlowNodeAssignMapper flowNodeAssignMapper) {
        this.warmFlowMapper = warmFlowMapper;
        this.flowNodeAssignMapper = flowNodeAssignMapper;
    }

    /**
     * 根据配置ID解析审核人
     *
     * @param assignId   flow_node_assign 配置ID
     * @param instance   流程实例
     * @param userId     当前操作人ID
     * @param businessData 业务数据（可选）
     * @return 用户ID列表
     */
    public List<String> resolveByAssignId(Long assignId, Instance instance, String userId, Object businessData) {
        if (assignId == null) {
            return List.of();
        }
        FlowNodeAssign config = flowNodeAssignMapper.selectFlowNodeAssignById(assignId);
        if (config == null || config.getSqlContent() == null || config.getSqlContent().trim().isEmpty()) {
            return List.of();
        }

        String sql = config.getSqlContent();
        String resolvedSql = resolveSqlParams(sql, userId, instance);

        List<String> userIds = warmFlowMapper.executeCustomSql(resolvedSql);
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }
        return userIds;
    }

    /**
     * 解析SQL参数占位符
     * {startUserId}       -> 流程发起者编号 (instance.getCreateBy())
     * {currentApproverId} -> 当前审核人编号 (userId)
     * {businessId}        -> 审核数据编号 (instance.getBusinessId())
     */
    private String resolveSqlParams(String sql, String userId, Instance instance) {
        String result = sql;

        // 流程发起者编号
        if (instance != null && instance.getCreateBy() != null) {
            result = result.replace("{startUserId}", instance.getCreateBy());
        } else {
            result = result.replace("{startUserId}", "0");
        }

        // 当前审核人编号
        if (userId != null) {
            result = result.replace("{currentApproverId}", userId);
        } else {
            result = result.replace("{currentApproverId}", "0");
        }

        // 审核数据编号
        if (instance != null && instance.getBusinessId() != null) {
            String businessId = instance.getBusinessId();
            if (businessId.contains(":")) {
                String[] parts = businessId.split(":");
                result = result.replace("{businessId}", parts[parts.length - 1]);
            } else {
                result = result.replace("{businessId}", businessId);
            }
        } else {
            result = result.replace("{businessId}", "0");
        }

        return result;
    }
}
