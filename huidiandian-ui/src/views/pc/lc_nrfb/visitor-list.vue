<template>
  <div class="vlm-page">
    <main class="vlm-main">
      <div class="vlm-container" :class="{ 'vlm-no-side': !showSidebar }">
        <!-- 左栏分类树 -->
        <aside class="vlm-left" v-if="showSidebar">
          <div class="vlm-left-title"><i class="fa-solid fa-layer-group"></i> 分类筛选</div>
          <div class="vlm-cat-card" :class="{ 'vlm-cat-active': currentCatId === '0' }" @click="selectCat('0')">
            <i class="fa-solid fa-list-ul vlm-cat-icon"></i>
            <span>全部内容发布</span>
            <i class="fa-solid fa-arrow-right vlm-cat-arrow"></i>
          </div>
          <div v-for="cat in treeData" :key="cat.id" class="vlm-cat-card"
            :class="{ 'vlm-cat-active': currentCatId === cat.id }" @click="selectCat(cat.id)">
            <i class="fa-solid fa-folder-open vlm-cat-icon"></i>
            <span class="vlm-cat-name">{{ cat.name }}</span>
            <span v-if="cat.item_count != null" class="vlm-cat-count">{{ cat.item_count }}</span>
          </div>
          <div v-if="treeLoading" class="vlm-tree-loading"><i class="fa-solid fa-spinner fa-spin"></i> 加载中...</div>
        </aside>
        <!-- 右栏内容 -->
        <div class="vlm-content">
          <!-- 查询区 -->
          <div class="vlm-query-card">
            <div class="vlm-query-form">
              <el-form :model="queryForm" size="default" @submit.prevent>
                <div class="vlm-query-row">
                  <el-form-item label="内容标题" class="vlm-query-item">
                    <el-input v-model="queryForm.title" placeholder="请输入内容标题" clearable @keyup.enter="handleQuery" />
                  </el-form-item>
                  <el-form-item label="副标题" class="vlm-query-item">
                    <el-input v-model="queryForm.subtitle" placeholder="请输入副标题" clearable @keyup.enter="handleQuery" />
                  </el-form-item>
                  <div class="vlm-query-actions">
                    <el-button type="primary" class="vlm-btn-query" @click="handleQuery">
                      <i class="fa-solid fa-magnifying-glass"></i> 查询
                    </el-button>
                    <el-button class="vlm-btn-reset" @click="handleReset">
                      <i class="fa-solid fa-rotate-left"></i> 重置
                    </el-button>
                    <el-button type="text" class="vlm-btn-advanced" @click="showAdvanced = !showAdvanced">
                      <i class="fa-solid fa-chevron-down" :class="{ 'vlm-rotate-180': showAdvanced }"></i> 高级查询
                    </el-button>
                  </div>
                </div>
                <!-- 高级查询展开区 -->
                <transition name="vlm-fade">
                  <div v-show="showAdvanced" class="vlm-query-advanced">
                    <el-row :gutter="16">
                      <el-col :span="12">
                        <el-form-item label="所属栏目">
                        <el-select v-model="queryForm.category_id" placeholder="请选择所属栏目" clearable style="width: 100%">
                          <el-option label="通知公告" value="通知公告" />
                          <el-option label="行业资讯" value="行业资讯" />
                          <el-option label="解决方案" value="解决方案" />
                          <el-option label="产品发布" value="产品发布" />
                          <el-option label="政策文件" value="政策文件" />
                          <el-option label="资料下载" value="资料下载" />
                          <el-option label="学习交流" value="学习交流" />
                          <el-option label="使用帮助" value="使用帮助" />
                          <el-option label="关于我们" value="关于我们" />
                        </el-select>
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="来源">
                        <el-input v-model="queryForm.source" placeholder="请输入来源" clearable @keyup.enter="handleQuery" />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="作者">
                        <el-input v-model="queryForm.author" placeholder="请输入作者" clearable @keyup.enter="handleQuery" />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="是否置顶">
                        <el-select v-model="queryForm.is_top" placeholder="请选择" clearable style="width: 100%">
                          <el-option label="是" value="1" />
                          <el-option label="否" value="0" />
                        </el-select>
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="是否推荐">
                        <el-select v-model="queryForm.is_recommend" placeholder="请选择" clearable style="width: 100%">
                          <el-option label="是" value="1" />
                          <el-option label="否" value="0" />
                        </el-select>
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="外链地址">
                        <el-input v-model="queryForm.link_url" placeholder="请输入外链地址" clearable @keyup.enter="handleQuery" />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="资源链接">
                        <el-input v-model="queryForm.resource_url" placeholder="请输入资源链接" clearable @keyup.enter="handleQuery" />
                        </el-form-item>
                      </el-col>
                    </el-row>
                  </div>
                </transition>
              </el-form>
            </div>
          </div>
          <!-- 列表区 -->
          <div class="vlm-list-card">
            <div class="vlm-list-head">
              <h2 class="vlm-list-title"><i class="fa-solid fa-newspaper"></i> 内容发布</h2>
              <span class="vlm-list-total" v-if="total > 0">共 {{ total }} 条</span>
            </div>
            <div class="vlm-list-body">
              <div v-if="loading && rows.length === 0" class="vlm-empty-tip">
                <i class="fa-solid fa-spinner fa-spin"></i> 数据加载中...
              </div>
              <div v-else-if="rows.length === 0" class="vlm-empty-tip">
                <i class="fa-solid fa-inbox"></i> 暂无数据
              </div>
              <div v-for="(row, idx) in rows" :key="row.id != null ? row.id : idx" class="vlm-card-item" @click="goDetail(row)">
                <div class="vlm-card-inner">
                  <!-- 左图位 -->
                  <div class="vlm-thumb">
                    <img v-if="row._thumbUrl" :src="row._thumbUrl" class="vlm-thumb-img" alt="" loading="lazy" />
                    <div v-else-if="THUMB_KIND === 'date'" class="vlm-thumb-date">
                      <i class="fa-regular fa-calendar-days vlm-thumb-date-icon"></i>
                      <span class="vlm-thumb-date-text">{{ fmtDate(row['create_time']) }}</span>
                    </div>
                    <div v-else class="vlm-thumb-ph" :style="{ background: thumbGradient(row) }">
                      <i :class="thumbIcon(row)" class="vlm-thumb-ph-icon"></i>
                    </div>
                    <span v-if="row._catLabel" class="vlm-thumb-tag">{{ row._catLabel }}</span>
                  </div>
                  <!-- 右文 -->
                  <div class="vlm-card-main">
                    <div class="vlm-title-row">
                      <h3 class="vlm-title">{{ row['title'] }}</h3>
                      <i class="fa-solid fa-angle-right vlm-title-arrow"></i>
                    </div>
                    <p v-if="row._summary" class="vlm-summary">{{ row._summary }}</p>
                    <div class="vlm-meta">
                      <span v-for="mf in META_FIELDS" :key="mf.columnName" class="vlm-meta-item">
                        <i class="fa-solid fa-circle-info"></i>
                        <span class="vlm-meta-label">{{ mf.columnComment }}：</span>
                        <span class="vlm-meta-value">{{ fmtCell(mf, row) }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <div class="vlm-divider"></div>
              </div>
            </div>
            <!-- 分页 -->
            <div class="vlm-pager" v-if="total > 0">
              <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :total="total"
                :page-sizes="[10, 20, 50]"
                layout="prev, pager, next, sizes, jumper"
                @size-change="handleQuery"
                @current-change="fetchList"
              />
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';

const route = useRoute();
const router = useRouter();

const appId = 'nlqp2t';
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);

