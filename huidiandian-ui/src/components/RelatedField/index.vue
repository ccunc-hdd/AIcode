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
    <div class="display-container-table">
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
        <el-table-column 
          v-for="col in listColumns" 
          :key="col.columnName" 
          :label="col.columnComment" 
          :prop="col.columnName" 
          min-width="120"
          align="center"
        >
          <template #default="scope">
             <!-- 远程数据字典 -->
             <template v-if="REMOTE_DATA_COMPONENTS.includes(col.htmlType)">
                <span>{{ getDictLabel(col, scope.row[col.columnName]) }}</span>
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
                         <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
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
             <span v-else-if="col.htmlType === 'input' || !col.htmlType">{{ scope.row[col.columnName] ?? '-' }}</span>
             <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" :width="isDisabled ? 70 : 180" align="center">
          <template #default="scope">
            <el-button link type="primary" :disabled="false" @click="handleDetail(scope.row)">查看</el-button>
            <el-button v-if="!isDisabled" link type="primary" @click="handleEdit(scope.row)">修改</el-button>
            <el-button v-if="!isDisabled" link type="danger" @click="handleRemove(scope.row.id)">移除</el-button>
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
                <div class="dynamic-search-form">
                  <div 
                    v-for="col in searchColumns" 
                    :key="col.columnName" 
                    class="custom-form-item"
                  >
                    <div class="custom-form-content">
                      <!-- 远程/级联选择 -->
                      <el-cascader
                        v-if="col.optionType === 'remote' || col.htmlType === 'cascader'"
                        v-model="queryParams[col.columnName]"
                        :options="col.parsedOptions || []"
                        :props="{ checkStrictly: true, value: 'id', label: 'name' }"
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
                    <el-button type="primary" @click="handleQuery"><el-icon><Search /></el-icon> 搜索</el-button>
                    <el-button @click="resetQuery"><el-icon><Refresh /></el-icon> 重置</el-button>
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

        <!-- 添加/编辑模式：显示子模块表单 -->
        <template v-else-if="currentDialogType === 'insert'">
          <div class="insert-form-container">
             <DynamicRenderer
               v-if="dialogVisible"
               :key="`insert_${formId || 'add'}`"
               :path="`/dynamic/${columnConfig.relate}/form`"
               :id="formId"
               :mode="formId ? 'edit' : 'relate'"
               @success="handleInsertSuccess"
               @close="dialogVisible = false"
             />
          </div>
        </template>
      </div>

      <template #footer v-if="currentDialogType !== 'insert'">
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

    <!-- 关联详情预览弹窗 -->
    <el-dialog
      v-model="detailVisible"
      width="1120px"
      append-to-body
      destroy-on-close
      :show-close="false"
      class="detail-preview-dialog"
    >
      <div class="detail-wrapper" style="min-height: 400px; padding: 0;">
        <DynamicRenderer
          v-if="detailVisible"
          :key="`detail_${detailParams.id}`"
          :path="detailParams.path"
          :id="detailParams.id"
          :mode="detailParams.mode"
          @close="detailVisible = false"
          @success="detailVisible = false"
          @switch-mode="(m, i) => { detailParams.mode = m; if (i) detailParams.id = i; }"
        />
      </div>
    </el-dialog>

    <!-- 文件预览弹窗 -->
    <el-dialog 
      v-model="previewOpen" 
      :title="previewTitle" 
      width="1220px" 
      append-to-body
      destroy-on-close
      class="preview-dialog"
    >
      <div v-if="previewOpen" class="preview-container" style="height: 75vh; overflow: hidden; background: #f8fafc;">
        <iframe :src="previewSrc" frameborder="0" style="width: 100%; height: 100%;"></iframe>
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="RelatedField">
import { ref, computed, watch, onMounted, getCurrentInstance } from 'vue';
import { Plus, Edit, Search, Setting, Close, Refresh } from '@element-plus/icons-vue';
import useMetadataStore from '@/store/modules/metadata';
import { listPage } from "@/api/lowCode/page";
import { listModelData, addModelData } from "@/api/lowCode/data";
import { parseTime } from "@/utils/huidiandian";
import { getDicts } from "@/api/system/dict/data";
import request from "@/utils/request";
import DynamicRenderer from "@/components/lowCode/DynamicRenderer.vue";

