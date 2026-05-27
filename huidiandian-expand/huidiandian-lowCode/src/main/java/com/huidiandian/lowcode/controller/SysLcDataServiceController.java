package com.huidiandian.lowcode.controller;

import java.util.List;
import java.util.Map;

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
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.engine.DataServiceExecutionEngine;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.constant.UserConstants;

/**
 * 数据服务Controller
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowcode/dataService")
public class SysLcDataServiceController extends BaseController {
    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private DataServiceExecutionEngine dataServiceExecutionEngine;

    /**
     * 查询数据服务列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcDataService sysLcDataService) {
        startPage();
        List<SysLcDataService> list = sysLcDataServiceService.selectSysLcDataServiceList(sysLcDataService);
        return getDataTable(list);
    }

    /**
     * 获取数据服务详细信息
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(sysLcDataServiceService.selectSysLcDataServiceById(id));
    }

    /**
     * 测试数据服务SQL
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @PostMapping("/test")
    public AjaxResult test(@RequestBody java.util.Map<String, Object> testData) {
        SysLcDataService service = new SysLcDataService();
        service.setCode((String) testData.get("code"));
        service.setType((String) testData.get("type"));
        service.setName("TEST_SERVICE");
        
        Object modelIdObj = testData.get("modelId");
        if (modelIdObj != null) {
            service.setModelId(Long.valueOf(modelIdObj.toString()));
        }
        service.setCustomSql((String) testData.get("customSql"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) testData.get("testParams");
        
        try {
            Object result = dataServiceExecutionEngine.execute(service, params);
            return AjaxResult.success(result);
        } catch (Exception e) {
            return AjaxResult.error("SQL执行失败：" + e.getMessage());
        }
    }

    /**
     * 新增数据服务
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:add')")
    @Log(title = "数据服务", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysLcDataService sysLcDataService) {
        if (UserConstants.NOT_UNIQUE == sysLcDataServiceService.checkCodeUnique(sysLcDataService)) {
            return AjaxResult.error("新增数据服务'" + sysLcDataService.getName() + "'失败，服务编码已存在");
        }
        sysLcDataService.setCreateBy(getUsername());
        return toAjax(sysLcDataServiceService.insertSysLcDataService(sysLcDataService));
    }

    /**
     * 批量新增数据服务
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:add')")
    @Log(title = "数据服务", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult batchAdd(@RequestBody List<SysLcDataService> sysLcDataServiceList) {
        if (sysLcDataServiceList == null || sysLcDataServiceList.isEmpty()) {
            return AjaxResult.success();
        }
        String username = getUsername();
        for (SysLcDataService service : sysLcDataServiceList) {
            if (UserConstants.NOT_UNIQUE == sysLcDataServiceService.checkCodeUnique(service)) {
                return AjaxResult.error("批量新增失败，服务编码'" + service.getCode() + "'已存在");
            }
            service.setCreateBy(username);
        }
        return toAjax(sysLcDataServiceService.batchInsertSysLcDataService(sysLcDataServiceList));
    }

    /**
     * 修改数据服务
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit')")
    @Log(title = "数据服务", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysLcDataService sysLcDataService) {
        if (UserConstants.NOT_UNIQUE == sysLcDataServiceService.checkCodeUnique(sysLcDataService)) {
            return AjaxResult.error("修改数据服务'" + sysLcDataService.getName() + "'失败，服务编码已存在");
        }
        sysLcDataService.setUpdateBy(getUsername());
        return toAjax(sysLcDataServiceService.updateSysLcDataService(sysLcDataService));
    }

    /**
     * 删除数据服务
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:remove')")
    @Log(title = "数据服务", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(sysLcDataServiceService.deleteSysLcDataServiceByIds(ids));
    }
}
