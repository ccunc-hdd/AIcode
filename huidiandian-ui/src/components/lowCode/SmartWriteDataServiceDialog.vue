<template>
  <div>
    <el-dialog title="智能编写数据服务" v-model="visible" width="780px" append-to-body :close-on-click-modal="false"
      @open="onOpen" @close="onClose">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="服务名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入接口服务名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务编码" prop="code">
              <el-input v-model="form.code" placeholder="建议全英文，如 api_stats_task_count" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="关联模块">
          <div class="module-select-wrap">
            <div class="module-tags-box">
              <el-tag v-for="item in selectedModulesForDisplay" :key="item.id" closable type="info"
                @close="removeSelectedModule(item.id)">
                {{ item.moduleName }} ({{ item.tableName }})
              </el-tag>
              <span v-if="!selectedModulesForDisplay.length" class="module-placeholder">尚未选择模块（建议选择以提升 SQL 准确性）</span>
            </div>
            <el-button type="primary" plain @click="openModulePicker">选择模块</el-button>
          </div>
        </el-form-item>

        <el-form-item v-if="moduleColumnGroups.length" label="模块信息">
          <div v-loading="panelLoading" class="module-meta-panel">
            <el-tabs v-model="activeMetaTab" class="module-meta-tabs">
              <el-tab-pane label="字段信息" name="fields">
                <div class="module-fields-panel">
                  <div v-for="group in moduleColumnGroups" :key="`fields-${group.moduleId}`" class="module-field-group">
                    <div class="module-field-group-title">
                      {{ group.moduleName }}
                      <span class="module-field-table">({{ group.tableName }})</span>
                    </div>
                    <div class="module-field-tags">
                      <el-tag
                        v-for="col in group.columns"
                        :key="`${group.moduleId}-${col.columnName}`"
                        type="info"
                        class="field-tag"
                        :title="fieldTagTitle(group, col)"
                        @mousedown.prevent
                        @click="insertTextToRequirement(buildFieldInsertText(group, col))"
                      >
                        {{ fieldTagLabel(col) }}
                      </el-tag>
                      <span v-if="!group.columns.length" class="module-placeholder">该模块暂无字段</span>
                    </div>
                  </div>
                </div>
                <div class="field-hint">点击字段可插入「模块名(表名)的字段中文(字段英文)」到下方功能需求说明中</div>
              </el-tab-pane>

              <el-tab-pane label="路由信息" name="routes">
                <div class="module-fields-panel">
                  <div v-for="group in moduleColumnGroups" :key="`routes-${group.moduleId}`" class="module-field-group">
                    <div class="module-field-group-title">
                      {{ group.moduleName }}
                      <span class="module-field-table">({{ group.tableName }})</span>
                    </div>
                    <div class="module-field-tags">
                      <el-tag
                        v-for="route in group.routes"
                        :key="`${group.moduleId}-${route.routePath}`"
                        type="success"
                        class="field-tag"
                        :title="route.routePath"
                        @mousedown.prevent
                        @click="insertTextToRequirement(buildRouteInsertText(route))"
                      >
                        {{ route.pageName }}
                        <span class="route-path-text">({{ route.routePath }})</span>
                      </el-tag>
                      <span v-if="!group.routes.length" class="module-placeholder">该模块暂无页面路由</span>
                    </div>
                  </div>
                </div>
                <div class="field-hint">点击路由可插入「页面名(路由路径)」到下方功能需求说明中</div>
              </el-tab-pane>
            </el-tabs>
          </div>
        </el-form-item>

        <el-form-item label="功能需求说明" prop="requirementDesc">
          <el-input
            ref="requirementInputRef"
            v-model="form.requirementDesc"
            type="textarea"
            :rows="6"
            placeholder="请描述该数据服务需要实现的查询/写入逻辑，可切换上方「字段信息 / 路由信息」点击标签插入..."
          />
          <div class="field-hint">
            功能类型由 AI 根据需求说明自动识别，无需手动选择
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="handleStartWrite">开始编写</el-button>
          <el-button @click="visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="modulePicker.open" title="选择模块（可多选）" width="820px" append-to-body
      @open="onModulePickerOpen">
      <el-row :gutter="12" style="margin-bottom: 12px;">
        <el-col :span="16">
          <el-input v-model="modulePicker.keyword" clearable placeholder="输入模型名称"
            @keyup.enter="handleModulePickerQuery" />
        </el-col>
        <el-col :span="8" style="display: flex; justify-content: flex-end;">
          <el-button type="primary" @click="handleModulePickerQuery">搜索</el-button>
          <el-button @click="resetModulePickerQuery">重置</el-button>
        </el-col>
      </el-row>

      <el-table ref="moduleTableRef" v-loading="modulePicker.loading" :data="moduleOptions" row-key="id"
        height="360px" @selection-change="onModuleTableSelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column label="模型名称" prop="moduleName" />
        <el-table-column label="表名称" prop="tableName" />
      </el-table>
      <div style="margin-top: 12px; display: flex; justify-content: flex-end;">
        <el-pagination v-show="modulePicker.total > 0" :total="modulePicker.total"
          v-model:current-page="modulePicker.pageNum" v-model:page-size="modulePicker.pageSize"
          layout="total, sizes, prev, pager, next" @current-change="getModulePickerPage"
          @size-change="getModulePickerPage" />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="modulePicker.open = false">取消</el-button>
          <el-button type="primary" @click="confirmModulePicker">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, nextTick } from 'vue';