import { useFormItem } from 'element-plus';

const REMOTE_DATA_COMPONENTS = ["select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group"];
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
    default: 'select' // 默认为空，由配置决定。select, multiple, insert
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
const detailVisible = ref(false);
const detailParams = ref({});
const previewOpen = ref(false);
const previewTitle = ref('');
const previewSrc = ref('');

// 数据状态
const columnConfig = ref({}); 
const displayList = ref([]); 
const dataList = ref([]); 
const total = ref(0);
const selectedRows = ref([]);
const formId = ref(null);
const form = ref({});

// 子表关联配置
const relateColumns = ref([]);
const searchColumns = ref([]);
const listColumns = ref([]);
const formColumns = ref([]);
const dictOptions = ref({});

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
    return {
      ...row,
      name: getRowName(row)
    };
  });
});

/** 通用获取行显示名称逻辑 */
function getRowName(row) {
  if (!row) return '';
  const showKey = columnConfig.value?.showColumnName;
  if (showKey && row[showKey]) return row[showKey];
  
  const mainKey = ['name', 'title', 'nickName', 'nick_name', 'label', 'userName', 'user_name', 'code', 'columnComment'].find(k => row[k]);
  return row[mainKey] || `数据#${row.id}`;
}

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
    if (displayList.value.length > 0) {
       displayList.value = [];
    }
    return;
  }
  
  // 提取当前 modelValue 中的所有有效 ID
  let ids = [];
  if (Array.isArray(props.modelValue)) {
     ids = props.modelValue;
  } else if (typeof props.modelValue === 'string' && props.modelValue.length > 0) {
     ids = props.modelValue.split(',').filter(Boolean);
  } else if (props.modelValue !== null && props.modelValue !== undefined && props.modelValue !== '') {
     ids = [props.modelValue];
  }

  // 防抖/节流比对：如果内部 displayList 已经与外部 ids 在 ID 层面一致，则不重新拉取详情，防止回弹
  const currentIds = displayList.value.map(item => String(item.id));
  const targetIds = ids.map(id => String(id && typeof id === 'object' ? id.id : id));
  if (currentIds.length === targetIds.length && currentIds.every(id => targetIds.includes(id))) {
      return;
  }

  // 确保配置已加载，因为需要 relateTableId 和字段映射配置
  if (!columnConfig.value || !columnConfig.value.relateTableId) {
     await fetchColumnConfig();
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
      return { id: normalizedId, name: getRowName(found) };
    }
    
    // 没找到名字，标记为需要拉取
    idsToFetch.push(normalizedId);
    const displayLabel = columnConfig.value.columnComment || props.columnName;
    return { id: normalizedId, name: `${displayLabel}#${normalizedId}`, loading: true };
  });

  displayList.value = newList;

  // 2. 如果存在缺失名称的 ID，向后端发起批量查询
  if (idsToFetch.length > 0 && columnConfig.value?.relate) {
     fetchDataByIds(idsToFetch);
  }
}

/** 通过 ID 列表批量拉取数据详情 */
async function fetchDataByIds(ids) {
   try {
      const res = await listModelData(columnConfig.value.relate, { 
         ids: ids.join(','), 
         pageSize: ids.length,
         pageNum: 1
      });
      
      if (res.code === 200 && (res.rows || Array.isArray(res.rows))) {
         const fetchedItems = res.rows; 
         displayList.value = displayList.value.map(item => {
            const found = fetchedItems.find(fi => String(fi.id) === String(item.id));
            if (found) {
                // 合并详情中的所有业务字段，确保 table 模式下能正常显示动态列
                return { ...found, id: item.id, name: getRowName(found) };
            }
            return item;
         });
      }
   } catch (error) {
      console.error('批量拉取关联字段数据失败:', error);
   }
}

