package com.huidiandian.ai.service.lowcode;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchApplier;
import com.huidiandian.ai.service.lowcode.helper.UnpackOptimizePromptHelper;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.common.utils.StringUtils;

/**
 * W4：解包后按页面需求做样式布局优化。
 *
 * <p>将解包后的平铺 Vue 源码与页面设计说明（pageDescription）发给 AI，
 * 优先调整样式/布局；若有 TODO[unpack] 则顺带收尾。
 * 默认使用 SEARCH/REPLACE 增量补丁（避免整页重写导致卡顿）。
 *
 * <p>失败语义：W4 失败或优化后 Vite 未通过时，降级返回入参（解包版仍可编辑），不中断主流水线。
 */
@Service
public class LowcodeUnpackOptimizeService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeUnpackOptimizeService.class);

    /** W4 温度：低于 W3，减少结构性漂移 */
    private static final double W4_TEMPERATURE = 0.3;
    /** 重试时附带上次失败代码的最大字符数，避免 prompt 二次膨胀 */
    private static final int RETRY_FAILED_CODE_MAX_CHARS = 8000;
    private static final String STYLE_STRIPPED_HINT = "\n\n【样式说明】输入中已省略 <style> 区块（解包引擎已生成）。"
            + "优化时请勿改动样式逻辑；输出时不要包含 <style>，系统将自动合并原样式。";
    private static final String PATCH_MODE_HINT = "\n\n【输出格式强制】禁止输出完整 .vue。"
            + "只输出 SEARCH/REPLACE 差异块，格式与「页面优化」相同："
            + "\n<<<<<<< SEARCH\n(源码原文片段)\n=======\n(替换后片段)\n>>>>>>> REPLACE"
            + "\n重点收尾 TODO[unpack] 与未串联交互；布局壳已在 W3 完成，勿整页重排。";
    private static final String STYLE_LAYOUT_HINT = "\n\n【样式布局优化 — 强制 / 首要任务】"
            + "必须严格依据第 1 节「页面设计说明」改样式与布局，禁止只收尾 TODO 却零样式改动。"
            + "重点：区块排版、间距留白、对齐关系、视觉层级、卡片/分栏密度、标题样式。"
            + "保持业务逻辑、字段绑定、接口调用、按钮行为和数据服务不变，不要新增或删除业务功能。"
            + "优先用 SEARCH/REPLACE 整段替换或追加 <style scoped> 规则（.el-* 须 :deep() 穿透），"
            + "必要时可轻量调整 template 的 class / 包裹结构。";
    private static final String PATCH_MODE_HINT_WITH_LAYOUT = "\n\n【输出格式强制】禁止输出完整 .vue。"
            + "只输出 SEARCH/REPLACE 差异块，格式与「页面优化」相同："
            + "\n<<<<<<< SEARCH\n(源码原文片段)\n=======\n(替换后片段)\n>>>>>>> REPLACE"
            + "\n【强制】输出中必须包含至少一处对 <style> 或布局相关 template 的修改；"
            + "仅收尾 TODO[unpack] 而不改样式视为失败。";

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private UnpackOptimizePromptHelper promptHelper;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    /**
     * 对解包后的源码执行 W4 优化。
     *
     * @param ctx          会话上下文（用于 SSE 进度）
     * @param unpackedCode 解包后的平铺 Vue 源码（已通过 Vite）
     * @param requirement  W1 页面编排需求
     * @param fieldMapping 字段映射（英文名 → 中文名）
     * @return 优化后的 Vue 源码；失败时返回入参 unpackedCode（降级）
     */
    public String optimize(LowcodeConversionContext ctx, String unpackedCode, String requirement,
            Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(unpackedCode)) {
            return unpackedCode;
        }

        LowcodeAgentProperties.Write writeCfg = agentProperties.getWrite();
        String unpackContext = extractUnpackContext(unpackedCode);
        boolean hasUnpackTodos = unpackContext.contains("待处理 TODO[unpack]");
        String pageDescription = resolvePageDescription(ctx);
        if (shouldSkipOptimize(ctx, unpackedCode, unpackContext, writeCfg)) {
            log.info("W4 跳过：无 TODO[unpack] 且无页面设计说明（源码 {} 字符，阈值 {}）", unpackedCode.length(),
                    writeCfg.getUnpackOptimizeSkipMinChars());
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "【W4】解包完成，已跳过 AI 优化（无待处理 TODO 且无页面设计说明，可稍后手动「页面优化」）。");
            return LowcodeVueTextUtil.rewriteRelativeVueComponentImports(unpackedCode);
        }

        String fieldMappingJson = (fieldMapping != null && !fieldMapping.isEmpty())
                ? JSON.toJSONString(fieldMapping) : "";
        String detailTemplates = resolveDetailTemplates(ctx);
        String compactRequirement = resolveRequirement(ctx, requirement, writeCfg);
        // 有页面设计说明时必须保留 <style>，否则无法做样式布局优化
        boolean wantStyleLayout = StringUtils.isNotEmpty(pageDescription);
        boolean stripStyle = writeCfg.isUnpackOptimizeStripStyle() && !wantStyleLayout;
        String originalStyleBlocks = stripStyle
                ? LowcodeVueTextUtil.extractStyleBlocksRaw(unpackedCode) : "";
        String promptSource = stripStyle
                ? LowcodeVueTextUtil.stripStyleBlocks(unpackedCode) : unpackedCode;
        boolean patchMode = writeCfg.isUnpackOptimizePatchMode();

        String systemPrompt = promptHelper.getSystemPrompt();
        String baseUserPrompt = promptHelper.buildUserPrompt(
                compactRequirement,
                detailTemplates, fieldMappingJson, "", unpackContext, "", promptSource);
        if (stripStyle) {
            baseUserPrompt += STYLE_STRIPPED_HINT;
        }
        if (patchMode) {
            baseUserPrompt += wantStyleLayout ? PATCH_MODE_HINT_WITH_LAYOUT : PATCH_MODE_HINT;
            systemPrompt = systemPrompt + "\n\n【本次强制增量模式】禁止输出完整 Vue 源码；"
                    + "只输出一个或多个 SEARCH/REPLACE 块。不要输出解释文字。";
        }
        if (wantStyleLayout) {
            baseUserPrompt += STYLE_LAYOUT_HINT;
        }

        String progressMsg;
        if (patchMode && wantStyleLayout) {
            progressMsg = "【W4】正在按页面设计说明优化样式布局"
                    + (hasUnpackTodos ? "并收尾 TODO" : "")
                    + "（源码约 " + promptSource.length()
                    + " 字符，SEARCH/REPLACE；大页可能需数分钟，请稍候）...";
        } else if (patchMode) {
            progressMsg = "【W4】正在调用大模型增量收尾（源码约 " + promptSource.length()
                    + " 字符，SEARCH/REPLACE；大页可能需数分钟，请稍候）...";
        } else {
            progressMsg = "【W4】正在按页面需求优化解包后的源码（约 " + promptSource.length() + " 字符）...";
        }
        sseHelper.sendProgress(ctx.getEmitter(), "progress", progressMsg);

        int maxRetry = Math.max(0, writeCfg.getUnpackOptimizeMaxRetry());
        String lastError = "";
        String lastFailedCode = "";
        int retry = 0;
        while (retry <= maxRetry) {
            String prompt = baseUserPrompt;
            if (StringUtils.isNotEmpty(lastError)) {
                prompt += "\n\n【上次优化未通过校验，请修正后重新输出】\n错误原因：" + lastError
                        + "\n上次输出摘要：\n```\n" + truncateForRetry(lastFailedCode) + "\n```\n"
                        + (patchMode
                                ? "请仅用 SEARCH/REPLACE 修正报错部分；SEARCH 必须与源码原文完全一致。"
                                : "请在保持解包隔离结构的前提下，仅修正报错部分后重新输出完整 .vue。");
            }
            String raw;
            try {
                // 强制关闭 thinking，减少 W4 耗时（思考模式仅用于页面优化）
                raw = agentLlmClient.generate("write-w4-unpack-optimize", systemPrompt, prompt, retry,
                        W4_TEMPERATURE, false);
            } catch (Exception e) {
                log.warn("W4 优化调用 LLM 异常: {}", e.getMessage());
                break;
            }

            String vueCode;
            if (patchMode) {
                vueCode = applyPatchOrFullRewrite(unpackedCode, raw, originalStyleBlocks, stripStyle);
                if (StringUtils.isEmpty(vueCode)) {
                    lastError = "未返回有效 SEARCH/REPLACE 补丁，且无法识别完整 Vue";
                    lastFailedCode = raw;
                    retry++;
                    continue;
                }
            } else {
                vueCode = LowcodeVueTextUtil.cleanCodeBlock(raw);
                if (StringUtils.isEmpty(vueCode) || !vueCode.toLowerCase().contains("<template")) {
                    lastError = "未返回有效 Vue 组件";
                    lastFailedCode = StringUtils.isNotEmpty(vueCode) ? vueCode : raw;
                    retry++;
                    continue;
                }
                if (stripStyle) {
                    vueCode = LowcodeVueTextUtil.mergeStyleBlocksIfMissing(vueCode, originalStyleBlocks);
                }
            }

            String viteResult = buildServiceClient.validateVueSource(vueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteResult)) {
                lastError = "Vite dry-run 失败：" + viteResult;
                lastFailedCode = vueCode;
                retry++;
                log.warn("W4 优化后 Vite 校验未通过，正在重试第 {} 次: {}", retry, viteResult);
                continue;
            }
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    wantStyleLayout ? "【W4】样式布局优化完成。" : "【W4】解包后页面优化完成。");
            return LowcodeVueTextUtil.rewriteRelativeVueComponentImports(vueCode);
        }

        log.warn("W4 优化失败，降级为解包未优化版本。最后错误: {}", lastError);
        sseHelper.sendProgress(ctx.getEmitter(), "warning",
                "【W4】解包后 AI 优化未通过，已保留解包版本，可稍后手动「页面优化」。");
        return LowcodeVueTextUtil.rewriteRelativeVueComponentImports(unpackedCode);
    }

    /**
     * 优先应用 SEARCH/REPLACE；若模型仍返回完整 Vue（兼容旧行为）则走整页路径。
     *
     * @return 合并后的源码；无法解析时返回 null
     */
    private String applyPatchOrFullRewrite(String originalVue, String raw, String originalStyleBlocks,
            boolean stripStyle) {
        if (StringUtils.isEmpty(raw)) {
            return null;
        }
        if (raw.contains("<<<<<<< SEARCH") || raw.contains("<<<<<<<\nSEARCH")) {
            PageOptimizePatchApplier.ApplyResult applyResult = PageOptimizePatchApplier.apply(originalVue, raw);
            if (applyResult.isSuccess()) {
                log.info("W4 已应用 {} 处增量补丁", applyResult.getAppliedCount());
                return applyResult.getSource();
            }
            log.warn("W4 补丁应用失败: {}", String.join("；", applyResult.getErrors()));
            // 有补丁块但应用失败时不要误吃整页输出
            if (PageOptimizePatchApplier.parsePatches(raw).isEmpty()) {
                // fall through to full rewrite attempt
            } else {
                return null;
            }
        }
        String vueCode = LowcodeVueTextUtil.cleanCodeBlock(raw);
        if (StringUtils.isEmpty(vueCode) || !vueCode.toLowerCase().contains("<template")) {
            return null;
        }
        if (PageOptimizePatchApplier.containsPatchMarkers(vueCode)) {
            log.warn("W4 整页结果残留 SEARCH/REPLACE 定界符，已拒绝");
            return null;
        }
        if (stripStyle) {
            vueCode = LowcodeVueTextUtil.mergeStyleBlocksIfMissing(vueCode, originalStyleBlocks);
        }
        return vueCode;
    }

    private boolean shouldSkipOptimize(LowcodeConversionContext ctx, String unpackedCode, String unpackContext,
            LowcodeAgentProperties.Write writeCfg) {
        if (!writeCfg.isUnpackOptimizeSkipWhenNoTodos()) {
            return false;
        }
        if (unpackContext.contains("待处理 TODO[unpack]")) {
            return false;
        }
        if (StringUtils.isNotEmpty(resolvePageDescription(ctx))) {
            return false;
        }
        // 默认 skipMinChars=0：无 TODO 且无页面设计说明时跳过，避免对中等页面也跑整页/补丁 LLM
        return unpackedCode.length() >= writeCfg.getUnpackOptimizeSkipMinChars();
    }

    private String resolveRequirement(LowcodeConversionContext ctx, String requirement,
            LowcodeAgentProperties.Write writeCfg) {
        StringBuilder sb = new StringBuilder();
        // 页面设计说明优先：W4 首要按需求改样式，W1 摘要仅作结构参考
        String pageDescription = resolvePageDescription(ctx);
        if (StringUtils.isNotEmpty(pageDescription)) {
            sb.append("### 页面设计说明（样式与布局的主依据 — 必须对齐）\n")
                    .append(pageDescription.trim());
        }

        String w1Part;
        if (StringUtils.isEmpty(requirement)) {
            w1Part = "（无 W1 编排摘要）";
        } else if (!writeCfg.isUnpackOptimizeCompactRequirement()) {
            w1Part = requirement;
        } else {
            JSONObject mapping = analysisValidator.extractMappingJson(requirement);
            if (mapping == null || mapping.isEmpty()) {
                w1Part = truncateText(requirement, 4000);
            } else {
                JSONObject compact = new JSONObject();
                putIfPresent(compact, "pageType", mapping.getString("pageType"));
                putIfPresent(compact, "layoutShell", mapping.getString("layoutShell"));
                putIfPresent(compact, "layoutNotes", mapping.getString("layoutNotes"));
                if (mapping.containsKey("layoutZones")) {
                    compact.put("layoutZones", mapping.get("layoutZones"));
                }
                if (mapping.containsKey("visualStyle")) {
                    compact.put("visualStyle", mapping.get("visualStyle"));
                }
                if (mapping.containsKey("components")) {
                    compact.put("components", mapping.get("components"));
                }
                w1Part = "W1 编排摘要（结构参考，样式以页面设计说明为准）：\n" + compact.toJSONString();
            }
        }
        if (sb.length() > 0) {
            sb.append("\n\n");
        }
        sb.append("### W1 编排参考\n").append(w1Part);
        if (StringUtils.isEmpty(pageDescription)) {
            sb.append("\n\n（未提供页面设计说明：请收尾 TODO[unpack] 并串联交互；可做轻量样式整理。）");
        }
        return sb.toString();
    }

    private static String resolvePageDescription(LowcodeConversionContext ctx) {
        if (ctx == null || ctx.getSource() == null) {
            return "";
        }
        return ctx.getSource().getPageDescription();
    }

    private static void putIfPresent(JSONObject target, String key, String value) {
        if (StringUtils.isNotEmpty(value)) {
            target.put(key, value);
        }
    }

    private static String truncateForRetry(String code) {
        if (StringUtils.isEmpty(code) || code.length() <= RETRY_FAILED_CODE_MAX_CHARS) {
            return code;
        }
        int half = RETRY_FAILED_CODE_MAX_CHARS / 2;
        return code.substring(0, half) + "\n\n... [中间部分已省略，共 " + code.length() + " 字符] ...\n\n"
                + code.substring(code.length() - half);
    }

    private static String truncateText(String text, int maxChars) {
        if (StringUtils.isEmpty(text) || text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars) + "\n... [已截断，原文共 " + text.length() + " 字符]";
    }

    private String resolveDetailTemplates(LowcodeConversionContext ctx) {
        if (ctx == null || ctx.getVo() == null) {
            return "";
        }
        return promptVarsUtil.replaceAll(
                "{target_node_detail_templates}",
                ctx.getVo().getPageCategory(),
                ctx.getVo().getModelId(),
                ctx.getVo().getTemplateId(),
                null, null, null, null);
    }

    /**
     * 从解包源码扫描 TODO[unpack] 注释，供 W4 提示词第 5 节使用。
     */
    private static String extractUnpackContext(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "（未发现 TODO[unpack] 注释）";
        }
        StringBuilder sb = new StringBuilder();
        int todoCount = 0;
        String[] lines = vueSource.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains("TODO[unpack]")) {
                todoCount++;
                sb.append("- 第").append(i + 1).append("行: ").append(lines[i].trim()).append('\n');
            }
        }
        if (todoCount == 0) {
            return "（未发现 TODO[unpack] 注释）";
        }
        return "待处理 TODO[unpack] 共 " + todoCount + " 处：\n" + sb;
    }
}
