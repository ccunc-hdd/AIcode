<template>
  <div class="workbench-root">
    <!-- NATIVE_BLOCK: header_bar -->
    <div class="header-bar">
      <div class="header-left">
        <el-descriptions :column="4" border size="small">
          <el-descriptions-item label="报送名称">
            <span class="header-title">{{ reportInfo.title || '--' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="报送年度">{{ reportInfo.reportyear || '--' }}</el-descriptions-item>
          <el-descriptions-item label="报送类型">{{ reportInfo.infotype || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机构名称">{{ reportInfo.jgmc || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机构代码">{{ reportInfo.orgcode || '--' }}</el-descriptions-item>
          <el-descriptions-item label="提交状态">
            <el-tag :type="reportInfo.submit_status === '已提交' ? 'success' : 'info'">
              {{ reportInfo.submit_status || '未提交' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="报送完成进度">{{ reportInfo.progress || '--' }}</el-descriptions-item>
          <el-descriptions-item label="修改时间">{{ reportInfo.modifydate || '--' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <div class="header-right">
        <!-- LC_BLOCK: header_bar_export -->
        <div ref="lc_lcbutton_1" class="lc_lcbutton-wrapper lc_lcbutton_1-wrapper">
          <el-button
            :type="lc_lcbutton_1_prop_type"
            :icon="lc_lcbutton_1_iconComponent"
            :plain="lc_lcbutton_1_prop_plain"
            :round="lc_lcbutton_1_prop_round"
            :circle="lc_lcbutton_1_prop_circle"
            :size="lc_lcbutton_1_prop_size"
            :disabled="lc_lcbutton_1_prop_disabled"
            :loading="lc_lcbutton_1_prop_loading"
            :autofocus="lc_lcbutton_1_prop_autofocus"
            :native-type="lc_lcbutton_1_prop_nativeType"
            class="lc-button"
            @click="lc_lcbutton_1_handleClick"
          >
            <slot>{{ lc_lcbutton_1_prop_name }}</slot>
          </el-button>
        </div>
        <!-- /LC_BLOCK -->
      </div>
    </div>
    <!-- /NATIVE_BLOCK -->

    <!-- LC_BLOCK: main_content -->
    <div class="main-content">
      <div ref="lc_lcrelateformlist_1" class="lc_lcrelateformlist-wrapper lc_lcrelateformlist_1-wrapper">
        <div class="lc-relate-form-list-container" v-loading="lc_lcrelateformlist_1_loading">
          <!-- 手风琴/折叠面板风格（统一使用 collapse 模式） -->
          <el-collapse
            v-if="lc_lcrelateformlist_1_fieldConfigs.length > 0"
            v-model="lc_lcrelateformlist_1_activeNames"
            :accordion="lc_lcrelateformlist_1_prop_accordion"
            class="custom-collapse"
          >
            <el-collapse-item
              v-for="field in lc_lcrelateformlist_1_fieldConfigs"
              :key="field.columnName"
              :name="field.columnName"
            >
              <template #title>
                <span class="collapse-item-title">{{ lc_lcrelateformlist_1_getFieldLabel(field) }}</span>
              </template>
              <div class="tab-content-pane">
                <template v-if="lc_lcrelateformlist_1_isOneToOne(field)">
                  <div v-if="lc_lcrelateformlist_1_getRelateIds(field.columnName).length > 0" class="relate-single-form-wrapper animate-fade-in">
                    <lc-form
                      :key="`form_${field.columnName}_${lc_lcrelateformlist_1_getRelateIds(field.columnName)[0]}`"
                      :table-name="field.relate"
                      :id="lc_lcrelateformlist_1_getRelateIds(field.columnName)[0]"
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
                      :extra-data="lc_lcrelateformlist_1_extraFormDataForField(field)"
                    />
                  </div>
                </template>
                <div v-else class="relate-list-wrapper animate-fade-in">
                  <lc-list
                    :key="`list_${field.columnName}`"
                    :table-name="field.relate"
                    :custom-columns="field.subColumns ? field.subColumns.filter(c => c.isList === 1) : null"
                    :default-query-params="{
                      relateMainTable: lc_lcrelateformlist_1_prop_tableName,
                      relateMainId: lc_lcrelateformlist_1_currentMainId,
                      relateFieldName: field.columnName
                    }"
                    :show-toolbar="lc_lcrelateformlist_1_prop_showListToolbar"
                    :show-operations="lc_lcrelateformlist_1_prop_showListOperations"
                    :toolbar-buttons="lc_lcrelateformlist_1_prop_listToolbarButtons"
                    :row-buttons="lc_lcrelateformlist_1_prop_listRowButtons"
                    :extra-form-data="lc_lcrelateformlist_1_extraFormDataForField(field)"
                    layout-mode="compact"
                    :view-type="lc_lcrelateformlist_1_prop_viewType"
                    :show-pagination="lc_lcrelateformlist_1_getRelateIds(field.columnName).length > 10"
                  />
                </div>
              </div>
            </el-collapse-item>
          </el-collapse>

          <!-- 无配置时占位 -->
          <div v-else class="empty-wrapper">
            <el-empty description="暂无关联表单配置" />
          </div>
        </div>
      </div>
    </div>
    <!-- /LC_BLOCK -->
  </div>
</template>

<script setup>
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { ref, computed, onMounted, watch, nextTick, unref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRelateFields } from '@/api/lowCode/model'

function __unpackNormalizeProp(propName, val) {
  const v = unref(val);
  if (v == null || v === '') return v;
  if (propName === 'id') {
    if (typeof v === 'object') return v.id ?? v.recordId ?? '';
    return v;
  }
  if (propName === 'mode') {
    if (typeof v === 'object') return String(v.mode ?? v.value ?? 'add');
    return String(v);
  }
  return v;
}

const props = defineProps({
  id: {
    type: [String, Number],
    default: undefined
  }
});
const route = useRoute();
const activeId = computed(() => props.id || route.query.id || route.params.id || null);
const reportInfo = ref({});

const loadReportInfo = async () => {
  if (!activeId.value) return;
  try {
    const res = await request({
      url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      reportInfo.value = res.data;
    }
  } catch (error) {
    console.error('加载报送基本信息失败:', error);
  }
};

// --- 解包自 lc-button 实例 1 ---
const lc_lcbutton_1_prop_name = ref("导出")
const lc_lcbutton_1_prop_link = ref('')
const lc_lcbutton_1_prop_type = ref("primary")
const lc_lcbutton_1_prop_icon = ref("Download")
const lc_lcbutton_1_prop_plain = ref(false)
const lc_lcbutton_1_prop_round = ref(false)
const lc_lcbutton_1_prop_circle = ref(false)
const lc_lcbutton_1_prop_size = ref('')
const lc_lcbutton_1_prop_disabled = ref(false)
const lc_lcbutton_1_prop_loading = ref(false)
const lc_lcbutton_1_prop_autofocus = ref(false)
const lc_lcbutton_1_prop_nativeType = ref('button')
const lc_lcbutton_1_router = useRouter();
const lc_lcbutton_1_iconComponent = computed(() => {
  if (!lc_lcbutton_1_prop_icon.value) return undefined;
  const iconName = lc_lcbutton_1_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
  return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_1_prop_icon.value];
});
const lc_lcbutton_1_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};

const handleExport = async () => {
  if (!activeId.value) {
    ElMessage.warning('无法获取当前报送信息');
    return;
  }
  try {
    await ElMessageBox.confirm('确认导出当前报送的全部模块数据？', '导出确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    });
    const res = await request({
      url: '/lowCode/data/lc_jcxxtbjd/export/' + activeId.value,
      method: 'get',
      responseType: 'blob'
    });
    if (res) {
      const url = window.URL.createObjectURL(new Blob([res]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `报送数据_${reportInfo.value.title || '导出'}.xlsx`);
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
      ElMessage.success('导出成功');
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('导出失败:', error);
      ElMessage.error('导出失败，请稍后重试');
    }
  }
};

const lc_lcbutton_1_handleClick = event => {
  if (lc_lcbutton_1_prop_link.value) {
    const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_1_prop_link.value);
    if (isExternal) {
      window.open(lc_lcbutton_1_prop_link.value, '_blank');
    } else {
      lc_lcbutton_1_router.push(lc_lcbutton_1_getRoutePath(lc_lcbutton_1_prop_link.value));
    }
  } else {
    handleExport();
  }
};

// --- 解包自 lc-relate-form-list 实例 1 ---
const lc_lcrelateformlist_1_prop_tableName = ref("lc_jcxxtbjd")
const lc_lcrelateformlist_1_prop_id = computed(() => __unpackNormalizeProp("id", activeId))
const lc_lcrelateformlist_1_prop_mainId = ref(null)
const lc_lcrelateformlist_1_prop_modelValue = ref('')
const lc_lcrelateformlist_1_prop_relateFields = ref('')
const lc_lcrelateformlist_1_prop_tabPosition = ref("left")
const lc_lcrelateformlist_1_prop_tabType = ref('')
const lc_lcrelateformlist_1_prop_alwaysShowTab = ref(false)
const lc_lcrelateformlist_1_prop_displayMode = ref('collapse')
const lc_lcrelateformlist_1_prop_accordion = ref(true)
const lc_lcrelateformlist_1_prop_showListToolbar = ref(true)
const lc_lcrelateformlist_1_prop_showListOperations = ref(true)
const lc_lcrelateformlist_1_prop_listToolbarButtons = ref((() => ['add', 'edit', 'copy', 'batchDelete'])())
const lc_lcrelateformlist_1_prop_listRowButtons = ref((() => ['view', 'edit', 'delete'])())
const lc_lcrelateformlist_1_prop_viewType = ref('card')
const lc_lcrelateformlist_1_prop_customLabels = ref((() => ({}))())
const lc_lcrelateformlist_1_metadataStore = useMetadataStore();
const lc_lcrelateformlist_1_appId = computed(() => sessionStorage.getItem('App-Id'));

const lc_lcrelateformlist_1_activeNames = ref([]);
const lc_lcrelateformlist_1_loading = ref(false);
const lc_lcrelateformlist_1_relateIdsMap = ref({});
const lc_lcrelateformlist_1_fieldConfigs = ref([]);

const lc_lcrelateformlist_1_currentMainId = computed(() => lc_lcrelateformlist_1_prop_id.value || lc_lcrelateformlist_1_prop_mainId.value);

const lc_lcrelateformlist_1_targetFields = computed(() => {
  if (!lc_lcrelateformlist_1_prop_relateFields.value) return [];
  if (Array.isArray(lc_lcrelateformlist_1_prop_relateFields.value)) {
    return lc_lcrelateformlist_1_prop_relateFields.value.map(f => String(f).trim()).filter(Boolean);
  }
  if (typeof lc_lcrelateformlist_1_prop_relateFields.value === 'string') {
    return lc_lcrelateformlist_1_prop_relateFields.value.split(',').map(f => f.trim()).filter(Boolean);
  }
  return [];
});

const lc_lcrelateformlist_1_getRelateIds = fieldName => {
  return lc_lcrelateformlist_1_relateIdsMap.value[fieldName] || [];
};

const lc_lcrelateformlist_1_isOneToOne = field => {
  return field.selectLimit === 1 && lc_lcrelateformlist_1_getRelateIds(field.columnName).length <= 1;
};

const lc_lcrelateformlist_1_extraFormDataForField = field => {
  if (!lc_lcrelateformlist_1_currentMainId.value) return {};
  return {
    _relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
    _relateMainId: lc_lcrelateformlist_1_currentMainId.value,
    _relateFieldName: field.columnName
  };
};

const lc_lcrelateformlist_1_getFieldLabel = field => {
  const custom = lc_lcrelateformlist_1_prop_customLabels.value[field.columnName];
  if (custom) {
    if (typeof custom === 'string') return custom;
    if (typeof custom === 'object' && custom.label) return custom.label;
  }
  return field.columnComment || field.columnName;
};

async function lc_lcrelateformlist_1_initConfigs() {
  lc_lcrelateformlist_1_loading.value = true;
  let configs = [];
  try {
    const res = await getRelateFields(lc_lcrelateformlist_1_prop_tableName.value);
    if (res.code === 200 && res.data) {
      const allRelateColumns = Array.isArray(res.data) ? res.data : [];
      const relateColumns = lc_lcrelateformlist_1_targetFields.value.length > 0 ? allRelateColumns.filter(c => lc_lcrelateformlist_1_targetFields.value.includes(c.columnName)) : allRelateColumns;

      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      for (const col of relateColumns) {
        const cacheKey = `${lc_lcrelateformlist_1_appId.value || 'master'}:${lc_lcrelateformlist_1_prop_tableName.value}:${col.columnName}`;

        if (col.fieldConfig) {
          lc_lcrelateformlist_1_metadataStore.configCache.set(cacheKey, col.fieldConfig);
        }

        if (col.relate && col.subColumns && col.subColumns.length > 0) {
          lc_lcrelateformlist_1_metadataStore.columnsCache.set(col.relate, col.subColumns);
        }

        const config = col.fieldConfig || lc_lcrelateformlist_1_metadataStore.configCache.get(cacheKey);
        const finalCol = config ? {
          ...config,
          ...col
        } : col;

        if (!finalCol.subColumns) {
          finalCol.subColumns = col.subColumns || [];
        }
        configs.push(finalCol);
      }
    }
  } catch (e) {
    console.error(`加载表 [${lc_lcrelateformlist_1_prop_tableName.value}] 的相关字段定义失败:`, e);
  }
  lc_lcrelateformlist_1_fieldConfigs.value = configs;
  nextTick(() => {
    if (configs.length > 0) {
      if (lc_lcrelateformlist_1_prop_accordion.value) {
        lc_lcrelateformlist_1_activeNames.value = configs[0].columnName;
      } else {
        lc_lcrelateformlist_1_activeNames.value = [configs[0].columnName];
      }
    } else {
      lc_lcrelateformlist_1_activeNames.value = lc_lcrelateformlist_1_prop_accordion.value ? '' : [];
    }
  });

  if (configs.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      await lc_lcrelateformlist_1_loadRelationsBatch(configs.map(c => c.columnName));
    } else {
      for (const config of configs) {
        await lc_lcrelateformlist_1_loadRelations(config.columnName);
      }
    }
  }
  lc_lcrelateformlist_1_loading.value = false;
}

async function lc_lcrelateformlist_1_loadRelations(fieldName) {
  if (lc_lcrelateformlist_1_currentMainId.value) {
    try {
      const res = await request({
        url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/${fieldName}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = res.data.map(item => item.relateId);
      } else {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      }
    } catch (e) {
      console.error(`请求字段 [${fieldName}] 关系数据异常:`, e);
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
    }
  } else {
    let val = lc_lcrelateformlist_1_prop_modelValue.value;
    let ids = [];
    if (Array.isArray(val)) {
      ids = val.map(item => typeof item === 'object' && item !== null ? item.id : item);
    } else if (typeof val === 'string' && val.length > 0) {
      ids = val.split(',').map(s => s.trim()).filter(Boolean);
    } else if (val !== null && val !== undefined && val !== '') {
      ids = [val];
    }
    lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = ids.map(id => {
      if (typeof id === 'string' && id.includes(':')) {
        return Number(id.split(':')[1]);
      }
      return Number(id);
    });
  }
}

async function lc_lcrelateformlist_1_loadRelationsBatch(fieldNames) {
  if (!lc_lcrelateformlist_1_currentMainId.value || !fieldNames || fieldNames.length === 0) return;
  try {
    const res = await request({
      url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/batch`,
      method: 'get',
      params: {
        fieldNames: fieldNames.join(',')
      }
    });
    if (res.code === 200 && res.data) {
      fieldNames.forEach(fieldName => {
        const relations = res.data[fieldName] || [];
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = relations.map(item => item.relateId);
      });
    } else {
      fieldNames.forEach(fieldName => {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      });
    }
  } catch (e) {
    console.error(`批量请求关系数据异常:`, e);
    fieldNames.forEach(fieldName => {
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
    });
  }
}

watch(() => lc_lcrelateformlist_1_currentMainId.value, () => {
  if (lc_lcrelateformlist_1_fieldConfigs.value.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      lc_lcrelateformlist_1_loadRelationsBatch(lc_lcrelateformlist_1_fieldConfigs.value.map(config => config.columnName));
    } else {
      lc_lcrelateformlist_1_fieldConfigs.value.forEach(config => {
        lc_lcrelateformlist_1_loadRelations(config.columnName);
      });
    }

    nextTick(() => {
      if (lc_lcrelateformlist_1_prop_accordion.value) {
        lc_lcrelateformlist_1_activeNames.value = lc_lcrelateformlist_1_fieldConfigs.value[0].columnName;
      } else {
        lc_lcrelateformlist_1_activeNames.value = [lc_lcrelateformlist_1_fieldConfigs.value[0].columnName];
      }
    });
  }
});

onMounted(() => {
  loadReportInfo();
  lc_lcrelateformlist_1_initConfigs();
});
</script>

<style scoped>
.workbench-root {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: #f5f7fa;
}

.header-bar {
  height: 80px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  padding: 0 20px;
  flex-shrink: 0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.header-left {
  flex: 1;
  overflow: hidden;
}

.header-left :deep(.el-descriptions) {
  --el-descriptions-item-bordered-label-background: #fafafa;
}

.header-left :deep(.el-descriptions__body) {
  display: flex;
  flex-wrap: wrap;
}

.header-left :deep(.el-descriptions__table) {
  table-layout: auto;
}

.header-title {
  font-weight: 700;
  font-size: 15px;
  color: #303133;
}

.header-right {
  flex-shrink: 0;
  margin-left: 24px;
  display: flex;
  align-items: center;
}

.main-content {
  flex: 1;
  overflow: hidden;
  padding: 0;
  background: #fff;
  margin: 12px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.main-content :deep(.lc-relate-form-list-container) {
  height: 100%;
}

.main-content :deep(.el-tabs--left) {
  height: 100%;
}

.main-content :deep(.el-tabs__header) {
  width: 220px;
  background: #fafbfc;
  border-right: 1px solid #e4e7ed;
}

.main-content :deep(.el-tabs__content) {
  height: 100%;
  overflow-y: auto;
  padding: 16px;
}

/* --- 解包自 lc-lcbutton 类型 --- */
.lc_lcbutton-wrapper .lc-button {
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.lc_lcbutton-wrapper .lc-button:hover:not(.is-disabled):not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

/* --- 解包自 lc-lcrelateformlist 类型 --- */
.lc_lcrelateformlist-wrapper .lc-relate-form-list-container {
  width: 100%;
  height: 100%;
  max-height: 100%;
  padding: 10px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.lc_lcrelateformlist-wrapper .custom-tabs {
  padding: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  max-height: 100%;
}

.lc_lcrelateformlist-wrapper .custom-tabs.el-tabs--left,
.lc_lcrelateformlist-wrapper .custom-tabs.el-tabs--right {
  flex-direction: row;
}

.lc_lcrelateformlist-wrapper .custom-tabs .el-tabs__content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}

.lc_lcrelateformlist-wrapper .custom-tabs:not(.el-tabs--card):not(.el-tabs--border-card) .el-tabs__header {
  margin-bottom: 20px;
  border-bottom: 2px solid #e2e8f0;
}

.lc_lcrelateformlist-wrapper .custom-tabs .el-tabs__item {
  font-size: 14px;
  font-weight: 500;
  color: #64748b;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.lc_lcrelateformlist-wrapper .custom-tabs .el-tabs__item:hover {
  color: #3182ce;
}

.lc_lcrelateformlist-wrapper .custom-tabs .el-tabs__item.is-active {
  color: #3182ce;
  font-weight: 600;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right {
  height: 100%;
  max-height: 100%;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left:not(.el-tabs--card):not(.el-tabs--border-card) .el-tabs__header,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right:not(.el-tabs--card):not(.el-tabs--border-card) .el-tabs__header {
  margin-bottom: 0;
  margin-right: 20px;
  border-bottom: none;
  border-right: 2px solid #e2e8f0;
  height: 100%;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left .el-tabs__nav-wrap,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right .el-tabs__nav-wrap {
  height: 100%;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left .el-tabs__nav-scroll,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right .el-tabs__nav-scroll {
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left .el-tabs__nav-scroll::-webkit-scrollbar,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right .el-tabs__nav-scroll::-webkit-scrollbar {
  width: 4px;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left .el-tabs__nav-scroll::-webkit-scrollbar-thumb,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right .el-tabs__nav-scroll::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 2px;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-left .el-tabs__content,
.lc_lcrelateformlist-wrapper .custom-tabs.is-right .el-tabs__content {
  min-height: 300px;
}

.lc_lcrelateformlist-wrapper .custom-collapse {
  border: none;
  background: transparent;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item {
  margin-bottom: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #ffffff;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.02);
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item:hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item.is-active {
  border-color: #bee3f8;
  box-shadow: 0 4px 20px rgba(49, 130, 206, 0.05);
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item__header {
  height: 52px;
  line-height: 52px;
  padding: 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: #2d3748;
  background: #f8fafc;
  border-bottom: 1px solid transparent;
  transition: all 0.3s;
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item__header.is-active {
  background: #f0f7ff;
  color: #2b6cb0;
  border-bottom: 1px solid #ebf8ff;
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item__wrap {
  border-bottom: none;
  background: #ffffff;
}

.lc_lcrelateformlist-wrapper .custom-collapse .el-collapse-item__content {
  padding: 16px;
}

.lc_lcrelateformlist-wrapper .custom-collapse .collapse-item-title {
  font-weight: 600;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-right .el-tabs__header {
  margin-right: 0;
  margin-left: 20px;
  border-right: none;
  border-left: 2px solid #e2e8f0;
}

.lc_lcrelateformlist-wrapper .tab-content-pane {
  min-height: 150px;
}

.lc_lcrelateformlist-wrapper .relate-single-form-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.lc_lcrelateformlist-wrapper .relate-list-wrapper {
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
}

.lc_lcrelateformlist-wrapper .animate-fade-in {
  animation: lc_lcrelateformlist_fadeIn 0.4s ease-out;
}

@keyframes lc_lcrelateformlist_fadeIn {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.lc_lcrelateformlist-wrapper .btn-gradient-primary {
  background: linear-gradient(90deg, #3182ce, #4299e1);
  border: none;
  color: white;
  transition: all 0.3s;
}

.lc_lcrelateformlist-wrapper .btn-gradient-primary:hover {
  background: linear-gradient(90deg, #2b6cb0, #3182ce);
  box-shadow: 0 4px 12px rgba(49, 130, 206, 0.3);
  transform: translateY(-1px);
}

.lc_lcrelateformlist-wrapper .btn-gradient-primary:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .btn-gradient-success {
  background: linear-gradient(90deg, #38a169, #48bb78);
  border: none;
  color: white;
  transition: all 0.3s;
}

.lc_lcrelateformlist-wrapper .btn-gradient-success:hover {
  background: linear-gradient(90deg, #2f855a, #38a169);
  box-shadow: 0 4px 12px rgba(56, 161, 105, 0.3);
  transform: translateY(-1px);
}

.lc_lcrelateformlist-wrapper .btn-gradient-success:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .btn-gradient-danger {
  background: linear-gradient(90deg, #e53e3e, #f56565);
  border: none;
  color: white;
  transition: all 0.3s;
}

.lc_lcrelateformlist-wrapper .btn-gradient-danger:hover {
  background: linear-gradient(90deg, #c53030, #e53e3e);
  box-shadow: 0 4px 12px rgba(229, 62, 62, 0.3);
  transform: translateY(-1px);
}

.lc_lcrelateformlist-wrapper .btn-gradient-danger:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .empty-wrapper {
  padding: 40px 0;
  background: #f8fafc;
  border-radius: 12px;
  border: 2px dashed #cbd5e1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.lc_lcrelateformlist-wrapper .custom-empty .el-empty__description {
  font-size: 14px;
  color: #64748b;
  font-weight: 500;
}

.lc_lcrelateformlist-wrapper .custom-empty .empty-actions {
  display: flex;
  gap: 12px;
  margin-top: 15px;
}

.lc_lcrelateformlist-wrapper .custom-form-dialog .el-dialog__header {
  border-bottom: 1px solid #e2e8f0;
  padding-bottom: 15px;
  margin-right: 0;
}

.lc_lcrelateformlist-wrapper .custom-form-dialog .dialog-body-wrapper {
  padding: 10px 0;
}

.lc_lcrelateformlist-wrapper .pane-header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: linear-gradient(135deg, #f0f7ff, #e6f0ff);
  border-radius: 8px;
  border-left: 4px solid #3182ce;
}

.lc_lcrelateformlist-wrapper .pane-header-actions .status-badge {
  font-size: 13px;
  font-weight: 600;
  color: #2b6cb0;
  display: flex;
  align-items: center;
  gap: 6px;
}

.lc_lcrelateformlist-wrapper .pane-header-actions .status-badge .badge-icon {
  font-size: 16px;
}

.lc_lcrelateformlist-wrapper .form-container-card {
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.015);
}

.lc_lcrelateformlist-wrapper .tab-label-content {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.lc_lcrelateformlist-wrapper .tab-label-content .tab-icon {
  font-size: 16px;
  margin-top: 1px;
}

.lc_lcrelateformlist-wrapper .collapse-title-content {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.lc_lcrelateformlist-wrapper .collapse-title-content .collapse-icon {
  font-size: 16px;
  color: #3182ce;
}
</style>