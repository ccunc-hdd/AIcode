package com.huidiandian.lowcode.service.impl;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcRefIndex;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.mapper.SysLcRefIndexMapper;
import com.huidiandian.lowcode.service.ISysLcImpactService;

/**
 * 引用查询（Impact Query）业务实现。
 */
@Service
public class SysLcImpactServiceImpl implements ISysLcImpactService {
    private static final String TYPE_MODEL = "model";
    private static final String TYPE_COLUMN = "column";
    private static final String TYPE_DATA_SERVICE = "data_service";
    private static final String TYPE_PAGE = "page";
    private static final String TYPE_MENU = "menu";
    private static final String TYPE_ROLE = "role";
    private static final String TYPE_AGENT = "agent";
    private static final Set<String> OBJECT_TYPES = new HashSet<>(Arrays.asList(
            TYPE_MODEL, TYPE_COLUMN, TYPE_DATA_SERVICE, TYPE_PAGE, TYPE_MENU, TYPE_ROLE, TYPE_AGENT));
    private static final Pattern TABLE_PATTERN = Pattern.compile(
            "(?i)\\b(?:from|join|update|into)\\s+((?:`?[a-z0-9_]+`?\\.)?`?[a-z_][a-z0-9_]*`?)");
    private static final Pattern SQL_COMMENT_PATTERN = Pattern.compile(
            "(?s)/\\*.*?\\*/|--[^\\r\\n]*");
    private static final Pattern DYNAMIC_SQL_PATTERN = Pattern.compile(
            "(?i)(\\$\\s*\\{|<\\s*(?:script|if|foreach|choose|when|otherwise)\\b)");
    private static final int BATCH_SIZE = 500;

    @Autowired
    private SysLcRefIndexMapper refIndexMapper;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcPageRegistryMapper pageRegistryMapper;

    @Autowired
    private SysLcModelTableMapper modelTableMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> rebuildAll() {
        List<SysLcDataService> services = dataServiceMapper.selectSysLcDataServiceList(new SysLcDataService());
        List<SysLcPageSource> pages = pageSourceMapper.selectList(new SysLcPageSource());
        List<SysLcModelTable> models = modelTableMapper.selectList();
        List<Map<String, Object>> columns = refIndexMapper.selectModelColumns();
        Map<String, SysLcRefIndex> indexes = new LinkedHashMap<>();

        for (SysLcDataService service : services) {
            scanDataService(service, pages, models, columns, indexes);
        }
        for (SysLcPageSource page : pages) {
            scanPage(page, services, models, columns, indexes);
        }
        scanMenus(indexes);
        scanRoles(indexes);
        scanAgents(indexes);

        refIndexMapper.deleteAll();
        insertIndexes(indexes.values());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("indexCount", indexes.size());
        result.put("dataServiceCount", services.size());
        result.put("pageCount", pages.size());
        result.put("warnings", collectDynamicSqlWarnings(services));
        return result;
    }

    @Override
    public Map<String, Object> query(String type, String key, Integer depth) {
        Map<String, String> root = new LinkedHashMap<>();
        root.put("type", type);
        root.put("key", key);
        return doQuery(Collections.singletonList(root), depth);
    }

    @Override
    public Map<String, Object> queryBatch(List<Map<String, String>> roots, Integer depth) {
        if (roots == null || roots.isEmpty()) {
            throw new ServiceException("查询根对象不能为空");
        }
        return doQuery(roots, depth);
    }

    @Override
    public void refreshByRef(String refType, String refKey) {
        if (StringUtils.isEmpty(refKey)) {
            return;
        }
        Map<String, SysLcRefIndex> indexes = new LinkedHashMap<>();
        if (TYPE_DATA_SERVICE.equals(refType)) {
            SysLcDataService service = dataServiceMapper.selectSysLcDataServiceByCode(refKey);
            if (service != null) {
                scanDataService(service,
                        pageSourceMapper.selectList(new SysLcPageSource()),
                        modelTableMapper.selectList(),
                        refIndexMapper.selectModelColumns(), indexes);
            }
        } else if (TYPE_PAGE.equals(refType)) {
            SysLcPageSource query = new SysLcPageSource();
            query.setPageCode(refKey);
            List<SysLcPageSource> pages = pageSourceMapper.selectList(query);
            List<SysLcDataService> services = dataServiceMapper.selectSysLcDataServiceList(new SysLcDataService());
            List<SysLcModelTable> models = modelTableMapper.selectList();
            List<Map<String, Object>> columns = refIndexMapper.selectModelColumns();
            for (SysLcPageSource page : pages) {
                scanPage(page, services, models, columns, indexes);
            }
            scanMenus(refKey, indexes);
            scanAgents(refKey, indexes);
        } else {
            throw new ServiceException("暂不支持的引用方类型：" + refType);
        }
        refIndexMapper.deleteByRef(refType, refKey);
        refIndexMapper.deleteByObject(refType, refKey);
        insertIndexes(indexes.values());
    }

