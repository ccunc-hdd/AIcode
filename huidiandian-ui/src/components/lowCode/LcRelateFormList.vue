<template>
  <div class="lc-relate-form-list-container" :class="[{ 'is-nav-top': useTopNav }, customClass]" :style="customStyle" v-loading="loading">
    <div v-if="fieldConfigs.length > 0" class="relate-split-layout" :class="{ 'is-nav-top': useTopNav }">
      <!-- 嵌套/顶部：横向菜单；≤5 或未配 customGroups 时扁平，否则分组 -->
      <aside v-if="useTopNav" class="relate-nav-panel relate-nav-panel--top">
        <el-menu
          v-if="activeTab"
          :key="`top-menu-${currentMainId || 'new'}-${fieldConfigs.length}-${useGroupedNav}`"
          class="relate-top-menu"
          mode="horizontal"
          menu-trigger="click"
          :ellipsis="false"
          :default-active="activeTab"
          @select="selectNavField"
          @open="onTopNavGroupOpen"
        >
          <template v-if="useGroupedNav">
            <el-sub-menu v-for="group in navGroups" :key="group.key" :index="group.key">
              <template #title>
                <el-icon class="relate-top-menu-icon"><component :is="getGroupIcon(group)" /></el-icon>
                <span>{{ group.label }}</span>
              </template>
              <el-menu-item
                v-for="field in group.fields"
                :key="field.columnName"
                :index="field.columnName"
                @click="selectNavField(field.columnName)"
              >
                <el-icon class="relate-top-menu-icon"><component :is="getFieldIcon(field)" /></el-icon>
                <span>{{ getFieldLabel(field) }}</span>
              </el-menu-item>
            </el-sub-menu>
          </template>
          <template v-else>
            <el-menu-item
              v-for="field in flatNavFields"
              :key="field.columnName"
              :index="field.columnName"
              @click="selectNavField(field.columnName)"
            >
              <el-icon class="relate-top-menu-icon"><component :is="getFieldIcon(field)" /></el-icon>
              <span>{{ getFieldLabel(field) }}</span>
            </el-menu-item>
          </template>
        </el-menu>
      </aside>

      <!-- 顶层：左侧导航；≤5 扁平列表，>5 或已配 customGroups 时分组 -->
      <aside v-else class="relate-nav-panel">
        <div class="relate-nav-header">模块导航</div>
        <div class="relate-nav-scroll">
          <template v-if="useGroupedNav">
            <div v-for="group in navGroups" :key="group.key" class="relate-nav-group">
              <div
                class="relate-nav-group-title"
                :class="{ 'is-expanded': isGroupExpanded(group.key) }"
                @click="toggleNavGroup(group.key)"
              >
                <el-icon class="relate-nav-group-icon"><component :is="getGroupIcon(group)" /></el-icon>
                <span class="relate-nav-group-label">{{ group.label }}</span>
                <el-icon class="relate-nav-group-arrow"><ArrowDown /></el-icon>
              </div>
              <div v-show="isGroupExpanded(group.key)" class="relate-nav-group-body">
                <div
                  v-for="field in group.fields"
                  :key="field.columnName"
                  class="relate-nav-item"
                  :class="{ 'is-active': activeTab === field.columnName }"
                  @click="selectNavField(field.columnName)"
                >
                  <div class="relate-nav-item-left">
                    <el-icon class="relate-nav-item-icon"><component :is="getFieldIcon(field)" /></el-icon>
                    <span class="relate-nav-item-text">{{ getFieldLabel(field) }}</span>
                  </div>
                  <div class="relate-nav-item-right">
                    <el-tag v-if="getModuleStatus(field.columnName) === 'saved'" type="success" size="small" effect="plain">已保存</el-tag>
                    <el-tag v-else type="info" size="small" effect="plain">未填写</el-tag>
                  </div>
                </div>
              </div>
            </div>
          </template>
          <div v-else class="relate-nav-flat">
            <div
              v-for="field in flatNavFields"
              :key="field.columnName"
              class="relate-nav-item"
              :class="{ 'is-active': activeTab === field.columnName }"
              @click="selectNavField(field.columnName)"
            >
              <div class="relate-nav-item-left">
                <el-icon class="relate-nav-item-icon"><component :is="getFieldIcon(field)" /></el-icon>
                <span class="relate-nav-item-text">{{ getFieldLabel(field) }}</span>
              </div>
              <div class="relate-nav-item-right">
                <el-tag v-if="getModuleStatus(field.columnName) === 'saved'" type="success" size="small" effect="plain">已保存</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">未填写</el-tag>
              </div>
            </div>
          </div>
        </div>
      </aside>

      <section class="relate-content-panel">
        <div v-if="activeField" class="relate-content-header">
          <div class="relate-content-title-wrap">
            <span class="relate-content-eyebrow">当前模块</span>
            <h3 class="relate-content-title">{{ getFieldLabel(activeField) }}</h3>
          </div>
        </div>
        <div v-if="activeField" :key="activeTab" class="tab-content-pane shared-relate-content">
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
              :show-search="true"
              :show-toolbar="showListToolbar"
              :show-operations="showListOperations"
              :toolbar-buttons="listToolbarButtons"
              :row-buttons="listRowButtons"
              :extra-form-data="extraFormDataForField(activeField)"
              layout-mode="compact"
              :view-type="viewType"
              :show-pagination="true"
            />
          </div>
        </div>
      </section>
    </div>

    <div v-else-if="!loading && fieldConfigs.length === 0" class="empty-wrapper">
      <el-empty description="暂无关联表单配置" />
    </div>
  </div>
