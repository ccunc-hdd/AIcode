package com.huidiandian.lowcode.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.common.annotation.Anonymous;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import com.huidiandian.common.exception.ServiceException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 低代码动态数据表通用 API 控制器
 * AMIS 数据源调用该控制器进行动态 CRUD
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/data")
public class SysLcDataController {

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private ISysLcModelRoleService sysLcModelRoleService;

    /**
     * 查询动态数据列表 (分页)
     * 支持 AMIS 规范的分页入参 page / perPage
     */
    @Anonymous
    @GetMapping("/{tableName}/list")
    public AjaxResult list(@PathVariable("tableName") String tableName,
            @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "perPage", defaultValue = "10") Integer pageSize,
            @RequestParam Map<String, Object> queryParams) {

        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            throw new ServiceException("模型不存在，表名: " + tableName);
        }

        sysLcModelRoleService.checkModelPermission(modelId, "view");

        // 移除分页参数，防止被当作查询条件
        queryParams.remove("page");
        queryParams.remove("perPage");

        PageHelper.startPage(pageNum, pageSize);
        List<Map<String, Object>> list = sysLcDataService.selectList(modelId, queryParams);
        PageInfo<Map<String, Object>> pageInfo = new PageInfo<>(list);

        Map<String, Object> data = new HashMap<>();
        data.put("items", pageInfo.getList());
        data.put("total", pageInfo.getTotal());

        return AjaxResult.success(data);
    }

    /**
     * 获取详细信息
     */
    @Anonymous
    @GetMapping(value = "/{tableName}/{id}")
    public AjaxResult getInfo(@PathVariable("tableName") String tableName, @PathVariable("id") Long id) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            throw new ServiceException("模型不存在，表名: " + tableName);
        }
        sysLcModelRoleService.checkModelPermission(modelId, "view");
        return AjaxResult.success(sysLcDataService.selectById(modelId, id));
    }

    /**
     * 新增动态数据
     */
    @Log(title = "动态数据录入", businessType = BusinessType.INSERT)
    @PostMapping("/{tableName}")
    public AjaxResult add(@PathVariable("tableName") String tableName, @RequestBody Map<String, Object> data) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            throw new ServiceException("模型不存在，表名: " + tableName);
        }
        sysLcModelRoleService.checkModelPermission(modelId, "add");
        return AjaxResult.success(sysLcDataService.insertData(modelId, data));
    }

    /**
     * 修改动态数据
     */
    @Log(title = "动态数据修改", businessType = BusinessType.UPDATE)
    @PutMapping("/{tableName}/{id}")
    public AjaxResult edit(@PathVariable("tableName") String tableName, @PathVariable("id") Long id,
            @RequestBody Map<String, Object> data) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            throw new ServiceException("模型不存在，表名: " + tableName);
        }
        sysLcModelRoleService.checkModelPermission(modelId, "edit");
        return AjaxResult.success(sysLcDataService.updateData(modelId, id, data));
    }

    /**
     * 删除动态数据 (逻辑删除)
     */
    @Log(title = "动态数据删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/{tableName}/{ids}")
    public AjaxResult remove(@PathVariable("tableName") String tableName, @PathVariable List<Long> ids) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            throw new ServiceException("模型不存在，表名: " + tableName);
        }
        sysLcModelRoleService.checkModelPermission(modelId, "delete");
        return AjaxResult.success(sysLcDataService.deleteDataByIds(modelId, ids));
    }
}
