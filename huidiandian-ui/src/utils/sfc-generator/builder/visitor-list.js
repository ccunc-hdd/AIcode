/**
 * 游客端页面生成器 - 列表页（左树可选 + 上搜索 + 左图右文卡片 + 分页）
 *
 * 游客端列表页规格（左树=第一个勾选 is_tree 的选择类字段；标题=第一个文本字段；
 * 摘要=第一个多行文本(无则富文本 HTML 过滤截 70 字以'.'结尾)；左图位=第一个图片字段→第一个日期字段→create_time；
 * 概要=列表显示其他字段；上搜索=查询字段前 2 默认+高级展开全部）。
 * 输出仅内容区（头部/底部由门户壳渲染）。数据经 SysLcDataService 游客通道匿名访问。
 */
import { classifyVisitorFields, parseStaticOptions, isSelectType, isStaticOptionsTreeCol } from './visitor-common.js';

const DATE_COMPONENTS = ['date-picker', 'time-picker', 'time-select', 'datetime'];

/** HTML 文本/属性安全：去除可能破坏模板的字符 */
const sanitize = (v) => String(v == null ? '' : v).replace(/["'<>&\\]/g, '');
/** JS 字符串安全：转义单引号与反斜杠 */
const escJs = (v) => String(v == null ? '' : v).replace(/\\/g, '\\\\').replace(/'/g, "\\'");

/** 默认两个查询条件的上限（其余进高级查询区） */
const DEFAULT_QUERY_COUNT = 2;

/** 缩进工具 */
const pad = (n) => '  '.repeat(n);

/** 查询控件 HTML（绑定 queryForm.{col}；withOptions 为静态选项；treeOptions 为左树选项） */
function genQueryControlHtml(col, withOptions, treeOptions, indent) {
  const ind = ' '.repeat(indent);
  const ind2 = ' '.repeat(indent + 2);
  const vmodel = `queryForm.${col.columnName}`;
  if (DATE_COMPONENTS.includes(col.componentType)) {
    return `${ind}<el-date-picker v-model="queryForm.${col.columnName}_range" type="daterange"
${ind2}range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期"
${ind2}value-format="YYYY-MM-DD" style="width: 100%" />`;
  }
  if (col.componentType === 'switch') {
    return `${ind}<el-select v-model="${vmodel}" placeholder="请选择" clearable style="width: 100%">
${ind2}<el-option label="是" value="1" />
${ind2}<el-option label="否" value="0" />
${ind}</el-select>`;
  }
  if (isSelectType(col.componentType) && treeOptions) {
    return `${ind}<el-select v-model="${vmodel}" placeholder="请选择${sanitize(col.columnComment)}" clearable style="width: 100%">
${ind2}<el-option v-for="topt in treeOptions" :key="topt.id" :label="topt.name" :value="topt.id" />
${ind}</el-select>`;
  }
  if (isSelectType(col.componentType) && withOptions.length > 0) {
    return `${ind}<el-select v-model="${vmodel}" placeholder="请选择${sanitize(col.columnComment)}" clearable style="width: 100%">
${withOptions.map(o => `${ind2}<el-option label="${sanitize(o.label)}" value="${sanitize(o.value)}" />`).join('\n')}
${ind}</el-select>`;
  }
  return `${ind}<el-input v-model="${vmodel}" placeholder="请输入${sanitize(col.columnComment)}" clearable @keyup.enter="handleQuery" />`;
}

/**
 * 生成游客端列表页 Vue 源码
 * @param table 模型（{ tableName, moduleName, id, categoryId }）
 * @param columns 模型列（驼峰，listModelColumnWithParam 返回）
 * @param ctx { appId, portalName?, treeService?, listService? } 服务编码缺省按 visitor_{tableName}_* 派生
 */
export function buildVisitorListSfc(table, columns, ctx = {}) {
  if (!Array.isArray(columns)) {
    console.error('[buildVisitorListSfc] columns 不是数组:', columns);
    columns = [];
  }
  // appId / 门户名由调用方显式传入（当前登录应用/门户），缺失时留空，不内置项目默认值
  const appId = ctx.appId || '';
  const portalName = ctx.portalName || '';
  const moduleName = table.moduleName || table.tableComment || table.tableName;
  const mn = sanitize(moduleName); // 模板文本/属性插入（去引号等）
  const mnJs = escJs(moduleName); // JS 字符串插入（转义引号）
  const tableName = table.tableName;
  const f = classifyVisitorFields(columns);
  const listService = ctx.listService || `visitor_${tableName}_list`;
  const treeService = ctx.treeService || (f.treeCol ? `visitor_${tableName}_tree` : '');
  const hasTree = !!f.treeCol && !!treeService;
  const treeField = f.treeCol ? f.treeCol.columnName : '';
  const treeNameField = f.treeCol ? treeField + 'Name' : '';
  // 文本选项静态树（optionType 非 remote 且 options 可解析）：左树直接用字段静态 options；remote 分类树走 visitor_*_tree 服务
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

  // 查询字段（默认区前 2 + 高级区其余）
  const queryCols = f.queryCols;
  const defaultQueryCols = queryCols.slice(0, DEFAULT_QUERY_COUNT);
  const advancedQueryCols = queryCols.slice(DEFAULT_QUERY_COUNT);
  // 静态 options 生成期解析（仅 select/radio/checkbox 类），供模板 v-for
  const staticOptionsOf = (col) => {
    if (col.componentType === 'switch') return [];
    if (!isSelectType(col.componentType)) return [];
    return parseStaticOptions(col) || [];
  };
  const qWithOpts = queryCols.map(col => ({
    col,
    opts: staticOptionsOf(col),
    useTree: hasTree && isSelectType(col.componentType) && col.columnName === treeField && !staticOptionsOf(col).length
  }));

  const metaFields = f.metaCols.map(c => ({ columnName: c.columnName, columnComment: c.columnComment, componentType: c.componentType }));
  const queryFieldsMeta = qWithOpts.map(({ col }) => ({ columnName: col.columnName, columnComment: col.columnComment, componentType: col.componentType }));

  // ---------- 模板 ----------
  const t = [];
  t.push('<template>');
  t.push('  <div class="vlm-page">');
  t.push('    <main class="vlm-main">');
  t.push('      <div class="vlm-container" :class="{ \'vlm-no-side\': !showSidebar }">');

  if (hasTree) {
    t.push('        <!-- 左栏分类树 -->');
    t.push('        <aside class="vlm-left" v-if="showSidebar">');
    t.push('          <div class="vlm-left-title"><i class="fa-solid fa-layer-group"></i> 分类筛选</div>');
    t.push('          <div class="vlm-cat-card" :class="{ \'vlm-cat-active\': currentCatId === \'0\' }" @click="selectCat(\'0\')">');
    t.push('            <i class="fa-solid fa-list-ul vlm-cat-icon"></i>');
    t.push(`            <span>全部${mn}</span>`);
    t.push('            <i class="fa-solid fa-arrow-right vlm-cat-arrow"></i>');
    t.push('          </div>');
    t.push('          <div v-for="cat in treeData" :key="cat.id" class="vlm-cat-card"');
    t.push('            :class="{ \'vlm-cat-active\': currentCatId === cat.id }" @click="selectCat(cat.id)">');
    t.push('            <i class="fa-solid fa-folder-open vlm-cat-icon"></i>');
    t.push('            <span class="vlm-cat-name">{{ cat.name }}</span>');
    t.push('            <span v-if="cat.item_count != null" class="vlm-cat-count">{{ cat.item_count }}</span>');
    t.push('          </div>');
    t.push('          <div v-if="treeLoading" class="vlm-tree-loading"><i class="fa-solid fa-spinner fa-spin"></i> 加载中...</div>');
    t.push('        </aside>');
  }

  t.push('        <!-- 右栏内容 -->');
  t.push('        <div class="vlm-content">');

  if (queryCols.length > 0) {
    t.push('          <!-- 查询区 -->');
    t.push('          <div class="vlm-query-card">');
    t.push('            <div class="vlm-query-form">');
    t.push('              <el-form :model="queryForm" size="default" @submit.prevent>');
    t.push('                <div class="vlm-query-row">');
    defaultQueryCols.forEach(col => {
      const item = qWithOpts.find(q => q.col.columnName === col.columnName);
      const treeOpts = item.useTree ? true : false;
      const opts = item.useTree ? [] : item.opts;
      t.push(`                  <el-form-item label="${sanitize(col.columnComment)}" class="vlm-query-item">`);
      t.push(genQueryControlHtml(col, opts, treeOpts, 20));
      t.push('                  </el-form-item>');
    });
    t.push('                  <div class="vlm-query-actions">');
    t.push('                    <el-button type="primary" class="vlm-btn-query" @click="handleQuery">');
    t.push('                      <i class="fa-solid fa-magnifying-glass"></i> 查询');
    t.push('                    </el-button>');
    t.push('                    <el-button class="vlm-btn-reset" @click="handleReset">');
    t.push('                      <i class="fa-solid fa-rotate-left"></i> 重置');
    t.push('                    </el-button>');
    if (advancedQueryCols.length > 0) {
      t.push('                    <el-button type="text" class="vlm-btn-advanced" @click="showAdvanced = !showAdvanced">');
      t.push('                      <i class="fa-solid fa-chevron-down" :class="{ \'vlm-rotate-180\': showAdvanced }"></i> 高级查询');
      t.push('                    </el-button>');
    }
    t.push('                  </div>');
    t.push('                </div>');

    if (advancedQueryCols.length > 0) {
      t.push('                <!-- 高级查询展开区 -->');
      t.push('                <transition name="vlm-fade">');
      t.push('                  <div v-show="showAdvanced" class="vlm-query-advanced">');
      t.push('                    <el-row :gutter="16">');
      advancedQueryCols.forEach(col => {
        const item = qWithOpts.find(q => q.col.columnName === col.columnName);
        const treeOpts = item.useTree ? true : false;
        const opts = item.useTree ? [] : item.opts;
        t.push('                      <el-col :span="12">');
        t.push(`                        <el-form-item label="${sanitize(col.columnComment)}">`);
        t.push(genQueryControlHtml(col, opts, treeOpts, 24));
        t.push('                        </el-form-item>');
        t.push('                      </el-col>');
      });
      t.push('                    </el-row>');
      t.push('                  </div>');
      t.push('                </transition>');
    }
    t.push('              </el-form>');
    t.push('            </div>');
    t.push('          </div>');
  }

  // 列表卡片区
  t.push('          <!-- 列表区 -->');
  t.push('          <div class="vlm-list-card">');
  t.push('            <div class="vlm-list-head">');
  t.push(`              <h2 class="vlm-list-title"><i class="fa-solid fa-newspaper"></i> ${mn}</h2>`);
  t.push('              <span class="vlm-list-total" v-if="total > 0">共 {{ total }} 条</span>');
  t.push('            </div>');
  t.push('            <div class="vlm-list-body">');
  t.push('              <div v-if="loading && rows.length === 0" class="vlm-empty-tip">');
  t.push('                <i class="fa-solid fa-spinner fa-spin"></i> 数据加载中...');
  t.push('              </div>');
  t.push('              <div v-else-if="rows.length === 0" class="vlm-empty-tip">');
  t.push('                <i class="fa-solid fa-inbox"></i> 暂无数据');
  t.push('              </div>');
  t.push('              <div v-for="(row, idx) in rows" :key="row.id != null ? row.id : idx" class="vlm-card-item" @click="goDetail(row)">');
  t.push('                <div class="vlm-card-inner">');
  t.push('                  <!-- 左图位 -->');
  t.push('                  <div class="vlm-thumb">');
  t.push('                    <img v-if="row._thumbUrl" :src="row._thumbUrl" class="vlm-thumb-img" alt="" loading="lazy" />');
  t.push(`                    <div v-else-if="THUMB_KIND === 'date'" class="vlm-thumb-date">`);
  t.push('                      <i class="fa-regular fa-calendar-days vlm-thumb-date-icon"></i>');
  t.push(`                      <span class="vlm-thumb-date-text">{{ fmtDate(row['${dateTextExpr}']) }}</span>`);
  t.push('                    </div>');
  t.push('                    <div v-else class="vlm-thumb-ph" :style="{ background: thumbGradient(row) }">');
  t.push('                      <i :class="thumbIcon(row)" class="vlm-thumb-ph-icon"></i>');
  t.push('                    </div>');
  t.push('                    <span v-if="row._catLabel" class="vlm-thumb-tag">{{ row._catLabel }}</span>');
  t.push('                  </div>');
  t.push('                  <!-- 右文 -->');
  t.push('                  <div class="vlm-card-main">');
  t.push('                    <div class="vlm-title-row">');
  t.push(`                      <h3 class="vlm-title">{{ row['${titleField}'] }}</h3>`);
  t.push('                      <i class="fa-solid fa-angle-right vlm-title-arrow"></i>');
  t.push('                    </div>');
  t.push('                    <p v-if="row._summary" class="vlm-summary">{{ row._summary }}</p>');
  if (metaFields.length > 0) {
    t.push('                    <div class="vlm-meta">');
    t.push('                      <span v-for="mf in META_FIELDS" :key="mf.columnName" class="vlm-meta-item">');
    t.push('                        <i class="fa-solid fa-circle-info"></i>');
    t.push('                        <span class="vlm-meta-label">{{ mf.columnComment }}：</span>');
    t.push('                        <span class="vlm-meta-value">{{ fmtCell(mf, row) }}</span>');
    t.push('                      </span>');
    t.push('                    </div>');
  }
  t.push('                  </div>');
  t.push('                </div>');
  t.push('                <div class="vlm-divider"></div>');
  t.push('              </div>');
  t.push('            </div>');
  t.push('            <!-- 分页 -->');
  t.push('            <div class="vlm-pager" v-if="total > 0">');
  t.push('              <el-pagination');
  t.push('                v-model:current-page="currentPage"');
  t.push('                v-model:page-size="pageSize"');
  t.push('                :total="total"');
  t.push('                :page-sizes="[10, 20, 50]"');
  t.push('                layout="prev, pager, next, sizes, jumper"');
  t.push('                @size-change="handleQuery"');
  t.push('                @current-change="fetchList"');
  t.push('              />');
  t.push('            </div>');
  t.push('          </div>');
  t.push('        </div>');
  t.push('      </div>');
  t.push('    </main>');
  t.push('  </div>');
  t.push('</template>');

  // ---------- 脚本 ----------
  const s = [];
  s.push('<script setup>');
  s.push(hasTree ? "import { ref, reactive, watch, onMounted } from 'vue';" : "import { ref, reactive, onMounted } from 'vue';");
  s.push("import { useRoute, useRouter } from 'vue-router';");
  s.push("import { ElMessage } from 'element-plus';");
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
    s.push('// 分类字段为文本选项：左树直接使用字段静态 options（无需树数据服务）');
    s.push(`const TREE_OPTIONS = ${JSON.stringify(treeOptions)};`);
  } else {
    s.push(`const TREE_SERVICE = '${treeService}';`);
  }
  s.push(`const TITLE_FIELD = '${titleField}';`);
  s.push(`const SUMMARY_FIELD = '${summaryField}';`);
  s.push(`const SUMMARY_IS_HTML = ${summaryIsHtml ? 'true' : 'false'};`);
  s.push(`const THUMB_FIELD = '${thumbField}';`);
  s.push(`const THUMB_KIND = '${thumbKind}';`);
  s.push(`const DATE_TEXT_FIELD = '${dateTextField}';`);
  s.push(`const CAT_FIELD = '${treeField}';`);
  s.push(`const CAT_NAME_FIELD = '${treeNameField}';`);
  s.push(`const META_FIELDS = ${JSON.stringify(metaFields)};`);
  s.push(`const QUERY_FIELDS = ${JSON.stringify(queryFieldsMeta)};`);
  s.push('const GRADIENTS = [');
  s.push("  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',");
  s.push("  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',");
  s.push("  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'");
  s.push('];');
  s.push(`const DATE_COMPONENTS = ${JSON.stringify(DATE_COMPONENTS)};`);
  s.push('');
  s.push('const rows = ref([]);');
  s.push('const total = ref(0);');
  s.push('const loading = ref(false);');
  s.push('const currentPage = ref(1);');
  s.push('const pageSize = ref(10);');
  s.push('const currentCatId = ref(\'0\');');
  s.push('const treeData = ref([]);');
  s.push('const treeLoading = ref(false);');
  s.push('const showAdvanced = ref(false);');
  s.push('const showSidebar = ref(' + (hasTree ? 'true' : 'false') + ');');
  s.push('');
  s.push('');
  s.push('/* ---------- 查询表单 ---------- */');
  s.push(`const queryForm = reactive({
${queryCols.map(c => `  ${c.columnName}: ''`).join(',\n')}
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
  s.push('function thumbIcon(row) {');
  s.push('  const icons = [\'fa-solid fa-newspaper\', \'fa-solid fa-file-lines\', \'fa-solid fa-scroll\', \'fa-solid fa-book-open\', \'fa-solid fa-bullhorn\', \'fa-solid fa-megaphone\', \'fa-solid fa-landmark\', \'fa-solid fa-star\'];');
  s.push('  return icons[hashIdx(row[TITLE_FIELD] || row.id) % icons.length];');
  s.push('}');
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
  s.push('  const body = { pageNum: currentPage.value, pageSize: pageSize.value };');
  s.push('  if (CAT_FIELD && currentCatId.value !== \'0\') body[CAT_FIELD] = currentCatId.value;');
  s.push('  QUERY_FIELDS.forEach(qf => {');
  s.push('    if (DATE_COMPONENTS.indexOf(qf.componentType) >= 0) {');
  s.push('      const range = queryForm[qf.columnName + \'_range\'];');
  s.push('      if (range && range.length === 2) {');
  s.push('        body[qf.columnName + \'_begin\'] = range[0];');
  s.push('        body[qf.columnName + \'_end\'] = range[1];');
  s.push('      }');
  s.push('    } else {');
  s.push('      const v = queryForm[qf.columnName];');
  s.push('      if (v !== null && v !== undefined && v !== \'\') body[qf.columnName] = v;');
  s.push('    }');
  s.push('  });');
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
  s.push('const fetchList = async () => {');
  s.push('  loading.value = true;');
  s.push('  try {');
  s.push('    const data = await requestService(LIST_SERVICE, collectParams());');
  s.push('    const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : []);');
  s.push('    rows.value = (Array.isArray(list) ? list : []).map(normalizeRow);');
  s.push('    total.value = data && data.total != null ? Number(data.total) : rows.value.length;');
  s.push('  } catch (e) {');
  s.push('    console.error(\'游客端列表加载失败:\', e);');
  s.push('    ElMessage.error(\'数据加载失败，请稍后重试\');');
  s.push('  } finally {');
  s.push('    loading.value = false;');
  s.push('  }');
  s.push('};');
  if (hasTree) {
    if (treeUseOptions) {
      // 分类字段为文本选项：左树直接取字段 options（无数量统计与远程树服务）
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
      s.push('    showSidebar.value = false;');
      s.push('  } finally {');
      s.push('    treeLoading.value = false;');
      s.push('  }');
      s.push('};');
    }
  }
  s.push('const handleQuery = () => {');
  s.push('  currentPage.value = 1;');
  s.push('  fetchList();');
  s.push('};');
  s.push('const handleReset = () => {');
  s.push('  QUERY_FIELDS.forEach(qf => {');
  s.push('    if (DATE_COMPONENTS.indexOf(qf.componentType) >= 0) queryForm[qf.columnName + \'_range\'] = null;');
  s.push('    else queryForm[qf.columnName] = \'\';');
  s.push('  });');
  s.push(hasTree ? '  if (CAT_FIELD) { currentCatId.value = \'0\'; syncUrlCat(\'0\'); }' : '  if (CAT_FIELD) currentCatId.value = \'0\';');
  s.push('  currentPage.value = 1;');
  s.push('  fetchList();');
  s.push('};');
  if (hasTree) {
    s.push('// 左树切换后同步 URL 栏目参数：保证后续头部/首页跳转同一栏目时仍能触发响应');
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
    s.push('  currentCatId.value = String(id);');
    s.push('  syncUrlCat(id);');
    s.push('  currentPage.value = 1;');
    s.push('  fetchList();');
    s.push('};');
    s.push('// 读取 URL 栏目参数（头部/首页跳转携带 ?category_id=栏目名）：同步左树选中态');
    s.push('const applyRouteCat = () => {');
    s.push('  const q = route.query.category_id;');
    s.push('  if (q === undefined || q === null || q === \'\') return false;');
    s.push('  const val = String(q);');
    s.push('  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);');
    s.push('  currentCatId.value = hit ? String(hit.id) : val;');
    s.push('  return true;');
    s.push('};');
    s.push('// URL 栏目参数变化（已在本页时被再次点击）：同步选中并刷新列表');
    s.push('watch(() => route.query.category_id, (nv) => {');
    s.push('  if (nv === undefined || nv === null || nv === \'\') return;');
    s.push('  const val = String(nv);');
    s.push('  const hit = treeData.value.find(c => String(c.id) === val || String(c.name) === val);');
    s.push('  const nextCat = hit ? String(hit.id) : val;');
    s.push('  if (nextCat === currentCatId.value) return;');
    s.push('  currentCatId.value = nextCat;');
    s.push('  currentPage.value = 1;');
    s.push('  fetchList();');
    s.push('});');
  }
  s.push('const goDetail = (row) => {');
  s.push('  if (row == null || row.id == null) return;');
  s.push('  const p = route.path.replace(/\\/visitor-list(\\/|\\?.*)?$/, \'/visitor-form\');');
  s.push('  router.push({ path: p, query: { id: row.id } });');
  s.push('};');
  s.push('onMounted(() => {');
  s.push('  document.title = MODULE_NAME + (portalName ? \' - \' + portalName : \'\');');
  if (hasTree) {
    s.push('  fetchTree();');
    s.push('  applyRouteCat();');
  }
  s.push('  fetchList();');
  s.push('});');
  s.push('</script>');

  // ---------- 样式 ----------
  const style = STYLE;

  return [t.join('\n'), s.join('\n'), style].join('\n\n');
}

const STYLE = `<style>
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
</style>`;
