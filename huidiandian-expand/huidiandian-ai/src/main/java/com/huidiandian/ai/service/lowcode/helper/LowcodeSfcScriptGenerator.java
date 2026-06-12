package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;

/**
 * 按页面类型生成标准 CRUD Script 块。
 * <p>逻辑对齐 {@code huidiandian-ui/src/utils/sfc-generator/builder/pc-form.js} 与
 * {@code pc-list.js} 的 {@code genScript}；表单页 select 类字段在平台块内生成 loadOptions，
 * 列表/AI 残留场景由 {@code LowcodeVueTreeLoaderInjector} 按模板补全。</p>
 */
@Component
public class LowcodeSfcScriptGenerator {

    private static final String GET_LABEL_FN = """
            const getLabel = (options, value) => {
              if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
              let valArr = value;
              if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
                try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
              }
              const resolve = (val) => {
                const stack = [...options];
                while (stack.length > 0) {
                  const node = stack.pop();
                  if (String(node.id || node.value) === String(val)) return node.name || node.label;
                  if (node.children && node.children.length > 0) stack.push(...node.children);
                }
                return val;
              };
              if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
              return resolve(valArr);
            };
            """;

    private static final String GET_UPLOAD_ACTION_FN = """
            const getUploadAction = (tName) => (window.__HC_BASE_API__ || '') + `/lowCode/file/upload/${tName}`;
            """;

    public String buildPlatformCrudBlock(String pageType, String tableName, List<SysLcModelColumn> columns,
            List<LowcodeListBlockBinding> subTableBlocks) {
        if (StringUtils.isEmpty(pageType) || StringUtils.isEmpty(tableName)) {
            return "";
        }
        List<SysLcModelColumn> businessCols = filterBusinessColumns(columns);
        StringBuilder sb = new StringBuilder();
        sb.append(LowcodeSfcScriptContract.PLATFORM_CRUD_START).append("\n");
        boolean routePathEmitted = false;
        switch (pageType) {
            case "classic_list" -> {
                sb.append(buildClassicListBlock(tableName, businessCols, columns));
                routePathEmitted = true; // buildClassicListBlock emits getRoutePath
            }
            case "master_detail" -> sb.append(buildMasterDetailBlock(tableName, businessCols));
            case "standalone_form" -> sb.append(buildStandaloneFormBlock(tableName, businessCols));
            default -> sb.append(buildStandaloneFormBlock(tableName, businessCols));
        }
        if (subTableBlocks != null) {
            for (LowcodeListBlockBinding block : subTableBlocks) {
                if (Boolean.TRUE.equals(block.getSubTable()) && StringUtils.isNotEmpty(block.getTableName())) {
                    sb.append(buildSubTableBlock(block, routePathEmitted));
                    routePathEmitted = true;
                }
            }
        }
        sb.append(LowcodeSfcScriptContract.PLATFORM_CRUD_END).append("\n");
        return sb.toString();
    }



