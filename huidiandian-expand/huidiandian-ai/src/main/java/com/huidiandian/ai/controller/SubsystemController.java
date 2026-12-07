package com.huidiandian.ai.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.ai.domain.dto.AiPageDTO;
import com.huidiandian.ai.domain.vo.AiSubsystemNode;
import com.huidiandian.ai.service.IAiSubsystemService;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * AI 子系统关联模型树 Controller
 *
 * @author antigravity
 * @date 2026-03-16
 */
@RestController
@RequestMapping("/subsystem")
public class SubsystemController extends BaseController {

    @Autowired
    private IAiSubsystemService aiSubsystemService;

    /**
     * 查询关联模型的子系统/模块树
     *
     * @param sysCategoryTree 查询条件
     * @param parentId        父级ID (懒加载)
     * @param nodeType        节点类型 (懒加载)
     * @param isLoadPage      是否支持加载页面层级
     * @return 树形数据列表
     */
    @GetMapping("/tree")
    public AjaxResult tree(SysCategoryTree sysCategoryTree,
                           @RequestParam(required = false) Long parentId,
                           @RequestParam(required = false) String nodeType,
                           @RequestParam(required = false, defaultValue = "false") Boolean isLoadPage) {
        List<AiSubsystemNode> list = aiSubsystemService.selectSubsystemTree(sysCategoryTree, parentId, nodeType, isLoadPage);
        return success(list);
    }

    /**
     * 根据 AI 数据结构批量创建工作门户页面
     *
     * @param pages 页面结构数据
     * @return 结果
     */
    @PostMapping("/createPage")
    public AjaxResult createPage(@RequestBody List<AiPageDTO> pages, Long nodeId, String type) {
        if (pages == null || pages.isEmpty()) {
            return error("数据不能为空");
        }
        int successCount = aiSubsystemService.createPages(pages, nodeId, type);
        return success("成功创建 " + successCount + " 个页面对象");
    }

    /**
     * 批量修改结构数据名称/添加节点
     *
     * @param nodes 节点数据
     * @return 结果
     */
    @PostMapping("/batchUpdate")
    public AjaxResult batchUpdate(@RequestBody List<AiSubsystemNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return success();
        }
        aiSubsystemService.batchUpdateNodes(nodes);
        return success();
    }
}