    private Map<String, Object> doQuery(List<Map<String, String>> roots, Integer depth) {
        boolean includeTransitive = depth != null && depth > 1;
        List<Map<String, String>> validRoots = new ArrayList<>();
        Map<String, Map<String, Object>> direct = new LinkedHashMap<>();
        Map<String, Map<String, Object>> transitive = new LinkedHashMap<>();
        Set<String> visited = new HashSet<>();
        Deque<ImpactNode> queue = new ArrayDeque<>();

        for (Map<String, String> root : roots) {
            String type = root == null ? null : root.get("type");
            String key = root == null ? null : root.get("key");
            type = type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
            key = key == null ? "" : key.trim();
            if (!OBJECT_TYPES.contains(type) || StringUtils.isEmpty(key)) {
                throw new ServiceException("根对象类型或标识不合法");
            }
            Map<String, String> validRoot = new LinkedHashMap<>();
            validRoot.put("type", type);
            validRoot.put("key", key);
            validRoots.add(validRoot);
            visited.add(nodeId(type, key));

            for (SysLcRefIndex row : refIndexMapper.selectByRef(type, key)) {
                addQueryNode(direct, row, true, 1);
            }
            for (SysLcRefIndex row : refIndexMapper.selectByObject(type, key)) {
                ImpactNode node = addQueryNode(direct, row, false, 1);
                if (node != null && visited.add(nodeId(node.type, node.key))) {
                    queue.offer(node);
                }
            }
        }

        if (includeTransitive) {
            while (!queue.isEmpty()) {
                ImpactNode current = queue.poll();
                for (SysLcRefIndex row : refIndexMapper.selectByObject(current.type, current.key)) {
                    ImpactNode node = toQueryNode(row, false, current.depth + 1);
                    if (visited.add(nodeId(node.type, node.key))) {
                        transitive.put(queryNodeId(node, row.getEvidence()), node.toMap());
                        queue.offer(node);
                    }
                }
            }
        }

        List<Map<String, Object>> directList = new ArrayList<>(direct.values());
        List<Map<String, Object>> transitiveList = new ArrayList<>(transitive.values());
        Map<String, Integer> byType = new LinkedHashMap<>();
        for (Map<String, Object> node : directList) {
            countByType(byType, node);
        }
        for (Map<String, Object> node : transitiveList) {
            countByType(byType, node);
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("directCount", directList.size());
        summary.put("transitiveCount", transitiveList.size());
        summary.put("total", directList.size() + transitiveList.size());
        summary.put("byType", byType);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roots", validRoots);
        result.put("direct", directList);
        result.put("transitive", transitiveList);
        result.put("summary", summary);
        result.put("warnings", collectDynamicSqlWarnings(
                dataServiceMapper.selectSysLcDataServiceList(new SysLcDataService())));
        return result;
    }

    private ImpactNode addQueryNode(Map<String, Map<String, Object>> target, SysLcRefIndex row,
            boolean dependency, int level) {
        ImpactNode node = toQueryNode(row, dependency, level);
        target.put(queryNodeId(node, row.getEvidence()), node.toMap());
        return node;
    }

    private ImpactNode toQueryNode(SysLcRefIndex row, boolean dependency, int level) {
        ImpactNode node = new ImpactNode();
        node.type = dependency ? row.getObjectType() : row.getRefType();
        node.key = dependency ? row.getObjectKey() : row.getRefKey();
        node.name = dependency ? row.getObjectKey() : row.getRefName();
        node.direction = dependency ? "references" : "referenced_by";
        node.evidence = row.getEvidence();
        node.weak = row.getWeak();
        node.depth = level;
        return node;
    }

    private String queryNodeId(ImpactNode node, String evidence) {
        return node.direction + ":" + nodeId(node.type, node.key) + ":" + StringUtils.nvl(evidence, "");
    }

    private String nodeId(String type, String key) {
        return type + ":" + key.toLowerCase(Locale.ROOT);
    }

    private void countByType(Map<String, Integer> byType, Map<String, Object> node) {
        String type = String.valueOf(node.get("type"));
        byType.put(type, byType.getOrDefault(type, 0) + 1);
    }

    private void scanDataService(SysLcDataService service, List<SysLcPageSource> pages,
            List<SysLcModelTable> models, List<Map<String, Object>> columns,
            Map<String, SysLcRefIndex> indexes) {
        if (service == null || StringUtils.isEmpty(service.getCode())) {
            return;
        }
        boolean dynamic = isDynamicSql(service.getCustomSql());
        String text = "2".equals(service.getType()) ? service.getCustomSql() : service.getConfigJson();
        Set<String> tables = new LinkedHashSet<>();
        if (service.getModelId() != null) {
            SysLcModelTable model = findModelById(models, service.getModelId());
            if (model != null) {
                tables.add(model.getTableName().toLowerCase(Locale.ROOT));
                addIndex(indexes, TYPE_MODEL, model.getTableName(), TYPE_DATA_SERVICE, service.getCode(),
                        service.getName(), "服务绑定模型ID=" + service.getModelId(), "0");
            }
        }
        if (StringUtils.isNotEmpty(service.getCustomSql())) {
            for (String table : extractTables(service.getCustomSql())) {
                if (findModelByTable(models, table) != null) {
                    tables.add(table);
                    addIndex(indexes, TYPE_MODEL, table, TYPE_DATA_SERVICE, service.getCode(), service.getName(),
                            "自定义SQL引用表 " + table + (dynamic ? "（动态SQL，静态解析）" : ""), dynamic ? "1" : "0");
                }
            }
        }
        if (StringUtils.isNotEmpty(text)) {
            for (Map<String, Object> column : columns) {
                String table = stringValue(column.get("table_name"));
                String columnName = stringValue(column.get("column_name"));
                if (tables.contains(table.toLowerCase(Locale.ROOT)) && containsIdentifier(text, columnName)) {
                    addIndex(indexes, TYPE_COLUMN, table + "." + columnName, TYPE_DATA_SERVICE, service.getCode(),
                            service.getName(), "服务定义匹配字段 " + table + "." + columnName,
                            dynamic ? "1" : "0");
                }
            }
        }
        if (service.getPageId() != null) {
            SysLcPageSource page = findPageById(pages, service.getPageId());
            if (page != null) {
                addIndex(indexes, TYPE_DATA_SERVICE, service.getCode(), TYPE_PAGE, page.getPageCode(),
                        page.getPageName(), "数据服务关联页面ID=" + service.getPageId(), "0");
            }
        }
        for (SysLcPageSource page : pages) {
            if (StringUtils.isNotEmpty(page.getPageCode())
                    && (StringUtils.isEmpty(page.getStatus()) || "0".equals(page.getStatus()))
                    && containsIdentifier(page.getVueSource(), service.getCode())) {
                addIndex(indexes, TYPE_DATA_SERVICE, service.getCode(), TYPE_PAGE, page.getPageCode(),
                        page.getPageName(), "页面源码引用服务编码 " + service.getCode(), "0");
            }
        }
    }

    private void scanPage(SysLcPageSource page, List<SysLcDataService> services,
            List<SysLcModelTable> models, List<Map<String, Object>> columns,
            Map<String, SysLcRefIndex> indexes) {
        if (page == null || StringUtils.isEmpty(page.getPageCode())
                || (StringUtils.isNotEmpty(page.getStatus()) && !"0".equals(page.getStatus()))) {
            return;
        }
        String vueSource = StringUtils.nvl(page.getVueSource(), "");
        Set<String> tables = new LinkedHashSet<>();
        if (page.getModelId() != null) {
            SysLcModelTable model = findModelById(models, page.getModelId());
            if (model != null) {
                tables.add(model.getTableName().toLowerCase(Locale.ROOT));
                addIndex(indexes, TYPE_MODEL, model.getTableName(), TYPE_PAGE, page.getPageCode(), page.getPageName(),
                        "页面绑定模型ID=" + page.getModelId(), "0");
            }
        }
        for (SysLcDataService service : services) {
            if (page.getId() != null && page.getId().equals(service.getPageId())) {
                addIndex(indexes, TYPE_DATA_SERVICE, service.getCode(), TYPE_PAGE, page.getPageCode(),
                        page.getPageName(), "数据服务关联页面ID=" + service.getPageId(), "0");
            }
            if (StringUtils.isNotEmpty(service.getCode()) && containsIdentifier(vueSource, service.getCode())) {
                addIndex(indexes, TYPE_DATA_SERVICE, service.getCode(), TYPE_PAGE, page.getPageCode(),
                        page.getPageName(), "页面源码引用服务编码 " + service.getCode(), "0");
            }
        }
        for (Map<String, Object> column : columns) {
            String table = stringValue(column.get("table_name"));
            String columnName = stringValue(column.get("column_name"));
            if (tables.contains(table.toLowerCase(Locale.ROOT)) && containsIdentifier(vueSource, columnName)) {
                addIndex(indexes, TYPE_COLUMN, table + "." + columnName, TYPE_PAGE, page.getPageCode(),
                        page.getPageName(), "页面源码匹配字段 " + table + "." + columnName, "1");
            }
        }
    }

    private void scanMenus(Map<String, SysLcRefIndex> indexes) {
        scanMenus(null, indexes);
    }

    private void scanMenus(String pageCode, Map<String, SysLcRefIndex> indexes) {
        SysLcPageRegistry query = new SysLcPageRegistry();
        query.setPageCode(pageCode);
        List<SysLcPageRegistry> registries = pageRegistryMapper.selectList(query);
        List<Map<String, Object>> menus = refIndexMapper.selectAllMenus();
        for (SysLcPageRegistry registry : registries) {
            if (StringUtils.isEmpty(registry.getPageCode()) || StringUtils.isEmpty(registry.getRoutePath())) {
                continue;
            }
            for (Map<String, Object> menu : menus) {
                String path = stringValue(menu.get("path"));
                if (routesMatch(registry.getRoutePath(), path)) {
                    String menuId = stringValue(menu.get("id"));
                    addIndex(indexes, TYPE_PAGE, registry.getPageCode(), TYPE_MENU, menuId,
                            stringValue(menu.get("menu_name")),
                            "菜单路由 " + path + " 匹配页面路由 " + registry.getRoutePath(), "0");
                }
            }
        }
    }

    private void scanRoles(Map<String, SysLcRefIndex> indexes) {
        for (Map<String, Object> row : refIndexMapper.selectRoleMenus()) {
            String menuId = stringValue(row.get("menu_id"));
            String roleKey = stringValue(row.get("role_key"));
            addIndex(indexes, TYPE_MENU, menuId, TYPE_ROLE, roleKey, stringValue(row.get("role_name")),
                    "角色菜单关联 role_id=" + stringValue(row.get("role_id")), "0");
        }
    }

    private void scanAgents(Map<String, SysLcRefIndex> indexes) {
        scanAgents(null, indexes);
    }

    private void scanAgents(String expectedPageCode, Map<String, SysLcRefIndex> indexes) {
        for (Map<String, Object> row : refIndexMapper.selectAgentPageRels()) {
            String pageCode = stringValue(row.get("page_code"));
            String agentCode = stringValue(row.get("agent_code"));
            if ((expectedPageCode == null || expectedPageCode.equals(pageCode))
                    && StringUtils.isNotEmpty(pageCode) && StringUtils.isNotEmpty(agentCode)) {
                addIndex(indexes, TYPE_PAGE, pageCode, TYPE_AGENT, agentCode, stringValue(row.get("agent_name")),
                        "智能体启用页面关联", "0");
            }
        }
    }

    private Set<String> extractTables(String sql) {
        Set<String> tables = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return tables;
        }
        String cleanSql = SQL_COMMENT_PATTERN.matcher(sql).replaceAll(" ");
        Matcher matcher = TABLE_PATTERN.matcher(cleanSql);
        while (matcher.find()) {
            String table = matcher.group(1).replace("`", "");
            int dot = table.lastIndexOf('.');
            if (dot >= 0) {
                table = table.substring(dot + 1);
            }
            tables.add(table.toLowerCase(Locale.ROOT));
        }
        return tables;
    }

