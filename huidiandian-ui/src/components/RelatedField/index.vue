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
                  @click.stop="handleDetail(item)"
                  style="cursor: pointer"
                  @close.stop="handleRemove(item)"
                >
                  {{ rowName(item) }}
                </el-tag>
              </slot>
            </template>
          </transition-group>
        </div>

        <!-- 操作按钮：根据 dialogtype 显示不同内容 -->
        <div class="action-buttons" v-if="!isDisabled">
          <!-- select / multiple 模式显示选择按钮 -->
          <el-button 
            v-if="['select', 'multiple', 'multi_module', 'part_fill'].includes(currentDialogType)" 
            type="primary" 
            size="small" 
            class="gradient-btn" 
            @click="handleOpenDialog"
          >
            <el-icon><Search /></el-icon> 选择{{ label }}
          </el-button>

          <!-- insert / quick_add 模式显示添加按钮 -->
          <el-button 
            v-if="['insert', 'quick_add'].includes(currentDialogType)" 
            type="success" 
            size="small" 
            class="gradient-btn-success" 
            @click="handleOpenDialog"
          >
            <el-icon><Plus /></el-icon> 添加{{ label }}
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
    <DisplayTable
      v-if="showType === 'table'"
      :displayList="displayList"
      :listColumns="listColumns"
      :isDisabled="isDisabled"
      :currentDialogType="currentDialogType"
      :label="label"
      :showConfigIcon="showConfigIcon"
      :dictOptions="dictOptions"
      :remoteDataComponents="remoteDataComponents"
      @open-dialog="handleOpenDialog"
      @settings="handleSettings"
      @detail="handleDetail"
      @edit="handleEdit"
      @remove="handleRemove"
      @file-preview="handleFilePreview"
    >
      <template #table-append>
         <slot name="table-append"></slot>
      </template>
    </DisplayTable>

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
        <!-- 选择/多选模式 -->
        <PickerDialog
          v-if="['multiple', 'select', 'multi_module', 'part_fill'].includes(currentDialogType)"
          ref="pickerDialogRef"
          :columnConfig="columnConfig"
          :searchColumns="searchColumns"
          :listColumns="listColumns"
          :currentDialogType="currentDialogType"
          :dictOptions="dictOptions"
          :remoteDataComponents="remoteDataComponents"
          :extraConfig="extraConfig"
          v-model="selectedRows"
          @select-row="handleSelectRow"
          @detail="handleDetail"
          @file-preview="handleFilePreview"
        />

        <!-- 添加/编辑模式 -->
        <div v-else-if="currentDialogType === 'insert'" class="insert-form-container">
           <DynamicRenderer
             v-if="dialogVisible"
             :key="`insert_${formId || 'add'}`"
             :path="`${appId ? `/app/${appId}` : ''}/dynamic/${columnConfig.relate}/form`"
             :id="formId"
             :mode="formId ? 'edit' : 'relate'"
             @success="handleInsertSuccess"
             @close="dialogVisible = false"
           />
        </div>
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

    <DetailDialog v-model="detailVisible" v-model:detailParams="detailParams" @success="handleDetailSuccess" />
    <PreviewDialog v-model="previewOpen" :previewTitle="previewTitle" :previewSrc="previewSrc" />
  </div>
</template>

<script setup name="RelatedField">
import { ref, computed, watch, onMounted, onUnmounted, getCurrentInstance } from 'vue';
import { Plus, Search, Setting } from '@element-plus/icons-vue';
import useMetadataStore from '@/store/modules/metadata';
import { listModelData, addModelData } from "@/api/lowCode/data";
import request from "@/utils/request";
import DynamicRenderer from "@/components/lowCode/DynamicRenderer.vue";
import { useFormItem } from 'element-plus';

import DisplayTable from './components/DisplayTable.vue';
import PickerDialog from './components/PickerDialog.vue';
import DetailDialog from './components/DetailDialog.vue';
import PreviewDialog from './components/PreviewDialog.vue';

import { getRowName, parseOptions } from './utils/index';

const remoteDataComponents = ["select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group"];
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
    default: 'select'
  },
  showType: {
    type: String,
    default: 'title'
  },
  extraConfig: {
    type: Object,
    default: () => ({})
  },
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

