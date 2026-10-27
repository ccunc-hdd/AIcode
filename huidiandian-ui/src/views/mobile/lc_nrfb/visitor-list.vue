<template>
  <div class="vmlm-page">
    <!-- 栏目筛选（选择类条件 9 项 ≥ 5）：不常驻平铺，点击入口 chip 从左侧抽屉选择 -->
    <div class="vmlm-cat-bar">
      <span class="vmlm-cat-chip" :class="{ 'vmlm-cat-chip-active': String(currentCatId) !== '0' }"
        @click="catDrawerVisible = true">
        <van-icon name="apps-o" size="14" />
        <span class="vmlm-cat-chip-text">{{ catFilterLabel }}</span>
        <van-icon name="arrow-down" size="12" />
      </span>
    </div>
    <!-- 搜索（移动端单框简化：绑定首个文本类查询字段） -->
    <van-search v-model="queryForm.title" placeholder="请输入内容标题" @search="handleQuery" @clear="handleQuery" />
    <!-- 卡片列表：下拉刷新 + 上拉自动加载 -->
    <van-pull-refresh v-model="refreshing" class="vmlm-body" @refresh="onRefresh">
      <van-list v-model:loading="listLoading" :finished="finished" finished-text="没有更多了" @load="onLoad">
        <div v-if="finished && rows.length === 0" class="vmlm-empty">
          <i class="fa-regular fa-folder-open"></i>
          <p>暂无数据</p>
        </div>
        <div v-for="(row, idx) in rows" :key="row.id != null ? row.id : idx" class="vmlm-item" @click="goDetail(row)">
          <!-- 左图位：图片 → 日期块 → 渐变占位 -->
          <div class="vmlm-thumb">
            <img v-if="row._thumbUrl" :src="row._thumbUrl" alt="" loading="lazy" />
            <div v-else-if="THUMB_KIND === 'date'" class="vmlm-thumb-date">
              <i class="fa-regular fa-calendar-days"></i>
              <span>{{ fmtDate(row['create_time']) }}</span>
            </div>
            <div v-else class="vmlm-thumb-ph" :style="{ background: thumbGradient(row) }">
              <i class="fa-solid fa-newspaper"></i>
            </div>
            <span v-if="row._catLabel" class="vmlm-thumb-tag">{{ row._catLabel }}</span>
          </div>
          <!-- 右文 -->
          <div class="vmlm-main">
            <h3 class="vmlm-title">{{ row['title'] }}</h3>
            <p v-if="row._summary" class="vmlm-summary">{{ row._summary }}</p>
            <div class="vmlm-meta">
              <span v-for="mf in META_FIELDS" :key="mf.columnName" class="vmlm-meta-item">{{ mf.columnComment }}：{{ fmtCell(mf, row) }}</span>
            </div>
          </div>
        </div>
      </van-list>
    </van-pull-refresh>
    <!-- 栏目筛选抽屉（选择类条件：左侧弹出） -->
    <van-popup v-model:show="catDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="vmlm-cat-panel">
        <div class="vmlm-cat-header">
          <h3>所属栏目</h3>
          <van-icon name="cross" size="18" @click="catDrawerVisible = false" />
        </div>
        <div class="vmlm-cat-body">
          <div class="vmlm-cat-option" :class="{ 'vmlm-cat-option-active': String(currentCatId) === '0' }"
            @click="selectCatFromDrawer('0')">
            <span class="vmlm-cat-option-label">全部</span>
            <van-icon v-if="String(currentCatId) === '0'" name="success" size="16" color="#1a3a6c" />
          </div>
          <div v-for="cat in treeData" :key="cat.id" class="vmlm-cat-option"
            :class="{ 'vmlm-cat-option-active': String(currentCatId) === String(cat.id) }"
            @click="selectCatFromDrawer(cat.id)">
            <span class="vmlm-cat-option-label">{{ cat.name }}</span>
            <span v-if="cat.item_count != null" class="vmlm-cat-option-count">{{ cat.item_count }}</span>
            <van-icon v-if="String(currentCatId) === String(cat.id)" name="success" size="16" color="#1a3a6c" />
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';

const route = useRoute();
const router = useRouter();

const appId = 'nlqp2t';
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);

