<template>
  <div class="lc-relate-form-list-container" v-loading="loading">
    <!-- RELATE_UNPACK_COLLAPSE_START -->
    <el-collapse
      v-if="displayMode === 'collapse' && fieldConfigs.length > 0"
      v-model="activeNames"
      :accordion="accordion"
      class="custom-collapse"
    >
      <el-collapse-item
        v-for="field in fieldConfigs"
        :key="field.columnName"
        :name="field.columnName"
      >
        <template #title>
          <span class="collapse-item-title">{{ getFieldLabel(field) }}</span>
        </template>
        <div class="tab-content-pane">
          <template v-if="isOneToOne(field)">
            <div v-if="getRelateIds(field.columnName).length > 0" class="relate-single-form-wrapper animate-fade-in">
              <lc-form
                :key="`form_${field.columnName}_${getRelateIds(field.columnName)[0]}`"
                :table-name="field.relate"
                :id="getRelateIds(field.columnName)[0]"
                mode="view"
                layout-mode="compact"
              />
            </div>
            <div v-else class="relate-single-form-wrapper animate-fade-in">
              <lc-form
                :key="`form_${field.columnName}_add`"
                :table-name="field.relate"
                mode="add"
                layout-mode="compact"
                :extra-data="extraFormDataForField(field)"
              />
            </div>
          </template>
          <div v-else class="relate-list-wrapper animate-fade-in">
            <lc-list
              :key="`list_${field.columnName}`"
              :table-name="field.relate"
              :custom-columns="field.subColumns ? field.subColumns.filter(c => c.isList === 1) : null"
              :default-query-params="{
                relateMainTable: tableName,
                relateMainId: currentMainId,
                relateFieldName: field.columnName
              }"
              :show-toolbar="showListToolbar"
              :show-operations="showListOperations"
              :toolbar-buttons="listToolbarButtons"
              :row-buttons="listRowButtons"
              :extra-form-data="extraFormDataForField(field)"
              layout-mode="compact"
              :view-type="viewType"
              :show-pagination="getRelateIds(field.columnName).length > 10"
            />
          </div>
        </div>
      </el-collapse-item>
    </el-collapse>
    <!-- RELATE_UNPACK_COLLAPSE_END -->

    <!-- RELATE_UNPACK_TABS_START -->
    <template v-else-if="displayMode === 'tabs'">
      <div class="relate-tabs-layout" :class="`is-${tabPosition}`">
        <el-tabs
          v-if="fieldConfigs.length > 1 || (fieldConfigs.length === 1 && alwaysShowTab)"
          v-model="activeTab"
          :tab-position="tabPosition"
          :type="tabType"
          class="custom-tabs nav-only-tabs"
        >
          <el-tab-pane
            v-for="field in fieldConfigs"
            :key="field.columnName"
            :label="getFieldLabel(field)"
            :name="field.columnName"
          />
        </el-tabs>

        <div v-if="activeField" class="tab-content-pane shared-relate-content">
          <template v-if="isOneToOne(activeField)">
            <div class="relate-single-form-wrapper animate-fade-in">
              <lc-form
                :key="formInstanceKey"
                :table-name="activeField.relate"
                :id="activeFormId"
                :mode="activeFormMode"
                layout-mode="compact"
                :extra-data="extraFormDataForField(activeField)"
              />
            </div>
          </template>
          <div v-else class="relate-list-wrapper animate-fade-in">
            <lc-list
              :key="`list_${activeField.columnName}`"
              :table-name="activeField.relate"
              :custom-columns="activeField.subColumns ? activeField.subColumns.filter(c => c.isList === 1) : null"
              :default-query-params="{
                relateMainTable: tableName,
                relateMainId: currentMainId,
                relateFieldName: activeField.columnName
              }"
              :show-toolbar="showListToolbar"
              :show-operations="showListOperations"
              :toolbar-buttons="listToolbarButtons"
              :row-buttons="listRowButtons"
              :extra-form-data="extraFormDataForField(activeField)"
              layout-mode="compact"
              :view-type="viewType"
              :show-pagination="getRelateIds(activeField.columnName).length > 10"
            />
          </div>
        </div>
      </div>
    </template>
    <!-- RELATE_UNPACK_TABS_END -->

    <div v-else-if="!loading && fieldConfigs.length === 0" class="empty-wrapper">
      <el-empty description="暂无关联表单配置" />
    </div>
  </div>
</template>

