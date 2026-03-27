package com.huidiandian.lowcode.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.PageRollbackDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.common.annotation.Anonymous;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 动态Vue页面控制器
 * 
 * @author huidiandian
 * @date 2026-03-17
 */
@RestController
@RequestMapping("/api/lowcode/page")
public class SysLcDynamicPageController extends BaseController {

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    /**
     * 获取路由注册信息，用于前端动态路由拦截
     * 
     * @param route 路由路径
     * @return 注册信息
     */
    @Anonymous
    @GetMapping("/registry")
    public AjaxResult getRegistry(@RequestParam("route") String route) {
        SysLcPageRegistry registry = dynamicPageService.getPageRegistry(route);
        if (registry == null) {
            return AjaxResult.error("未找到路由注册信息");
        }

        // 返回前端 remoteLoader 需要的结构
        Map<String, String> pageInfo = new HashMap<>(16);
        pageInfo.put("route", registry.getRoutePath());
        
        // 解析分类目录 (tableName)
        String routePath = registry.getRoutePath();
        String category = "default";
        if (routePath != null) {
            String[] parts = routePath.startsWith("/") ? routePath.substring(1).split("/") : routePath.split("/");
            if (parts.length >= 2) {
                category = parts[1];
            }
        }

        // 计算远程加载地址 (包含分类层级)
        pageInfo.put("remoteUrl",
                "/modules/" + category + "/" + registry.getPageCode() + "/" + registry.getCurrentVersion() + "/remoteEntry.js");

        return AjaxResult.success(pageInfo);
    }

    /**
     * 保存页面源码
     * 
     * @param source 页面源码信息
     * @return 结果
     */
    @PostMapping("/source/save")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:add')")
    public AjaxResult saveSource(@RequestBody SysLcPageSource source) {
        dynamicPageService.saveSource(source);
        return AjaxResult.success(source);
    }

    /**
     * 查询页面源码列表
     * 
     * @param source 查询条件
     * @return 列表数据
     */
    @GetMapping("/source/list")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:list')")
    public TableDataInfo listSource(SysLcPageSource source) {
        startPage();
        List<SysLcPageSource> list = dynamicPageService.selectSourceList(source);
        return getDataTable(list);
    }

    /**
     * 获取详细信息
     * 
     * @param id 主键ID
     * @return 详情数据
     */
    @GetMapping("/source/{id}")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(dynamicPageService.selectSourceById(id));
    }

    /**
     * 编译并发布新版本
     * 
     * @param publishDTO 发布信息
     * @return 结果
     */
    @PostMapping("/publish")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:publish')")
    public AjaxResult publish(@RequestBody PagePublishDTO publishDTO) {
        try {
            dynamicPageService.publishVersion(
                publishDTO.getPageCode(), 
                publishDTO.getVersionNum(), 
                publishDTO.getRoutePath(), 
                publishDTO.getTerminalType(),
                publishDTO.getModelId()
            );
            return AjaxResult.success();
        } catch (Exception e) {
            return AjaxResult.error("发布失败: " + e.getMessage());
        }
    }

    /**
     * 版本回滚/切换
     * 
     * @param rollbackDTO 回滚信息
     * @return 结果
     */
    @PostMapping("/rollback")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:rollback')")
    public AjaxResult rollback(@RequestBody PageRollbackDTO rollbackDTO) {
        try {
            dynamicPageService.rollbackVersion(
                rollbackDTO.getPageCode(), 
                rollbackDTO.getVersionNum(), 
                rollbackDTO.getTerminalType(),
                rollbackDTO.getModelId()
            );
            return AjaxResult.success();
        } catch (Exception e) {
            return AjaxResult.error("回滚失败: " + e.getMessage());
        }
    }

    /**
     * 获取版本列表
     * 
     * @param pageCode 页面编码
     * @param terminalType 终端类型
     * @return 版本记录列表
     */
    @GetMapping("/listVersions")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult listVersions(@RequestParam String pageCode, @RequestParam String terminalType, @RequestParam(required = false) Long modelId) {
        return AjaxResult.success(dynamicPageService.selectVersionList(pageCode, terminalType, modelId));
    }

    /**
     * 获取建议的下一个版本号
     * 
     * @param pageCode 页面编码
     * @param terminalType 终端类型
     * @return 建议的版本号
     */
    @GetMapping("/getNextVersion")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult getNextVersion(@RequestParam String pageCode, @RequestParam String terminalType, @RequestParam(required = false) Long modelId) {
        return AjaxResult.success("操作成功", dynamicPageService.getNextVersion(pageCode, terminalType, modelId));
    }

    /**
     * 删除页面源码（物理删除）
     * 
     * @param ids ID集合
     * @return 结果
     */
    @DeleteMapping("/source/remove/{ids}")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:remove')")
    public AjaxResult removeSource(@PathVariable Long[] ids) {
        for (Long id : ids) {
            dynamicPageService.removeSourceById(id);
        }
        return AjaxResult.success();
    }

    /**
     * 根据编码彻底删除页面（级联删除多端版本）
     * 
     * @param pageCode 页面编码
     * @return 结果
     */
    @DeleteMapping("/source/removeByCode/{pageCode}")
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:remove')")
    public AjaxResult removeSourceByCode(@PathVariable String pageCode) {
        dynamicPageService.removeSourceByPageCode(pageCode);
        return AjaxResult.success();
    }
}
