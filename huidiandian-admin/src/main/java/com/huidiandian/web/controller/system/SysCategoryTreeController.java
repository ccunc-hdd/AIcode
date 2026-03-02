package com.huidiandian.web.controller.system;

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
import java.util.stream.Collectors;
import com.huidiandian.system.domain.vo.CategoryNode;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.common.utils.StringUtils;

/**
 * 通用树形类别Controller
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/system/categoryTree")
public class SysCategoryTreeController extends BaseController {
    @Autowired
    private ISysCategoryTreeService sysCategoryTreeService;

    /**
     * 查询通用树形类别列表
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:list')")
    @GetMapping("/list")
    public AjaxResult list(SysCategoryTree sysCategoryTree) {
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(sysCategoryTree);
        return success(list.stream().map(CategoryNode::new).collect(Collectors.toList()));
    }

    /**
     * 查询通用树形类别层级结构
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:list')")
    @GetMapping("/tree")
    public AjaxResult tree(SysCategoryTree sysCategoryTree) {
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(sysCategoryTree);
        List<SysCategoryTree> treeList = sysCategoryTreeService.buildCategoryTree(list);
        return success(treeList.stream().map(CategoryNode::new).collect(Collectors.toList()));
    }

    /**
     * 获取通用树形类别详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:query')")
    @GetMapping(value = "/{id:\\d+}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(sysCategoryTreeService.selectSysCategoryTreeById(id));
    }

    /**
     * 新增通用树形类别
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:add')")
    @Log(title = "通用树形类别", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysCategoryTree sysCategoryTree) {
        if (sysCategoryTree.getParentId() == null) {
            sysCategoryTree.setParentId(0L);
        }
        sysCategoryTree.setCreateBy(getUsername());
        return toAjax(sysCategoryTreeService.insertSysCategoryTree(sysCategoryTree));
    }

    /**
     * 修改通用树形类别
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:edit')")
    @Log(title = "通用树形类别", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysCategoryTree sysCategoryTree) {
        if (sysCategoryTree.getId().equals(sysCategoryTree.getParentId())) {
            return error("修改类别'" + sysCategoryTree.getNodeName() + "'失败，上级不能是自己");
        }
        sysCategoryTree.setUpdateBy(getUsername());
        return toAjax(sysCategoryTreeService.updateSysCategoryTree(sysCategoryTree));
    }

    /**
     * 删除通用树形类别
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:remove')")
    @Log(title = "通用树形类别", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id:\\d+}")
    public AjaxResult remove(@PathVariable("id") Long id) {
        if (sysCategoryTreeService.hasChildByTreeId(id)) {
            return error("存在下级类别,不允许删除");
        }
        return toAjax(sysCategoryTreeService.deleteSysCategoryTreeById(id));
    }
}
