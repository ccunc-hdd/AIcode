package com.huidiandian.sysintro.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.sysintro.domain.dto.GenerateTestDataDTO;
import com.huidiandian.sysintro.domain.vo.ModuleInfoVO;
import com.huidiandian.sysintro.service.ISysIntroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统介绍控制器
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/sysintro/module")
public class SysIntroController extends BaseController {

    @Autowired
    private ISysIntroService sysIntroService;

    /**
     * 获取系统中所有模块列表（包含子系统名称和数据数量）
     */
    @GetMapping("/list")
    public AjaxResult list() {
        List<ModuleInfoVO> moduleList = sysIntroService.getModuleList();
        return success(moduleList);
    }

    /**
     * 根据模块编号生成测试数据
     * 
     * @param dto 生成测试数据请求对象
     * @return 操作结果
     */
    @PostMapping("/generateTestData")
    public AjaxResult generateTestData(@RequestBody GenerateTestDataDTO dto) {
        try {
            int count = sysIntroService.generateTestData(dto);
            return success("成功生成 " + count + " 条测试数据");
        } catch (Exception e) {
            return error("生成测试数据失败: " + e.getMessage());
        }
    }

    /**
     * 根据模块ID清空测试数据
     * 
     * @param moduleId 模块ID
     * @return 操作结果
     */
    @DeleteMapping("/test/date/delete/{moduleId}")
    public AjaxResult deleteTestData(@PathVariable Long moduleId) {
        try {
            int count = sysIntroService.deleteTestDataByModuleId(moduleId);
            return success("成功清空 " + count + " 条测试数据");
        } catch (Exception e) {
            return error("清空测试数据失败: " + e.getMessage());
        }
    }

    /**
     * 清空所有测试数据
     * 
     * @return 操作结果
     */
    @DeleteMapping("/test/date/deleteBatch")
    public AjaxResult deleteAllTestData() {
        try {
            int count = sysIntroService.deleteAllTestData();
            return success("成功清空所有模块测试数据，共 " + count + " 条");
        } catch (Exception e) {
            return error("清空所有测试数据失败: " + e.getMessage());
        }
    }
}
