package com.huidiandian.lowcode.controller.log;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.log.SysLcDataServiceLog;
import com.huidiandian.lowcode.service.log.ISysLcDataServiceLogService;
import com.huidiandian.common.core.page.TableDataInfo;

/**
 * 数据服务日志Controller
 */
@RestController
@RequestMapping("/lowcode/dataService/log")
public class SysLcDataServiceLogController extends BaseController {
    @Autowired
    private ISysLcDataServiceLogService sysLcDataServiceLogService;

    /**
     * 查询数据服务日志列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:log:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcDataServiceLog sysLcDataServiceLog) {
        startPage();
        List<SysLcDataServiceLog> list = sysLcDataServiceLogService.selectSysLcDataServiceLogList(sysLcDataServiceLog);
        return getDataTable(list);
    }

    /**
     * 删除数据服务日志
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:log:remove')")
    @Log(title = "数据服务日志", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(sysLcDataServiceLogService.deleteSysLcDataServiceLogByIds(ids));
    }
}
