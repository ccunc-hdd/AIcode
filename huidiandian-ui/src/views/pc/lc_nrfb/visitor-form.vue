<template>
  <div class="vfm-page">
    <main class="vfm-main">
      <div class="vfm-container" :class="{ 'vfm-no-side': !showSidebar }">
        <!-- 左栏分类树（点击跳回列表页并携带分类） -->
        <aside class="vfm-left" v-if="showSidebar">
          <div class="vfm-left-title"><i class="fa-solid fa-layer-group"></i> 分类筛选</div>
          <div class="vfm-cat-card" @click="goListWithCat('0')">
            <i class="fa-solid fa-list-ul vfm-cat-icon"></i>
            <span>全部内容发布</span>
            <i class="fa-solid fa-arrow-right vfm-cat-arrow"></i>
          </div>
          <div v-for="cat in treeData" :key="cat.id" class="vfm-cat-card" @click="goListWithCat(cat.id)">
            <i class="fa-solid fa-folder-open vfm-cat-icon"></i>
            <span class="vfm-cat-name">{{ cat.name }}</span>
            <span v-if="cat.item_count != null" class="vfm-cat-count">{{ cat.item_count }}</span>
          </div>
          <div v-if="treeLoading" class="vfm-tree-loading"><i class="fa-solid fa-spinner fa-spin"></i> 加载中...</div>
        </aside>
        <!-- 详情内容 -->
        <div class="vfm-content">
          <div class="vfm-back-row">
            <el-button text class="vfm-back-btn" @click="goBack">
              <i class="fa-solid fa-arrow-left"></i> 返回列表
            </el-button>
            <span class="vfm-breadcrumb" v-if="CAT_FIELD && detail">
              <i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || '全部' }}
            </span>
          </div>
          <div class="vfm-detail-card">
            <div v-if="loading" class="vfm-empty-tip">
              <i class="fa-solid fa-spinner fa-spin"></i> 数据加载中...
            </div>
            <div v-else-if="!detail" class="vfm-empty-tip">
              <i class="fa-solid fa-circle-exclamation"></i> 未找到相关数据
              <div class="vfm-empty-action"><el-button type="primary" @click="goBack">返回列表</el-button></div>
            </div>
            <template v-else>
              <!-- 标题区 -->
              <h1 class="vfm-title">{{ detail['title'] || '内容发布' }}</h1>
              <p v-if="detail['subtitle']" class="vfm-subtitle">{{ detail['subtitle'] }}</p>
              <!-- 上区信息行（一行 meta：分类/时间/列表显示字段同行横排，图标+值，不展示标签名称；与分类/时间重复的字段不再重复展示） -->
              <div class="vfm-meta-row">
                <span v-if="CAT_FIELD"><i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || '-' }}</span>
                <span><i class="fa-regular fa-clock"></i> {{ fmtDate(detail.create_time) }}</span>
                <span v-for="(c, gi) in GRID_COLS" :key="gi">
                  <i :class="infoIconOf(c)"></i> {{ fmtCell(c, detail) }}
                </span>
              </div>
              <div class="vfm-rule"></div>
              <!-- 多行文本（不展示字段标签标题行） -->
              <div v-for="(c, si) in TEXTAREA_COLS" :key="'ta' + si" class="vfm-sec">
                <div class="vfm-sec-text">{{ detail[c.columnName] || '-' }}</div>
              </div>
              <!-- 其余简易字段 -->
              <div class="vfm-sec">
                <div class="vfm-info-grid">
                  <div v-for="(c, gi) in SIMPLE_COLS" :key="'s' + gi" class="vfm-info-item">
                    <span class="vfm-info-label">{{ c.label }}</span>
                    <span class="vfm-info-value">{{ fmtCell(c, detail) }}</span>
                  </div>
                </div>
              </div>
              <!-- 视频 -->
              <div v-if="hasMediaVal(detail['video_file'])" class="vfm-sec">
                <video v-if="mediaUrlOf(detail['video_file'])" :src="mediaUrlOf(detail['video_file'])" controls class="vfm-player"></video>
                <div v-else class="vfm-sec-text">{{ detail['video_file'] }}</div>
              </div>
              <!-- 音频 -->
              <div v-if="hasMediaVal(detail['audio_file'])" class="vfm-sec">
                <audio v-if="mediaUrlOf(detail['audio_file'])" :src="mediaUrlOf(detail['audio_file'])" controls class="vfm-player vfm-audio"></audio>
                <div v-else class="vfm-sec-text">{{ detail['audio_file'] }}</div>
              </div>
              <!-- 图片（轮播展示，样式参考新闻资讯详情页） -->
              <div v-if="urlsOf(detail['cover_image']).length > 0" class="vfm-carousel-wrap">
                <el-carousel :interval="4000" arrow="hover" indicator-position="outside" height="280px">
                  <el-carousel-item v-for="(u, ui) in urlsOf(detail['cover_image'])" :key="ui">
                    <!-- 点击放大走 el-image 预览层，避免直接打开媒体流地址产生乱码 -->
                    <el-image :src="u" fit="cover" :preview-src-list="urlsOf(detail['cover_image'])" :initial-index="ui" preview-teleported class="vfm-carousel-img" />
                  </el-carousel-item>
                </el-carousel>
              </div>
              <!-- 正文详情 -->
              <div v-if="hasMediaVal(detail['content'])" class="vfm-sec">
                <div class="vfm-rich" v-html="detail['content']"></div>
              </div>
              <!-- 附件资料（卡片样式参考新闻资讯详情页，含文件大小与下载按钮） -->
              <div v-if="hasMediaVal(detail['attachment'])" class="vfm-sec vfm-attach-sec">
                <h3 class="vfm-sec-title"><i class="fa-solid fa-paperclip"></i> 附件资料</h3>
                <div class="vfm-file-list">
                  <div v-for="(fl, fi) in filesOf(detail, 'attachment')" :key="fi" class="vfm-file-item">
                    <div class="vfm-file-icon"><i :class="fileIconOf(fl.name)"></i></div>
                    <div class="vfm-file-info">
                      <span class="vfm-file-name">{{ fl.name }}</span>
                      <span v-if="fmtSize(fl.size)" class="vfm-file-size">{{ fmtSize(fl.size) }}</span>
                    </div>
                    <button v-if="fl.id && fileKindOf(fl.name)" type="button" class="vfm-file-preview" @click.stop="previewFile(fl)">预览</button>
                    <button v-if="fl.id" type="button" class="vfm-file-download" @click.stop="downloadFile(fl)"><i class="fa-solid fa-download"></i> 下载</button>
                    <a v-else-if="fl.url" :href="fl.url" target="_blank" rel="noopener" class="vfm-file-download"><i class="fa-solid fa-download"></i> 下载</a>
                  </div>
                </div>
              </div>
            </template>
          </div>
        </div>
      </div>
    </main>
    <!-- 附件在线预览弹层（Blob 预览，避免直接打开媒体流地址乱码） -->
    <el-dialog v-model="previewVisible" :title="previewState.name || '文件预览'" width="90%" top="6vh" append-to-body class="vfm-preview-dialog" @closed="closePreview">
      <img v-if="previewState.kind === 'image'" :src="previewState.url" class="vfm-preview-media" alt="" />
      <video v-else-if="previewState.kind === 'video'" :src="previewState.url" controls class="vfm-preview-media"></video>
      <audio v-else-if="previewState.kind === 'audio'" :src="previewState.url" controls class="vfm-preview-audio"></audio>
      <iframe v-else-if="previewState.kind === 'iframe'" :src="previewState.url" class="vfm-preview-frame" title="文件预览"></iframe>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';

