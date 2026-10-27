<template>
  <div class="portal-home">
    <!-- ========== 首行：栏目1（左轮播）+ 栏目2（右列表），格式同 mhwzsy「通知公告区」；栏目存在即渲染，空数据显示占位并保留高度 ========== -->
    <section class="section-block notice-section" v-if="cats.length">
      <div class="section-body">
        <!-- 左半：栏目1 轮播（无内部标题行，轮播铺满，高度 320 恒保留） -->
        <div class="notice-left">
          <!-- 加载中骨架 -->
          <div class="notice-carousel block-skeleton" v-if="duoLeft && duoLeft.loading"></div>
          <template v-else-if="duoLeft && duoLeft.rows.length">
            <el-carousel :interval="4500" height="100%" arrow="hover" indicator-position="none" class="notice-carousel">
              <el-carousel-item v-for="(row, ni) in duoLeft.rows.slice(0, CAROUSEL_MAX)" :key="ni">
                <div class="notice-slide" :style="{ background: rowGradient(row) }" @click="goDetail(row)">
                  <!-- 存在上传图片：图片铺满帧内，深色渐变遮罩保证文字可读；无图时保留原渐变+网格+图标占位 -->
                  <template v-if="row._thumbUrl">
                    <img :src="row._thumbUrl" class="slide-bg-img" alt="" loading="lazy" />
                    <div class="slide-mask"></div>
                  </template>
                  <template v-else>
                    <div class="slide-grid-overlay"></div>
                    <div class="slide-icon">
                      <i :class="catIcon(duoLeft)"></i>
                    </div>
                  </template>
                  <div class="slide-content">
                    <h3 class="slide-title">{{ row.title }}</h3>
                    <p class="slide-summary" v-if="row._summary">{{ row._summary }}</p>
                    <span class="slide-date">{{ fmtDate(rowDate(row)) }}</span>
                  </div>
                  <span v-if="row.is_top === '1' || row.is_recommend === '1'" class="duo-flag">
                    <i class="fa-solid fa-star"></i> {{ row.is_top === '1' ? '置顶' : '推荐' }}
                  </span>
                </div>
              </el-carousel-item>
            </el-carousel>
          </template>
          <!-- 空栏目：占位卡，高度与轮播一致（320） -->
          <div v-else class="notice-carousel notice-empty">
            <i class="fa-regular fa-folder-open empty-icon"></i>
            <p class="empty-text">{{ duoLeft ? duoLeft.name : '内容' }}暂无内容</p>
            <p class="empty-sub">暂无内容</p>
          </div>
        </div>

        <!-- 右半：栏目2 列表（tabs 行 + 首条卡 + 紧凑列表；白卡 320 高恒保留） -->
        <div class="notice-right">
          <div class="notice-tabs-row">
            <div class="tabs-group">
              <span v-if="duoRight" class="tab-item active">{{ duoRight.name }}</span>
            </div>
            <span v-if="duoRight" class="more-link" @click="goMore(duoRight)">更多 <i class="fa-solid fa-arrow-right"></i></span>
          </div>
          <!-- 加载中骨架行 -->
          <div class="notice-list-wrap" v-if="duoRight && duoRight.loading">
            <div class="line-skeleton" v-for="n in 4" :key="n"></div>
          </div>
          <div class="notice-list-wrap" v-else-if="duoRight && duoRight.rows.length">
            <div class="notice-first-card" @click="goDetail(duoRight.rows[0])">
              <h4 class="notice-first-title">
                <span v-if="duoRight.rows[0].is_top === '1' || duoRight.rows[0].is_recommend === '1'" class="urgency-tag mini" :class="duoRight.rows[0].is_top === '1' ? 'urgency-urgent' : 'urgency-important'">
                  {{ duoRight.rows[0].is_top === '1' ? '置顶' : '推荐' }}
                </span>
                {{ duoRight.rows[0].title }}
              </h4>
              <p class="notice-first-summary" v-if="duoRight.rows[0]._summary">{{ duoRight.rows[0]._summary }}</p>
            </div>
            <div class="notice-compact-list" v-for="(row, idx) in duoRight.rows.slice(1, 6)" :key="'r' + idx" @click="goDetail(row)">
              <span class="compact-title">{{ row.title }}</span>
              <span class="compact-date">{{ fmtDate(rowDate(row)) }}</span>
              <span v-if="row.is_top === '1' || row.is_recommend === '1'" class="urgency-tag mini" :class="row.is_top === '1' ? 'urgency-urgent' : 'urgency-important'">
                {{ row.is_top === '1' ? '置顶' : '推荐' }}
              </span>
            </div>
          </div>
          <!-- 空栏目：占位，白卡高度保留 -->
          <div class="notice-list-wrap" v-else>
            <div class="list-empty">
              <i class="fa-regular fa-folder-open empty-icon"></i>
              <p class="empty-text">{{ duoRight ? duoRight.name : '内容' }}暂无内容</p>
              <p class="empty-sub">暂无内容</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 栏目3+：每行一个区块，展示形式同 mhwzsy（第2行=图文卡新闻区，第3行=课程卡网格区，第4行=培训班横卡区，第5行=考场时间线区）；空栏目区块保留标题条与高度；首页最多展示到第5行 ========== -->
    <section class="section-block news-section" v-for="(cat, ci) in tailCats" :key="cat.id">
      <div class="section-title-row">
        <span class="title-icon"><i :class="catIcon(cat)"></i></span>
        <span class="title-name">{{ cat.name }}</span>
        <span class="more-link" @click="goMore(cat)">更多 <i class="fa-solid fa-arrow-right"></i></span>
      </div>
      <div class="section-body">
        <!-- 加载中骨架 -->
        <div class="block-skeleton news-loading" v-if="cat.loading"></div>
        <template v-else-if="cat.rows.length">
          <!-- 第2行（栏目3）：图文卡，同 mhwzsy「新闻资讯区」 -->
          <div class="news-body" v-if="ci === 0">
            <!-- 左：头条卡 -->
            <div class="news-left" @click="goDetail(cat.rows[0])">
              <div class="news-cover" :class="'cover-gradient-' + (((ci % 5) + 1))">
                <img v-if="cat.rows[0]._thumbUrl" :src="cat.rows[0]._thumbUrl" class="cover-img" alt="" loading="lazy" />
                <div v-else class="cover-icon"><i :class="catIcon(cat)"></i></div>
                <span v-if="cat.rows[0].is_top === '1' || cat.rows[0].is_recommend === '1'" class="highlight-badge">
                  <i class="fa-solid fa-star"></i> {{ cat.rows[0].is_top === '1' ? '置顶' : '推荐' }}
                </span>
              </div>
              <div class="news-info">
                <h4 class="news-title-left">{{ cat.rows[0].title }}</h4>
                <p class="news-summary-left" v-if="cat.rows[0]._summary">{{ cat.rows[0]._summary }}</p>
                <div class="news-meta">
                  <span v-if="cleanVal(cat.rows[0].source)"><i class="fa-solid fa-user"></i> {{ cleanVal(cat.rows[0].source) }}</span>
                  <span v-if="cleanVal(cat.rows[0].author)"><i class="fa-solid fa-feather"></i> {{ cleanVal(cat.rows[0].author) }}</span>
                  <span><i class="fa-solid fa-calendar"></i> {{ fmtDate(rowDate(cat.rows[0])) }}</span>
                  <span v-if="cleanNum(cat.rows[0].view_count)"><i class="fa-solid fa-eye"></i> {{ cleanNum(cat.rows[0].view_count) }}</span>
                </div>
              </div>
            </div>
            <!-- 右：mini 卡（最多两条；仅 1 条时补占位卡保持右列高度） -->
            <div class="news-right">
              <div class="news-mini-item" v-for="(row, idx) in cat.rows.slice(1, 3)" :key="'m' + idx" @click="goDetail(row)">
                <div class="mini-text">
                  <h4 class="mini-title">{{ row.title }}</h4>
                  <p class="mini-summary" v-if="row._summary">{{ row._summary }}</p>
                  <div class="news-meta">
                    <span v-if="cleanVal(row.source)"><i class="fa-solid fa-user"></i> {{ cleanVal(row.source) }}</span>
                    <span v-if="cleanVal(row.author)"><i class="fa-solid fa-feather"></i> {{ cleanVal(row.author) }}</span>
                    <span><i class="fa-solid fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
                  </div>
                </div>
                <div class="mini-cover" :class="'cover-gradient-' + ((((ci + idx + 1) % 5) + 1))">
                  <img v-if="row._thumbUrl" :src="row._thumbUrl" class="cover-img" alt="" loading="lazy" />
                  <div v-else class="cover-icon"><i :class="catIcon(cat)"></i></div>
                  <span v-if="row.is_top === '1' || row.is_recommend === '1'" class="highlight-badge small">
                    <i class="fa-solid fa-star"></i>
                  </span>
                </div>
              </div>
              <div class="news-mini-item mini-placeholder" v-if="cat.rows.length === 1">
                <div class="mini-text">
                  <p class="mini-summary placeholder-text">更多内容请点击右上角「更多」查看</p>
                </div>
              </div>
            </div>
          </div>
          <!-- 第3行（栏目4）：课程卡网格，同 mhwzsy「网络课程资源区」 -->
          <div class="course-grid" v-else-if="ci === 1">
            <div class="course-card" v-for="(row, idx) in cat.rows" :key="'co' + idx" @click="goDetail(row)">
              <div class="course-cover" :class="'cover-gradient-' + ((idx % 5) + 1)">
                <img v-if="row._thumbUrl" :src="row._thumbUrl" class="cover-img" alt="" loading="lazy" />
                <div v-else class="cover-icon"><i :class="catIcon(cat)"></i></div>
                <span v-if="row.is_top === '1' || row.is_recommend === '1'" class="course-price">
                  {{ row.is_top === '1' ? '置顶' : '推荐' }}
                </span>
              </div>
              <div class="course-info">
                <h4 class="course-name">{{ row.title }}</h4>
                <div class="course-meta">
                  <span v-if="cleanVal(row.source)"><i class="fa-solid fa-user"></i> {{ cleanVal(row.source) }}</span>
                  <span v-if="cleanVal(row.author)"><i class="fa-solid fa-feather"></i> {{ cleanVal(row.author) }}</span>
                  <span v-if="!cleanVal(row.source) && !cleanVal(row.author)"><i class="fa-solid fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
                </div>
                <div class="course-bottom">
                  <span class="hot-score" v-if="cleanNum(row.view_count)"><i class="fa-solid fa-fire"></i> {{ cleanNum(row.view_count) }} 热度</span>
                  <span class="hot-score" v-else><i class="fa-regular fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
                  <button class="btn-learn" @click.stop="goDetail(row)">查看详情</button>
                </div>
              </div>
            </div>
          </div>
          <!-- 第4行（栏目5）：培训班横卡，同 mhwzsy「网上培训班资源区」 -->
          <div class="train-grid" v-else-if="ci === 2">
            <div class="train-card" v-for="(row, idx) in cat.rows" :key="'tr' + idx" @click="goDetail(row)">
              <div class="train-cover" :class="'cover-gradient-' + ((idx % 5) + 1)">
                <img v-if="row._thumbUrl" :src="row._thumbUrl" class="cover-img" alt="" loading="lazy" />
                <div v-else class="cover-icon"><i :class="catIcon(cat)"></i></div>
              </div>
              <div class="train-info">
                <h4 class="train-title">{{ row.title }}</h4>
                <div class="train-meta">
                  <span v-if="cleanVal(row.source)"><i class="fa-solid fa-user"></i> {{ cleanVal(row.source) }}</span>
                  <span v-if="cleanVal(row.author)"><i class="fa-solid fa-feather"></i> {{ cleanVal(row.author) }}</span>
                  <span><i class="fa-solid fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
                  <span v-if="cleanNum(row.view_count)"><i class="fa-solid fa-eye"></i> {{ cleanNum(row.view_count) }} 浏览</span>
                </div>
                <p class="train-summary" v-if="row._summary">{{ row._summary }}</p>
              </div>
            </div>
          </div>
          <!-- 第5行（栏目6）：考场时间线，同 mhwzsy「在线考场资源区」；栏目7+ 不展示 -->
          <div class="exam-timeline" v-else>
            <div class="exam-timeline-item" v-for="(row, idx) in cat.rows" :key="'ex' + idx" @click="goDetail(row)">
              <div class="timeline-dot" :class="(row.is_top === '1' || row.is_recommend === '1') ? 'dot-active' : ''">
                <i class="fa-solid fa-circle"></i>
              </div>
              <div class="exam-card">
                <div class="exam-card-top">
                  <h4 class="exam-title">{{ row.title }}</h4>
                  <span v-if="row.is_top === '1' || row.is_recommend === '1'" class="exam-status" :class="row.is_top === '1' ? 'status-top' : 'status-rec'">
                    {{ row.is_top === '1' ? '置顶' : '推荐' }}
                  </span>
                </div>
                <div class="exam-meta">
                  <span v-if="cleanVal(row.source)"><i class="fa-solid fa-user"></i> {{ cleanVal(row.source) }}</span>
                  <span v-if="cleanVal(row.author)"><i class="fa-solid fa-feather"></i> {{ cleanVal(row.author) }}</span>
                  <span><i class="fa-solid fa-calendar"></i> {{ fmtDate(rowDate(row)) }}</span>
                  <span v-if="cleanNum(row.view_count)"><i class="fa-solid fa-eye"></i> {{ cleanNum(row.view_count) }} 浏览</span>
                </div>
                <button class="btn-enter-exam" @click.stop="goDetail(row)"><i class="fa-solid fa-arrow-right"></i> 查看详情</button>
              </div>
            </div>
          </div>
        </template>
        <!-- 空栏目：区块保留（标题条在上方），正文以占位卡展示并保留高度 -->
        <div class="section-empty" v-else>
          <i class="fa-regular fa-folder-open empty-icon"></i>
          <p class="empty-text">{{ cat.name }}暂无内容</p>
          <p class="empty-sub">暂无内容</p>
        </div>
      </div>
    </section>

    <!-- 栏目配置加载失败/无任何栏目时兜底 -->
    <div class="home-empty" v-if="!pageLoading && !cats.length">
      <i class="fa-regular fa-folder-open empty-icon"></i>
      <p class="empty-text">暂无栏目数据</p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';

