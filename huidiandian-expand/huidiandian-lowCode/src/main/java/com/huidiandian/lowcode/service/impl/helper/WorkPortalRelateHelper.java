package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工作门户关联解析与 SQL 构建辅助类。
 */
@Component
public class WorkPortalRelateHelper {

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private SysLcModelColumnMapper modelColumnMapper;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcPageRegistryMapper pageRegistryMapper;

    /**
     * 解析主模块与子模块之间的关联信息。
     */
    public WorkPortalRelateInfo resolveRelate(SysLcModelTable mainModel, SysLcModelTable subModel) {
        if (mainModel == null || subModel == null) {
            return null;
        }
        WorkPortalRelateInfo info = new WorkPortalRelateInfo();
        info.setSubModelId(subModel.getId());
        info.setSubTableName(subModel.getTableName());
        info.setSubModuleName(subModel.getModuleName());

        List<SysLcModelColumn> mainColumns = modelService.selectModelColumnList(mainModel.getId());
        if (mainColumns != null) {
            for (SysLcModelColumn col : mainColumns) {
                // 关联关系：在主表找指向子表的关联字段（中间表 main=主表）
                if (!isRelationComponent(col.getComponentType())) {
                    continue;
                }
                if (matchesRelateTarget(col.getRelate(), subModel.getTableName())) {
                    info.setLinkMode("relation");
                    info.setRelateFieldName(col.getColumnName());
                    info.setRelateFieldComment(col.getColumnComment());
                    return info;
                }
            }
        }

        List<SysLcModelColumn> subColumns = modelService.selectModelColumnList(subModel.getId());
        if (subColumns != null) {
            for (SysLcModelColumn col : subColumns) {
                if (!mainModel.getTableName().equals(col.getRelate())) {
                    continue;
                }
                // 子表 input-relate 不是主表关联，也不当作物理外键
                if (isRelationComponent(col.getComponentType())) {
                    continue;
                }
                info.setLinkMode("fk");
                info.setFkColumnName(col.getColumnName());
                return info;
            }
            // 反向：子表 input-relate 指向主表，走中间表（main=子表）
            for (SysLcModelColumn col : subColumns) {
                if (!isRelationComponent(col.getComponentType())) {
                    continue;
                }
                if (matchesRelateTarget(col.getRelate(), mainModel.getTableName())) {
                    info.setLinkMode("reverse");
                    info.setRelateFieldName(col.getColumnName());
                    info.setRelateFieldComment(col.getColumnComment());
                    return info;
                }
            }
        }
        return null;
    }

    private boolean isRelationComponent(String componentType) {
        if (StringUtils.isEmpty(componentType)) {
            return false;
        }
        if (LowCodeConstants.RELATION_COMPONENTS.contains(componentType)) {
            return true;
        }
        // 兼容历史组件名
        return "related".equals(componentType);
    }