    private String buildClassicListBlock(String tableName, List<SysLcModelColumn> businessCols,
            List<SysLcModelColumn> allCols) {
        StringBuilder sb = new StringBuilder();
        sb.append("const loading = ref(false);\n");
        sb.append("const total = ref(0);\n");
        sb.append("const dataList = ref([]);\n");
        sb.append("const selectedRows = ref([]);\n");
        sb.append("const queryParams = reactive({\n");
        sb.append("  pageNum: 1,\n");
        sb.append("  pageSize: 10");
        for (SysLcModelColumn col : filterQueryColumns(allCols)) {
            sb.append(",\n  ").append(col.getColumnName()).append(": ''");
        }
        sb.append("\n});\n");
        sb.append("const dialogVisible = ref(false);\n");
        sb.append("const formId = ref('');\n");
        sb.append("const formModeVal = ref('add');\n");
        sb.append("const importUploadUrl = computed(() => window.__HC_API_URL__(`/lowCode/data/${tableName}/import`));\n");
        sb.append(GET_LABEL_FN).append("\n");
        sb.append("""
            const getList = async () => {
              loading.value = true;
              try {
                const res = await request.get(`/lowCode/data/${tableName}/list`, { params: queryParams });
                if (res.code === 200) {
                  const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || []);
                  dataList.value = rows;
                  total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0;
                }
              } finally {
                loading.value = false;
              }
            };
            const handleQuery = () => { queryParams.pageNum = 1; getList(); };
            const handleReset = () => resetQuery();
            const handleSizeChange = (val) => { queryParams.pageSize = val; getList(); };
            const handleCurrentChange = (val) => { queryParams.pageNum = val; getList(); };
            const resetQuery = () => {
              queryParams.pageNum = 1;
              queryParams.pageSize = 10;
            """);
        for (SysLcModelColumn col : filterQueryColumns(allCols)) {
            sb.append("  queryParams.").append(col.getColumnName()).append(" = '';\n");
        }
        sb.append("  getList();\n};\n");
        sb.append("const handleSelectionChange = (rows) => { selectedRows.value = rows; };\n");
        sb.append("""
            const getRoutePath = (path) => {
              const appId = sessionStorage.getItem('App-Id');
              return appId ? `/app/${appId}${path}` : path;
            };
            const openDialog = (mode, row) => {
              formModeVal.value = mode;
              formId.value = (row && row.id) ? row.id : '';
              dialogVisible.value = true;
            };
            const handleAdd = () => openDialog('add', null);
            const handleUpdate = (row) => openDialog('update', row);
            const handleEdit = (row) => openDialog('update', row);
            const handleView = (row) => openDialog('view', row);
            const handleCopy = (row) => openDialog('copy', row);
            const openFormDialog = (mode, row) => openDialog(mode, row);
            const handleFormSuccess = () => { dialogVisible.value = false; getList(); };
            const handleDialogClose = () => { getList(); };
            const handleDelete = async (row) => {
              const id = row?.id;
              if (!id) return;
              await ElMessageBox.confirm('确认删除该记录？', '提示', { type: 'warning' });
              const res = await request.delete(`/lowCode/data/${tableName}/${id}`);
              if (res.code === 200) { ElMessage.success('删除成功'); getList(); }
            };
            const handleBatchDelete = async () => {
              if (!selectedRows.value.length) return;
              await ElMessageBox.confirm('确认批量删除选中记录？', '提示', { type: 'warning' });
              for (const row of selectedRows.value) {
                await request.delete(`/lowCode/data/${tableName}/${row.id}`);
              }
              selectedRows.value = [];
              getList();
            };
            const handleExport = () => {
              const ids = selectedRows.value.map(r => r.id).filter(Boolean).join(',');
              window.open(window.__HC_API_URL__(`/lowCode/data/${tableName}/export?ids=${ids}`), '_blank');
            };
            const downloadTemplate = () => {
              window.open(window.__HC_API_URL__(`/lowCode/data/${tableName}/importTemplate`), '_blank');
            };
            """);
        sb.append("onMounted(() => { getList(); });\n");
        return sb.toString().replace("${tableName}", tableName);
    }

