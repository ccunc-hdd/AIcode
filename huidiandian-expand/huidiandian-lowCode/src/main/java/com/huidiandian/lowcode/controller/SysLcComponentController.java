package com.huidiandian.lowcode.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.annotation.Resource;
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
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.service.ISysLcComponentService;

/**
 * 低代码组件管理控制器
 *
 * @author Antigravity
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/api/lc/component")
public class SysLcComponentController extends BaseController {

    @Resource
    private ISysLcComponentService sysLcComponentService;

    /**
     * 查询组件列表 (分页)
     */
    @PreAuthorize("@ss.hasPermi('lowcode:component:list') or @ss.hasPermi('ai:component:list')")
    @GetMapping("/page")
    public AjaxResult getComponentPage(SysLcComponent sysLcComponent,
                                       @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
                                       @RequestParam(value = "size", defaultValue = "10") Integer pageSize) {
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
        return toAjax(sysLcComponentService.deleteSysLcComponentByIds(ids));
    }
}
