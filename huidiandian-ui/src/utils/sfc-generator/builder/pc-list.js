import { REMOTE_DATA_COMPONENTS, isTextOptionType, buildTextOptionsAssign, findLeftTreeColumn } from '../config';
import { buildListDisplaySfc } from './pc-list-display.js';
import { buildTreeNodeCardsHtml, buildTreeNodeCardsScript, buildTreeNodeCardsStyle } from './tree-cards.js';

function buildAllQueryParams(queryCols, isFlow) {
  const items = queryCols.map(c => ({
    type: 'column',
    label: c.columnComment,
    prop: c.columnName,
    comp: c.componentType
  }));
  if (isFlow) {
    items.push({ type: 'flow', label: '审核状态', prop: 'audit_status' });
  }
  return items;
}

const INLINE_QUERY_CONTROL_WIDTH = '200px';
const EXCLUDED_LIST_COMPONENTS = ['textarea', 'editor', 'code-editor', 'remark'];
const MAX_LIST_COLUMNS = 6;
const LIST_COLUMN_WIDTH = 160;

function buildQueryControlHtml(item, bindPrefix, compact = false) {
  const controlWidth = compact ? INLINE_QUERY_CONTROL_WIDTH : '100%';
  if (item.type === 'flow') {
    return `            <el-select v-model="${bindPrefix}.audit_status" placeholder="请选择审核状态" clearable style="width:${controlWidth}">
              <el-option label="全部" value="" />
              <el-option label="待提交" value="0" />
              <el-option label="审核中" value="1" />
              <el-option label="已通过" value="2" />
              <el-option label="已驳回" value="3" />
            </el-select>`;
  }
  if (item.comp && item.comp.includes('-range')) {
    return `            <el-date-picker v-model="${bindPrefix}.${item.prop}_begin" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width:48%" />
            <span style="display:inline-block;width:4%;text-align:center">至</span>
            <el-date-picker v-model="${bindPrefix}.${item.prop}_end" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width:48%" />`;
  }
  if (item.comp === 'date-picker' || (item.comp && item.comp.includes('date'))) {
    return `            <el-date-picker v-model="${bindPrefix}.${item.prop}" type="date" placeholder="请选择${item.label}" value-format="YYYY-MM-DD" clearable style="width:${controlWidth}" />`;
  }
  if (item.comp === 'cascader') {
    return `            <el-cascader v-model="${bindPrefix}.${item.prop}" :options="[{ id: '', label: '全部' }, ...${item.prop}Options]" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${item.label}" clearable style="width:${controlWidth}" />`;
  }
  if (item.comp === 'tree-select') {
    return `            <el-tree-select v-model="${bindPrefix}.${item.prop}" :data="[{ id: '', label: '全部' }, ...${item.prop}Options]" :props="{ label: 'label', value: 'id', children: 'children' }" placeholder="请选择${item.label}" clearable style="width:${controlWidth}" />`;
  }
  if (REMOTE_DATA_COMPONENTS.includes(item.comp)) {
    return `            <el-select v-model="${bindPrefix}.${item.prop}" placeholder="请选择${item.label}" clearable style="width:${controlWidth}">
              <el-option label="全部" value="" />
              <el-option v-for="opt in ${item.prop}Options" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>`;
  }
  return `            <el-input v-model="${bindPrefix}.${item.prop}" placeholder="请输入${item.label}" clearable @keyup.enter="handleQuery" />`;
}

function buildOptionsLoadLine(table, column, treeCol) {
  // 仅按 optionType：text→options；remote/空→分类树（残留 options 忽略）
  if (isTextOptionType(column)) {
    return buildTextOptionsAssign(column);
  }
  const isTreeField = treeCol && column.columnName === treeCol.columnName;
  if (isTreeField) {
    return `  metadataStore.getCategoryTree('${table.tableName}_${column.columnName}', appId.value).then(data => {
    ${column.columnName}Options.value = data || [];
  });`;
  }
  return `  metadataStore.getCategoryTree('${table.tableName}_${column.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${column.componentType}')) {
      ${column.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${column.columnName}Options.value = data || [];
    }
  });`;
}

