package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 页面优化流程中解析、校验并落库 AI 输出的自定义 SQL 数据服务。
 * <p>
 * 新建：补齐默认字段与 configJson.aiConfig；修改：按非空字段 merge，保留原 config。
 */
@Component
public class PageOptimizeDataServicePersister {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeDataServicePersister.class);

    private static final Pattern JSON_FENCE = Pattern.compile("```json\\s*([\\s\\S]*?)\\s*```");

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    /**
     * 从 AI 输出中解析 ```json``` 数据服务配置。
     */
    public List<SysLcDataService> parseFromAiOutput(String content) {
        return parseFromAiOutput(content, dataServiceHelper);
    }

    /**
     * 可注入 helper 的解析入口，便于单测。
     */
    static List<SysLcDataService> parseFromAiOutput(String content, LowcodeDataServiceHelper helper) {
        List<SysLcDataService> list = new ArrayList<>();
        if (StringUtils.isEmpty(content)) {
            return list;
        }
        Matcher matcher = JSON_FENCE.matcher(content);
        while (matcher.find()) {
            String jsonStr = matcher.group(1).trim();
            try {
                if (jsonStr.startsWith("[")) {
                    List<SysLcDataService> parsed = helper != null
                            ? helper.parseDataServiceJson(jsonStr)
                            : JSON.parseArray(jsonStr, SysLcDataService.class);
                    if (parsed != null) {
                        list.addAll(parsed);
                    }
                } else if (jsonStr.startsWith("{")) {
                    if (helper != null) {
                        List<SysLcDataService> wrapped = helper.parseDataServiceJson("[" + jsonStr + "]");
                        if (wrapped != null) {
                            list.addAll(wrapped);
                        }
                    } else {
                        SysLcDataService service = JSON.parseObject(jsonStr, SysLcDataService.class);
                        if (service != null) {
                            list.add(service);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("解析数据服务配置 JSON 失败: {}", jsonStr, e);
            }
        }
        return list;
    }

    /**
     * 校验并落库；单条失败仅 warning，不抛出。
     *
     * @param progress 进度回调（可为 null）
     */
    public void persistFromAiOutput(String aiOutput, Long pageId, String username, Consumer<String> progress) {
        List<SysLcDataService> services = parseFromAiOutput(aiOutput);
        if (services.isEmpty()) {
            return;
        }
        // 同一次输出按 code 去重，后者覆盖前者
        Map<String, SysLcDataService> uniqueByCode = new LinkedHashMap<>();
        for (SysLcDataService service : services) {
            if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                uniqueByCode.put(service.getCode(), service);
            }
        }
        if (uniqueByCode.isEmpty()) {
            return;
        }
        notify(progress, "检测到 AI 自动生成了 " + uniqueByCode.size() + " 个数据服务配置，正在保存/更新至数据库...");
        for (SysLcDataService incoming : uniqueByCode.values()) {
            try {
                persistOne(incoming, pageId, username, progress);
            } catch (Exception ex) {
                log.error("页面优化保存数据服务 [{}] 失败", incoming.getCode(), ex);
                notify(progress, "⚠️ 数据服务 [" + incoming.getCode() + "] 保存失败，已跳过: " + ex.getMessage());
            }
        }
    }

    private void persistOne(SysLcDataService incoming, Long pageId, String username, Consumer<String> progress) {
        String code = incoming.getCode();
        if (dataServiceHelper.isPlaceholderServiceCode(code)) {
            notify(progress, "⚠️ 数据服务编码 [" + code + "] 为占位值，已跳过");
            return;
        }

        SysLcDataService exist = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
        String sqlToValidate = StringUtils.isNotEmpty(incoming.getCustomSql())
                ? incoming.getCustomSql()
                : (exist != null ? exist.getCustomSql() : null);
        if (StringUtils.isEmpty(sqlToValidate)) {
            notify(progress, "⚠️ 数据服务 [" + code + "] 缺少 customSql，已跳过");
            return;
        }
        String validateResult = sqlHelper.validateSql(sqlToValidate);
        if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validateResult)) {
            notify(progress, "⚠️ 数据服务 [" + code + "] SQL 校验未通过，已跳过: " + validateResult);
            return;
        }

        if (exist != null) {
            SysLcDataService merged = mergeForUpdate(exist, incoming, username);
            sysLcDataServiceService.updateSysLcDataService(merged);
            notify(progress, "数据服务接口 [" + code + "] 已合并更新");
        } else {
            SysLcDataService created = enrichForInsert(incoming, pageId, username);
            sysLcDataServiceService.insertSysLcDataService(created);
            notify(progress, "数据服务接口 [" + code + "] 已成功创建");
        }
    }

    /**
     * 新建默认字段与 configJson.aiConfig。
     */
    static SysLcDataService enrichForInsert(SysLcDataService incoming, Long pageId, String username) {
        SysLcDataService service = new SysLcDataService();
        service.setId(IdUtils.getSnowflakeId());
        service.setCode(incoming.getCode());
        service.setPageId(pageId);
        service.setType("2");
        service.setStatus(StringUtils.isNotEmpty(incoming.getStatus()) ? incoming.getStatus() : "0");
        service.setDelFlag("0");
        service.setCreateBy(username);
        service.setUpdateBy(username);
        service.setName(StringUtils.isNotEmpty(incoming.getName()) ? incoming.getName() : incoming.getCode());
        service.setCustomSql(incoming.getCustomSql());
        service.setReqParamsJson(incoming.getReqParamsJson());
        service.setResParamsJson(incoming.getResParamsJson());
        service.setRequirementDesc(incoming.getRequirementDesc());
        service.setConfigJson(buildDefaultConfigJson(incoming.getCustomSql()));
        return service;
    }

    /**
     * 仅覆盖 AI 输出中非空字段；保留原 configJson，SQL 变更时同步 aiConfig.aiSql。
     */
    static SysLcDataService mergeForUpdate(SysLcDataService exist, SysLcDataService incoming, String username) {
        SysLcDataService merged = new SysLcDataService();
        merged.setId(exist.getId());
        merged.setCode(exist.getCode());
        merged.setUpdateBy(username);

        if (StringUtils.isNotEmpty(incoming.getName())) {
            merged.setName(incoming.getName());
        }
        if (StringUtils.isNotEmpty(incoming.getCustomSql())) {
            merged.setCustomSql(incoming.getCustomSql());
            merged.setConfigJson(syncAiSqlInConfig(exist.getConfigJson(), incoming.getCustomSql()));
        }
        if (StringUtils.isNotEmpty(incoming.getReqParamsJson())) {
            merged.setReqParamsJson(incoming.getReqParamsJson());
        }
        if (StringUtils.isNotEmpty(incoming.getResParamsJson())) {
            merged.setResParamsJson(incoming.getResParamsJson());
        }
        if (StringUtils.isNotEmpty(incoming.getRequirementDesc())) {
            merged.setRequirementDesc(incoming.getRequirementDesc());
        }
        return merged;
    }

    /**
     * 默认 aiConfig，与一键编写落库对齐。
     */
    static String buildDefaultConfigJson(String customSql) {
        JSONObject aiConfig = new JSONObject();
        aiConfig.put("selectedModules", new JSONArray());
        aiConfig.put("functionType", "select");
        aiConfig.put("queryOutput", "list");
        aiConfig.put("pageSize", 10);
        aiConfig.put("listSize", 10);
        aiConfig.put("promptText", "");
        aiConfig.put("aiSql", customSql != null ? customSql : "");

        JSONObject configObj = new JSONObject();
        configObj.put("aiConfig", aiConfig);
        return configObj.toJSONString();
    }

    /**
     * 若原 config 含 aiConfig，则更新 aiSql；否则保留原 config；原 config 为空则新建默认结构。
     */
    static String syncAiSqlInConfig(String existingConfigJson, String newSql) {
        if (StringUtils.isEmpty(existingConfigJson)) {
            return buildDefaultConfigJson(newSql);
        }
        try {
            JSONObject configObj = JSON.parseObject(existingConfigJson);
            if (configObj == null) {
                return buildDefaultConfigJson(newSql);
            }
            JSONObject aiConfig = configObj.getJSONObject("aiConfig");
            if (aiConfig != null) {
                aiConfig.put("aiSql", newSql);
                configObj.put("aiConfig", aiConfig);
            }
            return configObj.toJSONString();
        } catch (Exception e) {
            log.warn("同步 configJson.aiSql 失败，保留原 config: {}", e.getMessage());
            return existingConfigJson;
        }
    }

    private static void notify(Consumer<String> progress, String message) {
        if (progress != null) {
            progress.accept(message);
        }
    }
}
