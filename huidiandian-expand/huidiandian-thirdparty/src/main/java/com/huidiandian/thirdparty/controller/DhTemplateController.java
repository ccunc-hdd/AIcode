package com.huidiandian.thirdparty.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.thirdparty.domain.DhTemplate;
import com.huidiandian.thirdparty.service.IDhTemplateService;
import com.huidiandian.common.core.page.TableDataInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "数字人模板管理接口")
@RestController
@RequestMapping("/ai/dh/template")
public class DhTemplateController extends BaseController {

    @Autowired
    private IDhTemplateService dhTemplateService;

    @Operation(summary = "查询模板列表")
    @GetMapping("/list")
    public TableDataInfo list(DhTemplate dhTemplate) {
        startPage();
        List<DhTemplate> list = dhTemplateService.selectDhTemplateList(dhTemplate);
        return getDataTable(list);
    }

    @Operation(summary = "新增模板")
    @PostMapping
    public AjaxResult add(@RequestBody DhTemplate dhTemplate) {
        dhTemplate.setId(com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
        return toAjax(dhTemplateService.insertDhTemplate(dhTemplate));
    }

    @Operation(summary = "修改模板")
    @PutMapping
    public AjaxResult edit(@RequestBody DhTemplate dhTemplate) {
        return toAjax(dhTemplateService.updateDhTemplate(dhTemplate));
    }

    @Operation(summary = "删除模板")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(dhTemplateService.deleteDhTemplateByIds(ids));
    }
}
