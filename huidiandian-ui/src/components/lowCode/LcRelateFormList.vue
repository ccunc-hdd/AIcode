<template>
  <div class="lc-relate-form-list-container" v-loading="loading">
    <el-tabs v-model="activeTab" class="custom-tabs" type="card">
      <el-tab-pane
        v-for="field in fieldConfigs"
        :key="field.columnName"
        :label="field.columnComment || field.columnName"
        :name="field.columnName"
      >
        <div class="tab-content-pane">
          <!-- 1. 单条记录，显示修改表单 -->
          <template v-if="getRelateIds(field.columnName).length === 1">
            <div class="single-form-wrapper animate-fade-in">
              <LcForm
                :key="`form_${field.columnName}_${getRelateIds(field.columnName)[0]}`"
                :table-name="field.relate"
                :id="getRelateIds(field.columnName)[0]"
                mode="edit"
                layout-mode="compact"
                @success="() => handleFormSuccessDirect(field.columnName)"
              />
            </div>
          </template>

          <!-- 2. 多条记录，显示列表 -->
          <template v-else-if="getRelateIds(field.columnName).length > 1">
            <div class="list-wrapper animate-fade-in">
              <LcList
                :key="`list_${field.columnName}_${getRelateIds(field.columnName).join('-')}`"
                :table-name="field.relate"
                :default-query-params="{ ids: getRelateIds(field.columnName).join(',') }"
                :row-buttons="['edit', 'view', 'delete']"
                :show-toolbar="true"
                :show-operations="true"
                layout-mode="compact"
                :show-pagination="getRelateIds(field.columnName).length > 10"
              />
            </div>
          </template>

          <!-- 3. 无关联记录，显示空状态 -->
          <template v-else>
            <div class="empty-wrapper animate-fade-in">
              <el-empty :description="`暂无关联${field.columnComment || '数据'}`" class="custom-empty">
                <template #extra>
                  <div class="empty-actions">
                    <el-button
                      type="primary"
                      icon="Plus"
                      class="btn-gradient-primary"
                      @click="triggerPicker(field.columnName)"
                    >
                      关联已有数据
                    </el-button>
                    <el-button
                      type="success"
                      icon="Plus"
                      class="btn-gradient-success"
                      @click="openCreateDialog(field.columnName, field.relate)"
                    >
                      新建关联数据
                    </el-button>
                  </div>
                </template>
              </el-empty>
            </div>
          </template>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 隐藏的 RelatedField 用于复用弹框选择器 -->
    <div style="display: none;">
      <template v-for="field in fieldConfigs" :key="field.columnName">
        <RelatedField
          :ref="el => { if (el) relateFieldRefs[field.columnName] = el }"
          v-model="dummyValues[field.columnName]"
          :table-name="props.tableName"
          :column-name="field.columnName"
          dialog-type="multiple"
          show-type="title"
          @change="(list) => handlePickerConfirm(field.columnName, field.relate, list)"
        />
      </template>
    </div>

    <!-- 内置表单新增/修改弹窗 -->
    <el-dialog
      v-model="formDialog.open"
      :title="formDialog.title"
      width="800px"
      append-to-body
      destroy-on-close
      class="custom-form-dialog"
    >
      <div class="dialog-body-wrapper">
        <LcForm
          v-if="formDialog.open"
          :table-name="formDialog.tableName"
          :id="formDialog.recordId"
          :mode="formDialog.mode"
          layout-mode="compact"
          @success="handleDialogFormSuccess"
          @cancel="formDialog.open = false"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="LcRelateFormList">
import { ref, reactive, computed, watch, onMounted, getCurrentInstance } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Connection, Delete, Plus, InfoFilled } from '@element-plus/icons-vue';
import useMetadataStore from '@/store/modules/metadata';
import request from '@/utils/request';
import { listModelColumnWithParam } from '@/api/lowCode/model';

const props = defineProps({
  // 主表物理名
  tableName: {
    type: String,
    required: true
  },
  // 主记录 ID（编辑/修改时必传，新增时可不传）
  id: {
    type: [String, Number],
    default: null
  },
  mainId: {
    type: [String, Number],
    default: null
  },
  // 需要管理的相关字段名称（支持逗号分隔的字符串或数组，不传则自动扫描全部 input-relate 字段）
  fields: {
    type: [String, Array],
    default: ''
  },
  // 父表单数据对象，用于在新增模式下双向绑定
  form: {
    type: Object,
    default: () => null
  },
  // 支持 v-model
  modelValue: {
    type: String,
    default: ''
  }
});