import request from '@/utils/request';
import { getToken } from '@/utils/auth';
import { addDataService, listDataService } from '@/api/lowCode/dataService';
import { listModelTable, listModelColumnWithParam } from '@/api/lowCode/model';
import { listPageSource } from '@/api/lowCode/dynamicPage';
import { normalizeAiDataServiceSql } from '@/utils/dataServiceSqlNormalizer';

const PROMPT_ID = '302723902197600256';

const props = defineProps({
  modelValue: Boolean,
  nodeId: { type: String, default: '' },
  moduleId: { type: String, default: '' },
  templateId: { type: String, default: '' },
  pageId: { type: [String, Number], default: '' }
});

const emit = defineEmits(['update:modelValue', 'success', 'progress']);
const { proxy } = getCurrentInstance();

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});

const formRef = ref(null);
const requirementInputRef = ref(null);
const submitting = ref(false);
const panelLoading = ref(false);
const activeMetaTab = ref('fields');
const form = reactive({
  name: '',
  code: '',
  requirementDesc: ''
});

const rules = {
  name: [{ required: true, message: '服务名称不能为空', trigger: 'blur' }],
  code: [{ required: true, message: '服务编码不能为空', trigger: 'blur' }],
  requirementDesc: [{ required: true, message: '请填写功能需求说明', trigger: 'blur' }]
};

const aiConfig = reactive({
  selectedModuleIds: [],
  functionType: 'select',
  queryOutput: 'list',
  pageSize: 10,
  listSize: 10
});

const moduleOptions = ref([]);
const moduleTableRef = ref(null);
const modulePicker = reactive({
  open: false,
  keyword: '',
  selectedRows: [],
  selectedIds: [],
  pageNum: 1,
  pageSize: 10,
  total: 0,
  loading: false
});
const selectedModuleCache = reactive({});
/** @type {Record<string, Array>} moduleId -> columns */
const moduleColumnsMap = reactive({});
/** @type {Record<string, Array>} moduleId -> routes */
const moduleRoutesMap = reactive({});

/** @type {AbortController|null} */
let aiAbortController = null;

const selectedModulesForDisplay = computed(() => {
  return aiConfig.selectedModuleIds.map(id => {
    return selectedModuleCache[id] || { id, tableName: `ID:${id}`, moduleName: '' };
  });
});

const moduleColumnGroups = computed(() => {
  return selectedModulesForDisplay.value.map(mod => ({
    moduleId: mod.id,
    moduleName: mod.moduleName || '',
    tableName: mod.tableName || '',
    columns: moduleColumnsMap[mod.id] || [],
    routes: moduleRoutesMap[mod.id] || []
  }));
});

function resetForm() {
  form.name = '';
  form.code = '';
  form.requirementDesc = '';
  aiConfig.selectedModuleIds = [];
  aiConfig.functionType = 'select';
  aiConfig.queryOutput = 'list';
  aiConfig.pageSize = 10;
  aiConfig.listSize = 0;
  activeMetaTab.value = 'fields';
  Object.keys(selectedModuleCache).forEach(k => delete selectedModuleCache[k]);
  Object.keys(moduleColumnsMap).forEach(k => delete moduleColumnsMap[k]);
  Object.keys(moduleRoutesMap).forEach(k => delete moduleRoutesMap[k]);
  formRef.value?.resetFields?.();
}

