package com.huidiandian.web.controller.system;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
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
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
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
import com.huidiandian.common.utils.StringUtils;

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
     * 查询全部应用列表（不做当前用户所有者过滤）
     */
    @PreAuthorize("@ss.hasPermi('system:app:all')")
    @GetMapping("/list/all")
    public TableDataInfo listAll(SysApp sysApp) {
        startPage();
        List<SysApp> list = sysAppService.selectSysAppListAll(sysApp);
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

    /**
     * 获取应用开发（DeepSeek Harness 工作台）跳转地址
     */
    @PreAuthorize("@ss.hasPermi('system:app:enter')")
    @GetMapping(value = "/{appId}/dev-url")
    public AjaxResult devUrl(@PathVariable("appId") Long appId, HttpServletRequest request) {
        // backUrl 必须是浏览器里的前端 Origin（如 Vite :80），不能用后端 :8080：
        // 开发代理 changeOrigin 后 getServerPort() 会变成 API 端口，打开角色页会打到 JSON 401。
        String platformBaseUrl = resolveFrontendBaseUrl(request);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("url", sysAppService.buildAppDevUrl(appId, platformBaseUrl));
        return ajax;
    }

    /**
     * 解析操作者浏览器侧的前端根地址（scheme://host[:port]）。
     * 优先 Referer / Origin；都没有时才回退到本机请求的 serverName/port。
     */
    private static String resolveFrontendBaseUrl(HttpServletRequest request) {
        String fromReferer = originOf(request.getHeader("Referer"));
        if (StringUtils.isNotEmpty(fromReferer)) {
            return fromReferer;
        }
        String fromOrigin = originOf(request.getHeader("Origin"));
        if (StringUtils.isNotEmpty(fromOrigin)) {
            return fromOrigin;
        }
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return defaultPort ? scheme + "://" + host : scheme + "://" + host + ":" + port;
    }

    /** 从绝对 URL 取出 origin；非法或非 http(s) 返回空串。 */
    private static String originOf(String absoluteUrl) {
        if (StringUtils.isEmpty(absoluteUrl)) {
            return "";
        }
        try {
            URI uri = URI.create(absoluteUrl.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return "";
            }
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return "";
            }
            int port = uri.getPort();
            boolean defaultPort = port < 0
                    || ("http".equalsIgnoreCase(scheme) && port == 80)
                    || ("https".equalsIgnoreCase(scheme) && port == 443);
            return defaultPort ? scheme + "://" + host : scheme + "://" + host + ":" + port;
        } catch (IllegalArgumentException ex) {
            return "";
        }
    }

    /**
     * 获取 AI 开发（Octop 工作台）跳转地址
     */
    @PreAuthorize("@ss.hasPermi('system:app:enter')")
    @GetMapping(value = "/{appId}/ai-dev-url")
    public AjaxResult aiDevUrl(@PathVariable("appId") Long appId, HttpServletRequest request) {
        String platformBaseUrl = request.getScheme() + "://" + request.getServerName() + ":"
                + request.getServerPort();
        AjaxResult ajax = AjaxResult.success();
        ajax.put("url", sysAppService.buildAppAiDevUrl(appId, platformBaseUrl));
        return ajax;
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

    /**
     * 修改应用所有者
     */
    @PreAuthorize("@ss.hasPermi('system:app:changeOwner')")
    @Log(title = "微应用管理", businessType = BusinessType.UPDATE)
    @PutMapping("/owner")
    public AjaxResult changeOwner(@RequestBody Map<String, Object> body) {
        Long appId = body.get("appId") == null ? null : Long.valueOf(body.get("appId").toString());
        Long ownerId = body.get("ownerId") == null ? null : Long.valueOf(body.get("ownerId").toString());
        return toAjax(sysAppService.changeAppOwner(appId, ownerId));
    }

    /**
     * 修改应用负责人（支持多人）
     */
    @PreAuthorize("@ss.hasPermi('system:app:changeManager')")
    @Log(title = "微应用管理", businessType = BusinessType.UPDATE)
    @PutMapping("/manager")
    public AjaxResult changeManager(@RequestBody Map<String, Object> body) {
        Long appId = body.get("appId") == null ? null : Long.valueOf(body.get("appId").toString());
        String managerIds = body.get("managerIds") == null ? "" : body.get("managerIds").toString();
        return toAjax(sysAppService.changeAppManager(appId, managerIds));
    }

    @PreAuthorize("@ss.hasPermi('system:app:remove')")
    @Log(title = "微应用管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{appIds}")
    public AjaxResult remove(@PathVariable Long[] appIds) {
        return toAjax(sysAppService.deleteSysAppByAppIds(appIds));
    }

    /**
     * 应用导出（将数据库与对应前端文件夹打包为压缩包下载）
     */
    @PreAuthorize("@ss.hasAnyPermi('system:app:export,system:app:list,system:app:all')")
    @Log(title = "微应用管理", businessType = BusinessType.EXPORT)
    @GetMapping("/export/{appId}")
    public void exportApp(@PathVariable("appId") Long appId, HttpServletResponse response) throws Exception {
        sysAppService.exportSysApp(appId, response);
    }

    /**
     * 支持 POST 导出以适应通用下载组件
     */
    @PreAuthorize("@ss.hasAnyPermi('system:app:export,system:app:list,system:app:all')")
    @Log(title = "微应用管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export/{appId}")
    public void exportAppPost(@PathVariable("appId") Long appId, HttpServletResponse response) throws Exception {
        sysAppService.exportSysApp(appId, response);
    }

    /**
     * 应用导入预检（解析压缩包内应用信息并检测冲突）
     */
    @PreAuthorize("@ss.hasAnyPermi('system:app:import,system:app:add')")
    @PostMapping("/import/pre-check")
    public AjaxResult preCheckImport(@RequestParam("file") MultipartFile file) throws Exception {
        Map<String, Object> checkResult = sysAppService.preCheckImportApp(file);
        return AjaxResult.success("解析成功", checkResult);
    }

    /**
     * 应用导入（上传压缩包创建系统、导入数据库并覆盖前端文件夹，支持 DIRECT / OVERWRITE / CREATE_NEW）
     */
    @PreAuthorize("@ss.hasAnyPermi('system:app:import,system:app:add')")
    @Log(title = "微应用管理", businessType = BusinessType.IMPORT)
    @PostMapping("/import")
    public AjaxResult importApp(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "importMode", required = false) String importMode) throws Exception {
        SysApp newApp = sysAppService.importSysApp(file, importMode);
        return AjaxResult.success("应用导入成功", newApp);
    }
}
