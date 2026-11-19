package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcSite;
import com.huidiandian.lowcode.service.ISysLcSiteService;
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
 * 站点管理Controller
 */
@RestController
@RequestMapping("/lowcode/site")
public class SysLcSiteController extends BaseController {

    @Autowired
    private ISysLcSiteService siteService;

    /**
     * 查询站点列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcSite query) {
        startPage();
        List<SysLcSite> list = siteService.selectSysLcSiteList(query);
        return getDataTable(list);
    }

    /**
     * 站点可选模块：业务表含 unit_id 字段的模型
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:list')")
    @GetMapping("/modelOptions")
    public AjaxResult modelOptions() {
        return AjaxResult.success(siteService.selectSiteModelOptions());
    }

    /**
     * 查询站点详情
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(siteService.selectSysLcSiteById(id));
    }

    /**
     * 新增站点
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:add')")
    @Log(title = "站点管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysLcSite site) {
        return toAjax(siteService.insertSysLcSite(site));
    }

    /**
     * 修改站点
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:edit')")
    @Log(title = "站点管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysLcSite site) {
        return toAjax(siteService.updateSysLcSite(site));
    }

    /**
     * 批量删除站点
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:remove')")
    @Log(title = "站点管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(siteService.deleteSysLcSiteByIds(ids));
    }

    /**
     * 一键生成站点页面与数据服务
     */
    @PreAuthorize("@ss.hasPermi('lowcode:site:generate')")
    @Log(title = "站点管理-一键生成", businessType = BusinessType.OTHER)
    @PostMapping("/generate/{id}")
    public AjaxResult generate(@PathVariable Long id) throws Exception {
        Map<String, Object> result = siteService.generateSite(id);
        return AjaxResult.success("站点生成成功", result);
    }
}
