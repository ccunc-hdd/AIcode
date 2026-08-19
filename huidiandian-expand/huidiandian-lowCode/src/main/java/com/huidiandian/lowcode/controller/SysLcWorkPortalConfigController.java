package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;
import com.huidiandian.lowcode.service.ISysLcWorkPortalConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 通用工作门户配置Controller
 */
@RestController
@RequestMapping("/lowcode/workPortal")
public class SysLcWorkPortalConfigController extends BaseController {

    @Autowired
    private ISysLcWorkPortalConfigService workPortalConfigService;

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcWorkPortalConfig query) {
        startPage();
        List<SysLcWorkPortalConfig> list = workPortalConfigService.selectList(query);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(workPortalConfigService.selectById(id));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:add')")
    @Log(title = "通用工作门户配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody WorkPortalConfigDTO dto) {
        return toAjax(workPortalConfigService.save(dto));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:edit')")
    @Log(title = "通用工作门户配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody WorkPortalConfigDTO dto) {
        return toAjax(workPortalConfigService.save(dto));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:remove')")
    @Log(title = "通用工作门户配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(workPortalConfigService.deleteByIds(ids));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:generate')")
    @Log(title = "通用工作门户页面生成", businessType = BusinessType.OTHER)
    @PostMapping("/generate/{id}")
    public AjaxResult generate(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) throws Exception {
        String vueSource = body != null ? body.get("vueSource") : null;
        Long pageId = workPortalConfigService.generatePortalPage(id, vueSource);
        return AjaxResult.success("页面生成并发布成功", pageId);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:query')")
    @GetMapping("/configJson/{id}")
    public AjaxResult getConfigJson(@PathVariable Long id) {
        return AjaxResult.success(workPortalConfigService.buildConfigJson(id));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:query')")
    @GetMapping("/models")
    public AjaxResult listModels(@RequestParam(required = false) Long categoryId) {
        return AjaxResult.success(workPortalConfigService.listModelsByCategory(categoryId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:query')")
    @GetMapping("/subModels")
    public AjaxResult listSubModels(@RequestParam Long mainModelId) {
        return AjaxResult.success(workPortalConfigService.listSubModels(mainModelId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:query')")
    @GetMapping("/pages")
    public AjaxResult listPages(@RequestParam(required = false) Long categoryId,
                                @RequestParam(required = false) Long mainModelId,
                                @RequestParam(required = false) String type) {
        return AjaxResult.success(workPortalConfigService.listPages(categoryId, mainModelId, type));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workPortal:query')")
    @GetMapping("/selectFields")
    public AjaxResult listSelectFields(@RequestParam Long modelId) {
        return AjaxResult.success(workPortalConfigService.listSelectFields(modelId));
    }
}