const portalName = '';
const MODULE_NAME = '内容发布';
const LIST_SERVICE = 'visitor_lc_nrfb_list';
// 分类字段为文本选项：栏目条直接使用字段静态 options（无需树数据服务）
const TREE_OPTIONS = [{"label":"通知公告","value":"通知公告"},{"label":"行业资讯","value":"行业资讯"},{"label":"解决方案","value":"解决方案"},{"label":"产品发布","value":"产品发布"},{"label":"政策文件","value":"政策文件"},{"label":"资料下载","value":"资料下载"},{"label":"学习交流","value":"学习交流"},{"label":"使用帮助","value":"使用帮助"},{"label":"关于我们","value":"关于我们"}];
const TITLE_FIELD = 'title';
const SUMMARY_FIELD = 'summary';
const SUMMARY_IS_HTML = false;
const THUMB_FIELD = 'cover_image';
const THUMB_KIND = 'image';
const CAT_FIELD = 'category_id';
const CAT_NAME_FIELD = 'category_idName';
const META_FIELDS = [{"columnName":"category_id","columnComment":"所属栏目","componentType":"radio"},{"columnName":"content_type","columnComment":"内容类型","componentType":"select"},{"columnName":"source","columnComment":"来源","componentType":"input"},{"columnName":"author","columnComment":"作者","componentType":"input"},{"columnName":"publish_date","columnComment":"发布日期","componentType":"date-picker"}];
const SEARCH_FIELD = 'title';
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',
  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',
  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'
];
const DATE_COMPONENTS = ["date-picker","time-picker","time-select","datetime"];

const rows = ref([]);
const total = ref(0);
const listLoading = ref(false);
const finished = ref(false);
const refreshing = ref(false);
const currentPage = ref(1);
const pageSize = 10;
const currentCatId = ref('0');
const treeData = ref([]);
// 栏目选择类条件：入口 chip + 左侧抽屉（不常驻平铺）
const catDrawerVisible = ref(false);
// 入口 chip 文案：未选择时显示条件名称，选中后显示所选项名称
const catFilterLabel = computed(() => {
  if (String(currentCatId.value) === '0') return '所属栏目';
  const hit = treeData.value.find(c => String(c.id) === String(currentCatId.value));
  return hit ? hit.name : String(currentCatId.value);
});

/* ---------- 查询表单 ---------- */
const queryForm = reactive({
  title: ''
});