const route = useRoute();
const router = useRouter();

const appId = 'nlqp2t';
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);
const portalName = '';
const MODULE_NAME = '内容发布';
const LIST_SERVICE = 'visitor_lc_nrfb_list';
const DETAIL_SERVICE = 'visitor_lc_nrfb_detail';
const FILES_SERVICE = 'visitor_lc_nrfb_files';
// 需要展示文件名/大小的附件列（值非空时异步联查 sys_file 回填 <col>Names / <col>Sizes）
const FILE_COLS = ["attachment"];
// 分类字段为文本选项：左树直接使用字段静态 options（无需树数据服务）
const TREE_OPTIONS = [{"label":"通知公告","value":"通知公告"},{"label":"行业资讯","value":"行业资讯"},{"label":"解决方案","value":"解决方案"},{"label":"产品发布","value":"产品发布"},{"label":"政策文件","value":"政策文件"},{"label":"资料下载","value":"资料下载"},{"label":"学习交流","value":"学习交流"},{"label":"使用帮助","value":"使用帮助"},{"label":"关于我们","value":"关于我们"}];
const TITLE_FIELD = 'title';
const SECOND_TEXT_FIELD = 'subtitle';
const CAT_FIELD = 'category_id';
const CAT_NAME_FIELD = 'category_idName';
const GRID_COLS = [{"columnName":"content_type","label":"内容类型","componentType":"select"},{"columnName":"source","label":"来源","componentType":"input"},{"columnName":"author","label":"作者","componentType":"input"},{"columnName":"publish_date","label":"发布日期","componentType":"date-picker"}];
const TEXTAREA_COLS = [{"columnName":"summary","label":"内容摘要","componentType":"textarea"}];
const SIMPLE_COLS = [{"columnName":"is_top","label":"是否置顶","componentType":"switch"},{"columnName":"is_recommend","label":"是否推荐","componentType":"switch"},{"columnName":"view_count","label":"浏览量","componentType":"input-number"},{"columnName":"audit_state","label":"审核状态","componentType":"select"},{"columnName":"link_url","label":"外链地址","componentType":"input"},{"columnName":"resource_url","label":"资源链接","componentType":"input"}];
const TABS = [];

const detail = ref(null);
const loading = ref(false);
const treeData = ref([]);
const treeLoading = ref(false);
const showSidebar = ref(true);
const activeTabName = ref('');
const tabRows = reactive({});
const tabLoading = reactive({});