function genTemplate(table, columns, treeCol, queryCols, isFlow, listCols, batchCols) {
  const treeHtml = treeCol ? `    <el-row :gutter="20">
      <!-- 左侧分类节点树：卡片式节点，支持多级展开 -->
      <el-col :span="showTree ? 4 : 0" :xs="24" v-if="showTree" class="tree-column">
        <div class="head-container">
          <el-input v-model="filterText" placeholder="搜索内容" clearable prefix-icon="Search" style="margin-bottom: 16px" />
        </div>
        <div class="head-container">
${buildTreeNodeCardsHtml()}
        </div>
      </el-col>
      <el-col :span="showTree ? 20 : 24" :xs="24" class="list-main-column" style="position: relative">
        <div class="toggle-tree" @click="showTree = !showTree" :style="{ left: showTree ? '-7px' : '0' }">
           <el-icon><component :is="showTree ? 'ArrowLeft' : 'ArrowRight'" /></el-icon>
        </div>` : '';

  const allQueryParams = buildAllQueryParams(queryCols, isFlow);
  const hasAdvancedQuery = allQueryParams.length > 4;

  const queryItemsHtml = allQueryParams.slice(0, 4).map(item =>
    `          <el-form-item prop="${item.prop}">\n${buildQueryControlHtml(item, 'queryParams', true)}\n          </el-form-item>`
  ).join('\n');

  const advancedQueryButtonHtml = hasAdvancedQuery ? `          <el-button icon="Operation" @click="openAdvancedQuery">高级查询</el-button>` : '';

  const advancedQueryItemsHtml = allQueryParams.map(item =>
    `        <el-form-item label="${item.label}" prop="${item.prop}">
${buildQueryControlHtml(item, 'advancedParams')}
        </el-form-item>`
  ).join('\n');

  const advancedQueryDrawerHtml = hasAdvancedQuery ? `
    <!-- 高级查询抽屉 -->
    <el-drawer v-model="showAdvancedQuery" title="高级查询" direction="rtl" size="420px" destroy-on-close>
      <el-form :model="advancedParams" label-width="100px">
${advancedQueryItemsHtml}
      </el-form>
      <template #footer>
        <el-button @click="handleAdvancedReset">重置</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>` : '';

  let tableColumnsHtml = '';
  if (listCols.length > 0) {
    const firstCol = listCols[0];
    const dialogType = firstCol.relateType || 'select';
    const firstColHtml = firstCol.componentType === 'input-relate'
      ? `              <div @click="handleView(scope.row)" style="cursor: pointer;">
                <RelatedField v-model="scope.row.${firstCol.columnName}" table-name="${table.tableName}" column-name="${firstCol.columnName}" dialog-type="${dialogType}" show-type="title" :disabled="true" />
              </div>`
      : (firstCol.componentType === 'map'
        ? `              <lc-map-cell :value="scope.row.${firstCol.columnName}" />`
        : `              <el-button link type="primary" @click="handleView(scope.row)">{{ scope.row.${firstCol.columnName} }}</el-button>`);

    tableColumnsHtml += `          <el-table-column label="${firstCol.columnComment}" align="left" class-name="list-title-col" prop="${firstCol.columnName}">
            <template #default="scope">
${firstColHtml}
            </template>
          </el-table-column>\n`;

    for (let i = 1; i < listCols.length; i++) {
      const col = listCols[i];
      let innerHtml = '';
      let widthAttr = ` width="${LIST_COLUMN_WIDTH}"`;
      if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
        innerHtml = `              <span>{{ getLabel(${col.columnName}Options, scope.row.${col.columnName}) }}</span>`;
      } else if (col.componentType === 'city-select') {
        widthAttr = ' width="180"';
        innerHtml = `              <city-select v-model="scope.row.${col.columnName}" :disabled="true" />`;
      } else if (col.componentType === 'image-upload') {
        widthAttr = ' width="120"';
        innerHtml = `              <image-upload v-model="scope.row.${col.columnName}" :disabled="true" />`;
      } else if (col.componentType === 'upload') {
        widthAttr = ' width="150"';
        innerHtml = `              <div v-if="scope.row.${col.columnName}">
                <template v-if="Array.isArray(scope.row.${col.columnName})">
                  <div v-for="(file, idx) in scope.row.${col.columnName}" :key="idx" style="margin-bottom: 5px;">
                    <template v-if="file.url && (file.url.includes('type=image') || /\\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                      <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                    </template>
                    <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
                  </div>
                </template>
                <span v-else>{{ scope.row.${col.columnName} }}</span>
              </div>`;
      } else if (col.componentType === 'input-relate') {
        const dType = col.relateType || 'select';
        widthAttr = ' width="160"';
        innerHtml = `              <RelatedField v-model="scope.row.${col.columnName}" table-name="${table.tableName}" column-name="${col.columnName}" dialog-type="${dType}" show-type="title" :disabled="true" />`;
      } else if (col.componentType === 'map') {
        widthAttr = ' min-width="220"';
        innerHtml = `              <lc-map-cell :value="scope.row.${col.columnName}" />`;
      } else {
        tableColumnsHtml += `          <el-table-column label="${col.columnComment}" align="center" prop="${col.columnName}" width="${LIST_COLUMN_WIDTH}" :show-overflow-tooltip="true" />\n`;
        continue;
      }
      tableColumnsHtml += `          <el-table-column label="${col.columnComment}" align="center"${widthAttr}>
            <template #default="scope">
${innerHtml}
            </template>
          </el-table-column>\n`;
    }
  }

  const flowColumnHtml = isFlow ? `          <el-table-column label="审核状态" align="center" prop="audit_status" width="120">
            <template #default="scope">
              <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
            </template>
          </el-table-column>` : '';

  const batchFieldOptionsHtml = batchCols.length > 0
    ? batchCols.map(c => `            <el-option label="${c.columnComment}" value="${c.columnName}" />`).join('\n')
    : '            <el-option label="暂无可批量修改字段" value="" disabled />';

  const batchValueSelectHtml = batchCols.map(c =>
    `          <el-select v-if="batchForm.field === '${c.columnName}'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="opt in ${c.columnName}Options" :key="opt.id" :label="opt.name" :value="opt.id" />
          </el-select>`
  ).join('\n');

  // 次要操作统一收进「更多操作」下拉：复制、批量提审、批量审核、批量操作
  const flowAuditItemsHtml = isFlow ? `
                <el-dropdown-item command="batchSubmitReview" v-if="modelPerm.canEdit === 1" :disabled="multiple">批量提审</el-dropdown-item>
                <el-dropdown-item command="batchAudit" v-if="modelPerm.canEdit === 1" :disabled="multiple">批量审核</el-dropdown-item>` : '';

  const moreActionsHtml = `          <el-dropdown v-if="modelPerm.canAdd === 1 || modelPerm.canEdit === 1" trigger="click" @command="handleMoreAction">
            <el-button type="primary" plain icon="MoreFilled">
              更多操作<el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="copy" v-if="modelPerm.canAdd === 1" :disabled="single">复制</el-dropdown-item>${flowAuditItemsHtml}
                <el-dropdown-item command="batchOperate" v-if="modelPerm.canEdit === 1">批量操作</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>`;

  const endTreeHtml = treeCol ? `      </el-col>\n    </el-row>` : '';

  return `<template>
  <div class="app-container" style="padding:20px">
${treeHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryItemsHtml}
        </el-form>

        <div class="operation-toolbar mb8">
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
${advancedQueryButtonHtml}
          <el-button v-if="modelPerm.canAdd === 1" type="primary" plain icon="Plus" @click="handleAdd">添加</el-button>
          <el-button v-if="modelPerm.canEdit === 1" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          <el-button v-if="modelPerm.canDelete === 1" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>
          <el-button v-if="modelPerm.canImport === 1" type="info" plain icon="Upload" @click="handleImport">导入</el-button>
          <el-dropdown v-if="modelPerm.canExport === 1" @command="handleExport">
            <el-button type="warning" plain icon="Download">
              导出<el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="selected" :disabled="multiple">导出所选</el-dropdown-item>
                <el-dropdown-item command="all">导出全部</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
${moreActionsHtml}
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </div>

        <el-table ref="rowSelectionTableRef" v-loading="loading" :data="dataList" width="100%" style="width: 100%" @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column type="index" label="序号" width="70" align="center" />
${tableColumnsHtml}
${flowColumnHtml}
        </el-table>

        <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

${endTreeHtml}
    <el-dialog v-model="formOpen" :title="formTitle" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleDialogClose">
       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close @close="handleDialogClose">
      <div class="import-area">
        <el-button icon="Download" @click="downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          ref="uploadRef"
          :action="importUploadUrl"
          :auto-upload="false"
          :on-change="handleImportFileChange"
          :limit="1"
          accept=".xlsx,.xls,.csv"
          drag
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip text-center">支持 .xlsx .xls .csv 格式</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%">
${batchFieldOptionsHtml}
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="batchForm.scope">
            <el-radio value="selected">所选数据</el-radio>
            <el-radio value="all">全部数据</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="batchForm.field">
${batchValueSelectHtml}
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="handleBatchSubmit" :loading="batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

${advancedQueryDrawerHtml}

    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container" style="height: 85vh">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>
  </div>
</template>`;
}

