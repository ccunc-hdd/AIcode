package com.huidiandian.teach.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.poi.ExcelUtil;
import com.huidiandian.teach.domain.LcKcxx;
import com.huidiandian.teach.service.ILcKcxxService;

/**
 * 课程信息Controller
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/business/kcxx")
public class LcKcxxController extends BaseController {

    @Autowired
    private ILcKcxxService lcKcxxService;

    /**
     * 查询课程信息列表
     */
    @PreAuthorize("@ss.hasPermi('business:kcxx:list')")
    @GetMapping("/list")
    public TableDataInfo list(LcKcxx lcKcxx) {
        startPage();
        List<LcKcxx> list = lcKcxxService.selectLcKcxxList(lcKcxx);
        return getDataTable(list);
    }

    /**
     * 导出课程信息列表
     */
    @PreAuthorize("@ss.hasPermi('business:kcxx:export')")
    @Log(title = "课程信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LcKcxx lcKcxx) {
        List<LcKcxx> list = lcKcxxService.selectLcKcxxList(lcKcxx);
        ExcelUtil<LcKcxx> util = new ExcelUtil<>(LcKcxx.class);
        util.exportExcel(response, list, "课程信息数据");
    }

    /**
     * 获取课程信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('business:kcxx:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(lcKcxxService.selectLcKcxxById(id));
    }

    /**
     * 新增课程信息
     */
    @PreAuthorize("@ss.hasPermi('business:kcxx:add')")
    @Log(title = "课程信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody LcKcxx lcKcxx) {
        return toAjax(lcKcxxService.insertLcKcxx(lcKcxx));
    }

    /**
     * 修改课程信息
     */
    @PreAuthorize("@ss.hasPermi('business:kcxx:edit')")
    @Log(title = "课程信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody LcKcxx lcKcxx) {
        return toAjax(lcKcxxService.updateLcKcxx(lcKcxx));
    }

    /**
     * 删除课程信息
     */
    @PreAuthorize("@ss.hasPermi('business:kcxx:remove')")
    @Log(title = "课程信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(lcKcxxService.deleteLcKcxxByIds(ids));
    }
}