/* ---------- 通用工具 ---------- */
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
function fmtSize(bytes) {
  const n = Number(bytes);
  if (bytes == null || bytes === '' || isNaN(n) || n <= 0) return '';
  if (n < 1024) return n + ' B';
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB';
  if (n < 1024 * 1024 * 1024) return (n / (1024 * 1024)).toFixed(1) + ' MB';
  return (n / (1024 * 1024 * 1024)).toFixed(2) + ' GB';
}
const MEDIA_TYPES = ['upload', 'upload-file', 'file', 'upload-image', 'image', 'image-upload', 'audio', 'video'];
const SELECT_TYPES = ['select', 'radio', 'cascader', 'tree-select', 'transfer', 'checkbox', 'checkbox-group', 'dept'];
const DATE_TYPES = ['date-picker', 'time-picker', 'time-select', 'datetime'];
function fmtCell(c, row) {
  const raw = row[c.columnName];
  if (MEDIA_TYPES.indexOf(c.componentType) >= 0) return hasMediaVal(raw) ? '有' : '-';
  if (c.componentType === 'switch') return fmtSwitch(raw);
  if (raw == null || raw === '') {
    const nv = row[c.columnName + 'Name'];
    return nv != null && nv !== '' ? nv : '-';
  }
  if (SELECT_TYPES.indexOf(c.componentType) >= 0) {
    const nv = row[c.columnName + 'Name'];
    return nv != null && nv !== '' ? nv : raw;
  }
  if (DATE_TYPES.indexOf(c.componentType) >= 0) return fmtDate(raw);
  return raw;
}
function infoIconOf(c) {
  const t = c && c.componentType ? String(c.componentType) : '';
  if (DATE_TYPES.indexOf(t) >= 0) return 'fa-solid fa-calendar-days';
  if (SELECT_TYPES.indexOf(t) >= 0) return 'fa-solid fa-tag';
  if (t === 'switch') return 'fa-solid fa-toggle-on';
  return 'fa-solid fa-circle-info';
}
function hasMediaVal(val) {
  if (val == null) return false;
  const s = String(val).trim();
  if (s === '' || s === '[]' || s === '{}' || s === 'null' || s === 'undefined') return false;
  return true;
}
function looksUrl(u) {
  return /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/profile\//.test(u) || /^\/common\//.test(u) || /^\/lowCode\//.test(u);
}
function parseItems(val) {
  if (val == null || val === '') return [];
  const s = String(val).trim();
  if (s.startsWith('[')) {
    try {
      const arr = JSON.parse(s);
      if (Array.isArray(arr)) return arr;
      return [];
    } catch (e) { return []; }
  }
  if (s.startsWith('{')) {
    try { return [JSON.parse(s)]; } catch (e) { return []; }
  }
  return [];
}
function toMediaUrl(id) {
  return '/lowCode/file/preview?id=' + id + '&appId=' + appId;
}
function urlsOf(val) {
  if (val == null) return [];
  const s = String(val).trim();
  if (looksUrl(s)) return [s];
  // 纯文件 ID（业务表存 sys_file 雪花 ID）：映射为流接口地址
  if (/^\d+$/.test(s)) return [toMediaUrl(s)];
  // 平台上传组件多值格式：逗号分隔的 ID/URL 串（多图）
  if (s.indexOf(',') > -1) return s.split(',').map(t => t.trim()).filter(Boolean).map(t => (looksUrl(t) ? t : (/^\d+$/.test(t) ? toMediaUrl(t) : ''))).filter(Boolean);
  const arr = parseItems(val);
  return arr.map(it => {
    if (it == null) return '';
    if (typeof it === 'string') {
      const t = it.trim();
      return looksUrl(t) ? t : (/^\d+$/.test(t) ? toMediaUrl(t) : '');
    }
    if (typeof it === 'number') return toMediaUrl(String(it));
    return it.url || it.src || it.fileUrl || '';
  }).filter(Boolean);
}
function mediaUrlOf(val) {
  const arr = urlsOf(val);
  return arr.length > 0 ? arr[0] : '';
}
function filesOf(detail, col) {
  if (detail == null) return [];
  const val = detail[col];
  // 附件 ID/文件名/大小由 loadAttachNames 异步回填（|| 分隔、与业务存储同序）
  const idsArr = (detail[col + 'Ids'] ? String(detail[col + 'Ids']).split('||') : []).map(s => s.trim()).filter(Boolean);
  const names = (detail[col + 'Names'] ? String(detail[col + 'Names']).split('||') : []).map(n => n.trim()).filter(Boolean);
  const sizesArr = (detail[col + 'Sizes'] != null && detail[col + 'Sizes'] !== '' ? String(detail[col + 'Sizes']).split('||') : []);
  const sizeOf = (i) => {
    const t = sizesArr[i];
    return t != null && t !== '' && !isNaN(Number(t)) ? Number(t) : null;
  };
  const fallback = (i) => ({ id: idsArr[i] || '', name: names[i] || ('附件' + (i + 1)), size: sizeOf(i) });
  const arr = parseItems(val);
  if (arr.length === 0) {
    const s = String(val == null ? '' : val).trim();
    if (!s) return [];
    if (looksUrl(s)) {
      return [{ name: decodeURIComponent(s.split('/').pop() || s), url: s }];
    }
    // 纯文件 ID 或逗号分隔多 ID（平台上传组件保存格式）：与联表文件名配对展示（避免页面直接暴露 ID）
    if (/^\d+(\s*,\s*\d+)*$/.test(s)) {
      const parts = s.split(',').map(t => t.trim()).filter(Boolean);
      return parts.map((id, i) => ({ id: id, name: names[i] || '附件' + (i + 1), size: sizeOf(i) }));
    }
    return [{ name: s }];
  }
  return arr.map((it, i) => {
    if (it == null) return fallback(i);
    if (typeof it === 'string') {
      const t = it.trim();
      if (/^\d+$/.test(t)) return { id: t, name: fallback(i).name, size: sizeOf(i) };
      const u = looksUrl(t) ? t : '';
      return { name: u ? decodeURIComponent(u.split('/').pop() || u) : t, url: u, size: sizeOf(i) };
    }
    if (typeof it === 'number') return { id: String(it), name: fallback(i).name, size: sizeOf(i) };
    const u = it.url || it.src || it.fileUrl || '';
    const fid = it.id != null ? String(it.id) : '';
    return { name: it.name || it.fileName || (u ? decodeURIComponent(u.split('/').pop() || u) : fallback(i).name), url: u, ...(fid ? { id: fid } : {}), size: sizeOf(i) };
  });
}
/* ---------- 附件预览 / 下载 ---------- */
const MIME_MAP = {
  png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', gif: 'image/gif', bmp: 'image/bmp', webp: 'image/webp', svg: 'image/svg+xml', ico: 'image/x-icon',
  mp3: 'audio/mpeg', wav: 'audio/wav', ogg: 'audio/ogg', m4a: 'audio/mp4', aac: 'audio/aac', flac: 'audio/flac',
  mp4: 'video/mp4', webm: 'video/webm', mov: 'video/quicktime', m4v: 'video/mp4', avi: 'video/x-msvideo', mkv: 'video/x-matroska',
  pdf: 'application/pdf', txt: 'text/plain', md: 'text/markdown', log: 'text/plain', json: 'application/json', xml: 'application/xml', csv: 'text/csv', html: 'text/html', htm: 'text/html',
  doc: 'application/msword', docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  xls: 'application/vnd.ms-excel', xlsx: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  ppt: 'application/vnd.ms-powerpoint', pptx: 'application/vnd.openxmlformats-officedocument.presentationml.presentation',
  zip: 'application/zip', rar: 'application/x-rar-compressed', '7z': 'application/x-7z-compressed', gz: 'application/gzip'
};
function mimeOf(ext) {
  return MIME_MAP[String(ext || '').toLowerCase()] || 'application/octet-stream';
}
// 支持在线预览的扩展名 → 渲染方式（不在表内仅可下载）
const PREVIEW_KINDS = {
  image: ['png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp', 'svg', 'ico'],
  video: ['mp4', 'webm', 'mov', 'm4v', 'avi', 'mkv'],
  audio: ['mp3', 'wav', 'ogg', 'm4a', 'aac', 'flac'],
  iframe: ['pdf', 'txt', 'md', 'log', 'json', 'xml', 'csv', 'html', 'htm']
};
function fileKindOf(name) {
  const ext = String((name || '').split('.').pop() || '').toLowerCase();
  const kinds = Object.keys(PREVIEW_KINDS);
  for (let i = 0; i < kinds.length; i++) {
    if (PREVIEW_KINDS[kinds[i]].indexOf(ext) >= 0) return kinds[i];
  }
  return '';
}
function fileIconOf(name) {
  const ext = String((name || '').split('.').pop() || '').toLowerCase();
  if (ext === 'pdf') return 'fa-solid fa-file-pdf';
  if (['doc', 'docx'].indexOf(ext) >= 0) return 'fa-solid fa-file-word';
  if (['xls', 'xlsx', 'csv'].indexOf(ext) >= 0) return 'fa-solid fa-file-excel';
  if (['ppt', 'pptx'].indexOf(ext) >= 0) return 'fa-solid fa-file-powerpoint';
  if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp', 'svg', 'ico'].indexOf(ext) >= 0) return 'fa-solid fa-file-image';
  if (['mp4', 'webm', 'mov', 'm4v', 'avi', 'mkv'].indexOf(ext) >= 0) return 'fa-solid fa-file-video';
  if (['mp3', 'wav', 'ogg', 'm4a', 'aac', 'flac'].indexOf(ext) >= 0) return 'fa-solid fa-file-audio';
  if (['zip', 'rar', '7z', 'gz'].indexOf(ext) >= 0) return 'fa-solid fa-file-zipper';
  return 'fa-solid fa-file';
}
const previewVisible = ref(false);
const previewState = ref({ name: '', url: '', kind: '' });
const previewFile = async (fl) => {
  if (!fl || !fl.id) return;
  const kind = fileKindOf(fl.name);
  if (!kind) {
    ElMessage.info('该文件类型暂不支持在线预览，请使用下载');
    return;
  }
  try {
    // 游客下载接口被权限拦截，改用匿名 preview 流 + Blob 前端组装
    const resp = await fetch(toMediaUrl(fl.id));
    if (!resp.ok) {
      ElMessage.error('文件读取失败，请稍后重试');
      return;
    }
    const buf = await resp.arrayBuffer();
    if (previewState.value.url) URL.revokeObjectURL(previewState.value.url);
    const blob = new Blob([buf], { type: mimeOf(String(fl.name).split('.').pop()) });
    previewState.value = { name: fl.name || '', url: URL.createObjectURL(blob), kind: kind };
    previewVisible.value = true;
  } catch (e) {
    console.error('预览加载失败:', e);
    ElMessage.error('预览加载失败，请稍后重试');
  }
};
const closePreview = () => {
  previewVisible.value = false;
  if (previewState.value.url) {
    URL.revokeObjectURL(previewState.value.url);
    previewState.value.url = '';
  }
};
const downloadFile = async (fl) => {
  if (!fl || !fl.id) return;
  const name = fl.name || ('附件_' + fl.id);
  try {
    // 匿名 preview 流转 Blob 触发浏览器下载（download 接口对游客 403）
    const resp = await fetch(toMediaUrl(fl.id));
    if (!resp.ok) {
      ElMessage.error('文件获取失败，请稍后重试');
      return;
    }
    const blob = new Blob([await resp.arrayBuffer()], { type: mimeOf(String(name).split('.').pop()) });
    const objUrl = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = objUrl;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(() => URL.revokeObjectURL(objUrl), 2000);
  } catch (e) {
    console.error('下载失败:', e);
    ElMessage.error('下载失败，请稍后重试');
  }
};
function subSummaryOf(row, field, isHtml) {
  const raw = row == null ? '' : (row[field] || '');
  if (!raw) return '';
  let text = raw;
  if (isHtml) {
    text = String(raw).replace(/<[^>]*>/g, ' ').replace(/&nbsp;/gi, ' ').replace(/&amp;/gi, '&').replace(/\s+/g, ' ').trim();
    if (text.length > 70) return text.slice(0, 70).replace(/[，。；、,.!?！？;:：\s]+$/, '') + '.';
  }
  return text;
}

