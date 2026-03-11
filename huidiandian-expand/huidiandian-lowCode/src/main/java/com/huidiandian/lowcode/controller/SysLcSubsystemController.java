package com.huidiandian.lowcode.controller;

import java.util.List;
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
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysLcSubsystem;
import com.huidiandian.lowcode.service.ISysLcSubsystemService;
import com.huidiandian.common.core.page.TableDataInfo;

/**
 * 子系统Controller
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/lowcode/subsystem")
public class SysLcSubsystemController extends BaseController {
    @Autowired
    private ISysLcSubsystemService sysLcSubsystemService;

    /**
     * 查询子系统列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:subsystem:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcSubsystem sysLcSubsystem) {
        startPage();
        List<SysLcSubsystem> list = sysLcSubsystemService.selectSysLcSubsystemList(sysLcSubsystem);
        return getDataTable(list);
    }

    /**
     * 获取子系统详细信息
     */
    @PreAuthorize("@ss.hasPermi('lowcode:subsystem:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(sysLcSubsystemService.selectSysLcSubsystemById(id));
    }

    /**
     * 新增子系统
     */
    @PreAuthorize("@ss.hasPermi('lowcode:subsystem:add')")
    @Log(title = "子系统", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysLcSubsystem sysLcSubsystem) {
        return toAjax(sysLcSubsystemService.insertSysLcSubsystem(sysLcSubsystem));
    }

    /**
     * 修改子系统
     */
    @PreAuthorize("@ss.hasPermi('lowcode:subsystem:edit')")
    @Log(title = "子系统", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysLcSubsystem sysLcSubsystem) {
        return toAjax(sysLcSubsystemService.updateSysLcSubsystem(sysLcSubsystem));
    }

    /**
     * 删除子系统
     */
    @PreAuthorize("@ss.hasPermi('lowcode:subsystem:remove')")
    @Log(title = "子系统", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(sysLcSubsystemService.deleteSysLcSubsystemByIds(ids));
    }
}
