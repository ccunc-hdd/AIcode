<template>
  <!-- 游客端手机端首页模板：首栏目轮播 + 栏目内容列表（数据取自「内容发布」审核通过内容，与电脑端首页模板同源） -->
  <div class="m-home">
    <!-- 首栏目：轮播（无内部标题行，铺满卡片；空栏目保留占位高度） -->
    <section class="m-hero" v-if="heroCat">
      <div class="m-hero-loading" v-if="heroCat.loading"></div>
      <el-carousel v-else-if="heroCat.rows.length" :interval="4500" height="190px" arrow="never" class="m-hero-carousel">
        <el-carousel-item v-for="(row, ni) in heroCat.rows.slice(0, CAROUSEL_MAX)" :key="ni">
          <div class="m-hero-slide" :style="{ background: rowGradient(row) }" @click="goDetail(row)">
            <!-- 存在上传图片：图片铺满帧内，深色渐变遮罩保证文字可读；无图时保留原渐变 -->
            <img v-if="row._thumbUrl" :src="row._thumbUrl" class="m-hero-bg" alt="" loading="lazy" />
            <div v-if="row._thumbUrl" class="m-hero-mask"></div>
            <div class="m-hero-flag" v-if="row.is_top === '1' || row.is_recommend === '1'">
              <i class="fa-solid fa-star"></i> {{ row.is_top === '1' ? '置顶' : '推荐' }}
            </div>
            <h3 class="m-hero-title">{{ row.title }}</h3>
            <p class="m-hero-summary" v-if="row._summary">{{ row._summary }}</p>
            <span class="m-hero-date"><i class="fa-regular fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
          </div>
        </el-carousel-item>
      </el-carousel>
      <div class="m-hero-empty" v-else>
        <i class="fa-regular fa-folder-open"></i>
        <p>{{ heroCat.name }}暂无内容</p>
      </div>
    </section>

    <!-- 其余栏目：每栏目一个区块（标题条 + 更多 + 内容条目）；首页最多展示到第5行（首栏目轮播 + 4个栏目区块） -->
    <section class="m-section" v-for="cat in listCats" :key="cat.id">
      <div class="m-section-head">
        <span class="m-section-icon"><i :class="catIcon(cat)"></i></span>
        <span class="m-section-name">{{ cat.name }}</span>
        <span class="m-section-more" @click="goMore(cat)">更多<i class="fa-solid fa-chevron-right"></i></span>
      </div>
      <div class="m-section-body">
        <!-- 加载骨架 -->
        <div class="m-skeleton" v-if="cat.loading">
          <div class="m-skeleton-line" v-for="n in 3" :key="n"></div>
        </div>
        <!-- 内容条目：左图右文 -->
        <template v-else-if="cat.rows.length">
          <div class="m-item" v-for="(row, ri) in cat.rows" :key="ri" @click="goDetail(row)">
            <div class="m-item-cover" :class="'m-cover-' + ((hashIdx(row.title || '') % 5) + 1)">
              <img v-if="row._thumbUrl" :src="row._thumbUrl" alt="" loading="lazy" />
              <div v-else class="m-item-icon"><i :class="catIcon(cat)"></i></div>
            </div>
            <div class="m-item-info">
              <h4 class="m-item-title">{{ row.title }}</h4>
              <p class="m-item-summary" v-if="row._summary">{{ row._summary }}</p>
              <div class="m-item-meta">
                <span v-if="row.is_top === '1' || row.is_recommend === '1'" class="m-flag">{{ row.is_top === '1' ? '置顶' : '推荐' }}</span>
                <span class="m-date"><i class="fa-regular fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
              </div>
            </div>
          </div>
        </template>
        <!-- 空栏目占位 -->
        <div class="m-empty" v-else>
          <i class="fa-regular fa-folder-open"></i>
          <p>{{ cat.name }}暂无内容</p>
        </div>
      </div>
    </section>

    <!-- 栏目配置加载失败/无任何栏目时兜底 -->
    <div class="m-home-empty" v-if="!pageLoading && !cats.length">
      <i class="fa-regular fa-folder-open"></i>
      <p>暂无栏目数据</p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

