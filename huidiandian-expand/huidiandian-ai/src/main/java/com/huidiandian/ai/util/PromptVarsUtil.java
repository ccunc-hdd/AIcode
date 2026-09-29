package com.huidiandian.ai.util;

import com.huidiandian.ai.domain.RequirementAnalysis;
import com.huidiandian.ai.service.IRequirementAnalysisService;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcRoleWorkPortalService;
import com.huidiandian.lowcode.service.ISysLcWorkPortalConfigService;
import com.huidiandian.lowcode.service.ISysLcWorkbenchConfigService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcSubsystem;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.service.ISysRoleService;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.core.domain.entity.SysDictData;
import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.system.mapper.SysMenuMapper;
import com.huidiandian.system.mapper.SysUserMapper;
import com.huidiandian.system.mapper.SysDeptMapper;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.ai.domain.AuxiliaryRule;
import com.huidiandian.ai.service.IAuxiliaryRuleService;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.ISysLcSubsystemService;
import com.huidiandian.common.utils.DictUtils;
import com.huidiandian.common.utils.StringUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import org.dromara.warm.flow.core.service.InsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 提示词占位符替换工具类（Spring 组件，占位符来源于数据字典 dict_type = 'ai_prompt_tag'）
 * <p>
 * 分组说明：
 * <ul>
 * <li>无需参数：直接查全局数据（系统名称、规则、子系统列表等）</li>
 * <li>需 nodeId：查指定子系统相关数据</li>
 * <li>需 moduleId：查指定模块相关数据</li>
 * <li>需 templateId：查指定模板页面数据</li>
 * <li>需 columnId：查指定字段数据</li>
 * <li>需 dataId：查指定业务数据（由调用方处理）</li>
 * </ul>
 * </p>
 *
 * @author huidiandian
 */
@Component
public class PromptVarsUtil {

    /** 网站信息字典类型 */
    private static final String DICT_TYPE_WEB_INFO = "sys.index.title";
    /** 子系统树类型编码 */
    private static final String CATEGORY_TYPE_NODE = "module_type";
    /** 清洗版数据信息中单个字段值的最大长度（超出截断，避免长文本污染提示词） */
    private static final int CLEAN_DATA_FIELD_MAX_LENGTH = 500;
    /** 自动编写规则说明（字段清单中检出自动编写字段时注入清单开头，引导 AI 生成全局 <AutoWrite> 组件） */
    private static final String AUTO_WRITE_RULE = "> 【自动编写】标注「自动编写(prompt-id=xx,column-id=xx)」的字段已配置 AI 自动编写："
            + "编写编辑表单时须在对应控件前放置全局组件 <AutoWrite>（禁止 import @/components/*）。"
            + "editor 字段模板：<AutoWrite v-model=\"form.列名\" mode=\"editor\" field-comment=\"字段注释\" prompt-id=\"提示词ID\" column-id=\"字段ID\" :module-id=\"modelId\" :data-id=\"currentId\" :form-data=\"form\" :read-only=\"isReadOnly\" />。"
            + "input-relate 字段模板：同上但 mode=\"relate\"，并增加 table-name=\"主表物理名\" column-name=\"列名\"，位置须在 <RelatedField> 之前。"
            + "prompt-id、column-id 必须写成静态字符串属性（雪花ID超出 JS 安全整数范围，禁止数字字面量或数字绑定）；"
            + ":data-id 传当前数据 ID（route.query.id 或 form.id），新增态为空时按钮自动隐藏。";

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISysCategoryTreeService categoryTreeService;

    @Autowired
    private IRequirementAnalysisService requirementAnalysisService;

    @Autowired
    private ISysLcModelService modelService;

    /** 角色工作门户候选（菜单/模块/字段），供自动配置提示词注入 */
    @Autowired(required = false)
    private ISysLcRoleWorkPortalService roleWorkPortalService;

    /** 通用工作门户：关联子模块查询 */
    @Autowired(required = false)
    private ISysLcWorkPortalConfigService workPortalConfigService;

    /** 通用工作台：关联列表模块查询 */
    @Autowired(required = false)
    private ISysLcWorkbenchConfigService workbenchConfigService;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private SysMenuMapper menuMapper;

    @Autowired
    private IAuxiliaryRuleService auxiliaryRuleService;

    @Autowired
    private ISysLcDataService dataService;

    @Autowired
    private ISysLcSubsystemService subsystemService;

    @Autowired
    private ISysLcDataServiceService dataServiceService;

    @Autowired(required = false)
    private InsService insService;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysDeptMapper sysDeptMapper;

    @Value("${server.port:8080}")
    private String serverPort;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    // ==================== 批量替换入口 ====================

    /**
     * 根据全部参数批量替换提示词内容中的占位符
     *
     * @param content    原始提示词内容
     * @param nodeId     子系统ID（可为空）
     * @param moduleId   模块ID（可为空）
     * @param templateId 模板页面ID（可为空）
     * @param columnId   字段ID（可为空）
     * @param dataId     数据编号（可为空）
     * @return 替换后的内容
     */
    public String replaceAll(String content, String nodeId, String moduleId,
            String templateId, String columnId, String dataId, String dataServiceId, String selectedModelIds) {
        return replaceAll(content, nodeId, moduleId, templateId, columnId, dataId, dataServiceId, selectedModelIds, null);
    }

    /**
     * 根据全部参数批量替换提示词内容中的占位符
     *
     * @param content          原始提示词内容
     * @param nodeId           子系统ID（可为空）
     * @param moduleId         模块ID（可为空）
     * @param templateId       模板页面ID（可为空）
     * @param columnId         字段ID（可为空）
     * @param dataId           数据编号（可为空）
     * @param dataServiceId    数据服务ID（可为空）
     * @param selectedModelIds 已选模型IDs（可为空）
     * @param roleId           角色ID（可为空，用于当前角色名称）
     * @return 替换后的内容
     */
    public String replaceAll(String content, String nodeId, String moduleId,
            String templateId, String columnId, String dataId, String dataServiceId, String selectedModelIds,
            String roleId) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        try {
            // 无需参数的占位符
            content = safeReplace("{web_info}", content, this::replaceWebInfo);
            content = safeReplace("{web_summary}", content, this::replaceWebSummary);
            content = safeReplace("{web_content}", content, this::replaceWebContent);
            content = safeReplace("{web_requirement}", content, this::replaceWebRequirement);
            content = safeReplace("{child_nodes}", content, this::replaceChildNodes);
            content = safeReplace("{child_nodes_1}", content, this::replaceChildNodes1);
            content = safeReplace("{child_nodes_12}", content, this::replaceChildNodes12);
            content = safeReplace("{child_nodes_modules}", content, this::replaceChildNodesModules);
            content = safeReplace("{child_nodes_modules_tableNames}", content, this::replaceChildNodesModulesTableNames);
            content = safeReplace("{child_nodes_modules_columns_columnNames}", content, this::replaceChildNodesModulesColumnsColumnNames);
            content = safeReplace("{child_nodes_modules_columns_relate}", content, this::replaceChildNodesModulesColumnsRelate);
            content = safeReplace("{rules}", content, this::replaceRules);
            content = safeReplace("{roles}", content, this::replaceRoles);
            content = safeReplace("{menus}", content, this::replaceMenus);
            content = safeReplace("{recommend_relate}", content, this::replaceRecommendRelate);
            content = safeReplace("{thirdparty_api_docs}", content, this::replaceThirdpartyApiDocs);
            content = safeReplace("{current_role_name}", content, c -> replaceCurrentRoleName(c, roleId));
            if (content.contains("{role_portal_menus}")
                    || content.contains("{role_portal_models}")
                    || content.contains("{role_portal_model_fields}")) {
                Map<String, Object> rolePortalDefaults = loadRolePortalDefaults(roleId);
                content = safeReplace("{role_portal_menus}", content,
                        c -> replaceRolePortalMenus(c, rolePortalDefaults));
                content = safeReplace("{role_portal_models}", content,
                        c -> replaceRolePortalModels(c, rolePortalDefaults));
                content = safeReplace("{role_portal_model_fields}", content,
                        c -> replaceRolePortalModelFields(c, rolePortalDefaults));
            }
            if (content.contains("{lc_candidate_models}")
                    || content.contains("{lc_related_models}")
                    || content.contains("{lc_model_select_fields}")
                    || content.contains("{wp_workbench_pages}")) {
                content = safeReplace("{lc_candidate_models}", content, this::replaceLcCandidateModels);
                content = safeReplace("{lc_related_models}", content, c -> replaceLcRelatedModels(c, moduleId));
                content = safeReplace("{lc_model_select_fields}", content, c -> replaceLcModelSelectFields(c, moduleId));
                content = safeReplace("{wp_workbench_pages}", content, c -> replaceWpWorkbenchPages(c, moduleId));
            }

            // nodeId 相关
            Long nid = null;
            if (StringUtils.isNotEmpty(moduleId)) {
                SysLcModelTable table = modelService.getModelTableById(Long.valueOf(moduleId));
                if (table != null) {
                    nid = table.getCategoryId();
                }
            }
            if (nid == null && StringUtils.isNotEmpty(nodeId)) {
                nid = Long.valueOf(nodeId);
            }
            final Long finalNid = nid;
            content = safeReplace("{target_node}", content, c -> replaceTargetNode(c, finalNid));
            content = safeReplace("{target_node_type}", content, c -> replaceTargetNodeType(c, finalNid));
            content = safeReplace("{target_node_summary}", content, c -> replaceTargetNodeSummary(c, finalNid));
            content = safeReplace("{target_node_requirement_response}", content, c -> replaceTargetNodeRequirementResponse(c, finalNid));
            content = safeReplace("{target_node_modules}", content, c -> replaceTargetNodeModules(c, finalNid));
            content = safeReplace("{target_node_modules_tableNames}", content, c -> replaceTargetNodeModulesTableNames(c, finalNid));
            content = safeReplace("{target_node_modules_with_ids}", content, c -> replaceTargetNodeModulesWithIds(c, finalNid));
            content = safeReplace("{target_node_modules_columns}", content, c -> replaceTargetNodeModulesColumns(c, finalNid));
            content = safeReplace("{target_node_modules_columns_columnNames}", content, c -> replaceTargetNodeModulesColumnsColumnNames(c, finalNid));
            content = safeReplace("{target_node_modules_selectlevel}", content, c -> replaceTargetNodeModulesSelectlevel(c, finalNid));
            content = safeReplace("{target_node_modules_relate}", content, c -> replaceTargetNodeModulesRelate(c, finalNid));
            content = safeReplace("{target_node_modules_templates}", content, c -> replaceTargetNodeModulesTemplates(c, finalNid));
            content = safeReplace("{target_node_template_summary}", content, c -> replaceTargetNodeTemplateSummary(c, finalNid));
            content = safeReplace("{target_nodes_modules_columns_relate}", content, c -> replaceTargetNodesModulesColumnsRelate(c, finalNid));
            content = safeReplace("{target_node_detail_templates}", content, c -> replaceTargetNodeDetailTemplates(c, finalNid));
            content = safeReplace("{wp_subsystem_portals}", content, c -> replaceWpSubsystemPortals(c, finalNid));
            content = safeReplace("{wp_existing_workbench_names}", content, c -> replaceWpExistingWorkbenchNames(c));

            // moduleId 相关
            Long mid = StringUtils.isNotEmpty(moduleId) ? Long.valueOf(moduleId) : null;
            final Long finalMid = mid;
            content = safeReplace("{target_module}", content, c -> replaceTargetModule(c, finalMid));
            content = safeReplace("{module_comment}", content, c -> replaceModuleComment(c, finalMid));
            content = safeReplace("{target_module_tableName}", content, c -> replaceTargetModuleTableName(c, finalMid));
            content = safeReplace("{target_module_columns}", content, c -> replaceTargetModuleColumns(c, finalMid));
            content = safeReplace("{target_module_fields_json}", content, c -> replaceTargetModuleFieldsJson(c, finalMid));
            content = safeReplace("{target_module_statistics}", content, c -> replaceTargetModuleStatistics(c, finalMid));
            content = safeReplace("{target_module_add_json}", content, c -> replaceTargetModuleAddJson(c, finalMid));
            content = safeReplace("{target_module_update_json}", content, c -> replaceTargetModuleUpdateJson(c, finalMid));
            content = safeReplace("{target_module_templates}", content, c -> replaceTargetModuleTemplates(c, finalMid));

            // templateId 特有逻辑
            Long tid = StringUtils.isNotEmpty(templateId) ? Long.valueOf(templateId) : null;
            final Long finalTid = tid;
            content = safeReplace("{target_template}", content, c -> replaceTargetTemplate(c, finalTid));
            content = safeReplace("{target_template_summary}", content, c -> replaceTargetTemplateSummary(c, finalTid));
            content = safeReplace("{target_template_description}", content, c -> replaceTargetTemplateDescription(c, finalTid));
            content = safeReplace("{target_template_resourceFile}", content, c -> replaceTargetTemplateResourceFile(c, finalTid));
            content = safeReplace("{target_template_pageType}", content, c -> replaceTargetTemplatePageType(c, finalTid));
            content = safeReplace("{target_template_html}", content, c -> replaceTargetTemplateHtml(c, finalTid));
            content = safeReplace("{target_template_date_service}", content, c -> replaceTargetTemplateDateService(c, finalTid));

            // columnId 相关
            Long cid = StringUtils.isNotEmpty(columnId) ? Long.valueOf(columnId) : null;
            final Long finalCid = cid;
            content = safeReplace("{target_column}", content, c -> replaceTargetColumn(c, finalCid));

            // dataId 相关
            content = safeReplace("{dataId}", content, c -> replaceVal(c, "{dataId}", dataId != null ? dataId : ""));
            content = safeReplace("{target_data_info}", content, c -> replaceTargetDataInfo(c, finalMid, dataId));
            content = safeReplace("{target_data_clean_info}", content, c -> replaceTargetDataCleanInfo(c, finalMid, dataId, finalCid));
            content = safeReplace("{target_data_workflow}", content, c -> replaceTargetDataWorkflow(c, finalMid, dataId));

            // dataServiceId 相关
            content = safeReplace("{data_service_name}", content, c -> replaceDataServiceName(c, dataServiceId));
            content = safeReplace("{date_service_requirement}", content, c -> replaceDataServiceRequirement(c, dataServiceId));

            // selectedModelIds 相关
            content = safeReplace("{selected_modules_tableNames}", content, c -> replaceSelectedModulesTableNames(c, selectedModelIds));
            content = safeReplace("{selected_modules_columns_columnNames}", content, c -> replaceSelectedModulesColumnsColumnNames(c, selectedModelIds));
        } catch (Exception e) {
            System.err.println("PromptVarsUtil 替换变量发生严重异常: " + e.getMessage());
        }

