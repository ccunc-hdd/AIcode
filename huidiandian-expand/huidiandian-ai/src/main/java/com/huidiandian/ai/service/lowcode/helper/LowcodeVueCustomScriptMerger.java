package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

/**
 * 将步骤 2.1 / 2.2 AI 输出合并为带 {@link LowcodeSfcScriptContract#CUSTOM_SCRIPT_START} 的 Script 壳，
 * 供平台注入 CRUD 后拼接，避免 AI 重写完整 script 引发剥离语法错误。
 */
@Component
public class LowcodeVueCustomScriptMerger {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueCustomScriptMerger.class);

    private static final Pattern CUSTOM_BLOCK = Pattern.compile(
            Pattern.quote(LowcodeSfcScriptContract.CUSTOM_SCRIPT_START) + "([\\s\\S]*?)"
                    + Pattern.quote(LowcodeSfcScriptContract.CUSTOM_SCRIPT_END),
            Pattern.MULTILINE);

    private static final Pattern IMPORT_LINE = Pattern.compile(
            "^\\s*import\\s+[^;]+;\\s*$", Pattern.MULTILINE);

    /**
     * 合并 2.1 + 2.2 为单一 &lt;script setup&gt; 输入（imports + CUSTOM 块），供 normalize / 模板引用。
     */
    public String assembleScriptInput(String step21Result, String step22Result, String originalVueSource) {
        String custom21 = extractCustomContent(step21Result);
        String custom22 = extractCustomContent(step22Result);
        String mergedCustom = mergeCustomBodies(custom21, custom22);
        String sanitizedCustom = LowcodeVueTextUtil.sanitizeAiCustomScriptBody(mergedCustom);
        if (!sanitizedCustom.equals(mergedCustom)) {
            log.info("已净化 AI CUSTOM Script：移除/修复 form reactive 等平台托管声明");
        }
        String imports = collectImports(step21Result, step22Result, originalVueSource);
        return wrapScriptShell(imports, sanitizedCustom);
    }

    public String extractCustomContent(String aiOutput) {
        if (StringUtils.isEmpty(aiOutput)) {
            return "";
        }
        String cleaned = LowcodeVueTextUtil.cleanCodeBlock(aiOutput).trim();
        if (StringUtils.isEmpty(cleaned)) {
            return "";
        }
        StringBuilder blocks = new StringBuilder();
        Matcher matcher = CUSTOM_BLOCK.matcher(cleaned);
        while (matcher.find()) {
            String body = matcher.group(1).trim();
            if (StringUtils.isNotEmpty(body)) {
                if (blocks.length() > 0) {
                    blocks.append("\n\n");
                }
                blocks.append(body);
            }
        }
        if (blocks.length() > 0) {
            return blocks.toString();
        }
        String scriptBody = extractScriptBody(cleaned);
        if (StringUtils.isEmpty(scriptBody)) {
            return cleaned;
        }
        return stripImportLines(scriptBody).trim();
    }

    private String mergeCustomBodies(String custom21, String custom22) {
        if (StringUtils.isEmpty(custom21)) {
            return StringUtils.defaultString(custom22);
        }
        if (StringUtils.isEmpty(custom22)) {
            return custom21;
        }
        if (custom21.contains(custom22) || custom22.contains(custom21)) {
            return custom21.length() >= custom22.length() ? custom21 : custom22;
        }
        return custom21 + "\n\n" + custom22;
    }

    private String collectImports(String step21, String step22, String originalVueSource) {
        Set<String> imports = new LinkedHashSet<>();
        appendImports(imports, step21);
        appendImports(imports, step22);
        if (originalVueSource != null) {
            String origScript = LowcodeVueTextUtil.extractVueBlock(originalVueSource, "script");
            appendImports(imports, origScript);
        }
        String mergedCustom = mergeCustomBodies(extractCustomContent(step21), extractCustomContent(step22));
        if (imports.isEmpty()) {
            imports.add("import { ref, reactive, onMounted, computed } from 'vue';");
            imports.add("import { ElMessage, ElMessageBox } from 'element-plus';");
            imports.add("import request from '@/utils/request';");
        } else {
            boolean hasVue = imports.stream().anyMatch(l -> l.contains("from 'vue'") || l.contains("from \"vue\""));
            boolean hasRequest = imports.stream().anyMatch(l -> l.contains("from '@/utils/request'"));
            if (!hasVue) {
                imports.add("import { ref, reactive, onMounted, computed } from 'vue';");
            }
            if (!hasRequest) {
                imports.add("import request from '@/utils/request';");
            }
        }
        if (mergedCustom.contains("useRoute") || mergedCustom.contains("route.")) {
            boolean hasRouter = imports.stream().anyMatch(l -> l.contains("vue-router"));
            if (!hasRouter) {
                imports.add("import { useRoute, useRouter } from 'vue-router';");
            }
        }
        if (mergedCustom.contains("echarts")) {
            boolean hasEcharts = imports.stream().anyMatch(l -> l.contains("echarts"));
            if (!hasEcharts) {
                imports.add("import * as echarts from 'echarts';");
            }
        }
        if (mergedCustom.contains("watch(") || mergedCustom.contains("watch (")) {
            if (!LowcodeVueTextUtil.importLinesIncludeSymbol(imports, "vue", "watch")) {
                imports.add("import { watch, nextTick } from 'vue';");
            }
        }
        return String.join("\n", LowcodeVueTextUtil.mergeImportLines(imports));
    }

    private void appendImports(Set<String> imports, String text) {
        if (StringUtils.isEmpty(text)) {
            return;
        }
        Matcher matcher = IMPORT_LINE.matcher(text);
        while (matcher.find()) {
            imports.add(matcher.group().trim());
        }
    }

    private String stripImportLines(String scriptBody) {
        return IMPORT_LINE.matcher(scriptBody).replaceAll("").trim();
    }

    private String extractScriptBody(String cleaned) {
        String lower = cleaned.toLowerCase();
        int setupIdx = lower.indexOf("<script setup");
        if (setupIdx >= 0) {
            int openEnd = cleaned.indexOf('>', setupIdx);
            int closeIdx = lower.indexOf("</script>", openEnd);
            if (openEnd >= 0 && closeIdx > openEnd) {
                return cleaned.substring(openEnd + 1, closeIdx).trim();
            }
        }
        int scriptIdx = lower.indexOf("<script");
        if (scriptIdx >= 0) {
            int openEnd = cleaned.indexOf('>', scriptIdx);
            int closeIdx = lower.indexOf("</script>", openEnd);
            if (openEnd >= 0 && closeIdx > openEnd) {
                return cleaned.substring(openEnd + 1, closeIdx).trim();
            }
        }
        return cleaned;
    }

    private String wrapScriptShell(String imports, String customBody) {
        StringBuilder sb = new StringBuilder();
        sb.append("<script setup>\n");
        if (StringUtils.isNotEmpty(imports)) {
            sb.append(imports).append("\n\n");
        }
        sb.append(LowcodeSfcScriptContract.CUSTOM_SCRIPT_START).append("\n");
        if (StringUtils.isNotEmpty(customBody)) {
            sb.append(customBody).append("\n");
        }
        sb.append(LowcodeSfcScriptContract.CUSTOM_SCRIPT_END).append("\n");
        sb.append("</script>");
        log.info("已组装 LC_CUSTOM Script 壳，自定义逻辑 {} 字符", customBody != null ? customBody.length() : 0);
        return sb.toString();
    }
}
