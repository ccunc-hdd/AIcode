package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 页面优化：组装数据服务上下文（源码 getLcData、现有 SQL、关系字段、页面业务描述）。
 */
@Component
public class PageOptimizeDataServiceContextHelper {

    /** 匹配 getLcData('api_xxx') / getLcData("api_xxx", params) */
    private static final Pattern GET_LC_DATA_CODE = Pattern.compile(
            "\\bgetLcData\\s*\\(\\s*['\"](api_[a-zA-Z0-9_]+)['\"]");

    private static final Pattern REQUIREMENT_SERVICE_CODE = Pattern.compile("数据服务\\[([^\\]]+)\\]");

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private LowcodeUnpackMetadataHelper unpackMetadataHelper;

    /**
     * 合并：用户勾选 / 需求正文 `数据服务[code]` / Vue 中 getLcData 字面量。
     */
    public Set<String> collectServiceCodes(List<Map<String, Object>> selectedList, String requirement,
            String vueSource) {
        Set<String> codes = new LinkedHashSet<>();
        if (selectedList != null) {
            for (Map<String, Object> item : selectedList) {
                if (item == null || item.get("code") == null) {
                    continue;
                }
                String code = String.valueOf(item.get("code")).trim();
                if (StringUtils.isNotEmpty(code)) {
                    codes.add(code);
                }
            }
        }
        if (StringUtils.isNotEmpty(requirement)) {
            Matcher matcher = REQUIREMENT_SERVICE_CODE.matcher(requirement);
            while (matcher.find()) {
                String code = matcher.group(1).trim();
                if (StringUtils.isNotEmpty(code)) {
                    codes.add(code);
                }
            }
        }
        codes.addAll(extractGetLcDataCodes(vueSource));
        return codes;
    }

    /**
     * 从 Vue 源码提取 getLcData 字面量服务码。
     */
    public Set<String> extractGetLcDataCodes(String vueSource) {
        Set<String> codes = new LinkedHashSet<>();
        if (StringUtils.isEmpty(vueSource)) {
            return codes;
        }
        Matcher matcher = GET_LC_DATA_CODE.matcher(vueSource);
        while (matcher.find()) {
            codes.add(matcher.group(1));
        }
        return codes;
    }

    /**
     * 构建注入 Prompt 的「2.6 数据服务上下文」节。
     */
    public String buildContext(SysLcPageSource page, String vueSource, List<Map<String, Object>> selectedList,
            String requirement) {
        Set<String> codes = collectServiceCodes(selectedList, requirement, vueSource);
        if (codes.isEmpty() && (page == null || StringUtils.isEmpty(page.getPageDescription()))) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("### 2.6 本页数据服务与业务汇总上下文\n");
        sb.append("以下服务来自：用户勾选/`数据服务[编码]`/页面源码 `getLcData`。"
                + "修改已有服务时 **code 必须与现有编码完全一致**；"
                + "业务状态别名（如 status）可以是计算列，但表达式只能引用白名单物理列；"
                + "未写清口径时禁止臆造业务表跨表 JOIN。"
                + "例外：级联/下拉/单选/复选中**已启用远程数据源**（optionType=remote）的字段展示名称或按中文分类名过滤时，必须 LEFT JOIN sys_category_tree"
                + "（固定写法：ON ct.id = t.字段 AND ct.category_type=表_字段，取 node_name；禁止 node_value）；"
                + "optionType=text 的文本选项字段禁止 JOIN 分类树；"
                + "部门/用户名称回填允许 JOIN sys_dept/sys_user；audit_status 禁止 JOIN 分类树。\n");
        sb.append("标准调用：`import { getLcData } from '@/api/lc/dataService'`，"
                + "`const res = await getLcData('{code}', params)`，返回在 `res.data`。\n\n");

        appendPageBusinessContext(sb, page, vueSource);

        if (codes.isEmpty()) {
            sb.append("（当前未识别到页面数据服务编码；若需求要求新建汇总服务，请按黄金法则输出 ```json。）\n");
            return sb.toString();
        }

        for (String code : codes) {
            SysLcDataService service = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
            if (service == null) {
                sb.append("#### 数据服务: `").append(code).append("`\n");
                sb.append("- **说明**: 源码或需求引用了该编码，正式表尚无定义；若需新建请输出完整 customSql。\n\n");
                continue;
            }
            sb.append("#### 数据服务: ").append(StringUtils.isNotEmpty(service.getName())
                    ? service.getName() : code).append(" (`").append(code).append("`)\n");
            if (StringUtils.isNotEmpty(service.getRequirementDesc())) {
                sb.append("- **服务需求描述**: ").append(service.getRequirementDesc()).append("\n");
            }
            if (StringUtils.isNotEmpty(service.getCustomSql())) {
                sb.append("- **当前 SQL（修改时请基于此重写，勿另起 code）**:\n```sql\n")
                        .append(service.getCustomSql()).append("\n```\n");
            }
            if (StringUtils.isNotEmpty(service.getReqParamsJson())) {
                sb.append("- **请求参数定义**: ").append(service.getReqParamsJson()).append("\n");
            }
            if (StringUtils.isNotEmpty(service.getResParamsJson())) {
                sb.append("- **响应字段定义（修改后别名须覆盖，页面可能已消费）**: ")
                        .append(service.getResParamsJson()).append("\n");
            }
            sb.append("- **标准调用示例**:\n```javascript\n");
            sb.append("import { getLcData } from '@/api/lc/dataService'\n");
            sb.append("const res = await getLcData('").append(code).append("', {})\n");
            sb.append("// res.data 为数组或对象\n```\n\n");
        }
        return sb.toString();
    }

