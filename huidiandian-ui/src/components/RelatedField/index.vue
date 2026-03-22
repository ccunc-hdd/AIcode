<template>
  <div class="related-field-component">
    <!-- 回显与操作区 -->
    <div v-if="showType === 'title'" class="display-container-title" :class="{ 'is-empty': !hasValue }">
      <!-- 1. 默认插槽：允许完全自定义显示区域 -->
      <slot :display-list="displayList" :has-value="hasValue">
        <!-- 2. 分项插槽：自定义每个 Tag 的渲染 -->
        <div v-if="hasValue" class="value-tags">
          <transition-group name="el-zoom-in-center">
            <template v-for="item in displayList" :key="item.id">
              <slot name="item" :item="item">
                <el-tag
                  class="value-tag"
                  :closable="!isDisabled"
                  @close.stop="handleRemove(item.id)"
                >
                  {{ item.name }}
                </el-tag>
              </slot>
            </template>
          </transition-group>
        </div>

        <!-- 操作按钮：根据 dialogtype 显示不同内容 -->
        <div class="action-buttons" v-if="!isDisabled">
          <!-- select / multiple 模式显示选择按钮 -->
          <el-button 
            v-if="currentDialogType === 'select' || currentDialogType === 'multiple'" 
            type="primary" 
            link 
            class="action-link-btn"
            @click="handleOpenDialog"
          >
            <el-icon><Search /></el-icon>
            <span>{{ hasValue ? '重选' : '选择' }}{{ label }}</span>
          </el-button>

          <!-- insert 模式显示添加按钮 -->
          <el-button 
            v-if="currentDialogType === 'insert'" 
            type="success" 
            link 
            class="action-link-btn"
            @click="handleOpenDialog"
          >
            <el-icon><Plus /></el-icon>
            <span>添加{{ label }}</span>
          </el-button>

          <!-- 3. 后置插槽：用于添加额外的操作，如配置图标 -->
          <slot name="append">
            <el-tooltip content="字段拓展配置" placement="top" v-if="showConfigIcon">
              <el-button link class="config-icon-btn" @click="handleSettings">
                <el-icon><Setting /></el-icon>
              </el-button>
            </el-tooltip>
          </slot>
        </div>
      </slot>
    </div>

    <!-- 列表模式展示区 -->
    <div v-else-if="showType === 'table'" class="display-container-table">
      <div class="table-actions" v-if="!isDisabled">
        <!-- select / multiple -->
        <el-button 
          v-if="currentDialogType === 'select' || currentDialogType === 'multiple'" 
          type="primary" 
          size="small" 
          class="gradient-btn" 
          @click="handleOpenDialog"
        >
          <el-icon><Search /></el-icon> 选择{{ label }}
        </el-button>
        <!-- insert -->
        <el-button 
          v-if="currentDialogType === 'insert'" 
          type="success" 
          size="small" 
          class="gradient-btn-success" 
          @click="handleOpenDialog"
        >
          <el-icon><Plus /></el-icon> 添加{{ label }}
        </el-button>

        <div class="table-actions-right">
          <slot name="table-append"></slot>
          <el-button v-if="showConfigIcon" link @click="handleSettings">
            <el-icon><Setting /></el-icon>
          </el-button>
        </div>
      </div>
      <el-table :data="displayList" border size="small" class="mini-table" header-row-class-name="mini-table-header">
        <el-table-column label="关联内容">
          <template #default="scope">
            <slot name="table-cell" :row="scope.row">
              <span class="row-name">{{ scope.row.name }}</span>
            </slot>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center" v-if="!isDisabled">
          <template #default="scope">
            <el-button link type="danger" @click="handleRemove(scope.row.id)">移除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-box">暂无关联数据</div>
        </template>
      </el-table>
    </div>

    <!-- 弹框逻辑 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="1000px"
      append-to-body
      destroy-on-close
      class="related-field-dialog"
    >
      <div v-loading="loading" class="dialog-content-wrapper">
        <!-- 选择/多选模式：显示列表数据 -->
        <template v-if="currentDialogType === 'select' || currentDialogType === 'multiple'">
          <div class="picker-container" :class="{ 'has-sidebar': currentDialogType === 'multiple' }">
            <div class="picker-main">
              <div class="search-panel-complex" v-if="searchColumns.length > 0">
                <el-form :model="queryParams" ref="queryFormRef" :inline="true" label-width="100px">
                  <el-row :gutter="20">
                    <el-col :span="8" v-for="col in searchColumns" :key="col.columnName">
                      <el-form-item :prop="col.htmlField || col.columnName">
                        <el-cascader
                          v-if="col.optionType === 'remote' || col.htmlType === 'cascader'"
                          v-model="queryParams[col.htmlField || col.columnName]"
                          :options="col.options || []"
                          :props="{ checkStrictly: true, value: 'id', label: 'name' }"
                          clearable
                          style="width: 100%"
                          placeholder="请选择"
                        />
                        <el-date-picker
                          v-else-if="col.columnType && (col.columnType.includes('date') || col.columnType.includes('time'))"
                          v-model="queryParams[`${col.htmlField || col.columnName}Range`]"
                          type="daterange"
                          value-format="YYYY-MM-DD"
                          range-separator="-"
                          start-placeholder="开始"
                          end-placeholder="结束"
                          style="width: 100%"
                        />
                        <el-input
                          v-else
                          v-model="queryParams[col.htmlField || col.columnName]"
                          :placeholder="`请输入${col.columnComment}`"
                          clearable
                          @keyup.enter="handleQuery"
                        />
                      </el-form-item>
                    </el-col>
                    <el-col :span="6">
                      <el-form-item>
                        <el-button type="primary" @click="handleQuery">搜索</el-button>
                        <el-button @click="resetQuery">重置</el-button>
                      </el-form-item>
                    </el-col>
                  </el-row>
                </el-form>
              </div>
              
              <el-table
                ref="tableRef"
                :data="dataList"
                row-key="id"
                highlight-current-row
                class="picker-table"
                @selection-change="handleSelectionChange"
                @row-click="handleRowClick"
              >
                <el-table-column v-if="currentDialogType === 'multiple'" type="selection" width="55" :reserve-selection="true" />
                <el-table-column 
                  v-for="col in listColumns" 
                  :key="col.columnName" 
                  :label="col.columnComment" 
                  :prop="col.columnName" 
                  min-width="120"
                  show-overflow-tooltip
                >
                  <template #default="scope">
                    <span v-if="col.htmlType === 'datetime'">{{ parseTime(scope.row[col.columnName]) }}</span>
                    <span v-else>{{ scope.row[col.columnName] }}</span>
                  </template>
                </el-table-column>
                
                <el-table-column label="操作" width="100" fixed="right" align="center">
                  <template #default="scope">
                    <el-button v-if="currentDialogType === 'select'" type="primary" size="small" link @click="handleSelectRow(scope.row)">
                      选择
                    </el-button>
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
            <div class="picker-sidebar" v-if="currentDialogType === 'multiple'">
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
        </template>

        <!-- 添加模式：显示子模块添加页 -->
        <template v-else-if="currentDialogType === 'insert'">
          <div class="insert-form-container">
             <slot name="insert-form" :form="form">
               <div class="insert-placeholder">
                  <p class="mock-tip">正在调用子模块 [{{ columnConfig.columnComment }}] 的快速添加接口...</p>
               </div>
               <el-form :model="form" label-width="100px" label-position="top" class="custom-form">
                 <el-alert title="检测到该字段关联了子模块，请填写以下关键信息完成快速添加" type="info" :closable="false" style="margin-bottom: 20px" />
                 <el-row :gutter="20">
                   <el-col :span="24" v-for="col in formColumns" :key="col.columnName">
                      <el-form-item :required="col.isRequired === '1'">
                        <el-input v-model="form[col.columnName]" :placeholder="`请输入${col.columnComment}`" />
                      </el-form-item>
                   </el-col>
                 </el-row>
               </el-form>
             </slot>
          </div>
        </template>
      </div>

      <template #footer>
        <slot name="dialog-footer" :confirm="handleConfirm">
          <div class="dialog-footer">
            <el-button @click="dialogVisible = false">取消</el-button>
            <el-button 
              type="primary" 
              :class="currentDialogType === 'insert' ? 'gradient-btn-success' : 'gradient-btn'" 
              :loading="submitLoading" 
              @click="handleConfirm"
            >
              {{ currentDialogType === 'insert' ? '提交并关联' : '确 定' }}
            </el-button>
          </div>
        </slot>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RelatedField">