/* ---------- 通用工具 ---------- */
function stripHtml(html) {
  return String(html == null ? '' : html)
    .replace(/<[^>]*>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/&amp;/gi, '&')
    .replace(/&lt;/gi, '<')
    .replace(/&gt;/gi, '>')
    .replace(/&quot;/gi, '"')
    .replace(/&#39;/gi, "'")
    .replace(/\s+/g, ' ').trim();
}
function cutSummary(text) {
  const t = stripHtml(text);
  if (!t) return '';
  if (t.length <= 70) return t;
  return t.slice(0, 70).replace(/[，。；、,.!?！？;:：\s]+$/, '') + '.';
}
function toMediaUrl(id) {
  return '/lowCode/file/preview?id=' + id + '&appId=' + appId;
}
function parseMediaUrls(val) {
  if (val == null || val === '') return [];
  const s = String(val).trim();
  const looksUrl = (u) => /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/profile\//.test(u) || /^\/common\//.test(u) || /^\/lowCode\//.test(u);
  if (looksUrl(s)) return [s];
  // 纯文件 ID（业务表存 sys_file 雪花 ID）：映射为流接口地址
  if (/^\d+$/.test(s)) return [toMediaUrl(s)];
  if (s.startsWith('[')) {
    try {
      const arr = JSON.parse(s);
      if (Array.isArray(arr)) return arr.map(it => {
        if (it == null) return '';
        if (typeof it === 'string') {
          const t = it.trim();
          return looksUrl(t) ? t : (/^\d+$/.test(t) ? toMediaUrl(t) : '');
        }
        if (typeof it === 'number') return toMediaUrl(String(it));
        return it.url || it.src || it.fileUrl || '';
      }).filter(Boolean);
      return [];
    } catch (e) { return []; }
  }
  if (s.startsWith('{')) {
    try { const o = JSON.parse(s); return [o.url || o.src || o.fileUrl || ''].filter(Boolean); } catch (e) { return []; }
  }
  return [];
}
function hasMediaVal(val) {
  if (val == null) return false;
  const s = String(val).trim();
  if (s === '' || s === '[]' || s === '{}' || s === 'null' || s === 'undefined') return false;
  return true;
}
function fmtDate(v) {
  if (v == null || v === '') return '--';
  const s = String(v);
  return s.length > 10 ? s.slice(0, 10) : s;
}
function fmtSwitch(v) {
  const sv = String(v == null ? '' : v).toLowerCase();
  if (sv === '1' || sv === 'true') return '是';
  if (sv === '0' || sv === 'false' || sv === '') return '否';
  return String(v);
}
const MEDIA_TYPES = ['upload', 'upload-file', 'file', 'upload-image', 'image', 'image-upload', 'audio', 'video'];
const SELECT_TYPES = ['select', 'radio', 'cascader', 'tree-select', 'transfer', 'checkbox', 'checkbox-group', 'dept'];
function fmtCell(mf, row) {
  if (MEDIA_TYPES.includes(mf.componentType)) return hasMediaVal(row[mf.columnName]) ? '有' : '-';
  if (mf.componentType === 'switch') return fmtSwitch(row[mf.columnName]);
  const raw = row[mf.columnName];
  if (raw == null || raw === '') {
    const nv = row[mf.columnName + 'Name'];
    return nv != null && nv !== '' ? nv : '-';
  }
  if (SELECT_TYPES.includes(mf.componentType)) {
    const nv = row[mf.columnName + 'Name'];
    return nv != null && nv !== '' ? nv : raw;
  }
  if (DATE_COMPONENTS.indexOf(mf.componentType) >= 0) return fmtDate(raw);
  return raw;
}
function hashIdx(str) {
  let h = 0;
  const s = String(str == null ? '' : str);
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;
  return h % GRADIENTS.length;
}
function thumbGradient(row) { return GRADIENTS[hashIdx(row[TITLE_FIELD] || row.id)]; }

/* ---------- 行数据归一 ---------- */
function normalizeRow(row) {
  if (row == null) return row;
  let summary = SUMMARY_FIELD ? (row[SUMMARY_FIELD] || '') : '';
  if (summary && SUMMARY_IS_HTML) summary = cutSummary(summary);
  row._summary = summary;
  row._thumbUrl = (THUMB_KIND === 'image' && THUMB_FIELD) ? (parseMediaUrls(row[THUMB_FIELD])[0] || '') : '';
  row._catLabel = CAT_FIELD ? (row[CAT_NAME_FIELD] || row[CAT_FIELD] || '') : '';
  return row;
}

/* ---------- 数据加载 ---------- */
function collectParams() {
  const body = { pageNum: currentPage.value, pageSize: pageSize };
  if (CAT_FIELD && currentCatId.value !== '0') body[CAT_FIELD] = currentCatId.value;
  if (SEARCH_FIELD) {
    const v = queryForm[SEARCH_FIELD];
    if (v !== null && v !== undefined && v !== '') body[SEARCH_FIELD] = v;
  }
  return body;
}
async function requestService(code, body) {
  const resp = await fetch(apiUrl('/api/lc/data-service/' + code), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-App-Id': appId },
    body: JSON.stringify(body || {})
  });
  const json = await resp.json();
  if (json && json.code !== 200) throw new Error((json && json.msg) || '接口异常');
  return json && (json.data !== undefined ? json.data : json);
}
// van-list 触发的加载：pageNum=1 为新一轮（刷新/查询/切栏目），否则追加下一页
const onLoad = async () => {
  try {
    const data = await requestService(LIST_SERVICE, collectParams());
    const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : []);
    const normalized = (Array.isArray(list) ? list : []).map(normalizeRow);
    rows.value = currentPage.value === 1 ? normalized : rows.value.concat(normalized);
    total.value = data && data.total != null ? Number(data.total) : rows.value.length;
    if (rows.value.length >= total.value || list.length === 0) finished.value = true;
    currentPage.value += 1;
  } catch (e) {
    console.error('游客端列表加载失败:', e);
    if (showToast) showToast('数据加载失败，请稍后重试');
    finished.value = true;
  } finally {
    listLoading.value = false;
    refreshing.value = false;
  }
};
// 下拉刷新
const onRefresh = () => {
  currentPage.value = 1;
  finished.value = false;
  listLoading.value = true;
  onLoad();
};
// 搜索/重置：回到第一页重新加载
const handleQuery = () => {
  currentPage.value = 1;
  finished.value = false;
  listLoading.value = true;
  onLoad();
};
const fetchTree = () => {
  treeData.value = TREE_OPTIONS.map(o => ({ id: String(o.value), name: o.label, item_count: null }));
};
// 栏目切换后同步 URL 栏目参数：保证后续头部/首页跳转同一栏目时仍能触发响应
const syncUrlCat = (id) => {
  const next = String(id) === '0' ? undefined : String(id);
  const cur = route.query.category_id === undefined ? undefined : String(route.query.category_id);
  if (cur === next) return;
  const query = { ...route.query };
  if (next === undefined) delete query.category_id;
  else query.category_id = next;
  router.replace({ path: route.path, query });
};
const selectCat = (id) => {
  if (String(currentCatId.value) === String(id)) return;
  currentCatId.value = String(id);
  syncUrlCat(id);
  currentPage.value = 1;
  finished.value = false;
  rows.value = [];
  listLoading.value = true;
  onLoad();
};
// 抽屉内选中：关闭抽屉并复用 selectCat（回填同一字段、调用同一查询逻辑）
const selectCatFromDrawer = (id) => {
  catDrawerVisible.value = false;
  selectCat(id);
};
// 读取 URL 栏目参数（头部/首页跳转携带 ?category_id=栏目名或ID）：同步栏目选中态
const applyRouteCat = () => {
  const q = route.query.category_id;
  if (q === undefined || q === null || q === '') return;
  const val = String(q);
  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);
  currentCatId.value = hit ? String(hit.id) : val;
};
// URL 栏目参数变化（已在本页时被再次点击）：同步选中并刷新列表
watch(() => route.query.category_id, (nv) => {
  if (nv === undefined || nv === null || nv === '') return;
  const val = String(nv);
  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);
  const nextCat = hit ? String(hit.id) : val;
  if (nextCat === String(currentCatId.value)) return;
  currentCatId.value = nextCat;
  currentPage.value = 1;
  finished.value = false;
  rows.value = [];
  listLoading.value = true;
  onLoad();
});
const goDetail = (row) => {
  if (row == null || row.id == null) return;
  // 移动端与电脑端路径规则一致：同层级将 visitor-list 替换为 visitor-form
  const p = route.path.replace(/\/visitor-list(\/|\?.*)?$/, '/visitor-form');
  router.push({ path: p, query: { id: row.id } });
};
onMounted(() => {
  document.title = MODULE_NAME + (portalName ? ' - ' + portalName : '');
  fetchTree();
  applyRouteCat();
});
</script>

