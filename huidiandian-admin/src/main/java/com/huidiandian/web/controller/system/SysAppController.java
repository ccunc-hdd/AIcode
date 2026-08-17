package com.huidiandian.web.controller.system;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.domain.dto.SysAppCopyRequest;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.annotation.Anonymous;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/system/app")
public class SysAppController extends BaseController {
    @Autowired
    private ISysAppService sysAppService;

    @PreAuthorize("@ss.hasPermi('system:app:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysApp sysApp) {
        startPage();
        if (!SecurityUtils.isAdmin(SecurityUtils.getUserId())) {
            sysApp.setOwnerId(SecurityUtils.getUserId());
        }
        List<SysApp> list = sysAppService.selectSysAppList(sysApp);
        return getDataTable(list);
    }

    /**
     * 获取应用列表 (用于登录页下拉选择)
     */
    @Anonymous
    @GetMapping("/active/list")
    public AjaxResult activeList() {
        List<SysApp> list = sysAppService.selectActiveAppList();
        // 只暴露必要信息
        return success(list.stream().map(app -> {
            SysApp basic = new SysApp();
            basic.setAppId(app.getAppId());
            basic.setAppName(app.getAppName());
            basic.setAppKey(app.getAppKey());
            return basic;
        }).collect(Collectors.toList()));
    }

    @PreAuthorize("@ss.hasPermi('system:app:query')")
    @GetMapping(value = "/{appId}")
    public AjaxResult getInfo(@PathVariable("appId") Long appId) {
        return success(sysAppService.selectSysAppByAppId(appId));
    }

    @PreAuthorize("@ss.hasPermi('system:app:add')")
    @Log(title = "微应用管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysApp sysApp) throws Exception {
        return toAjax(sysAppService.insertSysApp(sysApp));
    }

    @PreAuthorize("@ss.hasPermi('system:app:add')")
    @Log(title = "微应用管理", businessType = BusinessType.INSERT)
    @PostMapping("/copy/{appId}")
    public AjaxResult copy(
            @PathVariable("appId") Long appId,
            @Valid @RequestBody SysAppCopyRequest request) {
        return toAjax(sysAppService.copySysApp(appId, request.getAppName()));
    }

    @PreAuthorize("@ss.hasPermi('system:app:edit')")
    @Log(title = "微应用管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysApp sysApp) {
        return toAjax(sysAppService.updateSysApp(sysApp));
    }

    @PreAuthorize("@ss.hasPermi('system:app:remove')")
    @Log(title = "微应用管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{appIds}")
    public AjaxResult remove(@PathVariable Long[] appIds) {
        return toAjax(sysAppService.deleteSysAppByAppIds(appIds));
    }
}
