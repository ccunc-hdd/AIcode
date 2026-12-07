package com.huidiandian.lowcode.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelRole;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcRoleWorkPortal;
import com.huidiandian.lowcode.domain.SysLcRoleWorkPortalStat;
import com.huidiandian.lowcode.dto.RoleWorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcRoleWorkPortalMapper;
import com.huidiandian.lowcode.mapper.SysLcRoleWorkPortalStatMapper;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcRoleWorkPortalService;
import com.huidiandian.lowcode.service.impl.helper.RoleWorkPortalPageGenerator;
import com.huidiandian.system.mapper.SysMenuMapper;
import com.huidiandian.system.service.ISysRoleService;

/**
 * 角色工作门户配置 Service 实现
 */
@Service
public class SysLcRoleWorkPortalServiceImpl implements ISysLcRoleWorkPortalService {

    private static final Set<Integer> QUICK_MENU_ALLOWED = new HashSet<>(Arrays.asList(3, 4, 6, 8, 9));
    private static final Set<String> SELECT_COMPONENT_TYPES = new HashSet<>(Arrays.asList(
            "select", "radio", "checkbox", "checkbox-group", "cascader", "switch", "select-multiple"));
    private static final Set<String> NUMBER_COMPONENT_TYPES = new HashSet<>(Arrays.asList(
            "number", "input-number"));
    /** 统计候选排除：与 LowCodeConstants.SYSTEM_FIELDS 一致（小写比对） */
    private static final Set<String> STAT_EXCLUDED_COLUMNS;
    static {
        Set<String> excluded = new HashSet<>();
        for (String name : LowCodeConstants.SYSTEM_FIELDS) {
            if (name != null) {
                excluded.add(name.toLowerCase());
            }
        }
        STAT_EXCLUDED_COLUMNS = Collections.unmodifiableSet(excluded);
    }
    private static final Pattern TABLE_NAME_PATTERN = Pattern.compile("(lc_[a-zA-Z0-9_]+)");

    /** 是否为不可用于统计分析的系统保留字段 */
    private static boolean isExcludedStatColumn(String columnName) {
        return StringUtils.isEmpty(columnName) || STAT_EXCLUDED_COLUMNS.contains(columnName.trim().toLowerCase());
    }

    @Autowired
    private SysLcRoleWorkPortalMapper portalMapper;

    @Autowired
    private SysLcRoleWorkPortalStatMapper statMapper;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private SysMenuMapper menuMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private ISysLcModelRoleService modelRoleService;

    @Autowired
    private RoleWorkPortalPageGenerator pageGenerator;

    @Override
    public RoleWorkPortalConfigDTO selectByRoleId(Long roleId) {
        SysLcRoleWorkPortal config = portalMapper.selectByRoleId(roleId);
        if (config == null) {
            return null;
        }
        return toDto(config);
    }

    @Override
    public RoleWorkPortalConfigDTO selectById(Long id) {
        SysLcRoleWorkPortal config = portalMapper.selectById(id);
        if (config == null) {
            return null;
        }
        return toDto(config);
    }

    private RoleWorkPortalConfigDTO toDto(SysLcRoleWorkPortal config) {
        RoleWorkPortalConfigDTO dto = new RoleWorkPortalConfigDTO();
        BeanUtils.copyProperties(config, dto);
        dto.setStats(statMapper.selectByPortalId(config.getId()));
        return dto;
    }