function genScript(table, treeCol, queryCols, isFlow, uniqueRemoteCols, batchCols) {
  const hasAdvancedQuery = queryCols.length + (isFlow ? 1 : 0) > 4;
  const queryDefaults = queryCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `    ${c.columnName}_begin: undefined,\n    ${c.columnName}_end: undefined,`;
    }
    return `    ${c.columnName}: undefined,`;
  }).join('\n');
  const advancedDefaults = queryCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `    ${c.columnName}_begin: undefined,\n    ${c.columnName}_end: undefined,`;
    }
    return `    ${c.columnName}: undefined,`;
  }).join('\n');
  const advancedFlowDefault = isFlow ? `    audit_status: undefined,` : '';
  // 左树字段已含于查询字段时无需重复初始化
  const queryColNames = new Set(queryCols.map(c => c.columnName));
  const treeDefault = treeCol && !queryColNames.has(treeCol.columnName) ? `    ${treeCol.columnName}: undefined,` : '';
  const flowDefault = isFlow ? `    audit_status: undefined,` : '';
  const defaultBatchField = batchCols.length > 0 ? batchCols[0].columnName : '';

  const applyAdvancedSearchLines = [
    ...queryCols.map(c => {
      if (c.componentType && c.componentType.includes('-range')) {
        return `  const ${c.columnName}Begin = advancedParams.${c.columnName}_begin;
  const ${c.columnName}End = advancedParams.${c.columnName}_end;
  if (${c.columnName}Begin || ${c.columnName}End) {
    queryParams.value.${c.columnName} = \`\${${c.columnName}Begin || ''},\${${c.columnName}End || ''}\`;
  } else {
    queryParams.value.${c.columnName} = undefined;
  }`;
      }
      return `  queryParams.value.${c.columnName} = advancedParams.${c.columnName} || undefined;`;
    }),
    isFlow ? `  queryParams.value.audit_status = advancedParams.audit_status || undefined;` : ''
  ].filter(Boolean).join('\n');

  const resetQueryFieldLines = [
    ...queryCols.map(c => {
      if (c.componentType && c.componentType.includes('-range')) {
        return `  queryParams.value.${c.columnName} = undefined;\n  queryParams.value.${c.columnName}_begin = undefined;\n  queryParams.value.${c.columnName}_end = undefined;`;
      }
      return `  queryParams.value.${c.columnName} = undefined;`;
    }),
    isFlow ? `  queryParams.value.audit_status = undefined;` : '',
    treeCol && !queryColNames.has(treeCol.columnName) ? `  queryParams.value.${treeCol.columnName} = undefined;` : ''
  ].filter(Boolean).join('\n');

  const normalizeRangeLines = queryCols
    .filter(c => c.componentType && c.componentType.includes('-range'))
    .map(c => `  if (queryParams.value.${c.columnName}_begin || queryParams.value.${c.columnName}_end) {
    queryParams.value.${c.columnName} = \`\${queryParams.value.${c.columnName}_begin || ''},\${queryParams.value.${c.columnName}_end || ''}\`;
  }`)
    .join('\n');

  const resetAdvancedFieldLines = [
    ...queryCols.map(c => {
      if (c.componentType && c.componentType.includes('-range')) {
        return `  advancedParams.${c.columnName}_begin = undefined;\n  advancedParams.${c.columnName}_end = undefined;`;
      }
      return `  advancedParams.${c.columnName} = undefined;`;
    }),
    isFlow ? `  advancedParams.audit_status = undefined;` : ''
  ].filter(Boolean).join('\n');

  const syncAdvancedFieldLines = [
    ...queryCols.map(c => {
      if (c.componentType && c.componentType.includes('-range')) {
        return `  advancedParams.${c.columnName}_begin = queryParams.value.${c.columnName}_begin;
  advancedParams.${c.columnName}_end = queryParams.value.${c.columnName}_end;`;
      }
      return `  advancedParams.${c.columnName} = queryParams.value.${c.columnName};`;
    }),
    isFlow ? `  advancedParams.audit_status = queryParams.value.audit_status;` : ''
  ].filter(Boolean).join('\n');

  const advancedQueryScript = hasAdvancedQuery ? `
const showAdvancedQuery = ref(false);
const advancedParams = reactive({
${advancedDefaults}
${advancedFlowDefault}
});

const openAdvancedQuery = () => {
${syncAdvancedFieldLines}
  showAdvancedQuery.value = true;
};

const applyAdvancedSearch = () => {
${applyAdvancedSearchLines}
};

const handleAdvancedQuery = () => {
  applyAdvancedSearch();
  showAdvancedQuery.value = false;
  queryParams.value.pageNum = 1;
  normalizeRangeQueryParams();
  getList();
};

const handleAdvancedReset = () => {
${resetAdvancedFieldLines}
};` : '';

  const optionsInit = uniqueRemoteCols.map(c => `const ${c.columnName}Options = ref([]);`).join('\n');

  const treeWatchAndMethods = treeCol
    ? buildTreeNodeCardsScript(`${treeCol.columnName}Options`, treeCol.columnName)
    : '';

  const optionsLoad = uniqueRemoteCols.map((c) => buildOptionsLoadLine(table, c, treeCol)).join('\n');

  const flowSubmitLogic = isFlow ? `const showBatchFlowResult = (res, actionLabel) => {
  if (res.code !== 200) {
    ElMessage.error(res.msg || \`\${actionLabel}失败\`);
    return;
  }
  const result = res.data || {};
  const successCount = result.successCount || 0;
  const failCount = result.failCount || 0;
  if (failCount > 0) {
    ElMessage.warning(\`\${actionLabel}完成：成功 \${successCount} 条，失败 \${failCount} 条\`);
  } else {
    ElMessage.success(\`\${actionLabel}成功，共 \${successCount} 条\`);
  }
  getList();
};

const handleSubmit = (row) => {
  ElMessageBox.confirm('确认提交审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: modelId.value, recordId: row.id } });
  }).then((res) => {
    if (res.code === 200) {
      ElMessage.success('提交成功');
      getList();
    } else {
      ElMessage.error(res.msg || '提交失败');
    }
  }).catch(() => {});
};

const handleAudit = (row) => {
  openForm('audit', row.id, '流程审核');
};

const handleBatchSubmitReview = () => {
  const rows = selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status);
  if (rows.length === 0) {
    ElMessage.warning('请勾选待提交状态的数据');
    return;
  }
  ElMessageBox.confirm(\`确认批量提交 \${rows.length} 条数据审核吗？\`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({
      url: '/api/lc/flow/batchSubmit',
      method: 'post',
      data: { modelId: modelId.value, recordIds: rows.map(row => row.id) }
    });
  }).then((res) => {
    showBatchFlowResult(res, '批量提审');
  }).catch(() => {});
};

const handleBatchAudit = async () => {
  const rows = selectedRows.value.filter(row => row.audit_status == '1');
  if (rows.length === 0) {
    ElMessage.warning('请勾选审核中状态的数据');
    return;
  }
  try {
    const todoRes = await request({
      url: '/flow/execute/toDoPage',
      method: 'get',
      params: { pageNum: 1, pageSize: 999 }
    });
    const todoList = todoRes.rows || [];
    const businessIdSet = new Set(rows.map(row => \`\${modelId.value}:\${row.id}\`));
    const taskMap = new Map();
    todoList.forEach(task => {
      if (task.businessId && businessIdSet.has(task.businessId)) {
        taskMap.set(task.businessId, task.id);
      }
    });
    const paramsList = [];
    const missingIds = [];
    rows.forEach(row => {
      const businessId = \`\${modelId.value}:\${row.id}\`;
      const taskId = taskMap.get(businessId);
      if (taskId) {
        paramsList.push({
          modelId: modelId.value,
          recordId: row.id,
          taskId,
          message: '同意',
          data: {}
        });
      } else {
        missingIds.push(row.id);
      }
    });
    if (paramsList.length === 0) {
      ElMessage.warning('未找到可办理的待办任务，请确认当前用户有审批权限');
      return;
    }
    const confirmMsg = missingIds.length > 0
      ? \`共选中 \${rows.length} 条，可办理 \${paramsList.length} 条（\${missingIds.length} 条无待办任务将跳过），确认批量审核通过吗？\`
      : \`确认批量审核通过 \${paramsList.length} 条数据吗？\`;
    ElMessageBox.confirm(confirmMsg, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
      return request({
        url: '/api/lc/flow/batchApprove',
        method: 'post',
        data: paramsList
      });
    }).then((res) => {
      showBatchFlowResult(res, '批量审核');
    }).catch(() => {});
  } catch (e) {
    ElMessage.error('获取待办任务失败，无法批量审核');
  }
};` : '';

  const moreActionsScript = `const moreActionHandlers = {
  copy: () => handleCopy(),
  batchOperate: () => {
    showBatchDialog.value = true;
  }${isFlow ? `,
  batchSubmitReview: () => handleBatchSubmitReview(),
  batchAudit: () => handleBatchAudit()` : ''}
};

const handleMoreAction = (command) => {
  const handler = moreActionHandlers[command];
  if (handler) handler();
};`;

  return `<script setup>
import { ref, reactive, toRefs, onMounted, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { publishFormRecord, publishListSelection } from '@/utils/octopHostContext';

const metadataStore = useMetadataStore();

const router = useRouter();
const rowSelectionTableRef = ref();
const handleTableRowClick = (row, column, event) => {
  if (event && event.target && event.target.closest && event.target.closest('button,a,input,textarea,select,.el-checkbox,.el-switch,.el-button,.el-link,.el-dropdown,.el-select,.el-table__expand-icon,.drag-handle')) {
    return;
  }
  if (rowSelectionTableRef.value) rowSelectionTableRef.value.toggleRowSelection(row);
};
const loading = ref(true);
const showSearch = ref(true);
const showTree = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dataList = ref([]);
const filterText = ref('');

// 表单对话框状态
const formOpen = ref(false);
const formId = ref(null);
const formMode = ref('add');
const formTitle = ref('');

// 导入状态
const importDialogVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);

// 批量操作状态
const showBatchDialog = ref(false);
const batchSubmitting = ref(false);
const batchForm = reactive({ field: '${defaultBatchField}', scope: 'selected', value: '' });

// 预览状态
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

const modelId = ref('${table.id}');
const tableName = ref('${table.tableName}');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限接口返回后再显示对应按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canView: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0,
  canImport: 0,
  canExport: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      Object.keys(modelPerm).forEach((key) => {
        if (key === 'loaded') return;
        if (res.data[key] !== undefined && res.data[key] !== null) {
          modelPerm[key] = Number(res.data[key]) === 1 ? 1 : 0;
        }
      });
      if (res.data.canList == null) {
        modelPerm.canList = Number(res.data.canView) === 1 ? 1 : 0;
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};

const importUploadUrl = computed(() => {
  const path = \`/lowCode/data/\${tableName.value}/import\`;
  if (typeof window.__HC_API_URL__ === 'function') return window.__HC_API_URL__(path);
  return (import.meta.env.VITE_APP_BASE_API || '') + path;
});

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
${queryDefaults}
${treeDefault}
${flowDefault}
  }
});
const { queryParams } = toRefs(data);

${optionsInit}

onMounted(async () => {
  loadOptions();
  await loadModelPermission();
  getList();
});

${treeWatchAndMethods}

const loadOptions = async () => {
${optionsLoad}
};

const normalizeRangeQueryParams = () => {
${normalizeRangeLines || '  // no range query fields'}
};

const getList = () => {
  normalizeRangeQueryParams();
  loading.value = true;
  request({
    url: \`/lowCode/data/\${tableName.value}/list\`,
    method: 'get',
    params: queryParams.value
  }).then(res => {
    dataList.value = res.rows;
    total.value = res.total;
    loading.value = false;
  });
};

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
${resetQueryFieldLines}
${hasAdvancedQuery ? resetAdvancedFieldLines : ''}
${treeCol ? '  resetTreeNodeSelection();' : ''}
  handleQuery();
};
${advancedQueryScript}

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
  ids.value = selection.map(item => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
  publishListSelection(selection, { pageName: tableName.value });
};

const openForm = (mode, id, title) => {
  formMode.value = mode;
  formId.value = id;
  formTitle.value = title;
  formOpen.value = true;
  if (mode !== 'add' && id != null && id !== '') {
    publishFormRecord(id, { pageName: tableName.value, source: 'form' });
  }
};

const handleFormSuccess = () => {
  formOpen.value = false;
  getList();
};

const handleDialogClose = () => {
  getList();
};

const handleSwitchMode = (mode, id) => {
  formMode.value = mode;
  if (id) formId.value = id;
};

const getFormPath = () => {
  const path = \`/dynamic/\${tableName.value}/form\`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) return \`/app/\${appId}\${path}\`;
  return path;
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\\s*(-?\\d{15,})(?=\\s*[,}\\]])/g, ': "$1"')
        .replace(/([\\[,]\\s*)(-?\\d{15,})(?=\\s*[,}\\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = safeJsonParse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};

const handleFilePreview = (file) => {
  let url = file.url || '';
  if (url && url.startsWith('/lowCode/file/preview') && !url.includes(import.meta.env.VITE_APP_BASE_API)) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  const name = file.name || '';
  const ext = name.split('.').pop().toLowerCase();
  let type = 'file';
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = 'image';
  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = 'video';
  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = 'doc';
  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = 'zip';
  if (url.includes('/lowCode/preview/viewer')) {
    if (!url.includes('type=')) url += (url.includes('?') ? '&' : '?') + 'type=' + type;
    if (!url.includes('appId=') && appId.value) url += (url.includes('?') ? '&' : '?') + 'appId=' + appId.value;
  }
  previewTitle.value = name;
  previewSrc.value = url;
  previewOpen.value = true;
};

const handleAdd = () => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    ElMessage.warning('没有新增权限');
    return;
  }
  openForm('add', null, '新增');
};

const handleUpdate = (row) => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  openForm('edit', id, '修改');
};

const handleCopy = (row) => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    ElMessage.warning('没有新增权限');
    return;
  }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  openForm('copy', id, '复制');
};

const handleView = (row) => {
  if (!modelPerm.loaded || modelPerm.canView !== 1) {
    ElMessage.warning('没有查看详情权限');
    return;
  }
  openForm('view', row?.id, '查看');
};

const handleImport = () => {
  if (!modelPerm.loaded || modelPerm.canImport !== 1) {
    ElMessage.warning('没有导入权限');
    return;
  }
  importFile.value = null;
  uploadRef.value?.clearFiles?.();
  importDialogVisible.value = true;
};

const buildExportUrl = (mode) => {
  const params = new URLSearchParams();
  if (mode === 'selected') {
    params.set('ids', ids.value.join(','));
  }
  Object.entries(queryParams.value).forEach(([key, val]) => {
    if (['pageNum', 'pageSize'].includes(key)) return;
    if (val !== undefined && val !== null && val !== '') {
      params.set(key, val);
    }
  });
  const qs = params.toString();
  const path = \`/lowCode/data/\${tableName.value}/export\${qs ? \`?\${qs}\` : ''}\`;
  return typeof window.__HC_API_URL__ === 'function'
    ? window.__HC_API_URL__(path)
    : (import.meta.env.VITE_APP_BASE_API || '') + path;
};

const handleExport = (mode) => {
  if (!modelPerm.loaded || modelPerm.canExport !== 1) {
    ElMessage.warning('没有导出权限');
    return;
  }
  if (mode === 'selected') {
    if (ids.value.length === 0) {
      ElMessage.warning('请先勾选要导出的数据');
      return;
    }
  }
  window.open(buildExportUrl(mode), '_blank');
};

const downloadTemplate = () => {
  const path = \`/lowCode/data/\${tableName.value}/importTemplate\`;
  const url = typeof window.__HC_API_URL__ === 'function'
    ? window.__HC_API_URL__(path)
    : (import.meta.env.VITE_APP_BASE_API || '') + path;
  window.open(url, '_blank');
};

const handleImportFileChange = (file) => {
  importFile.value = file.raw;
};

const handleImportSubmit = async () => {
  if (!importFile.value) {
    ElMessage.warning('请选择文件');
    return;
  }
  importLoading.value = true;
  try {
    const formData = new FormData();
    formData.append('file', importFile.value);
    const res = await request({
      url: \`/lowCode/data/\${tableName.value}/import\`,
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    if (res.code === 200) {
      ElMessage.success('导入成功');
      importDialogVisible.value = false;
      getList();
    } else {
      ElMessage.error(res.msg || '导入失败');
    }
  } catch (e) {
    ElMessage.error('导入失败');
  } finally {
    importLoading.value = false;
  }
};

const handleBatchSubmit = async () => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  if (!batchForm.field || batchForm.value === '' || batchForm.value === undefined) {
    ElMessage.warning('请选择字段和值');
    return;
  }
  let targetIds = [];
  if (batchForm.scope === 'selected') {
    targetIds = [...ids.value];
    if (targetIds.length === 0) {
      ElMessage.warning('请选择数据');
      return;
    }
  } else {
    targetIds = dataList.value.map(item => item.id);
    if (targetIds.length === 0) {
      ElMessage.warning('当前列表无数据');
      return;
    }
  }
  batchSubmitting.value = true;
  try {
    const payload = targetIds.map(id => ({ id, [batchForm.field]: batchForm.value }));
    const res = await request({
      url: \`/lowCode/data/\${tableName.value}/batch\`,
      method: 'put',
      data: payload
    });
    if (res.code === 200) {
      ElMessage.success('批量更新成功');
      showBatchDialog.value = false;
      getList();
    } else {
      ElMessage.error(res.msg || '批量更新失败');
    }
  } finally {
    batchSubmitting.value = false;
  }
};

${flowSubmitLogic}

${moreActionsScript}

const handleDelete = (row) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    ElMessage.warning('没有删除权限');
    return;
  }
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: \`/lowCode/data/\${tableName.value}/\${delIds}\`, method: 'delete' });
  }).then(() => {
    getList();
    ElMessage.success('删除成功');
  }).catch(() => {});
};
</script>`;
}