import { ref, computed, watch, onMounted, getCurrentInstance } from 'vue';
import { Plus, Edit, Search, Setting, Close } from '@element-plus/icons-vue';
import useMetadataStore from '@/store/modules/metadata';
import { listPage } from "@/api/lowCode/page";
import { listModelData, addModelData } from "@/api/lowCode/data";
import { parseTime } from "@/utils/huidiandian";

import { useFormItem } from 'element-plus';

const { proxy } = getCurrentInstance();
const metadataStore = useMetadataStore();

const props = defineProps({
  modelValue: {
    type: [String, Number, Array],
    default: null
  },
  tableName: {
    type: String,
    required: true
  },
  columnName: {
    type: String,
    required: true
  },
  dialogType: {
    type: String,
    default: '' // 默认为空，由配置决定。select, multiple, insert
  },
  showType: {
    type: String,
    default: 'title' // title, table
  },
  // 拓展配置出口
  extraConfig: {
    type: Object,
    default: () => ({})
  },
  // 是否显示配置图标按钮
  showConfigIcon: {
    type: Boolean,
    default: false
  },
  disabled: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits(['update:modelValue', 'change', 'settings-click']);

// 获取 elForm / elFormItem 状态（Element Plus 提供）
// 获取 elForm / elFormItem 状态（Element Plus 提供）
const { form: elForm, formItem: elFormItem } = useFormItem();

// 综合判断是否禁用
const isDisabled = computed(() => {
    return props.disabled || elForm?.disabled || elFormItem?.disabled;
});

// UI 状态
const dialogVisible = ref(false);
const loading = ref(false);
const submitLoading = ref(false);
const tableRef = ref(null);
const queryFormRef = ref(null);

// 数据状态
const columnConfig = ref({}); 
const displayList = ref([]); 
const dataList = ref([]); 
const total = ref(0);
const selectedRows = ref([]);
const form = ref({});

// 子表关联配置
const relateColumns = ref([]);
const searchColumns = ref([]);
const listColumns = ref([]);
const formColumns = ref([]);

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  ...props.extraConfig.queryParams
});

