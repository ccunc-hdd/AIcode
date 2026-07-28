<template>
  <div class="module-field-insert-panel">
    <div class="module-select-wrap">
      <div class="module-tags-box">
        <el-tag
          v-for="item in selectedModulesForDisplay"
          :key="item.id"
          closable
          type="info"
          @close="removeSelectedModule(item.id)"
        >
          {{ item.moduleName }} ({{ item.tableName }})
        </el-tag>
        <span v-if="!selectedModulesForDisplay.length" class="module-placeholder">
          尚未选择模块（选择后可点击字段插入到需求说明）
        </span>
      </div>
      <el-button type="primary" plain @click="openModulePicker">选择模块</el-button>
    </div>

    <div v-if="moduleColumnGroups.length" v-loading="panelLoading" class="module-meta-panel">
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
                  @click="emitFieldInsert(group, col)"
                >
                  {{ fieldTagLabel(col) }}
                </el-tag>
                <span v-if="!group.columns.length" class="module-placeholder">该模块暂无字段</span>
              </div>
            </div>
          </div>
          <div class="field-hint">
            点击字段可插入「模块名(表名)的字段中文(字段英文)」到下方需求说明中
          </div>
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
                  @click="emitRouteInsert(route)"
                >
                  {{ route.pageName }}
                  <span class="route-path-text">({{ route.routePath }})</span>
                </el-tag>
                <span v-if="!group.routes.length" class="module-placeholder">该模块暂无页面路由</span>
              </div>
            </div>
          </div>
          <div class="field-hint">
            点击路由可插入「页面名(路由路径)」到下方需求说明中
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog
      v-model="modulePicker.open"
      title="选择模块（可多选）"
      width="820px"
      append-to-body
      @open="onModulePickerOpen"
    >
      <el-row :gutter="12" style="margin-bottom: 12px;">
        <el-col :span="16">
          <el-input
            v-model="modulePicker.keyword"
            clearable
            placeholder="输入模型名称"
            @keyup.enter="handleModulePickerQuery"
          />
        </el-col>
        <el-col :span="8" style="display: flex; justify-content: flex-end;">
          <el-button type="primary" @click="handleModulePickerQuery">搜索</el-button>
          <el-button @click="resetModulePickerQuery">重置</el-button>
        </el-col>
      </el-row>

      <el-table
        ref="moduleTableRef"
        v-loading="modulePicker.loading"
        :data="moduleOptions"
        row-key="id"
        height="360px"
        @selection-change="onModuleTableSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column label="模型名称" prop="moduleName" />
        <el-table-column label="表名称" prop="tableName" />
      </el-table>
      <div style="margin-top: 12px; display: flex; justify-content: flex-end;">
        <el-pagination
          v-show="modulePicker.total > 0"
          :total="modulePicker.total"
          v-model:current-page="modulePicker.pageNum"
          v-model:page-size="modulePicker.pageSize"
          layout="total, sizes, prev, pager, next"
          @current-change="getModulePickerPage"
          @size-change="getModulePickerPage"
        />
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
import { ref, reactive, computed, nextTick, getCurrentInstance } from 'vue';
import { listModelTable, listModelColumnWithParam } from '@/api/lowCode/model';
import { listPageSource } from '@/api/lowCode/dynamicPage';

const emit = defineEmits(['insert']);
const { proxy } = getCurrentInstance();

const panelLoading = ref(false);
const activeMetaTab = ref('fields');
const moduleOptions = ref([]);
const moduleTableRef = ref(null);
const selectedModuleIds = ref([]);
const selectedModuleCache = reactive({});
/** @type {Record<string, Array>} */
const moduleColumnsMap = reactive({});
/** @type {Record<string, Array>} */
const moduleRoutesMap = reactive({});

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

const selectedModulesForDisplay = computed(() => {
  return selectedModuleIds.value.map(id => {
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

function openModulePicker() {
  modulePicker.open = true;
}

function onModulePickerOpen() {
  modulePicker.keyword = '';
  modulePicker.pageNum = 1;
  modulePicker.selectedRows = [];
  modulePicker.selectedIds = [...selectedModuleIds.value];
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
  selectedModuleIds.value = [...modulePicker.selectedIds];
  modulePicker.open = false;
  loadSelectedModuleMeta();
}

function removeSelectedModule(moduleId) {
  selectedModuleIds.value = selectedModuleIds.value.filter(id => id !== moduleId);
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
  const ids = [...selectedModuleIds.value];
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
function buildInsertText(group, col) {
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

function emitFieldInsert(group, col) {
  const insertText = buildInsertText(group, col);
  if (!insertText) return;
  emit('insert', insertText);
}

/** 插入「页面名(路由路径)」，与提示词中详情页路由列表格式一致 */
function emitRouteInsert(route) {
  if (!route?.routePath) return;
  const name = (route.pageName || route.pageCode || '').trim();
  emit('insert', name ? `${name}(${route.routePath})` : route.routePath);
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
  }).catch(e => {
    console.error('加载模块列表失败', e);
    proxy.$modal.msgError('加载模块列表失败');
  }).finally(() => {
    modulePicker.loading = false;
  });
}

function reset() {
  selectedModuleIds.value = [];
  modulePicker.selectedIds = [];
  Object.keys(selectedModuleCache).forEach(k => delete selectedModuleCache[k]);
  Object.keys(moduleColumnsMap).forEach(k => delete moduleColumnsMap[k]);
  Object.keys(moduleRoutesMap).forEach(k => delete moduleRoutesMap[k]);
}

defineExpose({ reset });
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
  margin-top: 10px;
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
  max-height: 260px;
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