function genStyle(treeCol) {
  return `<style scoped>
.tree-column {
  border-right: 1px solid #ebeef5;
  transition: width 0.3s;
}
.head-container {
  margin-bottom: 20px;
}
.toggle-tree {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 14px;
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border-radius: 15px;
  border: 1px solid #409eff;
  z-index: 100;
  box-shadow: 0 0 4px rgba(0,0,0,0.1);
  color: #409eff;
  opacity: 0.6;
  transition: all 0.3s;
}
.toggle-tree:hover {
  opacity: 1;
  width: 18px;
  background: #f0f7ff;
}
.query-form {
  display: flex;
  flex-wrap: nowrap;
  gap: 12px;
  margin-bottom: 10px;
  background: #fff;
  padding: 8px 0 0;
  border-radius: 4px;
  overflow: hidden;
}
.query-form :deep(.el-form-item) {
  flex: 0 0 ${INLINE_QUERY_CONTROL_WIDTH};
  margin-right: 0;
  margin-bottom: 8px;
}
.operation-toolbar {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 10px;
  overflow-x: auto;
}
.operation-toolbar :deep(.el-button + .el-button) {
  margin-left: 0;
}
.operation-toolbar :deep(.right-toolbar) {
  margin-left: auto;
  flex-shrink: 0;
}
.app-container :deep(.el-table .list-title-col .cell) {
  text-align: left;
  justify-content: flex-start;
  padding-left: 10px;
}
.form-dialog {
  display: flex;
  flex-direction: column;
  height: 90vh;
}
.form-dialog :deep(.el-dialog__header) {
  margin: 0 !important;
  padding: 15px 20px;
  border-bottom: 1px solid #f2f2f2;
  cursor: move;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  flex: 1;
  overflow: auto;
}
.form-dialog :deep(.app-container) {
  padding: 0 !important;
}
.form-dialog :deep(.el-card) {
  border: none;
}
.preview-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  overflow: hidden;
}
.preview-dialog :deep(.el-dialog__header) {
  margin: 0;
  padding: 15px 20px;
  border-bottom: 1px solid #f2f2f2;
}
${treeCol ? `.app-container {
  background-color: #f3f3f3;
}
.list-main-column {
  background-color: white;
  min-height: calc(100vh - 134px);
}` : ''}
${treeCol ? buildTreeNodeCardsStyle() : ''}
</style>`;
}