// 计算属性
const hasValue = computed(() => {
  if (props.modelValue === null || props.modelValue === undefined || props.modelValue === '') return false;
  if (Array.isArray(props.modelValue)) return props.modelValue.length > 0;
  return true;
});

const label = computed(() => columnConfig.value.columnComment || '数据');

/** 最终展示的弹窗类型 */
const currentDialogType = computed(() => {
  if (props.dialogType) return props.dialogType;
  // 优先从后端字段配置中读取
  const type = columnConfig.value.dialogType || 'select';
  // 如果配置了多选限制且类型是选择，则自动根据限制数切换 simple/multiple
  if (type === 'select' && columnConfig.value.selectLimit > 1) {
    return 'multiple';
  }
  return type;
});

const dialogTitle = computed(() => {
  const titles = {
    select: `选择${label.value}`,
    insert: `快速添加${label.value}`,
    multiple: `批量选择${label.value}`
  };
  return titles[currentDialogType.value] || '关联选择';
});

/** 处理右侧列表显示的名称逻辑 */
const selectedRowsWithNames = computed(() => {
  return selectedRows.value.map(row => {
    const mainKey = ['name', 'title', 'nickName', 'nick_name', 'label', 'userName', 'user_name', 'code'].find(k => row[k]);
    return {
      ...row,
      name: row[mainKey] || `数据#${row.id}`
    };
  });
});