    @Override
    public Map<String, Object> buildDefaults(Long roleId) {
        SysRole role = roleService.selectRoleById(roleId);
        if (role == null) {
            throw new ServiceException("角色不存在");
        }
        String roleName = role.getRoleName() == null ? "" : role.getRoleName();

        RoleMenuBundle menuBundle = buildRoleMenuBundle(roleId);
        List<Map<String, Object>> menus = menuBundle.flatMenus;
        List<Long> defaultQuickMenuIds = new ArrayList<>();
        for (int i = 0; i < menus.size() && defaultQuickMenuIds.size() < 9; i++) {
            Object id = menus.get(i).get("id");
            if (id != null) {
                defaultQuickMenuIds.add(Long.valueOf(String.valueOf(id)));
            }
        }
        // 默认数量规范到允许值：优先 9，不足则取最大允许值
        int size = defaultQuickMenuIds.size();
        if (size > 0 && !QUICK_MENU_ALLOWED.contains(size)) {
            int target = 3;
            for (int allowed : Arrays.asList(9, 8, 6, 4, 3)) {
                if (size >= allowed) {
                    target = allowed;
                    break;
                }
            }
            if (size < 3) {
                // 不足 3 个时仍返回全部，前端校验提示
                target = size;
            }
            defaultQuickMenuIds = new ArrayList<>(defaultQuickMenuIds.subList(0, Math.min(target, size)));
        }

        List<Map<String, Object>> models = listRoleModels(roleId, menus);
        List<Long> defaultModelIds = new ArrayList<>();
        for (int i = 0; i < models.size() && defaultModelIds.size() < 3; i++) {
            Object id = models.get(i).get("id");
            if (id != null) {
                defaultModelIds.add(Long.valueOf(String.valueOf(id)));
            }
        }

        // 仅对默认主要模块拉字段/统计，避免全量模块导致 defaults 卡死
        List<Map<String, Object>> modelsForFields = models.size() > 3 ? new ArrayList<>(models.subList(0, 3)) : models;
        List<Map<String, Object>> defaultStats = buildDefaultStats(modelsForFields);
        defaultStats.removeIf(s -> s == null || isExcludedStatColumn(String.valueOf(s.get("columnName"))));

        Map<String, Object> result = new HashMap<>();
        result.put("roleId", roleId);
        result.put("roleName", roleName);
        result.put("portalName", roleName + "工作门户");
        result.put("remark", "生成" + roleName + "角色的通用工作门户，包含快捷菜单、消息提醒、通知公告、指标卡片、主要权限模块数据列表、主要权限模块统计图表等");
        result.put("menus", menus);
        result.put("menuTree", menuBundle.menuTree);
        result.put("models", models);
        result.put("quickMenuIds", defaultQuickMenuIds);
        result.put("mainModelIds", defaultModelIds);
        result.put("stats", defaultStats);
        result.put("modelFields", buildModelFieldsMap(modelsForFields));
        return result;
    }

    /**
     * 一次加载全量菜单，在内存中按角色权限组装树与可选菜单页，避免 N+1 查询卡死。
     * 树节点含目录(M)/菜单(C)；仅菜单页可选（disabled=false）。
     */
    private RoleMenuBundle buildRoleMenuBundle(Long roleId) {
        List<Long> roleMenuIds = menuMapper.selectMenuListByRoleId(roleId, false);
        Set<Long> roleIdSet = new HashSet<>();
        if (roleMenuIds != null) {
            roleIdSet.addAll(roleMenuIds);
        }
        mergeSavedQuickMenuIds(roleIdSet, roleId);

        List<SysMenu> allMenus = menuMapper.selectMenuList(new SysMenu());
        if (allMenus == null) {
            allMenus = Collections.emptyList();
        }
        Map<Long, SysMenu> byId = new LinkedHashMap<>();
        Map<Long, List<SysMenu>> childrenMap = new HashMap<>();
        for (SysMenu menu : allMenus) {
            if (menu == null || menu.getId() == null) {
                continue;
            }
            byId.put(menu.getId(), menu);
            Long parentId = menu.getParentId() == null ? 0L : menu.getParentId();
            childrenMap.computeIfAbsent(parentId, k -> new ArrayList<>()).add(menu);
        }

        Set<Long> includeIds = new LinkedHashSet<>();
        for (Long id : roleIdSet) {
            SysMenu menu = byId.get(id);
            if (menu == null) {
                continue;
            }
            if ("C".equals(menu.getMenuType())) {
                includeIds.add(id);
            } else if ("M".equals(menu.getMenuType())) {
                includeIds.add(id);
                collectDescendantMenuPages(id, childrenMap, includeIds);
            }
        }
        // 补齐祖先目录，保证树可展示
        Set<Long> withAncestors = new LinkedHashSet<>(includeIds);
        for (Long id : includeIds) {
            SysMenu cur = byId.get(id);
            int guard = 0;
            while (cur != null && cur.getParentId() != null && cur.getParentId() != 0L && guard++ < 20) {
                Long pid = cur.getParentId();
                withAncestors.add(pid);
                cur = byId.get(pid);
            }
        }

        List<Map<String, Object>> flatMenus = new ArrayList<>();
        for (Long id : includeIds) {
            SysMenu menu = byId.get(id);
            if (menu != null && "C".equals(menu.getMenuType())) {
                flatMenus.add(toMenuOption(menu));
            }
        }
        List<Map<String, Object>> menuTree = buildMenuTreeNodes(0L, withAncestors, childrenMap);
        return new RoleMenuBundle(flatMenus, menuTree);
    }

