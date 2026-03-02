package com.huidiandian.lowcode.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 低代码实体模型(物理表与列)管理控制器
 */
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
    @PostMapping("/table")
    public AjaxResult addModelTable(@RequestBody SysLcModelTable modelTable) {
        modelTable.setCreateBy(getUsername());
        return toAjax(sysLcModelService.insertModelTable(modelTable));
    }

    /**
     * 修改模型表基本信息
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:edit')")
    @PutMapping("/table")
    public AjaxResult editModelTable(@RequestBody SysLcModelTable modelTable) {
        modelTable.setUpdateBy(getUsername());
        return toAjax(sysLcModelService.updateModelTable(modelTable));
    }

    /**
     * 删除指定的模型表和级联数据
     */
    @PreAuthorize("@ss.hasPermi('lowcode:model:remove')")
    @DeleteMapping("/table/{id}")
    public AjaxResult removeModelTable(@PathVariable("id") Long id) {
        return toAjax(sysLcModelService.deleteModelTableById(id));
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
    @PostMapping("/column")
    public AjaxResult addModelColumn(@RequestBody SysLcModelColumn modelColumn) {
        return toAjax(sysLcModelService.insertModelColumn(modelColumn));
    }

    /**
     * 修改模型列基本属性
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:edit')")
    @PutMapping("/column")
    public AjaxResult editModelColumn(@RequestBody SysLcModelColumn modelColumn) {
        return toAjax(sysLcModelService.updateModelColumn(modelColumn));
    }

    /**
     * 删除专有模型列
     */
    @PreAuthorize("@ss.hasPermi('lowcode:column:remove')")
    @DeleteMapping("/column/{id}")
    public AjaxResult removeModelColumn(@PathVariable("id") Long id) {
        return toAjax(sysLcModelService.deleteModelColumnById(id));
    }
}
