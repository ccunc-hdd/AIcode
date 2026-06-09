package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 低代码页面上下文解析辅助类
 * @author huidiandian
 */
@Component
public class LowcodePageContextHelper {

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private SysLcPageRegistryMapper registryMapper;

    public String resolveFormPagePath(SysLcPageSource listSource) {
        if (listSource.getModelId() == null) {
            return null;
        }
        SysLcPageSource query = new SysLcPageSource();
        query.setModelId(listSource.getModelId());
        query.setPageType("dynamic");
        query.setPageFunctionType(LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID);
        List<SysLcPageSource> detailPages = sysLcDynamicPageService.selectSourceList(query);
        if (detailPages == null || detailPages.isEmpty()) {
            return null;
        }
        String tableName = listSource.getModelTableName();
        for (SysLcPageSource detail : detailPages) {
            if (listSource.getPageCode().equals(detail.getPageCode())) {
                continue;
            }
            String subCat = StringUtils.isNotEmpty(detail.getModelTableName())
                    ? detail.getModelTableName()
                    : (StringUtils.isNotEmpty(tableName) ? tableName : "form");
            return "/dynamic/" + subCat + "/" + detail.getPageCode();
        }
        return null;
    }

    /**
     * 判断当前页面是否为详情/表单页（非列表页）
     */

    public boolean isDetailOrFormPage(SysLcPageSource source, String originalSource) {
        if (source != null && source.getPageFunctionType() != null
                && LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return true;
        }
        if (StringUtils.isEmpty(originalSource)) {
            return false;
        }
        boolean hasForm = originalSource.contains("<el-form") || originalSource.contains("const form = reactive");
        if (!hasForm) {
            return false;
        }
        boolean hasListTable = originalSource.contains("data-lc-type=\"table\"")
                || Pattern.compile("<el-table\\b").matcher(originalSource).find();
        if (!hasListTable) {
            return true;
        }
        // 含 el-form 也含 el-table 时：若存在提交/保存按钮，说明是表单页内嵌了明细列表，仍视为表单页
        boolean hasSubmitAction = originalSource.contains("submitForm") || originalSource.contains("handleSubmit")
                || originalSource.contains("@click=\"submit") || originalSource.contains("type=\"submit\"")
                || originalSource.contains("保存草稿") || originalSource.contains("提 交") || originalSource.contains("提交");
        return hasSubmitAction;
    }

    /**
     * 为详情/表单页注入 props.id/mode 双兼容逻辑，确保 dynamic-renderer 弹窗打开时能加载数据
     */

    public String injectAnalysisResult(String prompt, String step11Result) {
        if (StringUtils.isEmpty(prompt) || StringUtils.isEmpty(step11Result)) {
            return prompt;
        }
        return prompt.replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
    }

    public PagePublishDTO buildPublishDto(SysLcPageSource source) {
        String pageCategoryStr = source.getPageCategory() != null ? String.valueOf(source.getPageCategory()) : null;
        SysLcPageRegistry registry = registryMapper.selectByPageCode(source.getPageCode(), source.getTerminalType(),
                source.getModelId(), pageCategoryStr);

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(source.getPageCode());
        publishDTO.setVersionNum("test");
        publishDTO.setTerminalType(source.getTerminalType());
        publishDTO.setModelId(source.getModelId());
        publishDTO.setPageCategory(pageCategoryStr);
        publishDTO.setRoutePath(registry != null ? registry.getRoutePath() : null);
        publishDTO.setIsTest(true);
        return publishDTO;
    }
}