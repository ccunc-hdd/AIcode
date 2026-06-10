package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSfcScriptContract;

/**
 * 低代码 Agent 步骤 2.1 / 2.2 / 3：Script 与 Template 生成
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentScriptStepService {

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    public String runBaseScript(LowcodeConversionContext ctx, String jsonText, String step11Result) {
        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                "[4/7] 跳过 AI 基础 Script：标准 CRUD / 选项加载由 sfc-generator 规则平台注入...");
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
                    + "2. 数据服务成功码 res.code === 200；图表序列 Array.isArray(res.data) ? res.data : (res.rows || [])\n"
                    + "3. 禁止重复声明同名 const；图表 Tab 须在 activeTab + nextTick 后 init\n"
                    + "4. 只输出 /* __LC_CUSTOM_START__ */ 与 /* __LC_CUSTOM_END__ */ 之间代码";
        }
        return deepSeekAiAdapter.generateText(
                "你是图表与统计数据服务 Script 专家。CRUD/选项/getLabel/getUploadAction/form/queryParams 均由 "
                        + "huidiandian-ui/src/utils/sfc-generator 平台注入，禁止编写。"
                        + "只输出 /* __LC_CUSTOM_START__ */ 与 /* __LC_CUSTOM_END__ */ 之间代码："
                        + "api_chart_* / api_stats_* 的 load 方法、statsData/chartData ref、ECharts init/watch/resize/dispose。"
                        + "禁止输出完整 <script setup>，禁止 TypeScript。",
                step22Prompt,
                modelName);
    }

    public String generateTemplate(String step3PromptBase, String step22Result, int vueRetry, String vueErrorContext) {
        String step3Prompt = step3PromptBase
                .replace("{generated_script_setup}", step22Result)
                .replace("[请在此处粘贴第二步生成的 script setup 代码]", step22Result)
                .replace("[此处粘贴第二步生成的 script setup 代码]", step22Result);
        if (vueRetry > 0) {
            step3Prompt += "\n\n【系统提醒：上一次生成的 Vue 代码校验或编译失败，请根据以下报错修正 Template】\n"
                    + vueErrorContext;
        }
        return deepSeekAiAdapter.generateText(
                "你是一个前端开发专家。v-model/prop 必须使用附录 C 物理列名；所有下拉/单选/复选必须用 v-for 动态选项且变量名与 Script 一致；"
                        + "data-lc-type=relate 或 sys_dept/sys_user 关联字段必须用 RelatedField 组件，禁止 el-select+xxxOptions；"
                        + "上传优先 file-upload；原生 el-upload 须 :headers=\"uploadHeaders\" 且 :action=\"getUploadAction('物理表名')\"；"
                        + "dynamic-renderer 必须 :path=\"getRoutePath(formPagePath)\" :id=\"formId\" :mode=\"formModeVal\"，绝对禁止 data-id；"
                        + "高级查询 advancedParams 每控件独立 v-model 物理列名，禁止两个 el-select 绑定同一字段；"
                        + "若页面含 el-tabs，必须输出全部 el-tab-pane 并逐页绑定 Script 变量，禁止只转换第一个标签页；"
                        + "只输出 <template> 代码块，保留 LC_DYNAMIC_START 及 data-lc-* 属性。",
                step3Prompt,
                modelName);
    }
}