function onOpen() {
  resetForm();
}

function onClose() {
  if (aiAbortController) {
    aiAbortController.abort();
    aiAbortController = null;
  }
  submitting.value = false;
}

function openModulePicker() {
  modulePicker.open = true;
}

function onModulePickerOpen() {
  modulePicker.keyword = '';
  modulePicker.pageNum = 1;
  modulePicker.selectedRows = [];
  modulePicker.selectedIds = [...aiConfig.selectedModuleIds];
  getModulePickerPage();
}

function onModuleTableSelectionChange(rows) {
  modulePicker.selectedRows = rows;
  const pageIds = moduleOptions.value.map(item => item.id);
  const selectedOnPage = rows.map(item => item.id);
  const keepIds = modulePicker.selectedIds.filter(id => !pageIds.includes(id));
  modulePicker.selectedIds = [...keepIds, ...selectedOnPage];

  rows.forEach(row => {
    selectedModuleCache[row.id] = row;
  });

  pageIds.forEach(id => {
    if (!modulePicker.selectedIds.includes(id)) {
      delete selectedModuleCache[id];
    }
  });
}

function confirmModulePicker() {
  aiConfig.selectedModuleIds = [...modulePicker.selectedIds];
  modulePicker.open = false;
  loadSelectedModuleMeta();
}

function removeSelectedModule(moduleId) {
  aiConfig.selectedModuleIds = aiConfig.selectedModuleIds.filter(id => id !== moduleId);
  modulePicker.selectedIds = modulePicker.selectedIds.filter(id => id !== moduleId);
  delete selectedModuleCache[moduleId];
  delete moduleColumnsMap[moduleId];
  delete moduleRoutesMap[moduleId];
}

function pruneModuleMaps(ids) {
  Object.keys(moduleColumnsMap).forEach(id => {
    if (!ids.includes(id) && !ids.includes(Number(id))) {
      delete moduleColumnsMap[id];
    }
  });
  Object.keys(moduleRoutesMap).forEach(id => {
    if (!ids.includes(id) && !ids.includes(Number(id))) {
      delete moduleRoutesMap[id];
    }
  });
}

/** 按模块表名 + pageCode 组装动态页路由（与发布逻辑一致） */
function buildRoutePath(page, tableName) {
  const moduleName = page?.modelTableName || tableName || page?.pageCategory || 'default';
  let routePath = `/dynamic/${moduleName}/${page.pageCode}`;
  if (page.terminalType === 'mobile') {
    routePath = `/mobile${routePath}`;
  }
  return routePath;
}

function normalizePageRoutes(pages, tableName) {
  const list = Array.isArray(pages) ? pages : [];
  const seen = new Set();
  const routes = [];
  list.forEach((page) => {
    if (!page?.pageCode) return;
    const routePath = buildRoutePath(page, tableName);
    if (seen.has(routePath)) return;
    seen.add(routePath);
    const terminalLabel = page.terminalType === 'mobile' ? '移动端' : '电脑端';
    const pageName = page.pageName || page.pageCode;
    routes.push({
      pageCode: page.pageCode,
      pageName: `${pageName}·${terminalLabel}`,
      terminalType: page.terminalType || 'pc',
      routePath
    });
  });
  return routes;
}

async function loadSelectedModuleMeta() {
  const ids = [...aiConfig.selectedModuleIds];
  pruneModuleMaps(ids);
  if (!ids.length) return;

  panelLoading.value = true;
  try {
    await Promise.all(ids.map(async (moduleId) => {
      const mod = selectedModuleCache[moduleId] || {};
      const tasks = [];

      if (!moduleColumnsMap[moduleId]) {
        tasks.push(
          listModelColumnWithParam({ tableId: moduleId }).then((res) => {
            moduleColumnsMap[moduleId] = res.data?.records || res.rows || [];
          })
        );
      }

      if (!moduleRoutesMap[moduleId]) {
        tasks.push(
          listPageSource({ modelId: moduleId }).then((res) => {
            const pages = res.rows || res.data?.records || res.data || [];
            moduleRoutesMap[moduleId] = normalizePageRoutes(pages, mod.tableName);
          })
        );
      }

      await Promise.all(tasks);
    }));
  } catch (e) {
    console.error('加载模块字段/路由失败', e);
    proxy.$modal.msgError('加载模块字段或路由失败');
  } finally {
    panelLoading.value = false;
  }
}