</template>

<script setup name="LcRelateFormList">
import { ref, computed, watch, onMounted, nextTick, provide, inject } from 'vue';
import useMetadataStore from '@/store/modules/metadata';
import request from '@/utils/request';
import { getRelateFields } from '@/api/lowCode/model';

/** 嵌套深度：外层 provide，内层 inject 后自动改为顶部导航 */
const RELATE_FORM_LIST_NEST_KEY = 'lcRelateFormListNestDepth';

const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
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
  },
  /**
   * 自定义导航分组（不解码组件时由页面显式传入）。
   * 有有效项时优先按此分组；未传且相关字段 ≤5 时不显示分组头。
   * 例：[{ key: 'g1', label: '基础信息', icon: 'Star', fields: ['related_a', 'related_b'] }]
   */
  customGroups: {
    type: Array,
    default: () => []
  },
  /**
   * 分组导航位置：
   * - auto：嵌套在另一层 lc-relate-form-list 内时自动置顶，否则左侧
   * - side：强制左侧
   * - top：强制上方
   */
  navPosition: {
    type: String,
    default: 'auto',
    validator: (value) => ['auto', 'side', 'top'].includes(value)
  },
  /** 初始激活的关联字段名（columnName） */
  defaultActiveField: {
    type: String,
    default: ''
  }
});

const emit = defineEmits(['update:modelValue', 'change']);

const parentNestDepth = inject(RELATE_FORM_LIST_NEST_KEY, 0);
const nestDepth = parentNestDepth + 1;
provide(RELATE_FORM_LIST_NEST_KEY, nestDepth);

/** 嵌套实例默认顶部导航，避免左右双栏挤占 */
const useTopNav = computed(() => {
  if (props.navPosition === 'top') return true;
  if (props.navPosition === 'side') return false;
  return parentNestDepth > 0;
});

const metadataStore = useMetadataStore();
const appId = computed(() => sessionStorage.getItem('App-Id'));

// 当前激活的关联字段
const activeTab = ref('');
const loading = ref(false);

/** 自动分组阈值：超过该数量才显示分组（未配置 customGroups 时） */
const NAV_GROUP_SIZE = 5;
/** 已展开的分组 key，如 group_1 */
const expandedGroupKeys = ref([]);