const { form: elForm, formItem: elFormItem } = useFormItem();

const isDisabled = computed(() => {
    return props.disabled || elForm?.disabled || elFormItem?.disabled;
});

const dialogVisible = ref(false);
const loading = ref(false);
const submitLoading = ref(false);
const detailVisible = ref(false);
const detailParams = ref({});
const previewOpen = ref(false);
const previewTitle = ref('');
const previewSrc = ref('');
const pickerDialogRef = ref(null);

const columnConfig = ref({}); 
const displayList = ref([]); 
const dataList = ref([]); 
const total = ref(0);
const selectedRows = ref([]);
const formId = ref(null);
const form = ref({});

const searchColumns = ref([]);
const listColumns = ref([]);
const formColumns = ref([]);
const dictOptions = ref({});

const appId = computed(() => sessionStorage.getItem('App-Id'));

const hasValue = computed(() => {
  if (props.modelValue === null || props.modelValue === undefined || props.modelValue === '') return false;
  if (Array.isArray(props.modelValue)) return props.modelValue.length > 0;
  return true;
});

const label = computed(() => columnConfig.value.columnComment || '数据');
const rowName = (row) => row.name || getRowName(row, columnConfig.value);

const currentDialogType = computed(() => {
  let type = props.dialogType || columnConfig.value.dialogType || 'select';
  if (type === 'partial_fill') type = 'part_fill';
  
  if ((type === 'select' || type === 'multi_module') && columnConfig.value.selectLimit > 1) {
    return 'multiple';
  }
  if (type === 'multi_module' && columnConfig.value.selectLimit === 1) {
    return 'select';
  }
  return type;
});

const dialogTitle = computed(() => {
  const titles = {
    select: `选择${label.value}`,
    insert: `快速添加${label.value}`,
    multiple: `批量选择${label.value}`,
    multi_module: `跨模块选择${label.value}`,
    part_fill: `部分填写${label.value}`
  };
  return titles[currentDialogType.value] || '关联选择';
});

watch(() => props.modelValue, () => {
  loadDisplayData();
}, { immediate: true });

watch([() => props.tableName, () => props.columnName], () => {
  fetchColumnConfig();
});

async function loadDisplayData(force = false) {
  if (!hasValue.value) {
    if (displayList.value.length > 0) {
       displayList.value = [];
    }
    return;
  }
  
  let ids = [];
  if (Array.isArray(props.modelValue)) {
     ids = props.modelValue;
  } else if (typeof props.modelValue === 'string' && props.modelValue.length > 0) {
     ids = props.modelValue.split(',').filter(Boolean);
  } else if (props.modelValue !== null && props.modelValue !== undefined && props.modelValue !== '') {
     ids = [props.modelValue];
  }

  const currentIds = displayList.value.map(item => String(item.id));
  const targetIds = ids.map(id => String(id && typeof id === 'object' ? id.id : id));
  if (!force && currentIds.length === targetIds.length && currentIds.every(id => targetIds.includes(id))) {
      return;
  }

  if (!columnConfig.value || !columnConfig.value.relateTableId) {
     await fetchColumnConfig();
  }

  const idsToFetch = [];
  const newList = ids.map(id => {
    if (id && typeof id === 'object') {
       if (id.name) return { id: id.id, name: id.name };
       id = id.id;
    }
    
    const normalizedId = id;
    // force 模式（编辑保存后强制刷新）下不信任本地缓存，统一走重新拉取
    const found = !force && (dataList.value.find(d => String(d.id) === String(normalizedId)) || displayList.value.find(d => String(d.id) === String(normalizedId)));
    
    if (found) {
      return { id: normalizedId, name: getRowName(found, columnConfig.value) };
    }
    
    idsToFetch.push(normalizedId);
    const displayLabel = columnConfig.value.columnComment || props.columnName;
    return { id: normalizedId, name: `${displayLabel}#${normalizedId}`, loading: true };
  });

  displayList.value = newList;

  if (idsToFetch.length > 0 && columnConfig.value?.relate) {
     await fetchDataByIds(idsToFetch);
  }
}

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
                return { ...found, id: item.id, name: getRowName(found, columnConfig.value) };
            }
            return item;
         });
      }
   } catch (error) {
    //  console.error('批量拉取关联字段数据失败:', error);
   }
}