/**
 * 按已解析的 tree/query/list 列集合生成完整列表页 SFC（供 pc-list-agent 等复用）。
 */
export function buildListSfcFromParts(table, columns, { treeCol = null, queryCols = [], listCols = [] } = {}) {
  // 参数验证
  if (!Array.isArray(columns)) {
    console.error('[buildListSfcFromParts] columns 不是数组:', columns);
    columns = [];
  }
  if (!Array.isArray(queryCols)) queryCols = [];
  if (!Array.isArray(listCols)) listCols = [];
  listCols = listCols
    .filter((column) => !EXCLUDED_LIST_COMPONENTS.includes(column.componentType))
    .slice(0, MAX_LIST_COLUMNS);
  
  const isFlow = table.isWorkflowEnabled === '1';
  const usedNames = new Set([
    ...(treeCol ? [treeCol.columnName] : []),
    ...queryCols.map((c) => c.columnName),
    ...listCols.map((c) => c.columnName)
  ]);
  const remoteCols = columns.filter(
    (c) => usedNames.has(c.columnName) && REMOTE_DATA_COMPONENTS.includes(c.componentType)
  );
  const batchCols = columns.filter(
    (c) => c.columnCategory === 'business' && REMOTE_DATA_COMPONENTS.includes(c.componentType)
  );
  const uniqueRemoteCols = Array.from(new Map([...remoteCols, ...batchCols].map((c) => [c.columnName, c])).values());

  return [
    genTemplate(table, columns, treeCol, queryCols, isFlow, listCols, batchCols),
    genScript(table, treeCol, queryCols, isFlow, uniqueRemoteCols, batchCols),
    genStyle(treeCol)
  ].join('\n\n');
}