    private void appendPageBusinessContext(StringBuilder sb, SysLcPageSource page, String vueSource) {
        if (page == null) {
            return;
        }
        if (StringUtils.isNotEmpty(page.getPageDescription())) {
            String desc = page.getPageDescription();
            if (desc.length() > 4000) {
                desc = desc.substring(0, 4000) + "\n…（页面描述已截断）";
            }
            sb.append("#### 页面业务描述（汇总口径权威来源）\n");
            sb.append(desc).append("\n\n");
        }
        String mainTable = unpackMetadataHelper.resolveMainTableName(page.getModelTableName(), vueSource);
        if (StringUtils.isEmpty(mainTable)) {
            return;
        }
        JSONObject meta = unpackMetadataHelper.buildTableMetadata(mainTable);
        sb.append("#### 主表与 input-relate 关系字段（物理列白名单）\n");
        sb.append("- **主表**: `").append(mainTable).append("`\n");
        JSONObject columns = meta.getJSONObject("columns");
        if (columns != null && columns.containsKey(mainTable)) {
            JSONArray mainCols = columns.getJSONArray(mainTable);
            if (mainCols != null && !mainCols.isEmpty()) {
                sb.append("- **主表字段**: ");
                boolean first = true;
                StringBuilder categoryHints = new StringBuilder();
                StringBuilder textOptionHints = new StringBuilder();
                for (int i = 0; i < mainCols.size(); i++) {
                    Object item = mainCols.get(i);
                    String columnName = null;
                    String columnComment = "";
                    String componentType = null;
                    String options = null;
                    String optionType = null;
                    if (item instanceof SysLcModelColumnSimpleVo col) {
                        columnName = col.getColumnName();
                        columnComment = col.getColumnComment() != null ? col.getColumnComment() : "";
                        componentType = col.getComponentType();
                        options = col.getOptions();
                        optionType = col.getOptionType();
                    } else if (item instanceof JSONObject jo) {
                        columnName = jo.getString("columnName");
                        columnComment = jo.getString("columnComment") != null
                                ? jo.getString("columnComment") : "";
                        componentType = jo.getString("componentType");
                        options = jo.getString("options");
                        optionType = jo.getString("optionType");
                    }
                    if (StringUtils.isEmpty(columnName)) {
                        continue;
                    }
                    if (!first) {
                        sb.append(", ");
                    }
                    first = false;
                    sb.append(columnComment).append("[").append(columnName).append("]");
                    if (isRemoteCategoryTreeSelectComponent(componentType, optionType)) {
                        if (categoryHints.length() > 0) {
                            categoryHints.append("\n");
                        }
                        categoryHints.append("  - ").append(columnComment).append("[")
                                .append(columnName).append("]（").append(componentType)
                                .append("，远程数据源）→ category_type=`").append(mainTable).append("_")
                                .append(columnName).append("`；展示名：")
                                .append("LEFT JOIN sys_category_tree ct ON ct.id = t.")
                                .append(columnName).append(" AND ct.category_type = '")
                                .append(mainTable).append("_").append(columnName)
                                .append("'，SELECT ct.node_name");
                    } else if (isSelectLikeComponent(componentType)
                            && LowCodeConstants.OPTION_TYPE_TEXT.equals(optionType)) {
                        if (textOptionHints.length() > 0) {
                            textOptionHints.append("\n");
                        }
                        String optPreview = StringUtils.isEmpty(options) ? ""
                                : (options.length() > 80 ? options.substring(0, 80) + "…" : options);
                        textOptionHints.append("  - ").append(columnComment).append("[")
                                .append(columnName).append("]（").append(componentType)
                                .append("，文本选项）options=`").append(optPreview)
                                .append("`；禁止 JOIN sys_category_tree");
                    }
                }
                sb.append("\n");
                if (categoryHints.length() > 0) {
                    sb.append("- **已启用远程数据源字段（改 SQL 展示名须 JOIN sys_category_tree）**:\n");
                    sb.append(categoryHints).append("\n");
                }
                if (textOptionHints.length() > 0) {
                    sb.append("- **文本选项字段（禁止 JOIN sys_category_tree，按 options 字面值比较/展示）**:\n");
                    sb.append(textOptionHints).append("\n");
                }
            }
        }
        JSONArray relateFields = meta.getJSONArray("relateFields");
        if (relateFields != null && !relateFields.isEmpty()) {
            sb.append("- **关联子模块（columnName → relate 表，可用于按报送类型判空/计数）**:\n");
            for (int i = 0; i < relateFields.size(); i++) {
                JSONObject rf = relateFields.getJSONObject(i);
                if (rf == null) {
                    continue;
                }
                sb.append("  - `").append(rf.getString("columnName")).append("`（")
                        .append(rf.getString("columnComment")).append("）→ `")
                        .append(rf.getString("relate")).append("`")
                        .append(" selectLimit=").append(rf.get("selectLimit")).append("\n");
            }
        }
        sb.append("\n");
    }

    /** 级联/下拉/单选/复选/树选择 */
    private static boolean isSelectLikeComponent(String componentType) {
        return "cascader".equals(componentType)
                || "tree-select".equals(componentType)
                || "select".equals(componentType)
                || "radio".equals(componentType)
                || "checkbox".equals(componentType)
                || "checkbox-group".equals(componentType);
    }

    /**
     * 已启用远程数据源：选项类组件且 optionType 为 remote（空值兼容为 remote）。
     */
    private static boolean isRemoteCategoryTreeSelectComponent(String componentType, String optionType) {
        return isSelectLikeComponent(componentType) && LowCodeConstants.isRemoteOptionType(optionType);
    }
}
