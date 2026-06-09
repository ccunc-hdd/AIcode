package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptContextInjector;
import com.huidiandian.ai.service.lowcode.helper.LowcodeTabContextHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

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
    private IPromptService promptService;

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeTabContextHelper tabContextHelper;

    @Autowired
    private LowcodePromptContextInjector promptContextInjector;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    public String runBaseScript(LowcodeConversionContext ctx, String jsonText, String step11Result) {
        SysLcPageSource source = ctx.getSource();
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "[4/7] 正在编写 Vue 3 Script Setup 基础逻辑与 CRUD 代码...");
        PromptReqVo step21Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_21, ctx.getVo());
        String step21Prompt = promptService.prompt(step21Req);
        step21Prompt = step21Prompt.replace("{generated_json_config}", jsonText)
                .replace("[请在此处粘贴阶段一生成的 JSON 配置数组]", jsonText)
                .replace("[此处粘贴阶段一生成的 JSON 配置数组]", jsonText);
        step21Prompt = pageContextHelper.injectAnalysisResult(step21Prompt, step11Result);
        step21Prompt += tabContextHelper.buildTabConversionHint(source.getVueSource());
        String formPagePath = pageContextHelper.resolveFormPagePath(source);
        step21Prompt += promptContextInjector.buildScriptStepEnhancement(source, source.getVueSource(),
                step11Result, formPagePath);

        String step21Result = deepSeekAiAdapter.generateText(
                "你是一个前端全栈逻辑架构师。请严格按附录 D 字段映射表使用物理下划线列名；getList 解析数据服务时优先 Array.isArray(res.data)；"
                        + "页面类型三分法：经典列表页（分页+弹窗表单）禁止 defineProps/recordId/getDetail/watch(recordId)；"
                        + "主从布局页（左列表/树选中+右内嵌 form，无弹窗表单）必须 getDetail(id)+submitForm+getList，禁止 defineProps/recordId；"
                        + "独立详情/弹窗子页必须 defineProps+recordId computed+getDetail 使用 recordId.value；"
                        + "列表页跳转表单必须用 openDialog 禁止 router.push；"
                        + "openDialog 须设置 formId=row.id，模板 dynamic-renderer 用 :id=\"formId\" 禁止 data-id；"
                        + "advancedParams 每字段独立物理列名，applyAdvancedSearch 逐字段映射 queryParams；"
                        + "若内容页中含有其他关联表的列表区域（如明细列表、附件列表），须为其单独生成对应的 getXxxList() 方法，使用对应数据服务接口而非硬编码默认数据；"
                        + "若页面含多个 el-tab-pane，必须为每个标签页编写独立数据加载/CRUD 逻辑，禁止只实现第一个标签页或保留 Mock 硬编码数组；"
                        + "每个 const xxx = ref(...) 变量全局只能声明一次，禁止重复声明；"
                        + "上传须 getUploadAction（含 window.__HC_BASE_API__）+ uploadHeaders；原生 el-upload 模板须 :headers=\"uploadHeaders\"；"
                        + "部门树用 getDeptTree 赋值 deptTree，禁止 onMounted 调用未定义的 loadDeptTreeOptions；"
                        + "data-lc-type=relate 或 sys_dept/sys_user 关联字段禁止声明 xxxOptions（步骤3用 RelatedField）；"
                        + "只输出 <script setup> 围栏内代码，不要说明文字。",
                step21Prompt,
                modelName);
        if (StringUtils.isEmpty(step21Result) || step21Result.trim().length() < 100) {
            sseHelper.sendProgress(ctx.getEmitter(), "warning", "[4/7] 步骤4 基础脚本输出异常（内容过短或为空），后续步骤质量可能受影响。");
        } else if (!step21Result.contains("onMounted") && !step21Result.contains("getList")
                && !step21Result.contains("getDetail")) {
            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                    "[4/7] 步骤4 基础脚本缺少核心生命周期/数据加载函数（onMounted/getList/getDetail），请关注步骤5生成质量。");
        }
        sseHelper.sendProgress(ctx.getEmitter(), "baseScript", step21Result);
        return step21Result;
    }

    public String generateAdvancedScript(String step22PromptBase, int vueRetry, String vueErrorContext) {
        String step22Prompt = step22PromptBase;
        if (vueRetry > 0) {
            step22Prompt += "\n\n【系统提醒：上一次生成的 Vue 代码校验或编译失败，请根据以下报错进行修正】\n"
                    + vueErrorContext
                    + "\n\n修复要求：\n"
                    + "1. 数据服务列表解析必须写：const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])\n"
                    + "2. 成功码必须是 res.code === 200\n"
                    + "3. 若含多个 el-tab-pane，必须为每个标签页补全数据加载逻辑，禁止硬编码 Mock 数组\n"
                    + "4. 禁止重复声明同名 const ref 变量（如 zzbmOptions 只能声明一次）\n"
                    + "5. 页面类型三分法：经典列表页禁止 recordId/getDetail/watch(recordId)；主从布局页必须 getDetail(id)+submitForm 禁止 recordId/defineProps；独立详情页 getDetail 必须用 recordId.value 且 onMounted 兼容 props.id\n"
                    + "6. 禁止 onMounted 调用未定义函数（如 loadDeptTreeOptions）；部门树结果赋 deptTree\n"
                    + "7. advancedParams 每字段唯一 v-model；上传须 uploadHeaders\n"
                    + "8. 只输出 <script setup> 完整代码，不要说明文字";
        }
        return deepSeekAiAdapter.generateText(
                "你是一个前端全栈开发与图表可视化专家。必须为所有位置的 el-select/el-radio/el-checkbox/el-tree（含查询区/高级查询 advancedParams）编写 categoryType 参数的 /system/categoryTree/tree 加载；禁止 params.type；选项 value 绑定 item.id；"
                        + "data-lc-type=relate 或 sys_dept/sys_user 关联字段禁止声明 xxxOptions 或调 categoryTree（模板用 RelatedField 自行加载）；"
                        + "合并 Base Script 时禁止重复声明同名 const ref 变量（如 zzbmOptions 只能声明一次）；"
                        + "经典列表页禁止注入 recordId/getDetail/watch(recordId)；主从布局页保留 getDetail(id) 禁止 recordId/defineProps；"
                        + "独立详情页须 watch(recordId) 同步业务主键 ref 后 getDetail()；onMounted 取 id 须 props.id||route；"
                        + "部门树 GET /system/user/deptTree 结果赋 deptTree，禁止只写缓存变量或调用未定义 loadDeptTreeOptions；"
                        + "若表单页含创建者/创建部门/创建单位等默认信息展示字段（create_by、dept_name、org_name 等），新增模式须调用 request.get('/getInfo') 填充创建者与 dept_id/unit_id，部门名取 user.dept.deptName，单位名通过 /system/user/deptTree 按 unitId 解析；查看/编辑模式在 getDetail 后根据 dept_id/unit_id 解析展示名，禁止 userStore.deptName（store 无此字段）；"
                        + "上传须 getUploadAction（含 window.__HC_BASE_API__）+ uploadHeaders；advancedParams 每字段独立物理列名；"
                        + "表单提交成功后调用 handleFormSubmitSuccess(savedId) 代替直接调用 emit('success')，该函数已由平台注入，会同时处理弹窗关闭和独立页面跳转到查看页；"
                        + "若页面含多个 el-tab-pane，必须为每个标签页补全数据加载、子表 CRUD、时间线/图表逻辑，禁止硬编码 Mock 数组，Tab 内图表须在 activeTab 切换后 nextTick 初始化；"
                        + "只输出 <script setup> 完整代码。",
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
