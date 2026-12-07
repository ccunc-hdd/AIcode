package com.huidiandian.ai.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.ai.domain.dto.AiPageDTO;
import com.huidiandian.ai.domain.vo.AiSubsystemNode;
import com.huidiandian.ai.service.IAiSubsystemService;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.PinyinUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcSubsystem;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;
import com.huidiandian.lowcode.mapper.SysLcWorkPortalConfigMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkbenchConfigMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcSubsystemService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;

/**
 * AI 子系统 Service 业务层处理
 *
 * @author antigravity
 * @date 2026-03-16
 */
@Service
public class AiSubsystemServiceImpl implements IAiSubsystemService {

    @Autowired
    private ISysCategoryTreeService sysCategoryTreeService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private ISysLcSubsystemService subsystemService;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired(required = false)
    private SysLcWorkPortalConfigMapper workPortalConfigMapper;

    @Autowired(required = false)
    private SysLcWorkbenchConfigMapper workbenchConfigMapper;

    @Override
    public List<AiSubsystemNode> selectSubsystemTree(SysCategoryTree sysCategoryTree, Long parentId, String nodeType,
            Boolean isLoadPage) {
        // 当 isLoadPage 为 true 且是根节点查询时，检查并自动创建工作门户节点
        if (Boolean.TRUE.equals(isLoadPage) && parentId == null) {
            checkAndCreateWorkPortal();
        }

        // 方案 A: 懒加载模式
        if (parentId != null && nodeType != null) {
            return handleLazyLoad(parentId, nodeType, isLoadPage);
        }

        // 方案 B: 全量树模式
        if (sysCategoryTree.getCategoryType() == null) {
            sysCategoryTree.setCategoryType(LowCodeConstants.CATEGORY_TYPE_MODULE);
        }
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(sysCategoryTree);

        // 1. 获取所有子分类的父分类ID集合，用于内存中快速判断哪些分类有子分类
        Set<Long> parentCategoryIds = list.stream()
                .map(SysCategoryTree::getParentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 2. 一次性获取所有模型的分类ID集合
        List<SysLcModelTable> allModels = sysLcModelService.selectModelTableListWithParam(new SysLcModelTable());
        Set<Long> categoryIdsWithModels = allModels.stream()
                .map(SysLcModelTable::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 3. 如果需要加载页面，一次性获取包含直接页面（非模型页面）的分类ID集合
        Set<Long> categoryIdsWithPages = java.util.Collections.emptySet();
        Set<Long> categoryIdsWithPortalCfg = java.util.Collections.emptySet();
        Set<Long> categoryIdsWithWorkbenchCfg = java.util.Collections.emptySet();
        if (Boolean.TRUE.equals(isLoadPage)) {
            SysLcPageSource pageQuery = new SysLcPageSource();
            pageQuery.setPageType("dynamic");
            pageQuery.setStatus(LowCodeConstants.STATUS_NORMAL);
            List<SysLcPageSource> allPages = dynamicPageService.selectSourceList(pageQuery);
            if (allPages != null) {
                categoryIdsWithPages = allPages.stream()
                        .filter(p -> p.getModelId() == null)
                        .map(SysLcPageSource::getPageCategory)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
            }
            categoryIdsWithPortalCfg = loadCategoryIdsWithUnboundPortalConfig();
            categoryIdsWithWorkbenchCfg = loadCategoryIdsWithUnboundWorkbenchConfig();
        }

        final Set<Long> finalCategoryIdsWithPages = categoryIdsWithPages;
        final Set<Long> finalCategoryIdsWithPortalCfg = categoryIdsWithPortalCfg;
        final Set<Long> finalCategoryIdsWithWorkbenchCfg = categoryIdsWithWorkbenchCfg;
        List<SysLcModelTable> modelList = Boolean.TRUE.equals(isLoadPage) ? new ArrayList<>() : allModels;

        // 1.5 获取所有子系统的项目需求并建立映射
        List<SysLcSubsystem> allSubsystems = subsystemService.selectSysLcSubsystemList(new SysLcSubsystem());
        Map<Long, String> requirementsMap = allSubsystems.stream()
                .filter(sub -> sub.getCategoryId() != null && sub.getProjectRequirement() != null)
                .collect(Collectors.toMap(SysLcSubsystem::getCategoryId, SysLcSubsystem::getProjectRequirement, (v1, v2) -> v1));

        List<AiSubsystemNode> nodeList = new ArrayList<>();
        // 转换分类节点
        list.stream()
                .filter(cat -> cat.getParentId() != null && cat.getParentId() != 0)
                .forEach(cat -> {
                    AiSubsystemNode node = new AiSubsystemNode(cat);
                    boolean hasChildren = parentCategoryIds.contains(cat.getId())
                            || categoryIdsWithModels.contains(cat.getId())
                            || finalCategoryIdsWithPages.contains(cat.getId())
                            || finalCategoryIdsWithPortalCfg.contains(cat.getId())
                            || finalCategoryIdsWithWorkbenchCfg.contains(cat.getId());
                    node.setHasChildren(hasChildren);
                    node.setRequirements(requirementsMap.get(cat.getId()));
                    nodeList.add(node);
                });

        // 转换模型节点
        modelList.stream()
                .filter(model -> model.getCategoryId() != null)
                .forEach(model -> {
                    AiSubsystemNode node = new AiSubsystemNode(model);
                    node.setHasChildren(Boolean.TRUE.equals(isLoadPage));
                    nodeList.add(node);
                });

        List<AiSubsystemNode> treeList = buildAiSubsystemTree(nodeList, isLoadPage);
        return treeList;
    }

    private List<AiSubsystemNode> handleLazyLoad(Long parentId, String nodeType, Boolean isLoadPage) {
        List<AiSubsystemNode> children = new ArrayList<>();
        if (LowCodeConstants.NODE_TYPE_SUBSYSTEM.equals(nodeType)) {
            // 1. 加载子分类
            SysCategoryTree catQuery = new SysCategoryTree();
            catQuery.setParentId(parentId);
            catQuery.setCategoryType(LowCodeConstants.CATEGORY_TYPE_MODULE);
            List<SysCategoryTree> subCats = sysCategoryTreeService.selectSysCategoryTreeList(catQuery);

            // 获取子分类的父分类ID集合，用于内存中快速判断哪些子分类还有下一级子分类
            Set<Long> subCatParentIds = subCats.stream()
                    .map(SysCategoryTree::getParentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            // 获取所有模型的分类ID集合
            List<SysLcModelTable> allModels = sysLcModelService.selectModelTableListWithParam(new SysLcModelTable());
            Set<Long> categoryIdsWithModels = allModels.stream()
                    .map(SysLcModelTable::getCategoryId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            // 如果需要加载页面，获取分类和模型下是否包含页面关联的分类ID及模型ID集合
            Set<Long> categoryIdsWithPages = java.util.Collections.emptySet();
            Set<Long> modelIdsWithPages = java.util.Collections.emptySet();
            Set<Long> categoryIdsWithPortalCfg = java.util.Collections.emptySet();
            Set<Long> categoryIdsWithWorkbenchCfg = java.util.Collections.emptySet();
            if (Boolean.TRUE.equals(isLoadPage)) {
                SysLcPageSource pageQuery = new SysLcPageSource();
                pageQuery.setPageType("dynamic");
                pageQuery.setStatus(LowCodeConstants.STATUS_NORMAL);
                List<SysLcPageSource> allPages = dynamicPageService.selectSourceList(pageQuery);
                if (allPages != null) {
                    categoryIdsWithPages = allPages.stream()
                            .filter(p -> p.getModelId() == null)
                            .map(SysLcPageSource::getPageCategory)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toSet());
                    modelIdsWithPages = allPages.stream()
                            .map(SysLcPageSource::getModelId)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toSet());
                }
                categoryIdsWithPortalCfg = loadCategoryIdsWithUnboundPortalConfig();
                categoryIdsWithWorkbenchCfg = loadCategoryIdsWithUnboundWorkbenchConfig();
            }

            final Set<Long> finalCategoryIdsWithPages = categoryIdsWithPages;
            final Set<Long> finalModelIdsWithPages = modelIdsWithPages;
            final Set<Long> finalCategoryIdsWithPortalCfg = categoryIdsWithPortalCfg;
            final Set<Long> finalCategoryIdsWithWorkbenchCfg = categoryIdsWithWorkbenchCfg;

            List<SysLcSubsystem> allSubsystems = subsystemService.selectSysLcSubsystemList(new SysLcSubsystem());
            Map<Long, String> requirementsMap = allSubsystems.stream()
                    .filter(sub -> sub.getCategoryId() != null && sub.getProjectRequirement() != null)
                    .collect(Collectors.toMap(SysLcSubsystem::getCategoryId, SysLcSubsystem::getProjectRequirement, (v1, v2) -> v1));

            List<AiSubsystemNode> catNodes = subCats.stream()
                    .filter(cat -> !Objects.equals(cat.getId(), parentId))
                    .map(cat -> {
                        AiSubsystemNode node = new AiSubsystemNode(cat);
                        boolean hasChildren = subCatParentIds.contains(cat.getId())
                                || categoryIdsWithModels.contains(cat.getId())
                                || finalCategoryIdsWithPages.contains(cat.getId())
                                || finalCategoryIdsWithPortalCfg.contains(cat.getId())
                                || finalCategoryIdsWithWorkbenchCfg.contains(cat.getId());
                        node.setHasChildren(hasChildren);
                        node.setRequirements(requirementsMap.get(cat.getId()));
                        return node;
                    }).collect(Collectors.toList());
            children.addAll(catNodes);

            // 2. 加载分类下的模型节点
            SysLcModelTable modelQuery = new SysLcModelTable();
            modelQuery.setCategoryId(parentId);
            List<AiSubsystemNode> modelNodes = sysLcModelService.selectModelTableListWithParam(modelQuery).stream()
                    .map(model -> {
                        AiSubsystemNode node = new AiSubsystemNode(model);
                        // 未生成页面的工作台已挂到子系统下，模块节点仅看页面
                        node.setHasChildren(
                                Boolean.TRUE.equals(isLoadPage)
                                        && finalModelIdsWithPages.contains(model.getId()));
                        return node;
                    }).collect(Collectors.toList());
            children.addAll(modelNodes);

            // 3. 加载分类下的页面节点 (直接归属于分类的页面)
            if (Boolean.TRUE.equals(isLoadPage)) {
                SysLcPageSource pageQuery = new SysLcPageSource();
                pageQuery.setPageCategory(parentId);
                pageQuery.setPageType("dynamic"); // 只加载动态页面
                pageQuery.setStatus(LowCodeConstants.STATUS_NORMAL);
                pageQuery.getParams().put("modelIdIsNull", true); // 在 SQL 中过滤未关联模型的页面
                children.addAll(fetchAndMapPageNodes(pageQuery));
                // 4. 尚未生成页面的通用工作门户/工作台配置，挂到子系统下便于「配置」入口可见
                children.addAll(buildUnboundPortalConfigNodes(parentId));
                children.addAll(buildUnboundWorkbenchConfigNodesForCategory(parentId));
            }
        } else if (LowCodeConstants.NODE_TYPE_MODULE.equals(nodeType) && Boolean.TRUE.equals(isLoadPage)) {
            // 加载模型下的页面（未绑定工作台配置已挂到所属子系统，避免重复）
            SysLcPageSource sourceQuery = new SysLcPageSource();
            sourceQuery.setModelId(parentId);
            sourceQuery.setPageType("dynamic"); // 只加载动态页面
            sourceQuery.setStatus(LowCodeConstants.STATUS_NORMAL);
            children.addAll(fetchAndMapPageNodes(sourceQuery));
        }
        return children;
    }

    /**
     * 批量抓取页面并映射多端状态 (避免 N+1 查询)
     */
    private List<AiSubsystemNode> fetchAndMapPageNodes(SysLcPageSource query) {
        // 1. 一次性查询当前目录下所有端的页面数据
        List<SysLcPageSource> allTerminalPages = dynamicPageService.selectSourceList(query);
        if (allTerminalPages == null || allTerminalPages.isEmpty()) {
            return new ArrayList<>();
        }

        // 2. 提取手机端编辑状态 Map [pageCode -> hasSource]
        Map<String, Boolean> mobileEditMap = allTerminalPages.stream()
                .filter(p -> LowCodeConstants.TERMINAL_MOBILE.equals(p.getTerminalType()))
                .collect(Collectors.toMap(
                        SysLcPageSource::getPageCode,
                        p -> StringUtils.isNotEmpty(p.getVueSource()),
                        (v1, v2) -> v1));

        // 3. 构建以 PC 端为主体的节点列表，并合并状态
        List<AiSubsystemNode> nodes = allTerminalPages.stream()
                .filter(p -> LowCodeConstants.TERMINAL_PC.equals(p.getTerminalType()))
                .map(source -> {
                    AiSubsystemNode node = new AiSubsystemNode(source);
                    node.setHasChildren(false);
                    // 从内存 Map 中高效获取移动端状态
                    node.setMobileEdit(mobileEditMap.getOrDefault(source.getPageCode(), false));
                    return node;
                }).collect(Collectors.toList());

        // 4. 回填由通用工作门户/工作台配置生成的页面 → 配置修改入口
        bindConfigIdsToPageNodes(nodes);
        return nodes;
    }

    /**
     * 按配置表 page_id 关联，标记页面节点对应的门户/工作台配置 ID。
     */
    private void bindConfigIdsToPageNodes(List<AiSubsystemNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        List<Long> pageIds = nodes.stream()
                .map(AiSubsystemNode::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (pageIds.isEmpty()) {
            return;
        }
        Map<Long, Long> portalConfigByPage = new HashMap<>();
        Map<Long, Long> workbenchConfigByPage = new HashMap<>();
        try {
            if (workPortalConfigMapper != null) {
                List<SysLcWorkPortalConfig> portals = workPortalConfigMapper.selectByPageIds(pageIds);
                if (portals != null) {
                    for (SysLcWorkPortalConfig c : portals) {
                        if (c != null && c.getPageId() != null && c.getId() != null) {
                            portalConfigByPage.put(c.getPageId(), c.getId());
                        }
                    }
                }
            }
            if (workbenchConfigMapper != null) {
                List<SysLcWorkbenchConfig> workbenches = workbenchConfigMapper.selectByPageIds(pageIds);
                if (workbenches != null) {
                    for (SysLcWorkbenchConfig c : workbenches) {
                        if (c != null && c.getPageId() != null && c.getId() != null) {
                            workbenchConfigByPage.put(c.getPageId(), c.getId());
                        }
                    }
                }
            }
        } catch (Exception e) {
            // 配置模块不可用时不影响页面树加载
            return;
        }
        if (portalConfigByPage.isEmpty() && workbenchConfigByPage.isEmpty()) {
            return;
        }
        for (AiSubsystemNode node : nodes) {
            if (node.getId() == null) {
                continue;
            }
            Long portalCfgId = portalConfigByPage.get(node.getId());
            if (portalCfgId != null) {
                node.setWorkPortalConfigId(portalCfgId);
            }
            Long wbCfgId = workbenchConfigByPage.get(node.getId());
            if (wbCfgId != null) {
                node.setWorkbenchConfigId(wbCfgId);
            }
        }
    }

    /** 存在尚未生成页面的门户配置的子系统 ID */
    private Set<Long> loadCategoryIdsWithUnboundPortalConfig() {
        if (workPortalConfigMapper == null) {
            return java.util.Collections.emptySet();
        }
        try {
            List<SysLcWorkPortalConfig> list = workPortalConfigMapper.selectList(new SysLcWorkPortalConfig());
            if (list == null || list.isEmpty()) {
                return java.util.Collections.emptySet();
            }
            return list.stream()
                    .filter(c -> c != null && c.getPageId() == null && c.getCategoryId() != null)
                    .map(SysLcWorkPortalConfig::getCategoryId)
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            return java.util.Collections.emptySet();
        }
    }

    /**
     * 存在尚未生成页面的工作台配置的子系统 ID（经主模块 categoryId 反查）。
     */
    private Set<Long> loadCategoryIdsWithUnboundWorkbenchConfig() {
        if (workbenchConfigMapper == null) {
            return java.util.Collections.emptySet();
        }
        try {
            List<SysLcWorkbenchConfig> list = workbenchConfigMapper.selectList(new SysLcWorkbenchConfig());
            if (list == null || list.isEmpty()) {
                return java.util.Collections.emptySet();
            }
            Set<Long> modelIds = list.stream()
                    .filter(c -> c != null && c.getPageId() == null && c.getMainModelId() != null)
                    .map(SysLcWorkbenchConfig::getMainModelId)
                    .collect(Collectors.toSet());
            if (modelIds.isEmpty()) {
                return java.util.Collections.emptySet();
            }
            List<SysLcModelTable> allModels = sysLcModelService.selectModelTableListWithParam(new SysLcModelTable());
            if (allModels == null || allModels.isEmpty()) {
                return java.util.Collections.emptySet();
            }
            return allModels.stream()
                    .filter(m -> m != null && m.getId() != null && modelIds.contains(m.getId()) && m.getCategoryId() != null)
                    .map(SysLcModelTable::getCategoryId)
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            return java.util.Collections.emptySet();
        }
    }

    /** 子系统下：尚未绑定页面的门户配置节点 */
    private List<AiSubsystemNode> buildUnboundPortalConfigNodes(Long categoryId) {
        List<AiSubsystemNode> result = new ArrayList<>();
        if (categoryId == null || workPortalConfigMapper == null) {
            return result;
        }
        try {
            SysLcWorkPortalConfig query = new SysLcWorkPortalConfig();
            query.setCategoryId(categoryId);
            List<SysLcWorkPortalConfig> list = workPortalConfigMapper.selectList(query);
            if (list == null) {
                return result;
            }
            for (SysLcWorkPortalConfig c : list) {
                if (c == null || c.getId() == null || c.getPageId() != null) {
                    continue;
                }
                AiSubsystemNode node = new AiSubsystemNode();
                node.setId(c.getId());
                node.setLabel(c.getPortalName());
                node.setParentId(categoryId);
                node.setNodeType(LowCodeConstants.NODE_TYPE_PAGE);
                node.setModule(false);
                node.setHasChildren(false);
                node.setEdit(false);
                node.setMobileEdit(false);
                node.setWorkPortalConfigId(c.getId());
                node.setTableName("wp_cfg_" + c.getId());
                node.setTableComment("通用工作门户配置（未生成页面）");
                result.add(node);
            }
        } catch (Exception e) {
            // ignore
        }
        return result;
    }

    /**
     * 子系统下：尚未绑定页面、且主模块属于该子系统的工作台配置节点。
     * 与门户同级展示，便于「门户工作台」推荐后立刻可见。
     */
    private List<AiSubsystemNode> buildUnboundWorkbenchConfigNodesForCategory(Long categoryId) {
        List<AiSubsystemNode> result = new ArrayList<>();
        if (categoryId == null || workbenchConfigMapper == null) {
            return result;
        }
        try {
            SysLcModelTable modelQuery = new SysLcModelTable();
            modelQuery.setCategoryId(categoryId);
            List<SysLcModelTable> models = sysLcModelService.selectModelTableListWithParam(modelQuery);
            if (models == null || models.isEmpty()) {
                return result;
            }
            Set<Long> modelIds = models.stream()
                    .map(SysLcModelTable::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            if (modelIds.isEmpty()) {
                return result;
            }
            List<SysLcWorkbenchConfig> list = workbenchConfigMapper.selectList(new SysLcWorkbenchConfig());
            if (list == null) {
                return result;
            }
            for (SysLcWorkbenchConfig c : list) {
                if (c == null || c.getId() == null || c.getPageId() != null) {
                    continue;
                }
                if (c.getMainModelId() == null || !modelIds.contains(c.getMainModelId())) {
                    continue;
                }
                AiSubsystemNode node = new AiSubsystemNode();
                node.setId(c.getId());
                node.setLabel(c.getWorkbenchName());
                node.setParentId(categoryId);
                node.setNodeType(LowCodeConstants.NODE_TYPE_PAGE);
                node.setModule(false);
                node.setModelId(c.getMainModelId());
                node.setHasChildren(false);
                node.setEdit(false);
                node.setMobileEdit(false);
                node.setWorkbenchConfigId(c.getId());
                node.setTableName("wb_cfg_" + c.getId());
                node.setTableComment("通用工作台配置（未生成页面）");
                result.add(node);
            }
        } catch (Exception e) {
            // ignore
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createPages(List<AiPageDTO> pages, Long nodeId, String type) {
        int successCount = 0;
        long timestamp = System.currentTimeMillis();
        for (int i = 0; i < pages.size(); i++) {
            AiPageDTO page = pages.get(i);
            // 默认创建电脑端
            boolean result = createTemplate(page, nodeId, type, timestamp, i);
            if (result) {
                successCount++;
            }
        }
        return successCount;
    }

    /**
     * 创建页面模板对象
     */
    private boolean createTemplate(AiPageDTO page, Long nodeId, String type, long timestamp, int index) {
        SysLcPageSource pageSource = new SysLcPageSource();

        pageSource.setPageName(page.getName());
        pageSource.setPageDescription(page.getContent());
        pageSource.setPageType("dynamic");

        // 编码增加终端后缀，配合 Pinyin 发音首字母，确保 page_code 全局唯一
        String initials = PinyinUtils.getStrFirstSpell(page.getName());
        pageSource.setPageCode(initials + "_" + (timestamp % 10000) + "_" + index);

        pageSource.setStatus(LowCodeConstants.STATUS_NORMAL);

        // 1. 处理页面功能类型
        mapPageFunctionType(page, pageSource);

        // 2. 处理所属层级：优先匹配 level="模块" 的关联逻辑
        if (LowCodeConstants.TYPE_SYS.equals(type)) {
            if (StringUtils.isNotEmpty(page.getBelong()) && LowCodeConstants.LEVEL_MODULE.equals(page.getLevel())) {
                SysLcModelTable modelQuery = new SysLcModelTable();
                modelQuery.setModuleName(page.getBelong());
                List<SysLcModelTable> models = sysLcModelService.selectModelTableListWithParam(modelQuery);
                if (models != null && !models.isEmpty()) {
                    // 如果系统识别到了该模块，则强行绑定到该模块
                    SysLcModelTable relateModule = models.get(0);
                    pageSource.setModelId(relateModule.getId());
                    pageSource.setPageCategory(relateModule.getCategoryId());
                } else {
                    // 绑定到默认节点（子系统节点）
                    pageSource.setPageCategory(nodeId);
                }
            } else {
                pageSource.setPageCategory(nodeId);
            }
        } else if (LowCodeConstants.TYPE_MODULE.equals(type)) {
            pageSource.setModelId(nodeId);
            SysLcModelTable model = sysLcModelService.getModelTableById(nodeId);
            if (model != null) {
                pageSource.setPageCategory(model.getCategoryId());
            }
        }

        // 处理 mapHierarchy 无法覆盖到的情况（例如 level/belong 为空时）后的逻辑
        return dynamicPageService.saveSource(pageSource) > 0;
    }

    private void mapPageFunctionType(AiPageDTO page, SysLcPageSource pageSource) {
        if (StringUtils.isEmpty(page.getType())) {
            return;
        }
        String typeValue = null;
        String type = page.getType();
        if (type.contains("门户")) {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_PORTAL;
        } else if (type.contains("角色")) {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_BUSINESS_ROLE;
        } else if (type.contains("可视化") || type.contains("统计") || type.contains("分析")) {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_DATA_VISUALIZATION;
        } else if (type.contains("审批") || type.contains("流程")) {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_FLOW_AUDIT;
        } else if (type.contains("详情")) {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_DATA_DETAIL;
        } else if (type.contains("工作台")) {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_WORKBENCH;
        } else {
            typeValue = LowCodeConstants.PAGE_FUNC_NODE_MANAGE;
        }

        if (typeValue != null) {
            final String finalTypeValue = typeValue;
            SysCategoryTree typeQuery = new SysCategoryTree();
            typeQuery.setCategoryType(LowCodeConstants.CATEGORY_TYPE_PAGE_FUNC);
            List<SysCategoryTree> types = sysCategoryTreeService.selectSysCategoryTreeList(typeQuery).stream()
                    .filter(t -> t.getParentId() != null && t.getParentId() != 0L)
                    .filter(t -> finalTypeValue.equals(t.getNodeValue()))
                    .collect(Collectors.toList());
            if (types != null && !types.isEmpty()) {
                pageSource.setPageFunctionType(types.get(0).getId());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateNodes(List<AiSubsystemNode> nodes) {
        Map<Long, Long> tempIdMap = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);

        for (AiSubsystemNode node : nodes) {
            String name = Optional.ofNullable(node.getLabel()).map(String::trim).orElse("");
            if (name.isEmpty()) {
                continue;
            }

            Long parentId = node.getParentId();
            if (parentId != null && tempIdMap.containsKey(parentId)) {
                parentId = tempIdMap.get(parentId);
            }

            Long savedId;
            if (node.getId() == null) {
                savedId = handleNodeAddition(node, name, parentId);
            } else {
                savedId = handleNodeUpdate(node, name, parentId);
            }

            if (node.getTempId() != null && savedId != null) {
                tempIdMap.put(node.getTempId(), savedId);
            }
        }
    }

    private Long handleNodeAddition(AiSubsystemNode node, String name, Long parentId) {
        if (LowCodeConstants.NODE_TYPE_MODULE.equals(node.getNodeType())) {
            SysLcModelTable model = new SysLcModelTable();
            model.setModuleName(name);
            model.setTableComment(name);
            model.setCategoryId(parentId);
            model.setOrderNum(getModelOrderNum(node.getSort(), parentId));
            sysLcModelService.insertModelTable(model);
            Long savedId = model.getId();

            SysLcSubsystem query = new SysLcSubsystem();
            query.setCategoryId(parentId);
            List<SysLcSubsystem> subs = subsystemService.selectSysLcSubsystemList(query);
            if (subs != null && !subs.isEmpty()) {
                SysLcSubsystem sub = subs.get(0);
                String fm = sub.getFunctionalModule();
                sub.setFunctionalModule(StringUtils.isEmpty(fm) ? String.valueOf(savedId) : fm + "," + savedId);
                subsystemService.updateSysLcSubsystem(sub);
            }
            return savedId;
        } else {
            SysCategoryTree cat = new SysCategoryTree();
            cat.setNodeName(name);
            cat.setParentId(parentId);
            cat.setCategoryType(LowCodeConstants.CATEGORY_TYPE_MODULE);
            cat.setOrderNum(node.getSort());
            sysCategoryTreeService.insertSysCategoryTree(cat);
            Long savedId = cat.getId();

            SysLcSubsystem sub = new SysLcSubsystem();
            sub.setSubsystemName(name);
            sub.setCategoryId(savedId);
            if (StringUtils.isNotEmpty(node.getRequirements())) {
                sub.setProjectRequirement(node.getRequirements());
            }
            sub.setStatus(LowCodeConstants.STATUS_NORMAL);
            subsystemService.insertSysLcSubsystem(sub);
            return savedId;
        }
    }

    private Long handleNodeUpdate(AiSubsystemNode node, String name, Long parentId) {
        if (LowCodeConstants.NODE_TYPE_MODULE.equals(node.getNodeType())) {
            SysLcModelTable model = new SysLcModelTable();
            model.setId(node.getId());
            model.setModuleName(name);
            model.setCategoryId(parentId);
            model.setOrderNum(getModelOrderNum(node.getSort(), parentId));
            sysLcModelService.updateModelTable(model);
        } else {
            SysCategoryTree cat = new SysCategoryTree();
            cat.setId(node.getId());
            cat.setNodeName(name);
            cat.setParentId(parentId);
            cat.setOrderNum(node.getSort());
            cat.setNodeValue(node.getValue());
            sysCategoryTreeService.updateSysCategoryTree(cat);

            SysLcSubsystem query = new SysLcSubsystem();
            query.setCategoryId(node.getId());
            List<SysLcSubsystem> subs = subsystemService.selectSysLcSubsystemList(query);
            if (subs != null && !subs.isEmpty()) {
                SysLcSubsystem sub = subs.get(0);
                sub.setSubsystemName(name);
                if (StringUtils.isNotEmpty(node.getRequirements())) {
                    sub.setProjectRequirement(node.getRequirements());
                }
                subsystemService.updateSysLcSubsystem(sub);
            }
        }
        return node.getId();
    }

    private List<AiSubsystemNode> buildAiSubsystemTree(List<AiSubsystemNode> nodes, Boolean isLoadPage) {
        List<AiSubsystemNode> returnList = new ArrayList<>();
        Set<Long> idSet = nodes.stream().map(AiSubsystemNode::getId).collect(Collectors.toSet());
        for (AiSubsystemNode node : nodes) {
            if (!idSet.contains(node.getParentId())) {
                if (!Boolean.TRUE.equals(isLoadPage)) {
                    recursionFn(nodes, node);
                }
                returnList.add(node);
            }
        }
        return returnList.isEmpty() ? nodes : returnList;
    }

    private void recursionFn(List<AiSubsystemNode> list, AiSubsystemNode t) {
        List<AiSubsystemNode> childList = getChildList(list, t);
        t.setChildren(new ArrayList<>(childList));
        for (AiSubsystemNode tChild : childList) {
            recursionFn(list, tChild);
        }
    }

    private List<AiSubsystemNode> getChildList(List<AiSubsystemNode> list, AiSubsystemNode t) {
        return list.stream()
                .filter(n -> Objects.equals(n.getParentId(), t.getId()))
                .collect(Collectors.toList());
    }

    /**
     * 获取模型节点的排序号。如果传入的 sort 为空，则取当前分类下已有模型的最大排序号 + 1
     * 
     * @param inputSort  传入的排序号
     * @param categoryId 当前分类ID
     * @return 最终确定的排序号
     */
    private Integer getModelOrderNum(Integer inputSort, Long categoryId) {
        if (inputSort != null) {
            return inputSort;
        }

        SysLcModelTable queryParam = new SysLcModelTable();
        queryParam.setCategoryId(categoryId);
        List<SysLcModelTable> existingModels = sysLcModelService.selectModelTableListWithParam(queryParam);
        int maxSort = 0;
        if (existingModels != null) {
            maxSort = existingModels.stream()
                    .map(SysLcModelTable::getOrderNum)
                    .filter(Objects::nonNull)
                    .max(Integer::compareTo)
                    .orElse(0);
        }
        return maxSort + 1;
    }

    /**
     * 检查并自动创建工作门户节点
     */
    private void checkAndCreateWorkPortal() {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(LowCodeConstants.CATEGORY_TYPE_MODULE);
        List<SysCategoryTree> list = sysCategoryTreeService.selectSysCategoryTreeList(query);
        boolean workPortalExists = false;
        if (list != null) {
            workPortalExists = list.stream()
                    .anyMatch(cat -> "work_portal".equals(cat.getNodeValue()));
        }

        if (workPortalExists) {
            return; // 工作门户已存在，无需创建
        } else {
            // 获取 module_type_root 节点的 ID 作为父节点
            Long parentId = 0L;
            SysCategoryTree rootQuery = new SysCategoryTree();
            rootQuery.setNodeValue("module_type_root");
            List<SysCategoryTree> roots = sysCategoryTreeService.selectSysCategoryTreeList(rootQuery);
            if (roots != null && !roots.isEmpty()) {
                parentId = roots.get(0).getId();
            }

            SysCategoryTree workPortal = new SysCategoryTree();
            workPortal.setNodeName("工作门户");
            workPortal.setNodeValue("work_portal");
            workPortal.setCategoryType(LowCodeConstants.CATEGORY_TYPE_MODULE);
            workPortal.setParentId(parentId);
            workPortal.setOrderNum(-1);
            sysCategoryTreeService.insertSysCategoryTree(workPortal);
        }
    }
}
