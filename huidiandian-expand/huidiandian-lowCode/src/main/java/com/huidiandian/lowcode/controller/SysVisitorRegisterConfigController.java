package com.huidiandian.lowcode.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;
import com.huidiandian.lowcode.service.ISysVisitorRegisterConfigService;

/**
 * 自定义注册配置（管理端）
 */
@RestController
@RequestMapping("/system/visitorRegister")
public class SysVisitorRegisterConfigController extends BaseController {

    @Autowired
    private ISysVisitorRegisterConfigService configService;

    @GetMapping("/list")
    public TableDataInfo list(SysVisitorRegisterConfig query) {
        startPage();
        List<SysVisitorRegisterConfig> list = configService.selectList(query);
        return getDataTable(list);
    }

    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(configService.selectById(id));
    }

    @GetMapping("/checkPageCode")
    public AjaxResult checkPageCode(@RequestParam String pageCode,
            @RequestParam(required = false) Long excludeId) {
        return success(configService.checkPageCodeUnique(pageCode, excludeId));
    }

    /** 前端生成器所需配置 JSON */
    @GetMapping("/configJson/{id}")
    public AjaxResult configJson(@PathVariable Long id) {
        return success(configService.buildConfigJson(id));
    }

    /**
     * 生成并发布注册页（vueSource 由前端 pc-visitor-register 构建）
     */
    @Log(title = "自定义注册生成页面", businessType = BusinessType.UPDATE)
    @PostMapping("/generate/{id}")
    public AjaxResult generate(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body)
            throws Exception {
        String vueSource = body != null ? body.get("vueSource") : null;
        Long pageId = configService.generate(id, vueSource);
        return success(pageId);
    }

    @Log(title = "自定义注册配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysVisitorRegisterConfig config) {
        config.setCreateBy(getUsername());
        return toAjax(configService.insert(config));
    }

    @Log(title = "自定义注册配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysVisitorRegisterConfig config) {
        config.setUpdateBy(getUsername());
        return toAjax(configService.update(config));
    }

    @Log(title = "自定义注册配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(configService.deleteByIds(ids));
    }
}
