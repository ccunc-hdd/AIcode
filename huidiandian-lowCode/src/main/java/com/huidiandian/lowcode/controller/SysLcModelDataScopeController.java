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
import com.huidiandian.lowcode.domain.SysLcModelDataScope;
import com.huidiandian.lowcode.service.ISysLcModelDataScopeService;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 自定义模块角色数据范围Controller
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/modelDataScope")
public class SysLcModelDataScopeController extends BaseController {

    @Autowired
    private ISysLcModelDataScopeService sysLcModelDataScopeService;

    /**
     * 查询指定角色的所有模块数据范围配置
     */
    @PreAuthorize("@ss.hasPermi('lowcode:modelRole:list')")
    @GetMapping("/listByRole/{roleId}")
    public AjaxResult listByRole(@PathVariable("roleId") Long roleId) {
        List<SysLcModelDataScope> list = sysLcModelDataScopeService.selectByRoleId(roleId);
        return AjaxResult.success(list);
    }

    /**
     * 批量保存指定角色的模块数据范围配置
     */
    @PreAuthorize("@ss.hasPermi('lowcode:modelRole:save')")
    @PostMapping("/saveByRole/{roleId}")
    public AjaxResult saveByRole(@PathVariable("roleId") Long roleId, @RequestBody List<SysLcModelDataScope> list) {
        return toAjax(sysLcModelDataScopeService.saveRoleDataScopes(roleId, list));
    }

    /**
     * 获取当前登录用户对某模块的数据范围策略
     * 辅助接口，前端如需判断可调这个
     */
    @GetMapping("/currentUserInfo/{modelId}")
    public AjaxResult currentUserInfo(@PathVariable("modelId") Long modelId) {
        Long userId = SecurityUtils.getUserId();
        String dataScope = sysLcModelDataScopeService.getMergedDataScopeForUser(userId, modelId);
        return AjaxResult.success("操作成功", dataScope);
    }
}