async function fetchColumnConfig() {
  if (!props.tableName || !props.columnName) {
     return;
  }
  try {
     const config = await metadataStore.getFieldConfig(props.tableName, props.columnName, appId.value);
     if (config) {
        columnConfig.value = config;
        const processCols = (cols) => (cols || []).map(c => ({
          ...c,
          parsedOptions: parseOptions(c.relateSearch)
        }));
        
        searchColumns.value = processCols(config.searchColumns);
        listColumns.value = processCols(config.listColumns);
        formColumns.value = processCols(config.formColumns);
        
        // 对关联组件中可能包含的选择类字段，并发加载对应的字典/分类树选项 (支持多模块扫描)
        const tables = (columnConfig.value.relate || "").split(',').map(s => s.trim()).filter(Boolean);
        listColumns.value.forEach(async (col) => {
           if (remoteDataComponents.includes(col.htmlType)) {
              // 1. 尝试从关联的所有表中扫描分类树数据 (适配多模块)
              tables.forEach(async (table) => {
                 const type = `${table}_${col.columnName}`;
                 const data = await metadataStore.getCategoryTree(type, appId.value);
                 if (data && data.length > 0) {
                    // 递归转换字段名: id -> value, name -> label
                    const formatTree = (list) => {
                       return list.map(node => ({
                          ...node,
                          label: node.name,
                          value: node.id,
                          children: node.children && node.children.length > 0 ? formatTree(node.children) : []
                       }));
                    };
                    const formattedData = formatTree(data);
                    
                    const existing = dictOptions.value[col.columnName] || [];
                    const merged = [...existing];
                    formattedData.forEach(item => {
                       if (!merged.some(m => String(m.value) === String(item.value))) merged.push(item);
                    });
                    dictOptions.value[col.columnName] = merged;
                 }
              });

              // 2. 尝试从标准字典加载 (Dict)
              if (col.dictType) {
                 const dicts = proxy.useDict(col.dictType);
                 if (dicts && dicts[col.dictType]) {
                    watch(() => dicts[col.dictType].value, (newVal) => {
                       if (newVal && newVal.length > 0) {
                          const existing = dictOptions.value[col.columnName] || [];
                          const merged = [...existing];
                          newVal.forEach(item => {
                             if (!merged.some(m => String(m.value) === String(item.value))) merged.push(item);
                          });
                          dictOptions.value = { 
                             ...dictOptions.value, 
                             [col.columnName]: merged 
                          };
                       }
                    }, { immediate: true });
                 }
              }
           }
        });
     } else {
        columnConfig.value = {};
     }
  } catch (e) {
     //  console.error('Fetch column config failed', e);
  }
}

async function refreshConfig() {
  loading.value = true;
  try {
    await fetchColumnConfig();
    if (dialogVisible.value && pickerDialogRef.value) {
       pickerDialogRef.value.loadData();
    }
    proxy.$modal.msgSuccess("关联配置已同步最新");
  } catch (error) {
    // console.error('刷新配置失败:', error);
  } finally {
    loading.value = false;
  }
}

async function handleOpenDialog() {
  // 核心功能点：如果是'快速添加(quick_add)'模式，直接执行行内追加空行，不开启对话框弹窗
  if (currentDialogType.value === 'quick_add' && !props.isDisabled) {
     handleInlineAdd();
     return;
  }
  
  dialogVisible.value = true;
  loading.value = true;
  // 关键：打开选择器前清空选中的记录缓存，确保不出现默认勾选
  selectedRows.value = [];
  
  try {
    if (!columnConfig.value || !columnConfig.value.relateTableId) {
      await fetchColumnConfig();
    }
    
    if (currentDialogType.value === 'insert') {
      formId.value = null;
    } else {
      if (['multiple', 'select', 'multi_module', 'part_fill'].includes(currentDialogType.value)) {
         selectedRows.value = [...displayList.value];
         setTimeout(() => {
            if (pickerDialogRef.value) {
               pickerDialogRef.value.loadData();
            }
         }, 0);
      }
    }
  } catch (error) {
    // console.error('打开关联对话框失败:', error);
  } finally {
    loading.value = false;
  }
}

