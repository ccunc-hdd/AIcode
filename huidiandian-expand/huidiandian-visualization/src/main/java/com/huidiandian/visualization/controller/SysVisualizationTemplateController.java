package com.huidiandian.visualization.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.dto.VisualizationTemplateQueryDTO;
import com.huidiandian.visualization.domain.dto.VisualizationTemplateSaveDTO;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import com.huidiandian.visualization.domain.vo.VisualizationTemplateVO;
import com.huidiandian.visualization.service.ISysVisualizationTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 可视化页面设计器-模板管理控制器
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Tag(name = "可视化页面设计器-模板接口")
@RestController
@RequestMapping({"/api/visualization/template", "/visualization"})
public class SysVisualizationTemplateController extends BaseController {

    private final ISysVisualizationTemplateService visualizationTemplateService;
    private final IModelMetadataAdapter modelMetadataAdapter;

    public SysVisualizationTemplateController(ISysVisualizationTemplateService visualizationTemplateService,
                                              IModelMetadataAdapter modelMetadataAdapter) {
        this.visualizationTemplateService = visualizationTemplateService;
        this.modelMetadataAdapter = modelMetadataAdapter;
    }

    /**
     * 分页查询可视化模板列表
     */
    @Operation(summary = "分页查询模板列表")
    @GetMapping("/list")
    public TableDataInfo list(VisualizationTemplateQueryDTO queryDTO) {
        startPage();
        List<VisualizationTemplateVO> list = visualizationTemplateService.selectList(queryDTO);
        return getDataTable(list);
    }

    /**
     * 根据ID获取模板详细配置
     */
    @Operation(summary = "获取模板详情")
    @GetMapping("/info/{id}")
    public AjaxResult info(@PathVariable("id") String id) {
        VisualizationTemplateVO vo = visualizationTemplateService.getDetailById(id);
        AjaxResult result = AjaxResult.success();
        result.put("template", vo);
        result.put("data", vo);
        return result;
    }

    /**
     * 保存可视化设计模板
     */
    @Operation(summary = "保存设计模板")
    @PostMapping("/save")
    public AjaxResult save(@Validated @RequestBody VisualizationTemplateSaveDTO saveDTO) {
        String id = visualizationTemplateService.saveOrUpdateTemplate(saveDTO);
        return AjaxResult.success("保存成功", id);
    }

    /**
     * 更新可视化设计模板
     */
    @Operation(summary = "更新设计模板")
    @PutMapping("/update")
    public AjaxResult update(@Validated @RequestBody VisualizationTemplateSaveDTO saveDTO) {
        visualizationTemplateService.saveOrUpdateTemplate(saveDTO);
        return AjaxResult.success("更新成功");
    }

    /**
     * 批量或单条删除模板
     */
    @Operation(summary = "删除模板")
    @DeleteMapping({"/delete/{ids}", "/{ids}"})
    public AjaxResult delete(@PathVariable("ids") String ids) {
        visualizationTemplateService.deleteByIds(Arrays.asList(ids.split(",")));
        return AjaxResult.success("删除成功");
    }

    /**
     * 模板生成与代码编译（同步生成/更新系统访问菜单）
     */
    @Operation(summary = "编译生成页面代码并同步生成菜单")
    @PostMapping("/generator")
    public AjaxResult generator(@RequestBody VisualizationTemplateSaveDTO saveDTO) {
        String id = visualizationTemplateService.saveOrUpdateTemplate(saveDTO);
        com.huidiandian.visualization.domain.vo.VisualizationMenuSyncResultVO syncResult = visualizationTemplateService.compilePageAndSyncMenu(id);
        String sfcCode = syncResult != null ? syncResult.getSfcCode() : "";
        AjaxResult result = AjaxResult.success("编译成功，已同步生成系统访问菜单");
        result.put("id", id);
        result.put("pageName", saveDTO.getPageName());
        result.put("sfcCode", sfcCode);
        result.put("data", sfcCode);
        if (syncResult != null) {
            result.put("menuId", syncResult.getMenuId());
            result.put("menuName", syncResult.getMenuName());
            result.put("routePath", syncResult.getRoutePath());
            result.put("version", syncResult.getCurrentVersion());
            result.put("isNewMenu", syncResult.isNew());
        }
        return result;
    }

    /**
     * 根据模板ID在线编译生成页面代码（同步生成/更新系统访问菜单）
     */
    @Operation(summary = "根据模板ID在线编译生成代码并同步生成菜单")
    @PostMapping("/compile/{id}")
    public AjaxResult compileById(@PathVariable("id") String id) {
        com.huidiandian.visualization.domain.vo.VisualizationMenuSyncResultVO syncResult = visualizationTemplateService.compilePageAndSyncMenu(id);
        String sfcCode = syncResult != null ? syncResult.getSfcCode() : "";
        VisualizationTemplateVO vo = visualizationTemplateService.getDetailById(id);
        AjaxResult result = AjaxResult.success("在线编译成功，已同步生成系统访问菜单");
        result.put("id", id);
        result.put("pageName", vo != null ? vo.getPageName() : null);
        result.put("name", vo != null ? vo.getName() : null);
        result.put("moduleId", vo != null ? vo.getModuleId() : null);
        result.put("sfcCode", sfcCode);
        result.put("data", sfcCode);
        if (syncResult != null) {
            result.put("menuId", syncResult.getMenuId());
            result.put("menuName", syncResult.getMenuName());
            result.put("routePath", syncResult.getRoutePath());
            result.put("version", syncResult.getCurrentVersion());
            result.put("isNewMenu", syncResult.isNew());
        }
        return result;
    }

    /**
     * 查询指定模板的历史发布版本列表
     */
    @Operation(summary = "查询模板历史发布版本列表")
    @GetMapping("/versions/{id}")
    public AjaxResult getVersions(@PathVariable("id") String id) {
        List<Map<String, Object>> list = visualizationTemplateService.getVersionList(id);
        return AjaxResult.success(list);
    }

    /**
     * 回滚指定模板到某个历史发布版本
     */
    @Operation(summary = "回退模板至历史发布版本")
    @PostMapping("/rollback")
    public AjaxResult rollbackVersion(@RequestBody Map<String, String> params) {
        String id = params.get("id");
        String versionNum = params.get("versionNum");
        visualizationTemplateService.rollbackVersion(id, versionNum);
        return AjaxResult.success("回滚成功，已恢复到版本 " + versionNum);
    }

    /**
     * 查询关联物理模块的所有可用字段列表（供左侧面板拖拽使用）
     */
    @Operation(summary = "查询模块物理字段")
    @GetMapping("/columns")
    public AjaxResult columns(@RequestParam(value = "moduleId", required = false) String moduleId,
                              @RequestParam(value = "tableName", required = false) String tableName) {
        List<ModelFieldVO> columns = modelMetadataAdapter.listColumns(moduleId, tableName);
        return AjaxResult.success(columns);
    }
}
