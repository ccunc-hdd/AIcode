package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 解析页面绑定的模型作用域：单模型页 vs 工作门户类（仅绑定 pageCategory、modelId 为空）。
 * <p>
 * 与 {@link com.huidiandian.ai.util.PromptVarsUtil#replaceAll} 中 nodeId 解析顺序保持一致：
 * 有 moduleId 时取模型 {@code categoryId}，否则使用 {@code pageCategory}。
 */
@Component
public class LowcodeModelScopeHelper {

    @Autowired
    private ISysLcModelService modelService;

    public Long resolveModuleTableId(SysLcPageSource source, AgentConvertReqVo vo) {
        if (source != null && source.getModelId() != null) {
            return source.getModelId();
        }
        if (vo != null && StringUtils.isNotEmpty(vo.getModelId())) {
            return Long.valueOf(vo.getModelId());
        }
        return null;
    }

    public Long resolvePageCategoryId(SysLcPageSource source, AgentConvertReqVo vo) {
        if (source != null && source.getPageCategory() != null) {
            return source.getPageCategory();
        }
        if (vo != null && StringUtils.isNotEmpty(vo.getPageCategory())) {
            return Long.valueOf(vo.getPageCategory());
        }
        return null;
    }

    /**
     * 附录 B / 白名单 / 表注册共用的有效分类 ID。
     */
    public Long resolveEffectiveCategoryId(SysLcPageSource source, AgentConvertReqVo vo) {
        Long moduleTableId = resolveModuleTableId(source, vo);
        if (moduleTableId != null && modelService != null) {
            SysLcModelTable table = modelService.getModelTableById(moduleTableId);
            if (table != null && table.getCategoryId() != null) {
                return table.getCategoryId();
            }
        }
        return resolvePageCategoryId(source, vo);
    }

    /**
     * 工作门户类页面：仅绑定子系统/分类（pageCategory），不绑定单一 modelId。
     */
    public boolean isCategoryPortalPage(SysLcPageSource source, AgentConvertReqVo vo) {
        return resolveModuleTableId(source, vo) == null && resolvePageCategoryId(source, vo) != null;
    }

    /**
     * 加载当前页面作用域内的模型表：单模型页 → 该模型；门户页 → 分类下全部模型。
     */
    public List<SysLcModelTable> loadScopedModelTables(SysLcPageSource source, AgentConvertReqVo vo) {
        if (modelService == null) {
            return List.of();
        }
        Long categoryId = resolveEffectiveCategoryId(source, vo);
        if (categoryId != null) {
            List<SysLcModelTable> scoped = loadModelTablesByCategoryId(categoryId);
            if (!scoped.isEmpty()) {
                return scoped;
            }
            if (isCategoryPortalPage(source, vo)) {
                return List.of();
            }
        }
        Long moduleTableId = resolveModuleTableId(source, vo);
        if (moduleTableId != null) {
            SysLcModelTable table = modelService.getModelTableById(moduleTableId);
            return table != null ? List.of(table) : List.of();
        }
        List<SysLcModelTable> all = modelService.selectModelTableListWithParam(new SysLcModelTable());
        return all != null ? all : List.of();
    }

    public List<SysLcModelTable> loadModelTablesByCategoryId(Long categoryId) {
        if (categoryId == null || modelService == null) {
            return List.of();
        }
        SysLcModelTable query = new SysLcModelTable();
        query.setCategoryId(categoryId);
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        return tables != null ? tables : List.of();
    }
}