const portalName = '';
const MODULE_NAME = '内容发布';
const LIST_SERVICE = 'visitor_lc_nrfb_list';
// 分类字段为文本选项：左树直接使用字段静态 options（无需树数据服务）
const TREE_OPTIONS = [{"label":"通知公告","value":"通知公告"},{"label":"行业资讯","value":"行业资讯"},{"label":"解决方案","value":"解决方案"},{"label":"产品发布","value":"产品发布"},{"label":"政策文件","value":"政策文件"},{"label":"资料下载","value":"资料下载"},{"label":"学习交流","value":"学习交流"},{"label":"使用帮助","value":"使用帮助"},{"label":"关于我们","value":"关于我们"}];
const TITLE_FIELD = 'title';
const SUMMARY_FIELD = 'summary';
const SUMMARY_IS_HTML = false;
const THUMB_FIELD = 'cover_image';
const THUMB_KIND = 'image';
const DATE_TEXT_FIELD = '';
const CAT_FIELD = 'category_id';
const CAT_NAME_FIELD = 'category_idName';
const META_FIELDS = [{"columnName":"category_id","columnComment":"所属栏目","componentType":"cascader"},{"columnName":"content_type","columnComment":"内容类型","componentType":"select"},{"columnName":"source","columnComment":"来源","componentType":"input"},{"columnName":"author","columnComment":"作者","componentType":"input"},{"columnName":"publish_date","columnComment":"发布日期","componentType":"date-picker"}];
const QUERY_FIELDS = [{"columnName":"title","columnComment":"内容标题","componentType":"input"},{"columnName":"subtitle","columnComment":"副标题","componentType":"input"},{"columnName":"category_id","columnComment":"所属栏目","componentType":"cascader"},{"columnName":"source","columnComment":"来源","componentType":"input"},{"columnName":"author","columnComment":"作者","componentType":"input"},{"columnName":"is_top","columnComment":"是否置顶","componentType":"switch"},{"columnName":"is_recommend","columnComment":"是否推荐","componentType":"switch"},{"columnName":"link_url","columnComment":"外链地址","componentType":"input"},{"columnName":"resource_url","columnComment":"资源链接","componentType":"input"}];
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',
  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',
  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'
];
const DATE_COMPONENTS = ["date-picker","time-picker","time-select","datetime"];

