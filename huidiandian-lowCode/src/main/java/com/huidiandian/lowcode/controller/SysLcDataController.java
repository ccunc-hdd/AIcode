package com.huidiandian.lowcode.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.poi.ExcelUtil;
import com.huidiandian.lowcode.domain.AmisResult;
import com.huidiandian.lowcode.service.ISysLcDataService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;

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
    @GetMapping("/{modelId}/list")
    public AmisResult<Map<String, Object>> list(@PathVariable("modelId") Long modelId,
            @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "perPage", defaultValue = "10") Integer pageSize,
            @RequestParam Map<String, Object> queryParams) {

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

        return AmisResult.success(data);
    }

    /**
     * 获取详细信息
     */
    @GetMapping(value = "/{modelId}/{id}")
    public AmisResult<Map<String, Object>> getInfo(@PathVariable("modelId") Long modelId, @PathVariable("id") Long id) {
        sysLcModelRoleService.checkModelPermission(modelId, "view");
        return AmisResult.success(sysLcDataService.selectById(modelId, id));
    }

    /**
     * 新增动态数据
     */
    @Log(title = "动态数据录入", businessType = BusinessType.INSERT)
    @PostMapping("/{modelId}")
    public AmisResult<Integer> add(@PathVariable("modelId") Long modelId, @RequestBody Map<String, Object> data) {
        sysLcModelRoleService.checkModelPermission(modelId, "add");
        return AmisResult.success(sysLcDataService.insertData(modelId, data));
    }

    /**
     * 修改动态数据
     */
    @Log(title = "动态数据修改", businessType = BusinessType.UPDATE)
    @PutMapping("/{modelId}/{id}")
    public AmisResult<Integer> edit(@PathVariable("modelId") Long modelId, @PathVariable("id") Long id,
            @RequestBody Map<String, Object> data) {
        sysLcModelRoleService.checkModelPermission(modelId, "edit");
        return AmisResult.success(sysLcDataService.updateData(modelId, id, data));
    }

    /**
     * 删除动态数据 (逻辑删除)
     */
    @Log(title = "动态数据删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/{modelId}/{ids}")
    public AmisResult<Integer> remove(@PathVariable("modelId") Long modelId, @PathVariable List<Long> ids) {
        sysLcModelRoleService.checkModelPermission(modelId, "delete");
        return AmisResult.success(sysLcDataService.deleteDataByIds(modelId, ids));
    }
}