// 监听值同步回显
watch(() => props.modelValue, () => {
  loadDisplayData();
}, { immediate: true });

// 监听参数变化重新加载配置
watch([() => props.tableName, () => props.columnName], () => {
  fetchColumnConfig();
});

/** 加载回显详情数据 */
async function loadDisplayData() {
  if (!hasValue.value) {
    displayList.value = [];
    return;
  }
  
  // 确保配置已加载，因为需要 relateTableId 和字段映射配置
  if (!columnConfig.value || !columnConfig.value.relateTableId) {
     await fetchColumnConfig();
  }

  // 处理 modelValue，支持 数组、逗号分隔字符串、单 ID
  let ids = [];
  if (Array.isArray(props.modelValue)) {
     ids = props.modelValue;
  } else if (typeof props.modelValue === 'string' && props.modelValue.length > 0) {
     ids = props.modelValue.split(',').filter(Boolean);
  } else if (props.modelValue !== null && props.modelValue !== undefined && props.modelValue !== '') {
     ids = [props.modelValue];
  }

  // 1. 尝试从当前已拉取或 props 自带的数据中匹配
  const idsToFetch = [];
  const newList = ids.map(id => {
    // 兼容 id 是 object 情况 (通常从 backend 返回的 records 可能是带名称的对象)
    if (id && typeof id === 'object') {
       if (id.name) return { id: id.id, name: id.name };
       id = id.id;
    }
    
    const normalizedId = id;
    const found = dataList.value.find(d => String(d.id) === String(normalizedId));
    
    if (found) {
      const mainKey = ['name', 'title', 'nickName', 'nick_name', 'label', 'userName', 'user_name', 'code', 'columnComment'].find(k => found[k]);
      return { id: normalizedId, name: found[mainKey] || `数据#${normalizedId}` };
    }
    
    // 没找到名字，标记为需要拉取
    idsToFetch.push(normalizedId);
    const displayLabel = columnConfig.value.columnComment || props.columnName;
    return { id: normalizedId, name: `${displayLabel}#${normalizedId}`, loading: true };
  });

  displayList.value = newList;

  // 2. 如果存在缺失名称的 ID，向后端发起批量查询
  if (idsToFetch.length > 0 && columnConfig.value?.relateTableId) {
     fetchDataByIds(idsToFetch);
  }
}

/** 通过 ID 列表批量拉取数据详情 */
async function fetchDataByIds(ids) {
   try {
      const res = await listModelData(columnConfig.value.relateTableId, { 
         ids: ids.join(','), 
         pageSize: ids.length,
         pageNum: 1
      });
      
      if (res.code === 200 && res.data && (res.data.items || Array.isArray(res.data))) {
         const fetchedItems = res.data.items || res.data;
         displayList.value = displayList.value.map(item => {
            const found = fetchedItems.find(fi => String(fi.id) === String(item.id));
            if (found) {
               const mainKey = ['name', 'title', 'nickName', 'nick_name', 'label', 'userName', 'user_name', 'code', 'columnComment'].find(k => found[k]);
               return { id: item.id, name: found[mainKey] || `数据#${item.id}` };
            }
            return item;
         });
      }
   } catch (error) {
      console.error('批量拉取关联字段数据失败:', error);
   }
}

/** 
 * 加载字段配置信息
 */
async function fetchColumnConfig() {
  const config = await metadataStore.getFieldConfig(props.tableName, props.columnName);
  if (config) {
    columnConfig.value = config;
    searchColumns.value = config.searchColumns || [];
    listColumns.value = config.listColumns || [];
    formColumns.value = config.formColumns || [];
  }
}