/** 加载字段配置信息 */
async function fetchColumnConfig() {
  try {
     const config = await metadataStore.getFieldConfig(props.tableName, props.columnName);
     if (config) {
        columnConfig.value = config;
        // 预处理列配置，解析 options 分隔字符串为数组格式
        const processCols = (cols) => (cols || []).map(c => ({
          ...c,
          parsedOptions: parseOptions(c.options)
        }));
        
        searchColumns.value = processCols(config.searchColumns);
        listColumns.value = processCols(config.listColumns);
        formColumns.value = processCols(config.formColumns);
        
        // 补全：异步并行拉取子表关联的所有字典列表，确列表标签可正确回显
        listColumns.value.forEach(async (col) => {
           // 兼容 componentType 和 htmlType
           const isRemote =  REMOTE_DATA_COMPONENTS.includes(col.htmlType); 
           if (isRemote) {
              const dictType = `${columnConfig.value.relate}_${col.columnName}`;
              const res = await request({
                 url: '/system/categoryTree/tree',
                 method: 'get',
                 params: { categoryType: dictType }
              });
              if (res && res.code === 200) {
                 dictOptions.value[col.columnName] = res.data || [];
              }
           }
        });
     } else {
        console.warn(`[RelatedField] Failed to load config for ${props.tableName}.${props.columnName}`);
        columnConfig.value = {};
     }
  } catch (e) {
     console.error('Fetch column config failed', e);
  }
}

/** 强制同步最新后端配置并刷新组件状态 */
async function refreshConfig() {
  loading.value = true;
  try {
    await fetchColumnConfig();
    // 配置更新后，如果弹窗已打开，通常需要重新拉取数据列表（因为关联关系或展示字段可能变了）
    if (dialogVisible.value) {
       handleQuery();
    }
    proxy.$modal.msgSuccess("关联配置已同步最新");
  } catch (error) {
    console.error('刷新配置失败:', error);
  } finally {
    loading.value = false;
  }
}

