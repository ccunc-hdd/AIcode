package com.huidiandian.lowcode.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.lowcode.domain.SysLcModelRole;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 自定义模块角色权限Controller
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/modelRole")
public class SysLcModelRoleController extends BaseController {

    @Autowired
    private ISysLcModelRoleService sysLcModelRoleService;

    /**
     * 查询指定角色的所有模块权限配置
     */
    @PreAuthorize("@ss.hasPermi('lowcode:modelRole:list')")
    @GetMapping("/listByRole/{roleId}")
    public AjaxResult listByRole(@PathVariable("roleId") Long roleId) {
        List<SysLcModelRole> list = sysLcModelRoleService.selectByRoleId(roleId);
        return AjaxResult.success(list);
    }

    /**
     * 批量保存指定角色的模块权限配置
     */
    @PreAuthorize("@ss.hasPermi('lowcode:modelRole:save')")
    @PostMapping("/saveByRole/{roleId}")
    public AjaxResult saveByRole(@PathVariable("roleId") Long roleId, @RequestBody List<SysLcModelRole> list) {
        return toAjax(sysLcModelRoleService.saveRolePermissions(roleId, list));
    }

    /**
     * 获取当前登录用户对某模块的综合权限
     */
    @GetMapping("/currentUserInfo/{modelId}")
    public AjaxResult currentUserInfo(@PathVariable("modelId") Long modelId) {
        Long userId = SecurityUtils.getUserId();
        SysLcModelRole permission = sysLcModelRoleService.getMergedPermissionForUser(userId, modelId);
        return AjaxResult.success(permission);
    }
}
