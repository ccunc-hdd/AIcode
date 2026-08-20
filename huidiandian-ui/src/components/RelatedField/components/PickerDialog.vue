<template>
  <div class="picker-container" :class="{ 'has-sidebar': ['multiple', 'select', 'multi_module', 'part_fill'].includes(currentDialogType) }">
    <div class="picker-main">
      <div class="search-panel-complex" v-if="searchColumns.length > 0 || canAdd">
        <div class="dynamic-search-form">
          <div
            v-for="col in visibleSearchColumns"
            :key="col.columnName"
            class="custom-form-item"
          >
            <div class="custom-form-content">
              <!-- 远程/级联选择 -->
              <el-cascader
                v-if="col.optionType === 'remote' || col.htmlType === 'cascader'"
                v-model="queryParams[col.columnName]"
                :options="col.parsedOptions || []"
                :props="{ checkStrictly: true, value: 'id', label: 'label' }"
                clearable
                class="search-component"
                :placeholder="`请选择${col.columnComment}`"
              />
              <!-- 下拉/字典选择 -->
              <el-select
                v-else-if="col.htmlType === 'select' || col.htmlType === 'radio' || col.optionType === 'static' || col.optionType === 'dict'"
                v-model="queryParams[col.columnName]"
                clearable
                class="search-component"
                :placeholder="`请选择${col.columnComment}`"
              >
                <el-option
                  v-for="dict in col.parsedOptions || []"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
              <!-- 日期范围 -->
              <el-date-picker
                v-else-if="col.htmlType === 'datetime' || col.htmlType === 'date' || (col.columnType && (col.columnType.includes('date') || col.columnType.includes('time')))"
                v-model="queryParams[`${col.columnName}Range`]"
                type="daterange"
                value-format="YYYY-MM-DD"
                range-separator="-"
                start-placeholder="开始"
                end-placeholder="结束"
                class="search-component"
              />
              <!-- 普通文本 -->
              <el-input
                v-else
                v-model="queryParams[col.columnName]"
                :placeholder="`请输入${col.columnComment}`"
                clearable
                class="search-component"
                @keyup.enter="handleQuery"
              />
            </div>
          </div>

          <div class="custom-form-item actions">
            <template v-if="searchColumns.length > 0">
              <el-button type="primary" @click="handleQuery"><el-icon><Search /></el-icon> 搜索</el-button>
              <el-button @click="resetQuery"><el-icon><Refresh /></el-icon> 重置</el-button>
              <el-button v-if="hasAdvancedQuery" :icon="Operation" @click="toggleAdvancedQuery">
                {{ showAdvancedQuery ? '收起' : '高级查询' }}
              </el-button>
            </template>
            <el-button v-if="canAdd" type="primary" plain :icon="Plus" @click="openAddDialog">添加</el-button>
          </div>
        </div>
      </div>

      <el-table
        ref="tableRef"
        :data="dataList"
        row-key="id"
        highlight-current-row
        class="picker-table"
        @selection-change="handleSelectionChange"
        @row-click="handleRowClick"
        v-loading="loading"
      >
        <el-table-column v-if="['multiple', 'select', 'multi_module', 'part_fill'].includes(currentDialogType)" type="selection" width="55" :reserve-selection="true" />
        <el-table-column 
          v-for="(col, index) in listColumns" 
          :key="col.columnName" 
          :label="col.columnComment" 
          :prop="col.columnName" 
          min-width="120"
          align="center"
        >
          <template #default="scope">
            <div :class="{ 'first-col-link': index === 0 }" @click.stop="index === 0 ? $emit('detail', scope.row) : null">
              <!-- 远程数据字典 -->
              <template v-if="remoteDataComponents.includes(col.htmlType)">
                <el-button v-if="index === 0" link type="primary">{{ getDictLabel(dictOptions, col, scope.row[col.columnName]) }}</el-button>
                <span v-else>{{ getDictLabel(dictOptions, col, scope.row[col.columnName]) }}</span>
              </template>
              <!-- 图片上传 -->
              <template v-else-if="col.htmlType === 'image-upload'">
                <image-upload v-model="scope.row[col.columnName]" :disabled="true" />
              </template>
              <!-- 文件上传 -->
              <template v-else-if="col.htmlType === 'upload'">
                <div v-if="scope.row[col.columnName]">
                    <template v-if="Array.isArray(scope.row[col.columnName])">
                      <div v-for="(file, idx) in scope.row[col.columnName]" :key="idx" style="margin-bottom: 5px;">
                          <template v-if="file.url && (file.url.includes('type=image') || /\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                            <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                          </template>
                          <el-button v-else link type="primary" @click.stop="$emit('file-preview', file)">{{ file.name }}</el-button>
                      </div>
                    </template>
                    <span v-else>{{ scope.row[col.columnName] }}</span>
                </div>
              </template>
              <!-- 城市选择 -->
              <template v-else-if="col.htmlType === 'city-select'">
                <city-select v-model="scope.row[col.columnName]" :disabled="true" />
              </template>
              <!-- 日期时间 -->
              <span v-else-if="col.htmlType === 'datetime'">{{ parseTime(scope.row[col.columnName]) || '-' }}</span>
              <!-- 普通文本 -->
              <template v-else-if="col.htmlType === 'input' || !col.htmlType">
                <el-button v-if="index === 0" link type="primary">{{ scope.row[col.columnName] ?? '-' }}</el-button>
                <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
              </template>
              <template v-else>
                <el-button v-if="index === 0" link type="primary">{{ scope.row[col.columnName] ?? '-' }}</el-button>
                <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
              </template>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleQuery"
          @current-change="handleQuery"
        />
      </div>
    </div>

    <!-- 右侧已选面板 -->
    <div class="picker-sidebar" v-if="['multiple', 'select', 'multi_module', 'part_fill'].includes(currentDialogType)">
       <div class="sidebar-header">
          已选择 ({{ selectedRows.length }})
          <el-button link type="danger" size="small" @click="clearAllSelections">清空所有</el-button>
       </div>
       <div class="selected-list-wrapper hdd-scrollbar">
          <transition-group name="list-fade">
            <div v-for="row in selectedRowsWithNames" :key="row.id" class="selected-row-item">
               <span class="row-text" :title="row.name">{{ row.name }}</span>
               <el-icon class="remove-icon" @click.stop="toggleRowSelection(row)"><Close /></el-icon>
            </div>
          </transition-group>
          <div v-if="selectedRows.length === 0" class="empty-sidebar">
            暂未选择数据
          </div>
       </div>
    </div>
  </div>

  <!-- 关联模块添加页 -->
  <el-dialog
    v-model="addDialogVisible"
    title="添加"
    width="80%"
    append-to-body
    destroy-on-close
    class="picker-add-dialog"
    :show-close="true"
  >
    <DynamicRenderer
      v-if="addDialogVisible && relateFormPath"
      :path="relateFormPath"
      mode="add"
      :id="null"
      @success="handleAddSuccess"
    />
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed, onMounted } from 'vue';
import { Search, Refresh, Close, Plus, Operation } from '@element-plus/icons-vue';
import { listRelateData } from "@/api/lowCode/data";
import { getCurrentUserPermission } from "@/api/lowCode/modelRole";
import { parseTime } from "@/utils/huidiandian";
import DynamicRenderer from "@/components/lowCode/DynamicRenderer.vue";
import { getRowName } from '../utils/index';
import { getDictLabel } from '../utils/dict';

