<template>
  <div class="lc-relate-form-list-container" :class="customClass" :style="customStyle" v-loading="loading">
    <el-tabs v-if="fieldConfigs.length > 1" v-model="activeTab" :tab-position="tabPosition" class="custom-tabs">
      <el-tab-pane
        v-for="field in fieldConfigs"
        :key="field.columnName"
        :label="field.columnComment || field.columnName"
        :name="field.columnName"
      >
        <template #label>
          <slot name="label" :field="field" :columnName="field.columnName" :columnComment="field.columnComment">
            <span>{{ field.columnComment || field.columnName }}</span>
          </slot>
        </template>
        <div class="tab-content-pane">
          <!-- 1. 一对一：有数据显示修改页，没数据显示添加页 -->
          <template v-if="isOneToOne(field)">
            <template v-if="getRelateIds(field.columnName).length > 0">
              <div class="single-form-wrapper animate-fade-in">
                <slot name="form" :field="field">
                  <LcForm
                    :key="`form_${field.columnName}_${getRelateIds(field.columnName)[0]}`"
                    :table-name="field.relate"
                    :id="getRelateIds(field.columnName)[0]"
                    mode="view"
                    layout-mode="compact"
                  />
                </slot>
              </div>
            </template>
            <template v-else>
              <div class="single-form-wrapper animate-fade-in">
                <slot name="form" :field="field">
                  <LcForm
                    :key="`form_${field.columnName}_add`"
                    :table-name="field.relate"
                    mode="add"
                    layout-mode="compact"
                    :extra-data="currentMainId ? { _relateMainTable: props.tableName, _relateMainId: currentMainId, _relateFieldName: field.columnName } : {}"
                  />
                </slot>
              </div>
            </template>
          </template>

          <!-- 2. 非一对一：始终显示列表 -->
          <template v-else>
            <div class="list-wrapper animate-fade-in">
              <slot name="list" :field="field">
                <LcList
                  :key="`list_${field.columnName}`"
                  :table-name="field.relate"
                  :custom-columns="field.subColumns ? field.subColumns.filter(c => c.isList === 1) : null"
                  :default-query-params="{
                    relateMainTable: props.tableName,
                    relateMainId: currentMainId,
                    relateFieldName: field.columnName
                  }"
                  :show-toolbar="showListToolbar"
                  :show-operations="showListOperations"
                  :toolbar-buttons="listToolbarButtons"
                  :row-buttons="listRowButtons"
                  :extra-form-data="extraFormDataForField(field)"
                  layout-mode="compact"
                  :show-pagination="getRelateIds(field.columnName).length > 10"
                />
              </slot>
            </div>
          </template>
        </div>
      </el-tab-pane>
    </el-tabs>

    <div v-else-if="fieldConfigs.length === 1" class="tab-content-pane">
      <!-- 1. 一对一：有数据显示修改页，没数据显示添加页 -->
      <template v-if="isOneToOne(fieldConfigs[0])">
        <template v-if="getRelateIds(fieldConfigs[0].columnName).length > 0">
          <div class="single-form-wrapper animate-fade-in">
            <slot name="form" :field="fieldConfigs[0]">
              <LcForm
                :key="`form_${fieldConfigs[0].columnName}_${getRelateIds(fieldConfigs[0].columnName)[0]}`"
                :table-name="fieldConfigs[0].relate"
                :id="getRelateIds(fieldConfigs[0].columnName)[0]"
                mode="view"
                layout-mode="compact"
              />
            </slot>
          </div>
        </template>
        <template v-else>
          <div class="single-form-wrapper animate-fade-in">
            <slot name="form" :field="fieldConfigs[0]">
              <LcForm
                :key="`form_${fieldConfigs[0].columnName}_add`"
                :table-name="fieldConfigs[0].relate"
                mode="add"
                layout-mode="compact"
                :extra-data="currentMainId ? { _relateMainTable: props.tableName, _relateMainId: currentMainId, _relateFieldName: fieldConfigs[0].columnName } : {}"
              />
            </slot>
          </div>
        </template>
      </template>

      <!-- 2. 非一对一：始终显示列表 -->
      <template v-else>
        <div class="list-wrapper animate-fade-in">
          <slot name="list" :field="fieldConfigs[0]">
            <LcList
              :key="`list_${fieldConfigs[0].columnName}`"
              :table-name="fieldConfigs[0].relate"
              :custom-columns="fieldConfigs[0].subColumns ? fieldConfigs[0].subColumns.filter(c => c.isList === 1) : null"
              :default-query-params="{
                relateMainTable: props.tableName,
                relateMainId: currentMainId,
                relateFieldName: fieldConfigs[0].columnName
              }"
              :show-toolbar="showListToolbar"
              :show-operations="showListOperations"
              :toolbar-buttons="listToolbarButtons"
              :row-buttons="listRowButtons"
              :extra-form-data="extraFormDataForField(fieldConfigs[0])"
              layout-mode="compact"
              :show-pagination="getRelateIds(fieldConfigs[0].columnName).length > 10"
            />
          </slot>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup name="LcRelateFormList">