function fieldTagLabel(col) {
  const en = (col?.columnName || '').trim();
  const zh = (col?.columnComment || '').trim();
  if (zh && en && zh !== en) {
    return `${zh} (${en})`;
  }
  return zh || en;
}

function fieldTagTitle(group, col) {
  const table = (group?.tableName || '').trim();
  const label = fieldTagLabel(col);
  return table ? `${table}.${col?.columnName || ''} · ${label}` : label;
}

/** 插入「模块名(表名)的字段中文(字段英文)」，供 AI 识别物理表/列 */
function buildFieldInsertText(group, col) {
  const mod = (group?.moduleName || '').trim();
  const table = (group?.tableName || '').trim();
  const en = (col?.columnName || '').trim();
  const zh = (col?.columnComment || '').trim();
  if (!en && !zh) return '';

  const modPart = mod && table ? `${mod}(${table})` : (mod || table);
  let fieldPart;
  if (zh && en && zh !== en) {
    fieldPart = `${zh}(${en})`;
  } else {
    fieldPart = zh || en;
  }
  return modPart ? `${modPart}的${fieldPart}` : fieldPart;
}

function buildRouteInsertText(route) {
  if (!route?.routePath) return '';
  const name = (route.pageName || route.pageCode || '').trim();
  return name ? `${name}(${route.routePath})` : route.routePath;
}

/** 将文本插入到功能需求说明光标处 */
function insertTextToRequirement(insertText) {
  if (!insertText) return;
  const inputEl = requirementInputRef.value?.$el?.querySelector('textarea')
    || requirementInputRef.value?.ref
    || requirementInputRef.value?.textarea;

  if (!inputEl || typeof inputEl.selectionStart !== 'number') {
    form.requirementDesc = (form.requirementDesc || '') + insertText;
    return;
  }

  const startPos = inputEl.selectionStart;
  const endPos = inputEl.selectionEnd;
  const text = form.requirementDesc || '';
  form.requirementDesc = text.slice(0, startPos) + insertText + text.slice(endPos);

  nextTick(() => {
    inputEl.focus();
    const newPos = startPos + insertText.length;
    inputEl.setSelectionRange(newPos, newPos);
  });
}

function handleModulePickerQuery() {
  modulePicker.pageNum = 1;
  getModulePickerPage();
}

function resetModulePickerQuery() {
  modulePicker.keyword = '';
  modulePicker.pageNum = 1;
  getModulePickerPage();
}

function getModulePickerPage() {
  modulePicker.loading = true;
  listModelTable({
    page: modulePicker.pageNum,
    size: modulePicker.pageSize,
    tableName: modulePicker.keyword || undefined,
    tableComment: modulePicker.keyword || undefined
  }).then(res => {
    moduleOptions.value = res.data?.records || res.rows || [];
    modulePicker.total = Number(res.data?.total || res.total) || 0;

    moduleOptions.value.forEach(row => {
      if (modulePicker.selectedIds.includes(row.id)) {
        selectedModuleCache[row.id] = row;
      }
    });

    nextTick(() => {
      if (!moduleTableRef.value) return;
      moduleTableRef.value.clearSelection();
      moduleOptions.value.forEach(row => {
        if (modulePicker.selectedIds.includes(row.id)) {
          moduleTableRef.value.toggleRowSelection(row, true);
        }
      });
    });
  }).finally(() => {
    modulePicker.loading = false;
  });
}

function emitProgress(payload) {
  emit('progress', payload);
}