const props = defineProps({
  columnConfig: Object,
  searchColumns: Array,
  listColumns: Array,
  currentDialogType: String,
  extraConfig: Object,
  dictOptions: {
    type: Object,
    default: () => ({})
  },
  remoteDataComponents: {
    type: Array,
    default: () => []
  },
  modelValue: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['update:modelValue', 'row-click', 'select-row', 'detail', 'file-preview']);

const loading = ref(false);
const tableRef = ref(null);
const total = ref(0);
const dataList = ref([]);
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  ...(props.extraConfig?.queryParams || {})
});

const showAdvancedQuery = ref(false);
const canAdd = ref(false);
const addDialogVisible = ref(false);

const hasAdvancedQuery = computed(() => (props.searchColumns || []).length > 1);
const visibleSearchColumns = computed(() => {
  const cols = props.searchColumns || [];
  if (!cols.length) return [];
  if (showAdvancedQuery.value) return cols;
  return cols.slice(0, 1);
});

const relateFormPath = computed(() => {
  const table = props.columnConfig?.relate;
  if (!table) return '';
  const appId = sessionStorage.getItem('App-Id');
  const path = `/dynamic/${table}/form`;
  return appId ? `/app/${appId}${path}` : path;
});

// v-model computed for two-way binding with parent (selectedRows)
const selectedRows = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});

