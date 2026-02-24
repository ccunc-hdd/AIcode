package com.huidiandian.lowcode.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageTable;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcPageService;
import com.huidiandian.lowcode.service.ITableManagerService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.Map;
import java.util.List;

/**
 * 低代码页面管理控制器
 */
@RestController
@RequestMapping("/api/lc")
public class SysLcPageController extends BaseController {

    @Resource
    private ISysLcPageService sysLcPageService;

    @Resource
    private ITableManagerService tableManagerService;

    @Resource
    private ISysLcModelService sysLcModelService;

    /**
     * 获取页面列表
     * 
     * @param page 页面查询条件
     * @return 页面列表
     */
    @GetMapping("/page/list")
    // @PreAuthorize("@ss.hasPermi('lowcode:design:list')")
    public AjaxResult getPageList(SysLcPage page,
            @RequestParam(value = "page", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "size", defaultValue = "10") Integer pageSize) {
        // 使用 PageHelper 进行分页
        PageHelper.startPage(pageNum, pageSize);
        List<SysLcPage> pageList = sysLcPageService.getPageList(page);
        PageInfo<SysLcPage> pageInfo = new PageInfo<>(pageList);

        // 构建分页数据
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("records", pageInfo.getList());
        result.put("total", pageInfo.getTotal());
        result.put("size", pageInfo.getPageSize());
        result.put("current", pageInfo.getPageNum());
        result.put("pages", pageInfo.getPages());

        return AjaxResult.success(result);
    }

    /**
     * 获取页面详情
     * 
     * @param id 页面 ID
     * @return 页面详情
     */
    @GetMapping("/page/detail")
    // @PreAuthorize("@ss.hasPermi('lowcode:design:list')")
    public AjaxResult getPageDetail(@RequestParam Long id) {
        return AjaxResult.success(sysLcPageService.getPageById(id));
    }

    /**
     * 根据页面代码获取页面详情
     * 
     * @param pageCode 页面代码
     * @return 页面详情
     */
    @GetMapping("/page/detailByCode")
    public AjaxResult getPageDetailByCode(@RequestParam String pageCode) {
        return AjaxResult.success(sysLcPageService.getPageByCode(pageCode));
    }

    /**
     * 根据页面路径获取详情 (用于前端动态渲染)
     *
     * @param pagePath 页面访问路由路径
     * @return 页面详情
     */
    @GetMapping("/page/detailByPath")
    public AjaxResult getPageDetailByPath(@RequestParam String pagePath) {
        SysLcPage page = sysLcPageService.getPageByPath(pagePath);
        if (page != null) {
            return AjaxResult.success(page);
        }
        return AjaxResult.error("所访问的页面不存在或不可用");
    }

    /**
     * 保存页面
     * 
     * @param page 页面信息
     * @return 保存结果
     */
    @PostMapping("/page/save")
    // @PreAuthorize("@ss.hasPermi('lowcode:design:add')")
    public AjaxResult savePage(@RequestBody SysLcPage page) {
        // 校验页面路径的唯一性
        SysLcPage existingPage = sysLcPageService.getPageByPath(page.getPagePath());
        if (existingPage != null) {
            return AjaxResult.error("抱歉该页面路径 '" + page.getPagePath() + "' 已被占用，请更换其他路径");
        }

        int result = sysLcPageService.savePage(page);
        return result > 0 ? AjaxResult.success("保存成功") : AjaxResult.error("保存失败");
    }

    /**
     * 更新页面
     * 
     * @param page 页面信息
     * @return 更新结果
     */
    @PutMapping("/page/update")
    // @PreAuthorize("@ss.hasPermi('lowcode:design:edit')")
    public AjaxResult updatePage(@RequestBody SysLcPage page) {
        // 校验页面路径的唯一性（排除自身）
        SysLcPage existingPage = sysLcPageService.getPageByPath(page.getPagePath());
        if (existingPage != null && !existingPage.getId().equals(page.getId())) {
            return AjaxResult.error("抱歉该页面路径 '" + page.getPagePath() + "' 已被其他页面占用，请更换");
        }

        int result = sysLcPageService.updatePage(page);
        return result > 0 ? AjaxResult.success("更新成功") : AjaxResult.error("更新失败");
    }