export function buildListSfcTemplate(table, columns) {
  // 参数验证
  if (!Array.isArray(columns)) {
    console.error('[buildListSfcTemplate] columns 不是数组:', columns);
    columns = [];
  }
  
  // 检测是否使用非表格展示形式
  const displayType = table.listDisplayType || 'table';
  const DISPLAY_MODES = ['image-text', 'text-only', 'gallery', 'card', 'collapse', 'timeline', 'calendar', 'gantt'];
  if (DISPLAY_MODES.includes(displayType)) {
    console.log('[buildListSfcTemplate] 使用 buildListDisplaySfc 生成, displayType:', displayType);
    return buildListDisplaySfc(table, columns, displayType);
  }
  
  console.log('[buildListSfcTemplate] 使用传统表格模式生成');
  const treeCol = findLeftTreeColumn(columns);
  // is_query 字段一律生成查询条件；左树字段（如单选框栏目）同时保留在查询区
  const queryCols = columns.filter((c) => c.isQuery == 1);
  const listCols = columns.filter((c) => c.isList == 1);
  return buildListSfcFromParts(table, columns, { treeCol, queryCols, listCols });
}

// ============== 子表精简列表（无左树/查询区/高级查询/导入导出/批量操作/复制/工作流） ==============

function buildSubColumnsHtml(table, listCols) {
  let html = '';
  for (const col of listCols) {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      html += `          <el-table-column label="${col.columnComment}" align="center">
            <template #default="scope">
              <span>{{ getLabel(${col.columnName}Options, scope.row.${col.columnName}) }}</span>
            </template>
          </el-table-column>\n`;
    } else if (col.componentType === 'city-select') {
      html += `          <el-table-column label="${col.columnComment}" align="center" width="180">
            <template #default="scope">
              <city-select v-model="scope.row.${col.columnName}" :disabled="true" />
            </template>
          </el-table-column>\n`;
    } else if (col.componentType === 'image-upload') {
      html += `          <el-table-column label="${col.columnComment}" align="center" width="120">
            <template #default="scope">
              <image-upload v-model="scope.row.${col.columnName}" :disabled="true" />
            </template>
          </el-table-column>\n`;
    } else if (col.componentType === 'upload') {
      html += `          <el-table-column label="${col.columnComment}" align="center" width="150">
            <template #default="scope">
              <div v-if="scope.row.${col.columnName}">
                <template v-if="Array.isArray(scope.row.${col.columnName})">
                  <div v-for="(file, idx) in scope.row.${col.columnName}" :key="idx" style="margin-bottom: 5px;">
                    <template v-if="file.url && (file.url.includes('type=image') || /\\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                      <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                    </template>
                    <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
                  </div>
                </template>
                <span v-else>{{ scope.row.${col.columnName} }}</span>
              </div>
            </template>
          </el-table-column>\n`;
    } else if (col.componentType === 'input-relate') {
      const dType = col.relateType || 'select';
      html += `          <el-table-column label="${col.columnComment}" align="center" min-width="150">
            <template #default="scope">
              <RelatedField v-model="scope.row.${col.columnName}" table-name="${table.tableName}" column-name="${col.columnName}" dialog-type="${dType}" show-type="title" :disabled="true" />
            </template>
          </el-table-column>\n`;
    } else {
      html += `          <el-table-column label="${col.columnComment}" align="center" prop="${col.columnName}" :show-overflow-tooltip="true" />\n`;
    }
  }
  return html;
}