const route = useRoute();
const router = useRouter();

/* ===== 可编辑常量（模板发布/本地调试前可修改） ===== */
const CATS_SERVICE = 'visitor_lc_nrfb_cats';        // 栏目获取数据服务（读 lc_nrfb.category_id 元数据 options，逗号分隔栏目名）
const ROWS_SERVICE = 'visitor_lc_nrfb_home_rows';   // 栏目内容数据服务（按栏目名精确匹配，仅审核通过，置顶优先+创建时间倒序+limit）
const DETAIL_ROUTE = '/dynamic/lc_nrfb/visitor-form'; // 详情页（内容发布游客端表单页）
const LIST_ROUTE = '/dynamic/lc_nrfb/visitor-list';   // 列表页（内容发布游客端列表页）
const PAGE_SIZE = 6;                                  // 每栏目取条数
const CAROUSEL_MAX = 5;                               // 首行轮播最大帧数
const HOME_MAX_CATS = 6;                              // 首页最多展示栏目数（第1行双栏目 + 4个单栏目行 = 最多5行）
// 栏目图标：与栏目语义匹配（与 mhwzsy 区块图标风格一致），未命中时回退图标池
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

/* ===== 站点配置：读 sys.visitor.* 匿名 config 接口（与头部模板 visitor_header_v01 同源同法） ===== */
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
      const resp = await fetch(apiUrl('/system/config/configKey/' + key));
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
/* ===== 页面根前缀：游客端列表/详情页挂在门户壳 /portal 下，取当前路由 /dynamic/ 之前的层级（本地调试与模板挂载均正确），缺省 appId+/portal ===== */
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
function cleanNum(v) {
  const s = cleanVal(v);
  return s && /^\d+$/.test(s) ? s : '';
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

// 栏目存在即参与展示（空栏目区块保留占位高度，不再整块隐藏）
const duoLeft = computed(() => cats.value[0] || null);
const duoRight = computed(() => cats.value[1] || null);
const tailCats = computed(() => cats.value.slice(2));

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
  row._summary = cutSummary(row.summary, 100);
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
    // 首页最多展示到第5行：仅保留前 6 个栏目（第1行双栏目 + 第2~5行各一栏目），栏目7+ 不渲染也不请求
    const arr = options.slice(0, HOME_MAX_CATS).map(name => ({
      id: name,
      name: name,
      item_count: 0,
      rows: [],
      loading: false,
      error: ''
    }));
    cats.value = arr;
    // 并发拉取各栏目内容
    await Promise.all(arr.map(loadRows));
  } catch (e) {
    console.error('游客端首页栏目加载失败:', e);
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
  // 参考头部模板：读 sys.visitor.* 配置的网站名称拼到标签标题，如「首页 - 在线学习」；配置缺失时保持「首页」
  loadSiteConfig().then(() => {
    const name = (siteConf.siteName || '').trim();
    if (name) document.title = '首页 - ' + name;
  });
  loadHome();
});
onUnmounted(() => {
  // el-carousel 自身管理轮播定时器，无需额外清理
});
</script>

