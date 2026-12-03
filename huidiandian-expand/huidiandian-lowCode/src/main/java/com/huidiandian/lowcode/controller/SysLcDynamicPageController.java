package com.huidiandian.lowcode.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.PageRollbackDTO;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.utils.ServletUtils;
import jakarta.servlet.http.HttpServletRequest;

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

    @Autowired
    private ISysLcModelService modelService;

    /**
     * 获取路由注册信息，用于前端动态路由拦截 (支持可选 appKey)
     * 
     * @param appKey 应用标识 (可选)
     * @param route  路由路径
     * @return 注册信息
     */
    @Anonymous
    @GetMapping({ "/registry", "/{appKey}/registry" })
    public AjaxResult getRegistry(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestParam("route") String route,
            @RequestParam(value = "version", required = false) String version,
            @RequestParam(value = "_version", required = false) String _version) {

        // 兼容前端可能直接透传了地址栏上的 _version 参数的情况
        if (StringUtils.isNotEmpty(_version) && StringUtils.isEmpty(version)) {
            version = _version;
        }

        // 过滤掉路由中可能携带的查询参数（如 ?noLayout=1），防止由于参数导致数据库精确路由匹配失败
        if (StringUtils.isNotEmpty(route) && route.contains("?")) {
            route = route.split("\\?")[0];
        }

        SysLcPageRegistry registry = dynamicPageService.getPageRegistry(route);
        if (registry == null) {
            // 校验是否是子应用发送的请求。如果 AI 推荐的页面忘记添加多应用前缀，此处会再次自动补齐并重试查询
            String reqAppId = appKey;
            if (StringUtils.isBlank(reqAppId)) {
                HttpServletRequest request = ServletUtils.getRequest();
                if (request != null) {
                    reqAppId = request.getHeader("X-App-Id");
                    if (StringUtils.isEmpty(reqAppId)) {
                        reqAppId = request.getParameter("X-App-Id");
                    }
                    if (StringUtils.isEmpty(reqAppId)) {
                        reqAppId = request.getParameter("appId");
                    }
                    if (StringUtils.isEmpty(reqAppId)) {
                        String referer = request.getHeader("Referer");
                        if (StringUtils.isNotEmpty(referer)) {
                            int start = referer.indexOf("appId=");
                            if (start != -1) {
                                String sub = referer.substring(start + 6);
                                int end = sub.indexOf("&");
                                reqAppId = end == -1 ? sub : sub.substring(0, end);
                            } else if (referer.contains("/app/")) {
                                String[] segments = referer.split("/");
                                for (int i = 0; i < segments.length - 1; i++) {
                                    if ("app".equals(segments[i])) {
                                        reqAppId = segments[i + 1];
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (StringUtils.isBlank(reqAppId)) {
                reqAppId = DynamicDataSourceContextHolder.getDataSourceType();
            }

            if (StringUtils.isNotEmpty(reqAppId) && !"master".equals(reqAppId) && !"main".equals(reqAppId)) {
                // 如果是子应用发送的请求，且路由参数中缺少多应用前缀，则自动补全前缀再查询
                if (StringUtils.isNotEmpty(route) && !route.startsWith("/app/")) {
                    String correctedRoute = "/app/" + reqAppId + (route.startsWith("/") ? route : "/" + route);
                    registry = dynamicPageService.getPageRegistry(correctedRoute);
                }
            }
        }
        if (registry == null) {
            // 容错处理：支持从带 /main 或 /app/{appKey} 前缀的路由中剥离前缀再查询一次，防止由于旧版本发布测试版时未带前缀导致的注册查找失败
            String fallbackRoute = route;
            if (fallbackRoute.startsWith("/main/")) {
                fallbackRoute = fallbackRoute.substring(5);
            } else if (fallbackRoute.startsWith("/app/")) {
                // 剥离 /app/{appKey}，如 /app/abc/dynamic/... -> /dynamic/...
                String[] parts = fallbackRoute.split("/", 4);
                if (parts.length >= 4) {
                    fallbackRoute = "/" + parts[3];
                }
            }
            if (!fallbackRoute.equals(route)) {
                registry = dynamicPageService.getPageRegistry(fallbackRoute);
            }
        }
        if (registry == null) {
            return AjaxResult.error("未找到路由注册信息");
        }

        // 返回前端 remoteLoader 需要的结构
        Map<String, String> pageInfo = new HashMap<>(16);
        pageInfo.put("route", registry.getRoutePath());

        // 计算分类层级 (需与 Service 发布逻辑一致: appId/tableName)
        // 修复双斜杠问题：计算分类层级
        String appId = appKey;
        if (StringUtils.isBlank(appId)) {
            appId = DynamicDataSourceContextHolder.getDataSourceType();
        }
        String appBase = (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) ? appId : "main";
        String termPart = "mobile".equals(registry.getTerminalType()) ? "/mobile" : "";

        String subCat = "default";
        if (registry.getModelId() != null) {
            SysLcModelTable model = modelService.getModelTableById(registry.getModelId());
            if (model != null && StringUtils.isNotEmpty(model.getTableName())) {
                subCat = model.getTableName();
            }
        } else if (registry.getPageCategory() != null) {
            subCat = String.valueOf(registry.getPageCategory());
        }

        String category = appBase + termPart + "/" + subCat;
        String currentVersion = registry.getCurrentVersion();
        if (StringUtils.isNotEmpty(version)) {
            currentVersion = version;
        }

        List<SysLcPageVersion> versionsList = null;
        // 当既没有正式版本又没有传入指定版本参数时，自动尝试 fallback 到 test 版本
        if (StringUtils.isEmpty(currentVersion)) {
            versionsList = dynamicPageService.selectVersionList(registry.getPageCode(),
                    registry.getTerminalType(), registry.getModelId());
            if (versionsList != null) {
                for (SysLcPageVersion v : versionsList) {
                    if ("test".equals(v.getVersionNum())) {
                        currentVersion = "test";
                        break;
                    }
                }
            }
        }

        // 重要：将最终使用的版本号返回给前端，防止大屏组件内部误读为旧版本导致加载不匹配或报错
        pageInfo.put("currentVersion", currentVersion);

        // 返回页面标题以支持 TagsView 显示正确的标签名；
        // 同步下发 pageId/pageCode，供伴随式 AI 按 page_id 精准绑定（避免通用 list/form 串页）
        pageInfo.put("pageCode", registry.getPageCode());
        SysLcPageSource source = dynamicPageService.selectByPageCodeAndTerminal(
                registry.getPageCode(), registry.getTerminalType(), registry.getModelId());
        if (source != null) {
            if (source.getId() != null) {
                pageInfo.put("pageId", String.valueOf(source.getId()));
            }
            if (StringUtils.isNotEmpty(source.getPageName())) {
                pageInfo.put("title", source.getPageName());
            }
        }

        // 计算远程加载地址：优先版本表 module_path，找不到再回退旧拼接路径
        String remoteUrl = null;
        if (StringUtils.isNotEmpty(currentVersion)) {
            if (versionsList == null) {
                versionsList = dynamicPageService.selectVersionList(registry.getPageCode(),
                        registry.getTerminalType(), registry.getModelId());
            }
            if (versionsList != null) {
                for (SysLcPageVersion v : versionsList) {
                    if (currentVersion.equals(v.getVersionNum()) && StringUtils.isNotEmpty(v.getModulePath())) {
                        remoteUrl = v.getModulePath();
                        break;
                    }
                }
            }
        }
        if (StringUtils.isEmpty(remoteUrl)) {
            remoteUrl = "/modules/" + category + "/" + registry.getPageCode() + "/" + currentVersion
                    + "/remoteEntry.js";
        }
        if ("test".equals(currentVersion)) {
            remoteUrl += (remoteUrl.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
        }
        pageInfo.put("remoteUrl", remoteUrl);

        return AjaxResult.success(pageInfo);
    }

    /**
     * 保存页面源码 (支持可选 appKey)
     */
    @PostMapping({ "/source/save", "/{appKey}/source/save" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:add')")
    public AjaxResult saveSource(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestBody SysLcPageSource source) {
        dynamicPageService.saveSource(source);
        return AjaxResult.success(source);
    }

    /**
     * 标记/取消「子应用定制」页面：套件升级时该页面不被覆盖 (支持可选 appKey)
     */
    @PutMapping({ "/source/customized/{id}", "/{appKey}/source/customized/{id}" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:edit')")
    public AjaxResult markCustomized(@PathVariable(value = "appKey", required = false) String appKey,
            @PathVariable("id") Long id,
            @RequestParam(value = "value", required = false, defaultValue = "1") String value) {
        return toAjax(dynamicPageService.markCustomized(id, value));
    }

    /**
     * 查询页面源码列表 (支持可选 appKey)
     */    @GetMapping({ "/source/list", "/{appKey}/source/list" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:list')")
    public TableDataInfo listSource(@PathVariable(value = "appKey", required = false) String appKey,
            SysLcPageSource source) {
        startPage();
        List<SysLcPageSource> list = dynamicPageService.selectSourceList(source);
        return getDataTable(list);
    }

    /**
     * 获取详细信息 (支持可选 appKey)
     *
     * @param lite true 时不返回 vueSource，供工作台首屏使用
     */
    @GetMapping({ "/source/{id}", "/{appKey}/source/{id}" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult getInfo(@PathVariable(value = "appKey", required = false) String appKey, @PathVariable Long id,
            @RequestParam(value = "lite", required = false, defaultValue = "false") boolean lite) {
        if (lite) {
            return AjaxResult.success(dynamicPageService.selectSourceByIdLite(id));
        }
        return AjaxResult.success(dynamicPageService.selectSourceById(id));
    }

    @Anonymous
    @GetMapping({ "/customDetailPage", "/{appKey}/customDetailPage" })
    public AjaxResult getCustomDetailPage(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestParam("tableName") String tableName,
            @RequestParam(value = "terminalType", defaultValue = "pc") String terminalType) {
        if (StringUtils.isEmpty(tableName)) {
            return AjaxResult.error("模型不存在");
        }
        
        // 根据表名查询模型ID
        SysLcModelTable modelTableQuery = new SysLcModelTable();
        modelTableQuery.setTableName(tableName);
        List<SysLcModelTable> modelTables = modelService.selectModelTableListWithParam(modelTableQuery);
        if (modelTables == null || modelTables.isEmpty()) {
            return AjaxResult.success();
        }
        Long modelId = modelTables.get(0).getId();
        
        SysLcPageSource query = new SysLcPageSource();
        query.setModelId(modelId);
        query.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL);
        if (StringUtils.isNotEmpty(terminalType)) {
            query.setTerminalType(terminalType);
        }
        List<SysLcPageSource> list = dynamicPageService.selectSourceList(query);
        if (list != null && !list.isEmpty()) {
            SysLcPageSource source = list.get(0);
            
            // 查询或推导对应的路由注册信息，以获取其 routePath
            String termPart = "mobile".equals(source.getTerminalType()) ? "/mobile" : "";
            String subCat = StringUtils.isNotEmpty(source.getModelTableName()) ? source.getModelTableName() : "common";
            String defaultRoutePath = termPart + "/dynamic/" + subCat + "/" + source.getPageCode();
            
            SysLcPageRegistry registry = dynamicPageService.getPageRegistry(defaultRoutePath);
            
            String routePath = registry != null ? registry.getRoutePath() : defaultRoutePath;
            return AjaxResult.success("操作成功", routePath);
        }
        return AjaxResult.success();
    }


    /**
     * 编译并发布新版本 (支持可选 appKey)
     */
    @PostMapping({ "/publish", "/{appKey}/publish" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:publish')")
    public AjaxResult publish(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestBody PagePublishDTO publishDTO) {
        try {
            boolean isAsync = dynamicPageService.publishVersion(publishDTO);
            if (isAsync) {
                return AjaxResult.success("已提交发布任务，编译完成后将通过系统消息通知您", publishDTO.getVersionNum());
            }
            return AjaxResult.success("发布成功", publishDTO.getVersionNum());
        } catch (Exception e) {
            return AjaxResult.error("发布失败: " + e.getMessage());
        }
    }

    /**
     * 版本回滚/切换 (支持可选 appKey)
     */
    @PostMapping({ "/rollback", "/{appKey}/rollback" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:rollback')")
    public AjaxResult rollback(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestBody PageRollbackDTO rollbackDTO) {
        try {
            dynamicPageService.rollbackVersion(rollbackDTO);
            return AjaxResult.success();
        } catch (Exception e) {
            return AjaxResult.error("回滚失败: " + e.getMessage());
        }
    }

    /**
     * 获取版本列表 (支持可选 appKey)
     */
    @GetMapping({ "/listVersions", "/{appKey}/listVersions" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public TableDataInfo listVersions(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestParam String pageCode, @RequestParam String terminalType,
            @RequestParam(required = false) Long modelId) {
        startPage();
        List<SysLcPageVersion> list = dynamicPageService.selectVersionList(pageCode, terminalType, modelId);
        return getDataTable(list);
    }

    /**
     * 获取建议的下一个版本号 (支持可选 appKey)
     */
    @GetMapping({ "/getNextVersion", "/{appKey}/getNextVersion" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:query')")
    public AjaxResult getNextVersion(@PathVariable(value = "appKey", required = false) String appKey,
            @RequestParam String pageCode, @RequestParam String terminalType,
            @RequestParam(required = false) Long modelId) {
        return AjaxResult.success("操作成功", dynamicPageService.getNextVersion(pageCode, terminalType, modelId));
    }

    /**
     * 删除页面源码 (支持可选 appKey)
     */
    @DeleteMapping({ "/source/remove/{ids}", "/{appKey}/source/remove/{ids}" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:remove')")
    public AjaxResult removeSource(@PathVariable(value = "appKey", required = false) String appKey,
            @PathVariable Long[] ids,
            @RequestParam(value = "isPhysical", required = false, defaultValue = "false") Boolean isPhysical) {
        for (Long id : ids) {
            dynamicPageService.removeSourceById(id, isPhysical);
        }
        return AjaxResult.success();
    }

    /**
     * 根据编码彻底删除页面 (支持可选 appKey)
     */
    @DeleteMapping({ "/source/removeByCode/{pageCode}", "/{appKey}/source/removeByCode/{pageCode}" })
    @PreAuthorize("@ss.hasPermi('lowcode:dynamicPage:remove')")
    public AjaxResult removeSourceByCode(@PathVariable(value = "appKey", required = false) String appKey,
            @PathVariable String pageCode,
            @RequestParam(value = "isPhysical", required = false, defaultValue = "false") Boolean isPhysical) {
        dynamicPageService.removeSourceByPageCode(pageCode, isPhysical);
        return AjaxResult.success();
    }

}