/** 打开弹窗 */
async function handleOpenDialog() {
  dialogVisible.value = true;
  loading.value = true;
  
  try {
    // 1. 每次打开弹窗都同步最新后端配置（由后端 Redis 管理保证性能）
    await fetchColumnConfig();
    
    if (currentDialogType.value === 'insert') {
      formId.value = null;
    } else {
      // 2. 每次打开弹窗时恢复已选中的数据到 selectedRows 并勾选 table
      if (currentDialogType.value === 'multiple' || currentDialogType.value === 'select') {
         selectedRows.value = [...displayList.value];
      }
      
      await handleQuery();
      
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
  } catch (error) {
    console.error('打开关联对话框失败:', error);
  } finally {
    loading.value = false;
  }
}

/** 唤起查看详情弹窗 */
function handleDetail(row) {
  const tableName = columnConfig.value.relate;
  if (!tableName) return;
  
  detailParams.value = {
    path: `/dynamic/${tableName}/form`,
    id: row.id,
    mode: 'view'
  };
  detailVisible.value = true;
}

/** 修改子表记录 */
function handleEdit(row) {
  formId.value = row.id;
  // 如果当前是非 insert 模式（比如是 select 模式但想临时修改），也可以通过逻辑切换
  // 但此处按用户要求，主要针对添加模式的回显修改
  dialogVisible.value = true;
}

/** 子模块快速添加/修改成功回调 */
async function handleInsertSuccess(entryId) {
   const id = (entryId && typeof entryId === 'object') ? entryId.id : entryId;
   if (!id) return;

   try {
      const res = await request({
         url: `/lowCode/data/` + (columnConfig.value.relate) + `/` + id,
         method: 'get'
      });

      if (res.code === 200 && res.data) {
         const fullRow = res.data;
         fullRow.name = getRowName(fullRow);

         if (formId.value) {
            // 修改现有子模块：在展示列表中定位并单点替换
            const idx = displayList.value.findIndex(item => String(item.id) === String(formId.value));
            if (idx > -1) {
               displayList.value.splice(idx, 1, fullRow);
            }
            syncToModelValue();
         } else {
            // 新增关联场景：
            // A. 计算 ID 层的全量合并（老值 + 新值），保证在详情拉取回来前的安全性
            let combinedIds = [];
            if (props.modelValue) {
               if (Array.isArray(props.modelValue)) combinedIds = [...props.modelValue];
               else combinedIds = String(props.modelValue).split(',').filter(Boolean);
            }
            if (!combinedIds.map(String).includes(String(fullRow.id))) {
               combinedIds.push(fullRow.id);
            }
            
            // B. 计算展示列表层的合并，确保护 UI 即时反馈
            const exists = displayList.value.some(item => String(item.id) === String(fullRow.id));
            if (!exists) {
               displayList.value.push(fullRow);
            }
            
            // C. 强力同步最新的 ID 序列回父表单模型
            // 对于 insert 场景，我们总是按全量合并后的数组发出，以保证追加属性
            emit('update:modelValue', [...combinedIds]);
            emit('change', [...displayList.value]);
         }
         
         dialogVisible.value = false;
         proxy.$modal.msgSuccess(formId.value ? "信息修改成功" : "关联新增成功");
      }
   } catch (error) {
      console.error('[RelatedField] Sync record details failed:', error);
      proxy.$modal.msgError("同步数据详情失败");
   }
}

/** 将内部展示列表 displayList 同步回外部 v-model */
function syncToModelValue() {
   const ids = displayList.value.map(item => item.id);
   // 动态判断限制：若明确配置了多选，或 UI 形态（表格/快速新增）暗示了多选关联，则输出数组
   const limit = columnConfig.value.selectLimit || 1;
   const isActuallyMultiple = limit > 1 || props.dialogType === 'insert' || props.showType === 'table';

   let newValue;
   if (!isActuallyMultiple && ids.length <= 1) {
      // 单选且只有 0-1 项：发送基础值或 null
      newValue = ids.length > 0 ? ids[0] : null;
   } else {
      // 多选或累加场景：发送全新引用的 ID 数组（后端会自动处理为逗号分隔字符串）
      newValue = [...ids];
   }

   console.log('[RelatedField] Final sync value:', newValue);
   emit('update:modelValue', newValue);
   emit('change', [...displayList.value]);

   if (elFormItem) {
      elFormItem.validate?.('change').catch(() => {});
   }
}

/** 触发配置点击事件 */

/** 获取字典渲染标签 */
/** 获取字典/树节点渲染标签 - 对齐 sfcGenerator 标准 DFS 逻辑 */
function getDictLabel(col, value) {
   const options = dictOptions.value[col.columnName];
   if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;

   // 1. 处理可能的 JSON 格式字符串负载 (如 "[1,2,3]")
   let valArr = value;
   if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
   }
   
   // 处理逗号分隔字符串
   if (typeof valArr === 'string' && valArr.includes(',') && !valArr.startsWith('{')) {
      valArr = valArr.split(',').filter(Boolean);
   }



   // 2. 核心查找逻辑 (支持树形结构深度搜索)
   const getValueLabel = (val) => {
      const stack = [...options];
      while (stack.length > 0) {
         const node = stack.pop();
         const nodeId = node.id !== undefined ? node.id : node.value;
         const nodeName = node.name || node.label || node.text || node.dictLabel;
         
         if (String(nodeId) === String(val)) return nodeName || val;
         if (node.children && node.children.length > 0) stack.push(...node.children);
      }
      return val;
   };

   if (Array.isArray(valArr)) {
      return valArr.map(v => getValueLabel(v)).join(', ');
   }
   return getValueLabel(valArr);
}

/** 文件预览处理 - 对齐 sfcGenerator 标准逻辑 */
function handleFilePreview(file) {
  let url = file.url || '';
  const name = file.name || '';
  const ext = name.split('.').pop().toLowerCase();
  let type = 'file';

  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) {
     type = 'image';
  } else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) {
     type = 'video';
  } else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) {
     type = 'doc';
  } else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) {
     type = 'zip';
  }

  // 针对低代码专用预览接口补全 type 参数
  if (url.includes('/lowCode/file/preview') && !url.includes('type=')) {
     url += (url.includes('?') ? '&' : '?') + 'type=' + type;
  }

  previewTitle.value = name;
  previewSrc.value = url;
  previewOpen.value = true;
}

