package com.huidiandian.ai.service.lowcode.convert;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.domain.vo.convert.ConvertFieldMapping;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.domain.vo.convert.FormFieldComponentOverride;
import com.huidiandian.ai.service.lowcode.StaticToDynamicContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * S4+S5+S6：机械注入 script / 改写 template / Vite 校验。
 */
@Service
public class StaticToDynamicVueTransformService {

    private static final Pattern SCRIPT_SETUP = Pattern.compile(
            "(<script\\s+setup[^>]*>)([\\s\\S]*?)(</script>)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TEMPLATE = Pattern.compile(
            "(<template[^>]*>)([\\s\\S]*?)(</template>)", Pattern.CASE_INSENSITIVE);
    private static final Pattern FORM_ITEM = Pattern.compile(
            "(<el-form-item[^>]*label=\"[^\"]*\"[^>]*>[\\s\\S]*?v-model=\"form\\.([a-zA-Z0-9_]+)\"[\\s\\S]*?</el-form-item>)",
            Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    public boolean run(StaticToDynamicContext ctx) {
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "S4+S5 正在注入动态取数脚本...");
        String vue = ctx.getVueSource();
        if (StringUtils.isEmpty(vue)) {
            throw new ServiceException("vueSource 为空");
        }
        List<FormFieldComponentOverride> overrides = buildFormOverrides(ctx);
        ctx.setFormFieldOverrides(overrides);

        String script = extractScript(vue);
        String injectedScript = injectFetchLogic(script, ctx);
        vue = replaceScript(vue, injectedScript);
        ctx.setScriptSetup(injectedScript);

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "S6 正在改写模板并校验组件...");
        String template = extractTemplate(vue);
        template = applyFormComponentOverrides(template, overrides, ctx);
        vue = replaceTemplate(vue, template);
        ctx.setTemplate(template);

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在调用 Vite 校验 Vue 源码...");
        String validate = buildServiceClient.validateVueSource(vue);
        int retry = 0;
        while (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(validate) && retry < 1) {
            retry++;
            sseHelper.sendProgress(ctx.getEmitter(), "info", "Vite 校验失败，尝试修复: " + validate);
            validate = buildServiceClient.validateVueSource(vue);
        }
        if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(validate)) {
            throw new ServiceException(LowcodeAgentConstants.CODE_VUE_BUILD_FAILED + ": " + validate);
        }
        ctx.setVueSource(vue);
        return true;
    }

    private List<FormFieldComponentOverride> buildFormOverrides(StaticToDynamicContext ctx) {
        List<FormFieldComponentOverride> overrides = new ArrayList<>();
        if (ctx.getConfirmedFieldMappings() == null) {
            return overrides;
        }
        for (ConvertFieldMapping mapping : ctx.getConfirmedFieldMappings()) {
            if (mapping == null || Boolean.TRUE.equals(mapping.getSkip())) {
                continue;
            }
            String fieldType = mapping.getFieldType();
            String component = resolveComponent(fieldType, mapping.getComponentOverride());
            if (component == null) {
                continue;
            }
            FormFieldComponentOverride override = new FormFieldComponentOverride();
            override.setNodePath(mapping.getNodePath());
            override.setUiField(mapping.getUiField());
            override.setFieldType(fieldType);
            override.setComponent(component);
            override.setProps(mapping.getComponentProps());
            overrides.add(override);
        }
        return overrides;
    }

    private String resolveComponent(String fieldType, String componentOverride) {
        if (StringUtils.isNotEmpty(componentOverride)) {
            return componentOverride;
        }
        if (StringUtils.isEmpty(fieldType)) {
            return null;
        }
        return switch (fieldType) {
            case "image" -> "image-upload";
            case "file" -> "file-upload";
            case "audio" -> "audio-upload";
            case "video" -> "video-upload";
            case "related" -> "RelatedField";
            default -> null;
        };
    }

    private String injectFetchLogic(String script, StaticToDynamicContext ctx) {
        StringBuilder sb = new StringBuilder();
        final String originalScript = script == null ? "" : script;
        sb.append(originalScript);
        if (!originalScript.contains("import request from")) {
            sb.append("\nimport request from '@/utils/request'\n");
        }
        if (!originalScript.contains("from 'vue'") && !originalScript.contains("from \"vue\"")) {
            sb.append("import { ref, onMounted } from 'vue'\n");
        } else if (!originalScript.contains("onMounted")) {
            sb.append("import { onMounted } from 'vue'\n");
        }
        List<DataSourceDecision> decisions = ctx.getConfirmedDecisions();
        if (decisions == null) {
            return sb.toString();
        }
        for (DataSourceDecision decision : decisions) {
            if (decision == null || !StaticToDynamicConvertConfirmHelper.ACTION_BIND.equals(decision.getAction())) {
                continue;
            }
            String varName = resolveVarName(decision.getNodePath());
            if (isDegraded(ctx, decision.getNodePath())) {
                continue;
            }
            if ("builtin_list".equals(decision.getSource()) && StringUtils.isNotEmpty(decision.getTable())) {
                appendBuiltinListFetch(sb, varName, decision.getTable());
            } else if ("builtin_crud".equals(decision.getSource()) && StringUtils.isNotEmpty(decision.getTable())) {
                appendBuiltinCrudFetch(sb, varName, decision.getTable());
            } else if ("custom_sql".equals(decision.getSource())
                    && StringUtils.isNotEmpty(decision.getServiceCode())) {
                appendCustomServiceFetch(sb, varName, decision.getServiceCode());
            }
        }
        if (ctx.getAdditionalNodes() != null) {
            ctx.getAdditionalNodes().forEach(extra -> {
                if (extra == null || StringUtils.isEmpty(extra.getNodePath())) {
                    return;
                }
                String varName = resolveVarName(extra.getNodePath());
                if (!originalScript.contains(varName) && !sb.toString().contains("const " + varName)) {
                    sb.append("const ").append(varName).append(" = ref([])\n");
                }
                if ("list".equals(extra.getKind()) && StringUtils.isNotEmpty(extra.getTable())) {
                    appendBuiltinListFetch(sb, varName, extra.getTable());
                } else if ("form".equals(extra.getKind()) && StringUtils.isNotEmpty(extra.getTable())) {
                    sb.append("const ").append(varName).append(" = ref({})\n");
                }
            });
        }
        return sb.toString();
    }

    private void appendBuiltinListFetch(StringBuilder sb, String varName, String table) {
        if (sb.toString().contains("load" + capitalize(varName))) {
            return;
        }
        sb.append("\nconst load").append(capitalize(varName)).append(" = async () => {\n")
                .append("  const res = await request({ url: '/lowCode/data/").append(table)
                .append("/list', method: 'get', params: { pageNum: 1, pageSize: 100 } })\n")
                .append("  ").append(varName).append(".value = ")
                .append(LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR).append("\n")
                .append("}\n")
                .append("onMounted(() => { load").append(capitalize(varName)).append("() })\n");
    }

    private void appendBuiltinCrudFetch(StringBuilder sb, String varName, String table) {
        appendBuiltinListFetch(sb, varName, table);
    }

    private void appendCustomServiceFetch(StringBuilder sb, String varName, String serviceCode) {
        if (sb.toString().contains("load" + capitalize(varName))) {
            return;
        }
        sb.append("\nconst load").append(capitalize(varName)).append(" = async () => {\n")
                .append("  const res = await request({ url: '/lowcode/dataService/execute/")
                .append(serviceCode).append("', method: 'post', data: {} })\n")
                .append("  ").append(varName).append(".value = ")
                .append(LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR).append("\n")
                .append("}\n")
                .append("onMounted(() => { load").append(capitalize(varName)).append("() })\n");
    }

    private String applyFormComponentOverrides(String template, List<FormFieldComponentOverride> overrides,
            StaticToDynamicContext ctx) {
        if (StringUtils.isEmpty(template) || overrides == null || overrides.isEmpty()) {
            return template;
        }
        String result = template;
        for (FormFieldComponentOverride override : overrides) {
            if (override == null || StringUtils.isEmpty(override.getUiField())
                    || StringUtils.isEmpty(override.getComponent())) {
                continue;
            }
            Matcher matcher = FORM_ITEM.matcher(result);
            StringBuffer buffer = new StringBuffer();
            while (matcher.find()) {
                String field = matcher.group(2);
                if (!override.getUiField().equals(field)) {
                    matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
                    continue;
                }
                String block = matcher.group(1);
                String replacement = block.replaceAll("<el-input[^>]*/>", "<" + override.getComponent() + " />")
                        .replaceAll("<el-input[^>]*>[\\s\\S]*?</el-input>",
                                "<" + override.getComponent() + " />");
                if (replacement.equals(block)) {
                    ctx.getWarnings().add("字段 " + field + " 组件替换未命中，保留 el-input");
                }
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(buffer);
            result = buffer.toString();
        }
        return result;
    }

    private boolean isDegraded(StaticToDynamicContext ctx, String nodePath) {
        if (ctx.getDegradedNodes() == null) {
            return false;
        }
        return ctx.getDegradedNodes().stream()
                .anyMatch(d -> d != null && nodePath.equals(d.getNodePath()));
    }

    private String resolveVarName(String nodePath) {
        if (StringUtils.isEmpty(nodePath)) {
            return "dataRef";
        }
        int idx = nodePath.lastIndexOf('.');
        return idx >= 0 ? nodePath.substring(idx + 1) : nodePath;
    }

    private String capitalize(String name) {
        if (StringUtils.isEmpty(name)) {
            return "Data";
        }
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private String extractScript(String vue) {
        Matcher matcher = SCRIPT_SETUP.matcher(vue);
        return matcher.find() ? matcher.group(2) : "";
    }

    private String extractTemplate(String vue) {
        Matcher matcher = TEMPLATE.matcher(vue);
        return matcher.find() ? matcher.group(2) : "";
    }

    private String replaceScript(String vue, String scriptBody) {
        Matcher matcher = SCRIPT_SETUP.matcher(vue);
        if (!matcher.find()) {
            return vue + "\n<script setup>\n" + scriptBody + "\n</script>\n";
        }
        return matcher.replaceFirst("$1" + Matcher.quoteReplacement(scriptBody) + "$3");
    }

    private String replaceTemplate(String vue, String templateBody) {
        Matcher matcher = TEMPLATE.matcher(vue);
        if (!matcher.find()) {
            return vue;
        }
        return matcher.replaceFirst("$1" + Matcher.quoteReplacement(templateBody) + "$3");
    }
}
