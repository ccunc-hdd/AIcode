<template>
  <div class="vmlf-page">
    <!-- 返回行（移动端无左树，分类信息在标题卡片 meta 行展示） -->
    <div class="vmlf-back-row">
      <span class="vmlf-back" @click="goBack"><i class="fa-solid fa-arrow-left"></i> 返回列表</span>
      <span v-if="CAT_FIELD && detail" class="vmlf-breadcrumb">
        <i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || '全部' }}
      </span>
    </div>
    <div v-if="loading" class="vmlf-tip"><i class="fa-solid fa-spinner fa-spin"></i> 数据加载中...</div>
    <div v-else-if="!detail" class="vmlf-tip">
      <i class="fa-solid fa-circle-exclamation"></i> 未找到相关数据
      <van-button type="primary" size="small" round @click="goBack">返回列表</van-button>
    </div>
    <template v-else>
      <!-- 标题卡片：标题 + 副标题 + meta 信息行（分类/时间/列表显示字段同行横排） -->
      <div class="vmlf-card">
        <h1 class="vmlf-title">{{ detail['title'] || '内容发布' }}</h1>
        <p v-if="detail['subtitle']" class="vmlf-subtitle">{{ detail['subtitle'] }}</p>
        <div class="vmlf-meta-row">
          <span v-if="CAT_FIELD"><i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || '-' }}</span>
          <span><i class="fa-regular fa-clock"></i> {{ fmtDate(detail.create_time) }}</span>
          <span v-for="(c, gi) in GRID_COLS" :key="gi" class="vmlf-meta-item">
            <i :class="infoIconOf(c)"></i> {{ fmtCell(c, detail) }}
          </span>
        </div>
      </div>
      <!-- 正文分区 -->
      <div class="vmlf-card">
            <!-- 多行文本（不展示字段标签标题行） -->
            <div v-for="(c, si) in TEXTAREA_COLS" :key="'ta' + si" class="vmlf-sec">
              <div class="vmlf-text">{{ detail[c.columnName] || '-' }}</div>
            </div>
            <!-- 其余简易字段 -->
            <div class="vmlf-sec">
              <div class="vmlf-info-grid">
                <div v-for="(c, gi) in SIMPLE_COLS" :key="'s' + gi" class="vmlf-info-item">
                  <span class="vmlf-info-label">{{ c.label }}</span>
                  <span class="vmlf-info-value">{{ fmtCell(c, detail) }}</span>
                </div>
              </div>
            </div>
            <!-- 视频 -->
            <div v-if="hasMediaVal(detail['video_file'])" class="vmlf-sec">
              <video v-if="mediaUrlOf(detail['video_file'])" :src="mediaUrlOf(detail['video_file'])" controls class="vmlf-player"></video>
              <div v-else class="vmlf-text">{{ detail['video_file'] }}</div>
            </div>
            <!-- 音频 -->
            <div v-if="hasMediaVal(detail['audio_file'])" class="vmlf-sec">
              <audio v-if="mediaUrlOf(detail['audio_file'])" :src="mediaUrlOf(detail['audio_file'])" controls class="vmlf-player vmlf-audio"></audio>
              <div v-else class="vmlf-text">{{ detail['audio_file'] }}</div>
            </div>
            <!-- 图片（van-swipe 轮播，点击全屏预览） -->
            <div v-if="urlsOf(detail['cover_image']).length > 0" class="vmlf-sec vmlf-swipe-wrap">
              <van-swipe :autoplay="4000" indicator-color="#ffffff" class="vmlf-swipe">
                <van-swipe-item v-for="(u, ui) in urlsOf(detail['cover_image'])" :key="ui">
                  <img :src="u" class="vmlf-swipe-img" alt="" @click="openImgPreview(urlsOf(detail['cover_image']), ui)" />
                </van-swipe-item>
              </van-swipe>
            </div>
            <!-- 正文详情 -->
            <div v-if="hasMediaVal(detail['content'])" class="vmlf-sec">
              <div class="vmlf-rich" v-html="detail['content']"></div>
            </div>
            <!-- 附件资料（含文件大小与预览/下载按钮；游客下载接口被权限拦截，走匿名 preview 流） -->
            <div v-if="hasMediaVal(detail['attachment'])" class="vmlf-sec vmlf-attach-sec">
              <h3 class="vmlf-sec-title"><i class="fa-solid fa-paperclip"></i> 附件资料</h3>
              <div class="vmlf-file-list">
                <div v-for="(fl, fi) in filesOf(detail, 'attachment')" :key="fi" class="vmlf-file-item">
                  <div class="vmlf-file-icon"><i :class="fileIconOf(fl.name)"></i></div>
                  <div class="vmlf-file-info">
                    <span class="vmlf-file-name">{{ fl.name }}</span>
                    <span v-if="fmtSize(fl.size)" class="vmlf-file-size">{{ fmtSize(fl.size) }}</span>
                  </div>
                  <button v-if="fl.id && fileKindOf(fl.name)" type="button" class="vmlf-file-btn" @click.stop="previewFile(fl)">预览</button>
                  <button v-if="fl.id" type="button" class="vmlf-file-btn vmlf-file-download" @click.stop="downloadFile(fl)"><i class="fa-solid fa-download"></i></button>
                  <a v-else-if="fl.url" :href="fl.url" target="_blank" rel="noopener" class="vmlf-file-btn vmlf-file-download"><i class="fa-solid fa-download"></i></a>
                </div>
              </div>
            </div>
      </div>
    </template>
    <!-- 图片全屏预览 -->
    <van-image-preview v-model:show="imgPreviewVisible" :images="imgPreviewList" :start-position="imgPreviewIndex" />
    <!-- 附件在线预览弹层（Blob 预览，避免直接打开媒体流地址乱码） -->
    <van-popup v-model:show="previewVisible" position="bottom" round :style="{ height: '88%' }" @closed="closePreview">
      <div class="vmlf-preview">
        <div class="vmlf-preview-head">
          <span class="vmlf-preview-name">{{ previewState.name || '文件预览' }}</span>
          <span class="vmlf-preview-close" @click="previewVisible = false"><i class="fa-solid fa-xmark"></i></span>
        </div>
        <div class="vmlf-preview-body">
          <img v-if="previewState.kind === 'image'" :src="previewState.url" class="vmlf-preview-media" alt="" />
          <video v-else-if="previewState.kind === 'video'" :src="previewState.url" controls class="vmlf-preview-media"></video>
          <audio v-else-if="previewState.kind === 'audio'" :src="previewState.url" controls class="vmlf-preview-audio"></audio>
          <iframe v-else-if="previewState.kind === 'iframe'" :src="previewState.url" class="vmlf-preview-frame" title="文件预览"></iframe>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';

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
const activeTab = ref('');
const tabRows = reactive({});
const tabLoading = reactive({});
const imgPreviewVisible = ref(false);
const imgPreviewList = ref([]);
const imgPreviewIndex = ref(0);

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
    if (showToast) showToast('该文件类型暂不支持在线预览，请使用下载');
    return;
  }
  try {
    // 游客下载接口被权限拦截，改用匿名 preview 流 + Blob 前端组装
    const resp = await fetch(toMediaUrl(fl.id));
    if (!resp.ok) {
      if (showToast) showToast('文件读取失败，请稍后重试');
      return;
    }
    const buf = await resp.arrayBuffer();
    if (previewState.value.url) URL.revokeObjectURL(previewState.value.url);
    const blob = new Blob([buf], { type: mimeOf(String(fl.name).split('.').pop()) });
    previewState.value = { name: fl.name || '', url: URL.createObjectURL(blob), kind: kind };
    previewVisible.value = true;
  } catch (e) {
    console.error('预览加载失败:', e);
    if (showToast) showToast('预览加载失败，请稍后重试');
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
      if (showToast) showToast('文件获取失败，请稍后重试');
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
    if (showToast) showToast('下载失败，请稍后重试');
  }
};
const openImgPreview = (urls, idx) => {
  imgPreviewList.value = Array.isArray(urls) ? urls : [];
  imgPreviewIndex.value = idx || 0;
  imgPreviewVisible.value = true;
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
    if (showToast) showToast('缺少记录 ID');
    return;
  }
  loading.value = true;
  try {
    const data = await requestService(DETAIL_SERVICE, { id: id });
    detail.value = (Array.isArray(data) ? data[0] : (data && data.rows ? data.rows[0] : (data && data.id != null ? data : null))) || null;
    if (detail.value) {
      document.title = (detail.value[TITLE_FIELD] || MODULE_NAME) + (portalName ? ' - ' + portalName : '');
      loadAttachNames();
      TABS.forEach(tb => { loadTab(tb); });
    }
  } catch (e) {
    console.error('详情加载失败:', e);
    if (showToast) showToast('数据加载失败，请稍后重试');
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
  fetchDetail();
});
</script>