const selectedRowsWithNames = computed(() => {
  return selectedRows.value.map(row => {
    return {
      ...row,
      name: getRowName(row, props.columnConfig)
    };
  });
});

function toggleAdvancedQuery() {
  showAdvancedQuery.value = !showAdvancedQuery.value;
}

async function loadRelatePermission() {
  const modelId = props.columnConfig?.relateTableId;
  if (!modelId) {
    canAdd.value = false;
    return;
  }
  try {
    const res = await getCurrentUserPermission(modelId);
    if (res.code === 200 && res.data) {
      canAdd.value = Number(res.data.canAdd) === 1;
    } else {
      canAdd.value = false;
    }
  } catch (e) {
    canAdd.value = false;
  }
}

function openAddDialog() {
  if (!canAdd.value || !relateFormPath.value) return;
  addDialogVisible.value = true;
}

function handleAddSuccess() {
  addDialogVisible.value = false;
  queryParams.value.pageNum = 1;
  handleQuery();
}

/** 列表查询逻辑 */
async function handleQuery() {
  if (!props.columnConfig?.relate) return;
  
  loading.value = true;
  try {
    const query = { ...queryParams.value };
    if (props.columnConfig?.relateSearch) {
      query.relate_search = props.columnConfig.relateSearch;
    }
    
    if (props.searchColumns) {
      props.searchColumns.forEach(col => {
          const key = col.columnName;
          const range = query[`${key}Range`];
          if (range && Array.isArray(range)) {
              query[`begin${key.charAt(0).toUpperCase() + key.slice(1)}`] = range[0];
              query[`end${key.charAt(0).toUpperCase() + key.slice(1)}`] = range[1];
              delete query[`${key}Range`];
          }
      });
    }

    const res = await listRelateData(props.columnConfig.relate, query);
    if (res.code === 200) {
        dataList.value = res.rows || [];
        total.value = res.total || 0;
    }
  } catch (e) {
    // console.error('Fetch related data failed', e);
  } finally {
    loading.value = false;
  }
}

function resetQuery() {
    queryParams.value = {
        pageNum: 1,
        pageSize: 10,
        ...(props.extraConfig?.queryParams || {})
    };
    showAdvancedQuery.value = false;
    handleQuery();
}

function handleSelectionChange(selection) {
  selectedRows.value = selection;
}

function handleRowClick(row) {
  if (['multiple', 'select', 'multi_module', 'part_fill'].includes(props.currentDialogType)) {
    if (tableRef.value) {
      tableRef.value.toggleRowSelection(row);
    }
  } else if (props.currentDialogType === 'select') {
    emit('select-row', row);
  }
  emit('row-click', row);
}

function toggleRowSelection(row) {
  const targetId = row.id || row.index; // 兜底使用 index
  // 1. 同步内存中的选中状态（解决跨页删除失效问题）
  selectedRows.value = selectedRows.value.filter(item => (item.id || item.index) !== targetId);
  
  // 2. 同步表格组件的视觉选中状态
  if (tableRef.value) {
    // 优先从当前页找到对应的行对象，以确保引用一致
    const tableRow = dataList.value.find(item => (item.id || item.index) === targetId);
    if (tableRow) {
      tableRef.value.toggleRowSelection(tableRow, false);
    } else {
      // 即使不在当前页，也尝试通过相同 ID 的对象进行取消勾选（el-table row-key 支持）
      tableRef.value.toggleRowSelection(row, false);
    }
  }
}

