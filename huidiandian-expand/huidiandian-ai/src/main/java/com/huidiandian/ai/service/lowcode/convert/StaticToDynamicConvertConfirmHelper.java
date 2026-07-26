package com.huidiandian.ai.service.lowcode.convert;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.convert.AdditionalBindableNode;
import com.huidiandian.ai.domain.vo.convert.BindableNode;
import com.huidiandian.ai.domain.vo.convert.BindingPlan;
import com.huidiandian.ai.domain.vo.convert.ConvertFieldMapping;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.domain.vo.convert.NewServiceIntent;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.common.utils.StringUtils;

/**
 * convert 模式 confirmMapping 校验与服务码分配。
 */
@Component
public class StaticToDynamicConvertConfirmHelper {

    public static final String ACTION_BIND = "bind";
    public static final String ACTION_KEEP_MOCK = "keep_mock";
    public static final String ACTION_SKIP = "skip";

    public ValidationResult validateConfirm(BindingPlan plan, AgentConfirmReqVo vo) {
        ValidationResult result = new ValidationResult();
        if (plan == null || plan.getNodes() == null) {
            result.setErrorCode(LowcodeAgentConstants.CODE_MISSING_MAPPING);
            result.setMessage("bindingPlan 为空");
            return result;
        }
        if (vo == null || !vo.isApproved()) {
            result.setApproved(false);
            return result;
        }
        List<DataSourceDecision> decisions = vo.getDecisions();
        if (decisions == null) {
            decisions = List.of();
        }
        Map<String, DataSourceDecision> decisionByPath = new LinkedHashMap<>();
        for (DataSourceDecision decision : decisions) {
            if (decision != null && StringUtils.isNotEmpty(decision.getNodePath())) {
                decisionByPath.put(decision.getNodePath(), decision);
            }
        }
        List<String> missing = new ArrayList<>();
        for (BindableNode node : plan.getNodes()) {
            if (node == null || "decorative".equals(node.getKind())) {
                continue;
            }
            DataSourceDecision decision = decisionByPath.get(node.getNodePath());
            if (decision == null || StringUtils.isEmpty(decision.getAction())) {
                missing.add(node.getNodePath());
            }
        }
        if (vo.getAdditionalNodes() != null) {
            for (AdditionalBindableNode extra : vo.getAdditionalNodes()) {
                if (extra == null || StringUtils.isEmpty(extra.getNodePath())) {
                    continue;
                }
                DataSourceDecision decision = decisionByPath.get(extra.getNodePath());
                if (decision == null || StringUtils.isEmpty(decision.getAction())) {
                    missing.add(extra.getNodePath());
                }
            }
        }
        if (!missing.isEmpty()) {
            result.setErrorCode(LowcodeAgentConstants.CODE_MISSING_MAPPING);
            result.setMessage("缺少节点决策: " + String.join(", ", missing));
            result.setMissingNodePaths(missing);
            return result;
        }
        List<ConvertFieldMapping> mappings = vo.getConvertFieldMappings() != null
                ? vo.getConvertFieldMappings() : List.of();
        Map<String, List<ConvertFieldMapping>> mappingByNode = groupMappings(mappings);
        for (DataSourceDecision decision : decisions) {
            if (decision == null || !ACTION_BIND.equals(decision.getAction())) {
                continue;
            }
            String sourceCheck = validateSourceDecision(decision);
            if (sourceCheck != null) {
                result.setErrorCode(LowcodeAgentConstants.CODE_INVALID_SOURCE_DECISION);
                result.setMessage(sourceCheck);
                return result;
            }
            // 字段映射为可选：builtin_* 走内置 API 全字段、custom_sql 由 SQL 自行 SELECT；
            // 仅当用户提供了该节点映射时才要求其完整，避免单表页无映射即被 400 拦截。
            if (mappingByNode.containsKey(decision.getNodePath())
                    && !hasCompleteMappings(decision.getNodePath(), mappingByNode)) {
                result.setErrorCode(LowcodeAgentConstants.CODE_MISSING_MAPPING);
                result.setMessage("节点 " + decision.getNodePath() + " 的字段映射不完整（uiField/table/column 必填）");
                result.getMissingNodePaths().add(decision.getNodePath());
                return result;
            }
        }
        result.setApproved(true);
        return result;
    }