<script setup name="LcRelateFormList">
import { ref, computed, watch, onMounted, nextTick } from 'vue';
import useMetadataStore from '@/store/modules/metadata';
import request from '@/utils/request';
import { getRelateFields } from '@/api/lowCode/model';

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
  // Tab 页签位置：top（顶部，默认）、left（左侧）、right（右侧）
  tabPosition: {
    type: String,
    default: 'top',
    validator: (value) => ['top', 'left', 'right'].includes(value)
  },
  // el-tabs 的 type 属性（''、card、border-card），替代原 attrs 透传
  tabType: {
    type: String,
    default: ''
  },
  // 即使只有一个关联子表，也显示 Tabs 页签头部
  alwaysShowTab: {
    type: Boolean,
    default: false
  },
  // 展示风格：tabs (页签风格)、collapse (手风琴折叠面板风格)
  displayMode: {
    type: String,
    default: 'tabs',
    validator: (value) => ['tabs', 'collapse'].includes(value)
  },
  // 手风琴模式：仅在 displayMode === 'collapse' 时生效，每次是否只展开一个面板
  accordion: {
    type: Boolean,
    default: false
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
  },
  // 列表展示风格，可选值：table (标准表格样式)、card (卡片网格样式)，默认 card
  viewType: {
    type: String,
    default: 'card',
    validator: (value) => ['table', 'card'].includes(value)
  },
  // 自定义标签和图标映射。例如：{ related_jhsx: '计划事项', related_user: { label: '关联用户', icon: 'User' } }
  customLabels: {
    type: Object,
    default: () => ({})
  }
});

const emit = defineEmits(['update:modelValue', 'change']);

const metadataStore = useMetadataStore();
const appId = computed(() => sessionStorage.getItem('App-Id'));

// 当前激活的 Tab 页签
const activeTab = ref('');
// 保存 Collapse 面板的激活项
const activeNames = ref([]);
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

// 获取展示标签
const getFieldLabel = (field) => {
  const custom = props.customLabels[field.columnName];
  if (custom) {
    if (typeof custom === 'string') return custom;
    if (typeof custom === 'object' && custom.label) return custom.label;
  }
  return field.columnComment || field.columnName;
};

// tabs 模式下统一内容区绑定的当前关联字段（不在 v-for 内，便于解包）
const activeField = computed(() => {
  if (!fieldConfigs.value.length) return null;
  const name = activeTab.value;
  return fieldConfigs.value.find(f => f.columnName === name) || fieldConfigs.value[0];
});

const activeFormId = computed(() => {
  if (!activeField.value) return null;
  const ids = getRelateIds(activeField.value.columnName);
  return ids.length > 0 ? ids[0] : null;
});

const activeFormMode = computed(() => (activeFormId.value ? 'view' : 'add'));

const formInstanceKey = computed(() => {
  if (!activeField.value) return 'form';
  return `form_${activeField.value.columnName}_${activeFormMode.value}_${activeFormId.value ?? 'new'}`;
});