/** 触发快速行内新增空记录 */
function handleInlineAdd() {
  const newItem = {
     id: null,
     _original_id: null,
     _is_new: true
  };
  // 初始化元数据中的业务字段为空，确保响应式监听
  listColumns.value.forEach(col => {
     newItem[col.columnName] = undefined;
  });

  displayList.value = [...displayList.value, newItem];
  syncToModelValue();
}

function handleDetail(row) {
  const tableName = row._lc_table_name || columnConfig.value.relate;
  if (!tableName || tableName.includes(',')) {
    proxy.$modal.msgWarning("无法查看详情信息，请刷新后再试");
    return;
  }
  
  const appPrefix = appId.value ? `/app/${appId.value}` : '';
  detailParams.value = {
    path: `${appPrefix}/dynamic/${tableName}/form`,
    id: typeof row.id === 'string' && row.id.includes(':') ? row.id.split(':')[1] : row.id,
    mode: 'view'
  };
  detailVisible.value = true;
}

function handleEdit(row) {
  const tableName = row._lc_table_name || (columnConfig.value.dialogType !== 'multi_module' ? columnConfig.value.relate : '');
  if (!tableName || tableName.includes(',')) {
    proxy.$modal.msgWarning("多模块关联数据不支持在当前组件内直接编辑，请前往对应模块处理");
    return;
  }
  
  const appPrefix = appId.value ? `/app/${appId.value}` : '';
  detailParams.value = {
    path: `${appPrefix}/dynamic/${tableName}/form`,
    id: typeof row.id === 'string' && row.id.includes(':') ? row.id.split(':')[1] : row.id,
    mode: 'edit'
  };
  detailVisible.value = true;
}

/** 详情弹窗内编辑保存成功：强制刷新关联列表数据 */
async function handleDetailSuccess() {
  await loadDisplayData(true);
}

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
         fullRow.name = getRowName(fullRow, columnConfig.value);

         if (formId.value) {
            const idx = displayList.value.findIndex(item => String(item.id) === String(formId.value));
            if (idx > -1) {
               displayList.value.splice(idx, 1, fullRow);
            }
            syncToModelValue();
         } else {
            let combinedIds = [];
            if (props.modelValue) {
               if (Array.isArray(props.modelValue)) combinedIds = [...props.modelValue];
               else combinedIds = String(props.modelValue).split(',').filter(Boolean);
            }
            if (!combinedIds.map(String).includes(String(fullRow.id))) {
               combinedIds.push(fullRow.id);
            }
            
            const exists = displayList.value.some(item => String(item.id) === String(fullRow.id));
            if (!exists) {
               displayList.value.push(fullRow);
            }
            
            emit('update:modelValue', [...combinedIds]);
            emit('change', [...displayList.value]);
         }
         
         dialogVisible.value = false;
         proxy.$modal.msgSuccess(formId.value ? "信息修改成功" : "关联新增成功");
      }
   } catch (error) {
    //   console.error('[RelatedField] Sync record details failed:', error);
      proxy.$modal.msgError("同步数据详情失败");
   }
}

function syncToModelValue() {
  const isFullSyncMode = ['part_fill', 'quick_add'].includes(currentDialogType.value) || 
                          props.dialogType === 'part_fill' || props.dialogType === 'quick_add';
  
  const ids = displayList.value.map(item => {
    // 关键修正：如果是'部分填写'或'快速添加'模式，抛出完整对象数组，以便后端执行 CRUD 增量逻辑
    if (isFullSyncMode) {
      return { ...item };
    }
    return item.id;
  });

  const limit = (columnConfig.value ? columnConfig.value.selectLimit : 1) || 1;
  const isActuallyMultiple = limit > 1 || props.multiple || isFullSyncMode || props.showType === 'table';

  let newValue;
  if (!isActuallyMultiple && ids.length <= 1) {
    newValue = ids.length > 0 ? ids[0] : null;
  } else {
    newValue = [...ids];
  }
  emit('update:modelValue', newValue);
  emit('change', [...displayList.value]);

  if (elFormItem) {
    elFormItem.validate?.('change').catch(() => {});
  }
}

