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

    private static final Pattern FORM_VMODEL = Pattern.compile("v-model=\"form\\.");
    private static final Pattern GET_LIST = Pattern.compile("\\bgetList\\b");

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
     * 经典列表页：查询区 + 主表格 + 分页，表单通过弹窗 dynamic-renderer 打开
     */
    public boolean isClassicListPage(SysLcPageSource source, String originalSource) {
        if (StringUtils.isEmpty(originalSource)) {
            return false;
        }
        if (source != null && LowcodeAgentConstants.PORTAL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return false;
        }
        if (LowcodeVueTextUtil.isPortalStageNavTemplate(originalSource)) {
            return false;
        }
        if (isSplitMasterDetailPage(originalSource)) {
            return false;
        }
        if (source != null && source.getPageFunctionType() != null
                && LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return false;
        }
        if (isStandaloneDetailPageWithoutClassicListCheck(source, originalSource)) {
            return false;
        }
        return hasClassicListSignals(originalSource);
    }


    /**
     * 经典列表页：应走 sfc-generator {@code pc-list-agent.js}，而非 AI 重写 Template + 简化 CRUD Script。
     * 覆盖左树右表与标准查询+表格+分页列表（树字段可选）。
     */
    public boolean shouldUsePcListGenerator(SysLcPageSource source, String originalSource) {
        if (!isClassicListPage(source, originalSource) || StringUtils.isEmpty(originalSource)) {
            return false;
        }
        if (isSplitMasterDetailPage(originalSource)) {
            return false;
        }
        if (LowcodeTabContextHelper.countTabPanes(originalSource) > 1) {
            return false;
        }
        return true;
    }

    /**
     * 主从布局页：左侧列表/树选中记录，右侧同页内嵌表单新增/编辑（非弹窗 dynamic-renderer）
     */
    public boolean isSplitMasterDetailPage(String source) {
        if (StringUtils.isEmpty(source) || !hasDataEntryForm(source)) {
            return false;
        }
        if (LowcodeVueTextUtil.isPortalStageNavTemplate(source)) {
            return false;
        }
        if (usesFormDialog(source)) {
            return false;
        }
        boolean hasListOrTreeSide = hasListTable(source) || source.contains("<el-tree");
        if (!hasListOrTreeSide) {
            return false;
        }
        // 左右分栏且右侧为表单区（非查询+分页列表）
        if (hasSplitLayoutMarker(source)) {
            if (source.contains("queryParams") && source.contains("el-pagination") && hasListTable(source)) {
                return false;
            }
            return true;
        }
        return hasSelectionDrivenForm(source);
    }

    /**
     * 独立表单/详情页（含 API 优先生成、mapping_json 判定 standalone_form）。
     */
    public boolean isStandaloneFormPage(SysLcPageSource source, String originalSource, String step11Result) {
        if (source != null && LowcodeAgentConstants.PORTAL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return false;
        }
        if (LowcodeVueTextUtil.isPortalStageNavTemplate(originalSource)) {
            return false;
        }
        if (isClassicListPage(source, originalSource) || isSplitMasterDetailPage(originalSource)) {
            return false;
        }
        if (isStandaloneDetailPage(source, originalSource)) {
            return true;
        }
        if (StringUtils.isNotEmpty(step11Result)
                && java.util.regex.Pattern.compile("\"pageType\"\\s*:\\s*\"standalone_form\"")
                        .matcher(step11Result).find()) {
            return true;
        }
        return false;
    }

    /**
     * 独立详情/表单页：路由页或弹窗 dynamic-renderer 子页，需 recordId + defineProps
     */
    public boolean isStandaloneDetailPage(SysLcPageSource source, String originalSource) {
        if (source != null && source.getPageFunctionType() != null
                && LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return true;
        }
        if (StringUtils.isEmpty(originalSource)) {
            return false;
        }
        if (isSplitMasterDetailPage(originalSource)) {
            return false;
        }
        if (isClassicListPage(source, originalSource)) {
            return false;
        }
        return isStandaloneDetailPageWithoutClassicListCheck(source, originalSource);
    }

    public boolean isStandaloneDetailPageWithoutClassicListCheck(SysLcPageSource source, String originalSource) {
        if (source != null && source.getPageFunctionType() != null
                && LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return true;
        }
        if (source != null && LowcodeAgentConstants.PORTAL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return false;
        }
        if (StringUtils.isEmpty(originalSource)) {
            return false;
        }
        if (LowcodeVueTextUtil.isPortalStageNavTemplate(originalSource)) {
            return false;
        }
        if (isSplitMasterDetailPage(originalSource)) {
            return false;
        }
        if (!hasDataEntryForm(originalSource)) {
            return originalSource.contains("<el-form") && !hasListTable(originalSource);
        }
        if (!hasListTable(originalSource)) {
            return true;
        }
        boolean hasTopLevelForm = hasTopLevelForm(originalSource);
        if (hasTopLevelForm) {
            return originalSource.contains("submitForm") || originalSource.contains("handleSubmit")
                    || originalSource.contains("@click=\"submitForm")
                    || originalSource.contains("@click='submitForm")
                    || originalSource.contains("保存草稿");
        }
        return false;
    }

    private boolean hasTopLevelForm(String html) {
        if (StringUtils.isEmpty(html)) {
            return false;
        }
        String cleanHtml = html.replaceAll("(?s)<el-dialog.*?</el-dialog>", "");
        return cleanHtml.contains("<el-form");
    }


    /**
     * 页面类型编码，与步骤 1.1 mapping_json.pageType 一致。
     */
    public String resolvePageTypeCode(SysLcPageSource source, String originalSource) {
        if (source != null && LowcodeAgentConstants.PORTAL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
            return "portal";
        }
        if (LowcodeVueTextUtil.isPortalStageNavTemplate(originalSource)) {
            return "portal";
        }
        if (StringUtils.isEmpty(originalSource)) {
            return inferPageTypeFromMetadata(source);
        }
        if (isClassicListPage(source, originalSource)) {
            return "classic_list";
        }
        if (isSplitMasterDetailPage(originalSource)) {
            return "master_detail";
        }
        return "standalone_form";
    }

    private String inferPageTypeFromMetadata(SysLcPageSource source) {
        if (source != null && source.getPageFunctionType() != null) {
            if (LowcodeAgentConstants.PORTAL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
                return "portal";
            }
            if (LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
                return "standalone_form";
            }
            if (LowcodeAgentConstants.MANAGE_PAGE_FUNCTION_TYPE_ID.equals(source.getPageFunctionType())) {
                return "classic_list";
            }
        }
        return "classic_list";
    }

    /**
     * 页面类型中文说明，供 Prompt 注入。
     */
    public String resolvePageTypeLabel(SysLcPageSource source, String originalSource) {
        return switch (resolvePageTypeCode(source, originalSource)) {
            case "classic_list" -> "经典列表页（分页+弹窗 dynamic-renderer，禁止 recordId/getDetail）";
            case "master_detail" -> "主从布局页（左列表/树选中+右内嵌 form，须 getDetail(id)+submitForm，禁止 recordId）";
            case "portal" -> "工作台门户页面（复杂多阶段/多弹窗/统计图表，保留原静态布局，严禁强制注入/修改原有 el-dialog）";
            default -> "独立详情/表单页（须 defineProps+recordId+getDetail）";
        };
    }

    /**
     * 判断当前页面是否为详情/表单页（含主从布局与独立详情页，不含经典列表页）
     */
    public boolean isDetailOrFormPage(SysLcPageSource source, String originalSource) {
        return isStandaloneDetailPage(source, originalSource)
                || isSplitMasterDetailPage(originalSource);
    }

    private boolean hasClassicListSignals(String source) {
        if (!hasListTable(source)) {
            return false;
        }
        if (usesFormDialog(source)) {
            return true;
        }
        boolean hasPagination = source.contains("pageNum") || source.contains("pagination")
                || source.contains("el-pagination");
        if (source.contains("queryParams") && hasPagination && GET_LIST.matcher(source).find()) {
            if (hasDataEntryForm(source) && !source.contains("handleFormSuccess")) {
                return false;
            }
            return true;
        }
        return source.contains("handleFormSuccess");
    }

    private boolean usesFormDialog(String source) {
        return source.contains("dynamic-renderer") || source.contains("formPagePath")
                || source.contains("openFormDialog") || source.contains("openDialog");
    }

    private boolean hasSplitLayoutMarker(String source) {
        return source.contains("left-tree-panel") || source.contains("right-content-panel")
                || source.contains("left-panel") || source.contains("right-panel")
                || source.contains("left-list-panel") || source.contains("right-form-panel")
                || source.contains("right-form");
    }

    private boolean hasSelectionDrivenForm(String source) {
        boolean hasSelection = source.contains("handleNodeClick") || source.contains("handleRowClick")
                || source.contains("handleTreeNodeClick") || source.contains("@node-click")
                || source.contains("@row-click") || source.contains("selectedRow")
                || source.contains("currentRow") || source.contains("selectedId");
        return hasSelection && source.contains("submitForm");
    }

    private boolean hasDataEntryForm(String source) {
        return source.contains("const form = reactive") || FORM_VMODEL.matcher(source).find();
    }

    private boolean hasListTable(String source) {
        return source.contains("data-lc-type=\"table\"")
                || Pattern.compile("<el-table\\b").matcher(source).find();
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