function genSubTemplate(table, listCols, hasUpload) {
  const columnsHtml = buildSubColumnsHtml(table, listCols);
  const previewDialogHtml = hasUpload ? `
    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container" style="height: 85vh">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>` : '';

  return `<template>
  <div class="app-container" style="padding:20px">
    <el-row :gutter="10" class="mb8">
      <el-col v-if="modelPerm.canAdd === 1" :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
      </el-col>
      <el-col v-if="modelPerm.canDelete === 1" :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table ref="rowSelectionTableRef" v-loading="loading" :data="dataList" @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
      <el-table-column type="selection" width="55" align="center" />
${columnsHtml}          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="160">
            <template #default="scope">
              <el-button v-if="modelPerm.canEdit === 1" link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-if="modelPerm.canDelete === 1" link type="danger" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog v-model="formOpen" :title="formMode === 'add' ? '新增' : '修改'" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleDialogClose">
       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
    </el-dialog>
${previewDialogHtml}
  </div>
</template>`;
}

function genSubScript(table, uniqueRemoteCols, hasUpload) {
  const hasRemote = uniqueRemoteCols.length > 0;
  const optionsInit = uniqueRemoteCols.map(c => `const ${c.columnName}Options = ref([]);`).join('\n');
  const optionsLoad = uniqueRemoteCols.map(c => {
    if (isTextOptionType(c)) {
      return buildTextOptionsAssign(c);
    }
    return `  metadataStore.getCategoryTree('${table.tableName}_${c.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${c.componentType}')) {
      ${c.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${c.columnName}Options.value = data || [];
    }
  });`;
  }).join('\n');

  const metadataImport = hasRemote ? `import useMetadataStore from '@/store/modules/metadata';\n` : '';
  const metadataStoreInit = hasRemote ? `const metadataStore = useMetadataStore();\n\n` : '';
  const loadOptionsFn = hasRemote ? `
const loadOptions = async () => {
${optionsLoad}
};
` : '';
  const onMountedBody = hasRemote ? `  loadOptions();` : '';

  const getLabelFn = hasRemote ? `
const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};
` : '';

  const previewState = hasUpload ? `
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");
` : '';

  const filePreviewFn = hasUpload ? `
const handleFilePreview = (file) => {
  let url = file.url || '';
  if (url && url.startsWith('/lowCode/file/preview') && !url.includes(import.meta.env.VITE_APP_BASE_API)) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  const name = file.name || '';
  const ext = name.split('.').pop().toLowerCase();
  let type = 'file';
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = 'image';
  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = 'video';
  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = 'doc';
  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = 'zip';
  if (url.includes('/lowCode/preview/viewer')) {
    if (!url.includes('type=')) url += (url.includes('?') ? '&' : '?') + 'type=' + type;
    if (!url.includes('appId=') && appId.value) url += (url.includes('?') ? '&' : '?') + 'appId=' + appId.value;
  }
  previewTitle.value = name;
  previewSrc.value = url;
  previewOpen.value = true;
};
` : '';

  return `<script setup>
import { ref, reactive, toRefs, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import { publishFormRecord, publishListSelection } from '@/utils/octopHostContext';
${metadataImport}
${metadataStoreInit}const rowSelectionTableRef = ref();
const handleTableRowClick = (row, column, event) => {
  if (event && event.target && event.target.closest && event.target.closest('button,a,input,textarea,select,.el-checkbox,.el-switch,.el-button,.el-link,.el-dropdown,.el-select,.el-table__expand-icon,.drag-handle')) {
    return;
  }
  if (rowSelectionTableRef.value) rowSelectionTableRef.value.toggleRowSelection(row);
};
const loading = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dataList = ref([]);

// 表单对话框状态
const formOpen = ref(false);
const formId = ref(null);
const formMode = ref('add');
${previewState}
const modelId = ref('${table.id}');
const tableName = ref('${table.tableName}');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限接口返回后再显示对应按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      Object.keys(modelPerm).forEach((key) => {
        if (key === 'loaded') return;
        if (res.data[key] !== undefined && res.data[key] !== null) {
          modelPerm[key] = Number(res.data[key]) === 1 ? 1 : 0;
        }
      });
      if (res.data.canList == null) {
        modelPerm.canList = Number(res.data.canView) === 1 ? 1 : 0;
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10
  }
});
const { queryParams } = toRefs(data);

${optionsInit}

onMounted(async () => {
${onMountedBody}
  await loadModelPermission();
  getList();
});
${loadOptionsFn}
const getList = () => {
  loading.value = true;
  request({
    url: \`/lowCode/data/\${tableName.value}/list\`,
    method: 'get',
    params: queryParams.value
  }).then(res => {
    dataList.value = res.rows;
    total.value = res.total;
    loading.value = false;
  });
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
  ids.value = selection.map(item => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
  publishListSelection(selection, { pageName: tableName.value });
};

const openForm = (mode, id) => {
  formMode.value = mode;
  formId.value = id;
  formOpen.value = true;
  if (mode !== 'add' && id != null && id !== '') {
    publishFormRecord(id, { pageName: tableName.value, source: 'form' });
  }
};

const handleFormSuccess = () => {
  formOpen.value = false;
  getList();
};

const handleDialogClose = () => {
  getList();
};

const handleSwitchMode = (mode, id) => {
  formMode.value = mode;
  if (id) formId.value = id;
};

const getFormPath = () => {
  const path = \`/dynamic/\${tableName.value}/form\`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) return \`/app/\${appId}\${path}\`;
  return path;
};
${getLabelFn}${filePreviewFn}
const handleAdd = () => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    ElMessage.warning('没有新增权限');
    return;
  }
  openForm('add', null);
};

const handleUpdate = (row) => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  openForm('edit', id);
};

const handleDelete = (row) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    ElMessage.warning('没有删除权限');
    return;
  }
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: \`/lowCode/data/\${tableName.value}/\${delIds}\`, method: 'delete' });
  }).then(() => {
    getList();
    ElMessage.success('删除成功');
  }).catch(() => {});
};
</script>`;
}