import { ref, computed, watch, onMounted } from 'vue';
import useMetadataStore from '@/store/modules/metadata';
import request from '@/utils/request';
import { listBusinessColumnSimple } from '@/api/lowCode/model';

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
  // 支持 v-model
  modelValue: {
    type: String,
    default: ''
  },
  // 显示指定的相关字段（以逗号分隔的字符串，或数组），如果为空，就显示全部的相关字段
  relateFields: {
    type: [String, Array],
    default: ''
  },
  // 自定义类名
  customClass: {
    type: String,
    default: ''
  },
  // 自定义样式
  customStyle: {
    type: [String, Object],
    default: ''
  },
  // Tab 页签位置：top（顶部，默认）、left（左侧）、right（右侧）
  tabPosition: {
    type: String,
    default: 'top',
    validator: (value) => ['top', 'left', 'right'].includes(value)
  },
  // 列表是否显示工具栏（添加按钮等），非一对一场景下生效
  showListToolbar: {
    type: Boolean,
    default: true
  },
  // 列表是否显示行操作列（编辑、删除等），非一对一场景下生效
  showListOperations: {
    type: Boolean,
    default: true
  },
  // 列表工具栏按钮配置，非一对一场景下生效
  listToolbarButtons: {
    type: Array,
    default: () => ['add', 'edit', 'copy', 'batchDelete']
  },
  // 列表行操作按钮配置，非一对一场景下生效
  listRowButtons: {
    type: Array,
    default: () => ['view', 'edit', 'delete']
  }
});

const emit = defineEmits(['update:modelValue', 'change']);

const metadataStore = useMetadataStore();
const appId = computed(() => sessionStorage.getItem('App-Id'));

// 当前激活的 Tab 页签
const activeTab = ref('');
const loading = ref(false);

// 保存每个相关字段在中间表中的 relateIds 数组
const relateIdsMap = ref({});

// 字段配置列表
const fieldConfigs = ref([]);

// 实际的主记录 ID，支持 props.id 和 props.mainId
const currentMainId = computed(() => props.id || props.mainId);

// 过滤计算出实际需要展示的相关字段名称数组
const targetFields = computed(() => {
  if (!props.relateFields) return [];
  if (Array.isArray(props.relateFields)) {
    return props.relateFields.map(f => String(f).trim()).filter(Boolean);
  }
  if (typeof props.relateFields === 'string') {
    return props.relateFields.split(',').map(f => f.trim()).filter(Boolean);
  }
  return [];
});



// 获取对应字段下的 relateId 列表
const getRelateIds = (fieldName) => {
  return relateIdsMap.value[fieldName] || [];
};

// 判断是否真正一对一：配置为1且实际数据≤1条（防止 selectLimit=1 但实际数据已有多条的情况）
const isOneToOne = (field) => {
  return field.selectLimit === 1 && getRelateIds(field.columnName).length <= 1;
};

// 构建 LcList 新增表单所需的 extraFormData（建立子表→主表关联）
const extraFormDataForField = (field) => {
  if (!currentMainId.value) return {};
  return {
    _relateMainTable: props.tableName,
    _relateMainId: currentMainId.value,
    _relateFieldName: field.columnName
  };
};

// 1. 初始化，加载字段配置
async function initConfigs() {
  loading.value = true;
  let configs = [];
  
  try {
    const res = await listBusinessColumnSimple(props.tableName);
    if (res.code === 200 && res.data) {
      const allColumns = Array.isArray(res.data) ? res.data : (res.data.records || []);
      // 过滤出 componentType 为 input-relate 且 relate 关联表不为空，并且在查看页显示的列
      const allRelateColumns = allColumns.filter(c => c.componentType === 'input-relate' && c.relate && c.isDetail === 1);
      const relateColumns = targetFields.value.length > 0
        ? allRelateColumns.filter(c => targetFields.value.includes(c.columnName))
        : allRelateColumns;

      // 按 sortOrder 排序
      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      
      for (const col of relateColumns) {
        let config = null;
        try {
          config = await metadataStore.getFieldConfig(props.tableName, col.columnName, appId.value);
        } catch (e) {
          console.error(`获取字段 [${col.columnName}] 缓存配置失败，使用默认配置:`, e);
        }
      
        const finalCol = config ? { ...config, ...col } : col;
        
        // 动态加载子表的字段数组
        try {
          const subRes = await listBusinessColumnSimple(finalCol.relate);
          if (subRes.code === 200 && subRes.data) {
            finalCol.subColumns = Array.isArray(subRes.data) ? subRes.data : (subRes.data.records || []);
          } else {
            finalCol.subColumns = [];
          }
        } catch (e) {
          console.error(`获取子表 [${finalCol.relate}] 的字段配置失败:`, e);
          finalCol.subColumns = [];
        }
        
        configs.push(finalCol);
      }
    }
  } catch (e) {
    console.error(`加载表 [${props.tableName}] 的相关字段定义失败:`, e);
  }

  fieldConfigs.value = configs;
  if (configs.length > 0) {
    const hasActiveTab = configs.some(c => c.columnName === activeTab.value);
    if (!hasActiveTab) {
      activeTab.value = configs[0].columnName;
    }
  } else {
    activeTab.value = '';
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
    // B. 新增模式下，直接获取 modelValue
    let val = props.modelValue;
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



// 监听主ID和字段配置变化，重新加载数据
watch(() => currentMainId.value, () => {
  if (fieldConfigs.value.length > 0) {
    fieldConfigs.value.forEach(config => {
      loadRelations(config.columnName);
    });
  }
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
  padding: 0;
  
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

/* 左侧/右侧 Tab 布局 */
.custom-tabs.is-left,
.custom-tabs.is-right {
  :deep(.el-tabs__header) {
    margin-bottom: 0;
    margin-right: 20px;
    border-bottom: none;
    border-right: 2px solid #e2e8f0;
  }
  :deep(.el-tabs__content) {
    flex: 1;
    min-height: 300px;
  }
}

.custom-tabs.is-right {
  :deep(.el-tabs__header) {
    margin-right: 0;
    margin-left: 20px;
    border-right: none;
    border-left: 2px solid #e2e8f0;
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