/* ===== 可编辑常量（模板发布/本地调试前可修改） ===== */
const CATS_SERVICE = 'visitor_lc_nrfb_cats';        // 栏目获取数据服务（读 lc_nrfb.category_id 元数据 options，逗号分隔栏目名）
const ROWS_SERVICE = 'visitor_lc_nrfb_home_rows';   // 栏目内容数据服务（按栏目名精确匹配，仅审核通过，置顶优先+创建时间倒序+limit）
const DETAIL_ROUTE = '/dynamic/lc_nrfb/visitor-form'; // 详情页（内容发布游客端表单页）
const LIST_ROUTE = '/dynamic/lc_nrfb/visitor-list';   // 列表页（内容发布游客端列表页）
const PAGE_SIZE = 5;                                  // 每栏目取条数（手机端单屏适量）
const CAROUSEL_MAX = 5;                               // 首行轮播最大帧数
const HOME_MAX_CATS = 5;                              // 首页最多展示栏目数（首栏目轮播 + 4个栏目区块 = 最多5行）
// 栏目图标：与栏目语义匹配，未命中时回退图标池
const CAT_ICONS = {
  '通知公告': 'fa-solid fa-bullhorn',
  '政策文件': 'fa-solid fa-file-lines',
  '学习资源': 'fa-solid fa-book-open',
  '培训动态': 'fa-solid fa-users',
  '考试信息': 'fa-solid fa-file-pen',
  '其他': 'fa-solid fa-circle-info'
};
const ICON_FALLBACK = ['fa-solid fa-newspaper', 'fa-solid fa-graduation-cap', 'fa-solid fa-video', 'fa-solid fa-landmark', 'fa-solid fa-fire', 'fa-solid fa-star'];
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 40%, #3a7bd5 70%, #00d2ff 100%)',
  'linear-gradient(135deg, #0f4d8a 0%, #1e6fc2 40%, #4a90d9 70%, #7db9e8 100%)',
  'linear-gradient(135deg, #1e5799 0%, #2989d8 40%, #7db9e8 70%, #b3d4f0 100%)',
  'linear-gradient(135deg, #0a3d62 0%, #1a5fa0 40%, #3a7bd5 70%, #5fa8e8 100%)',
  'linear-gradient(135deg, #123b6d 0%, #1e6fc2 40%, #2d8fd5 70%, #00b4d8 100%)',
  'linear-gradient(135deg, #0a1e3c 0%, #2d5fa8 50%, #3a7bd5 100%)',
  'linear-gradient(135deg, #14532d 0%, #16a34a 60%, #4ade80 100%)',
  'linear-gradient(135deg, #7c2d12 0%, #ea580c 60%, #fbbf24 100%)'
];
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);

/* ===== 站点配置：读 sys.visitor.* 匿名 config 接口（与头部模板同源同法） ===== */
const siteConf = reactive({ siteName: '', logo: '', bannerTitle: '', bannerSubtitle: '' });
const loadSiteConfig = async () => {
  const keys = [
    ['sys.visitor.siteName', 'siteName'],
    ['sys.visitor.logo', 'logo'],
    ['sys.visitor.bannerTitle', 'bannerTitle'],
    ['sys.visitor.bannerSubtitle', 'bannerSubtitle']
  ];
  const tasks = keys.map(async ([key, field]) => {
    try {
      const resp = await fetch(apiUrl('/system/config/configKey/' + key), { headers: { 'X-App-Id': appId.value } });
      const json = await resp.json();
      if (json.code === 200 && json.msg && json.msg !== 'false') siteConf[field] = json.msg;
    } catch (e) { /* 配置缺失时使用默认文案 */ }
  });
  await Promise.all(tasks);
};

/* ===== 应用标识：优先从 /app/{appKey} 路由提取，缺省回退 ===== */
const appId = computed(() => {
  const m = route.path.match(/^\/app\/([^/]+)/);
  return m ? m[1] : null;
});
const appPrefix = computed(() => {
  const m = route.path.match(/^(\/app\/[^/]+)/);
  return m ? m[1] : ('/app/' + appId.value);
});
/* ===== 页面根前缀：游客端列表/详情页挂在门户壳 /portal 下，取当前路由 /dynamic/ 之前的层级 ===== */
const pageRoot = computed(() => {
  const idx = route.path.indexOf('/dynamic/');
  return idx > 0 ? route.path.slice(0, idx) : (appPrefix.value + '/portal');
});