const rows = ref([]);
const total = ref(0);
const loading = ref(false);
const currentPage = ref(1);
const pageSize = ref(10);
const currentCatId = ref('0');
const treeData = ref([]);
const treeLoading = ref(false);
const showAdvanced = ref(false);
const showSidebar = ref(true);


/* ---------- 查询表单 ---------- */
const queryForm = reactive({
  title: '',
  subtitle: '',
  category_id: '',
  source: '',
  author: '',
  is_top: '',
  is_recommend: '',
  link_url: '',
  resource_url: ''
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
function thumbIcon(row) {
  const icons = ['fa-solid fa-newspaper', 'fa-solid fa-file-lines', 'fa-solid fa-scroll', 'fa-solid fa-book-open', 'fa-solid fa-bullhorn', 'fa-solid fa-megaphone', 'fa-solid fa-landmark', 'fa-solid fa-star'];
  return icons[hashIdx(row[TITLE_FIELD] || row.id) % icons.length];
}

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
  const body = { pageNum: currentPage.value, pageSize: pageSize.value };
  if (CAT_FIELD && currentCatId.value !== '0') body[CAT_FIELD] = currentCatId.value;
  QUERY_FIELDS.forEach(qf => {
    if (DATE_COMPONENTS.indexOf(qf.componentType) >= 0) {
      const range = queryForm[qf.columnName + '_range'];
      if (range && range.length === 2) {
        body[qf.columnName + '_begin'] = range[0];
        body[qf.columnName + '_end'] = range[1];
      }
    } else {
      const v = queryForm[qf.columnName];
      if (v !== null && v !== undefined && v !== '') body[qf.columnName] = v;
    }
  });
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
const fetchList = async () => {
  loading.value = true;
  try {
    const data = await requestService(LIST_SERVICE, collectParams());
    const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : []);
    rows.value = (Array.isArray(list) ? list : []).map(normalizeRow);
    total.value = data && data.total != null ? Number(data.total) : rows.value.length;
  } catch (e) {
    console.error('游客端列表加载失败:', e);
    ElMessage.error('数据加载失败，请稍后重试');
  } finally {
    loading.value = false;
  }
};
const fetchTree = () => {
  treeData.value = TREE_OPTIONS.map(o => ({ id: String(o.value), name: o.label, item_count: null }));
};
const handleQuery = () => {
  currentPage.value = 1;
  fetchList();
};
const handleReset = () => {
  QUERY_FIELDS.forEach(qf => {
    if (DATE_COMPONENTS.indexOf(qf.componentType) >= 0) queryForm[qf.columnName + '_range'] = null;
    else queryForm[qf.columnName] = '';
  });
  if (CAT_FIELD) { currentCatId.value = '0'; syncUrlCat('0'); }
  currentPage.value = 1;
  fetchList();
};
// 左树切换后同步 URL 栏目参数：保证后续头部/首页跳转同一栏目时仍能触发响应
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
  currentCatId.value = String(id);
  syncUrlCat(id);
  currentPage.value = 1;
  fetchList();
};
// 读取 URL 栏目参数（头部/首页跳转携带 ?category_id=栏目名）：同步左树选中态
const applyRouteCat = () => {
  const q = route.query.category_id;
  if (q === undefined || q === null || q === '') return false;
  const val = String(q);
  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);
  currentCatId.value = hit ? String(hit.id) : val;
  return true;
};
// URL 栏目参数变化（已在本页时被再次点击）：同步选中并刷新列表
watch(() => route.query.category_id, (nv) => {
  if (nv === undefined || nv === null || nv === '') return;
  const val = String(nv);
  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);
  const nextCat = hit ? String(hit.id) : val;
  if (nextCat === currentCatId.value) return;
  currentCatId.value = nextCat;
  currentPage.value = 1;
  fetchList();
});
const goDetail = (row) => {
  if (row == null || row.id == null) return;
  const p = route.path.replace(/\/visitor-list(\/|\?.*)?$/, '/visitor-form');
  router.push({ path: p, query: { id: row.id } });
};
onMounted(() => {
  document.title = MODULE_NAME + (portalName ? ' - ' + portalName : '');
  fetchTree();
  applyRouteCat();
  fetchList();
});
</script>