// 保存每个相关字段在中间表中的 relateIds 数组
const relateIdsMap = ref({});
/** 模块完成状态（与 relateIdsMap 分开存，用普通对象避免跨 const 箭头闭包触发 TDZ） */
const moduleStatusBag = Object.create(null);

function getModuleStatus(columnName) {
  if (!columnName) return 'unsaved';
  if (moduleStatusBag[columnName]) return moduleStatusBag[columnName];
  const ids = relateIdsMap.value[columnName];
  return ids && ids.length > 0 ? 'saved' : 'unsaved';
}

function updateModuleStatus(columnName, status) {
  if (!columnName) return;
  moduleStatusBag[columnName] = status === 'saved' ? 'saved' : 'unsaved';
}

// 字段配置列表
const fieldConfigs = ref([]);

// 实际的主记录 ID，支持 props.id 和 props.mainId
const currentMainId = computed(() => props.id || props.mainId);

/** 规范化后的自定义分组（过滤空 fields） */
const normalizedCustomGroups = computed(() => {
  if (!Array.isArray(props.customGroups)) return [];
  return props.customGroups.filter(g => g && Array.isArray(g.fields) && g.fields.length > 0);
});

/** 是否展示分组头：有自定义分组，或相关字段超过 5 个 */
const useGroupedNav = computed(() => {
  if (normalizedCustomGroups.value.length > 0) return true;
  return (fieldConfigs.value || []).length > NAV_GROUP_SIZE;
});

/** 扁平导航字段列表（不分组时使用） */
const flatNavFields = computed(() => fieldConfigs.value || []);

/**
 * 导航分组：
 * 1) customGroups 优先
 * 2) 字段 ≤5：单组扁平（模板不渲染分组头）
 * 3) 字段 >5：每 5 条自动分组
 */
const navGroups = computed(() => {
  const list = fieldConfigs.value || [];
  const byName = new Map(list.map(f => [f.columnName, f]));
  const custom = normalizedCustomGroups.value;

  if (custom.length > 0) {
    return custom
      .map((g, i) => {
        const fields = g.fields
          .map(name => byName.get(String(name).trim()))
          .filter(Boolean);
        return {
          key: String(g.key || `group_${i + 1}`),
          label: g.label || `分组${i + 1}`,
          icon: g.icon,
          fields
        };
      })
      .filter(g => g.fields.length > 0);
  }

  if (list.length <= NAV_GROUP_SIZE) {
    return [{ key: 'group_all', label: '模块导航', fields: list }];
  }

  const groups = [];
  for (let i = 0; i < list.length; i += NAV_GROUP_SIZE) {
    const index = Math.floor(i / NAV_GROUP_SIZE) + 1;
    groups.push({
      key: `group_${index}`,
      label: `分组${index}`,
      fields: list.slice(i, i + NAV_GROUP_SIZE)
    });
  }
  return groups;
});

const isGroupExpanded = (key) => expandedGroupKeys.value.includes(key);

const toggleNavGroup = (key) => {
  if (expandedGroupKeys.value.includes(key)) {
    expandedGroupKeys.value = expandedGroupKeys.value.filter(k => k !== key);
  } else {
    expandedGroupKeys.value = [...expandedGroupKeys.value, key];
  }
};

/** 切换关联模块（侧栏点击 / 顶部 el-menu @select） */
const selectNavField = (index) => {
  const name = String(index || '').trim();
  if (!name || name === '[object MouseEvent]' || name === '[object PointerEvent]') return;
  // 顶栏点到分组 index 时，切到该组当前字段或首个字段
  if (name.startsWith('group_')) {
    onTopNavGroupOpen(name);
    return;
  }
  if (activeTab.value === name) return;
  activeTab.value = name;
  ensureGroupExpandedForField(name);
  emit('change', name);
};