/* ===== 通用工具 ===== */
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
function cutSummary(text, max) {
  const t = stripHtml(text);
  if (!t) return '';
  if (t.length <= max) return t;
  return t.slice(0, max).replace(/[，。；、,.!?！？;:：\s]+$/, '') + '.';
}
// 占位值清洗：平台演示数据形如「发布日期_1」「摘要_2」，不直接展示
const PLACEHOLDER_RE = /^[A-Za-z\u4e00-\u9fa5_]{1,20}_\d{1,6}$/;
function cleanVal(v) {
  if (v == null) return '';
  const s = String(v).trim();
  return PLACEHOLDER_RE.test(s) ? '' : s;
}
// 媒体地址规范化：viewer 预览页地址转媒体流接口，相对地址补 API base（与参考页 lc_nrfb/list.vue 同法）
function mediaUrl(u) {
  let s = String(u == null ? '' : u).trim();
  if (!s) return '';
  if (s.indexOf('/lowCode/preview/viewer') > -1) s = s.replace('/lowCode/preview/viewer', '/lowCode/file/preview');
  const base = import.meta.env.VITE_APP_BASE_API || '';
  if (/^\/lowCode\//.test(s) && base && !s.startsWith(base + '/')) s = base + s;
  return s;
}
// 文件 ID → 媒体流地址（cover_image 存 sys_file 雪花 ID，多图英文逗号拼接）
function toMediaUrl(id) {
  const app = appId.value ? '&appId=' + encodeURIComponent(appId.value) : '';
  return mediaUrl('/lowCode/file/preview?id=' + encodeURIComponent(id) + app);
}
// JSON 安全解析：大整数 fileId 直接 JSON.parse 会丢精度，先给 15 位以上裸数字补引号（同参考页 lc_nrfb/list.vue 的 safeJsonParse）
function parseJsonSafe(text) {
  return JSON.parse(String(text).replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"').replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"'));
}
function parseMediaUrls(val) {
  if (val == null || val === '') return [];
  const s = String(val).trim();
  const looksUrl = (u) => /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/profile\//.test(u) || /^\/common\//.test(u) || /^\/lowCode\//.test(u);
  if (looksUrl(s)) return [mediaUrl(s)];
  // 纯文件 ID：映射为媒体流地址
  if (/^\d+$/.test(s)) return [toMediaUrl(s)];
  if (s.startsWith('[')) {
    try {
      const arr = parseJsonSafe(s);
      if (Array.isArray(arr)) return arr.map(it => {
        if (it == null) return '';
        if (typeof it === 'string') {
          const t = it.trim();
          return looksUrl(t) ? mediaUrl(t) : (/^\d+$/.test(t) ? toMediaUrl(t) : '');
        }
        if (typeof it === 'number') return toMediaUrl(String(it));
        return it.url || it.src || it.fileUrl || '';
      }).filter(Boolean);
      return [];
    } catch (e) { return []; }
  }
  if (s.startsWith('{')) {
    try { const o = parseJsonSafe(s); return [o.url || o.src || o.fileUrl || ''].filter(Boolean); } catch (e) { return []; }
  }
  // 多文件英文逗号拼接串（平台上传组件 listToString 格式；置于 JSON 分支之后，避免拆坏数组串）
  if (s.indexOf(',') > -1) {
    return s.split(',').map(t => t.trim()).filter(Boolean)
      .map(t => (looksUrl(t) ? mediaUrl(t) : (/^\d+$/.test(t) ? toMediaUrl(t) : '')))
      .filter(Boolean);
  }
  return [];
}
function fmtDate(v) {
  if (v == null || v === '') return '';
  const s = cleanVal(v);
  if (!s) return '';
  return s.length > 10 ? s.slice(0, 10) : s;
}
// 发布日期可能为平台占位值（如「发布日期_1」），占位时回退创建时间
function rowDate(row) {
  if (row == null) return '';
  return cleanVal(row.publish_date) || cleanVal(row.create_time) || '';
}
function hashIdx(str) {
  let h = 0;
  const s = String(str == null ? '' : str);
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;
  return h;
}
function catIcon(cat) {
  const name = cat && cat.name;
  if (name && CAT_ICONS[name]) return CAT_ICONS[name];
  return ICON_FALLBACK[hashIdx(name) % ICON_FALLBACK.length];
}
function rowGradient(row) { return GRADIENTS[hashIdx((row && (row.title || row.id)) || '') % GRADIENTS.length]; }

/* ===== 栏目状态：每个栏目带独立 rows/loading ===== */
const pageLoading = ref(true);
const cats = ref([]);

// 第一个栏目作轮播，其余作列表区块
const heroCat = computed(() => cats.value[0] || null);
const listCats = computed(() => cats.value.slice(1));

async function requestService(code, body) {
  const resp = await fetch(apiUrl('/api/lc/data-service/' + code), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-App-Id': appId.value },
    body: JSON.stringify(body || {})
  });
  const json = await resp.json();
  if (json && json.code !== 200) throw new Error((json && json.msg) || '接口异常');
  return json && (json.data !== undefined ? json.data : json);
}
function normalizeRow(row) {
  if (row == null) return row;
  row._summary = cutSummary(row.summary, 60);
  row._thumbUrl = parseMediaUrls(row.cover_image)[0] || '';
  return row;
}
function loadRows(cat) {
  cat.loading = true;
  return requestService(ROWS_SERVICE, { category: cat.name, limit: PAGE_SIZE })
    .then(data => {
      const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : []);
      cat.rows = (Array.isArray(list) ? list : []).map(normalizeRow);
      cat.error = '';
    })
    .catch(e => {
      // 栏目数据加载失败视为空栏目（区块保留并展示空态），仅记录日志
      cat.error = String((e && e.message) || e);
      cat.rows = [];
    })
    .finally(() => { cat.loading = false; });
}
async function loadHome() {
  pageLoading.value = true;
  try {
    const data = await requestService(CATS_SERVICE, {});
    const list = Array.isArray(data) ? data : ((data && data.rows) || []);
    // options 形如「通知公告,政策文件,学习资源,培训动态,考试信息,其他」，按分隔符拆分为栏目数组
    const first = list && list[0];
    const options = String(first && first.options != null ? first.options : '').split(/[,，]/).map(s => s.trim()).filter(Boolean);
    // 首页最多展示到第5行：仅保留前 5 个栏目（首栏目轮播 + 4个栏目区块），栏目6+ 不渲染也不请求
    const arr = options.slice(0, HOME_MAX_CATS).map(name => ({
      id: name,
      name: name,
      rows: [],
      loading: false,
      error: ''
    }));
    cats.value = arr;
    // 并发拉取各栏目内容
    await Promise.all(arr.map(loadRows));
  } catch (e) {
    console.error('游客端手机端首页栏目加载失败:', e);
  } finally {
    pageLoading.value = false;
  }
}