    private String buildMasterDetailBlock(String tableName, List<SysLcModelColumn> businessCols) {
        StringBuilder sb = new StringBuilder();
        sb.append("const loading = ref(false);\n");
        sb.append("const total = ref(0);\n");
        sb.append("const dataList = ref([]);\n");
        sb.append("const selectedRow = ref(null);\n");
        sb.append("const queryParams = reactive({ pageNum: 1, pageSize: 10 });\n");
        sb.append("const formRef = ref(null);\n");
        sb.append(buildSelectOptionsBlock(tableName, businessCols));
        sb.append(buildFormReactive(businessCols));
        sb.append(buildRulesReactive(businessCols));
        sb.append("const formMode = ref('add');\n");
        sb.append("const isReadOnly = computed(() => formMode.value === 'view');\n");
        sb.append(GET_LABEL_FN).append("\n");
        sb.append(GET_UPLOAD_ACTION_FN).append("\n");
        sb.append("""
            const getList = async () => {
              loading.value = true;
              try {
                const res = await request.get(`/lowCode/data/${tableName}/list`, { params: queryParams });
                if (res.code === 200) {
                  const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || []);
                  dataList.value = rows;
                  total.value = res.total || 0;
                }
              } finally {
                loading.value = false;
              }
            };
            const getDetail = async (id) => {
              const targetId = id || selectedRow.value?.id || form.id;
              if (!targetId) return;
              const res = await request.get(`/lowCode/data/${tableName}/${targetId}`);
              if (res.code === 200 && res.data) {
            """);
        sb.append(buildUploadAssignLines(businessCols, "res.data"));
        sb.append("    Object.assign(form, res.data);\n");
        sb.append("  }\n};\n");
        sb.append(buildSubmitFormBlock(tableName, businessCols, true));
        sb.append("""
            const handleRowClick = (row) => {
              selectedRow.value = row;
              formMode.value = 'view';
              getDetail(row.id);
            };
            const handleNodeClick = (data) => {
              if (data && data.id) handleRowClick(data);
            };
            const handleAdd = () => {
              selectedRow.value = null;
              formMode.value = 'add';
              Object.keys(form).forEach(k => { form[k] = ''; });
            };
            onMounted(() => { loadOptions(); getList(); });
            """);
        return sb.toString().replace("${tableName}", tableName);
    }

    private String buildStandaloneFormBlock(String tableName, List<SysLcModelColumn> businessCols) {
        StringBuilder sb = new StringBuilder();
        sb.append("const formRef = ref(null);\n");
        sb.append(buildSelectOptionsBlock(tableName, businessCols));
        sb.append(buildFormReactive(businessCols));
        sb.append(buildRulesReactive(businessCols));
        sb.append("const formMode = ref('add');\n");
        sb.append("const isReadOnly = computed(() => formMode.value === 'view');\n");
        sb.append(GET_LABEL_FN).append("\n");
        sb.append(GET_UPLOAD_ACTION_FN).append("\n");
        sb.append("""
            const getDetail = async () => {
              if (!recordId.value) return;
              const res = await request.get(`/lowCode/data/${tableName}/${recordId.value}`);
              if (res.code === 200 && res.data) {
            """);
        sb.append(buildUploadAssignLines(businessCols, "res.data"));
        sb.append("    Object.assign(form, res.data);\n");
        sb.append("  }\n};\n");
        sb.append("""
            const handleReset = () => {
              formRef.value?.resetFields?.();
              if (typeof getDetail === 'function') getDetail();
            };
            """);
        sb.append(buildSubmitFormBlock(tableName, businessCols, false));
        if (hasSelectTypeColumns(businessCols)) {
            sb.append("onMounted(() => { loadOptions(); });\n");
        }
        return sb.toString().replace("${tableName}", tableName);
    }

