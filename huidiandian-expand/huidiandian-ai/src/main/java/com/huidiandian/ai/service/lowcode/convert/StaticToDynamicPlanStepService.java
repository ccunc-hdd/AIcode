package com.huidiandian.ai.service.lowcode.convert;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.domain.vo.convert.BindableNode;
import com.huidiandian.ai.domain.vo.convert.BindingPlan;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.service.lowcode.StaticToDynamicContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * S1：读页、扫描、组装 BindingPlan。
 */
@Service
public class StaticToDynamicPlanStepService {

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private BindableNodeScanService scanService;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    public BindingPlan run(StaticToDynamicContext ctx) {
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "S1 正在读取页面并扫描可绑定节点...");
        Long pageId = parsePageId(ctx.getTemplateId());
        SysLcPageSource source = dynamicPageService.selectSourceById(pageId);
        if (source == null) {
            throw new ServiceException("未找到页面模板 (templateId=" + ctx.getTemplateId() + ")");
        }
        ctx.setSource(source);
        ctx.setVueSource(source.getVueSource());
        ctx.setVueSnapshot(source.getVueSource());

        Integer version = source.getVersion();
        if (version == null || version <= 0) {
            version = 1;
        }
        ctx.setExpectedVersion(version);

        List<BindableNode> nodes = scanService.scan(source.getVueSource(), source, ctx.getVo());
        List<DataSourceDecision> suggestedDecisions = scanService.suggestDecisions(nodes);
        normalizeSingleTableRouting(nodes, suggestedDecisions, ctx);

        BindingPlan plan = new BindingPlan();
        plan.setNodes(nodes);
        plan.setSuggestedConvertFieldMappings(
                scanService.suggestFieldMappings(nodes, source, ctx.getVo()));
        plan.setSuggestedDecisions(suggestedDecisions);
        plan.setExpectedVersion(version);
        ctx.setBindingPlan(plan);
        return plan;
    }

    private void normalizeSingleTableRouting(List<BindableNode> nodes,
            List<DataSourceDecision> decisions, StaticToDynamicContext ctx) {
        if (nodes == null || decisions == null) {
            return;
        }
        for (int i = 0; i < nodes.size() && i < decisions.size(); i++) {
            BindableNode node = nodes.get(i);
            DataSourceDecision decision = decisions.get(i);
            if (!StringUtils.equals(node.getNodePath(), decision.getNodePath())) {
                continue;
            }
            int bizCount = node.getSuggestBusinessTableCount() != null
                    ? node.getSuggestBusinessTableCount() : 1;
            if ("custom_sql".equals(decision.getSource()) && bizCount <= 1) {
                String fallback = "form".equals(node.getKind()) ? "builtin_crud" : "builtin_list";
                decision.setSource(fallback);
                decision.setTable(scanService.pickPrimaryTable(node));
                ctx.getWarnings().add("节点 " + node.getNodePath()
                        + " 建议 custom_sql 但业务表≤1，已改写为 " + fallback);
            }
        }
    }

    private Long parsePageId(String templateId) {
        if (StringUtils.isEmpty(templateId)) {
            throw new ServiceException("templateId 不能为空");
        }
        try {
            return Long.valueOf(templateId);
        } catch (NumberFormatException ex) {
            throw new ServiceException("templateId 非法: " + templateId);
        }
    }
}