/** 关键修复：深度监听回显列表内容变化，确保表格内的补全输入能实时同步给父表单 */
watch(() => displayList.value, () => {
   syncToModelValue();
}, { deep: true });

function handleFilePreview(file) {
  let url = file.url || '';
  if (url && url.startsWith('/lowCode/file/preview') && !url.includes(import.meta.env.VITE_APP_BASE_API)) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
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

  if (url.includes('/lowCode/preview/viewer') && !url.includes('type=')) {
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

/** 移除指定行 (支持基于 ID 或 对象引用的精准过滤) */
function handleRemove(rowOrId) {
  proxy.$modal.confirm('确定要移除此项数据吗？').then(() => {
     // 在部分填写模式下，由于 ID 多为 null，通过对象引用级别全等比较来精准移除
     displayList.value = displayList.value.filter(item => {
        if (typeof rowOrId === 'object' && rowOrId !== null) {
           return item !== rowOrId;
        }
        return String(item.id) !== String(rowOrId);
     });
     syncToModelValue();
     proxy.$modal.msgSuccess("移除成功");
  }).catch(() => {});
}

async function handleConfirm() {
  if (['multiple', 'select', 'multi_module', 'part_fill'].includes(currentDialogType.value)) {
    if (selectedRows.value.length === 0) {
        proxy.$modal.msgWarning("请至少选择一项数据");
        return;
    }
    
    const limit = columnConfig.value.selectLimit || 1;
    if (limit > 1 && selectedRows.value.length > limit) {
        proxy.$modal.msgWarning(`最多只能选择 ${limit} 项，您已选择 ${selectedRows.value.length} 项`);
        return;
    }

    const newItems = selectedRows.value.map(row => {
      const isPartFill = currentDialogType.value === 'part_fill';
      const item = {
        ...row,
        // 如果是部分填写模式，去除原有的 id 和保留临时 key 确保渲染不变
        ...(isPartFill ? { _original_id: row.id, id: null } : {}),
        name: getRowName(row, columnConfig.value)
      };

      if (isPartFill) {
        // 记录哪些字段在选中时是空的，作为后续在列表回显中保持输入框显示的标识
        item._editableFields = listColumns.value
          .filter(col => !row[col.columnName] && row[col.columnName] !== 0)
          .map(col => col.columnName);
      }
      return item;
    });

    if (currentDialogType.value === 'part_fill') {
      // 部分填写模式：增量追加模式
      displayList.value = [...displayList.value, ...newItems];
    } else {
      // 其他模式：直接覆盖（如有去重逻辑可根据业务扩展）
      displayList.value = newItems;
    }
    // 如果是只带出不保存id的模式，可能不应触发 syncToModelValue 同步 ids？
    // wait: "需要在表单提交时提交数据并获取id"，我们需要向外抛出这些没有 id 的对象让 parent 处理
    syncToModelValue();
    dialogVisible.value = false;
  } else if (currentDialogType.value === 'insert') {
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
    //     console.error('Insert related data failed', e);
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
  const isPartFill = currentDialogType.value === 'part_fill';
  displayList.value = [{
    ...row,
    ...(isPartFill ? { _original_id: row.id, id: null } : {}),
    name: getRowName(row, columnConfig.value)
  }];
  syncToModelValue();
  dialogVisible.value = false;
}

onMounted(() => {
  fetchColumnConfig();
  window.addEventListener('lc-auto-write-updated', handleAutoWriteUpdated);
});

onUnmounted(() => {
  window.removeEventListener('lc-auto-write-updated', handleAutoWriteUpdated);
});

/** 自动编写批量更新子模块数据后，强制刷新关联数据展示 */
function handleAutoWriteUpdated(event) {
  const detail = event && event.detail;
  if (!detail) return;
  if (detail.tableName === props.tableName && detail.columnName === props.columnName) {
    loadDisplayData(true);
  }
}

defineExpose({
  refreshConfig,
  reload: () => {
     if (pickerDialogRef.value) pickerDialogRef.value.loadData();
  },
  handleOpenDialog
});
</script>

<style scoped lang="scss">
.related-field-component {
  width: 100%;
}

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

.dialog-content-wrapper {
  padding: 5px 0;
}

.insert-form-container {
  padding: 10px;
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
