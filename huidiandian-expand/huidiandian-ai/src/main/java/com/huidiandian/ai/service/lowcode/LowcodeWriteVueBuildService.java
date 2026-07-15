package com.huidiandian.ai.service.lowcode;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptFixer;
import com.huidiandian.ai.service.lowcode.helper.LowcodeUnpackMetadataHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWritePromptAssembler;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteBlockMarkerHelper;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 一键编写 W3：生成 lc-* 原生 Vue 页面并校验编译（不合并/不替换旧页面）。
 */
@Service
public class LowcodeWriteVueBuildService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWriteVueBuildService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentRetryPolicy retryPolicy;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeWritePromptAssembler writePromptAssembler;

    @Autowired
    private LowcodeComponentDocHelper componentDocHelper;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    @Autowired
    private LowcodeVueScriptFixer vueScriptFixer;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private LowcodeUnpackOptimizeService unpackOptimizeService;

    @Autowired
    private LowcodeUnpackMetadataHelper unpackMetadataHelper;

    @Autowired
    private LowcodeWriteBlockMarkerHelper writeBlockMarkerHelper;

    /**
     * @return 是否成功
     */
    public boolean run(LowcodeConversionContext ctx, String w1Result, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        String jsonText = services == null || services.isEmpty() ? "[]" : JSON.toJSONString(services);

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W3, ctx.getVo(), source);
        String basePrompt = promptService.prompt(req);
        basePrompt = basePrompt.replace(LowcodeAgentConstants.WRITE_W1_PLACEHOLDER, w1Result)
                .replace("{generated_json_config}", jsonText)
                .replace("{lc_component_docs}", componentDocHelper.getWritePipelineComponentDocs());
        String defaultTableName = source != null ? source.getModelTableName() : null;
        String userPrompt = writePromptAssembler.assembleVuePrompt(basePrompt, mapping, defaultTableName);
        
        // 再次运行 replaceAll 以处理布局模块中新引入的任何变量占位符（如 {target_node_detail_templates} 等）
        userPrompt = promptVarsUtil.replaceAll(userPrompt,
                req.getNodeId(), req.getModuleId(), req.getTemplateId(),
                req.getColumnId(), req.getDataId(), req.getDataServiceId(), req.getSelectedModelIds());

        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                ctx.nextStepLabel() + " 正在生成低代码组件原生 Vue 页面...");

        String systemPrompt = "你是 Vue 3 低代码页面专家。当前属于「AI一键编写 / 低代码一键编写」流水线：按页面设计说明与 W1 layoutNotes/layoutZones/visualStyle 生成本页专属布局与样式，再嵌入 lc-* 组件；禁止生成纯静态演示页（无 lc-*、全靠 mock）。"
                + "附录 D 布局模块仅为组件红线，不得覆盖设计说明中的结构与视觉。"
                + "每个业务区域必须标注：`<!-- 业务区域：中文名 -->` + `<!-- LC_BLOCK|NATIVE_BLOCK|BLOCK: {slot} -->` … `<!-- /... -->`，slot 与 W1 一致，便于页面优化识别。"
                + "绝对禁止生成任何含有业务字面量静态内容的 mock 数据（如 operationLogs, todoReminds, previewData 等在 script 中必须声明为 ref([]) 或 ref({})，绝对禁止包含硬编码假数据内容，在 onMounted 中通过通用 API 获取）。"
                + "待办必须使用 lc-todo-list，操作历史必须使用 lc-audit-record。"
                + "禁止 Mock 数据区 el-table/el-input。禁止参考任何已有 Vue 源码。"
                + "lc-list 已内置查询过滤面板，禁止在 lc-list 外部再手写 el-form/queryParams 查询栏。"
                + "输出完整 .vue 单文件，须含与本页需求匹配的 <style scoped>，不要 Markdown。";

        Map<String, String> fieldMapping = fieldMappingHelper.parseFieldMapping(w1Result);
        int retry = 0;
        String lastError = "";
        String lastFailedVueCode = "";
        while (retry <= retryPolicy.getMaxRetry()) {
            String prompt = userPrompt;
            if (StringUtils.isNotEmpty(lastError)) {
                prompt += "\n\n【上次生成未通过校验，请根据以下错误信息修正】\n"
                        + "错误原因：" + lastError + "\n"
                        + "上次生成的 Vue 页面代码如下：\n"
                        + "```vue\n" + lastFailedVueCode + "\n```\n"
                        + "请你仔细比对上述错误原因与上次生成的 Vue 代码，在保留原有业务逻辑的同时，仅针对报错的部分进行修正后重新输出。";
                if (lastError.contains("before initialization")) {
                    prompt += "\n⚠️ 修正指导：请确保在 `<script setup>` 中，所有对 `route` 或 `router` 成员的引用（如 `route.query` 等）必须**严格**位于其对应的变量声明语句（如 `const route = useRoute();` 或 `const router = useRouter();`）**之后**！禁止先引用后声明！";
                }
            }
            String raw = agentLlmClient.generate("write-w3-vue", systemPrompt, prompt, retry);
            String vueCode = LowcodeVueTextUtil.cleanCodeBlock(raw);
            if (StringUtils.isEmpty(vueCode) || !vueCode.toLowerCase().contains("<template")) {
                lastError = "未返回有效 Vue 组件";
                lastFailedVueCode = StringUtils.isNotEmpty(vueCode) ? vueCode : raw;
                retry++;
                continue;
            }

            // 提取 template、script 和 style 区块并进行修正与变量提升
            String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
            String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
            String style = LowcodeVueTextUtil.extractVueBlock(vueCode, "style");
            if (StringUtils.isNotEmpty(script)) {
                // 规范化表单的 id 和 mode 属性绑定
                template = vueScriptFixer.normalizeTemplateFormBindings(template, source);

                script = vueScriptFixer.normalizeGeneratedScript(script, template, null, null, jsonText, services, null, fieldMapping, source, null);
                script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
                script = LowcodeVueTextUtil.hoistPropsAndEmits(script);
                script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
                script = LowcodeVueTextUtil.finalizeQueryParamsBinding(script, template);

                StringBuilder sb = new StringBuilder();
                if (StringUtils.isNotEmpty(template)) {
                    sb.append("<template>\n").append(template).append("\n</template>\n\n");
                }
                sb.append("<script setup>\n").append(script).append("\n</script>\n");
                if (StringUtils.isNotEmpty(style)) {
                    sb.append("\n<style scoped>\n").append(style).append("\n</style>\n");
                }
                vueCode = sb.toString();
            }

            // 按 W1 的 slot/label 兜底补齐业务区域标记，供页面优化识别
            vueCode = writeBlockMarkerHelper.ensureBusinessBlockMarkers(vueCode, mapping);

            String staticError = vueCodeValidator.validateGeneratedVue(vueCode, services, fieldMapping, source, "");
            if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticError)) {
                lastError = staticError;
                lastFailedVueCode = vueCode;
                retry++;
                log.warn("Vue 静态校验未通过，错误原因: {}，正在重试第 {} 次...", staticError, retry);
                sseHelper.sendProgress(ctx.getEmitter(), "warning", "Vue 静态校验未通过，正在重试...");
                continue;
            }

            sseHelper.sendProgress(ctx.getEmitter(), "info", "静态校验通过，正在进行 Vite dry-run...");
            String viteResult = buildServiceClient.validateVueSource(vueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteResult)) {
                lastError = "Vite dry-run 失败：" + viteResult;
                lastFailedVueCode = vueCode;
                retry++;
                continue;
            }

            // === 解包 + W4 优化：将顶层 lc-* 内联为可编辑源码，再按 W1 需求整理 ===
            if (agentProperties.getWrite().isAutoUnpackLcComponents()) {
                sseHelper.sendProgress(ctx.getEmitter(), "info", "正在解包 lc-* 组件为可编辑源码...");
                String unpackTableName = unpackMetadataHelper.resolveMainTableName(defaultTableName, vueCode);
                JSONObject tableMetadata = unpackMetadataHelper.buildTableMetadata(unpackTableName);
                LowcodeBuildServiceClient.UnpackResult unpackRes;
                try {
                    unpackRes = buildServiceClient.unpackComponents(vueCode, tableMetadata);
                } catch (Exception ue) {
                    lastError = "组件解包失败：" + ue.getMessage();
                    lastFailedVueCode = vueCode;
                    retry++;
                    continue;
                }
                if (!unpackRes.isSuccess()) {
                    lastError = "组件解包失败：" + unpackRes.getError();
                    lastFailedVueCode = vueCode;
                    retry++;
                    log.warn("组件解包失败，正在重试第 {} 次: {}", retry, unpackRes.getError());
                    continue;
                }
                if (unpackRes.isUnpacked()) {
                    String unpackedCode = LowcodeVueTextUtil.rewriteRelativeVueComponentImports(
                            unpackRes.getVueSource());
                    // 解包后 Vite 校验（不再跑 lc 标签静态校验）
                    String unpackVite = buildServiceClient.validateVueSource(unpackedCode);
                    if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(unpackVite)) {
                        lastError = "解包后 Vite 校验失败：" + unpackVite;
                        lastFailedVueCode = unpackedCode;
                        retry++;
                        log.warn("解包后 Vite 校验未通过，正在重试第 {} 次: {}", retry, unpackVite);
                        continue;
                    }
                    // W4：解包后 AI 优化（失败自动降级为解包版，不中断流水线）
                    if (agentProperties.getWrite().isPostUnpackOptimize()) {
                        unpackedCode = unpackOptimizeService.optimize(ctx, unpackedCode, w1Result, fieldMapping);
                    }
                    // W4 常改回 v-for；用「解包后源码」再解析主表并重建元数据后收尾展开
                    String finalizeTable = unpackMetadataHelper.resolveMainTableName(defaultTableName, unpackedCode);
                    JSONObject finalizeMeta = unpackMetadataHelper.buildTableMetadata(finalizeTable);
                    try {
                        LowcodeBuildServiceClient.UnpackResult fin =
                                buildServiceClient.finalizeStaticFields(unpackedCode, finalizeMeta);
                        if (fin.isSuccess() && fin.isUnpacked()) {
                            unpackedCode = fin.getVueSource();
                            sseHelper.sendProgress(ctx.getEmitter(), "info", "已对关联 form/list 字段做静态展开收尾");
                        } else if (!fin.isSuccess()) {
                            log.warn("静态字段收尾失败（保留当前源码）: {}", fin.getError());
                        } else {
                            log.warn("静态字段收尾未改写源码（main={} tables={} relateFields={}），请检查模型列是否可查",
                                    finalizeTable,
                                    finalizeMeta.getJSONObject("columns") != null
                                            ? finalizeMeta.getJSONObject("columns").size() : 0,
                                    finalizeMeta.getJSONArray("relateFields") != null
                                            ? finalizeMeta.getJSONArray("relateFields").size() : 0);
                        }
                    } catch (Exception fe) {
                        log.warn("静态字段收尾异常（保留当前源码）: {}", fe.getMessage());
                    }
                    vueCode = LowcodeVueTextUtil.rewriteRelativeVueComponentImports(unpackedCode);
                }
            }

            source.setVueSource(vueCode);
            sysLcDynamicPageService.saveSource(source);
            sseHelper.sendProgress(ctx.getEmitter(), "dynamicPage", vueCode);

            PagePublishDTO publishDTO = pageContextHelper.buildPublishDto(source);
            try {
                sysLcDynamicPageService.publishVersion(publishDTO);
                sseHelper.sendProgress(ctx.getEmitter(), "info", "Vite 编译构建通过！");
                return true;
            } catch (ServiceException se) {
                lastError = "Vite 编译失败：" + se.getMessage();
                lastFailedVueCode = vueCode;
            } catch (Exception ex) {
                lastError = "Vite 编译失败：" + ex.getMessage();
                lastFailedVueCode = vueCode;
            }

            // 发布失败必须立刻推给前端；依赖解析类错误重生成也无法自愈，直接终止
            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                    "发布编译失败（第 " + (retry + 1) + " 次）：" + lastError);
            if (isFatalPublishError(lastError)) {
                log.error("发布编译遇到不可重试错误，终止重试: {}", lastError);
                break;
            }
            retry++;
            log.warn("Vite 编译失败，正在重试第 {} 次: {}", retry, lastError);
        }

        log.error("W3 Vue 生成失败: {}", lastError);
        sseHelper.sendProgress(ctx.getEmitter(), "error", "Vue 页面生成失败：" + lastError);
        sseHelper.completeEmitter(ctx.getEmitter());
        return false;
    }

    /**
     * 模块无法解析、工作区缺文件等基础环境问题，重新跑 W3/解包/W4 无法修复，应立即停止。
     */
    private static boolean isFatalPublishError(String error) {
        if (StringUtils.isEmpty(error)) {
            return false;
        }
        String lower = error.toLowerCase();
        return lower.contains("could not resolve")
                || lower.contains("unresolved_import")
                || lower.contains("failed to resolve import")
                || lower.contains("enoent")
                || error.contains("DynamicRenderer.vue");
    }
}