    private boolean containsIdentifier(String text, String identifier) {
        if (StringUtils.isEmpty(text) || StringUtils.isEmpty(identifier)) {
            return false;
        }
        Pattern pattern = Pattern.compile("(?i)(?<![a-z0-9_])" + Pattern.quote(identifier) + "(?![a-z0-9_])");
        return pattern.matcher(text).find();
    }

    private boolean isDynamicSql(String sql) {
        return StringUtils.isNotEmpty(sql) && DYNAMIC_SQL_PATTERN.matcher(sql).find();
    }

    private List<String> collectDynamicSqlWarnings(List<SysLcDataService> services) {
        List<String> warnings = new ArrayList<>();
        for (SysLcDataService service : services) {
            if (isDynamicSql(service.getCustomSql())) {
                warnings.add("数据服务[" + service.getCode() + "]包含动态SQL，引用分析可能不完整");
            }
        }
        return warnings;
    }

    private SysLcModelTable findModelById(List<SysLcModelTable> models, Long id) {
        for (SysLcModelTable model : models) {
            if (id.equals(model.getId())) {
                return model;
            }
        }
        return null;
    }

    private SysLcModelTable findModelByTable(List<SysLcModelTable> models, String tableName) {
        for (SysLcModelTable model : models) {
            if (model.getTableName() != null && model.getTableName().equalsIgnoreCase(tableName)) {
                return model;
            }
        }
        return null;
    }