        return content;
    }

    // ==================== 无需参数 ====================

    /** {thirdparty_api_docs} 动态获取本地第三方厂商接口文档 (OpenAPI 3.0 JSON) */
    public String replaceThirdpartyApiDocs(String content) {
        String url = getApiDocsUrl();
        String value = "";
        try {
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(5))
                    .build();
            java.net.http.HttpResponse<String> response = client.send(request,
                    java.net.http.HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                String jsonStr = response.body();
                try {
                    JSONObject root = JSON.parseObject(jsonStr);
                    JSONObject paths = root.getJSONObject("paths");
                    StringBuilder md = new StringBuilder();
                    if (paths != null) {
                        for (Map.Entry<String, Object> pathEntry : paths.entrySet()) {
                            String path = pathEntry.getKey();
                            JSONObject methods = (JSONObject) pathEntry.getValue();
                            for (Map.Entry<String, Object> methodEntry : methods.entrySet()) {
                                String method = methodEntry.getKey().toUpperCase();
                                JSONObject op = (JSONObject) methodEntry.getValue();
                                String summary = op.getString("summary");
                                if (summary == null)
                                    summary = op.getString("operationId");
                                md.append("- 接口路径: `").append(path).append("` (").append(method).append(")\n");
                                if (summary != null) {
                                    md.append("  描述: ").append(summary).append("\n");
                                }
                            }
                        }
                    }
                    value = md.length() > 0 ? md.toString() : "无接口数据";
                } catch (Exception ex) {
                    value = "解析接口文档失败: " + ex.getMessage();
                }
            } else {
                value = "获取接口文档失败，HTTP状态码: " + response.statusCode();
            }
        } catch (Exception e) {
            value = "无法连接本地接口文档服务，地址: " + url + "，原因: " + e.getMessage();
        }
        return replaceVal(content, "{thirdparty_api_docs}", value);
    }

    /** 动态获取并组装本地接口文档访问地址 */
    private String getApiDocsUrl() {
        String cleanedCtx = contextPath == null ? "" : contextPath.trim();
        if (cleanedCtx.endsWith("/")) {
            cleanedCtx = cleanedCtx.substring(0, cleanedCtx.length() - 1);
        }
        // 部署到外网或生产环境时，由于后端 HttpClient 是在其内部访问自身接口，
        // 100% 的最佳实践是直接使用本地环回地址 (127.0.0.1) 和启动端口访问。
        // 这能完美避开：外网域名 DNS 解析失败、Nginx 代理转发限制、防火墙拦截以及 HTTPS 证书 local 不信任问题。
        return "http://127.0.0.1:" + serverPort + cleanedCtx + "/v3/api-docs/thirdparty";
    }

    /** {web_info} 系统名称（从参数配置 sys.index.title 读取） */
    public String replaceWebInfo(String content) {
        String value = configService.selectConfigByKey(DICT_TYPE_WEB_INFO);
        return replaceVal(content, "{web_info}", value != null ? value : "");
    }

    public String replaceWebSummary(String content) {
        RequirementAnalysis analysis = requirementAnalysisService.getById(1L);

        String value = analysis != null && analysis.getSummary() != null ? analysis.getSummary() : "暂未填写";
        return replaceVal(content, "{web_summary}", value);
    }

    /** {web_content} 系统需求分析（从需求分析模块读取 responseContent 字段） */
    public String replaceWebContent(String content) {
        RequirementAnalysis analysis = requirementAnalysisService.getById(1L);
        String value = analysis != null && analysis.getResponseContent() != null ? analysis.getResponseContent()
                : "暂未填写";
        return replaceVal(content, "{web_content}", value);
    }

    /** {web_requirement} 系统需求说明（从需求分析模块读取 requirementContent 字段） */
    public String replaceWebRequirement(String content) {
        RequirementAnalysis analysis = requirementAnalysisService.getById(1L);
        String value = analysis != null && analysis.getRequirementContent() != null ? analysis.getRequirementContent()
                : "暂未填写";
        // 过滤 HTML 标签，确保输出纯文本
        if (StringUtils.isNotEmpty(value)) {
            value = value.replaceAll("<[^>]*>", "");
        }
        return replaceVal(content, "{web_requirement}", value);
    }

    /** {child_nodes} 所有子系统名称，逗号分隔 */
    public String replaceChildNodes(String content) {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(CATEGORY_TYPE_NODE);
        query.setStatus("0");
        List<SysCategoryTree> nodes = categoryTreeService.selectSysCategoryTreeList(query);
        String value = nodes.stream()
                .filter(node -> !"module_type_root".equals(node.getNodeValue()))
                .sorted(Comparator.comparing(SysCategoryTree::getOrderNum, Comparator.nullsLast(Integer::compareTo)))
                .map(SysCategoryTree::getNodeName)
                .collect(Collectors.joining("、"));
        return replaceVal(content, "{child_nodes}", value);
    }

    /** {child_nodes_1} 一级子系统名称 */
    public String replaceChildNodes1(String content) {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(CATEGORY_TYPE_NODE);
        query.setStatus("0");
        List<SysCategoryTree> nodes = categoryTreeService.selectSysCategoryTreeList(query);

        SysCategoryTree rootNode = nodes.stream()
                .filter(n -> "module_type_root".equals(n.getNodeValue()))
                .findFirst()
                .orElse(null);
        Long rootId = rootNode != null ? rootNode.getId() : 1L;

        String value = nodes.stream()
                .filter(n -> rootId.equals(n.getParentId()))
                .map(SysCategoryTree::getNodeName)
                .collect(Collectors.joining("、"));
        return replaceVal(content, "{child_nodes_1}", value);
    }

    /** {child_nodes_12} 一级和二级子系统名称 */
    public String replaceChildNodes12(String content) {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(CATEGORY_TYPE_NODE);
        query.setStatus("0");
        List<SysCategoryTree> nodes = categoryTreeService.selectSysCategoryTreeList(query);

        SysCategoryTree rootNode = nodes.stream()
                .filter(n -> "module_type_root".equals(n.getNodeValue()))
                .findFirst()
                .orElse(null);
        Long rootId = rootNode != null ? rootNode.getId() : 1L;

        List<Long> level1Ids = nodes.stream()
                .filter(n -> rootId.equals(n.getParentId()))
                .map(SysCategoryTree::getId)
                .collect(Collectors.toList());

        String value = nodes.stream()
                .filter(n -> rootId.equals(n.getParentId())
                        || (n.getParentId() != null && level1Ids.contains(n.getParentId())))
                .map(SysCategoryTree::getNodeName)
                .collect(Collectors.joining("、"));
        return replaceVal(content, "{child_nodes_12}", value);
    }

    /** {child_nodes_modules} 所有子系统名称和下级模块名称 */
    public String replaceChildNodesModules(String content) {
        List<SysCategoryTree> nodes = queryNodes(null);
        StringBuilder sb = new StringBuilder();
        for (SysCategoryTree node : nodes) {
            sb.append(node.getNodeName()).append("：");
            List<SysLcModelTable> tables = queryModulesByNodeId(node.getId());
            sb.append(tables.stream().map(SysLcModelTable::getModuleName).collect(Collectors.joining("、")));
            sb.append("；\n");
        }
        return replaceVal(content, "{child_nodes_modules}", sb.toString());
    }

    /** {child_nodes_modules_tableNames} 所有子系统+模块+表名 */
    public String replaceChildNodesModulesTableNames(String content) {
        List<SysCategoryTree> nodes = queryNodes(null);
        StringBuilder sb = new StringBuilder();
        for (SysCategoryTree node : nodes) {
            sb.append(node.getNodeName()).append("：");
            List<SysLcModelTable> tables = queryModulesByNodeId(node.getId());
            sb.append(tables.stream().map(t -> t.getModuleName() + "(" + t.getTableName() + ")")
                    .collect(Collectors.joining("、")));
            sb.append("；\n");
        }
        return replaceVal(content, "{child_nodes_modules_tableNames}", sb.toString());
    }

    /** {child_nodes_modules_columns_columnNames} 所有模块字段（含英文名） */
    public String replaceChildNodesModulesColumnsColumnNames(String content) {
        String value = buildAllModulesColumnsWithName();
        return replaceVal(content, "{child_nodes_modules_columns_columnNames}", value);
    }

    /** {child_nodes_modules_columns_relate} 所有子系统模块的相关字段详情 */
    public String replaceChildNodesModulesColumnsRelate(String content) {
        String value = buildAllModulesColumnsRelate();
        if (value.isEmpty()) {
            return replaceVal(content, "{child_nodes_modules_columns_relate}", "");
        }
        return replaceVal(content, "{child_nodes_modules_columns_relate}", "子系统的业务模块有以下相关字段关联表：\n" + value);
    }

    /** {rules} 获取辅助规则内容（从 ai_auxiliary_rule 表实时读取） */
    public String replaceRules(String content) {
        AuxiliaryRule rule = auxiliaryRuleService.selectOrCreate();
        String value = rule != null ? rule.getRuleContent() : "";
        return replaceVal(content, "{rules}", value);
    }

    /** {roles} 角色详情（从 sys_role 角色表读取） */
    public String replaceRoles(String content) {
        List<SysRole> roles = roleService.selectRoleAll();
        String value = roles == null ? ""
                : roles.stream()
                        .filter(r -> "0".equals(r.getStatus()) && !"2".equals(r.getDelFlag()))
                        .map(r -> r.getRoleName() + "(" + r.getRoleKey() + ")")
                        .collect(Collectors.joining("；"));
        return replaceVal(content, "{roles}", value);
    }

    /** {current_role_name} 当前角色上下文（名称 + 权限字符 + 备注） */
    public String replaceCurrentRoleName(String content, String roleId) {
        String roleDesc = "";
        if (StringUtils.isNotEmpty(roleId)) {
            try {
                SysRole role = roleService.selectRoleById(Long.valueOf(roleId));
                if (role != null) {
                    roleDesc = buildRoleDesc(role);
                }
            } catch (Exception e) {
                // ignore
            }
        }
        String replaced = replaceVal(content, "{current_role_name}", roleDesc);
        // 兼容模板中字面量「XXX(当前角色名称)」写法
        if (StringUtils.isNotEmpty(roleDesc) && replaced.contains("XXX(当前角色名称)")) {
            replaced = replaced.replace("XXX(当前角色名称)", roleDesc);
        }
        if (StringUtils.isNotEmpty(roleDesc) && replaced.contains("XXX")) {
            replaced = replaced.replace("XXX", roleDesc);
        }
        return replaced;
    }

    /**
     * 组装角色描述，供模型按职责差异化分配菜单。
     * 示例：业务管理员（权限字符：biz_admin；职责：负责业务数据审核）
     */
    private String buildRoleDesc(SysRole role) {
        String name = role.getRoleName() != null ? role.getRoleName() : "";
        StringBuilder sb = new StringBuilder(name);
        boolean hasKey = StringUtils.isNotEmpty(role.getRoleKey());
        boolean hasRemark = StringUtils.isNotEmpty(role.getRemark());
        if (hasKey || hasRemark) {
            sb.append("（");
            if (hasKey) {
                sb.append("权限字符：").append(role.getRoleKey());
            }
            if (hasKey && hasRemark) {
                sb.append("；");
            }
            if (hasRemark) {
                sb.append("职责：").append(role.getRemark());
            }
            sb.append("）");
        }
        return sb.toString();
    }

    /** {menus} 当前系统管理端菜单（从 sys_menu 表实时读取） */
    public String replaceMenus(String content) {
        SysMenu menu = new SysMenu();
        // 0-管理端
        menu.setDisplayRange("0");
        // 0-正常
        menu.setStatus("0");
        List<SysMenu> menuList = menuMapper.selectMenuList(menu).stream()
                .filter(m -> !"F".equals(m.getMenuType()))
                .collect(Collectors.toList());
        List<SysMenu> menuTree = menuService.buildMenuTree(menuList);
        StringBuilder sb = new StringBuilder();
        buildMenuTreeText(menuTree, sb, "");
        return replaceVal(content, "{menus}", sb.toString());
    }

    /** 递归构建菜单树文本（含 id，供智配权限按真实菜单回写） */
    private void buildMenuTreeText(List<SysMenu> nodes, StringBuilder sb, String indent) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        for (SysMenu node : nodes) {
            sb.append(indent).append("- [").append(node.getId()).append("] ").append(node.getMenuName());
            if ("M".equals(node.getMenuType())) {
                sb.append(" (目录)");
            } else if ("C".equals(node.getMenuType())) {
                sb.append(" (菜单)");
            }
            sb.append("\n");
            buildMenuTreeText(node.getChildren(), sb, indent + "  ");
        }
    }

    /** {recommend_relate} 根据是否推荐相关字段来拼接语句 */
    public String replaceRecommendRelate(String content) {
        return replaceVal(content, "{recommend_relate}", "不要推荐相关字段，字段的物理名称不要使用title、desc、status等保留关键字。");
    }

    /** {role_portal_menus} 当前角色可选的工作门户快捷菜单页 */
    public String replaceRolePortalMenus(String content, Map<String, Object> defaults) {
        if (defaults == null) {
            return replaceVal(content, "{role_portal_menus}", "（无：当前角色未分配任何菜单页，禁止编造 id）");
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> menus = (List<Map<String, Object>>) defaults.get("menus");
        StringBuilder sb = new StringBuilder();
        if (menus != null) {
            for (Map<String, Object> menu : menus) {
                if (menu == null || menu.get("id") == null) {
                    continue;
                }
                sb.append("- [").append(menu.get("id")).append("] ")
                        .append(menu.get("menuName") != null ? menu.get("menuName") : "")
                        .append(" (菜单)\n");
            }
        }
        if (sb.length() == 0) {
            sb.append("（无：当前角色未分配任何菜单页，禁止编造 id）");
        }
        return replaceVal(content, "{role_portal_menus}", sb.toString());
    }

    /** {role_portal_models} 当前角色可选的主要业务模块 */
    public String replaceRolePortalModels(String content, Map<String, Object> defaults) {
        if (defaults == null) {
            return replaceVal(content, "{role_portal_models}", "（无：当前角色未分配任何业务模块，禁止编造 id）");
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> models = (List<Map<String, Object>>) defaults.get("models");
        StringBuilder sb = new StringBuilder();
        if (models != null) {
            for (Map<String, Object> model : models) {
                if (model == null || model.get("id") == null) {
                    continue;
                }
                sb.append("- [").append(model.get("id")).append("] ")
                        .append(model.get("moduleName") != null ? model.get("moduleName") : "")
                        .append(" (")
                        .append(model.get("tableName") != null ? model.get("tableName") : "")
                        .append(")\n");
            }
        }
        if (sb.length() == 0) {
            sb.append("（无：当前角色未分配任何业务模块，禁止编造 id）");
        }
        return replaceVal(content, "{role_portal_models}", sb.toString());
    }

    /** {role_portal_model_fields} 候选模块可用于统计分析的字段 */
    public String replaceRolePortalModelFields(String content, Map<String, Object> defaults) {
        if (defaults == null) {
            return replaceVal(content, "{role_portal_model_fields}", "");
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> models = (List<Map<String, Object>>) defaults.get("models");
        @SuppressWarnings("unchecked")
        Map<Object, Map<String, List<Map<String, Object>>>> modelFields =
                (Map<Object, Map<String, List<Map<String, Object>>>>) defaults.get("modelFields");
        if (models == null || models.isEmpty()) {
            return replaceVal(content, "{role_portal_model_fields}", "");
        }
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(models.size(), 8);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> model = models.get(i);
            if (model == null || model.get("id") == null) {
                continue;
            }
            Object modelId = model.get("id");
            String modelName = model.get("moduleName") != null ? String.valueOf(model.get("moduleName")) : "";
            sb.append("模块 [").append(modelId).append("] ").append(modelName).append("：\n");
            Map<String, List<Map<String, Object>>> fields = resolveModelFields(modelId, modelFields);
            List<Map<String, Object>> selectFields = fields.get("selectFields");
            List<Map<String, Object>> numberFields = fields.get("numberFields");
            sb.append("  - 分类统计字段(category)：");
            sb.append(formatFieldList(selectFields)).append("\n");
            sb.append("  - 数量统计字段(number)：");
            sb.append(formatFieldList(numberFields)).append("\n");
        }
        return replaceVal(content, "{role_portal_model_fields}", sb.toString());
    }

    private static final int LC_CANDIDATE_MODEL_LIMIT = 40;

    /** {lc_candidate_models} 低代码候选业务模块（门户/工作台自动配置） */
    public String replaceLcCandidateModels(String content) {
        StringBuilder sb = new StringBuilder();
        try {
            SysLcModelTable query = new SysLcModelTable();
            query.setDelFlag("0");
            List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
            if (tables != null) {
                int limit = Math.min(tables.size(), LC_CANDIDATE_MODEL_LIMIT);
                for (int i = 0; i < limit; i++) {
                    SysLcModelTable t = tables.get(i);
                    if (t == null || t.getId() == null) {
                        continue;
                    }
                    sb.append("- [").append(t.getId()).append("] ")
                            .append(t.getModuleName() != null ? t.getModuleName() : "")
                            .append(" (")
                            .append(t.getTableName() != null ? t.getTableName() : "")
                            .append(")\n");
                }
            }
        } catch (Exception e) {
            System.err.println("加载候选业务模块失败: " + e.getMessage());
        }
        if (sb.length() == 0) {
            sb.append("（无：系统中暂无可用业务模块，禁止编造 id）");
        }
        return replaceVal(content, "{lc_candidate_models}", sb.toString());
    }

    /** {lc_related_models} 指定主模块的关联子模块，并附带各子模块的孙模块（右侧列表候选） */
    public String replaceLcRelatedModels(String content, String moduleId) {
        if (StringUtils.isEmpty(moduleId)) {
            return replaceVal(content, "{lc_related_models}", "（未指定主模块）");
        }
        StringBuilder sb = new StringBuilder();
        try {
            Long mid = Long.valueOf(moduleId);
            List<SysLcModelTable> related = listLcRelatedModels(mid);
            if (related != null) {
                sb.append("【与主模块关联的子模块（leftModelId、categories.subModelIds 必须从此选，禁止用右侧孙模块）】\n");
                for (SysLcModelTable t : related) {
                    if (t == null || t.getId() == null) {
                        continue;
                    }
                    sb.append("- [").append(t.getId()).append("] ")
                            .append(t.getModuleName() != null ? t.getModuleName() : "")
                            .append(" (")
                            .append(t.getTableName() != null ? t.getTableName() : "")
                            .append(")\n");
                }
                // 工作台右侧列表须选「左侧模块」的关联模块（孙模块），一并注入供 AI 选择
                if (workbenchConfigService != null) {
                    boolean anyGrand = false;
                    StringBuilder grandSb = new StringBuilder();
                    for (SysLcModelTable t : related) {
                        if (t == null || t.getId() == null) {
                            continue;
                        }
                        List<SysLcModelTable> grands = workbenchConfigService.listRelatedListModels(t.getId());
                        if (grands == null || grands.isEmpty()) {
                            continue;
                        }
                        anyGrand = true;
                        grandSb.append("左侧 [").append(t.getId()).append("] ")
                                .append(t.getModuleName() != null ? t.getModuleName() : "")
                                .append(" 的右侧候选：\n");
                        for (SysLcModelTable g : grands) {
                            if (g == null || g.getId() == null) {
                                continue;
                            }
                            grandSb.append("  - [").append(g.getId()).append("] ")
                                    .append(g.getModuleName() != null ? g.getModuleName() : "")
                                    .append(" (")
                                    .append(g.getTableName() != null ? g.getTableName() : "")
                                    .append(")\n");
                        }
                    }
                    if (anyGrand) {
                        sb.append("\n【仅 rightModelId 可用：须对应当前 leftModelId 的孙模块，不可用于分类子模块】\n");
                        sb.append(grandSb);
                    } else {
                        sb.append("\n【右侧数据列表】无孙模块候选，rightModelId 可返回 null\n");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("加载关联子模块失败: " + e.getMessage());
        }
        if (sb.length() == 0) {
            sb.append("无");
        }
        return replaceVal(content, "{lc_related_models}", sb.toString());
    }

    private List<SysLcModelTable> listLcRelatedModels(Long mid) {
        if (workbenchConfigService != null) {
            return workbenchConfigService.listRelatedListModels(mid);
        }
        if (workPortalConfigService != null) {
            return workPortalConfigService.listSubModels(mid);
        }
        return null;
    }

    /** {lc_model_select_fields} 指定主模块可用于查询条件的选择类字段 */
    public String replaceLcModelSelectFields(String content, String moduleId) {
        if (StringUtils.isEmpty(moduleId)) {
            return replaceVal(content, "{lc_model_select_fields}", "（未指定主模块）");
        }
        StringBuilder sb = new StringBuilder();
        try {
            Long mid = Long.valueOf(moduleId);
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(mid);
            if (columns != null) {
                for (SysLcModelColumn col : columns) {
                    if (col == null || StringUtils.isEmpty(col.getColumnName()) || "2".equals(col.getDelFlag())
                            || LowCodeConstants.SYSTEM_FIELDS.stream()
                            .anyMatch(f -> f != null && f.equalsIgnoreCase(col.getColumnName().trim()))) {
                        continue;
                    }
                    String ct = col.getComponentType() == null ? "" : col.getComponentType();
                    if ("select".equals(ct) || "radio".equals(ct) || "checkbox".equals(ct)
                            || "checkbox-group".equals(ct) || "cascader".equals(ct)
                            || "switch".equals(ct) || "select-multiple".equals(ct)) {
                        sb.append("- ").append(col.getColumnName()).append(" (")
                                .append(col.getColumnComment() != null ? col.getColumnComment() : col.getColumnName())
                                .append(", ").append(ct).append(")\n");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("加载模块查询字段失败: " + e.getMessage());
        }
        if (sb.length() == 0) {
            sb.append("无");
        }
        return replaceVal(content, "{lc_model_select_fields}", sb.toString());
    }

    /** {wp_workbench_pages} 工作台类型动态页面候选（有 moduleId 时仅返回该主模块下的工作台页） */
    public String replaceWpWorkbenchPages(String content, String moduleId) {
        StringBuilder sb = new StringBuilder();
        try {
            SysLcPageSource query = new SysLcPageSource();
            query.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);
            if (StringUtils.isNotEmpty(moduleId)) {
                query.setModelId(Long.valueOf(moduleId));
            }
            List<SysLcPageSource> pages = dynamicPageService.selectSourceList(query);
            if (pages != null) {
                int limit = Math.min(pages.size(), 30);
                for (int i = 0; i < limit; i++) {
                    SysLcPageSource p = pages.get(i);
                    if (p == null || p.getId() == null) {
                        continue;
                    }
                    sb.append("- [").append(p.getId()).append("] ")
                            .append(p.getPageName() != null ? p.getPageName() : "");
                    if (p.getModelId() != null) {
                        sb.append(" (modelId=").append(p.getModelId()).append(")");
                    }
                    sb.append("\n");
                }
            }
        } catch (Exception e) {
            System.err.println("加载工作台页面失败: " + e.getMessage());
        }
        if (sb.length() == 0) {
            if (StringUtils.isEmpty(moduleId)) {
                sb.append("（未指定主模块，本轮可不填 workbenchPageId）");
            } else {
                sb.append("无（当前主模块下暂无工作台页面）");
            }
        }
        return replaceVal(content, "{wp_workbench_pages}", sb.toString());
    }

    private Map<String, Object> loadRolePortalDefaults(String roleId) {
        if (roleWorkPortalService == null || StringUtils.isEmpty(roleId)) {
            return null;
        }
        try {
            return roleWorkPortalService.buildDefaults(Long.valueOf(roleId));
        } catch (Exception e) {
            System.err.println("加载角色工作门户候选失败: " + e.getMessage());
            return null;
        }
    }

    private Map<String, List<Map<String, Object>>> resolveModelFields(Object modelId,
            Map<Object, Map<String, List<Map<String, Object>>>> modelFields) {
        Map<String, List<Map<String, Object>>> fields = null;
        if (modelFields != null) {
            fields = modelFields.get(modelId);
            if (fields == null) {
                fields = modelFields.get(String.valueOf(modelId));
            }
            if (fields == null) {
                try {
                    fields = modelFields.get(Long.valueOf(String.valueOf(modelId)));
                } catch (Exception ignored) {
                    // ignore
                }
            }
        }
        if (fields != null
                && (((fields.get("selectFields") != null && !fields.get("selectFields").isEmpty())
                || (fields.get("numberFields") != null && !fields.get("numberFields").isEmpty())))) {
            return fields;
        }
        // defaults 仅预装前 3 个模块字段，其余按需补齐
        Map<String, List<Map<String, Object>>> loaded = new HashMap<>();
        List<Map<String, Object>> selectFields = new ArrayList<>();
        List<Map<String, Object>> numberFields = new ArrayList<>();
        try {
            Long id = Long.valueOf(String.valueOf(modelId));
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(id);
            if (columns != null) {
                for (SysLcModelColumn col : columns) {
                    if (col == null || StringUtils.isEmpty(col.getColumnName()) || "2".equals(col.getDelFlag())
                            || LowCodeConstants.SYSTEM_FIELDS.stream()
                            .anyMatch(f -> f != null && f.equalsIgnoreCase(col.getColumnName().trim()))) {
                        continue;
                    }
                    String ct = col.getComponentType() == null ? "" : col.getComponentType();
                    Map<String, Object> field = new HashMap<>();
                    field.put("columnName", col.getColumnName());
                    field.put("columnComment", col.getColumnComment());
                    if ("select".equals(ct) || "radio".equals(ct) || "checkbox".equals(ct)
                            || "checkbox-group".equals(ct) || "cascader".equals(ct)
                            || "switch".equals(ct) || "select-multiple".equals(ct)) {
                        selectFields.add(field);
                    } else if ("number".equals(ct) || "input-number".equals(ct)
                            || (col.getColumnType() != null && col.getColumnType().toLowerCase().contains("int"))
                            || (col.getColumnType() != null && col.getColumnType().toLowerCase().contains("decimal"))
                            || (col.getColumnType() != null && col.getColumnType().toLowerCase().contains("numeric"))) {
                        numberFields.add(field);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("补齐模块字段失败 modelId=" + modelId + ": " + e.getMessage());
        }
        loaded.put("selectFields", selectFields);
        loaded.put("numberFields", numberFields);
        return loaded;
    }

    private String formatFieldList(List<Map<String, Object>> fields) {
        if (fields == null || fields.isEmpty()) {
            return "无";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            Map<String, Object> f = fields.get(i);
            if (f == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(f.get("columnName"));
            Object comment = f.get("columnComment");
            if (comment != null && StringUtils.isNotEmpty(String.valueOf(comment))) {
                sb.append("(").append(comment).append(")");
            }
        }
        return sb.length() > 0 ? sb.toString() : "无";
    }

    // ==================== 需要 nodeId ====================

    /** {target_node} 当前子系统节点名称 */
    public String replaceTargetNode(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node}", "");
        SysCategoryTree node = categoryTreeService.selectSysCategoryTreeById(nodeId);
        return replaceVal(content, "{target_node}", node != null ? node.getNodeName() : "");
    }

    /** {target_node_type} 当前子系统节点类别 */
    public String replaceTargetNodeType(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_type}", "");
        SysCategoryTree node = categoryTreeService.selectSysCategoryTreeById(nodeId);
        return replaceVal(content, "{target_node_type}", node != null ? node.getNodeValue() : "");
    }

    /** {target_node_summary} 当前子系统节点简介（extData 字段中存储） */
    public String replaceTargetNodeSummary(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_summary}", "");
        if (nodeId == 0L) {
            return replaceVal(content, "{target_node_summary}", "");
        }
        SysLcSubsystem query = new SysLcSubsystem();
        query.setCategoryId(nodeId);
        List<SysLcSubsystem> list = subsystemService.selectSysLcSubsystemList(query);
        String value = (list != null && !list.isEmpty()) ? list.get(0).getProjectRequirement() : "";
        // 过滤 HTML 标签，确保输出纯文本
        if (StringUtils.isNotEmpty(value)) {
            value = value.replaceAll("<[^>]*>", "");
        }
        return replaceVal(content, "{target_node_summary}", value != null ? value : "");
    }

    /** {target_node_requirement_response} 根据 nodeId (categoryId) 获取子系统的需求响应字段 */
    public String replaceTargetNodeRequirementResponse(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_requirement_response}", "");
        if (nodeId == 0L) {
            return replaceVal(content, "{target_node_requirement_response}", "");
        }
        SysLcSubsystem query = new SysLcSubsystem();
        query.setCategoryId(nodeId);
        List<SysLcSubsystem> list = subsystemService.selectSysLcSubsystemList(query);
        String value = (list != null && !list.isEmpty()) ? list.get(0).getRequirementResponse() : "";
        // 过滤 HTML 标签，确保输出纯文本
        if (StringUtils.isNotEmpty(value)) {
            value = value.replaceAll("<[^>]*>", "");
        }
        return replaceVal(content, "{target_node_requirement_response}", value != null ? value : "");
    }



    /** {target_node_modules} 当前子系统节点下所有模块名称 */
    public String replaceTargetNodeModules(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules}", "");
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        String value = tables.stream().map(SysLcModelTable::getModuleName).collect(Collectors.joining("、"));
        return replaceVal(content, "{target_node_modules}", value);
    }

    /** {target_node_modules_tableNames} 当前子系统下所有模块名称和表名 */
    public String replaceTargetNodeModulesTableNames(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules_tableNames}", "");
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        String value = tables.stream()
                .map(t -> t.getModuleName() + "(" + t.getTableName() + ")")
                .collect(Collectors.joining("、"));
        return replaceVal(content, "{target_node_modules_tableNames}", value);
    }

    /**
     * {target_node_modules_with_ids} 当前子系统模块（含真实 id），供门户/工作台推荐选用 mainModelId 等
     */
    public String replaceTargetNodeModulesWithIds(String content, Long nodeId) {
        if (nodeId == null) {
            return replaceVal(content, "{target_node_modules_with_ids}", "（未指定子系统）");
        }
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        StringBuilder sb = new StringBuilder();
        for (SysLcModelTable t : tables) {
            if (t == null || t.getId() == null) {
                continue;
            }
            sb.append("- [").append(t.getId()).append("] ")
                    .append(t.getModuleName() != null ? t.getModuleName() : "")
                    .append(" (")
                    .append(t.getTableName() != null ? t.getTableName() : "")
                    .append(")\n");
        }
        if (sb.length() == 0) {
            sb.append("（无：该子系统下暂无业务模块，禁止编造 id）");
        }
        return replaceVal(content, "{target_node_modules_with_ids}", sb.toString());
    }

    /**
     * {wp_subsystem_portals} 当前子系统已配置的通用工作门户（含主模块），供工作台补推
     */
    public String replaceWpSubsystemPortals(String content, Long nodeId) {
        if (nodeId == null) {
            return replaceVal(content, "{wp_subsystem_portals}", "（未指定子系统）");
        }
        if (workPortalConfigService == null) {
            return replaceVal(content, "{wp_subsystem_portals}", "（工作门户服务不可用）");
        }
        StringBuilder sb = new StringBuilder();
        try {
            SysLcWorkPortalConfig query = new SysLcWorkPortalConfig();
            query.setCategoryId(nodeId);
            List<SysLcWorkPortalConfig> list = workPortalConfigService.selectList(query);
            if (list != null) {
                for (SysLcWorkPortalConfig p : list) {
                    if (p == null) {
                        continue;
                    }
                    sb.append("- 门户名称=").append(p.getPortalName() != null ? p.getPortalName() : "")
                            .append("；mainModelId=").append(p.getMainModelId() != null ? p.getMainModelId() : "")
                            .append("；主模块=").append(p.getMainModelName() != null ? p.getMainModelName() : "")
                            .append("\n");
                }
            }
        } catch (Exception e) {
            System.err.println("加载子系统工作门户失败: " + e.getMessage());
        }
        if (sb.length() == 0) {
            sb.append("（无：该子系统下尚无工作门户配置）");
        }
        return replaceVal(content, "{wp_subsystem_portals}", sb.toString());
    }

    /** {wp_existing_workbench_names} 已存在的通用工作台名称列表（按名称判重跳过） */
    public String replaceWpExistingWorkbenchNames(String content) {
        if (workbenchConfigService == null) {
            return replaceVal(content, "{wp_existing_workbench_names}", "（工作台服务不可用）");
        }
        StringBuilder sb = new StringBuilder();
        try {
            SysLcWorkbenchConfig query = new SysLcWorkbenchConfig();
            List<SysLcWorkbenchConfig> list = workbenchConfigService.selectList(query);
            if (list != null) {
                for (SysLcWorkbenchConfig w : list) {
                    if (w == null || StringUtils.isEmpty(w.getWorkbenchName())) {
                        continue;
                    }
                    sb.append("- ").append(w.getWorkbenchName()).append("\n");
                }
            }
        } catch (Exception e) {
            System.err.println("加载工作台名称失败: " + e.getMessage());
        }
        if (sb.length() == 0) {
            sb.append("（无）");
        }
        return replaceVal(content, "{wp_existing_workbench_names}", sb.toString());
    }

    /** {target_node_modules_columns} 当前子系统所有模块的业务字段名称 */
    public String replaceTargetNodeModulesColumns(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules_columns}", "");
        String value = buildNodeModulesColumns(nodeId, false);
        return replaceVal(content, "{target_node_modules_columns}", value);
    }

    /** {target_node_modules_columns_columnNames} 当前子系统所有模块字段（含英文名） */
    public String replaceTargetNodeModulesColumnsColumnNames(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules_columns_columnNames}", "");
        String value = buildNodeModulesColumns(nodeId, true);
        return replaceVal(content, "{target_node_modules_columns_columnNames}", value);
    }

    /** {target_node_modules_selectlevel} 当前子系统每个模块的选项类字段（远程分类树 / 文本选项） */
    public String replaceTargetNodeModulesSelectlevel(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules_selectlevel}", "");
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        StringBuilder sb = new StringBuilder();
        for (SysLcModelTable table : tables) {
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            String tableName = table.getTableName();
            List<String> remoteCols = new ArrayList<>();
            List<String> textCols = new ArrayList<>();
            for (SysLcModelColumn c : columns) {
                if (!isSelectLikeComponent(c.getComponentType())) {
                    continue;
                }
                String comment = c.getColumnComment() != null ? c.getColumnComment() : "";
                String colName = c.getColumnName();
                String typeLabel = categoryComponentLabel(c.getComponentType());
                if (LowCodeConstants.isRemoteOptionType(c.getOptionType())) {
                    String categoryType = tableName + "_" + colName;
                    remoteCols.add(comment + "[" + colName + "](" + typeLabel
                            + ", 远程数据源, optionType=remote, category_type=" + categoryType + ")");
                } else {
                    String opt = c.getOptions() != null ? c.getOptions() : "";
                    String optPreview = opt.length() > 60 ? opt.substring(0, 60) + "…" : opt;
                    textCols.add(comment + "[" + colName + "](" + typeLabel
                            + ", 文本选项, optionType=text, options=" + optPreview + ")");
                }
            }
            if (!remoteCols.isEmpty() || !textCols.isEmpty()) {
                sb.append(table.getModuleName()).append("（表 `").append(tableName).append("`）");
                if (!remoteCols.isEmpty()) {
                    sb.append(" 远程数据源：").append(String.join("、", remoteCols))
                            .append("；展示名称须 JOIN sys_category_tree 取 node_name");
                }
                if (!textCols.isEmpty()) {
                    if (!remoteCols.isEmpty()) {
                        sb.append("；");
                    }
                    sb.append(" 文本选项：").append(String.join("、", textCols))
                            .append("；禁止 JOIN sys_category_tree");
                }
                sb.append("。\n");
            }
        }
        return replaceVal(content, "{target_node_modules_selectlevel}", sb.toString());
    }

    /** 级联/下拉/单选/复选/树选择/嵌套选择 */
    private static boolean isSelectLikeComponent(String componentType) {
        return "cascader".equals(componentType)
                || "tree-select".equals(componentType)
                || "select".equals(componentType)
                || "radio".equals(componentType)
                || "checkbox".equals(componentType)
                || "checkbox-group".equals(componentType)
                || "nested-select".equals(componentType);
    }

    private static String categoryComponentLabel(String componentType) {
        if ("cascader".equals(componentType)) {
            return "级联";
        }
        if ("tree-select".equals(componentType)) {
            return "树选择";
        }
        if ("select".equals(componentType) || "nested-select".equals(componentType)) {
            return "下拉选项";
        }
        if ("radio".equals(componentType)) {
            return "单选";
        }
        if ("checkbox".equals(componentType) || "checkbox-group".equals(componentType)) {
            return "复选";
        }
        return componentType != null ? componentType : "选择";
    }

    /** {target_node_modules_relate} 当前子系统每个模块的相关字段 */
    public String replaceTargetNodeModulesRelate(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules_relate}", "");
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        StringBuilder sb = new StringBuilder();
        for (SysLcModelTable table : tables) {
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            String relateCols = columns.stream()
                    .filter(c -> "relate".equals(c.getComponentType()))
                    .map(SysLcModelColumn::getColumnComment)
                    .collect(Collectors.joining("、"));
            if (!relateCols.isEmpty()) {
                sb.append(table.getModuleName()).append("的相关字段：").append(relateCols).append("；");
            }
        }
        return replaceVal(content, "{target_node_modules_relate}", sb.toString());
    }

    /** {target_node_modules_templates} 当前子系统节点下页面名称 */
    public String replaceTargetNodeModulesTemplates(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_modules_templates}", "");
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        StringBuilder sb = new StringBuilder();

        // 1. 按模型分类展示页面
        for (SysLcModelTable table : tables) {
            SysLcPageSource query = new SysLcPageSource();
            query.setModelId(table.getId());
            // 核心修改：只查询页面类别为“动态页面”的数据
            query.setPageType("dynamic");
            List<SysLcPageSource> pages = dynamicPageService.selectSourceList(query);
            if (pages != null && !pages.isEmpty()) {
                sb.append(table.getModuleName()).append("的页面：");
                sb.append(pages.stream().map(SysLcPageSource::getPageName).collect(Collectors.joining("、")));
                sb.append("；\n");
            }
        }

        // 2. 查询直接挂载在该节点（子系统）下且不属于具体模型的页面
        SysLcPageSource nodeQuery = new SysLcPageSource();
        nodeQuery.setPageCategory(nodeId);
        // 核心修改：只查询页面类别为“动态页面”的数据
        nodeQuery.setPageType("dynamic");
        List<SysLcPageSource> nodePages = dynamicPageService.selectSourceList(nodeQuery);
        if (nodePages != null && !nodePages.isEmpty()) {
            // 过滤掉已经在上面模型循环中出现过的页面（如果有重复）
            List<Long> existingModelIds = tables.stream().map(SysLcModelTable::getId).collect(Collectors.toList());
            String independentPages = nodePages.stream()
                    .filter(p -> p.getModelId() == null || !existingModelIds.contains(p.getModelId()))
                    .map(SysLcPageSource::getPageName)
                    .collect(Collectors.joining("、"));

            if (!independentPages.isEmpty()) {
                sb.append("其他独立页面：").append(independentPages).append("；\n");
            }
        }

        return replaceVal(content, "{target_node_modules_templates}", sb.toString());
    }

    /** {target_node_template_summary} 当前子系统下需要编写的模板说明 */
    public String replaceTargetNodeTemplateSummary(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_template_summary}", "");
        SysCategoryTree node = categoryTreeService.selectSysCategoryTreeById(nodeId);
        String value = node != null && node.getExtData() != null ? node.getExtData() : "";
        return replaceVal(content, "{target_node_template_summary}", value);
    }

    /** {target_nodes_modules_columns_relate} 当前子系统所有模块相关字段详情 */
    public String replaceTargetNodesModulesColumnsRelate(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_nodes_modules_columns_relate}", "");
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        StringBuilder sb = new StringBuilder();
        List<SysDictData> dictCache = DictUtils.getDictCache("lc_component_to_mysql_type");
        for (SysLcModelTable table : tables) {
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            String relateCols = columns.stream()
                    .filter(c -> "relate".equals(c.getComponentType()) || "input-relate".equals(c.getComponentType()))
                    .map(c -> formatBusinessColumnDesc(c, dictCache))
                    .collect(Collectors.joining("、"));
            if (!relateCols.isEmpty()) {
                sb.append("- **").append(table.getModuleName()).append("(").append(table.getTableName())
                        .append(")**的相关字段：")
                        .append(relateCols).append("\n");
            }
        }
        String value = sb.toString();
        if (value.isEmpty()) {
            return replaceVal(content, "{target_nodes_modules_columns_relate}", "");
        }
        String prefix = "";
        SysCategoryTree node = categoryTreeService.selectSysCategoryTreeById(nodeId);
        if (node != null) {
            prefix = node.getNodeName() + "子系统的业务模块有以下相关字段关联表：\n";
        } else {
            prefix = "业务模块有以下相关字段关联表：\n";
        }
        return replaceVal(content, "{target_nodes_modules_columns_relate}", prefix + value);
    }

    /** {target_node_detail_templates} 当前子系统下的详情页 */
    public String replaceTargetNodeDetailTemplates(String content, Long nodeId) {
        if (nodeId == null)
            return replaceVal(content, "{target_node_detail_templates}", "");

        // 判断当前节点是否是工作门户
        SysCategoryTree currentNode = categoryTreeService.selectSysCategoryTreeById(nodeId);
        boolean isWorkPortal = currentNode != null 
                && "module_type".equals(currentNode.getCategoryType()) 
                && "work_portal".equals(currentNode.getNodeValue());

        List<SysLcPageSource> detailPages = new ArrayList<>();

        if (isWorkPortal) {
            // 如果是工作门户，查询该分类下的所有动态页面
            SysLcPageSource portalQuery = new SysLcPageSource();
            portalQuery.setPageType("dynamic");
            List<SysLcPageSource> allPages = dynamicPageService.selectSourceList(portalQuery);
            if (allPages != null) {
                detailPages.addAll(allPages);
            }
        } else {
            // 非工作门户，按原有逻辑查询详情页面
            // 1. 获取 "数据详情" pageFunctionType 的 ID
            SysCategoryTree typeQuery = new SysCategoryTree();
            typeQuery.setCategoryType(LowCodeConstants.CATEGORY_TYPE_PAGE_FUNC);
            List<SysCategoryTree> types = categoryTreeService.selectSysCategoryTreeList(typeQuery);

            // 2. 获取该子系统下的所有模块
            List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);

            // 3. 查询各模块下的详情页面
            for (SysLcModelTable table : tables) {
                SysLcPageSource query = new SysLcPageSource();
                query.setModelId(table.getId());
                query.setPageType("dynamic");
                List<SysLcPageSource> pages = dynamicPageService.selectSourceList(query);
                if (pages != null) {
                    for (SysLcPageSource p : pages) {
                        p.setModelTableName(table.getTableName());
                        if (p.getParams() == null) {
                            p.setParams(new HashMap<>());
                        }
                        p.getParams().put("modelName", table.getModuleName());
                    }
                    detailPages.addAll(pages);
                }
            }

            // 4. 查询直接挂载在子系统（分类）下不属于具体模型的详情页面
            SysLcPageSource nodeQuery = new SysLcPageSource();
            nodeQuery.setPageCategory(nodeId);
            nodeQuery.setPageType("dynamic");
            List<SysLcPageSource> nodePages = dynamicPageService.selectSourceList(nodeQuery);
            if (nodePages != null) {
                List<Long> existingModelIds = tables.stream().map(SysLcModelTable::getId).collect(Collectors.toList());
                List<SysLcPageSource> independentPages = nodePages.stream()
                        .filter(p -> p.getModelId() == null || !existingModelIds.contains(p.getModelId()))
                        .collect(Collectors.toList());
                detailPages.addAll(independentPages);
            }
        }

        // 5. 格式化拼接详情页面名称和对应的路由地址（去重）
        String value = detailPages.stream()
                .map(p -> {
                    String subCat = "common";
                    if (StringUtils.isNotEmpty(p.getModelTableName())) {
                        subCat = p.getModelTableName();
                    } else if (p.getPageCategory() != null) {
                        subCat = String.valueOf(p.getPageCategory());
                    } else {
                        subCat = String.valueOf(nodeId);
                    }
                    String route = "/dynamic/" + subCat + "/" + p.getPageCode();
                    return p.getPageName() + "(" + route + ")";
                })
                .distinct()
                .collect(Collectors.joining("\n"));

        return replaceVal(content, "{target_node_detail_templates}", value);
    }

    // ==================== 需要 moduleId ====================

    /** {target_module} 当前模块名称 */
    public String replaceTargetModule(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module}", "");
        SysLcModelTable table = modelService.getModelTableById(moduleId);
        return replaceVal(content, "{target_module}", table != null ? table.getModuleName() : "");
    }

    /** {module_comment} 模型描述（含是否已启用工作流） */
    public String replaceModuleComment(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{module_comment}", "");
        SysLcModelTable table = modelService.getModelTableById(moduleId);
        if (table == null) {
            return replaceVal(content, "{module_comment}", "");
        }
        String comment = table.getTableComment() != null ? table.getTableComment() : "";
        String workflowStatus = "1".equals(table.getIsWorkflowEnabled()) ? "已启用" : "未启用";
        String value = comment.isEmpty()
                ? "是否已启用工作流：" + workflowStatus
                : comment + "；是否已启用工作流：" + workflowStatus;
        return replaceVal(content, "{module_comment}", value);
    }

    /** {target_module_tableName} 当前模块表名 */
    public String replaceTargetModuleTableName(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_tableName}", "");
        SysLcModelTable table = modelService.getModelTableById(moduleId);
        return replaceVal(content, "{target_module_tableName}", table != null ? table.getTableName() : "");
    }

    /** {target_module_columns} 当前模块业务字段名称 */
    public String replaceTargetModuleColumns(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_columns}", "");
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(moduleId);
        String value = columns.stream()
                .filter(c -> "business".equals(c.getColumnCategory()))
                .map(SysLcModelColumn::getColumnComment)
                .collect(Collectors.joining("、"));
        return replaceVal(content, "{target_module_columns}", value);
    }

    /** {target_module_fields_json} 当前模块文本字段映射（JSON格式） */
    public String replaceTargetModuleFieldsJson(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_fields_json}", "{}");

        try {
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(moduleId);
            SysLcModelTable table = modelService.getModelTableById(moduleId);

            // 构建 JSON 对象：key=columnName, value=字段注释（含额外提示）
            JSONObject json = new JSONObject();
            for (SysLcModelColumn column : columns) {
                // 只处理业务字段
                if (!"business".equals(column.getColumnCategory())) {
                    continue;
                }

                String componentType = column.getComponentType();
                String columnName = column.getColumnName();
                String columnComment = column.getColumnComment();

                if (StringUtils.isEmpty(columnName)) {
                    continue;
                }

                String value = columnComment != null ? columnComment : "";

                // 1. 文本字段：input, textarea（原逻辑）
                if ("input".equals(componentType) || "textarea".equals(componentType)) {
                    json.put(columnName, value);
                }
                // 2. 数据字典字段（选择类）：optionType=text 时字段保存选项文本，optionType=remote 时字段保存 sys_category_tree 节点 id
                else if ("select".equals(componentType) || "radio".equals(componentType)
                        || "checkbox".equals(componentType) || "tree-select".equals(componentType)
                        || "cascader".equals(componentType) || "transfer".equals(componentType)) {
                    String extra = getSelectOptionHint(table, column);
                    json.put(columnName, value + extra);
                }
                // 3. 相关字段-用户（input-relate 关联 sys_user）
                else if ("relate-user".equals(componentType) || ("input-relate".equals(componentType) && "sys_user".equals(column.getRelate()))) {
                    String randomUserId = getRandomUserId();
                    json.put(columnName, randomUserId);
                }
                // 4. 相关字段-部门（input-relate 关联 sys_dept）
                else if ("relate-dept".equals(componentType) || ("input-relate".equals(componentType) && "sys_dept".equals(column.getRelate()))) {
                    String randomDeptId = getRandomDeptId();
                    json.put(columnName, randomDeptId);
                }
            }

            return replaceVal(content, "{target_module_fields_json}", json.toJSONString());
        } catch (Exception e) {
            // 异常时返回空 JSON 对象
            System.err.println("获取模块文本字段信息失败: " + e.getMessage());
            return replaceVal(content, "{target_module_fields_json}", "{}");
        }
    }

    /** {target_module_statistics} 当前模块数据统计信息 */
    public String replaceTargetModuleStatistics(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_statistics}", "");
        SysLcModelTable table = modelService.getModelTableById(moduleId);
        if (table == null) {
            return replaceVal(content, "{target_module_statistics}", "0");
        }
        TableDataInfo tableData = dataService.selectList(table.getTableName(), new HashMap<>());
        List<?> list = tableData != null ? tableData.getRows() : null;
        int count = list != null ? list.size() : 0;
        return replaceVal(content, "{target_module_statistics}", "共有 " + count + " 条记录");
    }

    /** {target_module_add_json} 当前模块添加页json信息 */
    public String replaceTargetModuleAddJson(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_add_json}", "");
        SysLcPageSource query = new SysLcPageSource();
        query.setModelId(moduleId);
        query.setPageType("form");
        List<SysLcPageSource> pages = dynamicPageService.selectSourceList(query);
        String schema = (pages != null && !pages.isEmpty()) ? pages.get(0).getVueSource() : "";
        return replaceVal(content, "{target_module_add_json}", schema);
    }

    /** {target_module_update_json} 当前模块修改页json信息 */
    public String replaceTargetModuleUpdateJson(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_update_json}", "");
        SysLcPageSource query = new SysLcPageSource();
        query.setModelId(moduleId);
        query.setPageType("form");
        List<SysLcPageSource> pages = dynamicPageService.selectSourceList(query);
        String schema = (pages != null && !pages.isEmpty()) ? pages.get(0).getVueSource() : "";
        return replaceVal(content, "{target_module_update_json}", schema);
    }

    /** {target_data_info} 当前模块数据信息 */
    public String replaceTargetDataInfo(String content, Long moduleId, String dataId) {
        if (moduleId == null || dataId == null || dataId.isEmpty())
            return replaceVal(content, "{target_data_info}", "");
        try {
            SysLcModelTable table = modelService.getModelTableById(moduleId);
            if (table == null) {
                return replaceVal(content, "{target_data_info}", "");
            }
            Map<String, Object> data = dataService.selectById(table.getTableName(), Long.valueOf(dataId));
            return replaceVal(content, "{target_data_info}", data != null ? data.toString() : "");
        } catch (Exception e) {
            return replaceVal(content, "{target_data_info}", "");
        }
    }

    /**
     * {target_data_clean_info} 当前模块数据信息（清洗版）
     * <p>与原占位符的区别：仅保留业务字段（column_category=business）、跳过空值、
     * 长文本截断，并排除当前字段自身（columnId，适用于自动编写当前正在生成的字段）。</p>
     */
    public String replaceTargetDataCleanInfo(String content, Long moduleId, String dataId, Long columnId) {
        if (moduleId == null || dataId == null || dataId.isEmpty()) {
            return replaceVal(content, "{target_data_clean_info}", "");
        }
        try {
            SysLcModelTable table = modelService.getModelTableById(moduleId);
            if (table == null) {
                return replaceVal(content, "{target_data_clean_info}", "");
            }
            Map<String, Object> data = dataService.selectById(table.getTableName(), Long.valueOf(dataId));
            if (data == null || data.isEmpty()) {
                return replaceVal(content, "{target_data_clean_info}", "");
            }
            // 业务字段白名单（动态读取字段配置），同时定位当前字段的物理名以便排除
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(moduleId);
            Set<String> businessNames = new HashSet<>();
            String excludeName = null;
            for (SysLcModelColumn column : columns) {
                if (StringUtils.isEmpty(column.getColumnName()) || !"business".equals(column.getColumnCategory())) {
                    continue;
                }
                businessNames.add(column.getColumnName());
                if (columnId != null && columnId.equals(column.getId())) {
                    excludeName = column.getColumnName();
                }
            }
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                String name = entry.getKey();
                if (name == null || !businessNames.contains(name) || name.equals(excludeName)) {
                    continue;
                }
                Object value = entry.getValue();
                if (value == null) {
                    continue;
                }
                String text = String.valueOf(value).trim();
                if (text.isEmpty()) {
                    continue;
                }
                if (text.length() > CLEAN_DATA_FIELD_MAX_LENGTH) {
                    text = text.substring(0, CLEAN_DATA_FIELD_MAX_LENGTH) + "...";
                }
                if (!first) {
                    sb.append(", ");
                }
                sb.append(name).append("=").append(text);
                first = false;
            }
            sb.append("}");
            return replaceVal(content, "{target_data_clean_info}", sb.toString());
        } catch (Exception e) {
            System.err.println("获取清洗版数据信息失败: " + e.getMessage());
            return replaceVal(content, "{target_data_clean_info}", "");
        }
    }

    /** {target_data_workflow} 当前模块数据工作流信息 */
    public String replaceTargetDataWorkflow(String content, Long moduleId, String dataId) {
        if (moduleId == null || dataId == null || dataId.isEmpty())
            return replaceVal(content, "{target_data_workflow}", "");
        if (insService == null) {
            return replaceVal(content, "{target_data_workflow}", "工作流服务未开启");
        }
        try {
            // 目前版本的 Warm Flow 接口可能存在差异，暂仅展示业务ID
            String businessId = moduleId + ":" + dataId;
            return replaceVal(content, "{target_data_workflow}", "已关联工作流(业务ID:" + businessId + ")");
        } catch (Exception e) {
            // ignore
        }
        return replaceVal(content, "{target_data_workflow}", "暂无流程信息");
    }

    /** {target_module_templates} 当前模块下所有页面名称 */
    public String replaceTargetModuleTemplates(String content, Long moduleId) {
        if (moduleId == null)
            return replaceVal(content, "{target_module_templates}", "");
        SysLcPageSource query = new SysLcPageSource();
        query.setModelId(moduleId);
        List<SysLcPageSource> pages = dynamicPageService.selectSourceList(query);
        String value = pages == null ? ""
                : pages.stream().map(SysLcPageSource::getPageName).collect(Collectors.joining("、"));
        return replaceVal(content, "{target_module_templates}", value);
    }

    // ==================== 需要 templateId ====================

    /** {target_template} 当前模板名称 */
    public String replaceTargetTemplate(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template}", "");
        SysLcPageSource page = dynamicPageService.selectSourceById(templateId);
        return replaceVal(content, "{target_template}", page != null ? page.getPageName() : "");
    }

    /** {target_template_summary} 当前模板说明 */
    public String replaceTargetTemplateSummary(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template_summary}", "");
        SysLcPageSource page = dynamicPageService.selectSourceById(templateId);
        return replaceVal(content, "{target_template_summary}",
                page != null && page.getRemark() != null ? page.getRemark() : "");
    }

    /** {target_template_resourceFile} 当前模板资源文件 */
    public String replaceTargetTemplateResourceFile(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template_resourceFile}", "");
        SysLcPageSource page = dynamicPageService.selectSourceById(templateId);
        String value = page != null ? page.getPageCode() : "";
        return replaceVal(content, "{target_template_resourceFile}", value);
    }

    /** {target_template_pageType} 当前模板页面类型 */
    public String replaceTargetTemplatePageType(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template_pageType}", "");
        SysLcPageSource page = dynamicPageService.selectSourceById(templateId);
        String categoryName = "";
        if (page != null && page.getPageType() != null) {
            String label = DictUtils.getDictLabel("lc_page_type", page.getPageType());
            categoryName = (label != null && !label.isEmpty()) ? label : page.getPageType();
        }
        return replaceVal(content, "{target_template_pageType}", categoryName);
    }

    /** {target_template_description} 当前模板页面描述 */
    public String replaceTargetTemplateDescription(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template_description}", "");
        SysLcPageSource page = dynamicPageService.selectSourceById(templateId);
        return replaceVal(content, "{target_template_description}",
                page != null && page.getPageDescription() != null ? page.getPageDescription() : "");
    }

    /** {target_template_html} 当前模板页面代码 */
    public String replaceTargetTemplateHtml(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template_html}", "");
        SysLcPageSource page = dynamicPageService.selectSourceById(templateId);
        String schema = page != null ? page.getVueSource() : "";
        return replaceVal(content, "{target_template_html}", schema);
    }

    /** {data_service_name} 数据服务名称 */
    public String replaceDataServiceName(String content, String dataServiceId) {
        if (StringUtils.isEmpty(dataServiceId))
            return replaceVal(content, "{data_service_name}", "");
        SysLcDataService ds = dataServiceService.selectSysLcDataServiceById(Long.valueOf(dataServiceId));
        return replaceVal(content, "{data_service_name}", ds != null ? ds.getName() : "");
    }

    /** {date_service_requirement} 数据服务需求 */
    public String replaceDataServiceRequirement(String content, String dataServiceId) {
        if (StringUtils.isEmpty(dataServiceId))
            return replaceVal(content, "{date_service_requirement}", "");
        SysLcDataService ds = dataServiceService.selectSysLcDataServiceById(Long.valueOf(dataServiceId));
        return replaceVal(content, "{date_service_requirement}", ds != null ? ds.getRequirementDesc() : "");
    }

    /** {selected_modules_tableNames} 已选模块名称和表名 */
    public String replaceSelectedModulesTableNames(String content, String selectedModelIds) {
        if (StringUtils.isEmpty(selectedModelIds))
            return replaceVal(content, "{selected_modules_tableNames}", "");
        String[] ids = selectedModelIds.split(",");
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            SysLcModelTable table = modelService.getModelTableById(Long.valueOf(id));
            if (table != null) {
                if (sb.length() > 0)
                    sb.append("、");
                sb.append(table.getModuleName()).append("(").append(table.getTableName()).append(")");
            }
        }
        return replaceVal(content, "{selected_modules_tableNames}", sb.toString());
    }

    /** {selected_modules_columns_columnNames} 已选择模块表结构 */
    public String replaceSelectedModulesColumnsColumnNames(String content, String selectedModelIds) {
        if (StringUtils.isEmpty(selectedModelIds))
            return replaceVal(content, "{selected_modules_columns_columnNames}", "");
        String[] ids = selectedModelIds.split(",");
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            SysLcModelTable table = modelService.getModelTableById(Long.valueOf(id));
            if (table != null) {
                List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
                String cols = columns.stream()
                        .filter(c -> "business".equals(c.getColumnCategory()))
                        .map(c -> c.getColumnComment() + "[" + c.getColumnName() + "]")
                        .collect(Collectors.joining("、"));
                if (!cols.isEmpty()) {
                    sb.append("- **").append(table.getModuleName()).append("(").append(table.getTableName())
                            .append(")**的字段：")
                            .append(cols).append("\n");
                }
            }
        }
        return replaceVal(content, "{selected_modules_columns_columnNames}", sb.toString());
    }

    /** {target_template_date_service} 页面绑定的数据服务列表 */
    public String replaceTargetTemplateDateService(String content, Long templateId) {
        if (templateId == null)
            return replaceVal(content, "{target_template_date_service}", "");
        SysLcDataService query = new SysLcDataService();
        query.setPageId(templateId);
        List<SysLcDataService> list = dataServiceService.selectSysLcDataServiceList(query);
        String value = list.stream().map(s -> s.getName() + "(" + s.getCode() + ")").collect(Collectors.joining("、"));
        return replaceVal(content, "{target_template_date_service}", value);
    }

    // ==================== 需要 columnId ====================

    /** {target_column} 当前字段名称 */
    public String replaceTargetColumn(String content, Long columnId) {
        if (columnId == null)
            return replaceVal(content, "{target_column}", "");
        SysLcModelColumn column = modelService.getModelColumnById(columnId);
        return replaceVal(content, "{target_column}", column != null ? column.getColumnComment() : "");
    }

    // ==================== 私有辅助方法 ====================

    /** 查询指定节点下的模型表列表（按模块序号排序） */
    private List<SysLcModelTable> queryModulesByNodeId(Long nodeId) {
        SysLcModelTable query = new SysLcModelTable();
        query.setCategoryId(nodeId);
        query.setDelFlag("0");
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        tables.sort(Comparator.comparing(SysLcModelTable::getOrderNum, Comparator.nullsLast(Integer::compareTo)));
        return tables;
    }

    /** 查询所有子系统节点 */
    private List<SysCategoryTree> queryNodes(Long parentId) {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(CATEGORY_TYPE_NODE);
        query.setStatus("0");
        if (parentId != null) {
            query.setParentId(parentId);
        }
        return categoryTreeService.selectSysCategoryTreeList(query).stream()
                .filter(node -> !"module_type_root".equals(node.getNodeValue()))
                .collect(Collectors.toList());
    }

    /** 构建所有模块字段文本（先按子系统序号、再按模块序号排序，含所属子系统） */
    private String buildAllModulesColumnsWithName() {
        StringBuilder sb = new StringBuilder();
        boolean hasAutoWrite = false;
        List<SysDictData> dictCache = DictUtils.getDictCache("lc_component_to_mysql_type");
        List<SysCategoryTree> nodes = queryNodes(null);
        nodes.sort(Comparator.comparing(SysCategoryTree::getOrderNum, Comparator.nullsLast(Integer::compareTo)));
        for (SysCategoryTree node : nodes) {
            String subsystemName = node.getNodeName() != null ? node.getNodeName() : "";
            List<SysLcModelTable> tables = queryModulesByNodeId(node.getId());
            for (SysLcModelTable table : tables) {
                List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
                hasAutoWrite |= columns.stream().anyMatch(c -> isAutoWriteEnabled(c));
                String cols = columns.stream()
                        .filter(c -> "business".equals(c.getColumnCategory()))
                        .map(c -> formatBusinessColumnDesc(c, dictCache))
                        .collect(Collectors.joining("、"));
                if (!cols.isEmpty()) {
                    sb.append("- **所属子系统：").append(subsystemName)
                            .append(" | ").append(table.getModuleName())
                            .append("(").append(table.getTableName()).append(")**：")
                            .append(cols).append("\n");
                }
            }
        }
        return (hasAutoWrite ? AUTO_WRITE_RULE + "\n" : "") + sb;
    }

    /** 构建所有子系统模块相关字段 */
    private String buildAllModulesColumnsRelate() {
        StringBuilder sb = new StringBuilder();
        List<SysDictData> dictCache = DictUtils.getDictCache("lc_component_to_mysql_type");
        SysLcModelTable query = new SysLcModelTable();
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        for (SysLcModelTable table : tables) {
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            String relateCols = columns.stream()
                    .filter(c -> "input-relate".equals(c.getComponentType()))
                    .map(c -> formatBusinessColumnDesc(c, dictCache))
                    .collect(Collectors.joining("、"));
            if (!relateCols.isEmpty()) {
                sb.append("- **").append(table.getModuleName()).append("(").append(table.getTableName())
                        .append(")**的相关字段：").append(relateCols).append("\n");
            }
        }
        return sb.toString();
    }

    /** 构建指定节点下所有模块的字段文本 */
    private String buildNodeModulesColumns(Long nodeId, boolean withColumnName) {
        List<SysLcModelTable> tables = queryModulesByNodeId(nodeId);
        List<SysDictData> dictCache = DictUtils.getDictCache("lc_component_to_mysql_type");
        StringBuilder sb = new StringBuilder();
        boolean hasAutoWrite = false;
        for (SysLcModelTable table : tables) {
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            hasAutoWrite |= columns.stream().anyMatch(c -> isAutoWriteEnabled(c));
            String cols = columns.stream()
                    .map(c -> {
                        String comment = c.getColumnComment();
                        String componentType = c.getComponentType();
                        String extra = "";

                        // 1. 时间日期字段
                        if ("date-picker".equals(componentType)) {
                            String format = StringUtils.isNotEmpty(c.getDateFormat()) ? c.getDateFormat()
                                    : "yyyy-MM-dd";
                            extra = "（格式为“" + format + "”）";
                        }
                        // 2. 相关字段（无字段名模式时括号外展示）
                        else if (!withColumnName && ("input-relate".equals(componentType) || "relate".equals(componentType))) {
                            extra = buildRelateModuleExtra(c);
                        }
                        // 3. 选择类字段 (包含常规选择、单选、多选、树选、转映、嵌套选择等)
                        else if ("select".equals(componentType) || "radio".equals(componentType)
                                || "checkbox".equals(componentType)
                                || "transfer".equals(componentType) || "tree-select".equals(componentType)
                                || "cascader".equals(componentType)) {
                            SysCategoryTree query = new SysCategoryTree();
                            query.setCategoryType(table.getTableName() + "_" + c.getColumnName());
                            List<SysCategoryTree> nodes = categoryTreeService.selectSysCategoryTreeList(query);
                            if (nodes != null && !nodes.isEmpty()) {
                                List<SysCategoryTree> treeNodes = categoryTreeService.buildCategoryTree(nodes);
                                if (treeNodes != null && !treeNodes.isEmpty()) {
                                    // 获取根节点下的子节点 (即真正的一级数据字典项)
                                    List<SysCategoryTree> dictItems = (List<SysCategoryTree>) treeNodes.get(0)
                                            .getChildren();
                                    if (dictItems != null && !dictItems.isEmpty()) {
                                        String items = dictItems.stream().map(SysCategoryTree::getNodeName)
                                                .collect(Collectors.joining("、"));
                                        extra = "（数据字典项：" + items + "）";
                                    }
                                }
                            }
                        }

                        if (withColumnName) {
                            String remark = "";
                            if (dictCache != null) {
                                SysDictData dict = dictCache.stream()
                                        .filter(d -> d.getDictLabel().equals(c.getComponentType()))
                                        .findFirst()
                                        .orElse(null);
                                if (dict != null) {
                                    remark = dict.getRemark();
                                }
                            }
                            StringBuilder inner = new StringBuilder(c.getColumnName());
                            if (remark != null && !remark.isEmpty()) {
                                inner.append(",").append(remark);
                            }
                            appendRelateModuleInfo(inner, c);
                            appendAutoWriteInfo(inner, c);
                            inner.append(extra);
                            return comment + "[" + inner + "]";
                        } else {
                            return comment + extra + buildAutoWriteExtra(c);
                        }
                    })
                    .collect(Collectors.joining("、"));
            if (!cols.isEmpty()) {
                sb.append("- **").append(table.getModuleName()).append("(").append(table.getTableName()).append(")**：")
                        .append(cols).append("\n");
            }
        }
        return (hasAutoWrite ? AUTO_WRITE_RULE + "\n" : "") + sb;
    }

    /**
     * 构建业务字段描述：字段注释[字段名,组件备注,关联到模块名(表名)]
     */
    private String formatBusinessColumnDesc(SysLcModelColumn column, List<SysDictData> dictCache) {
        String remark = "";
        if (dictCache != null) {
            SysDictData dict = dictCache.stream()
                    .filter(d -> d.getDictLabel().equals(column.getComponentType()))
                    .findFirst()
                    .orElse(null);
            if (dict != null && StringUtils.isNotEmpty(dict.getRemark())) {
                remark = dict.getRemark();
            }
        }
        StringBuilder inner = new StringBuilder(column.getColumnName());
        if (StringUtils.isNotEmpty(remark)) {
            inner.append(",").append(remark);
        }
        appendRelateModuleInfo(inner, column);
        appendAutoWriteInfo(inner, column);
        return column.getColumnComment() + "[" + inner + "]";
    }

    /** 括号内追加关联模块信息：,关联到模块名(表名) */
    private void appendRelateModuleInfo(StringBuilder sb, SysLcModelColumn column) {
        if (!"input-relate".equals(column.getComponentType()) && !"relate".equals(column.getComponentType())) {
            return;
        }
        String relateTableName = column.getRelate();
        if (StringUtils.isEmpty(relateTableName)) {
            return;
        }
        SysLcModelTable relTable = modelService.getModelTableByTableName(relateTableName);
        sb.append(",关联到");
        if (relTable != null) {
            sb.append(relTable.getModuleName()).append("(").append(relateTableName).append(")");
        } else {
            sb.append(relateTableName);
        }
    }

    /** 括号外展示关联模块信息：（关联到模块名(表名)） */
    private String buildRelateModuleExtra(SysLcModelColumn column) {
        if (!"input-relate".equals(column.getComponentType())) {
            return "";
        }
        String relateTableName = column.getRelate();
        if (StringUtils.isEmpty(relateTableName)) {
            return "";
        }
        SysLcModelTable relTable = modelService.getModelTableByTableName(relateTableName);
        StringBuilder sb = new StringBuilder("（关联到");
        if (relTable != null) {
            sb.append(relTable.getModuleName()).append("(").append(relateTableName).append(")");
        } else {
            sb.append(relateTableName);
        }
        sb.append("）");
        return sb.toString();
    }

    /** 是否启用自动编写（仅富文本 editor 与相关字段 input-relate 支持，对齐 pc-element.js） */
    private static boolean isAutoWriteEnabled(SysLcModelColumn column) {
        if (column == null || !Integer.valueOf(1).equals(column.getAutoWrite())) {
            return false;
        }
        String componentType = column.getComponentType();
        return "editor".equals(componentType) || "input-relate".equals(componentType);
    }

    /** 括号内追加自动编写信息：,自动编写(prompt-id=xx,column-id=xx) */
    private void appendAutoWriteInfo(StringBuilder sb, SysLcModelColumn column) {
        if (!isAutoWriteEnabled(column)) {
            return;
        }
        sb.append(",自动编写(");
        if (column.getAutoWritePromptId() != null) {
            sb.append("prompt-id=").append(column.getAutoWritePromptId()).append(",");
        }
        sb.append("column-id=").append(column.getId()).append(")");
    }

    /** 括号外展示自动编写信息：（自动编写 prompt-id=xx,column-id=xx） */
    private String buildAutoWriteExtra(SysLcModelColumn column) {
        if (!isAutoWriteEnabled(column)) {
            return "";
        }
        StringBuilder sb = new StringBuilder("（自动编写 ");
        if (column.getAutoWritePromptId() != null) {
            sb.append("prompt-id=").append(column.getAutoWritePromptId()).append(",");
        }
        sb.append("column-id=").append(column.getId()).append("）");
        return sb.toString();
    }

    /** 通用占位符替换（value 为 null 时替换为空字符串） */
    private String replaceVal(String content, String placeholder, String value) {
        if (content == null) {
            return null;
        }
        return content.replace(placeholder, value != null ? value : "");
    }

    /**
     * 获取数据字典字段的选项提示（从 category_tree 查询）
     *
     * @param table  模块表信息
     * @param column 字段信息
     * @return 数据字典项提示，如 "（数据字典项：选项A、选项B）"
     */
    private String getDictOptions(SysLcModelTable table, SysLcModelColumn column) {
        if (table == null || column == null) {
            return "";
        }
        try {
            SysCategoryTree query = new SysCategoryTree();
            query.setCategoryType(table.getTableName() + "_" + column.getColumnName());
            List<SysCategoryTree> nodes = categoryTreeService.selectSysCategoryTreeList(query);
            if (nodes != null && !nodes.isEmpty()) {
                List<SysCategoryTree> treeNodes = categoryTreeService.buildCategoryTree(nodes);
                if (treeNodes != null && !treeNodes.isEmpty()) {
                    List<SysCategoryTree> dictItems = (List<SysCategoryTree>) treeNodes.get(0).getChildren();
                    if (dictItems != null && !dictItems.isEmpty()) {
                        String items = dictItems.stream()
                                .map(d -> d.getNodeName() + "(id=" + d.getId() + ")")
                                .collect(Collectors.joining("、"));
                        return "（数据字典项：" + items + "）";
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("获取数据字典选项失败: " + e.getMessage());
        }
        return "";
    }

    /**
     * 获取选择类字段的选项提示：
     * optionType=text 时字段值保存选项文本；optionType=remote（默认）时字段值保存 sys_category_tree 节点 id。
     */
    private String getSelectOptionHint(SysLcModelTable table, SysLcModelColumn column) {
        if (LowCodeConstants.isRemoteOptionType(column.getOptionType())) {
            String extra = getDictOptions(table, column);
            if (StringUtils.isNotEmpty(extra)) {
                return extra + "（字段值须填写对应 id）";
            }
            return "（远程数据源：字段值须填写 sys_category_tree 中该分类下节点的 id）";
        }
        return getTextOptionHint(column);
    }

    /**
     * 获取文本选项提示（optionType=text）：展示 options 中的文本选项，字段值须填写选项文本
     */
    private String getTextOptionHint(SysLcModelColumn column) {
        if (column == null || StringUtils.isEmpty(column.getOptions())) {
            return "（文本选项：无，字段值须填写选项文本）";
        }
        List<String> names = parseTextOptionNames(column.getOptions());
        String preview = names.isEmpty() ? column.getOptions() : String.join("、", names);
        if (preview.length() > 60) {
            preview = preview.substring(0, 60) + "…";
        }
        return "（文本选项：" + preview + "，字段值须填写选项文本）";
    }

    /**
     * 解析文本选项名称：支持 JSON 数组（id/value + name/label）与逗号分隔（含 值:标签）
     */
    private static List<String> parseTextOptionNames(String rawOptions) {
        List<String> result = new ArrayList<>();
        if (StringUtils.isEmpty(rawOptions)) {
            return result;
        }
        String trimmed = rawOptions.trim();
        if (trimmed.startsWith("[")) {
            try {
                JSONArray arr = JSON.parseArray(trimmed);
                if (arr != null) {
                    for (Object item : arr) {
                        if (item instanceof JSONObject obj) {
                            String id = obj.getString("id");
                            if (StringUtils.isEmpty(id)) {
                                id = obj.getString("value");
                            }
                            String name = obj.getString("name");
                            if (StringUtils.isEmpty(name)) {
                                name = obj.getString("label");
                            }
                            if (StringUtils.isNotEmpty(name)) {
                                result.add(name);
                            } else if (StringUtils.isNotEmpty(id)) {
                                result.add(id);
                            }
                        } else if (item != null) {
                            String s = String.valueOf(item).trim();
                            if (StringUtils.isNotEmpty(s)) {
                                result.add(s);
                            }
                        }
                    }
                    return result;
                }
            } catch (Exception ignored) {
                // 非合法 JSON 时回退逗号分隔
            }
        }
        String[] options = trimmed.split(",");
        for (String option : options) {
            String opt = option.trim();
            if (StringUtils.isNotEmpty(opt)) {
                result.add(opt);
            }
        }
        return result;
    }

    /**
     * 获取一个随机用户ID（COUNT + 随机偏移量 LIMIT 1，避免全表加载）
     *
     * @return 随机用户ID的字符串，若无可用的则返回 "1"
     */
    private String getRandomUserId() {
        try {
            long count = sysUserMapper.countUser();
            if (count > 0) {
                int offset = new Random().nextInt((int) count);
                Long id = sysUserMapper.selectRandomUserId(offset);
                return id != null ? String.valueOf(id) : "1";
            }
        } catch (Exception e) {
            System.err.println("获取随机用户ID失败: " + e.getMessage());
        }
        return "1";
    }

    /**
     * 获取一个随机部门ID（COUNT + 随机偏移量 LIMIT 1，避免全表加载）
     *
     * @return 随机部门ID的字符串，若无可用的则返回 "1"
     */
    private String getRandomDeptId() {
        try {
            long count = sysDeptMapper.countDept();
            if (count > 0) {
                int offset = new Random().nextInt((int) count);
                Long id = sysDeptMapper.selectRandomDeptId(offset);
                return id != null ? String.valueOf(id) : "1";
            }
        } catch (Exception e) {
            System.err.println("获取随机部门ID失败: " + e.getMessage());
        }
        return "1";
    }

    @FunctionalInterface
    public interface ReplaceAction {
        String run(String input) throws Exception;
    }

    private String safeReplace(String checkTag, String content, ReplaceAction action) {
        if (content == null) {
            return null;
        }
        if (content.contains(checkTag)) {
            try {
                return action.run(content);
            } catch (Exception e) {
                System.err.println("Failed to replace tag " + checkTag + ": " + e.getMessage());
            }
        }
        return content;
    }
}
