/**
 * 游客端页面生成器 - 移动端列表页（van 风格：搜索 + 栏目横滑 + 下拉刷新/上拉加载卡片列表）
 *
 * 移动端游客端列表页规格（信息结构对齐电脑端游客端列表页，交互适配手机触屏）：
 * 栏目=第一个勾选 is_tree 的选择类字段（横滑筛选条；文本选项静态树直取字段 options，remote 树走 visitor_*_tree 服务）；
 * 标题=第一个文本字段；摘要=第一个多行文本(无则富文本 HTML 过滤截 70 字以'.'结尾)；
 * 左图位=第一个图片字段→第一个日期字段→create_time；概要=列表显示其他字段；搜索=第一个文本类查询字段（移动端单框简化）。
 * 输出仅内容区（头部/底部由手机端门户壳 mobile/portal.vue 渲染）。数据经 SysLcDataService 游客通道匿名访问。
 */
import { classifyVisitorFields, parseStaticOptions, isSelectType, isStaticOptionsTreeCol } from './visitor-common.js';

const DATE_COMPONENTS = ['date-picker', 'time-picker', 'time-select', 'datetime'];

/** HTML 文本/属性安全：去除可能破坏模板的字符 */
const sanitize = (v) => String(v == null ? '' : v).replace(/["'<>&\\]/g, '');
/** JS 字符串安全：转义单引号与反斜杠 */
const escJs = (v) => String(v == null ? '' : v).replace(/\\/g, '\\\\').replace(/'/g, "\\'");

/**
 * 生成游客端移动端列表页 Vue 源码
 * @param table 模型（{ tableName, moduleName, id, categoryId }）
 * @param columns 模型列（驼峰，listModelColumnWithParam 返回）
 * @param ctx { appId, portalName?, treeService?, listService? } 服务编码缺省按 visitor_{tableName}_* 派生
 */
export function buildVisitorMobileListSfc(table, columns, ctx = {}) {
  if (!Array.isArray(columns)) {
    console.error('[buildVisitorMobileListSfc] columns 不是数组:', columns);
    columns = [];
  }
  // appId / 门户名由调用方显式传入（当前登录应用/门户），缺失时留空，不内置项目默认值
  const appId = ctx.appId || '';
  const portalName = ctx.portalName || '';
  const moduleName = table.moduleName || table.tableComment || table.tableName;
  const mn = sanitize(moduleName);
  const mnJs = escJs(moduleName);
  const tableName = table.tableName;
  const f = classifyVisitorFields(columns);
  const listService = ctx.listService || `visitor_${tableName}_list`;
  const treeService = ctx.treeService || (f.treeCol ? `visitor_${tableName}_tree` : '');
  const hasTree = !!f.treeCol && !!treeService;
  const treeField = f.treeCol ? f.treeCol.columnName : '';
  const treeNameField = f.treeCol ? treeField + 'Name' : '';
  // 文本选项静态树（optionType 非 remote 且 options 可解析）：栏目条直接用字段静态 options；remote 分类树走 visitor_*_tree 服务
  const treeOptions = hasTree && isStaticOptionsTreeCol(f.treeCol) ? (parseStaticOptions(f.treeCol) || []) : [];
  const treeUseOptions = treeOptions.length > 0;
  const titleField = f.titleCol ? f.titleCol.columnName : 'id';
  const summaryField = f.summaryCol ? f.summaryCol.columnName : '';
  const summaryIsHtml = f.summaryIsHtml;
  const thumbField = f.thumbCol ? f.thumbCol.columnName : '';
  const thumbKind = f.thumbKind; // image | date | create_time
  const dateTextField = thumbKind === 'date' ? thumbField : '';
  // 日期文本位：date 字段或 create_time
  const dateTextExpr = dateTextField || 'create_time';

  // 搜索位：优先第一个文本类查询字段（模糊搜索语义），无则取第一个查询字段兜底
  const searchCol = f.queryCols.find(c => ['input', 'input-number'].includes(c.componentType)) || f.queryCols[0] || null;
  const searchField = searchCol ? searchCol.columnName : '';

  const metaFields = f.metaCols.map(c => ({ columnName: c.columnName, columnComment: c.columnComment, componentType: c.componentType }));

  // ---------- 模板 ----------
  const t = [];
  t.push('<template>');
  t.push('  <div class="vmlm-page">');
  if (hasTree) {
    t.push('    <!-- 栏目筛选（横滑条：全部 + 各分类，点击筛选并同步 URL 参数） -->');
    t.push('    <div class="vmlm-cats">');
    t.push('      <div class="vmlm-cat" :class="{ \'vmlm-cat-active\': currentCatId === \'0\' }" @click="selectCat(\'0\')">');
    t.push('        <i class="fa-solid fa-list-ul"></i> 全部');
    t.push('      </div>');
    t.push('      <div v-for="cat in treeData" :key="cat.id" class="vmlm-cat"');
    t.push('        :class="{ \'vmlm-cat-active\': String(currentCatId) === String(cat.id) }" @click="selectCat(cat.id)">');
    t.push('        <span class="vmlm-cat-name">{{ cat.name }}</span>');
    t.push('        <span v-if="cat.item_count != null" class="vmlm-cat-count">{{ cat.item_count }}</span>');
    t.push('      </div>');
    t.push('      <div v-if="treeLoading" class="vmlm-cat"><i class="fa-solid fa-spinner fa-spin"></i></div>');
    t.push('    </div>');
  }
  if (searchField) {
    t.push('    <!-- 搜索（移动端单框简化：绑定首个文本类查询字段） -->');
    t.push(`    <van-search v-model="queryForm.${searchField}" placeholder="请输入${sanitize(searchCol.columnComment)}" @search="handleQuery" @clear="handleQuery" />`);
  }
  t.push('    <!-- 卡片列表：下拉刷新 + 上拉自动加载 -->');
  t.push('    <van-pull-refresh v-model="refreshing" class="vmlm-body" @refresh="onRefresh">');
  t.push('      <van-list v-model:loading="listLoading" :finished="finished" finished-text="没有更多了" @load="onLoad">');
  t.push('        <div v-if="finished && rows.length === 0" class="vmlm-empty">');
  t.push('          <i class="fa-regular fa-folder-open"></i>');
  t.push('          <p>暂无数据</p>');
  t.push('        </div>');
  t.push('        <div v-for="(row, idx) in rows" :key="row.id != null ? row.id : idx" class="vmlm-item" @click="goDetail(row)">');
  t.push('          <!-- 左图位：图片 → 日期块 → 渐变占位 -->');
  t.push('          <div class="vmlm-thumb">');
  t.push('            <img v-if="row._thumbUrl" :src="row._thumbUrl" alt="" loading="lazy" />');
  t.push(`            <div v-else-if="THUMB_KIND === 'date'" class="vmlm-thumb-date">`);
  t.push('              <i class="fa-regular fa-calendar-days"></i>');
  t.push(`              <span>{{ fmtDate(row['${dateTextExpr}']) }}</span>`);
  t.push('            </div>');
  t.push('            <div v-else class="vmlm-thumb-ph" :style="{ background: thumbGradient(row) }">');
  t.push('              <i class="fa-solid fa-newspaper"></i>');
  t.push('            </div>');
  t.push('            <span v-if="row._catLabel" class="vmlm-thumb-tag">{{ row._catLabel }}</span>');
  t.push('          </div>');
  t.push('          <!-- 右文 -->');
  t.push('          <div class="vmlm-main">');
  t.push(`            <h3 class="vmlm-title">{{ row['${titleField}'] }}</h3>`);
  t.push('            <p v-if="row._summary" class="vmlm-summary">{{ row._summary }}</p>');
  if (metaFields.length > 0) {
    t.push('            <div class="vmlm-meta">');
    t.push('              <span v-for="mf in META_FIELDS" :key="mf.columnName" class="vmlm-meta-item">{{ mf.columnComment }}：{{ fmtCell(mf, row) }}</span>');
    t.push('            </div>');
  }
  t.push('          </div>');
  t.push('        </div>');
  t.push('      </van-list>');
  t.push('    </van-pull-refresh>');
  t.push('  </div>');
  t.push('</template>');

  // ---------- 脚本 ----------
  const s = [];
  s.push('<script setup>');
  s.push(hasTree ? "import { ref, reactive, watch, onMounted } from 'vue';" : "import { ref, reactive, onMounted } from 'vue';");
  s.push("import { useRoute, useRouter } from 'vue-router';");
  s.push("import { showToast } from 'vant';");
  s.push('');
  s.push('const route = useRoute();');
  s.push('const router = useRouter();');
  s.push('');
  s.push(`const appId = '${appId}';`);
  s.push('const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);');
  s.push('');
  s.push(`const portalName = '${escJs(portalName)}';`);
  s.push(`const MODULE_NAME = '${mnJs}';`);
  s.push(`const LIST_SERVICE = '${listService}';`);
  if (treeUseOptions) {
    s.push('// 分类字段为文本选项：栏目条直接使用字段静态 options（无需树数据服务）');
    s.push(`const TREE_OPTIONS = ${JSON.stringify(treeOptions)};`);
  } else {
    s.push(`const TREE_SERVICE = '${treeService}';`);
  }
  s.push(`const TITLE_FIELD = '${titleField}';`);
  s.push(`const SUMMARY_FIELD = '${summaryField}';`);
  s.push(`const SUMMARY_IS_HTML = ${summaryIsHtml ? 'true' : 'false'};`);
  s.push(`const THUMB_FIELD = '${thumbField}';`);
  s.push(`const THUMB_KIND = '${thumbKind}';`);
  s.push(`const CAT_FIELD = '${treeField}';`);
  s.push(`const CAT_NAME_FIELD = '${treeNameField}';`);
  s.push(`const META_FIELDS = ${JSON.stringify(metaFields)};`);
  s.push(`const SEARCH_FIELD = '${searchField}';`);
  s.push('const GRADIENTS = [');
  s.push("  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',");
  s.push("  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',");
  s.push("  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'");
  s.push('];');
  s.push(`const DATE_COMPONENTS = ${JSON.stringify(DATE_COMPONENTS)};`);
  s.push('');
  s.push('const rows = ref([]);');
  s.push('const total = ref(0);');
  s.push('const listLoading = ref(false);');
  s.push('const finished = ref(false);');
  s.push('const refreshing = ref(false);');
  s.push('const currentPage = ref(1);');
  s.push('const pageSize = 10;');
  s.push('const currentCatId = ref(\'0\');');
  s.push('const treeData = ref([]);');
  s.push('const treeLoading = ref(false);');
  s.push('');
  s.push('/* ---------- 查询表单 ---------- */');
  s.push(`const queryForm = reactive({
${searchField ? `  ${searchField}: ''` : ''}
});`);
  s.push('');
  s.push('/* ---------- 通用工具 ---------- */');
  s.push('function stripHtml(html) {');
  s.push('  return String(html == null ? \'\' : html)');
  s.push('    .replace(/<[^>]*>/g, \' \')');
  s.push('    .replace(/&nbsp;/gi, \' \')');
  s.push('    .replace(/&amp;/gi, \'&\')');
  s.push('    .replace(/&lt;/gi, \'<\')');
  s.push('    .replace(/&gt;/gi, \'>\')');
  s.push('    .replace(/&quot;/gi, \'"\')');
  s.push('    .replace(/&#39;/gi, "\'")');
  s.push('    .replace(/\\s+/g, \' \').trim();');
  s.push('}');
  s.push('function cutSummary(text) {');
  s.push('  const t = stripHtml(text);');
  s.push('  if (!t) return \'\';');
  s.push('  if (t.length <= 70) return t;');
  s.push('  return t.slice(0, 70).replace(/[，。；、,.!?！？;:：\\s]+$/, \'\') + \'.\';');
  s.push('}');
  s.push('function toMediaUrl(id) {');
  s.push('  return \'/lowCode/file/preview?id=\' + id + \'&appId=\' + appId;');
  s.push('}');
  s.push('function parseMediaUrls(val) {');
  s.push('  if (val == null || val === \'\') return [];');
  s.push('  const s = String(val).trim();');
  s.push('  const looksUrl = (u) => /^(https?:)?\\/\\//.test(u) || /^data:/.test(u) || /^\\/profile\\//.test(u) || /^\\/common\\//.test(u) || /^\\/lowCode\\//.test(u);');
  s.push('  if (looksUrl(s)) return [s];');
  s.push('  // 纯文件 ID（业务表存 sys_file 雪花 ID）：映射为流接口地址');
  s.push('  if (/^\\d+$/.test(s)) return [toMediaUrl(s)];');
  s.push('  if (s.startsWith(\'[\')) {');
  s.push('    try {');
  s.push('      const arr = JSON.parse(s);');
  s.push('      if (Array.isArray(arr)) return arr.map(it => {');
  s.push('        if (it == null) return \'\';');
  s.push('        if (typeof it === \'string\') {');
  s.push('          const t = it.trim();');
  s.push('          return looksUrl(t) ? t : (/^\\d+$/.test(t) ? toMediaUrl(t) : \'\');');
  s.push('        }');
  s.push('        if (typeof it === \'number\') return toMediaUrl(String(it));');
  s.push('        return it.url || it.src || it.fileUrl || \'\';');
  s.push('      }).filter(Boolean);');
  s.push('      return [];');
  s.push('    } catch (e) { return []; }');
  s.push('  }');
  s.push('  if (s.startsWith(\'{\')) {');
  s.push('    try { const o = JSON.parse(s); return [o.url || o.src || o.fileUrl || \'\'].filter(Boolean); } catch (e) { return []; }');
  s.push('  }');
  s.push('  return [];');
  s.push('}');
  s.push('function hasMediaVal(val) {');
  s.push('  if (val == null) return false;');
  s.push('  const s = String(val).trim();');
  s.push('  if (s === \'\' || s === \'[]\' || s === \'{}\' || s === \'null\' || s === \'undefined\') return false;');
  s.push('  return true;');
  s.push('}');
  s.push('function fmtDate(v) {');
  s.push('  if (v == null || v === \'\') return \'--\';');
  s.push('  const s = String(v);');
  s.push('  return s.length > 10 ? s.slice(0, 10) : s;');
  s.push('}');
  s.push('function fmtSwitch(v) {');
  s.push('  const sv = String(v == null ? \'\' : v).toLowerCase();');
  s.push('  if (sv === \'1\' || sv === \'true\') return \'是\';');
  s.push('  if (sv === \'0\' || sv === \'false\' || sv === \'\') return \'否\';');
  s.push('  return String(v);');
  s.push('}');
  s.push('const MEDIA_TYPES = [\'upload\', \'upload-file\', \'file\', \'upload-image\', \'image\', \'image-upload\', \'audio\', \'video\'];');
  s.push('const SELECT_TYPES = [\'select\', \'radio\', \'cascader\', \'tree-select\', \'transfer\', \'checkbox\', \'checkbox-group\', \'dept\'];');
  s.push('function fmtCell(mf, row) {');
  s.push('  if (MEDIA_TYPES.includes(mf.componentType)) return hasMediaVal(row[mf.columnName]) ? \'有\' : \'-\';');
  s.push('  if (mf.componentType === \'switch\') return fmtSwitch(row[mf.columnName]);');
  s.push('  const raw = row[mf.columnName];');
  s.push('  if (raw == null || raw === \'\') {');
  s.push('    const nv = row[mf.columnName + \'Name\'];');
  s.push('    return nv != null && nv !== \'\' ? nv : \'-\';');
  s.push('  }');
  s.push('  if (SELECT_TYPES.includes(mf.componentType)) {');
  s.push('    const nv = row[mf.columnName + \'Name\'];');
  s.push('    return nv != null && nv !== \'\' ? nv : raw;');
  s.push('  }');
  s.push('  if (DATE_COMPONENTS.indexOf(mf.componentType) >= 0) return fmtDate(raw);');
  s.push('  return raw;');
  s.push('}');
  s.push('function hashIdx(str) {');
  s.push('  let h = 0;');
  s.push('  const s = String(str == null ? \'\' : str);');
  s.push('  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;');
  s.push('  return h % GRADIENTS.length;');
  s.push('}');
  s.push('function thumbGradient(row) { return GRADIENTS[hashIdx(row[TITLE_FIELD] || row.id)]; }');
  s.push('');
  s.push('/* ---------- 行数据归一 ---------- */');
  s.push('function normalizeRow(row) {');
  s.push('  if (row == null) return row;');
  s.push('  let summary = SUMMARY_FIELD ? (row[SUMMARY_FIELD] || \'\') : \'\';');
  s.push('  if (summary && SUMMARY_IS_HTML) summary = cutSummary(summary);');
  s.push('  row._summary = summary;');
  s.push('  row._thumbUrl = (THUMB_KIND === \'image\' && THUMB_FIELD) ? (parseMediaUrls(row[THUMB_FIELD])[0] || \'\') : \'\';');
  s.push('  row._catLabel = CAT_FIELD ? (row[CAT_NAME_FIELD] || row[CAT_FIELD] || \'\') : \'\';');
  s.push('  return row;');
  s.push('}');
  s.push('');
  s.push('/* ---------- 数据加载 ---------- */');
  s.push('function collectParams() {');
  s.push('  const body = { pageNum: currentPage.value, pageSize: pageSize };');
  s.push('  if (CAT_FIELD && currentCatId.value !== \'0\') body[CAT_FIELD] = currentCatId.value;');
  s.push('  if (SEARCH_FIELD) {');
  s.push('    const v = queryForm[SEARCH_FIELD];');
  s.push('    if (v !== null && v !== undefined && v !== \'\') body[SEARCH_FIELD] = v;');
  s.push('  }');
  s.push('  return body;');
  s.push('}');
  s.push('async function requestService(code, body) {');
  s.push('  const resp = await fetch(apiUrl(\'/api/lc/data-service/\' + code), {');
  s.push('    method: \'POST\',');
  s.push('    headers: { \'Content-Type\': \'application/json\', \'X-App-Id\': appId },');
  s.push('    body: JSON.stringify(body || {})');
  s.push('  });');
  s.push('  const json = await resp.json();');
  s.push('  if (json && json.code !== 200) throw new Error((json && json.msg) || \'接口异常\');');
  s.push('  return json && (json.data !== undefined ? json.data : json);');
  s.push('}');
  s.push('// van-list 触发的加载：pageNum=1 为新一轮（刷新/查询/切栏目），否则追加下一页');
  s.push('const onLoad = async () => {');
  s.push('  try {');
  s.push('    const data = await requestService(LIST_SERVICE, collectParams());');
  s.push('    const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : []);');
  s.push('    const normalized = (Array.isArray(list) ? list : []).map(normalizeRow);');
  s.push('    rows.value = currentPage.value === 1 ? normalized : rows.value.concat(normalized);');
  s.push('    total.value = data && data.total != null ? Number(data.total) : rows.value.length;');
  s.push('    if (rows.value.length >= total.value || list.length === 0) finished.value = true;');
  s.push('    currentPage.value += 1;');
  s.push('  } catch (e) {');
  s.push('    console.error(\'游客端列表加载失败:\', e);');
  s.push('    if (showToast) showToast(\'数据加载失败，请稍后重试\');');
  s.push('    finished.value = true;');
  s.push('  } finally {');
  s.push('    listLoading.value = false;');
  s.push('    refreshing.value = false;');
  s.push('  }');
  s.push('};');
  s.push('// 下拉刷新');
  s.push('const onRefresh = () => {');
  s.push('  currentPage.value = 1;');
  s.push('  finished.value = false;');
  s.push('  listLoading.value = true;');
  s.push('  onLoad();');
  s.push('};');
  s.push('// 搜索/重置：回到第一页重新加载');
  s.push('const handleQuery = () => {');
  s.push('  currentPage.value = 1;');
  s.push('  finished.value = false;');
  s.push('  listLoading.value = true;');
  s.push('  onLoad();');
  s.push('};');
  if (hasTree) {
    if (treeUseOptions) {
      // 分类字段为文本选项：栏目条直接取字段 options（无数量统计与远程树服务）
      s.push('const fetchTree = () => {');
      s.push('  treeData.value = TREE_OPTIONS.map(o => ({ id: String(o.value), name: o.label, item_count: null }));');
      s.push('};');
    } else {
      s.push('const fetchTree = async () => {');
      s.push('  treeLoading.value = true;');
      s.push('  try {');
      s.push('    const data = await requestService(TREE_SERVICE, {});');
      s.push('    const list = Array.isArray(data) ? data : ((data && data.rows) || []);');
      s.push('    treeData.value = (Array.isArray(list) ? list : []).map(c => ({');
      s.push('      id: String(c.id),');
      s.push('      name: c.name || c.node_name,');
      s.push('      item_count: c.item_count != null ? c.item_count : (c.count != null ? c.count : 0)');
      s.push('    })).filter(c => c.id !== \'0\');');
      s.push('  } catch (e) {');
      s.push('    console.error(\'分类树加载失败:\', e);');
      s.push('  } finally {');
      s.push('    treeLoading.value = false;');
      s.push('  }');
      s.push('};');
    }
    s.push('// 栏目切换后同步 URL 栏目参数：保证后续头部/首页跳转同一栏目时仍能触发响应');
    s.push('const syncUrlCat = (id) => {');
    s.push('  const next = String(id) === \'0\' ? undefined : String(id);');
    s.push('  const cur = route.query.category_id === undefined ? undefined : String(route.query.category_id);');
    s.push('  if (cur === next) return;');
    s.push('  const query = { ...route.query };');
    s.push('  if (next === undefined) delete query.category_id;');
    s.push('  else query.category_id = next;');
    s.push('  router.replace({ path: route.path, query });');
    s.push('};');
    s.push('const selectCat = (id) => {');
    s.push('  if (String(currentCatId.value) === String(id)) return;');
    s.push('  currentCatId.value = String(id);');
    s.push('  syncUrlCat(id);');
    s.push('  currentPage.value = 1;');
    s.push('  finished.value = false;');
    s.push('  rows.value = [];');
    s.push('  listLoading.value = true;');
    s.push('  onLoad();');
    s.push('};');
    s.push('// 读取 URL 栏目参数（头部/首页跳转携带 ?category_id=栏目名或ID）：同步栏目选中态');
    s.push('const applyRouteCat = () => {');
    s.push('  const q = route.query.category_id;');
    s.push('  if (q === undefined || q === null || q === \'\') return;');
    s.push('  const val = String(q);');
    s.push('  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);');
    s.push('  currentCatId.value = hit ? String(hit.id) : val;');
    s.push('};');
    s.push('// URL 栏目参数变化（已在本页时被再次点击）：同步选中并刷新列表');
    s.push('watch(() => route.query.category_id, (nv) => {');
    s.push('  if (nv === undefined || nv === null || nv === \'\') return;');
    s.push('  const val = String(nv);');
    s.push('  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);');
    s.push('  const nextCat = hit ? String(hit.id) : val;');
    s.push('  if (nextCat === String(currentCatId.value)) return;');
    s.push('  currentCatId.value = nextCat;');
    s.push('  currentPage.value = 1;');
    s.push('  finished.value = false;');
    s.push('  rows.value = [];');
    s.push('  listLoading.value = true;');
    s.push('  onLoad();');
    s.push('});');
  }
  s.push('const goDetail = (row) => {');
  s.push('  if (row == null || row.id == null) return;');
  s.push('  // 移动端与电脑端路径规则一致：同层级将 visitor-list 替换为 visitor-form');
  s.push('  const p = route.path.replace(/\\/visitor-list(\\/|\\?.*)?$/, \'/visitor-form\');');
  s.push('  router.push({ path: p, query: { id: row.id } });');
  s.push('};');
  s.push('onMounted(() => {');
  s.push('  document.title = MODULE_NAME + (portalName ? \' - \' + portalName : \'\');');
  if (hasTree) {
    s.push('  fetchTree();');
    s.push('  applyRouteCat();');
  }
  s.push('});');
  s.push('</script>');

  // ---------- 样式 ----------
  const style = STYLE;

  return [t.join('\n'), s.join('\n'), style].join('\n\n');
}

const STYLE = `<style scoped>
/* ===== 游客端移动端列表页（vmlm- 前缀，防与门户壳样式冲突） ===== */
.vmlm-page {
  min-height: 100%;
  background: #f0f5fa;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
  padding-bottom: 12px;
}
/* 栏目横滑条 */
.vmlm-cats {
  display: flex;
  gap: 8px;
  padding: 10px 12px 2px;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: none;
}
.vmlm-cats::-webkit-scrollbar {
  display: none;
}
.vmlm-cat {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 7px 14px;
  border-radius: 16px;
  background: #fff;
  color: #4a5a6a;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(10, 30, 60, 0.06);
  transition: all 0.25s;
  white-space: nowrap;
}
.vmlm-cat-active {
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(45, 95, 168, 0.35);
}
.vmlm-cat-count {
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
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vmlm-summary {
  margin: 0;
  font-size: 12px;
  color: #8a9aa8;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.vmlm-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
  margin-top: auto;
}
.vmlm-meta-item {
  font-size: 11px;
  color: #a0aab4;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
</style>`;