function clearAllSelections() {
  if (tableRef.value) {
    tableRef.value.clearSelection();
  }
}

watch(() => props.columnConfig?.relateTableId, () => {
  loadRelatePermission();
}, { immediate: true });

onMounted(() => {
  loadRelatePermission();
});

// 暴露方法给父组件在打开弹窗时调用
defineExpose({
  loadData: async () => {
    await loadRelatePermission();
    await handleQuery();
    setTimeout(() => {
        if (['multiple', 'select', 'multi_module', 'part_fill'].includes(props.currentDialogType) && tableRef.value) {
           tableRef.value.clearSelection();
           selectedRows.value.forEach(row => {
              tableRef.value.toggleRowSelection(row, true);
           });
           
           if (props.currentDialogType === 'select' && selectedRows.value.length > 0) {
              const found = dataList.value.find(item => item.id === selectedRows.value[0].id);
              if (found) tableRef.value.setCurrentRow(found);
           }
        }
    }, 100);
  }
});
</script>

<style scoped>
.picker-container {
  display: flex;
  gap: 20px;
  height: 520px;
}

.picker-container.has-sidebar .picker-main {
  flex: 1;
  width: 0;
}

.picker-main {
  width: 100%;
  display: flex;
  flex-direction: column;
}

.picker-sidebar {
  width: 240px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-shadow: inset 0 2px 4px rgba(0,0,0,0.02);
}

.sidebar-header {
  padding: 12px 16px;
  background: white;
  border-bottom: 1px solid #edf2f7;
  font-size: 14px;
  font-weight: 600;
  color: #2d3748;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.selected-list-wrapper {
  flex: 1;
  padding: 12px;
  overflow-y: auto;
}

.selected-row-item {
  padding: 8px 12px;
  background: white;
  border: 1px solid #edf2f7;
  border-radius: 6px;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  transition: all 0.2s;
}

.selected-row-item:hover {
  border-color: #3182ce;
  transform: translateX(4px);
}

.selected-row-item:hover .remove-icon {
  opacity: 1;
}

.row-text {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #4a5568;
}

.remove-icon {
  margin-left: 8px;
  color: #a0aec0;
  cursor: pointer;
  opacity: 0.6;
  transition: all 0.2s;
}

.remove-icon:hover {
  color: #f56565;
  transform: scale(1.2);
}

.empty-sidebar {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #a0aec0;
  font-size: 13px;
  font-style: italic;
}

.list-fade-enter-active,
.list-fade-leave-active {
  transition: all 0.3s ease;
}
.list-fade-enter-from,
.list-fade-leave-to {
  opacity: 0;
  transform: translateX(30px);
}

.search-panel-complex {
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
  margin-bottom: 16px;
  border: 1px solid #edf2f7;
}

.search-panel-complex :deep(.el-form-item) {
  margin-bottom: 0px;
}

.dynamic-search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 15px 20px;
  align-items: flex-start;
  margin-bottom: 10px;
}

.custom-form-item {
  display: flex;
  align-items: center;
  margin-bottom: 5px;
}

.custom-form-label {
  font-size: 14px;
  color: #606266;
  width: 80px;
  text-align: right;
  padding-right: 12px;
  box-sizing: border-box;
  font-weight: normal;
}

.actions {
  padding-left: 10px;
}

.search-component {
  width: 220px;
}

.picker-table {
  border-radius: 8px;
  border: 1px solid #edf2f7;
  min-height: 120px;
}

.picker-table :deep(.el-table__inner-wrapper) {
  min-height: 120px;
}

.pagination-container {
  margin-top: 25px;
  display: flex;
  justify-content: center;
}
</style>
