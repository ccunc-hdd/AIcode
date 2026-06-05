package com.huidiandian.flow.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.R;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.flow.entity.FlowNodeAssign;
import com.huidiandian.flow.service.IFlowNodeAssignService;
import org.dromara.warm.flow.core.utils.IdUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * 自定义SQL审核人配置Controller
 *
 * @author huidiandian
 */
@Validated
@RestController
@RequestMapping("/flow/assign/sqlConfig")
public class FlowNodeAssignController extends BaseController {

    @Resource
    private IFlowNodeAssignService flowNodeAssignService;

    /**
     * 分页查询配置列表
     */
    @PreAuthorize("@ss.hasPermi('flow:assign:list')")
    @GetMapping("/list")
    public TableDataInfo list(FlowNodeAssign flowNodeAssign) {
        startPage();
        List<FlowNodeAssign> list = flowNodeAssignService.selectFlowNodeAssignList(flowNodeAssign);
        return getDataTable(list);
    }

    /**
     * 获取配置详情
     */
    @PreAuthorize("@ss.hasPermi('flow:assign:query')")
    @GetMapping("/{id}")
    public R<FlowNodeAssign> getInfo(@PathVariable Long id) {
        return R.ok(flowNodeAssignService.selectFlowNodeAssignById(id));
    }

    /**
     * 新增配置
     */
    @PreAuthorize("@ss.hasPermi('flow:assign:add')")
    @Log(title = "自定义SQL审核人配置", businessType = BusinessType.INSERT)
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> add(@RequestBody FlowNodeAssign flowNodeAssign) {
        flowNodeAssign.setId(IdUtils.nextId());
        return R.ok(flowNodeAssignService.insertFlowNodeAssign(flowNodeAssign));
    }

    /**
     * 修改配置
     */
    @PreAuthorize("@ss.hasPermi('flow:assign:edit')")
    @Log(title = "自定义SQL审核人配置", businessType = BusinessType.UPDATE)
    @PutMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> edit(@RequestBody FlowNodeAssign flowNodeAssign) {
        return R.ok(flowNodeAssignService.updateFlowNodeAssign(flowNodeAssign));
    }

    /**
     * 删除配置
     */
    @PreAuthorize("@ss.hasPermi('flow:assign:remove')")
    @Log(title = "自定义SQL审核人配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> remove(@PathVariable Long[] ids) {
        return R.ok(flowNodeAssignService.deleteFlowNodeAssignByIds(ids));
    }
}
