package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysSuite;
import com.huidiandian.lowcode.domain.SysSuiteSubApp;
import com.huidiandian.lowcode.domain.SysSuiteVersion;
import com.huidiandian.lowcode.service.ISysSuiteService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * 应用套件全生命周期管理 Controller
 * 遵守《阿里巴巴 Java 开发手册》规范
 */
@RestController
@RequestMapping("/lowcode/suite")
public class SysSuiteController extends BaseController {

    @Autowired
    private ISysSuiteService sysSuiteService;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    /**
     * 查询自研套件列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:manage')")
    @GetMapping("/list")
    public TableDataInfo list(SysSuite sysSuite) {
        startPage();
        List<SysSuite> list = sysSuiteService.selectList(sysSuite);
        return getDataTable(list);
    }

    /**
     * 查询套件市场（带公开/白名单/私有隔离过滤）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:market')")
    @GetMapping("/marketList")
    public TableDataInfo marketList(@RequestParam(value = "suiteName", required = false) String suiteName,
                                    @RequestParam(value = "suiteCode", required = false) String suiteCode) {
        // 获取当前子应用的 appId 作为过滤条件
        String subAppId = getCurrentSubAppId();
        startPage();
        List<SysSuite> list = sysSuiteService.selectMarketList(subAppId, suiteName, suiteCode);
        return getDataTable(list);
    }

    /**
     * 查询套件的所有历史版本
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:manage') or @ss.hasPermi('lowcode:suite:market')")
    @GetMapping("/versions/{suiteId}")
    public AjaxResult versions(@PathVariable("suiteId") Long suiteId) {
        return AjaxResult.success(sysSuiteService.selectVersionList(suiteId));
    }

    /**
     * 套件市场详情（基础信息、安装状态、模块字段清单）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:market')")
    @GetMapping("/marketDetail/{suiteId}")
    public AjaxResult marketDetail(@PathVariable("suiteId") Long suiteId) {
        String subAppId = getCurrentSubAppId();
        return AjaxResult.success(sysSuiteService.selectMarketDetail(suiteId, subAppId));
    }

    /**
     * 获取套件的安装关联记录列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:market')")
    @GetMapping("/installs")
    public TableDataInfo installs(SysSuiteSubApp query) {
        startPage();
        List<SysSuiteSubApp> list = sysSuiteService.selectInstallList(query);
        return getDataTable(list);
    }

    /**
     * 不分页查询当前子应用的安装关联记录，专供套件市场页一次性按 suiteId 匹配安装状态使用
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:market')")
    @GetMapping("/installs/all")
    public AjaxResult installsAll() {
        String subAppId = getCurrentSubAppId();
        return AjaxResult.success(sysSuiteService.selectAllInstallList(subAppId));
    }

    /**
     * 根据模型 ID 列表查询关联的页面源码记录（包含模型直接绑定的页面及模型所属分类节点/子节点下的页面）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:add')")
    @GetMapping("/relatedPages")
    public AjaxResult relatedPages(@RequestParam("modelIds") List<Long> modelIds) {
        List<SysLcPageSource> result = sysSuiteService.selectRelatedPagesByModelIds(modelIds);
        return AjaxResult.success(result);
    }

    /**
     * 打包自检与上架申请
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:add')")
    @Log(title = "套件打包上架申请", businessType = BusinessType.INSERT)
    @PostMapping("/applyUpload")
    public AjaxResult applyUpload(@RequestBody PackRequest req) {
        // 打包必须在套件所属子应用上下文执行：模型元数据只存在于租户库，主库打包只会得到不可读的 500
        String appKey = getCurrentSubAppId();
        if (StringUtils.isEmpty(appKey) || "main".equalsIgnoreCase(appKey)) {
            return AjaxResult.error("打包必须在源应用（套件所属子应用）上下文执行："
                    + "请在 /app/{appKey}/lowCode/suiteManage 打包，X-App-Id 设为该应用 appKey；主应用只做审核发布。");
        }
        SysSuiteVersion ver = sysSuiteService.applyUpload(
                req.getSuiteCode(),
                req.getSuiteName(),
                req.getDescription(),
                req.getIcon(),
                req.getDependencies(),
                req.getVersionNum(),
                req.getReleaseNote(),
                req.getModelTableIds(),
                req.getPageIds()
        );
        return AjaxResult.success("套件打包上架申请提交成功，请等待管理员审核", ver);
    }

    /**
     * 管理后台同意发布上架
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:publish')")
    @Log(title = "发布套件", businessType = BusinessType.UPDATE)
    @PutMapping("/publish/{suiteId}")
    public AjaxResult publish(@PathVariable("suiteId") Long suiteId) {
        sysSuiteService.publish(suiteId);
        return AjaxResult.success("发布成功，已正式上架套件市场");
    }

    /**
     * 安装前冲突与依赖自检
     * 自动检测：若套件已安装（installStatus='2'），视为升级场景，跳过表冲突检查
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:install')")
    @PostMapping("/preCheck")
    public AjaxResult preCheck(@RequestBody InstallRequest req) {
        String subAppId = getCurrentSubAppId();
        // 检测是否为已安装的升级场景
        boolean isUpgrade = false;
        SysSuiteSubApp query = new SysSuiteSubApp();
        query.setSubAppId(subAppId);
        query.setSuiteId(req.getSuiteId());
        List<SysSuiteSubApp> records = sysSuiteService.selectInstallList(query);
        if (!records.isEmpty()) {
            isUpgrade = true;
        }
        sysSuiteService.preCheck(subAppId, req.getSuiteId(), req.getVersionNum(), isUpgrade);
        return AjaxResult.success("冲突与依赖校验通过，可以安全安装");
    }

    /**
     * 下载执行安装
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:install')")
    @Log(title = "安装套件", businessType = BusinessType.INSERT)
    @PostMapping("/install")
    public AjaxResult install(@RequestBody InstallRequest req) {
        String subAppId = getCurrentSubAppId();
        sysSuiteService.install(subAppId, req.getSuiteId(), req.getVersionNum());
        return AjaxResult.success("套件安装成功");
    }

    /**
     * 升级更新套件
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:upgrade')")
    @Log(title = "升级套件", businessType = BusinessType.UPDATE)
    @PostMapping("/upgrade")
    public AjaxResult upgrade(@RequestBody InstallRequest req) {
        String subAppId = getCurrentSubAppId();
        sysSuiteService.upgrade(subAppId, req.getSuiteId(), req.getVersionNum());
        return AjaxResult.success("套件升级成功");
    }

    /**
     * 卸载套件
     */
    @PreAuthorize("@ss.hasPermi('lowcode:suite:uninstall')")
    @Log(title = "卸载套件", businessType = BusinessType.DELETE)
    @PostMapping("/uninstall")
    public AjaxResult uninstall(@RequestBody UninstallRequest req) {
        String subAppId = getCurrentSubAppId();
        sysSuiteService.uninstall(subAppId, req.getSuiteId(), req.isHard());
        return AjaxResult.success("套件卸载成功");
    }



