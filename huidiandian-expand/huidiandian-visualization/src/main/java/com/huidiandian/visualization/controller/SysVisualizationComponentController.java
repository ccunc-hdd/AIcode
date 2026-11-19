package com.huidiandian.visualization.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.visualization.domain.entity.SysVisualizationComponent;
import com.huidiandian.visualization.domain.entity.SysVisualizationComponentConfig;
import com.huidiandian.visualization.service.ISysVisualizationComponentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 可视化页面设计器-自定义组件控制器
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Tag(name = "可视化页面设计器-组件接口")
@RestController
@RequestMapping({"/api/visualization/component", "/visualization/component"})
public class SysVisualizationComponentController extends BaseController {

    private final ISysVisualizationComponentService componentService;

    public SysVisualizationComponentController(ISysVisualizationComponentService componentService) {
        this.componentService = componentService;
    }

    /**
     * 按类型获取所有可用组件
     */
    @Operation(summary = "按类型获取组件列表")
    @GetMapping({"/all", "/all/{type}"})
    public AjaxResult all(@PathVariable(value = "type", required = false) String type) {
        List<SysVisualizationComponent> list = componentService.listByType(type);
        AjaxResult result = AjaxResult.success();
        result.put("list", list);
        result.put("data", list);
        return result;
    }

    /**
     * 获取单个组件信息
     */
    @Operation(summary = "获取组件详情")
    @GetMapping("/info/{id}")
    public AjaxResult info(@PathVariable("id") String id) {
        SysVisualizationComponent component = componentService.selectById(id);
        AjaxResult result = AjaxResult.success();
        result.put("component", component);
        result.put("data", component);
        return result;
    }

    /**
     * 获取组件高级配置与 SQL
     */
    @Operation(summary = "获取组件高级配置与SQL")
    @GetMapping("/getConfig/{id}")
    public AjaxResult getConfig(@PathVariable("id") String id) {
        SysVisualizationComponentConfig config = componentService.getComponentConfig(id);
        AjaxResult result = AjaxResult.success();
        result.put("config", config);
        return result;
    }

    /**
     * 保存或更新组件
     */
    @Operation(summary = "保存或更新组件")
    @PostMapping("/save")
    public AjaxResult save(@RequestBody SysVisualizationComponent component) {
        componentService.saveOrUpdateComponentWithConfig(component, null);
        return AjaxResult.success("保存成功");
    }

    /**
     * 删除组件
     */
    @Operation(summary = "删除组件")
    @DeleteMapping({"/delete/{id}", "/{id}"})
    public AjaxResult delete(@PathVariable("id") String id) {
        componentService.deleteById(id);
        return AjaxResult.success("删除成功");
    }
}
