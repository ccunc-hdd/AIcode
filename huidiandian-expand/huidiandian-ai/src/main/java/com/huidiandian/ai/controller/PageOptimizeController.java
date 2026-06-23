package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.PageOptimizeReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmClient;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 页面优化 AI 服务控制器
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/page")
public class PageOptimizeController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeController.class);

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeComponentDocHelper componentDocHelper;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

    /**
     * 页面优化流式对话接口
     */
    @PostMapping(value = "/optimize", produces = "text/event-stream")
    public SseEmitter optimizePage(@RequestBody PageOptimizeReqVo vo) {
        // 创建 10 分钟超时的 SseEmitter
        SseEmitter emitter = new SseEmitter(600000L);

        if (StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "页面模板 ID 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        lowcodeAgentExecutor.execute(() -> {
            try {
                // 1. 获取页面源码与模板数据
                SysLcPageSource page = sysLcDynamicPageService.selectSourceById(Long.valueOf(vo.getTemplateId()));
                if (page == null) {
                    sseHelper.sendProgress(emitter, "error", "未找到页面模板（ID: " + vo.getTemplateId() + "）");
                    sseHelper.completeEmitter(emitter);
                    return;
                }

                sseHelper.sendProgress(emitter, "progress", "正在收集页面配置与组件规范文档...");

                // 2. 拼接每一个自定义组件的详细使用说明
                String componentDocs = componentDocHelper.getComponentDocs(vo.getCustomComponents());

                // 3. 获取并渲染 {target_node_detail_templates} 后的数据
                String detailTemplatesPlaceholder = "{target_node_detail_templates}";
                String renderedDetailTemplates = promptVarsUtil.replaceAll(
                        detailTemplatesPlaceholder, 
                        vo.getPageCategory(), 
                        vo.getModelId(), 
                        vo.getTemplateId(), 
                        null, null, null, null
                );

                // 4. 组装 AI Prompt
                StringBuilder userPrompt = new StringBuilder();
                userPrompt.append("请协助对下述低代码 Vue 3 页面进行代码优化和功能调整。\n\n");
                userPrompt.append("### 1. 修改需求说明\n").append(vo.getRequirement()).append("\n\n");
                userPrompt.append("### 2. 当前子系统可用的详情页路由列表 ({target_node_detail_templates})\n");
                userPrompt.append(renderedDetailTemplates).append("\n\n");
                userPrompt.append("### 3. 组件规范与使用说明文档\n").append(componentDocs).append("\n\n");
                userPrompt.append("### 4. 待优化的当前页面源码\n");
                userPrompt.append("```vue\n").append(page.getVueSource()).append("\n```\n\n");
                userPrompt.append("请严格遵循上述低代码自定义组件规范说明，结合用户输入的修改需求进行代码优化设计。\n");
                userPrompt.append("请直接返回优化完成后的完整 VUE 代码，代码放置于 ```vue ... ``` 块中，不要提供任何额外的 markdown 文字说明。");

                String systemPrompt = "你是低代码 Vue 3 页面开发与重构优化专家。" +
                        "你必须严格遵循组件的属性与参数规范，绝对禁止给低代码组件传入虚假的、文档中不存在的参数；" +
                        "所有跳转详情页 link 等链接，优先参考系统可用的详情页路由列表；" +
                        "待办必须使用 lc-todo-list，审批历史必须使用 lc-audit-record。" +
                        "只输出完整的 VUE 代码，放置在 markdown 代码块中，不要附带任何普通文本解释。";

                sseHelper.sendProgress(emitter, "progress", "正在调用 AI 大模型进行页面优化重写，请稍等...");

                // 5. 调用 AI Client
                String result = agentLlmClient.generate("page-optimize", systemPrompt, userPrompt.toString());

                if (StringUtils.isEmpty(result)) {
                    sseHelper.sendProgress(emitter, "error", "AI 优化未返回有效结果");
                } else {
                    // 发送优化后的完整代码到前端
                    sseHelper.sendProgress(emitter, "success", result);
                }
            } catch (Exception e) {
                log.error("Page optimization AI process error", e);
                sseHelper.sendProgress(emitter, "error", "AI 优化过程中发生系统异常: " + e.getMessage());
            } finally {
                sseHelper.completeEmitter(emitter);
            }
        });

        return emitter;
    }
}
