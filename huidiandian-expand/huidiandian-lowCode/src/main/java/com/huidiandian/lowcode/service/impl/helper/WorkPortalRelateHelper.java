package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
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
                if (mainModel.getTableName().equals(col.getRelate())) {
                    info.setLinkMode("fk");
                    info.setFkColumnName(col.getColumnName());
                    return info;
                }
            }
        }
        return null;
    }

    private boolean matchesRelateTarget(String relate, String subTableName) {
        if (StringUtils.isEmpty(relate) || StringUtils.isEmpty(subTableName)) {
            return false;
        }
        if (subTableName.equals(relate)) {
            return true;
        }
        return relate.contains(",") && relate.contains(subTableName);
    }

    /**
     * 查询主模块关联的子模块列表（主表 relate 字段 + 子表外键两种模式）。
     */
    public List<SysLcModelTable> listRelatedSubModels(Long mainModelId) {
        SysLcModelTable mainModel = modelService.getModelTableById(mainModelId);
        if (mainModel == null) {
            return new ArrayList<>();
        }
        Map<Long, SysLcModelTable> result = new LinkedHashMap<>();

        List<SysLcModelColumn> mainColumns = modelService.selectModelColumnList(mainModelId);
        if (mainColumns != null) {
            for (SysLcModelColumn col : mainColumns) {
                if (StringUtils.isEmpty(col.getRelate())) {
                    continue;
                }
                String targetTable = col.getRelate().contains(",")
                        ? col.getRelate().split(",")[0].trim()
                        : col.getRelate().trim();
                SysLcModelTable sub = modelService.getModelTableByTableName(targetTable);
                if (sub != null) {
                    result.put(sub.getId(), sub);
                }
            }
        }

        List<String> relatedNames = modelColumnMapper.selectRelatedTableNames(mainModel.getTableName());
        if (relatedNames != null) {
            SysLcModelTable query = new SysLcModelTable();
            query.setCategoryId(mainModel.getCategoryId());
            List<SysLcModelTable> categoryModels = modelService.selectModelTableListWithParam(query);
            if (categoryModels != null) {
                for (SysLcModelTable m : categoryModels) {
                    if (relatedNames.contains(m.getModuleName()) || relatedNames.contains(m.getTableName())) {
                        result.put(m.getId(), m);
                    }
                }
            }
        }
        result.remove(mainModelId);
        return new ArrayList<>(result.values());
    }

    /**
     * 获取主模块列表展示字段（最多 6 个）。
     */
    public JSONArray buildListFields(SysLcModelTable mainModel) {
        JSONArray arr = new JSONArray();
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(mainModel.getId());
        if (columns == null) {
            return arr;
        }
        int count = 0;
        for (SysLcModelColumn col : columns) {
            if (!Integer.valueOf(1).equals(col.getIsList())) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("columnName", col.getColumnName());
            item.put("columnComment", StringUtils.isNotEmpty(col.getColumnComment())
                    ? col.getColumnComment() : col.getColumnName());
            arr.add(item);
            count++;
            if (count >= 6) {
                break;
            }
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
     * 获取主模块查询字段（最多 4 个，对应 is_query=1）。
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
            arr.add(item);
            count++;
            if (count >= 4) {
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
     * 构建业务阶段卡片列表 SQL（含进度与角标统计）。
     */
    public String buildBizStageSql(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage, JSONArray subModelIds) {
        String mainTable = mainModel.getTableName();
        List<WorkPortalRelateInfo> relates = new ArrayList<>();
        if (subModelIds != null) {
            for (int i = 0; i < subModelIds.size(); i++) {
                Long subId = subModelIds.getLong(i);
                SysLcModelTable subModel = modelService.getModelTableById(subId);
                WorkPortalRelateInfo relate = resolveRelate(mainModel, subModel);
                if (relate != null) {
                    relates.add(relate);
                }
            }
        }

        StringBuilder sql = new StringBuilder("SELECT t.*");
        if (!relates.isEmpty() && "1".equals(stage.getShowProgressBar())) {
            sql.append(buildFilledCountExpr(mainTable, relates));
        }
        for (WorkPortalRelateInfo relate : relates) {
            if ("1".equals(stage.getShowSubBadge())) {
                sql.append(buildBadgeExpr(mainTable, relate));
            }
        }
        sql.append(" FROM `").append(mainTable).append("` t WHERE t.del_flag = '0'");
        if ("1".equals(stage.getShowMainQuery())) {
            appendQueryConditions(sql, mainModel);
        }
        sql.append(" ORDER BY t.id DESC");
        return sql.toString();
    }

    private void appendQueryConditions(StringBuilder sql, SysLcModelTable mainModel) {
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(mainModel.getId());
        if (columns == null) {
            return;
        }
        int count = 0;
        for (SysLcModelColumn col : columns) {
            if (!Integer.valueOf(1).equals(col.getIsQuery())) {
                continue;
            }
            String name = col.getColumnName();
            sql.append(" AND (:").append(name).append(" IS NULL OR :").append(name)
                    .append(" = '' OR t.`").append(name).append("` LIKE CONCAT('%', :")
                    .append(name).append(", '%'))");
            count++;
            if (count >= 4) {
                break;
            }
        }
    }

    private String buildFilledCountExpr(String mainTable, List<WorkPortalRelateInfo> relates) {
        List<String> parts = new ArrayList<>();
        for (WorkPortalRelateInfo relate : relates) {
            parts.add(buildHasDataCase(mainTable, relate));
        }
        return ", (" + String.join(" + ", parts) + ") AS _filledCount";
    }

    private String buildHasDataCase(String mainTable, WorkPortalRelateInfo relate) {
        if ("fk".equals(relate.getLinkMode())) {
            return "CASE WHEN (SELECT COUNT(*) FROM `" + relate.getSubTableName() + "` st "
                    + "WHERE st.`" + relate.getFkColumnName() + "` = t.id AND st.del_flag = '0') > 0 THEN 1 ELSE 0 END";
        }
        return "CASE WHEN (SELECT COUNT(*) FROM sys_lc_data_relation r "
                + "WHERE r.main_table = '" + mainTable + "' AND r.main_id = t.id "
                + "AND r.field_name = '" + relate.getRelateFieldName() + "') > 0 THEN 1 ELSE 0 END";
    }

    private String buildBadgeExpr(String mainTable, WorkPortalRelateInfo relate) {
        String alias = "badge_" + relate.getSubModelId();
        if ("fk".equals(relate.getLinkMode())) {
            return ", (SELECT COUNT(*) FROM `" + relate.getSubTableName() + "` st "
                    + "WHERE st.`" + relate.getFkColumnName() + "` = t.id AND st.del_flag = '0') AS `" + alias + "`";
        }
        return ", (SELECT COUNT(*) FROM sys_lc_data_relation r "
                + "WHERE r.main_table = '" + mainTable + "' AND r.main_id = t.id "
                + "AND r.field_name = '" + relate.getRelateFieldName() + "') AS `" + alias + "`";
    }

    /**
     *  enrich 子模块元数据（含关联字段、角标别名）。
     */
    public JSONArray enrichSubModels(SysLcModelTable mainModel, JSONArray subModelIds, boolean showSubBadge) {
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
            WorkPortalRelateInfo relate = resolveRelate(mainModel, model);
            if (relate != null) {
                m.put("linkMode", relate.getLinkMode());
                m.put("relateFieldName", relate.getRelateFieldName());
                m.put("fkColumnName", relate.getFkColumnName());
            }
            if (showSubBadge) {
                m.put("badgeKey", "badge_" + model.getId());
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
        /** relation=中间表关联, fk=子表外键 */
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
