package com.huidiandian.sysintro.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.sysintro.domain.dto.FieldGroupSaveDTO;
import com.huidiandian.sysintro.domain.dto.GenerateTestDataDTO;
import com.huidiandian.sysintro.domain.dto.WorkflowSaveDTO;
import com.huidiandian.sysintro.domain.vo.FieldGroupSaveResultVO;
import com.huidiandian.sysintro.domain.vo.LeftImageCheckVO;
import com.huidiandian.sysintro.domain.vo.LeftImageConfigResultVO;
import com.huidiandian.sysintro.domain.vo.LeftTreeCheckVO;
import com.huidiandian.sysintro.domain.vo.LeftTreeConfigResultVO;
import com.huidiandian.sysintro.domain.vo.ModuleFieldGroupCheckVO;
import com.huidiandian.sysintro.domain.vo.ModuleInfoVO;
import com.huidiandian.sysintro.domain.vo.WorkflowCheckResultVO;
import com.huidiandian.sysintro.domain.vo.WorkflowSaveResultVO;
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
     * 获取模块关联检查列表（包含关联模块信息、页签字段信息）
     */
    @GetMapping("/relate/check/list")
    public AjaxResult relateCheckList() {
        return success(sysIntroService.getRelateCheckList());
    }

    /**
     * 批量自动配置选项卡：满足条件(关联到业务模块字段>=2且全部未设置选项卡显示)的模块，
     * 将其全部相关字段设置为选项卡显示
     */
    @PostMapping("/relate/autoConfigTab")
    public AjaxResult autoConfigRelateTab() {
        try {
            return success(sysIntroService.autoConfigRelateTab());
        } catch (Exception e) {
            return error("自动配置选项卡失败: " + e.getMessage());
        }
    }

    /**
     * 获取字段分组检查列表（字段数量、分组数量、是否满足 AI 自动分组条件）
     */
    @GetMapping("/fieldGroup/check/list")
    public AjaxResult fieldGroupCheckList() {
        try {
            return success(sysIntroService.getFieldGroupCheckList());
        } catch (Exception e) {
            return error("获取字段分组检查列表失败: " + e.getMessage());
        }
    }

    /**
     * 保存 AI 生成的字段分组：插入 remark 分组标题并重排模块字段顺序
     */
    @PostMapping("/fieldGroup/save")
    public AjaxResult saveFieldGroup(@RequestBody FieldGroupSaveDTO dto) {
        try {
            FieldGroupSaveResultVO result = sysIntroService.saveFieldGroup(dto);
            return success(result);
        } catch (Exception e) {
            return error("保存字段分组失败: " + e.getMessage());
        }
    }

    /**
     * 获取模块工作流检查结果（模块清单 + 已发布工作流列表，供 AI 判定是否启用工作流）
     */
    @GetMapping("/workflow/check/list")
    public AjaxResult workflowCheckList() {
        try {
            WorkflowCheckResultVO result = sysIntroService.getModuleWorkflowCheckList();
            return success(result);
        } catch (Exception e) {
            return error("获取工作流检查列表失败: " + e.getMessage());
        }
    }

    /**
     * 保存 AI 判定的工作流配置：按判定结果更新模块的启用开关与绑定流程编码
     */
    @PostMapping("/workflow/save")
    public AjaxResult saveModuleWorkflow(@RequestBody WorkflowSaveDTO dto) {
        try {
            WorkflowSaveResultVO result = sysIntroService.saveModuleWorkflow(dto);
            return success(result);
        } catch (Exception e) {
            return error("保存工作流配置失败: " + e.getMessage());
        }
    }

    /**
     * 获取左树字段配置检查列表：未设置左树显示字段的模块及其将配置的字段（供弹窗确认）
     */
    @GetMapping("/tree/check/list")
    public AjaxResult leftTreeCheckList() {
        try {
            List<LeftTreeCheckVO> list = sysIntroService.getLeftTreeCheckList();
            return success(list);
        } catch (Exception e) {
            return error("获取左树字段检查列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量配置左树字段：仅对提交清单中的模块，将对应字段设置为左树显示（每模块仅一个）
     *
     * @param columnIds 弹窗确认后拟配置的字段ID清单（可手动移除部分模块）
     * @return 操作结果
     */
    @PostMapping("/tree/config")
    public AjaxResult configLeftTree(@RequestBody List<Long> columnIds) {
        try {
            LeftTreeConfigResultVO result = sysIntroService.configLeftTree(columnIds);
            return success(result);
        } catch (Exception e) {
            return error("配置左树字段失败: " + e.getMessage());
        }
    }

    /**
     * 获取左图（图片）字段配置检查列表：列表展示形式需要图片（画廊/图文/卡片/折叠面板）
     * 但未配置图片字段的模块及其将配置的字段（供弹窗确认）
     */
    @GetMapping("/image/check/list")
    public AjaxResult leftImageCheckList() {
        try {
            List<LeftImageCheckVO> list = sysIntroService.getLeftImageCheckList();
            return success(list);
        } catch (Exception e) {
            return error("获取左图字段检查列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量配置左图（图片）字段：仅对提交清单中的模块，将第一个媒体类字段设置为图片字段
     *
     * @param moduleIds 弹窗确认后拟配置的模块ID清单（可手动移除部分模块）
     * @return 操作结果
     */
    @PostMapping("/image/config")
    public AjaxResult configLeftImage(@RequestBody List<Long> moduleIds) {
        try {
            LeftImageConfigResultVO result = sysIntroService.configLeftImage(moduleIds);
            return success(result);
        } catch (Exception e) {
            return error("配置左图字段失败: " + e.getMessage());
        }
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
