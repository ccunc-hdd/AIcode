package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysLcResourceAllocConfig;
import com.huidiandian.lowcode.service.ISysLcResourceAllocConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 资源分配工作台配置Controller
 */
@RestController
@RequestMapping("/lowcode/resourceAlloc")
public class SysLcResourceAllocConfigController extends BaseController {

    @Autowired
    private ISysLcResourceAllocConfigService resourceAllocConfigService;

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcResourceAllocConfig query) {
        startPage();
        List<SysLcResourceAllocConfig> list = resourceAllocConfigService.selectList(query);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(resourceAllocConfigService.selectById(id));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:add')")
    @Log(title = "资源分配工作台配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysLcResourceAllocConfig config) {
        return toAjax(resourceAllocConfigService.save(config));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:edit')")
    @Log(title = "资源分配工作台配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysLcResourceAllocConfig config) {
        return toAjax(resourceAllocConfigService.save(config));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:remove')")
    @Log(title = "资源分配工作台配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(resourceAllocConfigService.deleteByIds(ids));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:generate')")
    @Log(title = "资源分配工作台-分配表生成", businessType = BusinessType.OTHER)
    @PostMapping("/buildTables/{id}")
    public AjaxResult buildTables(@PathVariable Long id) {
        Map<String, String> tables = resourceAllocConfigService.buildAllocTables(id);
        return AjaxResult.success("分配表创建成功", tables);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:generate')")
    @GetMapping("/pageConfigJson/{id}")
    public AjaxResult getPageConfigJson(@PathVariable Long id) {
        return AjaxResult.success(resourceAllocConfigService.buildPageConfigJson(id));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:generate')")
    @Log(title = "资源分配工作台-页面生成", businessType = BusinessType.OTHER)
    @PostMapping("/generatePage/{id}")
    public AjaxResult generatePage(@PathVariable Long id, @RequestBody Map<String, String> body) throws Exception {
        String type = body == null ? null : body.get("type");
        String vueSource = body == null ? null : body.get("vueSource");
        String terminalType = body == null ? null : body.get("terminalType");
        boolean mobile = "mobile".equals(terminalType);
        if ("mylist".equals(type)) {
            Long pageId = resourceAllocConfigService.generateMyListPage(id, vueSource, terminalType);
            return AjaxResult.success(mobile ? "我的资源列表页（手机版）生成成功" : "我的资源列表页生成成功", pageId);
        }
        Long pageId = resourceAllocConfigService.generateWorkbenchPage(id, vueSource, terminalType);
        return AjaxResult.success(mobile ? "分配工作台页面（手机版）生成成功" : "分配工作台页面生成成功", pageId);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:resourceAlloc:generate')")
    @Log(title = "资源分配工作台-资源使用页面生成", businessType = BusinessType.OTHER)
    @PostMapping("/generateUsagePages/{id}")
    public AjaxResult generateUsagePages(@PathVariable Long id, @RequestBody Map<String, String> body) throws Exception {
        String overviewVueSource = body == null ? null : body.get("overviewVueSource");
        String workbenchVueSource = body == null ? null : body.get("workbenchVueSource");
        String terminalType = body == null ? null : body.get("terminalType");
        boolean mobile = "mobile".equals(terminalType);
        Map<String, Long> pages = resourceAllocConfigService.generateUsagePages(id, overviewVueSource, workbenchVueSource,
                terminalType);
        return AjaxResult.success(mobile ? "资源使用页面（手机版）生成成功" : "资源使用页面生成成功", pages);
    }
}