<style scoped>
/* ===== 游客端首页模板 v3：区块结构与样式与 mhwzsy_4075_0 门户首页 1:1 对齐（浅灰蓝底平铺 + 蓝灰渐变标题条 + notice/news 双形态），数据为 lc_nrfb 动态栏目；空栏目保留区块与高度 ===== */
.portal-home {
  font-family: 'Microsoft YaHei', 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
  background: #f0f5fa;
  overflow-x: hidden;
  font-size: 14px;
}

/* ===== 通用 section（同 mhwzsy：1200 居中，蓝灰渐变标题条） ===== */
.section-block {
  max-width: 1200px;
  margin: 0 auto;
  padding: 28px 20px;
  position: relative;
}
.section-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-radius: 8px;
  background: linear-gradient(135deg, #e8f0f8 0%, #d6e4f0 50%, #c5d8e8 100%);
  margin-bottom: 18px;
}
.title-icon { font-size: 16px; color: #2d5fa8; flex-shrink: 0; }
.title-name { font-size: 16px; font-weight: 700; color: #3a4a5a; letter-spacing: 1px; }
.more-link {
  margin-left: auto;
  font-size: 14px;
  color: #4a6a8a;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: all 0.3s;
  white-space: nowrap;
}
.more-link:hover { color: #1a3a6c; }
.section-body { position: relative; }

/* ===== 首行双子（同 mhwzsy 通知公告区） ===== */
.notice-section .section-body {
  display: flex;
  gap: 20px;
  align-items: stretch;
}
.notice-left {
  flex: 1;
  min-width: 0;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.1);
}
.notice-carousel {
  height: 100%;
  min-height: 320px;
}
.notice-slide {
  height: 100%;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px;
  cursor: pointer;
  position: relative;
  transition: all 0.3s;
}
.notice-slide:hover { filter: brightness(1.1); }
.slide-grid-overlay {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255,255,255,0.08) 1px, transparent 1px),
  linear-gradient(90deg, rgba(255,255,255,0.08) 1px, transparent 1px);
  background-size: 30px 30px;
  pointer-events: none;
}
/* 轮播帧背景图：存在上传图片时铺满帧内，深色渐变遮罩保证文字可读（无图时保持原渐变+图标） */
.slide-bg-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.slide-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(10, 30, 60, 0.75) 0%, rgba(10, 30, 60, 0.35) 55%, rgba(10, 30, 60, 0.12) 100%);
  pointer-events: none;
}
.slide-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 22px;
  flex-shrink: 0;
  z-index: 2;
}
.slide-content { z-index: 2; min-width: 0; }
.slide-title {
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 8px;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.slide-summary {
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
  margin: 0 0 10px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.slide-date { color: rgba(255, 255, 255, 0.6); font-size: 13px; }
.duo-flag {
  position: absolute;
  top: 14px;
  right: 14px;
  z-index: 3;
  padding: 3px 10px;
  border-radius: 12px;
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  box-shadow: 0 2px 8px rgba(238, 90, 36, 0.35);
}
.notice-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 14px 16px;
  min-height: 320px;
}
.notice-tabs-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  border-bottom: 1px solid #e8eef5;
}
.tabs-group { display: flex; gap: 6px; min-width: 0; }
.tab-item {
  padding: 5px 14px;
  font-size: 14px;
  cursor: pointer;
  border-radius: 16px;
  transition: all 0.3s;
  color: #5a6a7a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tab-item.active {
  background: #2d5fa8;
  color: #fff;
}
.notice-list-wrap {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #c5d8e8 transparent;
  padding-top: 10px;
}
.notice-first-card {
  background: #f7fafd;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.3s;
  border-left: 3px solid #2d5fa8;
}
.notice-first-card:hover {
  background: #edf3f9;
  box-shadow: 0 2px 10px rgba(10, 30, 60, 0.08);
}
.notice-first-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  line-height: 1.4;
}
.notice-first-title .urgency-tag {
  display: inline-block;
  margin-right: 8px;
  vertical-align: 2px;
}
.notice-first-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notice-compact-list {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border-bottom: 1px dashed #e8eef5;
  cursor: pointer;
  transition: all 0.2s;
}
.notice-compact-list:hover { background: #f7fafd; }
.notice-compact-list:hover .compact-title { color: #2d5fa8; }
.compact-title {
  flex: 1;
  font-size: 14px;
  color: #4a5a6a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s;
}
.compact-date {
  font-size: 13px;
  color: #a0aab4;
  flex-shrink: 0;
}
/* 置顶/推荐小标签（沿用 mhwzsy urgency-tag 形态） */
.urgency-tag {
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
  white-space: nowrap;
}
.urgency-urgent { background: #fef0f0; color: #f56c6c; }
.urgency-important { background: #fdf6ec; color: #e6a23c; }
.urgency-tag.mini { padding: 1px 6px; font-size: 11px; }

/* ===== 单栏目区块（同 mhwzsy 新闻资讯区） ===== */
.news-body {
  display: flex;
  gap: 20px;
  align-items: stretch;
}
.news-left {
  flex: 1.3;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  cursor: pointer;
  transition: all 0.3s;
}
.news-left:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.14);
  transform: translateY(-2px);
}
.news-cover {
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  cursor: pointer;
  overflow: hidden;
}
.news-cover .cover-icon {
  font-size: 48px;
  color: rgba(255, 255, 255, 0.7);
}
.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.highlight-badge {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 4px 10px;
  border-radius: 12px;
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  box-shadow: 0 2px 8px rgba(238, 90, 36, 0.3);
}
.highlight-badge.small {
  top: 6px;
  left: 6px;
  padding: 2px 6px;
  font-size: 10px;
}
.news-info {
  padding: 14px 18px;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.news-title-left {
  font-size: 18px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.news-summary-left {
  font-size: 14px;
  color: #6a7a8a;
  margin: 0 0 12px;
  line-height: 1.7;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.news-meta {
  display: flex;
  gap: 14px;
  font-size: 13px;
  color: #909399;
  flex-wrap: wrap;
}
.news-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}
.news-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.news-mini-item {
  flex: 1;
  background: #fff;
  border-radius: 10px;
  padding: 14px 16px;
  display: flex;
  align-items: center;
  gap: 14px;
  cursor: pointer;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
  min-height: 0;
}
.news-mini-item:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.14);
  transform: translateY(-2px);
}
.mini-text { flex: 1; min-width: 0; }
.mini-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 6px;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.mini-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 0 0 8px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.mini-cover {
  width: 120px;
  height: 80px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  flex-shrink: 0;
  overflow: hidden;
}
.mini-cover .cover-icon {
  font-size: 24px;
  color: rgba(255, 255, 255, 0.7);
}
.mini-placeholder { cursor: default; box-shadow: none; border: 1px dashed #d3dee8; background: #fafcfe; }
.mini-placeholder:hover { transform: none; box-shadow: none; }
.placeholder-text { color: #b0bcc8 !important; text-align: center; -webkit-line-clamp: 2; margin: 0 !important; }

/* 封面渐变（同 mhwzsy 五色） */
.cover-gradient-1 { background: linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 40%, #3a7bd5 70%, #00d2ff 100%); }
.cover-gradient-2 { background: linear-gradient(135deg, #0f4d8a 0%, #1e6fc2 40%, #4a90d9 70%, #7db9e8 100%); }
.cover-gradient-3 { background: linear-gradient(135deg, #1e5799 0%, #2989d8 40%, #7db9e8 70%, #b3d4f0 100%); }
.cover-gradient-4 { background: linear-gradient(135deg, #0a3d62 0%, #1a5fa0 40%, #3a7bd5 70%, #5fa8e8 100%); }
.cover-gradient-5 { background: linear-gradient(135deg, #123b6d 0%, #1e6fc2 40%, #2d8fd5 70%, #00b4d8 100%); }

/* ===== 第3行：课程卡网格（同 mhwzsy 网络课程资源区；cover 右上角徽章=置顶/推荐） ===== */
.course-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.course-card {
  background: #fff;
  border-radius: 10px;
  overflow: hidden;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
}
.course-card:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.15);
  transform: translateY(-3px);
}
.course-cover {
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}
.course-cover .cover-icon {
  font-size: 36px;
  color: rgba(255, 255, 255, 0.7);
}
.course-price {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 3px 8px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  backdrop-filter: blur(4px);
  white-space: nowrap;
}
.course-info {
  padding: 12px 14px;
}
.course-name {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.course-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
  color: #909399;
  margin-bottom: 10px;
  min-height: 34px;
}
.course-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.course-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.hot-score {
  font-size: 13px;
  color: #e6a23c;
  font-weight: 600;
  white-space: nowrap;
}
.btn-learn {
  padding: 5px 12px;
  border-radius: 14px;
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  color: #fff;
  font-size: 13px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
}
.btn-learn:hover {
  box-shadow: 0 2px 12px rgba(45, 95, 168, 0.4);
}

/* ===== 第4行：培训班横卡（同 mhwzsy 网上培训班资源区；摘要行替代进度条位） ===== */
.train-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}
.train-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  display: flex;
  gap: 18px;
  align-items: center;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
}
.train-card:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.15);
  transform: translateY(-2px);
}
.train-cover {
  width: 130px;
  height: 90px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  position: relative;
  overflow: hidden;
}
.train-cover .cover-icon {
  font-size: 30px;
  color: rgba(255, 255, 255, 0.7);
}
.train-info {
  flex: 1;
  min-width: 0;
}
.train-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.train-meta {
  display: flex;
  gap: 12px;
  font-size: 13px;
  color: #6a7a8a;
  flex-wrap: wrap;
  margin-bottom: 8px;
}
.train-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}
.train-summary {
  margin: 0;
  font-size: 13px;
  color: #909399;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ===== 第5行起：考场时间线（同 mhwzsy 在线考场资源区；状态胶囊=置顶/推荐） ===== */
.exam-timeline {
  position: relative;
  padding-left: 28px;
}
.exam-timeline::before {
  content: '';
  position: absolute;
  left: 6px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: linear-gradient(180deg, #2d5fa8, #3a7bd5, #00d2ff, #d6e4f0);
  border-radius: 1px;
}
.exam-timeline-item {
  position: relative;
  margin-bottom: 14px;
  cursor: pointer;
}
.timeline-dot {
  position: absolute;
  left: -28px;
  top: 20px;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #fff;
  border: 2.5px solid #2d5fa8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 6px;
  color: #2d5fa8;
  z-index: 2;
}
.timeline-dot.dot-active {
  border-color: #00d2ff;
  color: #00d2ff;
  box-shadow: 0 0 8px rgba(0, 210, 255, 0.6);
}
.exam-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
}
.exam-card:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.15);
  transform: translateY(-2px);
}
.exam-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}
.exam-title {
  flex: 1;
  min-width: 0;
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.exam-status {
  flex-shrink: 0;
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}
.status-top { background: #fef0f0; color: #f56c6c; }
.status-rec { background: #fdf6ec; color: #e6a23c; }
.exam-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #6a7a8a;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.exam-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}
.btn-enter-exam {
  padding: 6px 16px;
  border-radius: 16px;
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  color: #fff;
  font-size: 13px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 5px;
}
.btn-enter-exam:hover {
  box-shadow: 0 3px 14px rgba(45, 95, 168, 0.4);
}

/* ===== 空态占位：区域存在且高度保留（同有数据高度：轮播/右卡 320，栏目区约 330） ===== */
.notice-empty {
  background: linear-gradient(135deg, #e6eef6 0%, #dbe7f2 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.list-empty {
  height: 100%;
  min-height: 250px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.section-empty {
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  min-height: 330px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.empty-icon { font-size: 36px; color: #9db4c8; }
.empty-text { margin: 4px 0 0; font-size: 15px; color: #7a8a9a; font-weight: 600; }
.empty-sub { margin: 0; font-size: 13px; color: #a5b4c2; }
.home-empty {
  max-width: 1200px;
  margin: 40px auto;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  min-height: 300px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

/* ===== 加载骨架（色系贴近页面浅灰蓝底） ===== */
.block-skeleton {
  background: linear-gradient(90deg, #e4ecf4 25%, #f1f6fa 50%, #e4ecf4 75%);
  background-size: 200% 100%;
  animation: hm-shimmer 1.4s infinite;
  border-radius: 10px;
}
.notice-carousel.block-skeleton { min-height: 320px; }
.news-loading { min-height: 330px; }
.line-skeleton {
  height: 44px;
  border-radius: 8px;
  margin-bottom: 10px;
  background: linear-gradient(90deg, #eef2f7 25%, #f8fafc 50%, #eef2f7 75%);
  background-size: 200% 100%;
  animation: hm-shimmer 1.4s infinite;
}
@keyframes hm-shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* 响应式（同 mhwzsy 折叠规则） */
@media (max-width: 900px) {
  .notice-section .section-body { flex-direction: column; }
  .news-body { flex-direction: column; }
  .course-grid { grid-template-columns: repeat(2, 1fr); }
  .train-grid { grid-template-columns: 1fr; }
}
@media (max-width: 600px) {
  .section-block { padding: 18px 12px; }
  .news-mini-item { flex-direction: column; }
  .mini-cover { width: 100%; height: 100px; }
  .course-grid { grid-template-columns: 1fr; }
  .train-grid { grid-template-columns: 1fr; }
  .train-card { flex-direction: column; align-items: flex-start; }
  .train-cover { width: 100%; height: 120px; }
}
</style>
