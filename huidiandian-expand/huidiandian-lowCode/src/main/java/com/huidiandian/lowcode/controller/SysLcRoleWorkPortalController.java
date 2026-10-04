package com.huidiandian.lowcode.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.dto.RoleWorkPortalConfigDTO;
import com.huidiandian.lowcode.service.ISysLcRoleWorkPortalService;

/**
 * 角色工作门户配置 Controller
 */
@RestController
@RequestMapping("/lowcode/roleWorkPortal")
public class SysLcRoleWorkPortalController extends BaseController {

    @Autowired
    private ISysLcRoleWorkPortalService roleWorkPortalService;

    /**
     * 查询角色工作门户配置（无配置时 data 为空）
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @GetMapping("/byRole/{roleId}")
    public AjaxResult getByRole(@PathVariable Long roleId) {
        return AjaxResult.success(roleWorkPortalService.selectByRoleId(roleId));
    }

    /**
     * 默认值与候选菜单/模块/字段
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @GetMapping("/defaults/{roleId}")
    public AjaxResult defaults(@PathVariable Long roleId) {
        return AjaxResult.success(roleWorkPortalService.buildDefaults(roleId));
    }

    /**
     * 保存配置
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色工作门户配置", businessType = BusinessType.UPDATE)
    @PostMapping
    public AjaxResult save(@RequestBody RoleWorkPortalConfigDTO dto) {
        return toAjax(roleWorkPortalService.save(dto));
    }

    /**
     * 更新配置
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色工作门户配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody RoleWorkPortalConfigDTO dto) {
        return toAjax(roleWorkPortalService.save(dto));
    }

    /**
     * 生成工作门户
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色工作门户生成", businessType = BusinessType.OTHER)
    @PostMapping("/generate/{roleId}")
    public AjaxResult generate(@PathVariable Long roleId, @RequestBody(required = false) Map<String, String> body)
            throws Exception {
        String vueSource = body != null ? body.get("vueSource") : null;
        String terminalType = body != null ? body.get("terminalType") : null;
        Long pageId = roleWorkPortalService.generate(roleId, vueSource, terminalType);
        boolean mobile = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType);
        return AjaxResult.success(mobile ? "手机版工作门户生成成功" : "工作门户生成成功", pageId);
    }

    /**
     * 配置 JSON（预览/生成辅助）
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @GetMapping("/configJson/{roleId}")
    public AjaxResult configJson(@PathVariable Long roleId) {
        return AjaxResult.success(roleWorkPortalService.buildConfigJson(roleId));
    }
}
