package com.huidiandian.lowcode.sync.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.sync.domain.SysLcSyncLog;
import com.huidiandian.lowcode.sync.service.ISysLcSyncLogService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;

/**
 * 数据同步日志控制器
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/lowCode/sync/log")
public class SysLcSyncLogController extends BaseController
{
    @Autowired
    private ISysLcSyncLogService sysLcSyncLogService;

    /**
     * 查询数据同步日志列表
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:log:list')")
    @GetMapping("/list")
    public AjaxResult list(SysLcSyncLog sysLcSyncLog, @RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "10") int pageSize)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<SysLcSyncLog> list = sysLcSyncLogService.selectSysLcSyncLogList(sysLcSyncLog);
        return AjaxResult.success(new PageInfo<>(list));
    }

    /**
     * 删除数据同步日志
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:log:remove')")
    @Log(title = "数据同步日志", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(sysLcSyncLogService.deleteSysLcSyncLogByIds(ids));
    }
}