    private void collectDescendantMenuPages(Long parentId, Map<Long, List<SysMenu>> childrenMap, Set<Long> includeIds) {
        List<SysMenu> children = childrenMap.get(parentId);
        if (children == null) {
            return;
        }
        for (SysMenu child : children) {
            if (child == null || child.getId() == null) {
                continue;
            }
            if ("C".equals(child.getMenuType())) {
                includeIds.add(child.getId());
            } else if ("M".equals(child.getMenuType())) {
                includeIds.add(child.getId());
                collectDescendantMenuPages(child.getId(), childrenMap, includeIds);
            }
        }
    }

    private List<Map<String, Object>> buildMenuTreeNodes(Long parentId, Set<Long> includeIds,
            Map<Long, List<SysMenu>> childrenMap) {
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<SysMenu> children = childrenMap.get(parentId);
        if (children == null) {
            return nodes;
        }
        for (SysMenu child : children) {
            if (child == null || child.getId() == null || !includeIds.contains(child.getId())) {
                continue;
            }
            if (!"M".equals(child.getMenuType()) && !"C".equals(child.getMenuType())) {
                continue;
            }
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", child.getId());
            node.put("label", StringUtils.isNotEmpty(child.getMenuName()) ? child.getMenuName() : ("菜单" + child.getId()));
            node.put("menuType", child.getMenuType());
            // 仅菜单页可选；目录仅作分类展示
            node.put("disabled", !"C".equals(child.getMenuType()));
            List<Map<String, Object>> sub = buildMenuTreeNodes(child.getId(), includeIds, childrenMap);
            if (!sub.isEmpty()) {
                node.put("children", sub);
            }
            nodes.add(node);
        }
        return nodes;
    }

