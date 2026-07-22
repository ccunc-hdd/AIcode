package com.huidiandian.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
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
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcSubsystemService;

/**
 * 通用树形类别Controller
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 200, limitType = LimitType.IP)
@RestController
@RequestMapping("/system/categoryTree")
public class SysCategoryTreeController extends BaseController {
    @Autowired
    private ISysCategoryTreeService sysCategoryTreeService;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private ISysLcSubsystemService subsystemService;

    /**
     * 查询通用树形类别列表
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:list')")
    @GetMapping("/list")
    public AjaxResult list(SysCategoryTree sysCategoryTree) {
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(sysCategoryTree);
        return success(list.stream()
                .map(CategoryNode::new)
                .collect(Collectors.toList()));
    }

    /**
     * 查询通用树形类别层级结构
     */
    @Anonymous
    @GetMapping("/tree")
    public AjaxResult tree(SysCategoryTree sysCategoryTree) {
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(sysCategoryTree);
        List<SysCategoryTree> treeList = sysCategoryTreeService.buildCategoryTree(list);
        if (treeList != null && treeList.size() == 1) {
            List<?> children = treeList.get(0).getChildren();
            if (children != null) {
                return success(children.stream()
                        .map(child -> new CategoryNode((SysCategoryTree) child))
                        .collect(Collectors.toList()));
            }
        }
        return success(treeList.stream().map(CategoryNode::new).collect(Collectors.toList()));
    }

    /**
     * 获取通用树形类别详细信息
     */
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
    @Transactional(rollbackFor = Exception.class)
    public AjaxResult remove(@PathVariable("id") Long id) {
        if (sysCategoryTreeService.hasChildByTreeId(id) || modelService.countByCategoryId(id) > 0) {
            return error("该子系统下方有模块（有页面），不能直接删除，请先删除下方的模块或页面");
        }
        subsystemService.deleteByCategoryId(id);
        return toAjax(sysCategoryTreeService.deleteSysCategoryTreeById(id));
    }

    /**
     * 批量保存通用树形类别
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:edit')")
    @Log(title = "通用树形类别", businessType = BusinessType.UPDATE)
    @PostMapping("/batchSave")
    public AjaxResult batchSave(@RequestBody List<SysCategoryTree> list) {
        if (list != null && !list.isEmpty()) {
            for (int i = 0; i < list.size(); i++) {
                list.get(i).setOrderNum((i + 1) * 10);
            }
        }
        int rows = sysCategoryTreeService.batchSaveSysCategoryTree(list);
        if (list != null && !list.isEmpty()) {
            String categoryType = list.get(0).getCategoryType();
            modelService.syncTextOptionsFromCategoryTypeIfNeeded(categoryType);
        }
        return toAjax(rows);
    }

    /**
     * 刷新缓存
     */
    @PreAuthorize("@ss.hasPermi('system:categoryTree:list')")
    @Log(title = "通用树形类别", businessType = BusinessType.CLEAN)
    @GetMapping("/refreshCache")
    public AjaxResult refreshCache() {
        sysCategoryTreeService.clearCategoryTreeCache();
        return success();
    }
}