<style scoped>
/* ===== 游客端移动端表单页/详情页（vmlf- 前缀，防与门户壳样式冲突） ===== */
.vmlf-page {
  min-height: 100%;
  background: #f0f5fa;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
  padding-bottom: 16px;
}
/* 返回行 */
.vmlf-back-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px 0;
}
.vmlf-back {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 14px;
  border-radius: 16px;
  background: #fff;
  color: #2d5fa8;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(10, 30, 60, 0.08);
}
.vmlf-back:active {
  transform: scale(0.96);
}
.vmlf-breadcrumb {
  font-size: 12px;
  color: #7a8a9a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 加载/空态 */
.vmlf-tip {
  margin: 40px 12px;
  padding: 44px 0;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.07);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #9db4c8;
  font-size: 14px;
}
.vmlf-tip i {
  font-size: 32px;
}
/* 卡片 */
.vmlf-card {
  margin: 10px 12px 0;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.07);
  padding: 14px;
}
/* 标题卡片 */
.vmlf-title {
  margin: 0;
  font-size: 19px;
  font-weight: 700;
  color: #2d3a4a;
  line-height: 1.45;
}
.vmlf-subtitle {
  margin: 6px 0 0;
  font-size: 13px;
  color: #7a8a9a;
  line-height: 1.5;
}
.vmlf-meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e8eef5;
}
.vmlf-meta-row > span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #8a9aa8;
}
.vmlf-meta-row > span i {
  color: #2d5fa8;
  font-size: 12px;
}
.vmlf-meta-item {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 正文分区 */
.vmlf-sec {
  padding: 10px 0 2px;
}
.vmlf-sec + .vmlf-sec {
  border-top: 1px dashed #eef2f7;
}
.vmlf-sec-title {
  margin: 0 0 10px;
  font-size: 15px;
  font-weight: 700;
  color: #2d3a4a;
  display: flex;
  align-items: center;
  gap: 6px;
}
.vmlf-sec-title i {
  color: #2d5fa8;
}
.vmlf-text {
  font-size: 14px;
  color: #4a5a6a;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}
.vmlf-rich {
  font-size: 14px;
  color: #3a4a5a;
  line-height: 1.8;
  word-break: break-word;
}
.vmlf-rich :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 8px;
}
.vmlf-rich :deep(p) {
  margin: 0 0 10px;
}
/* 简易字段网格（两列） */
.vmlf-info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 12px;
}
.vmlf-info-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  background: #f6f9fc;
  border-radius: 8px;
  padding: 8px 10px;
}
.vmlf-info-label {
  font-size: 11px;
  color: #9aabba;
}
.vmlf-info-value {
  font-size: 13px;
  color: #2d3a4a;
  font-weight: 500;
  word-break: break-word;
}
/* 媒体 */
.vmlf-player {
  width: 100%;
  border-radius: 10px;
  display: block;
}
.vmlf-audio {
  border-radius: 999px;
}
.vmlf-swipe-wrap {
  padding-top: 4px;
}
.vmlf-swipe {
  border-radius: 10px;
  overflow: hidden;
}
.vmlf-swipe-img {
  width: 100%;
  height: 210px;
  object-fit: cover;
  display: block;
}
/* 附件 */
.vmlf-file-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.vmlf-file-item {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #f6f9fc;
  border-radius: 10px;
  padding: 10px 12px;
}
.vmlf-file-icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #e8f0f8;
  color: #2d5fa8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  flex-shrink: 0;
}
.vmlf-file-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.vmlf-file-name {
  font-size: 13px;
  color: #2d3a4a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlf-file-size {
  font-size: 11px;
  color: #9aabba;
}
.vmlf-file-btn {
  flex-shrink: 0;
  border: none;
  background: #e8f0f8;
  color: #2d5fa8;
  font-size: 12px;
  padding: 6px 12px;
  border-radius: 14px;
  cursor: pointer;
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.vmlf-file-btn:active {
  opacity: 0.8;
}
/* 选项卡卡片 */
.vmlf-tabs-card {
  padding: 4px 0 0;
  overflow: hidden;
}
.vmlf-tabs-card :deep(.van-tabs__wrap) {
  padding: 0 6px;
}
.vmlf-tabs-card :deep(.van-tab) {
  font-size: 14px;
}
/* 子模块列表 */
.vmlf-sub-list {
  padding: 10px 14px 14px;
  display: flex;
  flex-direction: column;
}
.vmlf-sub-empty {
  padding: 30px 0;
  text-align: center;
  font-size: 13px;
  color: #9db4c8;
}
.vmlf-sub-row {
  display: flex;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed #eef2f7;
}
.vmlf-sub-row:last-child {
  border-bottom: none;
}
.vmlf-sub-thumb {
  width: 84px;
  height: 62px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
}
.vmlf-sub-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.vmlf-sub-thumb-date {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  font-size: 10px;
}
.vmlf-sub-thumb-date i {
  font-size: 13px;
  opacity: 0.85;
}
.vmlf-sub-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.vmlf-sub-title {
  font-size: 14px;
  font-weight: 600;
  color: #2d3a4a;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vmlf-sub-summary {
  font-size: 12px;
  color: #8a9aa8;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vmlf-sub-date {
  font-size: 11px;
  color: #a0aab4;
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: auto;
}
/* 附件预览弹层 */
.vmlf-preview {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.vmlf-preview-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border-bottom: 1px solid #f0f4f8;
}
.vmlf-preview-name {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  color: #2d3a4a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.vmlf-preview-close {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #f2f5f9;
  color: #6a7a8a;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
}
.vmlf-preview-body {
  flex: 1;
  min-height: 0;
  padding: 12px 16px 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: auto;
}
.vmlf-preview-media {
  max-width: 100%;
  max-height: 100%;
  border-radius: 8px;
}
.vmlf-preview-audio {
  width: 100%;
}
.vmlf-preview-frame {
  width: 100%;
  height: 100%;
  border: none;
  border-radius: 8px;
}
</style>