    private Map<String, Object> toMenuOption(SysMenu menu) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", menu.getId());
        item.put("menuName", StringUtils.isNotEmpty(menu.getMenuName()) ? menu.getMenuName() : ("菜单" + menu.getId()));
        item.put("path", menu.getPath());
        item.put("component", menu.getComponent());
        return item;
    }

    private void mergeSavedQuickMenuIds(Set<Long> roleIdSet, Long roleId) {
        SysLcRoleWorkPortal existing = portalMapper.selectByRoleId(roleId);
        if (existing == null || StringUtils.isEmpty(existing.getQuickMenuIds())) {
            return;
        }
        try {
            JSONArray arr = JSON.parseArray(existing.getQuickMenuIds());
            if (arr == null) {
                return;
            }
            for (int i = 0; i < arr.size(); i++) {
                Long menuId = arr.getLong(i);
                if (menuId != null) {
                    roleIdSet.add(menuId);
                }
            }
        } catch (Exception e) {
            // 忽略非法历史数据
        }
    }

    private static final class RoleMenuBundle {
        private final List<Map<String, Object>> flatMenus;
        private final List<Map<String, Object>> menuTree;

        private RoleMenuBundle(List<Map<String, Object>> flatMenus, List<Map<String, Object>> menuTree) {
            this.flatMenus = flatMenus;
            this.menuTree = menuTree;
        }
    }

    private List<Map<String, Object>> listRoleModels(Long roleId, List<Map<String, Object>> menus) {
        LinkedHashMap<Long, Map<String, Object>> map = new LinkedHashMap<>();
        List<SysLcModelRole> modelRoles = modelRoleService.selectByRoleId(roleId);
        if (modelRoles != null) {
            // 优先：有列表权限的模块
            for (SysLcModelRole mr : modelRoles) {
                if (mr.getModelId() == null) {
                    continue;
                }
                if (mr.getCanList() != null && mr.getCanList() == 0) {
                    continue;
                }
                putModelIfAbsent(map, mr.getModelId());
            }
            // 其次：该角色已分配的任意模块（忽略 canList），避免下拉为空
            if (map.isEmpty()) {
                for (SysLcModelRole mr : modelRoles) {
                    if (mr.getModelId() == null) {
                        continue;
                    }
                    putModelIfAbsent(map, mr.getModelId());
                }
            }
        }
        // 从菜单路径/组件推断模块
        if (menus != null) {
            for (Map<String, Object> menu : menus) {
                String path = String.valueOf(menu.get("path") == null ? "" : menu.get("path"));
                String component = String.valueOf(menu.get("component") == null ? "" : menu.get("component"));
                String tableName = extractTableName(path + "/" + component);
                if (tableName == null) {
                    continue;
                }
                SysLcModelTable model = modelService.getModelTableByTableName(tableName);
                if (model != null) {
                    map.putIfAbsent(model.getId(), toModelMap(model));
                }
            }
        }
        // 仍为空时不回退全库模块：避免 defaults 对全量表拉字段导致卡死；前端已有 listPortalModels 兜底
        return new ArrayList<>(map.values());
    }

    private void putModelIfAbsent(LinkedHashMap<Long, Map<String, Object>> map, Long modelId) {
        if (modelId == null || map.containsKey(modelId)) {
            return;
        }
        SysLcModelTable model = modelService.getModelTableById(modelId);
        if (model != null) {
            map.put(model.getId(), toModelMap(model));
        }
    }

    private Map<String, Object> toModelMap(SysLcModelTable model) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", model.getId());
        m.put("moduleName", model.getModuleName());
        m.put("tableName", model.getTableName());
        return m;
    }

    private String extractTableName(String text) {
        if (StringUtils.isEmpty(text)) {
            return null;
        }
        Matcher matcher = TABLE_NAME_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private Map<Long, Map<String, List<Map<String, Object>>>> buildModelFieldsMap(List<Map<String, Object>> models) {
        Map<Long, Map<String, List<Map<String, Object>>>> result = new LinkedHashMap<>();
        for (Map<String, Object> model : models) {
            Long modelId = Long.valueOf(String.valueOf(model.get("id")));
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(modelId);
            List<Map<String, Object>> selectFields = new ArrayList<>();
            List<Map<String, Object>> numberFields = new ArrayList<>();
            if (columns != null) {
                for (SysLcModelColumn col : columns) {
                    if (col.getColumnName() == null || "2".equals(col.getDelFlag())
                            || isExcludedStatColumn(col.getColumnName())) {
                        continue;
                    }
                    String ct = col.getComponentType() == null ? "" : col.getComponentType();
                    Map<String, Object> field = new LinkedHashMap<>();
                    field.put("columnName", col.getColumnName());
                    field.put("columnComment", col.getColumnComment());
                    field.put("componentType", ct);
                    if (SELECT_COMPONENT_TYPES.contains(ct)) {
                        selectFields.add(field);
                    } else if (NUMBER_COMPONENT_TYPES.contains(ct)
                            || (col.getColumnType() != null && col.getColumnType().toLowerCase().contains("int"))
                            || (col.getColumnType() != null && col.getColumnType().toLowerCase().contains("decimal"))
                            || (col.getColumnType() != null && col.getColumnType().toLowerCase().contains("numeric"))) {
                        numberFields.add(field);
                    }
                }
            }
            Map<String, List<Map<String, Object>>> fields = new HashMap<>();
            fields.put("selectFields", selectFields);
            fields.put("numberFields", numberFields);
            result.put(modelId, fields);
        }
        return result;
    }

    /** 默认统计项上限：分类/数量各优先取有值字段，合计最多 2 条 */
    private static final int DEFAULT_STATS_LIMIT = 2;

    private List<Map<String, Object>> buildDefaultStats(List<Map<String, Object>> models) {
        List<Map<String, Object>> stats = new ArrayList<>();
        int order = 0;
        for (Map<String, Object> model : models) {
            if (stats.size() >= DEFAULT_STATS_LIMIT) {
                break;
            }
            Long modelId = Long.valueOf(String.valueOf(model.get("id")));
            String modelName = String.valueOf(model.get("moduleName"));
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(modelId);
            if (columns == null) {
                continue;
            }
            for (SysLcModelColumn col : columns) {
                if (stats.size() >= DEFAULT_STATS_LIMIT) {
                    break;
                }
                if (col.getColumnName() == null || "2".equals(col.getDelFlag())
                        || isExcludedStatColumn(col.getColumnName())) {
                    continue;
                }
                String ct = col.getComponentType() == null ? "" : col.getComponentType();
                String comment = StringUtils.isNotEmpty(col.getColumnComment()) ? col.getColumnComment() : col.getColumnName();
                if (SELECT_COMPONENT_TYPES.contains(ct)) {
                    Map<String, Object> s = new LinkedHashMap<>();
                    s.put("name", modelName + comment);
                    s.put("remark", modelName + "分类统计" + comment);
                    s.put("modelId", modelId);
                    s.put("statType", "category");
                    s.put("columnName", col.getColumnName());
                    s.put("orderNum", order++);
                    stats.add(s);
                } else if (NUMBER_COMPONENT_TYPES.contains(ct)) {
                    Map<String, Object> s = new LinkedHashMap<>();
                    s.put("name", modelName + comment);
                    s.put("remark", modelName + "数量统计" + comment);
                    s.put("modelId", modelId);
                    s.put("statType", "number");
                    s.put("columnName", col.getColumnName());
                    s.put("orderNum", order++);
                    stats.add(s);
                }
            }
        }
        return stats;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int save(RoleWorkPortalConfigDTO dto) {
        if (dto.getRoleId() == null) {
            throw new ServiceException("角色ID不能为空");
        }
        if (SysRole.isAdmin(dto.getRoleId())) {
            throw new ServiceException("不允许为超级管理员配置工作门户");
        }
        validateConfig(dto);

        SysLcRoleWorkPortal existing = portalMapper.selectByRoleId(dto.getRoleId());
        if (existing == null) {
            dto.setId(IdUtils.getSnowflakeId());
            dto.setCreateBy(SecurityUtils.getUsername());
            dto.setCreateTime(DateUtils.getNowDate());
            if (dto.getStatus() == null) {
                dto.setStatus("0");
            }
            if (dto.getPublishStatus() == null) {
                dto.setPublishStatus("0");
            }
            portalMapper.insert(dto);
        } else {
            dto.setId(existing.getId());
            dto.setPageId(existing.getPageId());
            dto.setMenuId(existing.getMenuId());
            dto.setPublishStatus(existing.getPublishStatus());
            dto.setUpdateBy(SecurityUtils.getUsername());
            dto.setUpdateTime(DateUtils.getNowDate());
            portalMapper.update(dto);
            statMapper.deleteByPortalId(dto.getId());
        }
        saveStats(dto);
        return 1;
    }

    private void validateConfig(RoleWorkPortalConfigDTO dto) {
        if (StringUtils.isEmpty(dto.getPortalName())) {
            throw new ServiceException("工作门户名称不能为空");
        }
        JSONArray quickIds = parseLongArray(dto.getQuickMenuIds());
        if (!QUICK_MENU_ALLOWED.contains(quickIds.size())) {
            throw new ServiceException("快捷菜单数量必须是 3、4、6、8 或 9 个");
        }
        JSONArray modelIds = parseLongArray(dto.getMainModelIds());
        if (modelIds.isEmpty() || modelIds.size() > 3) {
            throw new ServiceException("主要模块至少 1 个、最多 3 个");
        }
        if (dto.getStats() != null) {
            for (SysLcRoleWorkPortalStat stat : dto.getStats()) {
                if (stat.getModelId() == null || StringUtils.isEmpty(stat.getStatType())
                        || StringUtils.isEmpty(stat.getColumnName())) {
                    throw new ServiceException("统计分析需完整选择模块、统计方式和字段");
                }
                if (!"category".equals(stat.getStatType()) && !"number".equals(stat.getStatType())) {
                    throw new ServiceException("统计方式仅支持分类统计或数量统计");
                }
            }
        }
    }

    private JSONArray parseLongArray(String json) {
        if (StringUtils.isEmpty(json)) {
            return new JSONArray();
        }
        try {
            return JSON.parseArray(json);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void saveStats(RoleWorkPortalConfigDTO dto) {
        if (dto.getStats() == null) {
            return;
        }
        int order = 0;
        for (SysLcRoleWorkPortalStat stat : dto.getStats()) {
            stat.setId(IdUtils.getSnowflakeId());
            stat.setPortalId(dto.getId());
            if (stat.getOrderNum() == null) {
                stat.setOrderNum(order);
            }
            order++;
            stat.setCreateBy(SecurityUtils.getUsername());
            stat.setCreateTime(DateUtils.getNowDate());
            statMapper.insert(stat);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generate(Long roleId, String vueSource) throws Exception {
        return generate(roleId, vueSource, LowCodeConstants.TERMINAL_PC);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generate(Long roleId, String vueSource, String terminalType) throws Exception {
        RoleWorkPortalConfigDTO dto = selectByRoleId(roleId);
        if (dto == null) {
            throw new ServiceException("请先保存工作门户配置");
        }
        validateConfig(dto);
        return pageGenerator.generate(dto, vueSource, terminalType);
    }

    @Override
    public Object buildConfigJson(Long roleId) {
        RoleWorkPortalConfigDTO dto = selectByRoleId(roleId);
        if (dto == null) {
            throw new ServiceException("请先保存工作门户配置");
        }
        return pageGenerator.buildConfigJson(dto);
    }
}