/** 打开弹窗 */
async function handleOpenDialog() {
  dialogVisible.value = true;
  if (currentDialogType.value === 'insert') {
    form.value = {};
  } else {
    // 每次打开弹窗时恢复已选中的数据到 selectedRows 并勾选 table
    if (currentDialogType.value === 'multiple' || currentDialogType.value === 'select') {
       selectedRows.value = [...displayList.value];
    }
    
    handleQuery();
    
    setTimeout(() => {
       if (currentDialogType.value === 'multiple' && tableRef.value) {
          tableRef.value.clearSelection();
          displayList.value.forEach(row => {
             tableRef.value.toggleRowSelection(row, true);
          });
       } else if (currentDialogType.value === 'select' && tableRef.value && displayList.value.length > 0) {
          tableRef.value.setCurrentRow(displayList.value[0]);
       }
    }, 100);
  }
}

/** 触发配置点击事件 */
function handleSettings() {
  emit('settings-click', { 
    tablename: props.tableName, 
    columnname: props.columnName, 
    config: columnConfig.value 
  });
}

/** 列表查询逻辑 */
async function handleQuery() {
  if (!columnConfig.value.relateTableId) return;
  
  loading.value = true;
  try {
    // 构造查询参数，处理日期范围
    const query = { ...queryParams.value };
    searchColumns.value.forEach(col => {
        const key = col.htmlField || col.columnName;
        const range = query[`${key}Range`];
        if (range && Array.isArray(range)) {
            query[`begin${key.charAt(0).toUpperCase() + key.slice(1)}`] = range[0];
            query[`end${key.charAt(0).toUpperCase() + key.slice(1)}`] = range[1];
        }
    });

    const res = await listModelData(columnConfig.value.relateTableId, query);
    if (res.code === 200) {
        dataList.value = res.data.items || [];
        total.value = res.data.total || 0;
    }
  } catch (e) {
    console.error('Fetch related data failed', e);
  } finally {
    loading.value = false;
  }
}

/** 重置查询 */
function resetQuery() {
    queryParams.value = {
        pageNum: 1,
        pageSize: 10,
        ...props.extraConfig.queryParams
    };
    handleQuery();
}

/** 提交确认 */
async function handleConfirm() {
  if (currentDialogType.value === 'multiple') {
    const ids = selectedRows.value.map(row => row.id);
    if (ids.length === 0) {
        proxy.$modal.msgWarning("请至少选择一项");
        return;
    }
    emit('update:modelValue', ids);
    emit('change', selectedRows.value);
    dialogVisible.value = false;
  } else if (currentDialogType.value === 'insert') {
    // 检查必填
    for (const col of formColumns.value) {
        if (col.isRequired === '1' && !form.value[col.columnName]) {
            proxy.$modal.msgWarning(`请输入${col.columnComment}`);
            return;
        }
    }
    
    submitLoading.value = true;
    try {
        const res = await addModelData(columnConfig.value.relateTableId, form.value);
        if (res.code === 200) {
            proxy.$modal.msgSuccess(`成功添加并关联了${label.value}`);
            const newId = res.data.id || res.data;
            emit('update:modelValue', newId);
            emit('change', res.data);
            dialogVisible.value = false;
        }
    } catch (e) {
        console.error('Insert related data failed', e);
    } finally {
        submitLoading.value = false;
    }
  } else if (currentDialogType.value === 'select') {
    if (selectedRows.value.length === 0) {
        proxy.$modal.msgWarning("请选择一项数据");
        return;
    }
    handleSelectRow(selectedRows.value[0]);
  } else {
    dialogVisible.value = false;
  }
}

function handleSelectRow(row) {
  emit('update:modelValue', row.id);
  emit('change', row);
  dialogVisible.value = false;
}

