package com.huidiandian.ai.controller;

import com.huidiandian.ai.domain.RequirementAnalysis;
import com.huidiandian.ai.domain.vo.AiSubsystemNode;
import com.huidiandian.ai.service.IRequirementAnalysisService;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.PinyinUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcSubsystem;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcSubsystemService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 子系统关联模型树 Controller
 */
@RestController
@RequestMapping("/subsystem")
public class SubsystemController extends BaseController {

    @Autowired
    private ISysCategoryTreeService sysCategoryTreeService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private IRequirementAnalysisService requirementAnalysisService;

    @Autowired
    private ISysLcSubsystemService subsystemService;

    /**
     * 查询关联模型的子系统/模块树
     */
    @GetMapping("/tree")
    public AjaxResult tree(SysCategoryTree sysCategoryTree) {
        // 1. 获取基础树分类数据（默认过滤 module_type）
        if (sysCategoryTree.getCategoryType() == null) {
            sysCategoryTree.setCategoryType("module_type");
        }
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(sysCategoryTree);

        // 2. 获取模型数据
        SysLcModelTable modelQuery = new SysLcModelTable();
        List<SysLcModelTable> modelList = sysLcModelService.selectModelTableListWithParam(modelQuery);

        // 3. 构建节点列表：合并分类和模型
        // 3.1 添加分类节点（过滤掉 parentId 为 0 的根节点）
        List<AiSubsystemNode> nodeList = list.stream()
                .filter(cat -> cat.getParentId() != null && cat.getParentId() != 0)
                .map(AiSubsystemNode::new)
                .collect(Collectors.toList());

        // 3.2 添加模型节点（作为所属分类的子节点）
        for (SysLcModelTable model : modelList) {
            if (model.getCategoryId() == null) {
                continue;
            }
            nodeList.add(new AiSubsystemNode(model));
        }

        // 4. 构建树形结构
        List<AiSubsystemNode> treeList = buildAiSubsystemTree(nodeList);

        // 5. 优化：参考原有逻辑，当只有一支树节点时，不保留根节点
        List<AiSubsystemNode> flatList = new ArrayList<>();
        if (treeList != null) {
            if (treeList.size() == 1) {
                AiSubsystemNode node = treeList.get(0);
                if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                    List<AiSubsystemNode> children = node.getChildren().stream()
                            .map(c -> (AiSubsystemNode) c).collect(Collectors.toList());
                    flatList.addAll(children);
                } else {
                    flatList.add(node);
                }
            } else {
                flatList.addAll(treeList);
            }
        }
        return success(flatList);
    }

    /**
     * 批量修改结构数据名称
     */
    @PostMapping("/batchUpdate")
    public AjaxResult batchUpdate(@RequestBody List<AiSubsystemNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return success();
        }

        // 建立前端 tempId 到 后端真实 ID 的映射
        java.util.Map<Long, Long> tempIdMap = new java.util.HashMap<>();

        for (AiSubsystemNode node : nodes) {
            String name = node.getName();
            if (name == null || name.trim().isEmpty()) {
                continue;
            }
            name = name.trim();

            // 如果 parentId 是个 tempId (由前端生成, 在 map 中能截获), 则替换为真实的数据库 ID
            Long parentId = node.getParentId();
            if (parentId != null && tempIdMap.containsKey(parentId)) {
                parentId = tempIdMap.get(parentId);
            }

            Long savedId;
            if (node.getId() == null) {
                // 新增逻辑
                if ("2".equals(node.getNodeType())) {
                    // 新增模块：同步创建模型表记录
                    SysLcModelTable model = new SysLcModelTable();
                    model.setTableComment(name);
                    model.setModuleName(name);
                    // 表名生成逻辑：lc_ + 拼音首字母 + 时间戳
                    String pinyin = PinyinUtils.getStrFirstSpell(name);
                    model.setTableName("lc_" + (pinyin.isEmpty() ? "" : pinyin));
                    model.setCategoryId(parentId);
                    model.setOrderNum(node.getSort());
                    sysLcModelService.insertModelTable(model);
                    savedId = model.getId();

                    // 根据 categoryId (即这里的 parentId) 获取已存在的 SysLcSubsystem
                    SysLcSubsystem query = new SysLcSubsystem();
                    query.setCategoryId(parentId);
                    List<SysLcSubsystem> subs = subsystemService.selectSysLcSubsystemList(query);
                    if (subs != null && !subs.isEmpty()) {
                        SysLcSubsystem sub = subs.get(0);
                        String fm = sub.getFunctionalModule();
                        if (fm == null || fm.isEmpty()) {
                            sub.setFunctionalModule(String.valueOf(savedId));
                        } else {
                            sub.setFunctionalModule(fm + "," + savedId);
                        }
                        subsystemService.updateSysLcSubsystem(sub);
                    }
                } else {
                    // 新增子系统：同步创建分类树节点
                    SysCategoryTree cat = new SysCategoryTree();
                    cat.setNodeName(name);
                    cat.setParentId(parentId);
                    cat.setCategoryType("module_type");
                    cat.setOrderNum(node.getSort());
                    sysCategoryTreeService.insertSysCategoryTree(cat);
                    savedId = cat.getId();

                    // 同步创建子系统详情记录（SysLcSubsystem）
                    SysLcSubsystem sub = new SysLcSubsystem();
                    sub.setSubsystemName(name);
                    sub.setCategoryId(savedId);
                    sub.setStatus("0");
                    subsystemService.insertSysLcSubsystem(sub);
                }
            } else {
                // 修改逻辑
                if ("2".equals(node.getNodeType())) {
                    SysLcModelTable model = new SysLcModelTable();
                    model.setId(node.getId());
                    model.setTableComment(name);
                    model.setCategoryId(parentId); // 同步更新父级关系，支持跨层级拖拽
                    model.setOrderNum(node.getSort());
                    sysLcModelService.updateModelTable(model);
                    savedId = node.getId();
                } else {
                    SysCategoryTree cat = new SysCategoryTree();
                    cat.setId(node.getId());
                    cat.setNodeName(name);
                    cat.setParentId(parentId); // 同步更新父级关系，支持跨层级拖拽
                    cat.setOrderNum(node.getSort());
                    sysCategoryTreeService.updateSysCategoryTree(cat);
                    savedId = node.getId();
                }
            }

            // 存入映射关系 (如果前端传了 tempId)
            if (node.getTempId() != null) {
                tempIdMap.put(node.getTempId(), savedId);
            }
        }
        return success();
    }


    /**
     * 构建树结构
     */
    private List<AiSubsystemNode> buildAiSubsystemTree(List<AiSubsystemNode> nodes) {
        List<AiSubsystemNode> returnList = new ArrayList<>();
        List<Long> tempList = nodes.stream().map(AiSubsystemNode::getId).collect(Collectors.toList());
        for (AiSubsystemNode node : nodes) {
            // 如果是顶级节点, 遍历该父节点的所有子节点
            if (!tempList.contains(node.getParentId())) {
                recursionFn(nodes, node);
                returnList.add(node);
            }
        }
        if (returnList.isEmpty() && !nodes.isEmpty()) {
            returnList = nodes;
        }
        return returnList;
    }

    /**
     * 递归列表
     */
    private void recursionFn(List<AiSubsystemNode> list, AiSubsystemNode t) {
        // 得到子节点列表
        List<AiSubsystemNode> childList = getChildList(list, t);
        t.setChildren(childList.stream().map(c -> (com.huidiandian.system.domain.vo.CategoryNode) c)
                .collect(Collectors.toList()));
        for (AiSubsystemNode tChild : childList) {
            if (hasChild(list, tChild)) {
                recursionFn(list, tChild);
            }
        }
    }

    /**
     * 得到子节点列表
     */
    private List<AiSubsystemNode> getChildList(List<AiSubsystemNode> list, AiSubsystemNode t) {
        return list.stream()
                .filter(n -> n.getParentId().equals(t.getId()))
                .collect(Collectors.toList());
    }

    /**
     * 判断是否有子节点
     */
    private boolean hasChild(List<AiSubsystemNode> list, AiSubsystemNode t) {
        return getChildList(list, t).size() > 0;
    }
}
