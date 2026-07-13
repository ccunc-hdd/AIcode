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
import com.huidiandian.ai.service.lowcode.helper.UnpackOptimizePromptHelper;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.common.utils.StringUtils;

/**
 * W4：解包后 AI 优化。
 *
 * 将解包后的平铺 Vue 源码连同 W1 页面编排需求再次发给 AI，按需求整理布局、
 * 落地交互并收尾 TODO[unpack]，优化后经 Vite 校验返回。
 *
 * 失败语义：W4 失败或优化后 Vite 未通过时，降级返回入参（解包版仍可编辑），不中断主流水线。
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
        if (shouldSkipOptimize(unpackedCode, unpackContext, writeCfg)) {
            log.info("W4 跳过：无 TODO[unpack] 且源码 {} 字符 >= 阈值 {}", unpackedCode.length(),
                    writeCfg.getUnpackOptimizeSkipMinChars());
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "解包完成，已跳过 AI 优化（无待处理项，可稍后手动「页面优化」）。");
            return LowcodeVueTextUtil.rewriteRelativeVueComponentImports(unpackedCode);
        }

        String fieldMappingJson = (fieldMapping != null && !fieldMapping.isEmpty())
                ? JSON.toJSONString(fieldMapping) : "";
        String detailTemplates = resolveDetailTemplates(ctx);
        String compactRequirement = resolveRequirement(requirement, writeCfg);
        String originalStyleBlocks = writeCfg.isUnpackOptimizeStripStyle()
                ? LowcodeVueTextUtil.extractStyleBlocksRaw(unpackedCode) : "";
        String promptSource = writeCfg.isUnpackOptimizeStripStyle()
                ? LowcodeVueTextUtil.stripStyleBlocks(unpackedCode) : unpackedCode;

        String systemPrompt = promptHelper.getSystemPrompt();
        String baseUserPrompt = promptHelper.buildUserPrompt(
                compactRequirement,
                detailTemplates, fieldMappingJson, "", unpackContext, "", promptSource);
        if (writeCfg.isUnpackOptimizeStripStyle()) {
            baseUserPrompt += STYLE_STRIPPED_HINT;
        }

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在按页面需求优化解包后的源码...");

        int maxRetry = Math.max(0, writeCfg.getUnpackOptimizeMaxRetry());
        String lastError = "";
        String lastFailedCode = "";
        int retry = 0;
        while (retry <= maxRetry) {
            String prompt = baseUserPrompt;
            if (StringUtils.isNotEmpty(lastError)) {
                prompt += "\n\n【上次优化未通过校验，请修正后重新输出】\n错误原因：" + lastError
                        + "\n上次输出代码摘要：\n```vue\n" + truncateForRetry(lastFailedCode) + "\n```\n"
                        + "请在保持解包隔离结构（实例前缀变量、类型级 wrapper 类）的前提下，仅修正报错部分后重新输出完整 .vue。";
            }
            String raw;
            try {
                raw = agentLlmClient.generate("write-w4-unpack-optimize", systemPrompt, prompt, retry, W4_TEMPERATURE);
            } catch (Exception e) {
                log.warn("W4 优化调用 LLM 异常: {}", e.getMessage());
                break;
            }
            String vueCode = LowcodeVueTextUtil.cleanCodeBlock(raw);
            if (StringUtils.isEmpty(vueCode) || !vueCode.toLowerCase().contains("<template")) {
                lastError = "未返回有效 Vue 组件";
                lastFailedCode = StringUtils.isNotEmpty(vueCode) ? vueCode : raw;
                retry++;
                continue;
            }
            if (writeCfg.isUnpackOptimizeStripStyle()) {
                vueCode = LowcodeVueTextUtil.mergeStyleBlocksIfMissing(vueCode, originalStyleBlocks);
            }
            String viteResult = buildServiceClient.validateVueSource(vueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteResult)) {
                lastError = "Vite dry-run 失败：" + viteResult;
                lastFailedCode = vueCode;
                retry++;
                log.warn("W4 优化后 Vite 校验未通过，正在重试第 {} 次: {}", retry, viteResult);
                continue;
            }
            sseHelper.sendProgress(ctx.getEmitter(), "info", "解包后页面优化完成。");
            return LowcodeVueTextUtil.rewriteRelativeVueComponentImports(vueCode);
        }

        log.warn("W4 优化失败，降级为解包未优化版本。最后错误: {}", lastError);
        sseHelper.sendProgress(ctx.getEmitter(), "warning", "解包后 AI 优化未通过，已保留解包版本，可稍后手动「页面优化」。");
        return LowcodeVueTextUtil.rewriteRelativeVueComponentImports(unpackedCode);
    }

    private boolean shouldSkipOptimize(String unpackedCode, String unpackContext,
            LowcodeAgentProperties.Write writeCfg) {
        if (!writeCfg.isUnpackOptimizeSkipWhenNoTodos()) {
            return false;
        }
        if (unpackContext.contains("待处理 TODO[unpack]")) {
            return false;
        }
        return unpackedCode.length() >= writeCfg.getUnpackOptimizeSkipMinChars();
    }

    private String resolveRequirement(String requirement, LowcodeAgentProperties.Write writeCfg) {
        if (StringUtils.isEmpty(requirement)) {
            return "（无额外需求，请整理解包代码并收尾 TODO[unpack]）";
        }
        if (!writeCfg.isUnpackOptimizeCompactRequirement()) {
            return requirement;
        }
        JSONObject mapping = analysisValidator.extractMappingJson(requirement);
        if (mapping == null || mapping.isEmpty()) {
            return truncateText(requirement, 4000);
        }
        JSONObject compact = new JSONObject();
        putIfPresent(compact, "pageType", mapping.getString("pageType"));
        putIfPresent(compact, "layoutShell", mapping.getString("layoutShell"));
        putIfPresent(compact, "layoutNotes", mapping.getString("layoutNotes"));
        if (mapping.containsKey("components")) {
            compact.put("components", mapping.get("components"));
        }
        return "W1 编排摘要（完整 analysis 已压缩）：\n" + compact.toJSONString();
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
