/**
 * 工作台详情页生成器。
 *
 * 布局（对齐 doc/form.vue 报送门户视觉）：
 * - 浅灰底 + 顶部白色圆角卡片：蓝底表单字段信息 + 查看详情按钮
 * - 主体：左侧卡片式子模块导航 + 右侧白色内容区（lc-relate-form-list）
 *
 * 入口：从工作门户数据列表点击进入，通过路由 query.id 携带主记录 ID。
 */
const RELATE_COMPONENTS = ['input-relate', 'relate-dept', 'relate-user'];

function isRelateCol(col) {
  if (RELATE_COMPONENTS.includes(col.componentType)) return true;
  return !!(col.relate && String(col.relate).trim());
}

/** 顶部基本信息字段：优先 isList=1，最多 6 个，排除关联字段 */
function resolveInfoFields(columns) {
  const businessCols = (columns || []).filter(c => c.columnCategory === 'business');
  const listCols = businessCols.filter(c => Number(c.isList) === 1 && !isRelateCol(c));
  const source = listCols.length > 0 ? listCols : businessCols.filter(c => !isRelateCol(c));
  const picked = source.slice(0, 6).map(c => ({
    columnName: c.columnName,
    columnComment: c.columnComment || c.columnName
  }));
  if (picked.length === 0 && businessCols.some(c => c.columnName === 'id')) {
    picked.push({ columnName: 'id', columnComment: '编号' });
  }
  return picked;
}

function genTemplate(table, infoFields) {
  return `<template>
  <div class="wb-detail">
    <!-- 顶部信息栏 -->
    <div class="wb-header">
      <div class="wb-header-bar">
        <div class="wb-header-title">
          <div v-for="f in infoFields.slice(1)" :key="f.columnName" class="wb-info-item">
            <span class="wb-info-label">{{ f.columnComment }}：</span>
            <span class="wb-info-value">{{ formatValue(detail[f.columnName]) }}</span>
          </div>
        </div>
        <div class="wb-header-actions">
          <el-button type="primary" icon="View" @click="openDetail">查看详情</el-button>
        </div>
      </div>
    </div>

    <!-- 左右布局：子模块导航 + 内容区 -->
    <div class="wb-body">
      <lc-relate-form-list
        custom-class="wb-relate"
        :table-name="tableName"
        :id="currentId"
        nav-position="side"
        :custom-groups="relateNavGroups"
      />
    </div>

    <!-- 全屏详情弹窗（高度固定为 90%） -->
    <el-dialog v-model="detailDialog.open" :title="detailDialog.title" width="82%" align-center append-to-body destroy-on-close class="form-dialog">
      <lc-form v-if="detailDialog.open" :table-name="tableName" :id="currentId" mode="view" />
    </el-dialog>
  </div>
</template>`;
}

function genScript(table, infoFields) {
  return `<script setup>
import { ref, computed, watch } from 'vue';
import { useRoute } from 'vue-router';
import request from '@/utils/request';

const props = defineProps({
  id: { type: [String, Number], default: undefined }
});

const route = useRoute();
const tableName = ref('${table.tableName}');
const currentId = computed(() => {
  return props.id ?? route.query?.id ?? route.query?.mainId ?? undefined;
});

const infoFields = ${JSON.stringify(infoFields)};

/** 相关字段导航分组（字段>5 或需自定义分组时填写；≤5 且留空则不显示分组）
 * 例：[{ key: 'g1', label: '基础信息', icon: 'Star', fields: ['related_xxx', 'related_yyy'] }]
 */
const relateNavGroups = [];

const detail = ref({});
const detailDialog = ref({ open: false, title: '' });

function formatValue(v) {
  if (v === null || v === undefined || v === '') return '—';
  if (typeof v === 'object') {
    try { return JSON.stringify(v); } catch (e) { return String(v); }
  }
  return v;
}

function openDetail() {
  detailDialog.value.title = '${table.moduleName || table.tableName}' + ' - 详情';
  detailDialog.value.open = true;
}

async function loadDetail() {
  if (!currentId.value) return;
  try {
    const res = await request({ url: '/lowCode/data/' + tableName.value + '/' + currentId.value, method: 'get' });
    if (res.code === 200 && res.data) {
      detail.value = res.data;
    }
  } catch (e) {
    console.error('加载基本信息失败:', e);
  }
}

watch(currentId, (newId) => {
  if (newId) {
    loadDetail();
  }
}, { immediate: true });
</script>`;
}