/**
 * 子表判定：存在指向父表的外键列（relate 为父表物理表名，如 lc_jhsx.gzjh_id → lc_gzjh）。
 * 下拉/树选项的 categoryType（形如 `{tableName}_{columnName}`）不算子表外键。
 */
export function isSubTableModel(columns, tableName) {
  if (!Array.isArray(columns) || !tableName) return false;
  const tablePrefix = tableName + '_';
  console.log('[isSubTableModel] 判断表:', tableName, '字段数:', columns?.length);
  const result = columns.some((c) => {
    if (c.isTree == 1) {
      console.log('[isSubTableModel] 字段[' + c.columnName + '] isTree==1, 跳过');
      return false;
    }
    const relate = c.relate ? String(c.relate).trim() : '';
    if (!relate) {
      console.log('[isSubTableModel] 字段[' + c.columnName + '] 无relate, 跳过');
      return false;
    }
    if (relate.startsWith('sys_')) {
      console.log('[isSubTableModel] 字段[' + c.columnName + '] relate[' + relate + '] 为系统表, 跳过');
      return false;
    }
    if (relate === tableName) {
      console.log('[isSubTableModel] 字段[' + c.columnName + '] relate[' + relate + '] 等于自身, 跳过');
      return false;
    }
    if (relate.startsWith(tablePrefix)) {
      console.log('[isSubTableModel] 字段[' + c.columnName + '] relate[' + relate + '] 为分类树, 跳过');
      return false;
    }
    const colName = c.columnName ? String(c.columnName) : '';
    const isForeignKey = colName.endsWith('_id');
    if (isForeignKey) {
      console.log('[isSubTableModel] *** 命中子表! 字段[' + c.columnName + '] relate[' + relate + '] endsWith_id=true componentType=' + c.componentType);
      return true;
    }
    console.log('[isSubTableModel] 字段[' + c.columnName + '] relate[' + relate + '] 列名不以_id结尾, 跳过（input-relate组件默认不计为外键）');
    return false;
  });
  console.log('[isSubTableModel] 最终结果:', result);
  return result;
}

export function buildSubListSfcTemplate(table, columns) {
  // 参数验证
  if (!Array.isArray(columns)) {
    console.error('[buildSubListSfcTemplate] columns 不是数组:', columns);
    columns = [];
  }
  
  // 检测是否使用非表格展示形式
  const displayType = table.listDisplayType || 'table';
  const DISPLAY_MODES = ['image-text', 'text-only', 'gallery', 'card', 'collapse', 'timeline', 'calendar', 'gantt'];
  
  if (DISPLAY_MODES.includes(displayType)) {
    console.log('[buildSubListSfcTemplate] 检测到非表格展示形式:', displayType, '使用 buildListDisplaySfc 生成');
    return buildListDisplaySfc(table, columns, displayType);
  }
  
  console.log('[buildSubListSfcTemplate] 使用传统子表模式生成');
  const listCols = columns.filter(c => c.isList === 1);
  const remoteCols = listCols.filter(c => REMOTE_DATA_COMPONENTS.includes(c.componentType));
  const uniqueRemoteCols = Array.from(new Map(remoteCols.map(c => [c.columnName, c])).values());
  const hasUpload = listCols.some(c => c.componentType === 'upload');

  return [
    genSubTemplate(table, listCols, hasUpload),
    genSubScript(table, uniqueRemoteCols, hasUpload),
    genStyle()
  ].join('\n\n');
}
