package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;
import com.huidiandian.lowcode.dto.WorkbenchConfigDTO;
import com.huidiandian.lowcode.service.ISysLcWorkbenchConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 通用工作台配置Controller
 */
@RestController
@RequestMapping("/lowcode/workbench")
public class SysLcWorkbenchConfigController extends BaseController {

    @Autowired
    private ISysLcWorkbenchConfigService workbenchConfigService;

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcWorkbenchConfig query) {
        startPage();
        List<SysLcWorkbenchConfig> list = workbenchConfigService.selectList(query);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(workbenchConfigService.selectById(id));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:add')")
    @Log(title = "通用工作台配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody WorkbenchConfigDTO dto) {
        return toAjax(workbenchConfigService.save(dto));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:edit')")
    @Log(title = "通用工作台配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody WorkbenchConfigDTO dto) {
        return toAjax(workbenchConfigService.save(dto));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:remove')")
    @Log(title = "通用工作台配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(workbenchConfigService.deleteByIds(ids));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:generate')")
    @Log(title = "通用工作台页面生成", businessType = BusinessType.OTHER)
    @PostMapping("/generate/{id}")
    public AjaxResult generate(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) throws Exception {
        String vueSource = body != null ? body.get("vueSource") : null;
        String terminalType = body != null ? body.get("terminalType") : null;
        Long pageId = workbenchConfigService.generateWorkbench(id, vueSource, terminalType);
        boolean mobile = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType);
        return AjaxResult.success(mobile ? "手机版工作台页面生成并发布成功" : "工作台页面生成并发布成功", pageId);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:query')")
    @GetMapping("/relatedModels")
    public AjaxResult listRelatedModels(@RequestParam Long modelId) {
        return AjaxResult.success(workbenchConfigService.listRelatedListModels(modelId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:workbench:query')")
    @GetMapping("/configJson/{id}")
    public AjaxResult getConfigJson(@PathVariable Long id) {
        return AjaxResult.success(workbenchConfigService.buildConfigJson(id));
    }
}