function buildConfigRequirement() {
  const matchedTables = aiConfig.selectedModuleIds.map(id => {
    const m = selectedModuleCache[id];
    return m ? m.tableName : '';
  }).filter(Boolean);

  let configRequirement = `\n\n=======================[ 核心设计参数强约束 ]=======================\n`;
  configRequirement += `0. 用户功能需求说明（最高优先级）：\n${form.requirementDesc.trim()}\n\n`;
  configRequirement += `1. 功能类型识别（必须由你根据上方需求说明完成，不要依赖任何外部预判）：\n`;
  configRequirement += `   - 取值只能是 insert / delete / update / select / other 之一。\n`;
  configRequirement += `   - 必须把最终判定写入末尾 ai_properties.functionType。\n`;
  configRequirement += `   - 语义含糊时优先选能完整满足需求的类型；确属组合操作时用 other。\n`;
  configRequirement += `   - 【特殊场景：先查询，没有则写入 / 不存在则创建】：数据服务一次只执行一条 SQL，禁止拆成「先 SELECT 再 INSERT」两段。必须写成单条条件写入，functionType 填 insert。标准模板：\n`;
  configRequirement += `     INSERT INTO 表名 (id, 列1, 列2, ...)\n`;
  configRequirement += `     SELECT :id, 值1, 值2, ...\n`;
  configRequirement += `     FROM DUAL\n`;
  configRequirement += `     WHERE NOT EXISTS (\n`;
  configRequirement += `       SELECT 1 FROM 表名 WHERE 唯一业务条件...\n`;
  configRequirement += `     );\n`;
  configRequirement += `     注意：id 必须用 :id（雪花主键）；NOT EXISTS 内必须是 SELECT 1 FROM；关键字间保留空格/换行。\n`;
  configRequirement += `     若需求还要求「写完后返回该条记录」：本服务只负责条件写入；返回记录需另写一个 select 数据服务（或由前端写入后再查），不要在同一条 SQL 里混写两段语句。\n\n`;
  configRequirement += `2. 按你判定的类型遵守对应规则：\n`;
  configRequirement += `   【insert】编写 INSERT（含上述「不存在则写入」模板）；业务表 id 为雪花 BIGINT 主键（无 AUTO_INCREMENT），必须显式包含 id 列且值为 :id（执行引擎自动注入雪花 ID）；禁止省略 id、禁止依赖自增。\n`;
  configRequirement += `   【delete】编写 DELETE，或按模型定义做软删除 UPDATE。\n`;
  configRequirement += `   【update】编写 UPDATE 修改记录。\n`;
  configRequirement += `   【select】编写 SELECT；默认输出数据列表；若需求明确要求分页，使用 LIMIT :_offset, :_limit。\n`;
  configRequirement += `   【other】按需求编写合适的自定义 SQL（仅当无法归入以上类型时使用；「先查后写」优先用 insert + NOT EXISTS，不要滥用 other）。\n\n`;
  configRequirement += `3. 通用语法规则（所有类型都必须遵守）：\n`;
  configRequirement += `   - 参数一律使用 :paramName，禁止 ? 或 #{param}。\n`;
  configRequirement += `   - SQL 关键字之间必须保留空格或换行（禁止 NOW()FROM、DUALWHERE 这类粘连）。\n`;
  configRequirement += `   - NOT EXISTS / 存在性判断子查询必须写 SELECT 1 FROM，禁止 SELECT FROM。\n`;
  configRequirement += `   - 【与内置 list 的边界】若需求仅为单表按字段等值/不等于/大于小于/区间过滤，应优先使用平台内置 list：GET /lowCode/data/{table}/list 或 lc-list 的 default-query-params，传参约定为物理列名+后缀（col_ne=<>、col_gt=>、col_gte|col_start=>=、col_lt=<、col_lte|col_end=<=；无后缀为等值或 LIKE），不要为此编写自定义 SELECT 数据服务。自定义 SQL 仅用于多表 JOIN、聚合统计、复杂表达式等内置 list 无法表达的场景。\n\n`;
  configRequirement += `4. 属性输出格式要求（非常重要）：请在 SQL 语句的最底部，务必附带以下 XML 标签包裹的 JSON 属性配置（必须使用 SQL 注释 '-- ' 包裹每一行）：\n`;
  configRequirement += `-- <ai_properties>\n`;
  configRequirement += `-- {\n`;
  configRequirement += `--   "functionType": "在此填入你判定的 insert|delete|update|select|other",\n`;
  configRequirement += `--   "associatedTables": ${JSON.stringify(matchedTables)},\n`;
  configRequirement += `--   "queryOutput": "${aiConfig.queryOutput}",\n`;
  configRequirement += `--   "pageSize": ${aiConfig.pageSize},\n`;
  configRequirement += `--   "listSize": ${aiConfig.listSize}\n`;
  configRequirement += `-- }\n`;
  configRequirement += `-- </ai_properties>\n`;
  configRequirement += `===================================================================\n`;
  return configRequirement;
}