    public List<Map<String, String>> allocateServiceCodes(List<DataSourceDecision> decisions,
            List<BindableNode> nodes) {
        List<Map<String, String>> allocated = new ArrayList<>();
        if (decisions == null) {
            return allocated;
        }
        Map<String, String> kindByPath = new HashMap<>();
        if (nodes != null) {
            for (BindableNode node : nodes) {
                if (node != null && StringUtils.isNotEmpty(node.getNodePath())) {
                    kindByPath.put(node.getNodePath(), node.getKind());
                }
            }
        }
        Set<String> usedCodes = new HashSet<>();
        for (DataSourceDecision decision : decisions) {
            if (decision == null || !ACTION_BIND.equals(decision.getAction())) {
                continue;
            }
            if (!"custom_sql".equals(decision.getSource())) {
                continue;
            }
            if (StringUtils.isNotEmpty(decision.getServiceCode())) {
                continue;
            }
            NewServiceIntent intent = decision.getNewService();
            if (intent == null) {
                continue;
            }
            String kind = kindByPath.getOrDefault(decision.getNodePath(), "stats");
            String code = nextUniqueCode(decision.getNodePath(), kind, usedCodes);
            decision.setServiceCode(code);
            Map<String, String> item = new LinkedHashMap<>();
            item.put("nodePath", decision.getNodePath());
            item.put("serviceCode", code);
            allocated.add(item);
        }
        return allocated;
    }

    public String validateSourceDecision(DataSourceDecision decision) {
        if (decision == null) {
            return "决策为空";
        }
        String source = decision.getSource();
        if (StringUtils.isEmpty(source)) {
            return "节点 " + decision.getNodePath() + " 缺少 source";
        }
        if ("builtin_list".equals(source) || "builtin_crud".equals(source)) {
            if (StringUtils.isEmpty(decision.getTable())) {
                return "节点 " + decision.getNodePath() + " 的 builtin 源缺少 table";
            }
            return null;
        }
        if ("custom_sql".equals(source)) {
            if (StringUtils.isEmpty(decision.getServiceCode()) && decision.getNewService() == null) {
                return "节点 " + decision.getNodePath() + " 的 custom_sql 缺少 serviceCode 或 newService";
            }
            if (decision.getNewService() != null) {
                String purpose = decision.getNewService().getPurpose();
                if (StringUtils.isEmpty(purpose) || purpose.trim().length() < 5) {
                    return "节点 " + decision.getNodePath() + " 的 newService.purpose 长度须≥5";
                }
            }
            return null;
        }
        if ("mock".equals(source) || "option".equals(source)) {
            return null;
        }
        return "节点 " + decision.getNodePath() + " 的 source 非法: " + source;
    }

    private boolean hasCompleteMappings(String nodePath, Map<String, List<ConvertFieldMapping>> mappingByNode) {
        List<ConvertFieldMapping> list = mappingByNode.get(nodePath);
        if (list == null || list.isEmpty()) {
            return false;
        }
        for (ConvertFieldMapping mapping : list) {
            if (mapping == null || Boolean.TRUE.equals(mapping.getSkip())) {
                continue;
            }
            if (StringUtils.isEmpty(mapping.getUiField())
                    || StringUtils.isEmpty(mapping.getTable())
                    || StringUtils.isEmpty(mapping.getColumn())) {
                return false;
            }
        }
        return true;
    }

    private Map<String, List<ConvertFieldMapping>> groupMappings(List<ConvertFieldMapping> mappings) {
        Map<String, List<ConvertFieldMapping>> grouped = new LinkedHashMap<>();
        for (ConvertFieldMapping mapping : mappings) {
            if (mapping == null || StringUtils.isEmpty(mapping.getNodePath())) {
                continue;
            }
            grouped.computeIfAbsent(mapping.getNodePath(), k -> new ArrayList<>()).add(mapping);
        }
        return grouped;
    }

    private String nextUniqueCode(String nodePath, String kind, Set<String> usedCodes) {
        String prefix = "chart".equals(kind) ? "api_chart_" : "api_stats_";
        String slug = nodePath.replaceAll("[^a-zA-Z0-9_]", "_").toLowerCase();
        if (slug.startsWith("workbench_")) {
            slug = slug.substring("workbench_".length());
        }
        if (slug.length() > 36) {
            slug = slug.substring(0, 36);
        }
        if (StringUtils.isEmpty(slug)) {
            slug = "node";
        }
        String code = prefix + slug;
        int suffix = 1;
        while (usedCodes.contains(code)) {
            code = prefix + slug + "_" + suffix;
            suffix++;
        }
        usedCodes.add(code);
        return code;
    }

    public static final class ValidationResult {
        private boolean approved;
        private String errorCode;
        private String message;
        private List<String> missingNodePaths = new ArrayList<>();

        public boolean isApproved() {
            return approved;
        }

        public void setApproved(boolean approved) {
            this.approved = approved;
        }

        public String getErrorCode() {
            return errorCode;
        }

        public void setErrorCode(String errorCode) {
            this.errorCode = errorCode;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public List<String> getMissingNodePaths() {
            return missingNodePaths;
        }

        public void setMissingNodePaths(List<String> missingNodePaths) {
            this.missingNodePaths = missingNodePaths;
        }
    }
}
