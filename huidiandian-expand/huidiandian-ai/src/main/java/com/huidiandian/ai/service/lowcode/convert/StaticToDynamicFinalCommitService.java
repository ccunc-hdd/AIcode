package com.huidiandian.ai.service.lowcode.convert;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.domain.vo.convert.DegradedNode;
import com.huidiandian.ai.service.lowcode.StaticToDynamicContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageVersionMapper;

/**
 * S7：快照 → CAS 写页 → accept 草稿。
 */
@Service
public class StaticToDynamicFinalCommitService {

    private static final Logger log = LoggerFactory.getLogger(StaticToDynamicFinalCommitService.class);
    private static final DateTimeFormatter VERSION_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcPageVersionMapper pageVersionMapper;

    @Autowired
    private PageOptimizeDataServicePersister dataServicePersister;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Transactional(rollbackFor = Exception.class)
    public CommitResult commit(StaticToDynamicContext ctx) throws Exception {
        SysLcPageSource source = ctx.getSource();
        if (source == null || source.getId() == null) {
            throw new ServiceException("页面上下文缺失");
        }
        String username = source.getUpdateBy() != null ? source.getUpdateBy()
                : (source.getCreateBy() != null ? source.getCreateBy() : "admin");

        insertSnapshot(source, ctx.getVueSnapshot(), username);

        String bindingJson = buildBindingJson(ctx);
        int affected = pageSourceMapper.casUpdateVueAndBinding(
                source.getId(), ctx.getVueSource(), bindingJson,
                ctx.getExpectedVersion(), username);
        if (affected <= 0) {
            dataServicePersister.rejectDrafts(ctx.getSessionId(), source.getId(), ctx.getSessionId());
            throw new ServiceException(LowcodeAgentConstants.CODE_VERSION_CONFLICT);
        }

        int accepted = 0;
        try {
            boolean hadPending = dataServicePersister.hasPendingDrafts(
                    ctx.getSessionId(), source.getId(), ctx.getSessionId());
            accepted = dataServicePersister.acceptDrafts(
                    ctx.getSessionId(), source.getId(), ctx.getSessionId(), username);
            if (hadPending && accepted <= 0) {
                throw new ServiceException("存在待提交草稿但未 accept 成功");
            }
            if (ctx.getServiceDrafts() != null) {
                for (var service : ctx.getServiceDrafts()) {
                    if (service == null || StringUtils.isEmpty(service.getCode())) {
                        continue;
                    }
                    Map<String, Object> payload = new LinkedHashMap<>();
                    payload.put("code", service.getCode());
                    payload.put("id", service.getId());
                    sseHelper.sendEvent(ctx.getEmitter(), "dataServiceSaved",
                            "数据服务已 accept: " + service.getCode(), payload);
                }
            }
        } catch (Exception ex) {
            log.error("convert S7 accept 草稿失败 pageId={} sessionId={}", source.getId(), ctx.getSessionId(), ex);
            throw new ServiceException(LowcodeAgentConstants.CODE_COMMIT_FAILED + ": " + ex.getMessage());
        }

        CommitResult result = new CommitResult();
        result.setBindingJson(bindingJson);
        result.setPageVersion(ctx.getExpectedVersion() + 1);
        result.setAcceptedServiceCount(accepted);
        return result;
    }

    private void insertSnapshot(SysLcPageSource source, String oldVue, String username) {
        if (StringUtils.isEmpty(oldVue)) {
            return;
        }
        String versionNum = "convert-" + LocalDateTime.now().format(VERSION_FMT);
        SysLcPageVersion version = new SysLcPageVersion();
        version.setId(IdUtils.getSnowflakeId());
        version.setPageCode(source.getPageCode());
        version.setVersionNum(versionNum);
        // 转换快照仅备份 vueSource，无构建产物；库表 module_path 非空且无默认值，写入占位路径
        version.setModulePath("/convert-snapshot/" + source.getPageCode() + "/" + versionNum);
        version.setTerminalType(source.getTerminalType());
        version.setModelId(source.getModelId());
        version.setVueSource(oldVue);
        version.setStatus("0");
        version.setCreateBy(username);
        version.setCreateTime(new Date());
        pageVersionMapper.insert(version);
    }

    private String buildBindingJson(StaticToDynamicContext ctx) {
        JSONObject root = new JSONObject();
        List<Map<String, Object>> fieldMappings = new ArrayList<>();
        Map<String, DegradedNode> degradedByPath = new LinkedHashMap<>();
        if (ctx.getDegradedNodes() != null) {
            for (DegradedNode node : ctx.getDegradedNodes()) {
                if (node != null && StringUtils.isNotEmpty(node.getNodePath())) {
                    degradedByPath.put(node.getNodePath(), node);
                }
            }
        }
        if (ctx.getConfirmedDecisions() != null) {
            for (DataSourceDecision decision : ctx.getConfirmedDecisions()) {
                if (decision == null || StringUtils.isEmpty(decision.getNodePath())) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("nodePath", decision.getNodePath());
                item.put("action", decision.getAction());
                item.put("source", decision.getSource());
                if (StringUtils.isNotEmpty(decision.getTable())) {
                    item.put("table", decision.getTable());
                }
                if (StringUtils.isNotEmpty(decision.getServiceCode())) {
                    item.put("serviceCode", decision.getServiceCode());
                }
                DegradedNode degraded = degradedByPath.get(decision.getNodePath());
                if (degraded != null) {
                    item.put("degraded", true);
                    item.put("degradedReason", degraded.getReason());
                    item.put("source", "mock");
                    item.put("action", StaticToDynamicConvertConfirmHelper.ACTION_KEEP_MOCK);
                }
                fieldMappings.add(item);
            }
        }
        root.put("fieldMappings", fieldMappings);
        return JSON.toJSONString(root);
    }

    public static final class CommitResult {
        private String bindingJson;
        private int pageVersion;
        private int acceptedServiceCount;

        public String getBindingJson() {
            return bindingJson;
        }

        public void setBindingJson(String bindingJson) {
            this.bindingJson = bindingJson;
        }

        public int getPageVersion() {
            return pageVersion;
        }

        public void setPageVersion(int pageVersion) {
            this.pageVersion = pageVersion;
        }

        public int getAcceptedServiceCount() {
            return acceptedServiceCount;
        }

        public void setAcceptedServiceCount(int acceptedServiceCount) {
            this.acceptedServiceCount = acceptedServiceCount;
        }
    }
}
