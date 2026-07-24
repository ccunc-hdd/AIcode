package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.PageOptimizeDraftDiffVo;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcDataServiceDraftService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 数据服务草稿持久化：写入 pending 草稿、Accept 合并正式表、Reject 保留历史。
 * <p>
 * 页面优化与一键编写共用；页面优化经 AI 输出解析后写草稿并由用户 Accept，
 * 一键编写在流水线门禁全部通过后自动 Accept（非人工审阅）。
 */
@Component
public class PageOptimizeDataServicePersister {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeDataServicePersister.class);

    private static final Pattern JSON_FENCE = Pattern.compile("```json\\s*([\\s\\S]*?)\\s*```");

    public static final String ACTION_ADD = "add";
    public static final String ACTION_MODIFY = "modify";

    /**
     * 草稿写入结果，用于区分纯增量合法跳过与实际写入失败。
     */
    public static class DraftSaveResult {

        private final int candidateCount;
        private final int savedCount;
        private final int skippedExistingCount;
        private final int invalidCount;
        /** code → 校验/写入失败原因（成功写入的 code 不在此 map） */
        private final Map<String, String> failures;

        DraftSaveResult(int candidateCount, int savedCount, int skippedExistingCount, int invalidCount) {
            this(candidateCount, savedCount, skippedExistingCount, invalidCount, Map.of());
        }

        DraftSaveResult(int candidateCount, int savedCount, int skippedExistingCount, int invalidCount,
                Map<String, String> failures) {
            this.candidateCount = candidateCount;
            this.savedCount = savedCount;
            this.skippedExistingCount = skippedExistingCount;
            this.invalidCount = invalidCount;
            this.failures = failures == null || failures.isEmpty()
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(failures));
        }

        public int getCandidateCount() {
            return candidateCount;
        }

        public int getSavedCount() {
            return savedCount;
        }

        public int getSkippedExistingCount() {
            return skippedExistingCount;
        }

        public Map<String, String> getFailures() {
            return failures;
        }

        public boolean isAllSkippedExisting() {
            return candidateCount > 0 && invalidCount == 0 && candidateCount == skippedExistingCount;
        }

        public boolean isComplete() {
            return invalidCount == 0 && candidateCount == savedCount + skippedExistingCount;
        }
    }

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private ISysLcDataServiceDraftService draftService;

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
     * 校验并将 AI 输出写入草稿表（不写正式表）。页面优化路径：已存在 code 记为 modify。
     *
     * @return 成功写入草稿的条数
     */
    public int saveDraftsFromAiOutput(String aiOutput, String sessionId, Long pageId, String batchId,
            String username, Consumer<String> progress) {
        return saveDraftsFromAiOutput(aiOutput, sessionId, pageId, batchId, username, null, progress);
    }

    public int saveDraftsFromAiOutput(String aiOutput, String sessionId, Long pageId, String batchId,
            String username, Long ownerUserId, Consumer<String> progress) {
        return saveDraftsFromAiOutput(aiOutput, sessionId, pageId, batchId, username, ownerUserId, null, progress);
    }

    public int saveDraftsFromAiOutput(String aiOutput, String sessionId, Long pageId, String batchId,
            String username, Long ownerUserId, SysLcPageSource pageSource, Consumer<String> progress) {
        return saveDraftsFromAiOutputWithResult(
                aiOutput, sessionId, pageId, batchId, username, ownerUserId, pageSource, progress)
                .getSavedCount();
    }

    /**
     * 解析 AI 输出并写入草稿，返回含失败原因的结果（供门禁 backfill 注入校验反馈）。
     */
    public DraftSaveResult saveDraftsFromAiOutputWithResult(String aiOutput, String sessionId, Long pageId,
            String batchId, String username, Long ownerUserId, SysLcPageSource pageSource,
            Consumer<String> progress) {
        List<SysLcDataService> services = parseFromAiOutput(aiOutput);
        if (services.isEmpty()) {
            return new DraftSaveResult(0, 0, 0, 0);
        }
        notify(progress, "检测到 AI 自动生成了 " + services.size() + " 个数据服务配置，正在写入草稿...");
        return saveDraftsFromServicesWithResult(
                services, sessionId, pageId, batchId, username, ownerUserId, false, pageSource, progress);
    }

    /**
     * 将已解析的数据服务列表写入草稿表（同 batch+code upsert pending，不写正式表）。
     *
     * @param insertOnly true 时跳过正式表已存在的 code（一键编写纯增量语义）；false 时已存在记为 modify
     * @return 成功写入草稿的条数
     */
    public int saveDraftsFromServices(List<SysLcDataService> services, String sessionId, Long pageId,
            String batchId, String username, boolean insertOnly, Consumer<String> progress) {
        return saveDraftsFromServices(services, sessionId, pageId, batchId, username, null, insertOnly, progress);
    }

    public int saveDraftsFromServices(List<SysLcDataService> services, String sessionId, Long pageId,
            String batchId, String username, Long ownerUserId, boolean insertOnly, Consumer<String> progress) {
        return saveDraftsFromServices(
                services, sessionId, pageId, batchId, username, ownerUserId, insertOnly, null, progress);
    }

    public int saveDraftsFromServices(List<SysLcDataService> services, String sessionId, Long pageId,
            String batchId, String username, Long ownerUserId, boolean insertOnly, SysLcPageSource pageSource,
            Consumer<String> progress) {
        return saveDraftsFromServicesWithResult(
                services, sessionId, pageId, batchId, username, ownerUserId, insertOnly, pageSource, progress)
                .getSavedCount();
    }

    /**
     * 写入草稿并返回候选、成功、正式表已存在跳过的分类计数。
     */
    public DraftSaveResult saveDraftsFromServicesWithResult(List<SysLcDataService> services, String sessionId,
            Long pageId, String batchId, String username, boolean insertOnly, Consumer<String> progress) {
        return saveDraftsFromServicesWithResult(
                services, sessionId, pageId, batchId, username, null, insertOnly, progress);
    }

    /**
     * 写入草稿并返回候选、成功、正式表已存在跳过的分类计数。
     */
    public DraftSaveResult saveDraftsFromServicesWithResult(List<SysLcDataService> services, String sessionId,
            Long pageId, String batchId, String username, Long ownerUserId, boolean insertOnly,
            Consumer<String> progress) {
        return saveDraftsFromServicesWithResult(
                services, sessionId, pageId, batchId, username, ownerUserId, insertOnly, null, progress);
    }

    /**
     * 写入草稿并返回候选、成功、正式表已存在跳过的分类计数。
     */
    public DraftSaveResult saveDraftsFromServicesWithResult(List<SysLcDataService> services, String sessionId,
            Long pageId, String batchId, String username, Long ownerUserId, boolean insertOnly,
            SysLcPageSource pageSource, Consumer<String> progress) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            notify(progress, "⚠️ 缺少 sessionId/pageId/batchId，跳过数据服务草稿写入");
            return new DraftSaveResult(0, 0, 0, 0);
        }
        if (services == null || services.isEmpty()) {
            return new DraftSaveResult(0, 0, 0, 0);
        }
        Map<String, SysLcDataService> uniqueByCode = new LinkedHashMap<>();
        int invalidCount = 0;
        for (SysLcDataService service : services) {
            if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                uniqueByCode.put(service.getCode(), service);
            } else {
                invalidCount++;
            }
        }
        if (uniqueByCode.isEmpty()) {
            return new DraftSaveResult(0, 0, 0, invalidCount);
        }
        int saved = 0;
        int skippedExisting = 0;
        Map<String, String> failures = new LinkedHashMap<>();
        for (SysLcDataService incoming : uniqueByCode.values()) {
            try {
                if (insertOnly) {
                    SysLcDataService exist = sysLcDataServiceService.selectSysLcDataServiceByCode(incoming.getCode());
                    if (exist != null) {
                        skippedExisting++;
                        notify(progress, "数据服务 [" + incoming.getCode() + "] 正式表已存在，跳过草稿（增量）");
                        continue;
                    }
                }
                String failReason = saveOneDraft(incoming, sessionId, pageId, batchId, username, ownerUserId,
                        pageSource, progress);
                if (failReason == null) {
                    saved++;
                } else {
                    failures.put(incoming.getCode(), failReason);
                }
            } catch (ServiceException ex) {
                // 并发冲突 / 参数非法 / 唯一键冲突等：整轮硬失败，禁止假成功
                throw ex;
            } catch (DataAccessException ex) {
                throw new ServiceException(
                        "数据服务草稿写入失败 [" + incoming.getCode() + "]: " + ex.getMessage());
            } catch (Exception ex) {
                log.error("保存数据服务草稿 [{}] 失败", incoming.getCode(), ex);
                String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                failures.put(incoming.getCode(), msg);
                notify(progress, "⚠️ 数据服务草稿 [" + incoming.getCode() + "] 保存失败，已跳过: " + msg);
            }
        }
        if (insertOnly && skippedExisting > 0) {
            notify(progress, "已跳过正式表已存在编码 " + skippedExisting + " 个");
        }
        return new DraftSaveResult(uniqueByCode.size(), saved, skippedExisting, invalidCount, failures);
    }

    /**
     * Accept：将指定批次 pending 草稿合并到正式表，并标记 accepted。
     *
     * @return 成功提交条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int acceptDrafts(String sessionId, Long pageId, String batchId, String username) {
        return acceptDrafts(sessionId, pageId, batchId, username, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public int acceptDrafts(String sessionId, Long pageId, String batchId, String username, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            throw new ServiceException("sessionId/pageId/batchId 不能为空");
        }
        List<SysLcDataServiceDraft> drafts = draftService.selectPendingBySessionPageBatchForUpdate(
                sessionId, pageId, batchId);
        if (drafts == null || drafts.isEmpty()) {
            return 0;
        }
        if (ownerUserId != null) {
            for (SysLcDataServiceDraft draft : drafts) {
                if (draft.getOwnerUserId() != null && !ownerUserId.equals(draft.getOwnerUserId())) {
                    throw new ServiceException("无权提交他人数据服务草稿", 403);
                }
            }
        }
        List<SysLcDataService> validServices = new ArrayList<>();
        for (SysLcDataServiceDraft draft : drafts) {
            SysLcDataService incoming = restoreFromDraft(draft);
            if (incoming == null || StringUtils.isEmpty(incoming.getCode())
                    || StringUtils.isEmpty(incoming.getCustomSql())) {
                throw new ServiceException("存在无效数据服务草稿，拒绝批量提交");
            }
            validServices.add(incoming);
        }
        int committed = 0;
        for (SysLcDataService incoming : validServices) {
            persistOneFormal(incoming, pageId, username);
            committed++;
        }
        draftService.markAcceptedBySessionPageBatch(sessionId, pageId, batchId, ownerUserId);
        return committed;
    }

    /**
     * Reject：将指定批次 pending 标记为 rejected，保留历史，不改正式表。
     *
     * @return 标记条数
     */
    public int rejectDrafts(String sessionId, Long pageId, String batchId) {
        return rejectDrafts(sessionId, pageId, batchId, null);
    }

    public int rejectDrafts(String sessionId, Long pageId, String batchId, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            throw new ServiceException("sessionId/pageId/batchId 不能为空");
        }
        return draftService.markRejectedBySessionPageBatch(sessionId, pageId, batchId, ownerUserId);
    }

    /**
     * 将会话下全部 pending 标记 rejected（结束会话 / 流水线失败清理）。
     */
    public int rejectAllPendingDrafts(String sessionId, Long pageId) {
        return rejectAllPendingDrafts(sessionId, pageId, null);
    }

    public int rejectAllPendingDrafts(String sessionId, Long pageId, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null) {
            return 0;
        }
        return draftService.markRejectedBySessionAndPage(sessionId, pageId, ownerUserId);
    }

    /**
     * 查询指定批次是否存在待提交草稿。
     */
    public boolean hasPendingDrafts(String sessionId, Long pageId, String batchId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            return false;
        }
        List<SysLcDataServiceDraft> drafts = draftService.selectPendingBySessionPageBatch(
                sessionId, pageId, batchId);
        return drafts != null && !drafts.isEmpty();
    }

    /**
     * 找出 Vue 中 {@code getLcData('api_*')} 引用、但正式表与本批次 pending 草稿均不存在的编码。
     * <p>
     * 用于页面优化 success 前门禁：避免「页面已改、服务未落库」导致访问时报未找到。
     */
    public List<String> findUnresolvedReferencedCodes(String vueSource, String sessionId, Long pageId,
            String batchId) {
        List<String> missing = new ArrayList<>();
        if (StringUtils.isEmpty(vueSource)) {
            return missing;
        }
        Set<String> referenced = extractGetLcDataCodes(vueSource);
        if (referenced.isEmpty()) {
            return missing;
        }
        Set<String> covered = new LinkedHashSet<>();
        if (StringUtils.isNotEmpty(sessionId) && pageId != null && StringUtils.isNotEmpty(batchId)) {
            List<SysLcDataServiceDraft> drafts = draftService.selectPendingBySessionPageBatch(
                    sessionId, pageId, batchId);
            if (drafts != null) {
                for (SysLcDataServiceDraft draft : drafts) {
                    if (draft != null && StringUtils.isNotEmpty(draft.getServiceCode())) {
                        covered.add(draft.getServiceCode());
                    }
                }
            }
        }
        for (String code : referenced) {
            if (covered.contains(code)) {
                continue;
            }
            SysLcDataService exist = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
            if (exist != null) {
                covered.add(code);
                continue;
            }
            missing.add(code);
        }
        return missing;
    }

    static Set<String> extractGetLcDataCodes(String vueSource) {
        Set<String> codes = new LinkedHashSet<>();
        if (StringUtils.isEmpty(vueSource)) {
            return codes;
        }
        Matcher matcher = Pattern.compile(
                "\\bgetLcData\\s*\\(\\s*['\"](api_[a-zA-Z0-9_]+)['\"]").matcher(vueSource);
        while (matcher.find()) {
            codes.add(matcher.group(1));
        }
        return codes;
    }

    /**
     * 页面已引用但草稿未落库时，生成「只补 ```json```」重试提示（面向业务用户：系统自动补齐，无需改需求表述）。
     */
    public static String buildMissingCodesBackfillPrompt(List<String> missingCodes, String priorUserPrompt) {
        return buildMissingCodesBackfillPrompt(missingCodes, priorUserPrompt, null);
    }

    /**
     * @param priorValidationErrors 本轮已失败的 code→原因（如 Unknown column），须写入提示供修正
     */
    public static String buildMissingCodesBackfillPrompt(List<String> missingCodes, String priorUserPrompt,
            Map<String, String> priorValidationErrors) {
        StringBuilder sb = new StringBuilder();
        // 禁止粘贴完整 userPrompt（常含整页 Vue，易导致超大请求/断连）；仅保留短摘要作上下文
        if (StringUtils.isNotEmpty(priorUserPrompt)) {
            String excerpt = priorUserPrompt.length() > 1200
                    ? priorUserPrompt.substring(0, 1200) + "\n…(上下文已截断)\n"
                    : priorUserPrompt;
            sb.append(excerpt).append("\n\n");
        }
        sb.append("【数据服务配置补齐 — 强制】页面已调用 getLcData，但下列编码尚未写入草稿，")
                .append("导致无法交付给业务用户审阅。请只输出一个 ```json``` 数组（禁止 SEARCH/REPLACE、禁止解释），")
                .append("为每个编码各写一条完整配置，code 必须与下表逐字一致。")
                .append("允许多条服务搭配（如先 SELECT 再条件 INSERT），一次数组里全部给出：\n");
        if (missingCodes != null) {
            for (String code : missingCodes) {
                if (StringUtils.isNotEmpty(code)) {
                    sb.append("- ").append(code).append('\n');
                }
            }
        }
        if (priorValidationErrors != null && !priorValidationErrors.isEmpty()) {
            sb.append("【上次草稿校验失败 — 必须按此修正，禁止重复同样错误】\n");
            for (Map.Entry<String, String> entry : priorValidationErrors.entrySet()) {
                if (entry == null || StringUtils.isEmpty(entry.getKey())) {
                    continue;
                }
                sb.append("- ").append(entry.getKey()).append(": ")
                        .append(entry.getValue() != null ? entry.getValue() : "").append('\n');
            }
        }
        sb.append("规则：\n")
                .append("- 表名/列名只能来自用户提示「2.4」白名单；白名单无 del_flag/year/reportyear 等列时禁止写入 SQL；\n")
                .append("- 年度列禁止默认写 year：白名单有 reportyear 则用 reportyear，须逐字抄写 2.4；\n")
                .append("- 编码名含 find/Infotype/Category/分类/Path/path：SELECT 必须查 sys_category_tree（")
                .append("category_type={业务表}_{字段}），返回 id/node_name；")
                .append("禁止 SELECT id FROM 业务表 WHERE category_id=:categoryId 冒充查分类树；")
                .append("需要祖先路径时可用 WITH RECURSIVE ... SELECT（允许 CTE），禁止 WITH 后接 DELETE/UPDATE/DDL；\n")
                .append("- 编码名含 ensure/default/init/写入/insert：用 INSERT ... SELECT :id ... FROM DUAL")
                .append(" WHERE NOT EXISTS；主键列 id 值为 :id；年度/类型列名以 2.4 为准；\n")
                .append("- 用户要「两个服务」时，一次数组须同时给出 SELECT+INSERT，禁止只补一条；\n")
                .append("- 禁止 DELETE/UPDATE/DDL；参数用 :paramName；须含 name/code/customSql/reqParamsJson/resParamsJson。\n");
        return sb.toString();
    }

    /**
     * 查询批次草稿 Diff（before=base_json，after=draft_json）。
     */
    public List<PageOptimizeDraftDiffVo> listDraftDiffs(String sessionId, Long pageId, String batchId) {
        return listDraftDiffs(sessionId, pageId, batchId, null);
    }

    public List<PageOptimizeDraftDiffVo> listDraftDiffs(String sessionId, Long pageId, String batchId,
            Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || StringUtils.isEmpty(batchId)) {
            throw new ServiceException("sessionId/pageId/batchId 不能为空");
        }
        List<SysLcDataServiceDraft> drafts = draftService.selectBySessionPageBatch(
                sessionId, pageId, batchId, ownerUserId);
        List<PageOptimizeDraftDiffVo> result = new ArrayList<>();
        if (drafts == null) {
            return result;
        }
        for (SysLcDataServiceDraft draft : drafts) {
            result.add(toDiffVo(draft));
        }
        return result;
    }

    /**
     * @return null 表示写入成功；非 null 为失败原因（已 notify）
     */
    private String saveOneDraft(SysLcDataService incoming, String sessionId, Long pageId, String batchId,
            String username, Long ownerUserId, SysLcPageSource pageSource, Consumer<String> progress) {
        String code = incoming.getCode();
        if (dataServiceHelper.isPlaceholderServiceCode(code)) {
            String reason = "占位值编码，已跳过";
            notify(progress, "⚠️ 数据服务编码 [" + code + "] 为占位值，已跳过");
            return reason;
        }

        SysLcDataService exist = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
        String sqlToValidate = StringUtils.isNotEmpty(incoming.getCustomSql())
                ? incoming.getCustomSql()
                : (exist != null ? exist.getCustomSql() : null);
        if (StringUtils.isEmpty(sqlToValidate)) {
            String reason = "缺少 customSql";
            notify(progress, "数据服务 [" + code + "] 草稿校验失败: " + reason);
            return reason;
        }
        String validateResult = sqlHelper.validateSql(sqlToValidate, pageSource);
        if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validateResult)) {
            String reason = firstValidationError(validateResult);
            notify(progress, "数据服务 [" + code + "] 草稿校验失败: " + reason);
            return reason;
        }
        String contractError = validateResponseContract(code, sqlToValidate, incoming, exist);
        if (contractError != null) {
            notify(progress, "数据服务 [" + code + "] 草稿校验失败: " + contractError);
            return contractError;
        }

        SysLcDataServiceDraft draft = new SysLcDataServiceDraft();
        draft.setSessionId(sessionId);
        draft.setPageId(pageId);
        draft.setBatchId(batchId);
        draft.setServiceCode(code);
        draft.setDraftSql(sqlToValidate);
        draft.setDraftJson(toDraftJson(incoming));
        draft.setBaseJson(exist != null ? toDraftJson(exist) : null);
        draft.setCreateBy(username);
        draft.setOwnerUserId(ownerUserId);
        if (exist != null) {
            draft.setAction(ACTION_MODIFY);
            draft.setOriginSql(exist.getCustomSql());
        } else {
            draft.setAction(ACTION_ADD);
        }
        int affectedRows = draftService.upsertPending(draft);
        if (affectedRows <= 0) {
            String reason = "草稿写入未更新任何数据";
            notify(progress, "⚠️ 数据服务 [" + code + "] " + reason);
            return reason;
        }
        notify(progress, "数据服务 [" + code + "] 已写入草稿（" + draft.getAction()
                + "，仅草稿，确认后生效）");
        return null;
    }

    /**
     * 修改已有服务时：SELECT 别名须覆盖现有响应契约（resParamsJson 或旧 SQL 别名）。
     * 若 resParamsJson 曾被错误解析污染（如把 IN (1,2) 拆成伪字段），则以旧 SQL 的 AS 别名为准做交集过滤。
     * INSERT / 新建（exist == null）无历史消费契约，直接跳过。
     * <p>
     * 注意：一键编写规则路径下 resParams 常含无 AS 裸列（如 {@code SELECT xczt, COUNT(*) AS count}），
     * 而 {@link #extractSelectAliases} 只认 AS；若对新建服务用 incoming.resParams 自洽校验会误报。
     */
    static String validateResponseContract(String code, String sql, SysLcDataService incoming,
            SysLcDataService exist) {
        if (isInsertSql(sql)) {
            return null;
        }
        // 新建无页面历史消费字段；禁止用同源 resParams 对「仅 AS」抽取做自洽误杀
        if (exist == null) {
            return null;
        }
        Set<String> expected = new LinkedHashSet<>();
        Set<String> fromRes = extractResParamNames(exist.getResParamsJson());
        Set<String> fromSql = extractSelectOutputNames(exist.getCustomSql());
        if (!fromRes.isEmpty() && !fromSql.isEmpty()) {
            for (String name : fromRes) {
                if (containsIgnoreCase(fromSql, name)) {
                    expected.add(name);
                }
            }
            if (expected.isEmpty()) {
                expected.addAll(fromSql);
            }
        } else if (!fromRes.isEmpty()) {
            expected.addAll(fromRes);
        } else {
            expected.addAll(fromSql);
        }
        if (expected.isEmpty()) {
            return null;
        }
        Set<String> actual = extractSelectOutputNames(sql);
        if (actual.isEmpty() && incoming != null) {
            actual.addAll(extractResParamNames(incoming.getResParamsJson()));
        }
        List<String> missing = new ArrayList<>();
        for (String key : expected) {
            if (!containsIgnoreCase(actual, key)) {
                missing.add(key);
            }
        }
        if (missing.isEmpty()) {
            return null;
        }
        return "响应别名缺失（页面可能已消费）: " + String.join(", ", missing)
                + "；当前 SELECT 别名=" + (actual.isEmpty() ? "无" : String.join(", ", actual))
                + "。修改服务 [" + code + "] 时须保持原 code，并用 AS 覆盖上述别名。";
    }

    static Set<String> extractResParamNames(String resParamsJson) {
        Set<String> names = new LinkedHashSet<>();
        if (StringUtils.isEmpty(resParamsJson)) {
            return names;
        }
        try {
            JSONArray array = JSON.parseArray(resParamsJson);
            if (array == null) {
                return names;
            }
            for (int i = 0; i < array.size(); i++) {
                JSONObject obj = array.getJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String name = obj.getString("name");
                // 仅合法标识符；排除纯数字等被逗号误拆产生的伪字段名
                if (StringUtils.isNotEmpty(name) && name.matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
                    names.add(name);
                }
            }
        } catch (Exception ignored) {
            // 契约解析失败时跳过，不阻断 SQL 校验本身
        }
        return names;
    }

    /**
     * 仅提取 {@code AS alias}；兼容旧单测。契约校验请用 {@link #extractSelectOutputNames}。
     */
    static Set<String> extractSelectAliases(String sql) {
        Set<String> aliases = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return aliases;
        }
        Pattern asPattern = Pattern.compile("\\bAS\\s+([a-zA-Z_][a-zA-Z0-9_]*)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = asPattern.matcher(sql);
        while (matcher.find()) {
            aliases.add(matcher.group(1));
        }
        return aliases;
    }

    /**
     * SELECT 输出字段：AS 别名 + 无 AS 裸列（与 W2 {@code extractOutputAliases} 对齐）。
     */
    static Set<String> extractSelectOutputNames(String sql) {
        Set<String> fields = new LinkedHashSet<>(extractSelectAliases(sql));
        if (StringUtils.isEmpty(sql)) {
            return fields;
        }
        Pattern colPattern = Pattern.compile("SELECT\\s+([\\s\\S]*?)\\s+FROM\\s", Pattern.CASE_INSENSITIVE);
        Matcher colMatcher = colPattern.matcher(sql);
        if (!colMatcher.find()) {
            return fields;
        }
        for (String part : splitSelectItems(colMatcher.group(1))) {
            String trimmed = part.trim();
            if (trimmed.isEmpty() || trimmed.toUpperCase().contains(" AS ")) {
                continue;
            }
            if (!isSimpleSelectColumn(trimmed)) {
                continue;
            }
            if (trimmed.contains(".")) {
                trimmed = trimmed.substring(trimmed.lastIndexOf('.') + 1);
            }
            trimmed = trimmed.replace("`", "");
            if (StringUtils.isNotEmpty(trimmed) && !"*".equals(trimmed)
                    && trimmed.matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
                fields.add(trimmed);
            }
        }
        return fields;
    }

    /** 按逗号拆分 SELECT 列表，括号内逗号不拆。 */
    static List<String> splitSelectItems(String selectPart) {
        List<String> items = new ArrayList<>();
        if (StringUtils.isEmpty(selectPart)) {
            return items;
        }
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (int i = 0; i < selectPart.length(); i++) {
            char ch = selectPart.charAt(i);
            if (ch == '(') {
                depth++;
                current.append(ch);
            } else if (ch == ')') {
                depth = Math.max(0, depth - 1);
                current.append(ch);
            } else if (ch == ',' && depth == 0) {
                items.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        if (current.length() > 0) {
            items.add(current.toString());
        }
        return items;
    }

    static boolean isSimpleSelectColumn(String item) {
        if (StringUtils.isEmpty(item)) {
            return false;
        }
        String trimmed = item.trim();
        if (trimmed.indexOf('(') >= 0 || trimmed.indexOf(')') >= 0) {
            return false;
        }
        String upper = trimmed.toUpperCase();
        if (upper.startsWith("CASE ") || upper.startsWith("IF ") || upper.startsWith("DISTINCT ")) {
            return false;
        }
        return trimmed.matches("`?[a-zA-Z_][a-zA-Z0-9_]*`?(\\s*\\.\\s*`?[a-zA-Z_][a-zA-Z0-9_]*`?)?");
    }

    private static boolean containsIgnoreCase(Set<String> values, String target) {
        if (values == null || StringUtils.isEmpty(target)) {
            return false;
        }
        for (String value : values) {
            if (target.equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private static String firstValidationError(String validateResult) {
        if (StringUtils.isEmpty(validateResult)) {
            return "未知校验错误";
        }
        String trimmed = validateResult.trim();
        int newline = trimmed.indexOf('\n');
        if (newline > 0) {
            return trimmed.substring(0, newline).trim();
        }
        if (trimmed.length() > 240) {
            return trimmed.substring(0, 240) + "...";
        }
        return trimmed;
    }

    private void persistOneFormal(SysLcDataService incoming, Long pageId, String username) {
        String code = incoming.getCode();
        SysLcDataService exist = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
        if (exist != null) {
            SysLcDataService merged = mergeForUpdate(exist, incoming, username);
            int affectedRows = sysLcDataServiceService.updateSysLcDataService(merged);
            if (affectedRows <= 0) {
                throw new ServiceException("数据服务 [" + code + "] 更新正式表失败");
            }
        } else {
            // selectByCode 仅查 del_flag=0；软删行仍占 uk_code，插入前先物理清掉占用
            sysLcDataServiceService.physicalDeleteByCodes(Collections.singletonList(code));
            SysLcDataService created = enrichForInsert(incoming, pageId, username);
            int affectedRows = sysLcDataServiceService.insertSysLcDataService(created);
            if (affectedRows <= 0) {
                throw new ServiceException("数据服务 [" + code + "] 写入正式表失败");
            }
        }
    }

    static PageOptimizeDraftDiffVo toDiffVo(SysLcDataServiceDraft draft) {
        PageOptimizeDraftDiffVo vo = new PageOptimizeDraftDiffVo();
        if (draft == null) {
            return vo;
        }
        vo.setDraftId(draft.getId());
        vo.setVersionNo(draft.getVersionNo());
        vo.setBatchId(draft.getBatchId());
        vo.setServiceCode(draft.getServiceCode());
        vo.setAction(draft.getAction());
        vo.setStatus(draft.getStatus());
        PageOptimizeDraftDiffVo.Snapshot before = toSnapshot(draft.getBaseJson());
        // 历史/迁移行可能缺 base_json：modify 用 origin_sql 回退 before.customSql
        if (ACTION_MODIFY.equals(draft.getAction())
                && StringUtils.isEmpty(before.getCustomSql())
                && StringUtils.isNotEmpty(draft.getOriginSql())) {
            before.setCustomSql(draft.getOriginSql());
            if (StringUtils.isEmpty(before.getName())) {
                before.setName(draft.getServiceCode());
            }
        }
        vo.setBefore(before);
        PageOptimizeDraftDiffVo.Snapshot after = toSnapshot(draft.getDraftJson());
        if (after != null && StringUtils.isEmpty(after.getCustomSql())
                && StringUtils.isNotEmpty(draft.getDraftSql())) {
            after.setCustomSql(draft.getDraftSql());
        }
        if (after != null && StringUtils.isEmpty(after.getName())) {
            after.setName(draft.getServiceCode());
        }
        vo.setAfter(after);
        return vo;
    }

    private static PageOptimizeDraftDiffVo.Snapshot toSnapshot(String json) {
        PageOptimizeDraftDiffVo.Snapshot snapshot = new PageOptimizeDraftDiffVo.Snapshot();
        if (StringUtils.isEmpty(json)) {
            return snapshot;
        }
        try {
            JSONObject obj = JSON.parseObject(json);
            if (obj == null) {
                return snapshot;
            }
            snapshot.setName(obj.getString("name"));
            snapshot.setRequirementDesc(obj.getString("requirementDesc"));
            snapshot.setCustomSql(obj.getString("customSql"));
            snapshot.setReqParamsJson(obj.getString("reqParamsJson"));
            snapshot.setResParamsJson(obj.getString("resParamsJson"));
        } catch (Exception e) {
            log.warn("解析草稿 Diff 快照失败: {}", e.getMessage());
        }
        return snapshot;
    }

    private static SysLcDataService restoreFromDraft(SysLcDataServiceDraft draft) {
        if (draft == null) {
            return null;
        }
        if (StringUtils.isNotEmpty(draft.getDraftJson())) {
            try {
                SysLcDataService fromJson = JSON.parseObject(draft.getDraftJson(), SysLcDataService.class);
                if (fromJson != null) {
                    if (StringUtils.isEmpty(fromJson.getCode())) {
                        fromJson.setCode(draft.getServiceCode());
                    }
                    if (StringUtils.isEmpty(fromJson.getCustomSql())) {
                        fromJson.setCustomSql(draft.getDraftSql());
                    }
                    return fromJson;
                }
            } catch (Exception e) {
                log.warn("解析草稿 JSON 失败，回退 SQL 字段: {}", e.getMessage());
            }
        }
        SysLcDataService fallback = new SysLcDataService();
        fallback.setCode(draft.getServiceCode());
        fallback.setCustomSql(draft.getDraftSql());
        fallback.setName(draft.getServiceCode());
        return fallback;
    }

    private static String toDraftJson(SysLcDataService incoming) {
        JSONObject obj = new JSONObject();
        obj.put("code", incoming.getCode());
        obj.put("name", incoming.getName());
        obj.put("customSql", incoming.getCustomSql());
        obj.put("reqParamsJson", incoming.getReqParamsJson());
        obj.put("resParamsJson", incoming.getResParamsJson());
        obj.put("requirementDesc", incoming.getRequirementDesc());
        obj.put("status", incoming.getStatus());
        return obj.toJSONString();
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
     * 默认 aiConfig，与一键编写落库对齐；INSERT 条件写入时 functionType=insert。
     */
    static String buildDefaultConfigJson(String customSql) {
        JSONObject aiConfig = new JSONObject();
        aiConfig.put("selectedModules", new JSONArray());
        aiConfig.put("functionType", detectFunctionType(customSql));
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
     * 若原 config 含 aiConfig，则更新 aiSql / functionType；否则保留原 config；原 config 为空则新建默认结构。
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
                aiConfig.put("functionType", detectFunctionType(newSql));
                configObj.put("aiConfig", aiConfig);
            }
            return configObj.toJSONString();
        } catch (Exception e) {
            log.warn("同步 configJson.aiSql 失败，保留原 config: {}", e.getMessage());
            return existingConfigJson;
        }
    }

    static boolean isInsertSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return false;
        }
        String trimmed = sql.trim();
        return trimmed.length() >= 6 && trimmed.regionMatches(true, 0, "insert", 0, 6);
    }

    static String detectFunctionType(String sql) {
        return isInsertSql(sql) ? "insert" : "select";
    }

    private static void notify(Consumer<String> progress, String message) {
        if (progress != null) {
            progress.accept(message);
        }
    }
}
