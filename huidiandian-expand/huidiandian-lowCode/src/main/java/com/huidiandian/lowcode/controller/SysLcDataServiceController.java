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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceVersion;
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
     * 校验数据服务（先验证编码是否存在，再验证 SQL 是否能正常执行）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @PostMapping("/validate")
    public AjaxResult validate(@RequestBody List<SysLcDataService> sysLcDataServiceList) {
        if (sysLcDataServiceList == null || sysLcDataServiceList.isEmpty()) {
            return AjaxResult.success();
        }
        for (SysLcDataService service : sysLcDataServiceList) {
            if (service.getCode() == null || service.getCode().trim().isEmpty()) {
                return AjaxResult.error("服务编码不能为空");
            }
            // 1. 验证编码唯一性
            if (UserConstants.NOT_UNIQUE == sysLcDataServiceService.checkCodeUnique(service)) {
                return AjaxResult.error("服务编码 '" + service.getCode() + "' 已存在，请重新生成或修改");
            }
            
            // 2. 验证 SQL 是否能正常执行
            if ("2".equals(service.getType()) && service.getCustomSql() != null && !service.getCustomSql().trim().isEmpty()) {
                try {
                    // 模拟参数执行，fillMissingParams 会自动填充 SQL 中的占位符为 null
                    java.util.Map<String, Object> params = new java.util.HashMap<>();
                    dataServiceExecutionEngine.execute(service, params);
                } catch (Exception e) {
                    return AjaxResult.error("服务 '" + service.getCode() + "' SQL 执行错误: " + e.getMessage());
                }
            }
        }
        return AjaxResult.success("校验通过");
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

    /**
     * 获取指定服务的下一个版本号
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping("/getNextVersion")
    public AjaxResult getNextVersion(@RequestParam("serviceCode") String serviceCode) {
        return AjaxResult.success("获取成功", sysLcDataServiceService.getNextVersion(serviceCode));
    }

    /**
     * 查询数据服务历史版本列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping("/listVersions")
    public TableDataInfo listVersions(@RequestParam("serviceCode") String serviceCode,
            @RequestParam(value = "beginTime", required = false) String beginTime,
            @RequestParam(value = "endTime", required = false) String endTime) {
        startPage();
        List<SysLcDataServiceVersion> list = sysLcDataServiceService.selectVersionList(serviceCode, beginTime, endTime);
        return getDataTable(list);
    }

    /**
     * 查询单个历史版本详情
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping("/version/{versionId}")
    public AjaxResult getVersion(@PathVariable("versionId") Long versionId) {
        return AjaxResult.success(sysLcDataServiceService.selectVersionById(versionId));
    }

    /**
     * 对比两个历史版本的差异
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping("/version/diff")
    public AjaxResult diffVersions(@RequestParam("serviceCode") String serviceCode,
            @RequestParam("from") String from,
            @RequestParam("to") String to) {
        return AjaxResult.success(sysLcDataServiceService.diffVersions(serviceCode, from, to));
    }

    /**
     * 回滚到指定历史版本（回滚后生成新版本，仅管理员可操作）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit')")
    @Log(title = "数据服务版本", businessType = BusinessType.UPDATE)
    @PostMapping("/rollback")
    public AjaxResult rollback(@RequestBody Map<String, String> body) {
        String newVersion = sysLcDataServiceService.rollbackToVersion(body.get("serviceCode"), body.get("versionNum"));
        return AjaxResult.success("回滚成功，已生成新版本 " + newVersion, newVersion);
    }
}