/* ===== 跳转 ===== */
function goDetail(row) {
  if (row == null || row.id == null) return;
  router.push({ path: pageRoot.value + DETAIL_ROUTE, query: { id: row.id } });
}
function goMore(cat) {
  if (cat == null) return;
  router.push({ path: pageRoot.value + LIST_ROUTE, query: { category_id: cat.id } });
}

onMounted(() => {
  document.title = '首页';
  // 读 sys.visitor.* 配置的网站名称拼到标签标题，如「首页 - 在线学习」；配置缺失时保持「首页」
  loadSiteConfig().then(() => {
    const name = (siteConf.siteName || '').trim();
    if (name) document.title = '首页 - ' + name;
  });
  loadHome();
});
</script>

<style scoped>
.m-home {
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
  background: #f0f5fa;
  min-height: 100%;
}

/* ===== 首栏目轮播 ===== */
.m-hero {
  padding: 12px 12px 0;
}

.m-hero-carousel {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.12);
}

.m-hero :deep(.el-carousel__container) {
  border-radius: 12px;
}

.m-hero-slide {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
}

/* 轮播帧背景图：存在上传图片时铺满帧内，深色渐变遮罩保证文字可读（无图时保持原渐变） */
.m-hero-bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.m-hero-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(10, 30, 60, 0.75) 0%, rgba(10, 30, 60, 0.3) 60%, rgba(10, 30, 60, 0.1) 100%);
  pointer-events: none;
}

.m-hero-flag {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 3px 10px;
  border-radius: 12px;
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  box-shadow: 0 2px 8px rgba(238, 90, 36, 0.35);
}