/** 顶栏点击分组：切到该组第一个字段，保证下方内容跟着变 */
const onTopNavGroupOpen = (index) => {
  const key = String(index || '').trim();
  if (!key.startsWith('group_')) return;
  const group = navGroups.value.find(g => g.key === key);
  if (!group || !group.fields || !group.fields.length) return;
  const first = String(group.fields[0].columnName || '').trim();
  if (!first) return;
  ensureGroupExpandedForField(first);
  if (activeTab.value === first) return;
  activeTab.value = first;
  emit('change', first);
};

/** 确保包含指定字段的分组处于展开状态 */
const ensureGroupExpandedForField = (columnName) => {
  if (!columnName) return;
  const hit = navGroups.value.find(g => g.fields.some(f => f.columnName === columnName));
  if (hit && !expandedGroupKeys.value.includes(hit.key)) {
    expandedGroupKeys.value = [...expandedGroupKeys.value, hit.key];
  }
};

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

// 判断是否真正一对一（后端 selectLimit 可能是数字或字符串 "1"）
const isOneToOne = (field) => {
  return Number(field && field.selectLimit) === 1;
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

const GROUP_ICONS = ['Star', 'Flag', 'Collection', 'Menu'];
const ITEM_ICONS = ['Document', 'Notebook', 'List', 'Tickets', 'Search', 'DataAnalysis'];

const getGroupIcon = (group) => {
  if (group && group.icon) return group.icon;
  const idx = navGroups.value.findIndex(g => g.key === group.key);
  return GROUP_ICONS[(idx < 0 ? 0 : idx) % GROUP_ICONS.length];
};

const getFieldIcon = (field) => {
  const custom = props.customLabels[field.columnName];
  if (custom && typeof custom === 'object' && custom.icon) {
    return custom.icon;
  }
  const idx = fieldConfigs.value.findIndex(f => f.columnName === field.columnName);
  return ITEM_ICONS[(idx < 0 ? 0 : idx) % ITEM_ICONS.length];
};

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

const activeFormMode = computed(() => (activeFormId.value ? 'edit' : 'add'));

const formInstanceKey = computed(() => {
  if (!activeField.value) return 'form';
  return `form_${activeField.value.columnName}_${activeFormMode.value}_${activeFormId.value ?? 'new'}`;
});

// 1. 初始化，加载字段配置
async function initConfigs() {
  // 解包后 onMounted 在页面级触发，嵌套实例 tableName 可能尚未就绪；空表名勿请求
  const tableName = String(props.tableName || '').trim();
  if (!tableName) {
    return;
  }

  loading.value = true;
  let configs = [];
  
  try {
    const res = await getRelateFields(tableName);
    if (res.code === 200 && res.data) {
      const allRelateColumns = Array.isArray(res.data) ? res.data : [];
      const relateColumns = targetFields.value.length > 0
        ? allRelateColumns.filter(c => targetFields.value.includes(c.columnName))
        : allRelateColumns;

      // 按 sortOrder 排序
      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      
      for (const col of relateColumns) {
        const cacheKey = `${appId.value || 'master'}:${tableName}:${col.columnName}`;
        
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
    console.error(`加载表 [${tableName}] 的相关字段定义失败:`, e);
  }

  fieldConfigs.value = configs;
  nextTick(() => {
    if (configs.length > 0) {
      const preferred = props.defaultActiveField && configs.some(c => c.columnName === props.defaultActiveField)
        ? props.defaultActiveField
        : null;
      const hasActiveTab = configs.some(c => c.columnName === activeTab.value);
      if (preferred) {
        activeTab.value = preferred;
      } else if (!hasActiveTab) {
        activeTab.value = configs[0].columnName;
      }
      ensureGroupExpandedForField(activeTab.value || configs[0].columnName);
    } else {
      activeTab.value = '';
      expandedGroupKeys.value = [];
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
        updateModuleStatus(fieldName, relateIdsMap.value[fieldName].length > 0 ? 'saved' : 'unsaved');
      } else {
        relateIdsMap.value[fieldName] = [];
        updateModuleStatus(fieldName, 'unsaved');
      }
    } catch (e) {
      console.error(`请求字段 [${fieldName}] 关系数据异常:`, e);
      relateIdsMap.value[fieldName] = [];
      updateModuleStatus(fieldName, 'unsaved');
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
        updateModuleStatus(fieldName, relateIdsMap.value[fieldName].length > 0 ? 'saved' : 'unsaved');
      });
    } else {
      fieldNames.forEach(fieldName => {
        relateIdsMap.value[fieldName] = [];
        updateModuleStatus(fieldName, 'unsaved');
      });
    }
  } catch (e) {
    console.error(`批量请求关系数据异常:`, e);
    fieldNames.forEach(fieldName => {
      relateIdsMap.value[fieldName] = [];
      updateModuleStatus(fieldName, 'unsaved');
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
    
    // 切换主 ID 时，重置并激活指定或首个关联页签
    nextTick(() => {
      const preferred = props.defaultActiveField && fieldConfigs.value.some(c => c.columnName === props.defaultActiveField)
        ? props.defaultActiveField
        : fieldConfigs.value[0].columnName;
      activeTab.value = preferred;
      ensureGroupExpandedForField(activeTab.value);
    });
  }
});

// 嵌套在解包后的 lc-form 内时，tableName 可能晚于挂载才就绪/切换
watch(() => props.tableName, (tn, prev) => {
  if (!tn || tn === prev) return;
  initConfigs();
});

watch(activeTab, (name) => {
  ensureGroupExpandedForField(name);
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
  padding: 0;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.relate-split-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: row;
  align-items: stretch;
  gap: 0;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);

  &.is-nav-top {
    flex-direction: column;
    /* 保持 overflow:hidden 以建立 flex 高度约束；子菜单 popper 默认 teleport 到 body，不会被裁切 */
    overflow: hidden;
  }
}

.relate-nav-panel {
  flex: 0 0 300px;
  width: 300px;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  border-right: 1px solid var(--el-border-color-lighter, #ebeef5);
}

.relate-nav-panel--top {
  flex: 0 0 auto;
  width: 100%;
  border-right: none;
  border-bottom: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: #fff;
  overflow: visible;
}

.relate-top-menu {
  width: 100%;
  border-bottom: none !important;
  background: transparent;
  overflow-x: auto;
  overflow-y: hidden;

  :deep(> .el-sub-menu) {
    margin: 0 6px;
  }

  :deep(.el-sub-menu__title),
  :deep(.el-menu-item) {
    height: 44px;
    line-height: 44px;
    padding: 0 18px;
  }

  /* 横向子菜单箭头默认 absolute，项多时易被挤没；改为文档流显示 */
  :deep(.el-sub-menu .el-sub-menu__icon-arrow) {
    position: static !important;
    margin-left: 6px;
    margin-top: 0 !important;
    display: inline-block !important;
    vertical-align: middle;
    color: #909399;
  }

  :deep(.el-sub-menu.is-active .el-sub-menu__title),
  :deep(.el-menu-item.is-active) {
    color: var(--el-color-primary) !important;
    border-bottom-color: var(--el-color-primary) !important;
  }

  :deep(.el-sub-menu.is-active .el-sub-menu__icon-arrow) {
    color: var(--el-color-primary);
  }
}

.relate-top-menu-icon {
  margin-right: 6px;
  vertical-align: middle;
}

.relate-nav-header {
  flex-shrink: 0;
  padding: 16px 16px 10px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: #909399;
  text-transform: none;
}

.relate-nav-scroll {
  flex: 1;
  min-height: 0;
  padding: 0 12px 14px;
  overflow-y: auto;
  overflow-x: hidden;

  &::-webkit-scrollbar {
    width: 4px;
  }
  &::-webkit-scrollbar-thumb {
    background: #c0c4cc;
    border-radius: 2px;
  }
}

.relate-nav-group {
  margin-bottom: 10px;

  &:last-child {
    margin-bottom: 0;
  }
}

.relate-nav-flat {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.relate-nav-group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 6px;
  border: 1px solid #b3d8ff;
  background: #ecf5ff;
  box-shadow: 0 1px 2px rgba(64, 158, 255, 0.08);
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  cursor: pointer;
  user-select: none;
  transition: border-color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease;

  &:hover {
    border-color: var(--el-color-primary);
    box-shadow: 0 2px 6px rgba(64, 158, 255, 0.12);
  }

  &.is-expanded {
    .relate-nav-group-arrow {
      transform: rotate(0deg);
    }
  }
}

.relate-nav-group-icon {
  flex-shrink: 0;
  font-size: 16px;
  color: var(--el-color-primary);
}

.relate-nav-group-label {
  flex: 1;
  min-width: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.relate-nav-group-arrow {
  flex-shrink: 0;
  font-size: 12px;
  color: #909399;
  transform: rotate(-90deg);
  transition: transform 0.2s ease;
}

.relate-nav-group-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 8px;
  padding-left: 16px;
}

.relate-nav-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  background: #fff;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
  font-size: 13px;
  font-weight: 400;
  color: #606266;
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;

  &:hover {
    color: #303133;
    border-color: #c0c4cc;
    background: #fafbfc;
  }

  &.is-active {
    color: var(--el-color-primary);
    font-weight: 500;
    background: #ecf5ff;
    border-color: var(--el-color-primary);
    box-shadow: 0 2px 6px rgba(64, 158, 255, 0.15);

    .relate-nav-item-icon {
      color: var(--el-color-primary);
    }
  }
}

.relate-nav-item-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.relate-nav-item-right {
  flex-shrink: 0;
}

.relate-nav-item-icon {
  flex-shrink: 0;
  font-size: 15px;
  color: #909399;
  transition: color 0.2s ease;
}

.relate-nav-item-text {
  flex: 1;
  min-width: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.relate-content-panel {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
}

/* 顶部导航：内容区必须占满剩余高度，否则切换菜单后表单看起来「没变化」（高度坍成 0） */
.relate-split-layout.is-nav-top .relate-content-panel {
  flex: 1 1 auto;
  min-height: 240px;
  overflow: hidden;
}

.relate-split-layout.is-nav-top .shared-relate-content {
  flex: 1 1 auto;
  min-height: 180px;
}

.relate-content-header {
  flex-shrink: 0;
  padding: 16px 24px 12px;
  border-bottom: 1px solid var(--el-border-color-extra-light, #f2f6fc);
}

.relate-content-title-wrap {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.relate-content-eyebrow {
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 0.04em;
}

.relate-content-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.35;
}

.tab-content-pane {
  min-height: 150px;
}

.shared-relate-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  height: 100%;
  padding: 16px 24px 20px;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
  box-sizing: border-box;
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
  gap: 4px;

  :deep(.lc-form-wrapper) {
    padding: 0;
  }

  :deep(.layout-compact .form-footer-actions) {
    margin-top: 8px;
    padding-top: 16px;
    border-top: 1px solid var(--el-border-color-extra-light, #f2f6fc);
    justify-content: flex-end;
    gap: 10px;
  }
}

.relate-list-wrapper {
  border-radius: 10px;
  overflow: visible;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: #fafbfc;
  min-height: 0;
  padding: 4px;
}

.animate-fade-in {
  animation: relateFadeIn 0.28s ease-out;
}

@keyframes relateFadeIn {
  from {
    opacity: 0;
    transform: translateY(4px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.empty-wrapper {
  padding: 48px 0;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px dashed #cbd5e1;
  display: flex;
  justify-content: center;
  align-items: center;
}
</style>