async function fetchPromptText() {
  const res = await request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: {
      id: PROMPT_ID,
      nodeId: props.nodeId || '',
      moduleId: props.moduleId || '',
      templateId: props.templateId || '',
      columnId: '',
      dataServiceId: '',
      selectedModelIds: aiConfig.selectedModuleIds.join(','),
      dataId: ''
    }
  });
  const basePrompt = res.content || res.data || '';
  return basePrompt + buildConfigRequirement();
}

function cleanAiSql(rawSql) {
  let sql = (rawSql || '').trim();
  const propRegex = /<ai_properties>([\s\S]*?)<\/ai_properties>/i;
  const match = sql.match(propRegex);
  if (match && match[1]) {
    try {
      const jsonStr = match[1].replace(/^\s*--\s*/gm, '').trim();
      const parsedProps = JSON.parse(jsonStr);
      if (parsedProps) {
        const validTypes = ['insert', 'delete', 'update', 'select', 'other'];
        if (validTypes.includes(parsedProps.functionType)) {
          aiConfig.functionType = parsedProps.functionType;
        }
        if (parsedProps.queryOutput) aiConfig.queryOutput = parsedProps.queryOutput;
        if (parsedProps.pageSize !== undefined) aiConfig.pageSize = Number(parsedProps.pageSize) || 10;
        if (parsedProps.listSize !== undefined) aiConfig.listSize = Number(parsedProps.listSize) || 0;
      }
    } catch (e) {
      console.error('自动解析 AI 属性失败:', e);
    }
  }
  return normalizeAiDataServiceSql(
    sql
      .replace(/--\s*<ai_properties>[\s\S]*?<\/ai_properties>/gi, '')
      .replace(/<ai_properties>[\s\S]*?<\/ai_properties>/gi, '')
      .replace(/```sql\n?/gi, '')
      .replace(/```/g, '')
      .replace(/^sql\s+/i, '')
      .trim()
  );
}

async function streamGenerateSql(promptText) {
  if (aiAbortController) {
    aiAbortController.abort();
  }
  aiAbortController = new AbortController();
  const taskId = 'smart_sql_' + Date.now();
  let aiSql = '';

  const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
    method: 'POST',
    headers: {
      Authorization: 'Bearer ' + getToken(),
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    },
    signal: aiAbortController.signal,
    body: JSON.stringify({
      content: promptText,
      taskId
    })
  });

  if (!response.ok) {
    throw new Error(`HTTP error! status: ${response.status}`);
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';

  try {
    while (true) {
      const { value, done } = await reader.read();
      if (value) {
        buffer += decoder.decode(value, { stream: true });
      }

      let lineBreakIdx;
      while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
        const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '');
        buffer = buffer.slice(lineBreakIdx + 1);

        if (!line.startsWith('data:')) continue;
        const content = line.slice(5);
        if (content === '[DONE]') {
          return cleanAiSql(aiSql);
        }
        if (content === '') continue;

        let chunkText = '';
        try {
          const jsonObj = JSON.parse(content);
          chunkText = jsonObj.content || '';
        } catch (e) {
          chunkText = content;
        }
        aiSql += chunkText;
        aiSql = aiSql.replace(/```sql\n?/gi, '').replace(/```/g, '');
        if (/^sql\s+/i.test(aiSql)) {
          aiSql = aiSql.replace(/^sql\s+/i, '');
        }
      }

      if (done) break;
    }
  } finally {
    reader.releaseLock();
  }

  return cleanAiSql(aiSql);
}

const SQL_TEST_MAX_RETRY = 3;

/** 调用数据服务测试接口校验 SQL */
async function testGeneratedSql(sql) {
  try {
    await request({
      url: '/lowcode/dataService/test',
      method: 'post',
      headers: { ignoreGlobalError: true },
      data: {
        code: form.code.trim() || 'SMART_WRITE_TEST',
        type: '2',
        customSql: sql,
        testParams: {}
      }
    });
    return { ok: true };
  } catch (e) {
    return { ok: false, error: e?.message || String(e) };
  }
}