    private String buildSubTableBlock(LowcodeListBlockBinding block, boolean routePathAlreadyEmitted) {
        String prefix = StringUtils.isNotEmpty(block.getVarPrefix()) ? block.getVarPrefix() : "item";
        String cap = Character.toUpperCase(prefix.charAt(0)) + prefix.substring(1);
        String table = block.getTableName();
        String parentKey = StringUtils.isNotEmpty(block.getParentKey()) ? block.getParentKey() : "parent_id";
        StringBuilder sb = new StringBuilder();
        // --- 列表状态变量 ---
        sb.append("const ").append(prefix).append("List = ref([]);\n");
        sb.append("const ").append(prefix).append("Total = ref(0);\n");
        sb.append("const ").append(prefix).append("Loading = ref(false);\n");
        sb.append("const selected").append(cap).append("List = ref([]);\n");
        sb.append("const ").append(prefix).append("QueryParams = reactive({ pageNum: 1, pageSize: 10, ").append(parentKey).append(": '' });\n");
        // --- 弹窗状态变量 ---
        sb.append("const detail").append(cap).append("DialogVisible = ref(false);\n");
        sb.append("const detail").append(cap).append("DialogTitle = ref('');\n");
        sb.append("const detail").append(cap).append("FormId = ref('');\n");
        sb.append("const detail").append(cap).append("FormMode = ref('add');\n");
        sb.append("const detail").append(cap).append("FormPagePath = ref('/dynamic/").append(table).append("/form');\n");
        // --- 列表加载方法 ---
        sb.append("const get").append(cap).append("List = async () => {\n");
        sb.append("  ").append(prefix).append("Loading.value = true;\n");
        sb.append("  try {\n");
        sb.append("    const fk = form.id || (typeof recordId !== 'undefined' ? recordId?.value : null) || selectedRow?.value?.id;\n");
        sb.append("    ").append(prefix).append("QueryParams.").append(parentKey).append(" = fk || '';\n");
        sb.append("    const res = await request.get(`/lowCode/data/").append(table).append("/list`, { params: ").append(prefix).append("QueryParams });\n");
        sb.append("    if (res.code === 200) {\n");
        sb.append("      const rows = Array.isArray(res.data) ? res.data : (res.rows || []);\n");
        sb.append("      ").append(prefix).append("List.value = rows;\n");
        sb.append("      ").append(prefix).append("Total.value = res.total || rows.length;\n");
        sb.append("    }\n");
        sb.append("  } finally {\n");
        sb.append("    ").append(prefix).append("Loading.value = false;\n");
        sb.append("  }\n");
        sb.append("};\n");
        // --- getRoutePath（仅在外层未声明时注入，避免重复声明导致 Vite 编译报错） ---
        if (!routePathAlreadyEmitted) {
            sb.append("const getRoutePath = (path) => { const appId = sessionStorage.getItem('App-Id'); return appId ? `/app/${appId}${path}` : path; };\n");
        }
        // --- 选择变更 ---
        sb.append("const handle").append(cap).append("SelectionChange = (rows) => { selected").append(cap).append("List.value = rows; };\n");
        // --- 新增：打开弹窗 ---
        sb.append("const handleAdd").append(cap).append(" = () => {\n");
        sb.append("  detail").append(cap).append("FormId.value = '';\n");
        sb.append("  detail").append(cap).append("FormMode.value = 'add';\n");
        sb.append("  detail").append(cap).append("DialogTitle.value = '新增").append(cap).append("';\n");
        sb.append("  detail").append(cap).append("DialogVisible.value = true;\n");
        sb.append("};\n");
        // --- 修改：打开弹窗 ---
        sb.append("const handleEdit").append(cap).append(" = (row) => {\n");
        sb.append("  detail").append(cap).append("FormId.value = row.id;\n");
        sb.append("  detail").append(cap).append("FormMode.value = 'update';\n");
        sb.append("  detail").append(cap).append("DialogTitle.value = '修改").append(cap).append("';\n");
        sb.append("  detail").append(cap).append("DialogVisible.value = true;\n");
        sb.append("};\n");
        // --- 弹窗回调 ---
        sb.append("const handle").append(cap).append("DetailFormSuccess = () => {\n");
        sb.append("  detail").append(cap).append("DialogVisible.value = false;\n");
        sb.append("  get").append(cap).append("List();\n");
        sb.append("  ElMessage.success('操作成功');\n");
        sb.append("};\n");
        sb.append("const handle").append(cap).append("DetailDialogClose = () => {\n");
        sb.append("  detail").append(cap).append("FormId.value = '';\n");
        sb.append("};\n");
        // --- 单条删除 ---
        sb.append("const handleDelete").append(cap).append(" = async (row) => {\n");
        sb.append("  if (!row?.id) return;\n");
        sb.append("  await ElMessageBox.confirm('确认删除该记录？', '提示', { type: 'warning' });\n");
        sb.append("  const res = await request.delete(`/lowCode/data/").append(table).append("/${row.id}`);\n");
        sb.append("  if (res.code === 200) { ElMessage.success('删除成功'); get").append(cap).append("List(); }\n");
        sb.append("};\n");
        // --- 批量删除 ---
        sb.append("const handleBatchDelete").append(cap).append(" = async () => {\n");
        sb.append("  if (!selected").append(cap).append("List.value.length) return;\n");
        sb.append("  await ElMessageBox.confirm('确认批量删除选中记录？', '提示', { type: 'warning' });\n");
        sb.append("  for (const row of selected").append(cap).append("List.value) {\n");
        sb.append("    await request.delete(`/lowCode/data/").append(table).append("/${row.id}`);\n");
        sb.append("  }\n");
        sb.append("  selected").append(cap).append("List.value = [];\n");
        sb.append("  get").append(cap).append("List();\n");
        sb.append("};\n");
        return sb.toString();
    }