function genStyle() {
  return `<style scoped lang="scss">
.wb-detail {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  box-sizing: border-box;
  background: #f0f2f5;
}

/* ===== 顶部信息栏（对齐 form.vue 白卡片 + 渐变标题条） ===== */
.wb-header {
  flex-shrink: 0;
  margin: 16px 16px 12px;
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
}

.wb-header-bar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%);
  color: #fff;
}

.wb-header-title {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px 20px;
  flex: 1;
  min-width: 0;
}

.wb-header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;

  :deep(.el-button) {
    color: #fff;
    border-color: rgba(255, 255, 255, 0.5);
    background: rgba(255, 255, 255, 0.15);

    &:hover {
      background: rgba(255, 255, 255, 0.25);
      border-color: rgba(255, 255, 255, 0.8);
    }
  }
}

.wb-info-item {
  display: flex;
  align-items: center;
  font-size: 13px;
  min-width: 0;
}

.wb-info-label {
  color: rgba(255, 255, 255, 0.85);
  white-space: nowrap;
  margin-right: 4px;
  flex-shrink: 0;
}

.wb-info-value {
  color: #fff;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ===== 主体区域 ===== */
.wb-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0 16px 16px;
}

:deep(.wb-relate) {
  height: 100%;
}

:deep(.wb-relate .relate-split-layout) {
  border-radius: 8px;
  box-shadow: none;
}

:deep(.wb-relate .relate-nav-panel) {
  flex-basis: 260px;
  width: 260px;
  background: #fff;
}

:deep(.wb-relate .relate-nav-header) {
  display: flex;
  align-items: center;
  padding: 10px 16px;
  margin: 0;
  background: linear-gradient(135deg, #e6f7ff 0%, #f0f5ff 100%);
  border-bottom: 1px solid #e8e8e8;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0;
  color: #666;
  text-transform: none;
}

:deep(.wb-relate .relate-nav-scroll) {
  padding: 8px 10px;
}

:deep(.wb-relate .relate-nav-group-title) {
  height: 60px;
  padding: 0 16px;
  border-radius: 8px;
  border: 1px solid transparent;
  background: #f0f5ff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);
}

:deep(.wb-relate .relate-nav-group-title:hover),
:deep(.wb-relate .relate-nav-group-title.is-expanded) {
  background: #dbeafe;
  border-color: #409eff;
}

:deep(.wb-relate .relate-nav-item) {
  height: 50px;
  padding: 0 16px;
  border-radius: 8px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
}

:deep(.wb-relate .relate-nav-item:hover) {
  background: #eef4ff;
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.12);
}

:deep(.wb-relate .relate-nav-item.is-active) {
  background: #dbeafe;
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.25);
}

:deep(.wb-relate .relate-content-header) {
  padding: 10px 16px;
  background: linear-gradient(135deg, #e6f7ff 0%, #f0f5ff 100%);
}

:deep(.wb-relate .relate-content-eyebrow) {
  display: none;
}

:deep(.wb-relate .relate-content-title) {
  font-size: 14px;
  font-weight: 600;
  color: #666;
}

:deep(.wb-relate .shared-relate-content) {
  background: #f0f2f5;
  padding: 16px;
}

:deep(.wb-relate .relate-list-wrapper) {
  border-radius: 8px;
  background: #fff;
}

/* 表单弹窗：高度固定为 90% */
.form-dialog {
  display: flex;
  flex-direction: column;
  height: 90vh;
}

.form-dialog :deep(.el-dialog__body) {
  flex: 1;
  overflow: auto;
}
</style>`;
}

export function buildWorkbenchDetailSfcTemplate(table, columns) {
  const infoFields = resolveInfoFields(columns);
  return [
    genTemplate(table, infoFields),
    genScript(table, infoFields),
    genStyle()
  ].join('\n\n');
}