    private boolean matchesRelateTarget(String relate, String subTableName) {
        if (StringUtils.isEmpty(relate) || StringUtils.isEmpty(subTableName)) {
            return false;
        }
        for (String part : relate.split(",")) {
            if (subTableName.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 查询主模块关联的子模块列表（主表关联组件 + 子表物理外键两种模式）。
     * <p>判定规则与 {@link #resolveRelate} 一致，避免把下拉选项源、反向 input-relate 等非关联模块算进来。</p>
     */
    public List<SysLcModelTable> listRelatedSubModels(Long mainModelId) {
        SysLcModelTable mainModel = modelService.getModelTableById(mainModelId);
        if (mainModel == null) {
            return new ArrayList<>();
        }
        Map<Long, SysLcModelTable> result = new LinkedHashMap<>();

        // 正向：仅主表关联组件（input-relate 等）指向的子表
        List<SysLcModelColumn> mainColumns = modelService.selectModelColumnList(mainModelId);
        if (mainColumns != null) {
            for (SysLcModelColumn col : mainColumns) {
                if (!isRelationComponent(col.getComponentType()) || StringUtils.isEmpty(col.getRelate())) {
                    continue;
                }
                for (String part : col.getRelate().split(",")) {
                    String targetTable = part.trim();
                    if (StringUtils.isEmpty(targetTable)) {
                        continue;
                    }
                    SysLcModelTable sub = modelService.getModelTableByTableName(targetTable);
                    if (sub != null && !mainModelId.equals(sub.getId())) {
                        result.put(sub.getId(), sub);
                    }
                }
            }
        }

        // 反向：同分类下 relate=主表 的候选，再用 resolveRelate 确认是物理外键（排除子表 input-relate）
        List<String> relatedNames = modelColumnMapper.selectRelatedTableNames(mainModel.getTableName());
        if (relatedNames != null && !relatedNames.isEmpty()) {
            SysLcModelTable query = new SysLcModelTable();
            query.setCategoryId(mainModel.getCategoryId());
            List<SysLcModelTable> categoryModels = modelService.selectModelTableListWithParam(query);
            if (categoryModels != null) {
                for (SysLcModelTable m : categoryModels) {
                    if (mainModelId.equals(m.getId()) || result.containsKey(m.getId())) {
                        continue;
                    }
                    if (!(relatedNames.contains(m.getModuleName()) || relatedNames.contains(m.getTableName()))) {
                        continue;
                    }
                    if (resolveRelate(mainModel, m) != null) {
                        result.put(m.getId(), m);
                    }
                }
            }
        }
        return new ArrayList<>(result.values());
    }

    /**
     * 获取模块列表展示字段：仅取模型设计器中勾选了「列表页显示」(is_list=1) 的业务字段，
     * 顺序与字段设计器一致（sort_order）。
     */
    public JSONArray buildListFields(SysLcModelTable mainModel) {
        JSONArray arr = new JSONArray();
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(mainModel.getId());
        if (columns == null) {
            return arr;
        }
        for (SysLcModelColumn col : columns) {
            if (!isListDisplayColumn(col)) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("columnName", col.getColumnName());
            item.put("columnComment", StringUtils.isNotEmpty(col.getColumnComment())
                    ? col.getColumnComment() : col.getColumnName());
            item.put("componentType", col.getComponentType());
            item.put("optionType", col.getOptionType());
            item.put("options", col.getOptions());
            arr.add(item);
        }
        if (arr.isEmpty() && columns.stream().anyMatch(c -> "id".equals(c.getColumnName()))) {
            JSONObject idField = new JSONObject();
            idField.put("columnName", "id");
            idField.put("columnComment", "编号");
            arr.add(idField);
        }
        return arr;
    }

    /**
     * 是否为列表页展示字段（与模型「列表页显示」开关一致，且仅业务字段）。
     */
    private boolean isListDisplayColumn(SysLcModelColumn col) {
        if (col == null || StringUtils.isEmpty(col.getColumnName())) {
            return false;
        }
        if (col.getIsList() == null || col.getIsList() != 1) {
            return false;
        }
        String category = col.getColumnCategory();
        // 空类别按业务字段处理；default/system 不参与列表展示
        return StringUtils.isEmpty(category) || "business".equals(category);
    }

    /**
     * 主模块第一个选择类字段（按列顺序），用于业务阶段卡片右上角展示。
     */
    public JSONObject resolveFirstSelectField(SysLcModelTable mainModel) {
        if (mainModel == null || mainModel.getId() == null) {
            return null;
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(mainModel.getId());
        if (columns == null) {
            return null;
        }
        for (SysLcModelColumn col : columns) {
            if (!isSelectComponentType(col.getComponentType())) {
                continue;
            }
            if (StringUtils.isEmpty(col.getColumnName())) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("columnName", col.getColumnName());
            item.put("columnComment", StringUtils.isNotEmpty(col.getColumnComment())
                    ? col.getColumnComment() : col.getColumnName());
            item.put("componentType", col.getComponentType());
            item.put("optionType", col.getOptionType());
            item.put("options", col.getOptions());
            return item;
        }
        return null;
    }

    private boolean isSelectComponentType(String componentType) {
        if (StringUtils.isEmpty(componentType)) {
            return false;
        }
        if (LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(componentType)) {
            return true;
        }
        return "select-multiple".equals(componentType) || "dept".equals(componentType);
    }

    /**
     * 获取主模块查询字段（最多 3 个，对应 is_query=1）。
     */
    public JSONArray buildQueryFields(SysLcModelTable mainModel) {
        JSONArray arr = new JSONArray();
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(mainModel.getId());
        if (columns == null) {
            return arr;
        }
        int count = 0;
        for (SysLcModelColumn col : columns) {
            if (!Integer.valueOf(1).equals(col.getIsQuery())) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("columnName", col.getColumnName());
            item.put("columnComment", StringUtils.isNotEmpty(col.getColumnComment())
                    ? col.getColumnComment() : col.getColumnName());
            item.put("componentType", col.getComponentType());
            item.put("optionType", col.getOptionType());
            item.put("options", col.getOptions());
            arr.add(item);
            count++;
            if (count >= 3) {
                break;
            }
        }
        return arr;
    }

    /**
     * 基础数据「其余模块」：关联主模块且未被任何业务阶段选为子模块的模块。
     */
    public JSONArray buildBaseOtherModules(SysLcModelTable mainModel, Set<Long> excludeSubModelIds) {
        JSONArray arr = new JSONArray();
        List<SysLcModelTable> related = listRelatedSubModels(mainModel.getId());
        if (related == null) {
            return arr;
        }
        for (SysLcModelTable model : related) {
            if (excludeSubModelIds != null && excludeSubModelIds.contains(model.getId())) {
                continue;
            }
            JSONObject m = new JSONObject();
            m.put("id", model.getId());
            m.put("tableName", model.getTableName());
            m.put("moduleName", model.getModuleName());
            m.put("listRoute", "/dynamic/" + model.getTableName() + "/list");
            arr.add(m);
        }
        return arr;
    }

    /**
     * 收集所有业务阶段配置的子模块 ID。
     */
    public Set<Long> collectBizSubModelIds(List<SysLcWorkPortalBizStage> bizStages) {
        Set<Long> ids = new HashSet<>();
        if (bizStages == null) {
            return ids;
        }
        for (SysLcWorkPortalBizStage stage : bizStages) {
            if (StringUtils.isEmpty(stage.getSubModelIds())) {
                continue;
            }
            try {
                JSONArray arr = com.alibaba.fastjson2.JSON.parseArray(stage.getSubModelIds());
                for (int i = 0; i < arr.size(); i++) {
                    ids.add(arr.getLong(i));
                }
            } catch (Exception ignored) {
                // ignore invalid json
            }
        }
        return ids;
    }

    /**
     * 构建业务阶段卡片列表 SQL（含各子模块关联数量，用于进度条）。
     */
    public String buildBizStageSql(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage, JSONArray subModelIds) {
        String mainTable = mainModel.getTableName();
        JSONArray subModels = enrichSubModels(mainModel, subModelIds);
        StringBuilder sql = new StringBuilder("SELECT t.*");
        appendSubModelCountColumns(sql, mainModel, subModels);
        sql.append(" FROM `").append(mainTable).append("` t WHERE t.del_flag = '0'");
        appendCustomQueryCondition(sql, stage.getMainQueryCondition());
        if ("1".equals(stage.getShowMainQuery())) {
            appendOptionalQueryConditions(sql, limitQueryColumns(filterQueryColumns(
                    modelService.selectModelColumnList(mainModel.getId())), 3), "t");
        }
        sql.append(" ORDER BY t.id DESC");
        return sql.toString();
    }

    /**
     * 业务阶段列表查询入参（与 buildBizStageSql 中可选条件字段一致，最多 3 个）。
     */
    public String buildBizStageReqParams(SysLcModelTable mainModel) {
        return buildListReqParams(false, limitQueryColumns(
                filterQueryColumns(modelService.selectModelColumnList(mainModel.getId())), 3));
    }

    private void appendSubModelCountColumns(StringBuilder sql, SysLcModelTable mainModel, JSONArray subModels) {
        if (subModels == null || subModels.isEmpty()) {
            return;
        }
        for (int i = 0; i < subModels.size(); i++) {
            JSONObject sm = subModels.getJSONObject(i);
            String countField = sm.getString("countField");
            if (StringUtils.isEmpty(countField)) {
                continue;
            }
            sql.append(", ");
            appendSubModelCountExpr(sql, mainModel, sm);
            sql.append(" AS `").append(countField).append('`');
        }
    }

    private void appendSubModelCountExpr(StringBuilder sql, SysLcModelTable mainModel, JSONObject sm) {
        String linkMode = sm.getString("linkMode");
        String subTable = sm.getString("tableName");
        String relateField = sm.getString("relateFieldName");
        if ("fk".equals(linkMode) && StringUtils.isNotEmpty(sm.getString("fkColumnName"))
                && StringUtils.isNotEmpty(subTable)) {
            sql.append("(SELECT COUNT(1) FROM `").append(subTable).append("` s WHERE s.`")
                    .append(sm.getString("fkColumnName")).append("` = t.`id` AND s.del_flag = '0')");
            return;
        }
        if ("reverse".equals(linkMode) && StringUtils.isNotEmpty(relateField)
                && StringUtils.isNotEmpty(subTable)) {
            sql.append("(SELECT COUNT(1) FROM `sys_lc_data_relation` r WHERE r.main_table = '")
                    .append(escapeSql(subTable)).append("' AND r.field_name = '")
                    .append(escapeSql(relateField)).append("' AND r.relate_table = '")
                    .append(escapeSql(mainModel.getTableName()))
                    .append("' AND CAST(r.relate_id AS CHAR) = CAST(t.id AS CHAR(64)))");
            return;
        }
        if (StringUtils.isNotEmpty(relateField)) {
            // 正向关联：中间表 main=主表
            sql.append("(SELECT COUNT(1) FROM `sys_lc_data_relation` r WHERE r.main_table = '")
                    .append(escapeSql(mainModel.getTableName())).append("' AND r.main_id = t.id AND r.field_name = '")
                    .append(escapeSql(relateField)).append("')");
            return;
        }
        sql.append('0');
    }

    private void appendCustomQueryCondition(StringBuilder sql, String mainQueryCondition) {
        if (StringUtils.isEmpty(mainQueryCondition)) {
            return;
        }
        String trimmed = mainQueryCondition.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        if (trimmed.toUpperCase().startsWith("AND ")) {
            sql.append(' ').append(trimmed);
        } else {
            sql.append(" AND (").append(trimmed).append(')');
        }
    }

    /**
     * 其他模块全表列表 SQL（不含主模块过滤）。
     */
    public String buildStandaloneListSql(SysLcModelTable model) {
        List<SysLcModelColumn> queryCols = filterQueryColumns(modelService.selectModelColumnList(model.getId()));
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT x.* FROM `").append(model.getTableName()).append("` x WHERE x.del_flag = '0'");
        appendOptionalQueryConditions(sql, queryCols, "x");
        sql.append(" ORDER BY x.id DESC");
        return sql.toString();
    }

    /**
     * 子模块按主模块关联过滤的列表 SQL（参数 mainId）。
     * relation/reverse 走 sys_lc_data_relation 中间表；fk 走子表物理外键。
     * 无法解析关联时返回空结果 SQL，禁止退化为全表查询。
     */
    public String buildRelateListSql(SysLcModelTable mainModel, SysLcModelTable subModel, JSONObject subMeta) {
        if (subModel == null || StringUtils.isEmpty(subModel.getTableName())) {
            return "SELECT 1 WHERE 1 = 0";
        }
        String childTable = subModel.getTableName();
        if (mainModel == null || subMeta == null || !isRelateListLink(subMeta)) {
            return "SELECT x.* FROM `" + childTable + "` x WHERE 1 = 0";
        }
        String linkMode = subMeta.getString("linkMode");
        String relateField = subMeta.getString("relateFieldName");
        String fkColumn = subMeta.getString("fkColumnName");
        List<SysLcModelColumn> queryCols = filterQueryColumns(modelService.selectModelColumnList(subModel.getId()));
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT x.* FROM `").append(childTable).append("` x WHERE x.del_flag = '0'");
        if ("relation".equals(linkMode) && StringUtils.isNotEmpty(relateField)
                && StringUtils.isNotEmpty(mainModel.getTableName())) {
            // 正向：相关字段在主表，中间表 main=主表，relate_id=子表 id
            sql.append(" AND x.id IN (")
                    .append("SELECT r.relate_id FROM `sys_lc_data_relation` r ")
                    .append("WHERE r.main_table = '").append(escapeSql(mainModel.getTableName())).append("' ")
                    .append("AND r.field_name = '").append(escapeSql(relateField)).append("' ")
                    .append("AND CAST(r.main_id AS CHAR) = CAST(:mainId AS CHAR(64))")
                    .append(')');
        } else if ("reverse".equals(linkMode) && StringUtils.isNotEmpty(relateField)
                && StringUtils.isNotEmpty(mainModel.getTableName())) {
            // 反向：相关字段在子表，中间表 main=子表，relate_id=主表 id
            sql.append(" AND x.id IN (")
                    .append("SELECT r.main_id FROM `sys_lc_data_relation` r ")
                    .append("WHERE r.main_table = '").append(escapeSql(childTable)).append("' ")
                    .append("AND r.field_name = '").append(escapeSql(relateField)).append("' ")
                    .append("AND r.relate_table = '").append(escapeSql(mainModel.getTableName())).append("' ")
                    .append("AND CAST(r.relate_id AS CHAR) = CAST(:mainId AS CHAR(64))")
                    .append(')');
        } else if ("fk".equals(linkMode) && StringUtils.isNotEmpty(fkColumn)) {
            sql.append(" AND CAST(x.`").append(fkColumn)
                    .append("` AS CHAR) = CAST(:mainId AS CHAR(64))");
        } else {
            return "SELECT x.* FROM `" + childTable + "` x WHERE 1 = 0";
        }
        appendOptionalQueryConditions(sql, queryCols, "x");
        sql.append(" ORDER BY x.id DESC");
        return sql.toString();
    }

    public String buildStandaloneListReqParams(SysLcModelTable model) {
        return buildListReqParams(false, filterQueryColumns(modelService.selectModelColumnList(model.getId())));
    }

    public String buildRelateListReqParams(SysLcModelTable subModel) {
        return buildListReqParams(true, filterQueryColumns(modelService.selectModelColumnList(subModel.getId())));
    }

    public boolean isRelateListLink(JSONObject subMeta) {
        if (subMeta == null) {
            return false;
        }
        String linkMode = subMeta.getString("linkMode");
        if ("relation".equals(linkMode) || "reverse".equals(linkMode)) {
            return StringUtils.isNotEmpty(subMeta.getString("relateFieldName"));
        }
        if ("fk".equals(linkMode)) {
            return StringUtils.isNotEmpty(subMeta.getString("fkColumnName"));
        }
        return false;
    }

    private List<SysLcModelColumn> filterQueryColumns(List<SysLcModelColumn> cols) {
        if (cols == null) {
            return new ArrayList<>();
        }
        return cols.stream()
                .filter(c -> c.getIsQuery() != null && c.getIsQuery() == 1
                        && StringUtils.isNotEmpty(c.getColumnName())
                        && !"id".equalsIgnoreCase(c.getColumnName()))
                .collect(Collectors.toList());
    }

    private List<SysLcModelColumn> limitQueryColumns(List<SysLcModelColumn> queryCols, int max) {
        if (queryCols == null || queryCols.isEmpty() || max <= 0 || queryCols.size() <= max) {
            return queryCols == null ? new ArrayList<>() : queryCols;
        }
        return new ArrayList<>(queryCols.subList(0, max));
    }

    /** 未传查询参数为 JDBC NULL，必须用 IS NULL，不能用 IFNULL(:p,'')。 */
    private void appendOptionalQueryConditions(StringBuilder sql, List<SysLcModelColumn> queryCols, String alias) {
        if (queryCols == null || StringUtils.isEmpty(alias)) {
            return;
        }
        for (SysLcModelColumn c : queryCols) {
            String name = c.getColumnName();
            String ct = c.getComponentType() == null ? "" : c.getComponentType();
            if ("select".equals(ct) || "radio".equals(ct) || "switch".equals(ct)
                    || "cascader".equals(ct) || "tree-select".equals(ct)
                    || "date".equals(ct) || "datetime".equals(ct) || "date-picker".equals(ct)
                    || "number".equals(ct) || "input-number".equals(ct)) {
                appendOptionalEquals(sql, name, alias);
            } else {
                appendOptionalLike(sql, name, alias);
            }
        }
    }

    private void appendOptionalEquals(StringBuilder sql, String name, String alias) {
        sql.append(" AND (:").append(name).append(" IS NULL OR :").append(name)
                .append(" = '' OR ").append(alias).append(".`").append(name).append("` = :")
                .append(name).append(')');
    }

    private void appendOptionalLike(StringBuilder sql, String name, String alias) {
        sql.append(" AND (:").append(name).append(" IS NULL OR :").append(name)
                .append(" = '' OR ").append(alias).append(".`").append(name)
                .append("` LIKE CONCAT('%', :").append(name).append(", '%'))");
    }

    private String buildListReqParams(boolean includeMainId, List<SysLcModelColumn> queryCols) {
        JSONArray arr = new JSONArray();
        if (includeMainId) {
            JSONObject mainId = new JSONObject();
            mainId.put("name", "mainId");
            mainId.put("type", "Long");
            mainId.put("required", true);
            mainId.put("description", "主模块记录ID");
            arr.add(mainId);
        }
        if (queryCols != null) {
            for (SysLcModelColumn c : queryCols) {
                JSONObject p = new JSONObject();
                p.put("name", c.getColumnName());
                p.put("type", "String");
                p.put("required", false);
                p.put("description", StringUtils.isNotEmpty(c.getColumnComment())
                        ? c.getColumnComment() : c.getColumnName());
                arr.add(p);
            }
        }
        return arr.toJSONString();
    }

    private String escapeSql(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("'", "''");
    }

    /**
     * enrich 子模块元数据（含关联字段）。
     */
    public JSONArray enrichSubModels(SysLcModelTable mainModel, JSONArray subModelIds) {
        JSONArray arr = new JSONArray();
        if (subModelIds == null) {
            return arr;
        }
        for (int i = 0; i < subModelIds.size(); i++) {
            Long modelId = subModelIds.getLong(i);
            SysLcModelTable model = modelService.getModelTableById(modelId);
            if (model == null) {
                continue;
            }
            JSONObject m = new JSONObject();
            m.put("id", model.getId());
            m.put("tableName", model.getTableName());
            m.put("moduleName", model.getModuleName());
            m.put("countField", "wp_cnt_" + model.getId());
            m.put("columns", buildListFields(model));
            m.put("queryFields", buildQueryFields(model));
            WorkPortalRelateInfo relate = resolveRelate(mainModel, model);
            if (relate != null) {
                m.put("linkMode", relate.getLinkMode());
                m.put("relateFieldName", relate.getRelateFieldName());
                m.put("fkColumnName", relate.getFkColumnName());
            }
            arr.add(m);
        }
        return arr;
    }

    /**
     * 解析页面路由路径。
     */
    public String resolvePageRoute(Long pageId) {
        if (pageId == null) {
            return null;
        }
        SysLcPageSource page = pageSourceMapper.selectById(pageId);
        if (page == null) {
            return null;
        }
        String pageCategory = page.getPageCategory() != null ? String.valueOf(page.getPageCategory()) : null;
        SysLcPageRegistry registry = pageRegistryMapper.selectByPageCode(
                page.getPageCode(), page.getTerminalType(), page.getModelId(), pageCategory);
        return registry != null ? registry.getRoutePath() : null;
    }

    /**
     * 关联信息。
     */
    public static class WorkPortalRelateInfo {
        private Long subModelId;
        private String subTableName;
        private String subModuleName;
        /** relation=主表关联字段(中间表), fk=子表物理外键 */
        private String linkMode;
        private String relateFieldName;
        private String relateFieldComment;
        private String fkColumnName;

        public Long getSubModelId() {
            return subModelId;
        }

        public void setSubModelId(Long subModelId) {
            this.subModelId = subModelId;
        }

        public String getSubTableName() {
            return subTableName;
        }

        public void setSubTableName(String subTableName) {
            this.subTableName = subTableName;
        }

        public String getSubModuleName() {
            return subModuleName;
        }

        public void setSubModuleName(String subModuleName) {
            this.subModuleName = subModuleName;
        }

        public String getLinkMode() {
            return linkMode;
        }

        public void setLinkMode(String linkMode) {
            this.linkMode = linkMode;
        }

        public String getRelateFieldName() {
            return relateFieldName;
        }

        public void setRelateFieldName(String relateFieldName) {
            this.relateFieldName = relateFieldName;
        }

        public String getRelateFieldComment() {
            return relateFieldComment;
        }

        public void setRelateFieldComment(String relateFieldComment) {
            this.relateFieldComment = relateFieldComment;
        }

        public String getFkColumnName() {
            return fkColumnName;
        }

        public void setFkColumnName(String fkColumnName) {
            this.fkColumnName = fkColumnName;
        }
    }
}