    private SysLcPageSource findPageById(List<SysLcPageSource> pages, Long id) {
        for (SysLcPageSource page : pages) {
            if (id.equals(page.getId())) {
                return page;
            }
        }
        return null;
    }

    private boolean routesMatch(String routePath, String menuPath) {
        if (StringUtils.isEmpty(routePath) || StringUtils.isEmpty(menuPath)) {
            return false;
        }
        String route = normalizeRoute(routePath);
        String menu = normalizeRoute(menuPath);
        return route.equals(menu) || route.endsWith("/" + menu);
    }

    private String normalizeRoute(String route) {
        String result = route.trim();
        if (!result.startsWith("/")) {
            result = "/" + result;
        }
        while (result.length() > 1 && result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private void addIndex(Map<String, SysLcRefIndex> indexes, String objectType, String objectKey,
            String refType, String refKey, String refName, String evidence, String weak) {
        if (StringUtils.isEmpty(objectKey) || StringUtils.isEmpty(refKey)) {
            return;
        }
        String uniqueKey = objectType + ":" + objectKey.toLowerCase(Locale.ROOT) + ":" + refType + ":"
                + refKey.toLowerCase(Locale.ROOT);
        if (indexes.containsKey(uniqueKey)) {
            return;
        }
        SysLcRefIndex index = new SysLcRefIndex();
        index.setId(IdUtils.getSnowflakeId());
        index.setObjectType(objectType);
        index.setObjectKey(objectKey);
        index.setRefType(refType);
        index.setRefKey(refKey);
        index.setRefName(truncate(refName, 200));
        index.setEvidence(truncate(evidence, 500));
        index.setWeak(weak);
        index.setDepth(1);
        indexes.put(uniqueKey, index);
    }

    private void insertIndexes(Iterable<SysLcRefIndex> source) {
        List<SysLcRefIndex> batch = new ArrayList<>(BATCH_SIZE);
        for (SysLcRefIndex index : source) {
            batch.add(index);
            if (batch.size() >= BATCH_SIZE) {
                refIndexMapper.batchInsert(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            refIndexMapper.batchInsert(batch);
        }
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private static class ImpactNode {
        private String type;
        private String key;
        private String name;
        private String direction;
        private String evidence;
        private String weak;
        private int depth;

        private Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("type", type);
            map.put("key", key);
            map.put("name", name);
            map.put("direction", direction);
            map.put("evidence", evidence);
            map.put("weak", weak);
            map.put("depth", depth);
            return map;
        }
    }
}