function buildSqlFixPrompt(basePrompt, failedSql, errorMsg) {
  return `${basePrompt}

【上次 SQL 执行测试失败，请根据以下错误信息修正后重新输出完整 SQL】
错误信息：${errorMsg}
失败的 SQL：
${failedSql}

⚠️ 修正要求：
1. 仔细对照关联模块的真实表名与字段，禁止使用不存在的列或表。
2. 检查命名参数占位符是否为 :paramName 格式，禁止使用 ? 或 #{param}。
3. 先根据功能需求重新判定 functionType（insert/delete/update/select/other），再按该类型修正 SQL。
4. 若为「先查询没有则写入」：必须用单条 INSERT ... SELECT ... FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM ...)，禁止两段 SQL。
5. 若为 INSERT：必须显式包含 id 列且值为 :id（业务表雪花主键，无自增；引擎会自动注入）。
6. NOT EXISTS 子查询必须写 SELECT 1 FROM；关键字之间必须保留空格/换行。
7. 修正语法错误后，重新输出完整可执行 SQL（仍需在末尾附带 ai_properties 注释块，且 functionType 必须是你的最终判定）。
8. 只输出 SQL，不要额外解释。`;
}

/**
 * 生成 SQL → 测试 → 失败则带错误反馈让 AI 修正，最多重试 SQL_TEST_MAX_RETRY 次
 */
async function generateAndValidateSql(basePrompt) {
  let promptText = basePrompt;
  let aiSql = '';
  let lastError = '';

  for (let attempt = 0; attempt <= SQL_TEST_MAX_RETRY; attempt++) {
    const isRetry = attempt > 0;
    emitProgress({
      phase: 'sql',
      percentage: 20 + attempt * 15,
      statusText: isRetry
        ? `SQL 测试失败，正在让 AI 修正（第 ${attempt}/${SQL_TEST_MAX_RETRY} 次）...`
        : '正在呼叫 AI 编写 SQL...',
      log: {
        text: isRetry
          ? `第 ${attempt} 次修正：根据测试错误重新生成 SQL...`
          : '开始流式编写 SQL...',
        type: isRetry ? 'warning' : 'info'
      }
    });

    if (isRetry) {
      promptText = buildSqlFixPrompt(basePrompt, aiSql, lastError);
    }

    aiSql = await streamGenerateSql(promptText);
    if (!aiSql) {
      lastError = 'AI 未返回有效 SQL';
      if (attempt >= SQL_TEST_MAX_RETRY) {
        throw new Error(lastError);
      }
      continue;
    }

    emitProgress({
      phase: 'test',
      percentage: 30 + attempt * 15,
      statusText: '正在测试 SQL 是否可执行...',
      log: { text: `正在测试第 ${attempt + 1} 版 SQL...`, type: 'info' }
    });

    const testResult = await testGeneratedSql(aiSql);
    if (testResult.ok) {
      emitProgress({
        phase: 'test',
        percentage: 70,
        statusText: 'SQL 测试通过',
        log: { text: 'SQL 执行测试通过', type: 'success' }
      });
      return aiSql;
    }

    lastError = testResult.error || 'SQL 执行失败';
    emitProgress({
      phase: 'test',
      percentage: 30 + attempt * 15,
      statusText: 'SQL 测试未通过',
      log: { text: `SQL 测试失败：${lastError}`, type: 'error' }
    });

    if (attempt >= SQL_TEST_MAX_RETRY) {
      throw new Error(`SQL 测试连续失败 ${SQL_TEST_MAX_RETRY + 1} 次，最近错误：${lastError}`);
    }
  }

  throw new Error(`SQL 测试失败：${lastError}`);
}

function buildConfigJson(aiSql, promptText) {
  const selectedModules = aiConfig.selectedModuleIds.map(id => {
    return selectedModuleCache[id] || { id, tableName: `ID:${id}`, moduleName: '' };
  });
  return JSON.stringify({
    aiConfig: {
      selectedModules,
      functionType: aiConfig.functionType,
      queryOutput: aiConfig.queryOutput,
      pageSize: aiConfig.pageSize,
      listSize: aiConfig.listSize,
      promptText,
      aiSql
    }
  });
}