.m-hero-title {
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  margin: 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  position: relative;
  z-index: 1;
}

.m-hero-summary {
  color: rgba(255, 255, 255, 0.85);
  font-size: 13px;
  margin: 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  position: relative;
  z-index: 1;
}

.m-hero-date {
  color: rgba(255, 255, 255, 0.6);
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 5px;
  position: relative;
  z-index: 1;
}

.m-hero-loading {
  height: 190px;
  border-radius: 12px;
  background: linear-gradient(90deg, #e4ecf4 25%, #f1f6fa 50%, #e4ecf4 75%);
  background-size: 200% 100%;
  animation: m-shimmer 1.4s infinite;
}

.m-hero-empty {
  height: 190px;
  border-radius: 12px;
  background: linear-gradient(135deg, #e6eef6 0%, #dbe7f2 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #9db4c8;
}

.m-hero-empty i {
  font-size: 34px;
}

.m-hero-empty p {
  margin: 0;
  font-size: 14px;
  color: #7a8a9a;
}

/* ===== 栏目区块 ===== */
.m-section {
  margin: 14px 12px 0;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.07);
  overflow: hidden;
}

.m-section-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 14px;
  background: linear-gradient(135deg, #e8f0f8 0%, #d6e4f0 50%, #c5d8e8 100%);
}

.m-section-icon {
  font-size: 15px;
  color: #2d5fa8;
  flex-shrink: 0;
}

.m-section-name {
  font-size: 15px;
  font-weight: 700;
  color: #3a4a5a;
  letter-spacing: 0.5px;
}

.m-section-more {
  margin-left: auto;
  font-size: 12px;
  color: #4a6a8a;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 3px;
  white-space: nowrap;
}

.m-section-body {
  padding: 6px 14px 10px;
}

/* 内容条目：左图右文 */
.m-item {
  display: flex;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed #eef2f7;
  cursor: pointer;
}

.m-item:last-child {
  border-bottom: none;
}

.m-item-cover {
  width: 96px;
  height: 68px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.m-cover-1 { background: linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 40%, #3a7bd5 70%, #00d2ff 100%); }
.m-cover-2 { background: linear-gradient(135deg, #0f4d8a 0%, #1e6fc2 40%, #4a90d9 70%, #7db9e8 100%); }
.m-cover-3 { background: linear-gradient(135deg, #1e5799 0%, #2989d8 40%, #7db9e8 70%, #b3d4f0 100%); }
.m-cover-4 { background: linear-gradient(135deg, #123b6d 0%, #1e6fc2 40%, #2d8fd5 70%, #00b4d8 100%); }
.m-cover-5 { background: linear-gradient(135deg, #0a3d62 0%, #1a5fa0 40%, #3a7bd5 70%, #5fa8e8 100%); }

.m-item-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.m-item-icon {
  font-size: 26px;
  color: rgba(255, 255, 255, 0.7);
}

.m-item-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.m-item-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #2d3a4a;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.m-item-summary {
  margin: 0;
  font-size: 12px;
  color: #8a9aa8;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.m-item-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: auto;
}

.m-flag {
  padding: 1px 7px;
  border-radius: 8px;
  font-size: 11px;
  font-weight: 600;
  background: #fef0f0;
  color: #f56c6c;
  flex-shrink: 0;
}

.m-date {
  font-size: 12px;
  color: #a0aab4;
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 空态与骨架 */
.m-empty {
  padding: 26px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: #9db4c8;
}

.m-empty i {
  font-size: 28px;
}

.m-empty p {
  margin: 0;
  font-size: 13px;
  color: #8a9aa8;
}

.m-skeleton {
  padding: 6px 0;
}

.m-skeleton-line {
  height: 68px;
  border-radius: 8px;
  margin-bottom: 10px;
  background: linear-gradient(90deg, #eef2f7 25%, #f8fafc 50%, #eef2f7 75%);
  background-size: 200% 100%;
  animation: m-shimmer 1.4s infinite;
}

@keyframes m-shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* 无栏目兜底 */
.m-home-empty {
  margin: 30px 12px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.07);
  padding: 40px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: #9db4c8;
}

.m-home-empty i {
  font-size: 34px;
}

.m-home-empty p {
  margin: 0;
  font-size: 14px;
  color: #7a8a9a;
}
</style>
