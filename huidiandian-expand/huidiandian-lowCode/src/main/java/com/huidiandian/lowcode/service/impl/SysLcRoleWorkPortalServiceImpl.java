package com.huidiandian.lowcode.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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
import com.huidiandian.system.service.ISysMenuService;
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
    private static final Pattern TABLE_NAME_PATTERN = Pattern.compile("(lc_[a-zA-Z0-9_]+)");

    @Autowired
    private SysLcRoleWorkPortalMapper portalMapper;

    @Autowired
    private SysLcRoleWorkPortalStatMapper statMapper;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysMenuService menuService;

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

        List<Map<String, Object>> menus = listRoleMenus(roleId);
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

        List<Map<String, Object>> defaultStats = buildDefaultStats(models);

        Map<String, Object> result = new HashMap<>();
        result.put("roleId", roleId);
        result.put("roleName", roleName);
        result.put("portalName", roleName + "工作门户");
        result.put("remark", "生成" + roleName + "角色的通用工作门户，包含快捷菜单、消息提醒、通知公告、指标卡片、主要权限模块数据列表、主要权限模块统计图表等");
        result.put("menus", menus);
        result.put("models", models);
        result.put("quickMenuIds", defaultQuickMenuIds);
        result.put("mainModelIds", defaultModelIds);
        result.put("stats", defaultStats);
        result.put("modelFields", buildModelFieldsMap(models));
        return result;
    }

    private List<Map<String, Object>> listRoleMenus(Long roleId) {
        List<Long> menuIds = menuService.selectMenuListByRoleId(roleId);
        List<Map<String, Object>> menus = new ArrayList<>();
        if (menuIds == null) {
            return menus;
        }
        for (Long menuId : menuIds) {
            SysMenu menu = menuService.selectMenuById(menuId);
            if (menu == null || !"C".equals(menu.getMenuType())) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", menu.getId());
            item.put("menuName", menu.getMenuName());
            item.put("path", menu.getPath());
            item.put("component", menu.getComponent());
            menus.add(item);
        }
        return menus;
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
        // 仍为空时回退全部可用模块，保证配置页可选择
        if (map.isEmpty()) {
            List<SysLcModelTable> all = modelService.selectModelTableList();
            if (all != null) {
                for (SysLcModelTable model : all) {
                    if (model != null && model.getId() != null) {
                        map.put(model.getId(), toModelMap(model));
                    }
                }
            }
        }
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
                    if (col.getColumnName() == null || "2".equals(col.getDelFlag())) {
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

    private List<Map<String, Object>> buildDefaultStats(List<Map<String, Object>> models) {
        List<Map<String, Object>> stats = new ArrayList<>();
        int order = 0;
        for (Map<String, Object> model : models) {
            Long modelId = Long.valueOf(String.valueOf(model.get("id")));
            String modelName = String.valueOf(model.get("moduleName"));
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(modelId);
            if (columns == null) {
                continue;
            }
            for (SysLcModelColumn col : columns) {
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
        RoleWorkPortalConfigDTO dto = selectByRoleId(roleId);
        if (dto == null) {
            throw new ServiceException("请先保存工作门户配置");
        }
        validateConfig(dto);
        return pageGenerator.generate(dto, vueSource);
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