<style>
/* ===== 游客端列表页（vlm- 前缀，防与门户壳样式冲突） ===== */
.vlm-main {
  max-width: 1200px;
  margin: 30px auto;
  padding: 0 20px;
}
.vlm-container {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}
.vlm-container.vlm-no-side .vlm-content {
  width: 100%;
}
/* 左栏 */
.vlm-left {
  width: 280px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.vlm-left-title {
  font-size: 15px;
  font-weight: 700;
  color: #2d3a4a;
  padding: 2px 4px;
}
.vlm-cat-card {
  background: #fff;
  border-radius: 10px;
  padding: 12px 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 10px;
  box-shadow: 0 2px 10px rgba(10, 30, 60, 0.06);
  transition: all 0.3s;
  position: relative;
  overflow: hidden;
  font-size: 14px;
  color: #4a5a6a;
}
.vlm-cat-card:hover {
  box-shadow: 0 6px 20px rgba(10, 30, 60, 0.12);
  transform: translateY(-2px);
}
.vlm-cat-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: #2d5fa8;
  transform: scaleY(0);
  transition: transform 0.3s;
  border-radius: 0 3px 3px 0;
}
.vlm-cat-card:hover::before,
.vlm-cat-card.vlm-cat-active::before {
  transform: scaleY(1);
}
.vlm-cat-card.vlm-cat-active {
  background: #f0f7ff;
  color: #2d5fa8;
  font-weight: 600;
  box-shadow: 0 4px 15px rgba(45, 95, 168, 0.15);
}
.vlm-cat-icon {
  font-size: 15px;
  color: #2d5fa8;
  flex-shrink: 0;
}
.vlm-cat-arrow {
  margin-left: auto;
  font-size: 13px;
  color: #a0aab4;
}
.vlm-cat-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vlm-cat-count {
  font-size: 12px;
  background: #f0f5fa;
  padding: 2px 8px;
  border-radius: 10px;
  color: #6a7a8a;
  flex-shrink: 0;
}
.vlm-tree-loading {
  text-align: center;
  color: #a0aab4;
  font-size: 13px;
  padding: 8px 0;
}
/* 右栏 */
.vlm-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}
/* 查询卡片 */
.vlm-query-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 14px 20px 2px;
}
.vlm-query-form {
  width: 100%;
}
.vlm-query-row {
  display: flex;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: nowrap;
}
.vlm-query-item {
  flex: 1;
  min-width: 0;
  margin-bottom: 12px;
}
.vlm-query-item :deep(.el-form-item__label) {
  white-space: nowrap;
}
.vlm-query-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  margin-bottom: 12px;
}
.vlm-btn-query {
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  border: none;
  border-radius: 6px;
}
.vlm-btn-query:hover {
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
}
.vlm-btn-reset {
  border: 1px solid #d0d8e0;
  color: #5a6a7a;
  border-radius: 6px;
}
.vlm-btn-advanced {
  color: #4a6a8a;
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0;
}
.vlm-btn-advanced i {
  transition: transform 0.3s;
}
.vlm-btn-advanced i.vlm-rotate-180 {
  transform: rotate(180deg);
}
.vlm-query-advanced {
  margin-top: 2px;
  margin-bottom: 12px;
  padding-top: 14px;
  border-top: 1px dashed #e0e6ee;
}
.vlm-fade-enter-active,
.vlm-fade-leave-active {
  transition: all 0.3s ease;
  max-height: 500px;
  overflow: hidden;
}
.vlm-fade-enter-from,
.vlm-fade-leave-to {
  max-height: 0;
  opacity: 0;
}
/* 列表卡片 */
.vlm-list-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 18px 24px;
}
.vlm-list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}
.vlm-list-title {
  font-size: 17px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0;
}
.vlm-list-title i {
  color: #2d5fa8;
  margin-right: 6px;
}
.vlm-list-total {
  font-size: 12px;
  color: #909399;
}
.vlm-list-body {
  display: flex;
  flex-direction: column;
}
.vlm-empty-tip {
  text-align: center;
  padding: 40px 0;
  color: #a0aab4;
  font-size: 14px;
}
.vlm-empty-tip i {
  font-size: 36px;
  display: block;
  margin-bottom: 10px;
}
.vlm-card-item {
  cursor: pointer;
}
.vlm-card-inner {
  display: flex;
  gap: 18px;
  padding: 14px 6px;
  border-radius: 10px;
  transition: all 0.3s;
}
.vlm-card-inner:hover {
  background: #f8fafd;
}
/* 左图位 */
.vlm-thumb {
  width: 220px;
  height: 128px;
  border-radius: 8px;
  flex-shrink: 0;
  position: relative;
  overflow: hidden;
  background: #eef2f8;
}
.vlm-thumb-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.vlm-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.vlm-thumb-ph-icon {
  font-size: 40px;
  color: rgba(255, 255, 255, 0.92);
}
.vlm-thumb-date {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
}
.vlm-thumb-date-icon {
  font-size: 34px;
  color: rgba(255, 255, 255, 0.9);
}
.vlm-thumb-date-text {
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1px;
}
.vlm-thumb-tag {
  position: absolute;
  bottom: 8px;
  left: 8px;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  max-width: 75%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 右文 */
.vlm-card-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 2px 0;
}
.vlm-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}
.vlm-title {
  font-size: 17px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0;
  line-height: 1.4;
  transition: color 0.3s;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vlm-card-item:hover .vlm-title {
  color: #2d5fa8;
}
.vlm-title-arrow {
  color: #c3ccd6;
  font-size: 16px;
  flex-shrink: 0;
  margin-top: 3px;
}
.vlm-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 8px 0 6px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vlm-meta {
  display: flex;
  align-items: center;
  gap: 6px 18px;
  flex-wrap: wrap;
  font-size: 12px;
  color: #909399;
}
.vlm-meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vlm-meta-item i {
  color: #b0bcc9;
  flex-shrink: 0;
}
.vlm-meta-label {
  flex-shrink: 0;
}
.vlm-meta-value {
  overflow: hidden;
  text-overflow: ellipsis;
}
.vlm-divider {
  height: 1px;
  background: #f0f2f5;
}
.vlm-pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
@media (max-width: 900px) {
  .vlm-container {
    flex-direction: column;
  }
  .vlm-left {
    width: 100%;
    position: static;
    flex-direction: row;
    flex-wrap: wrap;
  }
  .vlm-left-title {
    display: none;
  }
  .vlm-thumb {
    width: 120px;
    height: 90px;
  }
}
</style>