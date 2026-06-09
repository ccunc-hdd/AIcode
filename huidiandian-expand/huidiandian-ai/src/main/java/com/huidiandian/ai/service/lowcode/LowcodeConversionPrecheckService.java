package com.huidiandian.ai.service.lowcode;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePrecheckResult;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptInjector;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 低代码转换前预检：跳过已转换页面、快速变量注入修复
 *
 * @author huidiandian
 */
@Service
public class LowcodeConversionPrecheckService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeConversionPrecheckService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeVueScriptInjector scriptInjector;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    /**
     * 检测已有转换状态，决定跳过、快速修复或继续完整流水线
     */
    public LowcodePrecheckResult evaluateExistingConversion(LowcodeConversionContext ctx) {
        SseEmitter emitter = ctx.getEmitter();
        SysLcPageSource source = ctx.getSource();
        String currentVueSource = source.getVueSource();

        if (StringUtils.isEmpty(currentVueSource) || !currentVueSource.contains("/api/lc/data-service/")) {
            return LowcodePrecheckResult.continuePipeline();
        }

        SysLcDataService svcQuery = new SysLcDataService();
        svcQuery.setPageId(source.getId());
        svcQuery.setType("2");
        List<SysLcDataService> existingSvcs = sysLcDataServiceService.selectSysLcDataServiceList(svcQuery);
        if (existingSvcs == null || existingSvcs.isEmpty()) {
            return LowcodePrecheckResult.continuePipeline();
        }

        if (!hasMockArrayPatterns(currentVueSource)) {
            if (hasUndeclaredKeyVars(currentVueSource)) {
                sseHelper.sendProgress(emitter, "warning",
                        "检测到页面已完成接口转换，但存在 recordId/formMode 未声明，启动快速注入修复...");
                if (applyQuickVarInjectionPatch(source, emitter)) {
                    sseHelper.sendProgress(emitter, "success", "智能一键转换全部成功！");
                    return LowcodePrecheckResult.finished(true);
                }
                sseHelper.sendProgress(emitter, "warning", "快速注入修复失败，将重新执行完整转换流程...");
                return LowcodePrecheckResult.continuePipeline();
            }
            sseHelper.sendProgress(emitter, "info",
                    "检测到页面已完成动态化转换（含 " + existingSvcs.size() + " 个数据服务配置），本次快速跳过。");
            sseHelper.sendProgress(emitter, "info", "如需重新转换，请先将页面源码还原为静态版本后再执行。");
            sseHelper.sendProgress(emitter, "success", "智能一键转换全部成功！");
            return LowcodePrecheckResult.finished(true);
        }

        sseHelper.sendProgress(emitter, "warning",
                "检测到页面已包含动态接口（" + existingSvcs.size()
                        + " 个数据服务），但仍存在未完成的 Mock 数据区块，将继续执行补充转换...");
        return LowcodePrecheckResult.continuePipeline();
    }

    private boolean hasMockArrayPatterns(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return false;
        }
        return vueSource.contains("ref([{")
                || vueSource.contains("ref( [{")
                || vueSource.contains("ref([ {")
                || vueSource.contains("ref(\n[{")
                || vueSource.contains("ref(\r\n[{");
    }

    private boolean hasUndeclaredKeyVars(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return false;
        }
        boolean recordIdUsedNotDeclared = vueSource.contains("recordId") && !vueSource.contains("const recordId");
        boolean formModeUsedNotDeclared = vueSource.contains("formMode") && !vueSource.contains("const formMode");
        return recordIdUsedNotDeclared || formModeUsedNotDeclared;
    }

    private boolean applyQuickVarInjectionPatch(SysLcPageSource source, SseEmitter emitter) {
        String vueSource = source.getVueSource();
        try {
            String scriptContent = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
            if (StringUtils.isEmpty(scriptContent)) {
                log.warn("快速注入修复：未能提取 script 块内容");
                return false;
            }
            String patched = scriptInjector.injectDetailPagePropsAndLoaders(scriptContent);
            if (patched.equals(scriptContent)) {
                log.warn("快速注入修复：injectDetailPagePropsAndLoaders 未变更脚本内容");
                return false;
            }
            int idx = vueSource.indexOf(scriptContent);
            if (idx < 0) {
                log.warn("快速注入修复：在 vueSource 中找不到 script 块，跳过");
                return false;
            }
            String patchedVue = vueSource.substring(0, idx) + patched
                    + vueSource.substring(idx + scriptContent.length());
            source.setVueSource(patchedVue);
            sysLcDynamicPageService.saveSource(source);
            sseHelper.sendProgress(emitter, "info", "props/recordId/formMode 定义已注入，正在重新编译...");
            PagePublishDTO publishDTO = pageContextHelper.buildPublishDto(source);
            sysLcDynamicPageService.publishVersion(publishDTO);
            sseHelper.sendProgress(emitter, "info", "Vite 编译通过，修复完成！");
            return true;
        } catch (Exception e) {
            log.warn("快速注入修复异常，将回退至完整转换流程: {}", e.getMessage());
            return false;
        }
    }
}