/** 校验服务编码是否唯一（精确匹配） */
async function ensureCodeUnique(code) {
  const res = await listDataService({ code, pageNum: 1, pageSize: 10 });
  const rows = res.rows || res.data?.records || [];
  return !rows.some(row => row.code === code);
}

async function handleStartWrite() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  if (!props.pageId) {
    proxy.$modal.msgWarning('请先保存当前页面数据，再智能编写数据服务');
    return;
  }

  const serviceName = form.name.trim();
  const serviceCode = form.code.trim();

  submitting.value = true;
  try {
    const unique = await ensureCodeUnique(serviceCode);
    if (!unique) {
      proxy.$modal.msgWarning(`服务编码「${serviceCode}」已存在，请更换后再编写`);
      submitting.value = false;
      return;
    }
  } catch (e) {
    console.error('校验服务编码唯一性失败', e);
    proxy.$modal.msgError('校验服务编码失败，请稍后重试');
    submitting.value = false;
    return;
  }

  visible.value = false;

  emitProgress({
    phase: 'start',
    percentage: 5,
    statusText: '正在准备智能编写数据服务...',
    log: { text: `服务编码校验通过（${serviceCode}），开始生成提示词...`, type: 'info' }
  });

  let promptText = '';
  try {
    promptText = await fetchPromptText();
    emitProgress({
      phase: 'prompt',
      percentage: 15,
      statusText: '提示词已就绪，开始编写并测试 SQL...',
      log: { text: '提示词生成完成', type: 'info' }
    });

    const aiSql = await generateAndValidateSql(promptText);

    emitProgress({
      phase: 'sql',
      percentage: 80,
      statusText: 'SQL 测试通过，正在写入数据服务...',
      log: { text: `准备落库（${serviceName} / ${serviceCode}）...`, type: 'success' }
    });

    await addDataService({
      name: serviceName,
      code: serviceCode,
      type: '2',
      status: '0',
      isCache: '0',
      cacheTime: 60,
      isLimit: '0',
      limitCount: 100,
      limitTime: 60,
      requirementDesc: form.requirementDesc.trim(),
      customSql: aiSql,
      configJson: buildConfigJson(aiSql, promptText),
      pageId: props.pageId
    });

    emitProgress({
      phase: 'done',
      percentage: 100,
      statusText: '智能编写完成，数据服务已入库',
      log: { text: `数据服务 [${serviceName}] 已成功写入数据库`, type: 'success' }
    });
    emit('success');
    proxy.$modal.msgSuccess('智能编写完成，数据服务已新增');
  } catch (err) {
    if (err?.name === 'AbortError') {
      emitProgress({
        phase: 'error',
        percentage: 100,
        statusText: '已取消智能编写',
        log: { text: '用户中止了 AI 请求', type: 'warning' }
      });
    } else {
      console.error('智能编写数据服务失败', err);
      emitProgress({
        phase: 'error',
        percentage: 100,
        statusText: '智能编写失败',
        log: { text: '失败：' + (err.message || err), type: 'error' }
      });
      proxy.$modal.msgError('智能编写失败：' + (err.message || '请稍后重试'));
    }
  } finally {
    submitting.value = false;
    aiAbortController = null;
  }
}
</script>

<style scoped>
.module-select-wrap {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 100%;
}

.module-tags-box {
  flex: 1;
  min-height: 32px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 6px 10px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  background: #fafafa;
}

.module-placeholder {
  color: #909399;
  font-size: 13px;
  line-height: 20px;
}

.module-meta-panel {
  width: 100%;
}

.module-meta-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}

.module-meta-tabs :deep(.el-tabs__item) {
  font-size: 13px;
  height: 32px;
  line-height: 32px;
}

.module-fields-panel {
  width: 100%;
  max-height: 220px;
  overflow-y: auto;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background: #fafbfc;
  padding: 10px 12px;
}

.module-field-group + .module-field-group {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #e4e7ed;
}

.module-field-group-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.module-field-table {
  margin-left: 6px;
  font-weight: 400;
  color: #909399;
}

.module-field-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.route-path-text {
  margin-left: 4px;
  opacity: 0.85;
  font-weight: 400;
}

.field-tag {
  cursor: pointer;
}

.field-tag:hover {
  color: #409eff;
  border-color: #b3d8ff;
  background: #ecf5ff;
}

.field-hint {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
  line-height: 1.4;
}
</style>