function handleRowClick(row) {
  if (currentDialogType.value === 'select') {
    handleSelectRow(row);
  } else if (tableRef.value) {
    // 处理多选或添加模式下的点击行自动勾选 (用户体验提升)
    tableRef.value.toggleRowSelection(row);
  }
}

function handleSelectionChange(selection) {
  selectedRows.value = selection;
}

function toggleRowSelection(row) {
  if (tableRef.value) {
    tableRef.value.toggleRowSelection(row);
  }
}

function clearAllSelections() {
  if (tableRef.value) {
    tableRef.value.clearSelection();
  }
}

function handleRemove(id) {
  if (Array.isArray(props.modelValue)) {
    const newVal = props.modelValue.filter(v => v !== id);
    emit('update:modelValue', newVal);
  } else {
    emit('update:modelValue', null);
  }
}

onMounted(() => {
  fetchColumnConfig();
});
</script>

<style scoped lang="scss">
.related-field-component {
  width: 100%;
}

/* 展示区 */
.display-container-title {
  min-height: 48px;
  padding: 8px 16px;
  background: white;
  border: 1px solid #e4ecfb;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.02);

  &:hover {
    border-color: #3182ce;
    box-shadow: 0 4px 12px rgba(49, 130, 206, 0.1);
  }

  &.is-empty {
    border-style: dashed;
    background: #fafbfc;
    justify-content: center;
  }
}

.value-tags {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.value-tag {
  background: linear-gradient(90deg, #f0f7ff, #e6f0ff);
  border-color: #d1e2ff;
  color: #3182ce;
  font-weight: 500;
  height: 28px;
}

.action-buttons {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.config-icon-btn {
  font-size: 18px;
  color: #909399;
  transition: color 0.2s;
  &:hover {
    color: #3182ce;
  }
}

.table-actions-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.action-link-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  font-weight: 600;
  font-size: 14px;
  
  &:hover {
    transform: scale(1.05);
  }
}

/* 列表模式 */
.display-container-table {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.04);
}

.table-actions {
  padding: 12px 16px;
  border-bottom: 1px solid #edf2f7;
  background: #f8fafc;
  display: flex;
  gap: 10px;
}

.mini-table {
  --el-table-header-bg-color: #f7fafc;
}

.row-name {
  color: #2d3748;
  font-weight: 500;
}

.empty-box {
  padding: 30px 0;
  color: #a0aec0;
  text-align: center;
}

/* 弹框 */
.dialog-content-wrapper {
  padding: 5px 0;
}

.picker-container {
  display: flex;
  gap: 20px;
  height: 520px;
  
  &.has-sidebar {
    .picker-main {
      flex: 1;
      width: 0; // 防止表格撑开溢出
    }
  }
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
  
  &:hover {
    border-color: #3182ce;
    transform: translateX(4px);
    .remove-icon {
      opacity: 1;
    }
  }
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
  &:hover {
    color: #f56565;
    transform: scale(1.2);
  }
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

  :deep(.el-form-item) {
    margin-bottom: 0px; // 修改，减少缩进占位
  }
}

.search-panel {
  margin-bottom: 20px;
  .search-input {
    :deep(.el-input-group__append) {
      background-color: #3182ce;
      color: white;
    }
  }
}

.picker-table {
  border-radius: 8px;
  border: 1px solid #edf2f7;
}

.pagination-container {
  margin-top: 25px;
  display: flex;
  justify-content: center;
}

.insert-form-container {
  padding: 10px;
}

.mock-tip {
  color: #718096;
  font-style: italic;
  text-align: center;
  padding: 40px;
}

.gradient-btn {
  background: linear-gradient(135deg, #3182ce 0%, #4299e1 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(49, 130, 206, 0.2) !important;
}

.gradient-btn-success {
  background: linear-gradient(135deg, #38a169 0%, #48bb78 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(56, 161, 105, 0.2) !important;
  color: white !important;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>