<style scoped>
/* ===== 游客端移动端列表页（vmlm- 前缀，防与门户壳样式冲突） ===== */
.vmlm-page {
  min-height: 100%;
  background: #f0f5fa;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
  padding-bottom: 12px;
}
/* 栏目筛选入口 chip：选择类条件不常驻，点击唤起左侧抽屉 */
.vmlm-cat-bar {
  padding: 10px 12px 2px;
}
.vmlm-cat-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  max-width: 100%;
  min-height: 44px;
  padding: 0 14px;
  border-radius: 16px;
  background: #fff;
  color: #4a5a6a;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(10, 30, 60, 0.06);
  transition: all 0.25s;
}
.vmlm-cat-chip-active {
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(45, 95, 168, 0.35);
}
.vmlm-cat-chip-text {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 栏目抽屉：标题 + 选项列表 */
.vmlm-cat-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #f0f5fa;
}
.vmlm-cat-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  height: 52px;
  padding: 0 12px;
  background: #fff;
}
.vmlm-cat-header h3 {
  margin: 0;
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  color: #2d3a4a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlm-cat-header .van-icon {
  min-width: 44px;
  min-height: 44px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  color: #6b7c8c;
}
.vmlm-cat-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 10px;
}
.vmlm-cat-option {
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 44px;
  padding: 0 12px;
  margin-bottom: 6px;
  border-radius: 10px;
  background: #fff;
  color: #4a5a6a;
  font-size: 13px;
  cursor: pointer;
}
.vmlm-cat-option-active {
  background: #e8f0fb;
  color: #1a3a6c;
  font-weight: 600;
}
.vmlm-cat-option-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlm-cat-option-count {
  font-size: 11px;
  opacity: 0.75;
}
/* 搜索框 */
.vmlm-body {
  padding: 8px 12px 0;
}
.vmlm-page :deep(.van-search) {
  background: transparent;
  padding: 8px 12px 0;
}
.vmlm-page :deep(.van-search__content) {
  background: #fff;
  border-radius: 20px;
}
/* 卡片条目：左图右文 */
.vmlm-item {
  display: flex;
  gap: 12px;
  background: #fff;
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 10px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.07);
  cursor: pointer;
  transition: transform 0.2s;
  overflow: hidden;
}
.vmlm-item:active {
  transform: scale(0.985);
}
.vmlm-thumb {
  width: 100px;
  height: 72px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
  position: relative;
}
.vmlm-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.vmlm-thumb-date {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 11px;
}
.vmlm-thumb-date i {
  font-size: 15px;
  opacity: 0.85;
}
.vmlm-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.7);
  font-size: 22px;
}
.vmlm-thumb-tag {
  position: absolute;
  left: 0;
  top: 0;
  max-width: 100%;
  padding: 2px 8px;
  border-radius: 0 0 8px 0;
  background: rgba(26, 58, 108, 0.75);
  color: #fff;
  font-size: 10px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlm-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.vmlm-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #2d3a4a;
  line-height: 1.4;
  /* 单行展示，超出省略号 */
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlm-summary {
  margin: 0;
  font-size: 12px;
  color: #8a9aa8;
  line-height: 1.5;
  /* 单行展示，超出省略号 */
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 整体单行展示，超出省略号 */
.vmlm-meta {
  display: block;
  margin-top: auto;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlm-meta-item {
  font-size: 11px;
  color: #a0aab4;
  margin-right: 10px;
}
/* 空态 */
.vmlm-empty {
  padding: 46px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: #9db4c8;
}
.vmlm-empty i {
  font-size: 34px;
}
.vmlm-empty p {
  margin: 0;
  font-size: 14px;
  color: #7a8a9a;
}
</style>