/* ---------- 数据加载 ---------- */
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
const fetchDetail = async () => {
  const id = route.query.id;
  if (id == null || id === '') {
    ElMessage.warning('缺少记录 ID');
    return;
  }
  loading.value = true;
  try {
    const data = await requestService(DETAIL_SERVICE, { id: id });
    const row = Array.isArray(data) ? data[0] : (data && (data.id != null || data.rows) ? data : null);
    detail.value = (Array.isArray(data) ? data[0] : (data && data.rows ? data.rows[0] : (data && data.id != null ? data : null))) || null;
    if (detail.value) {
      document.title = (detail.value[TITLE_FIELD] || MODULE_NAME) + (portalName ? ' - ' + portalName : '');
      loadAttachNames();
      TABS.forEach(tb => { loadTab(tb); });
    }
  } catch (e) {
    console.error('详情加载失败:', e);
    ElMessage.error('数据加载失败，请稍后重试');
  } finally {
    loading.value = false;
  }
};
const loadAttachNames = async () => {
  const row = detail.value;
  if (!row) return;
  try {
    for (const col of FILE_COLS) {
      const raw = row[col];
      if (raw == null || raw === '') continue;
      // 附件可能是单 ID、逗号串或 JSON 数组串，统一拆出 ID 列表
      const ids = String(raw).replace(/[\[\]"]/g, '').split(',').map(s => s.trim()).filter(Boolean);
      if (!ids.length) continue;
      const fileData = await requestService(FILES_SERVICE, { ids: ids.join(',') });
      const list = Array.isArray(fileData) ? fileData : ((fileData && fileData.rows) || []);
      const byId = {};
      (Array.isArray(list) ? list : []).forEach(f => { if (f && f.id != null) byId[String(f.id)] = { name: f.original_name || '', size: f.file_size != null ? f.file_size : '' }; });
      // 按业务存储顺序回填文件 ID / 文件名 / 文件大小（filesOf 依赖 detail.<col>Ids / <col>Names / <col>Sizes）
      const pairs = ids.map(id => (byId[id] ? { id: id, name: byId[id].name, size: byId[id].size } : null)).filter(Boolean);
      if (pairs.length && detail.value) {
        detail.value[col + 'Ids'] = pairs.map(p => p.id).join('||');
        detail.value[col + 'Names'] = pairs.map(p => p.name).join('||');
        detail.value[col + 'Sizes'] = pairs.map(p => (p.size == null ? '' : String(p.size))).join('||');
      }
    }
  } catch (e) {
    console.error('附件名加载失败:', e);
  }
};
const fetchTree = () => {
  treeData.value = TREE_OPTIONS.map(o => ({ id: String(o.value), name: o.label, item_count: null }));
};
const goListWithCat = (id) => {
  const p = route.path.replace(/\/visitor-form(\/|\?.*)?$/, '/visitor-list');
  router.push({ path: p, query: { cat: id } });
};
const loadTab = async (tb) => {
  if (!detail.value) return;
  tabRows[tb.columnName] = [];
  tabLoading[tb.columnName] = true;
  try {
    const ids = detail.value[tb.columnName];
    if (ids == null || ids === '') return;
    const data = await requestService(tb.service, { ids: String(ids) });
    const list = Array.isArray(data) ? data : ((data && data.rows) || []);
    tabRows[tb.columnName] = Array.isArray(list) ? list : [];
  } catch (e) {
    console.error('选项卡加载失败:', tb.columnName, e);
    tabRows[tb.columnName] = [];
  } finally {
    tabLoading[tb.columnName] = false;
  }
};
const goBack = () => {
  const p = route.path.replace(/\/visitor-form(\/|\?.*)?$/, '/visitor-list');
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push({ path: p });
  }
};
onMounted(() => {
  if (!document.title || document.title.indexOf(MODULE_NAME) < 0) document.title = MODULE_NAME + (portalName ? ' - ' + portalName : '');
  fetchTree();
  fetchDetail();
});
</script>

<style>
/* ===== 游客端表单页/详情页（vfm- 前缀，防与门户壳样式冲突） ===== */
.vfm-main {
  max-width: 1200px;
  margin: 30px auto;
  padding: 0 20px;
}
.vfm-container {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}
.vfm-container.vfm-no-side .vfm-content {
  width: 100%;
}
/* 左栏 */
.vfm-left {
  width: 280px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.vfm-left-title {
  font-size: 15px;
  font-weight: 700;
  color: #2d3a4a;
  padding: 2px 4px;
}
.vfm-cat-card {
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
.vfm-cat-card:hover {
  box-shadow: 0 6px 20px rgba(10, 30, 60, 0.12);
  transform: translateY(-2px);
  color: #2d5fa8;
}
.vfm-cat-icon {
  font-size: 15px;
  color: #2d5fa8;
  flex-shrink: 0;
}
.vfm-cat-arrow {
  margin-left: auto;
  font-size: 13px;
  color: #a0aab4;
}
.vfm-cat-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vfm-cat-count {
  font-size: 12px;
  background: #f0f5fa;
  padding: 2px 8px;
  border-radius: 10px;
  color: #6a7a8a;
  flex-shrink: 0;
}
.vfm-tree-loading {
  text-align: center;
  color: #a0aab4;
  font-size: 13px;
  padding: 8px 0;
}
/* 内容 */
.vfm-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.vfm-back-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.vfm-back-btn {
  color: #4a6a8a;
  font-size: 14px;
  padding: 0;
}
.vfm-back-btn:hover {
  color: #2d5fa8;
}
.vfm-breadcrumb {
  font-size: 13px;
  color: #909399;
}
.vfm-detail-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 30px 32px;
}
.vfm-title {
  font-size: 28px;
  font-weight: 800;
  line-height: 1.3;
  margin: 0 0 10px;
  background: linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 50%, #00b4d8 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}
.vfm-subtitle {
  font-size: 15px;
  color: #8a9aa8;
  margin: 0 0 16px;
  line-height: 1.5;
}
/* 上区信息行（一行 meta：分类/时间/列表显示字段同行，图标+值，不展示标签名称；样式对齐新闻资讯详情页） */
.vfm-meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: #6a7a8a;
  margin: 0 0 4px;
}
.vfm-meta-row span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
/* 信息网格 */
.vfm-info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 26px;
  margin: 14px 0 4px;
}
.vfm-info-item {
  display: flex;
  align-items: baseline;
  gap: 10px;
  min-width: 0;
  padding: 4px 0;
  border-bottom: 1px dashed #f0f2f5;
}
.vfm-info-label {
  flex-shrink: 0;
  min-width: 76px;
  font-size: 13px;
  color: #909399;
  text-align: justify;
}
.vfm-info-value {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  color: #3d4d5e;
  word-break: break-all;
}
/* 分隔下划线（发光渐变，样式参考新闻资讯详情页） */
.vfm-rule {
  height: 2px;
  margin: 22px 0 0;
  background: linear-gradient(90deg, transparent, #2d5fa8, #00d2ff, transparent);
  box-shadow: 0 0 10px rgba(0, 210, 255, 0.3);
  border-radius: 2px;
}
/* 分区 */
.vfm-sec {
  margin-top: 22px;
}
.vfm-sec-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 12px;
}
.vfm-sec-title i {
  color: #2d5fa8;
}
.vfm-sec-text {
  font-size: 14px;
  color: #4a5a6a;
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
  background: #fafbfd;
  border-radius: 8px;
  padding: 14px 16px;
}
/* 视频/音频（样式参考新闻资讯详情页） */
.vfm-player {
  width: 100%;
  max-height: 400px;
  border-radius: 10px;
  background: #000;
  outline: none;
}
.vfm-audio {
  max-height: 54px;
  border-radius: 8px;
}
/* 图片（轮播展示，样式参考新闻资讯详情页） */
.vfm-carousel-wrap {
  margin-top: 22px;
}
.vfm-carousel-img {
  width: 100%;
  height: 100%;
  display: block;
  border-radius: 10px;
  overflow: hidden;
  cursor: zoom-in;
}
.vfm-carousel-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
/* 正文（排版样式参考新闻资讯详情页；页面样式非 scoped，直接后代选择器即可命中 v-html 内容） */
.vfm-rich {
  font-size: 14px;
  color: #4a5a6a;
  line-height: 1.8;
  word-break: break-word;
}
.vfm-rich strong {
  color: #1a3a6c;
  font-weight: 700;
}
.vfm-rich .highlight {
  background: linear-gradient(transparent 60%, #ffe58f 60%);
  font-weight: 600;
  color: #1a3a6c;
}
.vfm-rich img {
  max-width: 100%;
}
.vfm-rich video,
.vfm-rich iframe {
  max-width: 100%;
}
/* ===== 正文富文本增强（Quill 编辑器产物）：补齐编辑器内容类样式，使字号/对齐/缩进/字体/颜色/列表/代码块等格式在游客端正常呈现 ===== */
.vfm-rich a {
  color: #2d5fa8;
  text-decoration: underline;
}
.vfm-rich blockquote {
  border-left: 4px solid #ccc;
  margin: 5px 0;
  padding-left: 16px;
}
.vfm-rich pre {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  font-size: 13px;
  white-space: pre-wrap;
  overflow-x: auto;
}
.vfm-rich .ql-size-small { font-size: 0.75em; }
.vfm-rich .ql-size-large { font-size: 1.5em; }
.vfm-rich .ql-size-huge { font-size: 2.5em; }
.vfm-rich .ql-font-serif { font-family: Georgia, Times New Roman, serif; }
.vfm-rich .ql-font-monospace { font-family: Monaco, Courier New, monospace; }
.vfm-rich .ql-font-songti { font-family: "SimSun", "宋体", "Songti SC", serif; }
.vfm-rich .ql-font-fangsong { font-family: "FangSong", "仿宋", "STFangsong", serif; }
.vfm-rich .ql-font-kaiti { font-family: "KaiTi", "楷体", "STKaiti", serif; }
.vfm-rich .ql-font-heiti { font-family: "SimHei", "黑体", "Heiti SC", sans-serif; }
.vfm-rich .ql-font-yahei { font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif; }
.vfm-rich .ql-align-center { text-align: center; }
.vfm-rich .ql-align-right { text-align: right; }
.vfm-rich .ql-align-justify { text-align: justify; }
/* 列表（Quill 2：ol + li[data-list]，符号由 li 内 span.ql-ui 伪元素承载） */
.vfm-rich ol,
.vfm-rich ul {
  padding-left: 1.5em;
}
.vfm-rich li[data-list] {
  list-style-type: none;
  padding-left: 1.5em;
  position: relative;
  counter-reset: list-1 list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9;
}
.vfm-rich li[data-list] > .ql-ui::before {
  display: inline-block;
  margin-left: -1.5em;
  margin-right: 0.3em;
  text-align: right;
  white-space: nowrap;
  width: 1.2em;
}
.vfm-rich li[data-list="bullet"] > .ql-ui::before { content: '\2022'; }
.vfm-rich li[data-list="checked"] > .ql-ui::before { content: '\2611'; }
.vfm-rich li[data-list="unchecked"] > .ql-ui::before { content: '\2610'; }
.vfm-rich li[data-list="ordered"] { counter-increment: list-0; }
.vfm-rich li[data-list="ordered"] > .ql-ui::before { content: counter(list-0, decimal) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-1 { counter-increment: list-1; counter-reset: list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-1 > .ql-ui::before { content: counter(list-1, lower-alpha) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-2 { counter-increment: list-2; counter-reset: list-3 list-4 list-5 list-6 list-7 list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-2 > .ql-ui::before { content: counter(list-2, lower-roman) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-3 { counter-increment: list-3; counter-reset: list-4 list-5 list-6 list-7 list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-3 > .ql-ui::before { content: counter(list-3, decimal) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-4 { counter-increment: list-4; counter-reset: list-5 list-6 list-7 list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-4 > .ql-ui::before { content: counter(list-4, lower-alpha) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-5 { counter-increment: list-5; counter-reset: list-6 list-7 list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-5 > .ql-ui::before { content: counter(list-5, lower-roman) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-6 { counter-increment: list-6; counter-reset: list-7 list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-6 > .ql-ui::before { content: counter(list-6, decimal) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-7 { counter-increment: list-7; counter-reset: list-8 list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-7 > .ql-ui::before { content: counter(list-7, lower-alpha) '. '; }
.vfm-rich li[data-list="ordered"].ql-indent-8 { counter-increment: list-8; counter-reset: list-9; }
.vfm-rich li[data-list="ordered"].ql-indent-8 > .ql-ui::before { content: counter(list-8, lower-roman) '. '; }
/* 缩进（li 的 padding 规则须保持在 li[data-list] 基础规则之后，避免被基础 padding 覆盖） */
.vfm-rich .ql-indent-1 { padding-left: 3em; }
.vfm-rich .ql-indent-2 { padding-left: 6em; }
.vfm-rich .ql-indent-3 { padding-left: 9em; }
.vfm-rich .ql-indent-4 { padding-left: 12em; }
.vfm-rich .ql-indent-5 { padding-left: 15em; }
.vfm-rich .ql-indent-6 { padding-left: 18em; }
.vfm-rich .ql-indent-7 { padding-left: 21em; }
.vfm-rich .ql-indent-8 { padding-left: 24em; }
.vfm-rich li.ql-indent-1 { padding-left: 4.5em; }
.vfm-rich li.ql-indent-2 { padding-left: 7.5em; }
.vfm-rich li.ql-indent-3 { padding-left: 10.5em; }
.vfm-rich li.ql-indent-4 { padding-left: 13.5em; }
.vfm-rich li.ql-indent-5 { padding-left: 16.5em; }
.vfm-rich li.ql-indent-6 { padding-left: 19.5em; }
.vfm-rich li.ql-indent-7 { padding-left: 22.5em; }
.vfm-rich li.ql-indent-8 { padding-left: 25.5em; }
.vfm-rich .ql-color-white { color: #fff; }
.vfm-rich .ql-color-red { color: #e60000; }
.vfm-rich .ql-color-orange { color: #f90; }
.vfm-rich .ql-color-yellow { color: #ff0; }
.vfm-rich .ql-color-green { color: #008a00; }
.vfm-rich .ql-color-blue { color: #06c; }
.vfm-rich .ql-color-purple { color: #93f; }
.vfm-rich .ql-bg-black { background-color: #000; }
.vfm-rich .ql-bg-red { background-color: #e60000; }
.vfm-rich .ql-bg-orange { background-color: #f90; }
.vfm-rich .ql-bg-yellow { background-color: #ff0; }
.vfm-rich .ql-bg-green { background-color: #008a00; }
.vfm-rich .ql-bg-blue { background-color: #06c; }
.vfm-rich .ql-bg-purple { background-color: #93f; }
.vfm-rich .ql-video { display: block; max-width: 100%; }
.vfm-rich .ql-video.ql-align-center { margin: 0 auto; }
.vfm-rich .ql-video.ql-align-right { margin: 0 0 0 auto; }
/* 代码块（Quill 2：div.ql-code-block-container 深色底） */
.vfm-rich .ql-code-block-container {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  white-space: pre-wrap;
  overflow-x: auto;
}
/* 附件（卡片样式参考新闻资讯详情页；区块上方虚线分隔） */
.vfm-attach-sec {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 2px dashed #e0e6ee;
}
.vfm-file-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.vfm-file-item {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #f8fafd;
  border: 1px solid #e8eef5;
  border-radius: 8px;
  padding: 12px 16px;
  transition: all 0.3s;
}
.vfm-file-item:hover {
  background: #eef4fa;
  box-shadow: 0 2px 8px rgba(10, 30, 60, 0.08);
  transform: translateY(-1px);
}
.vfm-file-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  background: #e8f0f8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #2d5fa8;
  flex-shrink: 0;
}
.vfm-file-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.vfm-file-name {
  font-size: 14px;
  color: #2d3a4a;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.vfm-file-size {
  font-size: 12px;
  color: #909399;
}
.vfm-file-preview {
  padding: 6px 10px;
  border-radius: 14px;
  background: transparent;
  color: #2d5fa8;
  font-size: 12px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  flex-shrink: 0;
}
.vfm-file-preview:hover {
  background: #e8f0f8;
}
.vfm-file-download {
  padding: 6px 14px;
  border-radius: 14px;
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  color: #fff;
  font-size: 12px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  text-decoration: none;
}
.vfm-file-download:hover {
  box-shadow: 0 2px 10px rgba(45, 95, 168, 0.4);
}
.vfm-preview-dialog .el-dialog__body {
  padding: 10px 16px 16px;
}
.vfm-preview-media {
  max-width: 100%;
  max-height: 72vh;
  display: block;
  margin: 0 auto;
}
.vfm-preview-audio {
  width: 100%;
  outline: none;
}
.vfm-preview-frame {
  width: 100%;
  height: 70vh;
  border: 0;
  border-radius: 4px;
  background: #fff;
}
/* 顶部选项卡子列表（卡片样式对齐列表页 vlm-card） */
.vfm-tabs-wrap {
  margin: 18px 0 2px;
}
.vfm-tabs-wrap .el-tabs__item {
  font-size: 15px;
  font-weight: 600;
  color: #4a5a6a;
}
.vfm-tabs-wrap .el-tabs__item.is-active,
.vfm-tabs-wrap .el-tabs__item:hover {
  color: #2d5fa8;
}
.vfm-tabs-wrap .el-tabs__active-bar {
  background-color: #2d5fa8;
}
.vfm-sub-list {
  display: flex;
  flex-direction: column;
}
.vfm-sub-empty {
  text-align: center;
  padding: 30px 0;
  color: #a0aab4;
  font-size: 14px;
}
.vfm-sub-row {
  display: flex;
  flex-direction: column;
}
.vfm-sub-inner {
  display: flex;
  gap: 18px;
  padding: 14px 6px;
  border-radius: 10px;
  transition: all 0.3s;
}
.vfm-sub-inner:hover {
  background: #f8fafd;
}
.vfm-sub-thumb {
  width: 220px;
  height: 128px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
  background: #eef2f8;
}
.vfm-sub-thumb-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.vfm-sub-thumb-date {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
}
.vfm-sub-thumb-date-icon {
  font-size: 34px;
  color: rgba(255, 255, 255, 0.9);
}
.vfm-sub-thumb-date-text {
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1px;
}
.vfm-sub-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 2px 0;
}
.vfm-sub-title {
  font-size: 17px;
  font-weight: 700;
  color: #2d3a4a;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vfm-sub-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 8px 0 6px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vfm-sub-date {
  font-size: 12px;
  color: #909399;
}
.vfm-sub-divider {
  height: 1px;
  background: #f0f2f5;
}
/* 空态 */
.vfm-empty-tip {
  text-align: center;
  padding: 60px 0;
  color: #a0aab4;
  font-size: 14px;
}
.vfm-empty-tip i {
  font-size: 42px;
  display: block;
  margin-bottom: 12px;
}
.vfm-empty-action {
  margin-top: 14px;
}
@media (max-width: 900px) {
  .vfm-container {
    flex-direction: column;
  }
  .vfm-left {
    width: 100%;
    position: static;
    flex-direction: row;
    flex-wrap: wrap;
  }
  .vfm-left-title {
    display: none;
  }
  .vfm-detail-card {
    padding: 20px 18px;
  }
  .vfm-info-grid {
    grid-template-columns: 1fr;
  }
  .vfm-title {
    font-size: 20px;
  }
  .vfm-sub-thumb {
    width: 120px;
    height: 90px;
  }
}
</style>