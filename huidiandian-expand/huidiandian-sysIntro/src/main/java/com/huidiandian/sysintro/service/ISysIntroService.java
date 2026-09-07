package com.huidiandian.sysintro.service;

import com.huidiandian.sysintro.domain.dto.FieldGroupSaveDTO;
import com.huidiandian.sysintro.domain.dto.GenerateTestDataDTO;
import com.huidiandian.sysintro.domain.dto.WorkflowSaveDTO;
import com.huidiandian.sysintro.domain.vo.AutoConfigTabResultVO;
import com.huidiandian.sysintro.domain.vo.FieldGroupSaveResultVO;
import com.huidiandian.sysintro.domain.vo.LeftTreeCheckVO;
import com.huidiandian.sysintro.domain.vo.LeftTreeConfigResultVO;
import com.huidiandian.sysintro.domain.vo.ListTrimCheckVO;
import com.huidiandian.sysintro.domain.vo.ListTrimResultVO;
import com.huidiandian.sysintro.domain.vo.ModuleFieldGroupCheckVO;
import com.huidiandian.sysintro.domain.vo.ModuleInfoVO;
import com.huidiandian.sysintro.domain.vo.ModuleRelateCheckVO;
import com.huidiandian.sysintro.domain.vo.WorkflowCheckResultVO;
import com.huidiandian.sysintro.domain.vo.WorkflowSaveResultVO;

import java.util.List;
import java.util.Map;

/**
 * 系统介绍服务接口
 * 
 * @author huidiandian
 */
public interface ISysIntroService {
    
    /**
     * 获取系统中所有模块列表（包含子系统名称和数据数量）
     * 
     * @return 模块信息列表
     */
    List<ModuleInfoVO> getModuleList();

    /**
     * 根据模块编号生成测试数据
     * 
     * @param dto 生成测试数据请求对象
     * @return 生成的数据条数
     */
    int generateTestData(GenerateTestDataDTO dto);

    /**
     * 根据模块ID清空该模块的所有测试数据
     * 
     * @param moduleId 模块ID
     * @return 删除的数据条数
     */
    int deleteTestDataByModuleId(Long moduleId);

    /**
     * 清空所有模块的测试数据
     * 
     * @return 删除的数据总条数
     */
    int deleteAllTestData();

    /**
     * 获取模块关联检查列表（含关联字段统计、页签统计、自动配置标记）
     * 
     * @return 模块关联检查信息列表
     */
    List<ModuleRelateCheckVO> getRelateCheckList();

    /**
     * 批量自动配置选项卡：满足条件(关联到业务模块字段>=2且全部未开启选项卡显示)的模块，
     * 将其全部相关字段设置为选项卡显示
     * 
     * @return 自动配置结果
     */
    AutoConfigTabResultVO autoConfigRelateTab();

    /**
     * 获取字段分组检查列表（字段数量、分组数量、是否满足 AI 自动分组条件）
     *
     * @return 模块字段分组检查信息列表
     */
    List<ModuleFieldGroupCheckVO> getFieldGroupCheckList();

    /**
     * 保存 AI 生成的字段分组：为每个分组插入 remark 说明字段（分组标题行），
     * 并按「组标题+组内字段」顺序重排模块全部字段
     *
     * @param dto 字段分组保存请求
     * @return 保存结果
     */
    FieldGroupSaveResultVO saveFieldGroup(FieldGroupSaveDTO dto);

    /**
     * 获取模块工作流检查结果：参与判定的模块清单（含当前工作流绑定情况）+
     * 已发布的工作流定义列表，供向导步骤3向 AI 提问使用
     *
     * @return 模块工作流检查结果
     */
    WorkflowCheckResultVO getModuleWorkflowCheckList();

    /**
     * 保存 AI 判定的工作流配置结果：更新模块的 flowCode 与 isWorkflowEnabled
     *
     * @param dto 工作流配置保存请求
     * @return 保存结果
     */
    WorkflowSaveResultVO saveModuleWorkflow(WorkflowSaveDTO dto);

    /**
     * 获取左树字段配置检查列表：对尚未设置【左树显示】字段的模块，
     * 返回其第一个选项数量超过两个的选择类字段（供弹窗确认后批量配置）
     *
     * @return 待配置左树字段的模块清单
     */
    List<LeftTreeCheckVO> getLeftTreeCheckList();

    /**
     * 批量配置左树字段：仅对提交清单中、当前仍满足条件（模块未设置左树字段、
     * 字段为选项数量超过两个的选择类字段）的模块，将对应字段设置为左树显示
     *
     * @param columnIds 弹窗确认后拟配置的字段ID清单（可手动移除部分模块）
     * @return 配置结果
     */
    LeftTreeConfigResultVO configLeftTree(List<Long> columnIds);

    /**
     * 获取列表字段精简检查列表：对需要调整的业务模块（列表显示字段与目标口径不一致），
     * 返回其精简计划（保留显示的前 6 个基础字段、当前列表字段数、将关闭数），供弹窗确认
     *
     * @return 待精简的业务模块清单
     */
    List<ListTrimCheckVO> getListTrimCheckList();

    /**
     * 执行列表字段精简：对全部业务模块，将按字段排序号靠前的基础字段（文本、数字、日期、
     * 评分、滑块、进度条、城市级联、选择类）至多 6 个设置为列表页显示，其余业务字段一律
     * 关闭列表页显示
     *
     * @return 精简结果
     */
    ListTrimResultVO configListTrim();

    /**
     * 获取向导各步骤的完成进度（来自系统参数表 sys_config）
     *
     * @return 步骤ID -> 进度百分比 的映射
     */
    Map<String, Integer> getStepProgress();

    /**
     * 将指定步骤标记为已完成（进度 100）并持久化到系统参数表 sys_config
     *
     * @param stepId 步骤ID
     */
    void markStepFinished(int stepId);
}