async function handleSettings() {
  await fetchColumnConfig();
  emit('settings-click', { 
    tablename: props.tableName, 
    columnname: props.columnName, 
    config: columnConfig.value 
  });
}

/** 列表查询逻辑 */
async function handleQuery() {
  // 如果当前配置还没拉取到（或者拉取中），尝试补救加载一次
  if (!columnConfig.value.relate) {
     await fetchColumnConfig();
     if (!columnConfig.value.relate) return;
  }
  
  loading.value = true;
  try {
    // 构造查询参数，处理日期范围
    const query = { ...queryParams.value };
    searchColumns.value.forEach(col => {
        const key = col.columnName;
        const range = query[`${key}Range`];
        if (range && Array.isArray(range)) {
            query[`begin${key.charAt(0).toUpperCase() + key.slice(1)}`] = range[0];
            query[`end${key.charAt(0).toUpperCase() + key.slice(1)}`] = range[1];
            delete query[`${key}Range`];
        }
    });

    const res = await listModelData(columnConfig.value.relate, query);
    if (res.code === 200) {
        dataList.value = res.rows || [];
        total.value = res.total || 0;
    }
  } catch (e) {
    console.error('Fetch related data failed', e);
  } finally {
    loading.value = false;
  }
}

/** 解析 options 字符串为对象数组 */
function parseOptions(options) {
  if (!options) return [];
  if (typeof options !== 'string') return options;
  if (options.startsWith('[')) {
    try { return JSON.parse(options); } catch (e) { return []; }
  }
  return options.split(',').map(pair => {
    const parts = pair.split('=');
    return parts.length === 2 ? { value: parts[0], label: parts[1] } : { value: parts[0], label: parts[0] };
  });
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
  if (currentDialogType.value === 'multiple' || currentDialogType.value === 'select') {
    if (selectedRows.value.length === 0) {
        proxy.$modal.msgWarning("请选择数据");
        return;
    }
    // 复用已选择的完整行对象，避免后续再发详情请求
    displayList.value = [...selectedRows.value];
    syncToModelValue();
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
        const res = await addModelData(columnConfig.value.relate, form.value);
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
  displayList.value = [row];
  syncToModelValue();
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
  proxy.$modal.confirm('是否确认移除该关联项？').then(() => {
    const newList = displayList.value.filter(item => String(item.id) !== String(id));
    displayList.value = newList;
    // 立即显示更新后的数据，并同步回 v-model
    syncToModelValue();
    proxy.$modal.msgSuccess("移除成功");
  }).catch(() => {});
}

onMounted(() => {
  fetchColumnConfig();
});

// 暴露方法给外部（如父组件在后台修改完配置后手动触发子组件刷新）
defineExpose({
  refreshConfig,
  reload: handleQuery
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

.display-container-table {
  min-height: 150px;
  border: 1px solid #edf2f7;
  border-radius: 12px;
  padding: 12px;
  background-color: #ffffff;
  margin-top: 10px;
}

.search-panel-complex,
.search-panel {
  margin-bottom: 20px;
  .search-input {
    :deep(.el-input-group__append) {
      background-color: #3182ce;
      color: white;
    }
  }
}

.dynamic-search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 15px 20px;
  align-items: flex-start;
  margin-bottom: 10px;

  .custom-form-item {
    display: flex;
    align-items: center;
    margin-bottom: 5px;
    
    .custom-form-label {
      font-size: 14px;
      color: #606266;
      width: 80px;
      text-align: right;
      padding-right: 12px;
      box-sizing: border-box;
      font-weight: normal;
    }
  }
  
  .actions {
    padding-left: 10px;
  }
  
  .search-component {
    width: 220px;
  }
}

.picker-table,
.mini-table {
  border-radius: 8px;
  border: 1px solid #edf2f7;
  min-height: 120px;
  
  :deep(.el-table__inner-wrapper) {
     min-height: 120px;
  }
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