    private String buildFormReactive(List<SysLcModelColumn> businessCols) {
        StringBuilder sb = new StringBuilder("const form = reactive({\n  id: ''");
        for (SysLcModelColumn col : businessCols) {
            if ("id".equals(col.getColumnName())) {
                continue;
            }
            sb.append(",\n  ").append(col.getColumnName()).append(": ''");
        }
        sb.append("\n});\n");
        return sb.toString();
    }

    private String buildRulesReactive(List<SysLcModelColumn> businessCols) {
        StringBuilder sb = new StringBuilder("const rules = reactive({\n");
        boolean first = true;
        for (SysLcModelColumn col : businessCols) {
            if (col.getIsRequired() != null && col.getIsRequired() == 1) {
                if (!first) {
                    sb.append(",\n");
                }
                String label = StringUtils.isNotEmpty(col.getColumnComment()) ? col.getColumnComment() : col.getColumnName();
                sb.append("  ").append(col.getColumnName())
                        .append(": [{ required: true, message: '请输入").append(label).append("', trigger: 'blur' }]");
                first = false;
            }
        }
        sb.append(first ? "" : "\n").append("});\n");
        return sb.toString();
    }

    private String buildUploadParseLines(List<SysLcModelColumn> cols, String rowVar) {
        StringBuilder sb = new StringBuilder();
        for (SysLcModelColumn col : cols) {
            if (isUploadType(col.getComponentType())) {
                sb.append("    if (").append(rowVar).append(".").append(col.getColumnName())
                        .append(" && typeof ").append(rowVar).append(".").append(col.getColumnName())
                        .append(" === 'string') {\n");
                sb.append("      try { form.").append(col.getColumnName()).append(" = JSON.parse(")
                        .append(rowVar).append(".").append(col.getColumnName()).append("); } catch (e) { form.")
                        .append(col.getColumnName()).append(" = []; }\n");
                sb.append("    } else if (!").append(rowVar).append(".").append(col.getColumnName())
                        .append(") { form.").append(col.getColumnName()).append(" = []; }\n");
            }
        }
        return sb.toString();
    }

    private String buildUploadAssignLines(List<SysLcModelColumn> cols, String rowVar) {
        return buildUploadParseLines(cols, rowVar);
    }

    private String buildSubmitFormBlock(String tableName, List<SysLcModelColumn> businessCols, boolean masterDetail) {
        StringBuilder uploadSubmit = new StringBuilder();
        for (SysLcModelColumn col : businessCols) {
            if (isUploadType(col.getComponentType())) {
                uploadSubmit.append("    if (Array.isArray(postData.").append(col.getColumnName())
                        .append(")) postData.").append(col.getColumnName())
                        .append(" = JSON.stringify(postData.").append(col.getColumnName()).append(");\n");
            }
        }
        String afterSuccess = masterDetail
                ? "    getList();\n    if (form.id) getDetail(form.id);\n"
                : "    const newId = res.data?.id || res.data || res.id;\n    if (newId) form.id = newId;\n    getDetail();\n    emit('success', newId);\n";
        return ("""
            const submitForm = async () => {
              if (formMode.value === 'view') return;
              if (!formRef.value) return;
              await formRef.value.validate(async (valid) => {
                if (!valid) return;
                const postData = { ...form };
            """ + uploadSubmit + """
                const isEdit = formMode.value === 'update' || formMode.value === 'edit';
                if (formMode.value === 'copy') delete postData.id;
                const res = await request({ url: `/lowCode/data/${tableName}`, method: isEdit ? 'put' : 'post', data: postData });
                if (res.code === 200) {
                  ElMessage.success(isEdit ? '修改成功' : '保存成功');
            """ + afterSuccess + """
                }
              });
            };
            """).replace("${tableName}", tableName);
    }

