package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSfcScriptContract;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码 Agent 步骤 2.1 / 2.2 / 3：Script 与 Template 生成
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentScriptStepService {

    private static final String VUE_REPAIR_SYSTEM_PROMPT =
            "你是 Vue 3 SFC 编译修复专家。用户会提供 Vite/Vue 编译或语法报错，以及当前完整 .vue 页面源码。"
                    + "请只做最小改动修复报错，输出修复后的完整 .vue 文件（含 <template>、<script setup>，保留已有 <style>）。"
                    + "必须保留平台标记 /* __LC_PLATFORM_CRUD_START__ */、/* __LC_CUSTOM_START__ */ 等注释块；"
                    + "禁止 TypeScript；接口成功码 res.code === 200；"
                    + "数据服务 URL 格式 /api/lc/data-service/{code}，禁止 /execute；"
                    + "若 mapListRowFields 不完整（如 row => ({;），须补全为合法对象映射并闭合括号；"
                    + "禁止删除 getList/getDetail/submitForm 等平台 CRUD 方法，除非报错明确指向重复声明且可安全合并。";

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    public String runBaseScript(LowcodeConversionContext ctx, String jsonText, String step11Result) {
        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                ctx.nextStepLabel() + " 跳过 AI 基础 Script：标准 CRUD / 选项加载由 sfc-generator 规则平台注入...");
        String step21Result = LowcodeSfcScriptContract.emptyCustomShell();
        sseHelper.sendProgress(ctx.getEmitter(), "baseScript", step21Result);
        return step21Result;
    }

    public String generateAdvancedScript(String step22PromptBase, int vueRetry, String vueErrorContext) {
        String step22Prompt = step22PromptBase;
        if (vueRetry > 0) {
            step22Prompt += "\n\n【系统提醒：上一次生成的 Vue 代码校验或编译失败，请根据以下报错进行修正】\n"
                    + vueErrorContext
                    + "\n\n修复要求：\n"
                    + "1. 只保留图表/统计 CUSTOM 代码，删除 getList/getDetail/Options/getLabel 等平台已注入内容\n"
                    + "2. CUSTOM 块内禁止任何 import（含 vue/vue-router/request/echarts）；禁止 watch(recordId) 及 defineProps/recordId\n"
                    + "3. 数据服务成功码 res.code === 200；图表序列 Array.isArray(res.data) ? res.data : (res.rows || [])\n"
                    + "4. 数据服务请求 URL 必须为 /api/lc/data-service/{code}，禁止追加 /execute 后缀，禁止将 code 写入请求体\n"
                    + "5. 禁止重复声明同名 const；图表 Tab 须在 activeTab + nextTick 后 init\n"
                    + "6. 只输出 /* __LC_CUSTOM_START__ */ 与 /* __LC_CUSTOM_END__ */ 之间代码";
        }
        return agentLlmClient.generate("step-2.2-advanced-script",
                "你是图表与统计数据服务 Script 专家。CRUD/选项/getLabel/getUploadAction/form/queryParams 均由 "
                        + "huidiandian-ui/src/utils/sfc-generator 平台注入，禁止编写。"
                        + "只输出 /* __LC_CUSTOM_START__ */ 与 /* __LC_CUSTOM_END__ */ 之间代码："
                        + "api_chart_* / api_stats_* 的 load 方法、statsData/chartData ref、ECharts init/watch/resize/dispose。"
                        + "数据服务调用格式：request.post('/api/lc/data-service/api_xxx', { params })，禁止 /execute 后缀。"
                        + "CUSTOM 块内禁止 import 与 watch(recordId)；禁止输出完整 <script setup>，禁止 TypeScript。",
                step22Prompt,
                vueRetry);
    }

    public String generateTemplate(String step3PromptBase, String step22Result, int vueRetry, String vueErrorContext) {
        String step3Prompt = step3PromptBase
                .replace("{generated_script_setup}", step22Result)
                .replace("[请在此处粘贴第二步生成的 script setup 代码]", step22Result)
                .replace("[此处粘贴第二步生成的 script setup 代码]", step22Result);
        if (vueRetry > 0) {
            step3Prompt += "\n\n【系统提醒：上一次生成的 Vue 代码校验或编译失败，请根据以下报错修正 Template】\n"
                    + vueErrorContext;
            if (vueErrorContext != null && vueErrorContext.contains("未声明")) {
                step3Prompt += "\n\n【绑定修补提示】禁止手写 el-table/el-table-column 与 getList/handleView 等列表 CRUD；"
                        + "列表区必须保留 <!-- SFC_DEFAULT_LIST --> 占位与 data-lc-var-prefix/data-lc-parent-key（子表）。";
            }
        }
        return agentLlmClient.generate("step-3-template",
                "你是一个页面布局与样式设计专家。请严格按照页面需求返回 HTML 布局和样式骨架，表单项和列表必须通过标识符占位，后续由后端注入替换，禁止编写具体输入/展示组件：\n"
                        + "1. 表单项：每个字段只写空壳 el-form-item（必须包含 label、prop 属性，且带有 data-lc-type=\"field\"），其内部只放占位注释 <!-- SFC_FIELD:columnName -->（columnName 替换为物理列名），绝对禁止手写 input/select/RelatedField/file-upload 等具体输入组件；\n"
                        + "2. 列表区：只写 LC_DYNAMIC 标记包裹的 data-lc-type=\"table\" 容器，内部放 <!-- SFC_DEFAULT_LIST --> 占位，绝对禁止手写 el-table 或 el-table-column；若为子表，则容器上必须带 data-lc-var-prefix 与 data-lc-parent-key 属性；\n"
                        + "3. 图表与统计：保留容器 div 并绑定 ECharts ref，具体的统计数据服务由 AI 另行返回 JSON 并在 Script 中加载；\n"
                        + "4. 弹窗：el-dialog 内只放 dynamic-renderer 组件，绑定 :path=\"getRoutePath(formPagePath)\"、:id=\"formId\"、:mode=\"formModeVal\"、@success=\"handleFormSuccess\"，绝对禁止手写静态 el-form；\n"
                        + "5. 绝对禁止手写不存在的低代码组件：禁止手写 <lc-search>、<lc-actions>、<lc-tree>、<lc-dialog>、<lc-batch-dialog>、<lc-drawer> 等任何不存在的自定义组件，栏目树、查询条件、操作按钮及列表等高阶逻辑由内置的 <lc-list> 或标准 Element Plus 组件和占位符处理，禁止额外编写上述不存在的自定义组件及其绑定的事件/变量。\n"
                        + "只输出 <template> 代码块，保留 LC_DYNAMIC_START 标记及 data-lc-* 属性。",
                step3Prompt,
                vueRetry);
    }

    /**
     * 将编译/语法报错与完整页面源码提交 AI，获取修复后的 .vue。
     */
    public String repairVueSource(String vueSource, String errorMessage, int attempt) {
        if (StringUtils.isEmpty(vueSource) || StringUtils.isEmpty(errorMessage)) {
            return null;
        }
        String userPrompt = buildVueRepairUserPrompt(vueSource, errorMessage);
        return agentLlmClient.generate("step-vue-compile-repair", VUE_REPAIR_SYSTEM_PROMPT, userPrompt, attempt);
    }

    /**
     * 清洗 AI 修复输出，结构不合法时返回 null。
     */
    public String normalizeRepairedVueOutput(String aiOutput) {
        if (StringUtils.isEmpty(aiOutput)) {
            return null;
        }
        String cleaned = LowcodeVueTextUtil.cleanCodeBlock(aiOutput).trim();
        String lower = cleaned.toLowerCase();
        if (!lower.contains("<template") || !lower.contains("</template>") || !lower.contains("<script")) {
            return null;
        }
        if (LowcodeVueTextUtil.countOccurrences(lower, "<script setup") > 1) {
            return null;
        }
        return cleaned;
    }

    /**
     * 是否属于编译/语法类错误（可触发「报错 + 完整页面」AI 修复）。
     */
    public static boolean isCompileOrSyntaxError(String errorMessage) {
        if (StringUtils.isEmpty(errorMessage)) {
            return false;
        }
        if (errorMessage.contains("Vite")
                || errorMessage.contains("Unexpected token")
                || errorMessage.contains("SyntaxError")
                || errorMessage.contains("语法")
                || errorMessage.contains("编译")) {
            return true;
        }
        return errorMessage.contains("form reactive")
                || errorMessage.contains("reactive 对象字面量内误写入 const")
                || errorMessage.contains("reactive 未闭合且对象内存在 const")
                || errorMessage.contains("Unexpected keyword 'const'")
                || errorMessage.contains("孤立的对象字段")
                || errorMessage.contains("孤立的 } catch")
                || errorMessage.contains("TypeScript 类型断言")
                || errorMessage.contains("mapListRowFields")
                || errorMessage.contains("未声明");
    }

    private static String buildVueRepairUserPrompt(String vueSource, String errorMessage) {
        StringBuilder sb = new StringBuilder();
        sb.append("【编译/语法报错】\n").append(errorMessage.trim()).append("\n\n");
        sb.append("【当前页面完整源码】\n");
        if (vueSource.length() > LowcodeAgentConstants.VUE_REPAIR_MAX_SOURCE_CHARS) {
            sb.append(vueSource, 0, LowcodeAgentConstants.VUE_REPAIR_MAX_SOURCE_CHARS);
            sb.append("\n\n<!-- [源码过长已截断，后文省略] -->\n");
        } else {
            sb.append(vueSource);
        }
        sb.append("\n\n请输出修复后的完整 .vue 文件，不要附加解释。");
        return sb.toString();
    }
}
