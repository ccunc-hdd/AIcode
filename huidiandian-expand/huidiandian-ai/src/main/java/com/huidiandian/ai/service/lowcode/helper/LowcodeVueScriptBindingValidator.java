package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

/**
 * 编译前 Script/Template 绑定交叉校验，拦截 watch、formMode 等未声明引用（类 no-undef）。
 */
@Component
public class LowcodeVueScriptBindingValidator {

    /** 运行时直接使用、缺失即 ReferenceError 的关键符号 */
    private static final List<String> CRITICAL_REFS = Arrays.asList(
            "formMode", "formModeVal", "formId", "formOpen", "formTitle",
            "dialogVisible", "recordId", "queryParams", "advancedParams");

    private static final Pattern IDENTIFIER = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\b");
    private static final Pattern VUE_IMPORT = Pattern.compile(
            "import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue['\"]");
    private static final Pattern VUE_ROUTER_IMPORT = Pattern.compile(
            "import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue-router['\"]");
    private static final Pattern CONST_DECL = Pattern.compile(
            "^\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
            Pattern.MULTILINE);
    private static final Pattern FUNCTION_DECL = Pattern.compile(
            "^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
            Pattern.MULTILINE);
    private static final Pattern COMPUTED_DECL = Pattern.compile(
            "^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*computed\\s*\\(",
            Pattern.MULTILINE);
    private static final Pattern WATCH_CALL = Pattern.compile("\\bwatch\\s*\\(");
    private static final Pattern NEXT_TICK_CALL = Pattern.compile("\\bnextTick\\s*\\(");

    /**
     * @return 错误信息；无问题时返回 null
     */
    public String validate(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return null;
        }
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Set<String> declared = collectDeclaredBindings(script);
        String combined = script + "\n" + StringUtils.defaultString(template);

        List<String> errors = new ArrayList<>();
        for (String name : CRITICAL_REFS) {
            if (usesIdentifier(combined, name) && !declared.contains(name)) {
                errors.add(name);
            }
        }
        if (WATCH_CALL.matcher(script).find() && !declared.contains("watch")) {
            errors.add("watch(…) 未从 vue 导入");
        }
        if (NEXT_TICK_CALL.matcher(script).find() && !declared.contains("nextTick")) {
            errors.add("nextTick(…) 未从 vue 导入");
        }

        String templateHandlerError = detectMissingTemplateHandlers(template, declared);
        if (StringUtils.isNotEmpty(templateHandlerError)) {
            errors.add(templateHandlerError);
        }

        if (errors.isEmpty()) {
            return null;
        }
        return "Script/Template 存在未声明绑定，将导致运行时 ReferenceError："
                + String.join("、", errors)
                + "。请补全 const/import 声明或移除多余引用。";
    }

    private Set<String> collectDeclaredBindings(String script) {
        Set<String> declared = new LinkedHashSet<>();
        collectImportNames(script, VUE_IMPORT, declared);
        collectImportNames(script, VUE_ROUTER_IMPORT, declared);
        Matcher constMatcher = CONST_DECL.matcher(script);
        while (constMatcher.find()) {
            declared.add(constMatcher.group(1));
        }
        Matcher destructureMatcher = Pattern.compile(
                "(?:const|let|var)\\s*\\{([^}]+)\\}\\s*=",
                Pattern.MULTILINE).matcher(script);
        while (destructureMatcher.find()) {
            for (String part : destructureMatcher.group(1).split(",")) {
                String name = part.trim();
                if (name.contains(":")) {
                    name = name.substring(name.indexOf(':') + 1).trim();
                }
                if (!name.isEmpty()) {
                    declared.add(name);
                }
            }
        }
        Matcher fnMatcher = FUNCTION_DECL.matcher(script);
        while (fnMatcher.find()) {
            declared.add(fnMatcher.group(1));
        }
        Matcher computedMatcher = COMPUTED_DECL.matcher(script);
        while (computedMatcher.find()) {
            declared.add(computedMatcher.group(1));
        }
        // import default / namespace
        if (script.contains("import request from")) {
            declared.add("request");
        }
        if (script.contains("import useMetadataStore")) {
            declared.add("useMetadataStore");
            declared.add("metadataStore");
        }
        if (script.contains("import { ElMessage")) {
            declared.add("ElMessage");
            declared.add("ElMessageBox");
        }
        if (script.contains("import * as echarts")) {
            declared.add("echarts");
        }
        return declared;
    }

    private void collectImportNames(String script, Pattern importPattern, Set<String> target) {
        Matcher matcher = importPattern.matcher(script);
        while (matcher.find()) {
            for (String part : matcher.group(1).split(",")) {
                String trimmed = part.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String name = trimmed.contains(" as ")
                        ? trimmed.substring(trimmed.lastIndexOf(" as ") + 4).trim()
                        : trimmed.split("\\s+")[0].trim();
                if (!name.isEmpty()) {
                    target.add(name);
                }
            }
        }
    }

    private boolean usesIdentifier(String text, String name) {
        return Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(text).find();
    }

    /**
     * Template @click / :attr 引用的 handler 必须在 Script 中声明（不做 platformGlobals 白名单）。
     */
    private String detectMissingTemplateHandlers(String template, Set<String> declared) {
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        Set<String> handlers = new LinkedHashSet<>();
        Matcher atMatcher = Pattern.compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (atMatcher.find()) {
            handlers.add(atMatcher.group(1));
        }
        Matcher bindMatcher = Pattern.compile(":[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (bindMatcher.find()) {
            String ref = bindMatcher.group(1);
            if (!ref.contains(".") && !ref.contains("(")) {
                handlers.add(ref);
            }
        }
        List<String> missing = new ArrayList<>();
        for (String handler : handlers) {
            if (isIgnorableTemplateRef(handler)) {
                continue;
            }
            if (!declared.contains(handler)) {
                missing.add(handler);
            }
        }
        if (missing.isEmpty()) {
            return null;
        }
        if (missing.size() > 5) {
            return "Template 处理器未声明(" + missing.size() + "个): "
                    + String.join(", ", missing.subList(0, 3)) + "...";
        }
        return "Template 处理器未声明: " + String.join(", ", missing);
    }

    private boolean isIgnorableTemplateRef(String name) {
        if (name == null || name.length() <= 1) {
            return true;
        }
        // Vue 内置 / 字面量 / 常见组件
        return Set.of("true", "false", "null", "undefined", "scope", "row", "index", "item", "opt", "file", "data",
                "mode", "type", "command", "Plus", "Edit", "Delete", "Search", "Refresh", "Download", "Upload",
                "ArrowDown", "ArrowUp", "ArrowLeft", "ArrowRight", "View", "CopyDocument", "Operation",
                "Promotion", "Checked", "UploadFilled").contains(name);
    }
}