const emit = defineEmits(['update:modelValue', 'change']);

const { proxy } = getCurrentInstance();
const metadataStore = useMetadataStore();
const appId = computed(() => sessionStorage.getItem('App-Id'));

// 当前激活的 Tab 页签
const activeTab = ref('');
const loading = ref(false);

// 保存每个相关字段在中间表中的 relateIds 数组
const relateIdsMap = ref({});

// 字段配置列表
const fieldConfigs = ref([]);

// 用于 RelatedField 弹框的临时变量与 refs
const dummyValues = reactive({});
const relateFieldRefs = reactive({});

// 实际的主记录 ID，支持 props.id 和 props.mainId
const currentMainId = computed(() => props.id || props.mainId);

// 弹出表单的配置
const formDialog = reactive({
  open: false,
  title: '数据操作',
  tableName: '',
  recordId: null,
  mode: 'add',
  fieldName: ''
});

// 计算字段列表
const fieldList = computed(() => {
  if (!props.fields) return [];
  if (Array.isArray(props.fields)) return props.fields;
  return props.fields.split(',').map(s => s.trim()).filter(Boolean);
});

// 获取对应字段下的 relateId 列表
const getRelateIds = (fieldName) => {
  return relateIdsMap.value[fieldName] || [];
};

// 1. 初始化，加载字段配置
async function initConfigs() {
  loading.value = true;
  let configs = [];
  
  if (props.fields && props.fields.length > 0) {
    // A. 如果传入了 fields，直接使用传入的相关字段
    for (const fieldName of fieldList.value) {
      try {
        const config = await metadataStore.getFieldConfig(props.tableName, fieldName, appId.value);
        if (config) {
          configs.push(config);
        }
      } catch (e) {
        console.error(`加载字段 [${fieldName}] 的配置失败:`, e);
      }
    }
  } else {
    // B. 如果没有传入 fields，自动扫描主表的所有 input-relate 字段
    try {
      const res = await listModelColumnWithParam({ tableName: props.tableName });
      if (res.code === 200 && res.data) {
        const allColumns = Array.isArray(res.data) ? res.data : (res.data.records || []);
        // 过滤出 componentType 为 input-relate 且 relate 关联表不为空的列
        const relateColumns = allColumns.filter(c => c.componentType === 'input-relate' && c.relate);
        
        // 按 sortOrder 排序
        relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
        
        for (const col of relateColumns) {
          try {
            const config = await metadataStore.getFieldConfig(props.tableName, col.columnName, appId.value);
            if (config) {
              configs.push(config);
            } else {
              configs.push(col);
            }
          } catch (e) {
            configs.push(col);
          }
        }
      }
    } catch (e) {
      console.error(`自动获取表 [${props.tableName}] 的相关字段列定义失败:`, e);
    }
  }

  fieldConfigs.value = configs;
  if (configs.length > 0 && !activeTab.value) {
    activeTab.value = configs[0].columnName;
  }
  
  // 加载数据
  for (const config of configs) {
    await loadRelations(config.columnName);
  }
  loading.value = false;
}