    /**
     * 删除页面
     * 
     * @param id 页面 ID
     * @return 删除结果
     */
    @DeleteMapping("/page/delete")
    // @PreAuthorize("@ss.hasPermi('lowcode:design:delete')")
    public AjaxResult deletePage(@RequestParam Long id) {
        int result = sysLcPageService.deletePage(id);
        return result > 0 ? AjaxResult.success("删除成功") : AjaxResult.error("删除失败");
    }

    /**
     * 发布页面
     * 
     * @param id 页面 ID
     * @return 发布结果
     */
    @PostMapping("/page/publish")
    public AjaxResult publishPage(@RequestParam Long id) {
        boolean result = sysLcPageService.publishPage(id);
        return result ? AjaxResult.success("发布成功") : AjaxResult.error("发布失败");
    }

    /**
     * 获取页面-物理表关联列表
     * 
     * @param pageId 页面 ID
     * @return 关联列表
     */
    @GetMapping("/pageTable/list")
    public AjaxResult getPageTableList(@RequestParam Long pageId) {
        return AjaxResult.success(sysLcPageService.getPageTableList(pageId));
    }

    /**
     * 保存页面-物理表关联
     * 
     * @param pageTable 关联信息
     * @return 保存结果
     */
    @PostMapping("/pageTable/save")
    public AjaxResult savePageTable(@RequestBody SysLcPageTable pageTable) {
        int result = sysLcPageService.savePageTable(pageTable);
        return result > 0 ? AjaxResult.success("保存成功") : AjaxResult.error("保存失败");
    }

    /**
     * 更新页面-物理表关联
     * 
     * @param pageTable 关联信息
     * @return 更新结果
     */
    @PutMapping("/pageTable/update")
    public AjaxResult updatePageTable(@RequestBody SysLcPageTable pageTable) {
        int result = sysLcPageService.updatePageTable(pageTable);
        return result > 0 ? AjaxResult.success("更新成功") : AjaxResult.error("更新失败");
    }

    /**
     * 删除页面-物理表关联
     * 
     * @param id 关联 ID
     * @return 删除结果
     */
    @DeleteMapping("/pageTable/delete")
    public AjaxResult deletePageTable(@RequestParam Long id) {
        int result = sysLcPageService.deletePageTable(id);
        return result > 0 ? AjaxResult.success("删除成功") : AjaxResult.error("删除失败");
    }

    /**
     * 获取支持的 MySQL 类型列表
     * 
     * @return MySQL 类型列表
     */
    @GetMapping("/mysqlTypes")
    public AjaxResult getSupportedMySQLTypes() {
        return AjaxResult.success(tableManagerService.getSupportedMySQLTypes());
    }

    /**
     * 聚合保存接口
     * 
     * @param payload 保存数据
     * @return 保存结果
     */
    @PostMapping("/save/aggregate")
    public AjaxResult handleAggregateSave(@RequestBody Map<String, Object> payload) {
        try {
            // 1. 获取 PageId
            Long pageId = ((Number) payload.get("pageId")).longValue();

            // 2. 遍历 payload 中的各个 form 数据
            // 3. 根据 sys_lc_page_table 找到对应的物理表名
            // 4. 开启事务
            // 5. 执行 MyBatis-Plus 动态 SQL 插入
            // 6. 如果有关联流程，调用 Warm-Flow 的 skip 接口

            return AjaxResult.success("保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return AjaxResult.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 获取已生成的模型表列表（用于表单向导选择）
     * 
     * @return 模型表列表
     */
    @GetMapping("/model/table/list")
    public AjaxResult getModelTableList() {
        return AjaxResult.success(sysLcModelService.selectModelTableList());
    }

    /**
     * 根据表ID获取绑定的字段列表（用于表单向导复用字段）
     * 
     * @param tableId 物理表 ID
     * @return 字段列表
     */
    @GetMapping("/model/column/list")
    public AjaxResult getModelColumnList(@RequestParam Long tableId) {
        return AjaxResult.success(sysLcModelService.selectModelColumnList(tableId));
    }
}