    // --- 内部请求封装类 (符合阿里巴巴 Java 接收参数规范) ---

    public static class PackRequest {
        private String suiteCode;
        private String suiteName;
        private String description;
        private String icon;
        private List<String> dependencies;
        private String versionNum;
        private String releaseNote;
        private List<Long> modelTableIds;
        /** 包含的页面源码 ID 列表 */
        private List<Long> pageIds;

        public String getSuiteCode() { return suiteCode; }
        public void setSuiteCode(String suiteCode) { this.suiteCode = suiteCode; }
        public String getSuiteName() { return suiteName; }
        public void setSuiteName(String suiteName) { this.suiteName = suiteName; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }
        public List<String> getDependencies() { return dependencies; }
        public void setDependencies(List<String> dependencies) { this.dependencies = dependencies; }
        public String getVersionNum() { return versionNum; }
        public void setVersionNum(String versionNum) { this.versionNum = versionNum; }
        public String getReleaseNote() { return releaseNote; }
        public void setReleaseNote(String releaseNote) { this.releaseNote = releaseNote; }
        public List<Long> getModelTableIds() { return modelTableIds; }
        public void setModelTableIds(List<Long> modelTableIds) { this.modelTableIds = modelTableIds; }
        public List<Long> getPageIds() { return pageIds; }
        public void setPageIds(List<Long> pageIds) { this.pageIds = pageIds; }
    }

    public static class InstallRequest {
        private Long suiteId;
        private String versionNum;

        public Long getSuiteId() { return suiteId; }
        public void setSuiteId(Long suiteId) { this.suiteId = suiteId; }
        public String getVersionNum() { return versionNum; }
        public void setVersionNum(String versionNum) { this.versionNum = versionNum; }
    }

    public static class UninstallRequest {
        private Long suiteId;
        private boolean isHard;

        public Long getSuiteId() { return suiteId; }
        public void setSuiteId(Long suiteId) { this.suiteId = suiteId; }
        public boolean isHard() { return isHard; }
        public void setHard(boolean hard) { isHard = hard; }
    }



    /**
     * 安全获取当前登录用户所属子应用ID
     */
    private String getCurrentSubAppId() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            HttpServletRequest request = ((ServletRequestAttributes) attributes).getRequest();
            String targetAppId = request.getHeader("X-App-Id");
            if (StringUtils.isEmpty(targetAppId)) {
                targetAppId = request.getParameter("X-App-Id");
            }
            if (StringUtils.isEmpty(targetAppId)) {
                targetAppId = request.getParameter("appId");
            }
            if (StringUtils.isNotEmpty(targetAppId) && !"_MAIN_".equals(targetAppId)) {
                return targetAppId;
            }
        }
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser != null && StringUtils.isNotEmpty(loginUser.getAppId())) {
            return loginUser.getAppId();
        }
        return "main";
    }
}