// 2. 加载指定字段的关联数据 IDs
async function loadRelations(fieldName) {
  if (currentMainId.value) {
    // A. 修改模式下，从中间表接口加载数据
    try {
      const res = await request({
        url: `/lowCode/data/${props.tableName}/${currentMainId.value}/relations/${fieldName}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        relateIdsMap.value[fieldName] = res.data.map(item => item.relateId);
      } else {
        relateIdsMap.value[fieldName] = [];
      }
    } catch (e) {
      console.error(`请求字段 [${fieldName}] 关系数据异常:`, e);
      relateIdsMap.value[fieldName] = [];
    }
  } else {
    // B. 新增模式下，直接获取 form 里的值，或 modelValue
    let val = props.form ? props.form[fieldName] : props.modelValue;
    let ids = [];
    if (Array.isArray(val)) {
      ids = val.map(item => typeof item === 'object' && item !== null ? item.id : item);
    } else if (typeof val === 'string' && val.length > 0) {
      ids = val.split(',').map(s => s.trim()).filter(Boolean);
    } else if (val !== null && val !== undefined && val !== '') {
      ids = [val];
    }
    
    relateIdsMap.value[fieldName] = ids.map(id => {
      if (typeof id === 'string' && id.includes(':')) {
        return Number(id.split(':')[1]);
      }
      return Number(id);
    });
  }
}

// 触发 RelatedField 的弹框选择
function triggerPicker(fieldName) {
  const refObj = relateFieldRefs[fieldName];
  if (refObj) {
    refObj.handleOpenDialog();
  } else {
    ElMessage.warning('选择器初始化中，请稍后再试');
  }
}

// 弹框选择确认
function handlePickerConfirm(fieldName, relateTable, list) {
  if (!list || list.length === 0) return;
  const ids = list.map(item => Number(item.id));
  handleBind(fieldName, relateTable, ids);
}

// 绑定操作
async function handleBind(fieldName, relateTable, ids) {
  if (currentMainId.value) {
    // 修改模式下，调用后端 bind 接口建立物理关系
    try {
      loading.value = true;
      const res = await request({
        url: '/lowCode/data/relations/bind',
        method: 'post',
        data: {
          mainTable: props.tableName,
          mainId: currentMainId.value,
          fieldName: fieldName,
          relateTable: relateTable,
          relateIds: ids
        }
      });
      if (res.code === 200) {
        ElMessage.success('关联关系绑定成功');
        await loadRelations(fieldName);
      }
    } catch (e) {
      console.error('绑定关系失败:', e);
    } finally {
      loading.value = false;
    }
  } else {
    // 新增模式下，直接修改前端临时数组，并同步给父级
    const currentIds = relateIdsMap.value[fieldName] || [];
    const newIds = [...new Set([...currentIds, ...ids])];
    syncToParent(fieldName, newIds);
  }
}

// 解绑确认
function confirmUnbind(fieldName, relateTable, relateId) {
  ElMessageBox.confirm('确定要解除此关联关系吗？(该操作仅解绑关联，不会物理删除关联数据的原始记录)', '系统提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    handleUnbind(fieldName, relateTable, [Number(relateId)]);
  }).catch(() => {});
}

// 执行解绑
async function handleUnbind(fieldName, relateTable, ids) {
  if (currentMainId.value) {
    try {
      loading.value = true;
      const res = await request({
        url: '/lowCode/data/relations/unbind',
        method: 'post',
        data: {
          mainTable: props.tableName,
          mainId: currentMainId.value,
          fieldName: fieldName,
          relateTable: relateTable,
          relateIds: ids
        }
      });
      if (res.code === 200) {
        ElMessage.success('关联解除绑定成功');
        await loadRelations(fieldName);
      }
    } catch (e) {
      console.error('解除关系失败:', e);
    } finally {
      loading.value = false;
    }
  } else {
    // 新增模式，前端移除并同步
    const currentIds = relateIdsMap.value[fieldName] || [];
    const newIds = currentIds.filter(id => !ids.includes(Number(id)));
    syncToParent(fieldName, newIds);
  }
}

// 同步数据回父组件或触发更新事件
function syncToParent(fieldName, ids) {
  relateIdsMap.value[fieldName] = ids;
  const idsStr = ids.join(',');
  if (props.form) {
    props.form[fieldName] = idsStr;
  }
  emit('update:modelValue', idsStr);
  emit('change', { fieldName, ids });
}

// 单条表单保存成功直接刷新
async function handleFormSuccessDirect(fieldName) {
  ElMessage.success('关联数据修改成功');
  await loadRelations(fieldName);
}

// 打开弹窗新建
function openCreateDialog(fieldName, relateTable) {
  formDialog.tableName = relateTable;
  formDialog.recordId = null;
  formDialog.mode = 'add';
  formDialog.title = '新建并关联记录';
  formDialog.fieldName = fieldName;
  formDialog.open = true;
}

// 打开弹窗编辑
function openEditDialog(fieldName, relateTable, id) {
  formDialog.tableName = relateTable;
  formDialog.recordId = id;
  formDialog.mode = 'edit';
  formDialog.title = '修改关联记录';
  formDialog.fieldName = fieldName;
  formDialog.open = true;
}

// 弹窗内的表单保存成功后回调
async function handleDialogFormSuccess(data) {
  formDialog.open = false;
  const fieldName = formDialog.fieldName;
  const relateTable = formDialog.tableName;
  
  if (formDialog.mode === 'add') {
    const newId = Number(data.id || data);
    if (newId) {
      // 自动与主记录绑定
      await handleBind(fieldName, relateTable, [newId]);
    }
  } else {
    ElMessage.success('修改成功');
    await loadRelations(fieldName);
  }
}

// 监听主ID和字段配置变化，重新加载数据
watch(() => currentMainId.value, () => {
  if (fieldConfigs.value.length > 0) {
    fieldConfigs.value.forEach(config => {
      loadRelations(config.columnName);
    });
  }
});

watch(() => props.fields, () => {
  initConfigs();
});

onMounted(() => {
  initConfigs();
});
</script>

<style scoped lang="scss">
.lc-relate-form-list-container {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

/* 高级选项卡样式 */
.custom-tabs {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(10px);
  border-radius: 12px;
  padding: 16px;
  border: 1px solid #e4ecfb;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.03);
  
  :deep(.el-tabs__header) {
    margin-bottom: 20px;
    border-bottom: 2px solid #e2e8f0;
  }
  
  :deep(.el-tabs__item) {
    font-size: 14px;
    font-weight: 500;
    color: #64748b;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    
    &:hover {
      color: #3182ce;
    }
    
    &.is-active {
      color: #3182ce;
      font-weight: 600;
    }
  }
}

.tab-content-pane {
  min-height: 150px;
}

/* 渐变微动画 */
.animate-fade-in {
  animation: fadeIn 0.4s ease-out;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 单条表单包装器 */
.single-form-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.pane-header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: linear-gradient(135deg, #f0f7ff, #e6f0ff);
  border-radius: 8px;
  border-left: 4px solid #3182ce;
  
  .status-badge {
    font-size: 13px;
    font-weight: 600;
    color: #2b6cb0;
    display: flex;
    align-items: center;
    gap: 6px;
    
    .badge-icon {
      font-size: 16px;
    }
  }
}

.form-container-card {
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.015);
}

/* 列表包装器 */
.list-wrapper {
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  
  .list-toolbar-actions {
    display: flex;
    gap: 10px;
  }
}

/* 按钮渐变系列 */
.btn-gradient-primary {
  background: linear-gradient(90deg, #3182ce, #4299e1);
  border: none;
  color: white;
  transition: all 0.3s;
  
  &:hover {
    background: linear-gradient(90deg, #2b6cb0, #3182ce);
    box-shadow: 0 4px 12px rgba(49, 130, 206, 0.3);
    transform: translateY(-1px);
  }
  &:active {
    transform: translateY(0);
  }
}

.btn-gradient-success {
  background: linear-gradient(90deg, #38a169, #48bb78);
  border: none;
  color: white;
  transition: all 0.3s;
  
  &:hover {
    background: linear-gradient(90deg, #2f855a, #38a169);
    box-shadow: 0 4px 12px rgba(56, 161, 105, 0.3);
    transform: translateY(-1px);
  }
  &:active {
    transform: translateY(0);
  }
}

.btn-gradient-danger {
  background: linear-gradient(90deg, #e53e3e, #f56565);
  border: none;
  color: white;
  transition: all 0.3s;
  
  &:hover {
    background: linear-gradient(90deg, #c53030, #e53e3e);
    box-shadow: 0 4px 12px rgba(229, 62, 62, 0.3);
    transform: translateY(-1px);
  }
  &:active {
    transform: translateY(0);
  }
}

/* 自定义空状态 */
.empty-wrapper {
  padding: 40px 0;
  background: #f8fafc;
  border-radius: 12px;
  border: 2px dashed #cbd5e1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.custom-empty {
  :deep(.el-empty__description) {
    font-size: 14px;
    color: #64748b;
    font-weight: 500;
  }
  
  .empty-actions {
    display: flex;
    gap: 12px;
    margin-top: 15px;
  }
}

/* 弹出表单弹窗 */
.custom-form-dialog {
  :deep(.el-dialog__header) {
    border-bottom: 1px solid #e2e8f0;
    padding-bottom: 15px;
    margin-right: 0;
  }
  
  .dialog-body-wrapper {
    padding: 10px 0;
  }
}
</style>
