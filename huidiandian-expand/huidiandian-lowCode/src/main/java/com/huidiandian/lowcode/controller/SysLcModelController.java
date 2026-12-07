package com.huidiandian.lowcode.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import com.huidiandian.lowcode.service.ISysLcModelService;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码实体模型(物理表与列)管理控制器
 */
@Validated
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/api/lc/model")
public class SysLcModelController extends BaseController {

    @Resource
    private ISysLcModelService sysLcModelService;

    /**
     * 条件分页查询模型表列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:query')")
    @GetMapping("/table/page")
    public AjaxResult getModelTablePage(SysLcModelTable modelTable,
            @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "size", defaultValue = "10") Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysLcModelTable> list = sysLcModelService.selectModelTableListWithParam(modelTable);
        PageInfo<SysLcModelTable> pageInfo = new PageInfo<>(list);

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
     * 获取指定模型表详情
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:query')")
    @GetMapping("/table/{id}")
    public AjaxResult getModelTable(@PathVariable("id") Long id) {
        return AjaxResult.success(sysLcModelService.getModelTableById(id));
    }

    /**
     * 新增模型表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:add')")
    @Log(title = "低代码模型表", businessType = BusinessType.INSERT)
    @PostMapping("/table")
    public AjaxResult addModelTable(@Validated @RequestBody SysLcModelTable modelTable) {
        modelTable.setCreateBy(getUsername());
        return toAjax(sysLcModelService.insertModelTable(modelTable));
    }

    /**
     * 修改模型表基本信息
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:edit')")
    @Log(title = "低代码模型表", businessType = BusinessType.UPDATE)
    @PutMapping("/table")
    public AjaxResult editModelTable(@Validated @RequestBody SysLcModelTable modelTable) {
        modelTable.setUpdateBy(getUsername());
        return toAjax(sysLcModelService.updateModelTable(modelTable));
    }

    /**
     * 批量新增或修改模型表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:edit')")
    @Log(title = "低代码模型表", businessType = BusinessType.UPDATE)
    @PostMapping("/table/batchUpdate")
    public AjaxResult batchUpdateModelTable(@RequestBody List<@Valid SysLcModelTable> list) {
        if (list == null || list.isEmpty()) {
            return success();
        }
        String username = getUsername();
        for (SysLcModelTable table : list) {
            String moduleName = table.getModuleName();
            if (StringUtils.isEmpty(moduleName)) {
                return error("模块名称不能为空");
            }
            table.setModuleName(moduleName.trim());

            if (table.getId() != null) {
                table.setUpdateBy(username);
                sysLcModelService.updateModelTable(table);
            } else {
                table.setCreateBy(username);
                sysLcModelService.insertModelTable(table);
            }
        }
        return success();
    }

    /**
     * 删除指定的模型表和级联数据
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:remove')")
    @Log(title = "低代码模型表", businessType = BusinessType.DELETE)
    @DeleteMapping("/table/{id}")
    public AjaxResult removeModelTable(@PathVariable("id") Long id,
            @RequestParam(value = "isPhysical", required = false, defaultValue = "false") Boolean isPhysical) {
        return toAjax(sysLcModelService.deleteModelTableById(id, isPhysical));
    }


    /**
     * 条件分页查询某模型表下关联的字段列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:query')")
    @GetMapping("/column/page")
    public AjaxResult getModelColumnPage(SysLcModelColumn modelColumn,
            @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "size", defaultValue = "10") Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysLcModelColumn> list = sysLcModelService.selectModelColumnListWithParam(modelColumn);
        PageInfo<SysLcModelColumn> pageInfo = new PageInfo<>(list);

        Map<String, Object> result = new HashMap<>();
        result.put("records", pageInfo.getList());
        result.put("total", pageInfo.getTotal());
        result.put("size", pageInfo.getPageSize());
        result.put("current", pageInfo.getPageNum());
        result.put("pages", pageInfo.getPages());

        return AjaxResult.success(result);
    }

    /**
     * 不分页查询模型字段
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:query')")
    @GetMapping("/column/listWithParam")
    public AjaxResult listModelColumnWithParam(SysLcModelColumn modelColumn) {
        List<SysLcModelColumn> list = sysLcModelService.selectModelColumnListWithParam(modelColumn);
        Map<String, Object> result = new HashMap<>();
        result.put("records", list);
        result.put("total", list.size());
        return AjaxResult.success(result);
    }

    /**
     * 获取指定模型列详情
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:query')")
    @GetMapping("/column/{id}")
    public AjaxResult getModelColumn(@PathVariable("id") Long id) {
        return AjaxResult.success(sysLcModelService.getModelColumnById(id));
    }

    /**
     * 新增模型列
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:add')")
    @Log(title = "低代码模型字段", businessType = BusinessType.INSERT)
    @PostMapping("/column")
    public AjaxResult addModelColumn(@Validated @RequestBody SysLcModelColumn modelColumn) {
        return toAjax(sysLcModelService.insertModelColumn(modelColumn));
    }

    /**
     * 修改模型列基本属性
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:edit')")
    @Log(title = "低代码模型字段", businessType = BusinessType.UPDATE)
    @PutMapping("/column")
    public AjaxResult editModelColumn(@Validated @RequestBody SysLcModelColumn modelColumn) {
        return toAjax(sysLcModelService.updateModelColumn(modelColumn));
    }

    /**
     * 批量新增或修改模型列
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:edit')")
    @Log(title = "低代码模型字段", businessType = BusinessType.UPDATE)
    @PostMapping("/column/batchSave")
    public AjaxResult batchSaveModelColumn(@RequestBody List<@Valid SysLcModelColumn> columns) {
        sysLcModelService.batchSaveModelColumn(columns);
        return success();
    }

    /**
     * 批量修改模型列排序
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:edit')")
    @PutMapping("/column/sort")
    public AjaxResult editModelColumnSort(@RequestBody List<SysLcModelColumn> columns) {
        sysLcModelService.updateModelColumnSort(columns);
        return AjaxResult.success();
    }

    /**
     * 根据表名和字段名获取单个模型字段关联配置及前端显示所需的列表/表单配置
     */
    @GetMapping("/column/getConfig")
    public AjaxResult getFieldConfig(@RequestParam("tableName") String tableName,
            @RequestParam("columnName") String columnName) {
        SysLcRelatedFieldConfigVo config = sysLcModelService.getRelatedFieldConfig(tableName, columnName);
        if (config == null) {
            return AjaxResult.error("未找到对应字段配置");
        }
        return AjaxResult.success(config);
    }

    /**
     * 根据表名查询业务字段精简信息（仅business类别）
     */
    @GetMapping("/column/businessSimple")
    public AjaxResult listBusinessColumnSimple(@RequestParam("tableName") String tableName) {
        return AjaxResult.success(sysLcModelService.selectBusinessColumnSimpleList(tableName));
    }

    /**
     * 删除模型列
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:remove')")
    @Log(title = "低代码模型字段", businessType = BusinessType.DELETE)
    @DeleteMapping("/column/{id}")
    public AjaxResult removeModelColumn(@PathVariable("id") Long id,
            @RequestParam(value = "isPhysical", required = false, defaultValue = "false") Boolean isPhysical) {
        return toAjax(sysLcModelService.deleteModelColumnById(id, isPhysical));
    }
}