// 1. 初始化，加载字段配置
async function initConfigs() {
  loading.value = true;
  let configs = [];
  
  try {
    const res = await getRelateFields(props.tableName);
    if (res.code === 200 && res.data) {
      const allRelateColumns = Array.isArray(res.data) ? res.data : [];
      const relateColumns = targetFields.value.length > 0
        ? allRelateColumns.filter(c => targetFields.value.includes(c.columnName))
        : allRelateColumns;

      // 按 sortOrder 排序
      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      
      for (const col of relateColumns) {
        const cacheKey = `${appId.value || 'master'}:${props.tableName}:${col.columnName}`;
        
        // 将后端一并带回的详细关联配置注入本地缓存中，消解接下来以及子组件调用的网络请求
        if (col.fieldConfig) {
          metadataStore.configCache.set(cacheKey, col.fieldConfig);
        }

        // 将子物理表关联列定义一并注入 columnsCache，彻底消解 LcList 挂载时的 businessSimple 网络请求
        if (col.relate && col.subColumns && col.subColumns.length > 0) {
          metadataStore.columnsCache.set(col.relate, col.subColumns);
        }

        // 优化：直接从已带回的属性或缓存中同步获取，避免在 for 循环中使用 await 产生的微任务挂起开销
        const config = col.fieldConfig || metadataStore.configCache.get(cacheKey);
      
        const finalCol = config ? { ...config, ...col } : col;
        
        // 使用后端返回已装配好的子表字段定义
        if (!finalCol.subColumns) {
          finalCol.subColumns = col.subColumns || [];
        }
        
        configs.push(finalCol);
      }
    }
  } catch (e) {
    console.error(`加载表 [${props.tableName}] 的相关字段定义失败:`, e);
  }

  fieldConfigs.value = configs;
  nextTick(() => {
    if (configs.length > 0) {
      const hasActiveTab = configs.some(c => c.columnName === activeTab.value);
      if (!hasActiveTab) {
        activeTab.value = configs[0].columnName;
      }
      // 初始化 collapse 激活面板
      if (props.accordion) {
        activeNames.value = configs[0].columnName;
      } else {
        activeNames.value = [configs[0].columnName];
      }
    } else {
      activeTab.value = '';
      activeNames.value = props.accordion ? '' : [];
    }
  });
  
  // 加载数据
  if (configs.length > 0) {
    if (currentMainId.value) {
      await loadRelationsBatch(configs.map(c => c.columnName));
    } else {
      for (const config of configs) {
        await loadRelations(config.columnName);
      }
    }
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

// 2.1 批量加载指定字段的关联数据 IDs
async function loadRelationsBatch(fieldNames) {
  if (!currentMainId.value || !fieldNames || fieldNames.length === 0) return;
  try {
    const res = await request({
      url: `/lowCode/data/${props.tableName}/${currentMainId.value}/relations/batch`,
      method: 'get',
      params: {
        fieldNames: fieldNames.join(',')
      }
    });
    if (res.code === 200 && res.data) {
      fieldNames.forEach(fieldName => {
        const relations = res.data[fieldName] || [];
        relateIdsMap.value[fieldName] = relations.map(item => item.relateId);
      });
    } else {
      fieldNames.forEach(fieldName => {
        relateIdsMap.value[fieldName] = [];
      });
    }
  } catch (e) {
    console.error(`批量请求关系数据异常:`, e);
    fieldNames.forEach(fieldName => {
      relateIdsMap.value[fieldName] = [];
    });
  }
}

// 监听主ID和字段配置变化，重新加载数据
watch(() => currentMainId.value, () => {
  if (fieldConfigs.value.length > 0) {
    if (currentMainId.value) {
      loadRelationsBatch(fieldConfigs.value.map(config => config.columnName));
    } else {
      fieldConfigs.value.forEach(config => {
        loadRelations(config.columnName);
      });
    }
    
    // 切换主 ID 时，重置并强行默认激活第一个，并在 nextTick 后执行以确保匹配成功
    nextTick(() => {
      activeTab.value = fieldConfigs.value[0].columnName;
      if (props.accordion) {
        activeNames.value = fieldConfigs.value[0].columnName;
      } else {
        activeNames.value = [fieldConfigs.value[0].columnName];
      }
    });
  }
});

onMounted(() => {
  initConfigs();
});
</script>

<style scoped lang="scss">
.lc-relate-form-list-container {
  flex: 1;
  width: 100%;
  min-height: 0;
  max-height: 100%;
  padding: 10px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

/* 高级选项卡样式 */
.custom-tabs {
  padding: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  max-height: 100%;
  
  &.el-tabs--left, &.el-tabs--right {
    flex-direction: row;
  }

  /**
   * 顶部 Tabs 数量过多时，避免标题被裁剪“消失”：
   * - top 模式启用横向滚动
   * - left/right 仍走下面的竖向滚动规则
   */
  &:not(.is-left):not(.is-right) {
    :deep(.el-tabs__nav-wrap) {
      overflow-x: auto;
      overflow-y: hidden;
    }
    :deep(.el-tabs__nav-scroll) {
      overflow: visible;
    }
    :deep(.el-tabs__nav-wrap::-webkit-scrollbar) {
      height: 4px;
    }
    :deep(.el-tabs__nav-wrap::-webkit-scrollbar-thumb) {
      background: #cbd5e1;
      border-radius: 2px;
    }
  }
  
  :deep(.el-tabs__content) {
    flex: 1;
    overflow-y: auto;
    overflow-x: hidden;
  }
  
  &:not(.el-tabs--card):not(.el-tabs--border-card) {
    :deep(.el-tabs__header) {
      margin-bottom: 20px;
      border-bottom: 2px solid #e2e8f0;
    }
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
  height: 100%;
  max-height: 100%;
  
  &:not(.el-tabs--card):not(.el-tabs--border-card) {
    :deep(.el-tabs__header) {
      margin-bottom: 0;
      margin-right: 20px;
      border-bottom: none;
      border-right: 2px solid #e2e8f0;
      height: 100%;
    }
  }
  
  :deep(.el-tabs__nav-wrap) {
    height: 100%;
  }
  
  :deep(.el-tabs__nav-scroll) {
    height: 100%;
    overflow-y: auto;
    overflow-x: hidden;
    
    &::-webkit-scrollbar {
      width: 4px;
    }
    &::-webkit-scrollbar-thumb {
      background: #cbd5e1;
      border-radius: 2px;
    }
  }
  
  :deep(.el-tabs__content) {
    min-height: 300px;
  }
}

/**
 * tabs 模式外层布局：
 * - top：导航在上、内容在下
 * - left/right：导航与内容左右并排，右侧内容区独立滚动
 * 避免 nav-only 拆分后内容落到下方，再被工作台 overflow:hidden 裁切。
 * 内层滚动由 .shared-relate-content 承担，勿对子组件强制 overflow:visible。
 */
.relate-tabs-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;

  &.is-left,
  &.is-right {
    flex-direction: row;
    align-items: stretch;
  }
}

/* 仅导航页签：隐藏空 pane 内容区，真实内容在 .shared-relate-content */
.nav-only-tabs {
  flex: 0 0 auto;
  height: auto;

  :deep(.el-tabs__content) {
    display: none;
    min-height: 0;
  }

  :deep(.el-tabs__header) {
    margin-bottom: 12px;
  }
}

.relate-tabs-layout.is-left .nav-only-tabs,
.relate-tabs-layout.is-right .nav-only-tabs {
  height: 100%;
  max-height: 100%;
  align-self: stretch;

  :deep(.el-tabs__header) {
    margin-bottom: 0;
    height: 100%;
  }

  :deep(.el-tabs__nav-wrap),
  :deep(.el-tabs__nav-scroll) {
    height: 100%;
  }
}

.relate-tabs-layout.is-left .nav-only-tabs {
  :deep(.el-tabs__header) {
    margin-right: 0;
  }
}

.relate-tabs-layout.is-right {
  flex-direction: row-reverse;

  .nav-only-tabs :deep(.el-tabs__header) {
    margin-left: 0;
  }
}

/* 高级手风琴折叠面板样式 */
.custom-collapse {
  border: none;
  background: transparent;
  flex: 1;
  height: 100%;
  min-height: 0;
  overflow-y: auto;
  
  :deep(.el-collapse-item) {
    margin-bottom: 12px;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    background: #ffffff;
    overflow: visible;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.02);
    
    &:hover {
      border-color: #cbd5e1;
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
    }
    
    &.is-active {
      border-color: #bee3f8;
      box-shadow: 0 4px 20px rgba(49, 130, 206, 0.05);
    }
  }
  
  :deep(.el-collapse-item__header) {
    height: 52px;
    line-height: 52px;
    padding: 0 16px;
    font-size: 15px;
    font-weight: 600;
    color: #2d3748;
    background: #f8fafc;
    border-bottom: 1px solid transparent;
    transition: all 0.3s;
    
    &.is-active {
      background: #f0f7ff;
      color: #2b6cb0;
      border-bottom: 1px solid #ebf8ff;
    }
  }
  
  :deep(.el-collapse-item__wrap) {
    border-bottom: none;
    background: #ffffff;
  }
  
  :deep(.el-collapse-item__content) {
    padding: 16px;
  }
  
  .collapse-item-title {
    font-weight: 600;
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

.shared-relate-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
}

/* compact 列表：由外层 .shared-relate-content 滚动 */
.shared-relate-content,
.relate-list-wrapper {
  :deep(.layout-compact .lc-list-main) {
    flex: none;
    height: auto;
  }

  :deep(.layout-compact .lc-list-layout) {
    height: auto;
  }

  :deep(.layout-compact .lc-tree-aside) {
    height: auto;
    max-height: 280px;
  }
}

.relate-single-form-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.relate-list-wrapper {
  border-radius: 8px;
  overflow: visible;
  border: 1px solid #e2e8f0;
  min-height: 0;
}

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

.tab-label-content {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  
  .tab-icon {
    font-size: 16px;
    margin-top: 1px;
  }
}

.collapse-title-content {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  
  .collapse-icon {
    font-size: 16px;
    color: #3182ce;
  }
}
</style>
