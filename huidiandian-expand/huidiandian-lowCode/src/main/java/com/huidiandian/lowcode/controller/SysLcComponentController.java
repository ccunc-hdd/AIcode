package com.huidiandian.lowcode.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.enums.DataSourceType;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.service.ISysLcComponentImportService;
import com.huidiandian.lowcode.service.ISysLcComponentService;

/**
 * 低代码组件管理控制器
 *
 * @author Antigravity
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@DataSource(DataSourceType.MASTER)
@RestController
@RequestMapping("/api/lc/component")
public class SysLcComponentController extends BaseController {

    @Resource
    private ISysLcComponentService sysLcComponentService;

    @Autowired
    private ISysLcComponentImportService sysLcComponentImportService;

    /**
     * 查询组件列表 (分页)
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:list') or @ss.hasPermi('ai:component:list')")
    @GetMapping("/page")
    public AjaxResult getComponentPage(SysLcComponent sysLcComponent,
                                       @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
                                       @RequestParam(value = "size", defaultValue = "10") Integer pageSize) {
        // 沙箱隔离过滤
        String subAppId = getCurrentSubAppId();
        if (!"main".equals(subAppId) && !"admin".equals(SecurityUtils.getUsername())) {
            sysLcComponent.setOwnerApp(subAppId);
        }

        PageHelper.startPage(pageNum, pageSize);
        List<SysLcComponent> list = sysLcComponentService.selectSysLcComponentList(sysLcComponent);
        PageInfo<SysLcComponent> pageInfo = new PageInfo<>(list);

        Map<String, Object> result = new HashMap<>();
        result.put("rows", pageInfo.getList());
        result.put("records", pageInfo.getList());
        result.put("total", pageInfo.getTotal());
        result.put("size", pageInfo.getPageSize());
        result.put("current", pageInfo.getPageNum());
        result.put("pages", pageInfo.getPages());

        return AjaxResult.success(result);
    }

    /**
     * 不分页查询所有可用组件列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:list') or @ss.hasPermi('ai:component:list')")
    @GetMapping("/list")
    public AjaxResult getComponentList(SysLcComponent sysLcComponent) {
        sysLcComponent.setStatus("0"); // 仅查询正常组件
        
        // 沙箱隔离过滤
        String subAppId = getCurrentSubAppId();
        if (!"main".equals(subAppId) && !"admin".equals(SecurityUtils.getUsername())) {
            sysLcComponent.setOwnerApp(subAppId);
        }

        List<SysLcComponent> list = sysLcComponentService.selectSysLcComponentList(sysLcComponent);
        return AjaxResult.success(list);
    }

    /**
     * 获取组件详细信息
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:list') or @ss.hasPermi('ai:component:list')")
    @GetMapping("/{id}")
    public AjaxResult getComponentInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(sysLcComponentService.selectSysLcComponentById(id));
    }

    /**
     * 新增组件
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:add')")
    @PostMapping
    public AjaxResult addComponent(@RequestBody SysLcComponent sysLcComponent) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许新增自定义组件");
        }
        if (!sysLcComponentService.checkComponentCodeUnique(sysLcComponent)) {
            return AjaxResult.error("新增组件'" + sysLcComponent.getComponentName() + "'失败，组件编码已存在");
        }
        sysLcComponent.setCreateBy(getUsername());
        return toAjax(sysLcComponentService.insertSysLcComponent(sysLcComponent));
    }

    /**
     * 修改组件
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:edit')")
    @PutMapping
    public AjaxResult editComponent(@RequestBody SysLcComponent sysLcComponent) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许修改自定义组件");
        }
        if (!sysLcComponentService.checkComponentCodeUnique(sysLcComponent)) {
            return AjaxResult.error("修改组件'" + sysLcComponent.getComponentName() + "'失败，组件编码已存在");
        }
        sysLcComponent.setUpdateBy(getUsername());
        return toAjax(sysLcComponentService.updateSysLcComponent(sysLcComponent));
    }

    /**
     * 批量删除组件
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:remove')")
    @DeleteMapping("/{ids}")
    public AjaxResult removeComponent(@PathVariable Long[] ids) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许删除自定义组件");
        }
        return toAjax(sysLcComponentService.deleteSysLcComponentByIds(ids));
    }

    /**
     * 在线上传并导入自定义组件 Zip 包
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:edit')")
    @PostMapping("/import")
    public AjaxResult importComponent(@RequestParam("file") MultipartFile file) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许上传并导入自定义组件");
        }
        String subAppId = getCurrentSubAppId();
        SysLcComponent component = sysLcComponentImportService.importComponentZip(file, subAppId);
        return AjaxResult.success("导入成功并已默认激活", component);
    }

    /**
     * 激活启用组件，若有 DDL 则在当前子库建表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:edit')")
    @PostMapping("/enable")
    public AjaxResult enableComponent(@RequestParam("componentCode") String componentCode) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许配置和启用自定义组件");
        }
        String subAppId = getCurrentSubAppId();
        sysLcComponentImportService.enableComponent(componentCode, subAppId);
        return AjaxResult.success("启用成功");
    }

    /**
     * 禁用取消关联关系
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:edit')")
    @PostMapping("/disable")
    public AjaxResult disableComponent(@RequestParam("componentCode") String componentCode) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许停用自定义组件");
        }
        String subAppId = getCurrentSubAppId();
        sysLcComponentImportService.disableComponent(componentCode, subAppId);
        return AjaxResult.success("停用成功");
    }

    /**
     * 私有草稿组件一键申请发布到市场
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:edit')")
    @PostMapping("/publish-market")
    public AjaxResult publishToMarket(@RequestParam("componentCode") String componentCode) {
        if (!"main".equals(getCurrentSubAppId())) {
            return AjaxResult.error("子应用无权执行此操作，仅主应用允许将自定义组件发布到市场");
        }
        SysLcComponent query = new SysLcComponent();
        query.setComponentCode(componentCode);
        List<SysLcComponent> list = sysLcComponentService.selectSysLcComponentList(query);
        if (list == null || list.isEmpty()) {
            throw new ServiceException("组件不存在");
        }
        SysLcComponent exist = list.get(0);
        String subAppId = getCurrentSubAppId();
        if (!subAppId.equals(exist.getOwnerApp()) && !"admin".equals(SecurityUtils.getUsername())) {
            throw new ServiceException("无权发布其他应用私有组件");
        }
        exist.setIsMarket("1");
        exist.setUpdateBy(getUsername());
        sysLcComponentService.updateSysLcComponent(exist);
        return AjaxResult.success("已成功上架至组件市场，其它子应用即刻起可见并可启用");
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
