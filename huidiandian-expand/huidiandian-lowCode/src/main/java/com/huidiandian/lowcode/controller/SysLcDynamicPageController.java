package com.huidiandian.lowcode.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 动态Vue页面控制器
 */
@RestController
@RequestMapping("/api/lowcode/page")
public class SysLcDynamicPageController extends BaseController {

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    /**
     * 获取路由注册信息，用于前端动态路由拦截拦截
     */
    @GetMapping("/registry")
    public AjaxResult getRegistry(@RequestParam("route") String route) {
        SysLcPageRegistry registry = dynamicPageService.getPageRegistry(route);
        if (registry == null) {
            return AjaxResult.error("Route not found");
        }

        // Return structured data for Frontend remoteLoader
        Map<String, String> pageInfo = new HashMap<>();
        pageInfo.put("route", registry.getRoutePath());
        // Calculate the remoteUrl based on current logic (could add gray publish
        // strategies here)
        pageInfo.put("remoteUrl",
                "/modules/" + registry.getPageCode() + "/" + registry.getCurrentVersion() + "/remoteEntry.js");

        return AjaxResult.success(pageInfo);
    }

    @PostMapping("/source/save")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:add')")
    public AjaxResult saveSource(@RequestBody SysLcPageSource source) {
        dynamicPageService.saveSource(source);
        return AjaxResult.success();
    }

    @GetMapping("/source/list")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:list')")
    public TableDataInfo listSource(SysLcPageSource source) {
        startPage();
        List<SysLcPageSource> list = dynamicPageService.selectSourceList(source);
        return getDataTable(list);
    }

    /**
     * 获取详细信息
     */
    @GetMapping("/source/{id}")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(dynamicPageService.selectSourceById(id));
    }

    @PostMapping("/publish")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:publish')")
    public AjaxResult publish(@RequestBody Map<String, String> params) {
        String pageCode = params.get("pageCode");
        String versionNum = params.get("versionNum");
        String routePath = params.get("routePath");
        try {
            dynamicPageService.publishVersion(pageCode, versionNum, routePath);
            return AjaxResult.success();
        } catch (Exception e) {
            return AjaxResult.error("Publish failed: " + e.getMessage());
        }
    }

    @PostMapping("/rollback")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:rollback')")
    public AjaxResult rollback(@RequestBody Map<String, String> params) {
        String pageCode = params.get("pageCode");
        String versionNum = params.get("versionNum");
        try {
            dynamicPageService.rollbackVersion(pageCode, versionNum);
            return AjaxResult.success();
        } catch (Exception e) {
            return AjaxResult.error("Rollback failed: " + e.getMessage());
        }
    }

    @GetMapping("/versions")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public TableDataInfo listVersions(@RequestParam("pageCode") String pageCode) {
        startPage();
        List<SysLcPageVersion> list = dynamicPageService.selectVersionList(pageCode);
        return getDataTable(list);
    }

    @GetMapping("/next-version")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult getNextVersion(@RequestParam("pageCode") String pageCode) {
        String nextVersion = dynamicPageService.getNextVersion(pageCode);
        return AjaxResult.success("操作成功", nextVersion);
    }

    @DeleteMapping("/source/remove/{ids}")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:remove')")
    public AjaxResult removeSource(@PathVariable Long[] ids) {
        for (Long id : ids) {
            dynamicPageService.removeSourceById(id);
        }
        return AjaxResult.success();
    }

    @DeleteMapping("/source/removeByCode/{pageCode}")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:remove')")
    public AjaxResult removeSourceByCode(@PathVariable String pageCode) {
        dynamicPageService.removeSourceByPageCode(pageCode);
        return AjaxResult.success();
    }
}