    private List<SysLcModelColumn> filterBusinessColumns(List<SysLcModelColumn> columns) {
        if (columns == null) {
            return List.of();
        }
        return columns.stream()
                .filter(c -> "business".equals(c.getColumnCategory()) || c.getColumnCategory() == null)
                .collect(Collectors.toList());
    }

    private List<SysLcModelColumn> filterQueryColumns(List<SysLcModelColumn> columns) {
        if (columns == null) {
            return List.of();
        }
        List<SysLcModelColumn> result = new ArrayList<>();
        for (SysLcModelColumn col : columns) {
            if (col.getIsQuery() != null && col.getIsQuery() == 1) {
                result.add(col);
            }
        }
        return result;
    }

    private boolean isUploadType(String componentType) {
        return componentType != null && LowCodeConstants.UPLOAD_COMPONENTS.contains(componentType);
    }

    private boolean isSelectType(String componentType) {
        return componentType != null && LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(componentType);
    }

    private boolean hasSelectTypeColumns(List<SysLcModelColumn> businessCols) {
        return businessCols.stream().anyMatch(c -> isSelectType(c.getComponentType()));
    }

    /**
     * 对齐 pc-form.js：为 select/radio/checkbox/cascader 等声明 Options 并在 loadOptions 中拉取分类树。
     */
    private String buildSelectOptionsBlock(String tableName, List<SysLcModelColumn> businessCols) {
        List<SysLcModelColumn> selectCols = businessCols.stream()
                .filter(c -> isSelectType(c.getComponentType()))
                .collect(Collectors.toList());
        if (selectCols.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (SysLcModelColumn col : selectCols) {
            String optionsVar = LowcodeVueTextUtil.toCamelCase(col.getColumnName()) + "Options";
            sb.append("const ").append(optionsVar).append(" = ref([]);\n");
        }
        sb.append("const loadOptions = async () => {\n");
        for (SysLcModelColumn col : selectCols) {
            sb.append(buildCategoryLoadLine(tableName, col));
        }
        sb.append("};\n");
        return sb.toString();
    }

    private String buildCategoryLoadLine(String tableName, SysLcModelColumn col) {
        String optionsVar = LowcodeVueTextUtil.toCamelCase(col.getColumnName()) + "Options";
        String componentType = col.getComponentType();
        if ("relate-dept".equals(componentType)) {
            return "  request.get('/system/user/deptTree').then(res => {\n"
                    + "    if (res.code === 200) " + optionsVar + ".value = res.data || [];\n"
                    + "  });\n";
        }
        String categoryType = tableName + "_" + col.getColumnName();
        boolean flatChildren = componentType != null
                && java.util.Set.of("select", "radio", "checkbox", "checkbox-group", "transfer")
                        .contains(componentType);
        String assign = flatChildren
                ? optionsVar + ".value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);"
                : optionsVar + ".value = data || [];";
        return "  request.get('/system/categoryTree/tree', { params: { categoryType: '" + categoryType + "' } }).then(res => {\n"
                + "    if (res.code === 200) {\n"
                + "      const data = res.data || res.rows || [];\n"
                + "      " + assign + "\n"
                + "    }\n"
                + "  });\n";
    }
}
