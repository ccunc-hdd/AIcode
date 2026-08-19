/**
 * 工作台详情页生成器。
 *
 * 布局（参考截图样式）：
 * - 顶部：蓝色标题栏（主模块名称 + 主记录标题）+ 右侧操作按钮（导出等）
 *   下方：主模块单条数据基本信息横向键值对 + 提交状态等
 * - 主体：左侧子模块页签导航（带完成状态图标）+ 右侧子模块表单内容
 *
 * 入口：从工作门户数据列表点击进入，通过路由 query.id 携带主记录 ID。
 */
const RELATE_COMPONENTS = ['input-relate', 'relate-dept', 'relate-user'];

function isRelateCol(col) {
  if (RELATE_COMPONENTS.includes(col.componentType)) return true;
  return !!(col.relate && String(col.relate).trim());
}

/** 顶部基本信息字段：优先 isList=1，最多 8 个，排除关联字段 */
function resolveInfoFields(columns) {
  const businessCols = (columns || []).filter(c => c.columnCategory === 'business');
  const listCols = businessCols.filter(c => Number(c.isList) === 1 && !isRelateCol(c));
  const source = listCols.length > 0 ? listCols : businessCols.filter(c => !isRelateCol(c));
  const picked = source.slice(0, 8).map(c => ({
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
        <div class="wb-header-bar-left">
          <span class="wb-header-name">{{ detail.title || mainModelName }}</span>
        </div>
        <div class="wb-header-bar-right">
          <el-button type="primary" icon="Download" @click="handleExport">导出</el-button>
        </div>
      </div>
      <div class="wb-header-info">
        <div v-for="f in infoFields" :key="f.columnName" class="wb-info-item">
          <span class="wb-info-label">{{ f.columnComment }}：</span>
          <span class="wb-info-value">{{ formatValue(detail[f.columnName]) }}</span>
        </div>
        <div class="wb-info-item" v-if="detail.update_time">
          <span class="wb-info-label">修改时间：</span>
          <span class="wb-info-value">{{ detail.update_time }}</span>
        </div>
      </div>
    </div>

    <!-- 左右布局：子模块导航 + 内容区 -->
    <div class="wb-body">
      <lc-relate-form-list :table-name="tableName" :id="currentId" nav-position="side" />
    </div>

    <!-- 全屏详情弹窗 -->
    <el-dialog v-model="detailDialog.open" :title="detailDialog.title" width="82%" append-to-body destroy-on-close>
      <lc-form v-if="detailDialog.open" :table-name="tableName" :id="currentId" mode="view" />
    </el-dialog>
  </div>
</template>`;
}

function genScript(table, infoFields) {
  return `<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import request from '@/utils/request';

const route = useRoute();
const tableName = ref('${table.tableName}');
const mainModelName = ref('${table.tableComment || table.moduleName || table.tableName}');
const currentId = computed(() => route.query?.id || route.query?.mainId);

const infoFields = ${JSON.stringify(infoFields)};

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
  detailDialog.value.title = mainModelName.value + ' - 详情';
  detailDialog.value.open = true;
}

async function handleExport() {
  if (!currentId.value) return;
  window.open('/lowCode/data/' + tableName.value + '/export?id=' + currentId.value, '_blank');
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

onMounted(loadDetail);
</script>`;
}

function genStyle() {
  return `<style scoped lang="scss">
.wb-detail {
  display: flex;
  flex-direction: column;
  min-height: 100%;
  box-sizing: border-box;
  background: #f0f2f5;
}

/* ===== 顶部信息栏 ===== */
.wb-header {
  flex-shrink: 0;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
}

.wb-header-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%);
  color: #fff;
}

.wb-header-bar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.wb-header-name {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.02em;
}

.wb-header-bar-right {
  display: flex;
  align-items: center;
  gap: 8px;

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

.wb-header-info {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
  padding: 10px 20px;
  border-top: 1px solid #ebeef5;
}

.wb-info-item {
  display: flex;
  align-items: center;
  padding: 4px 20px 4px 0;
  font-size: 13px;
  line-height: 1.6;
  white-space: nowrap;
}

.wb-info-label {
  color: #909399;
  flex-shrink: 0;
}

.wb-info-value {
  color: #303133;
}

/* ===== 主体区域 ===== */
.wb-body {
  flex: 1;
  min-height: 480px;
  display: flex;
  flex-direction: column;
  padding: 0;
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
