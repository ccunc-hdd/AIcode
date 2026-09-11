/**
 * 游客端页面生成器 - 表单页/详情页（标题+上区信息行 / 下划线以下分区 + 顶部选项卡子模块列表）
 *
 * 游客端表单页规格（上区=第一个文本字段、第二个文本字段、其余列表页显示字段；
 * 下区=多行文本、其余简易字段、视频/音频/图片/正文详情/附件资料（值非空才显示）；
 * 选项卡：相关字段设置"选项卡显示"（tab_display='1'）时顶部页签切换子模块数据列表）。
 * 输出仅内容区（头部/底部由门户壳渲染）。数据经 SysLcDataService 游客通道匿名访问。
 */
import { classifyVisitorFields, parseStaticOptions, isStaticOptionsTreeCol } from './visitor-common.js';

/** HTML 文本/属性安全 */
const sanitize = (v) => String(v == null ? '' : v).replace(/["'<>&\\]/g, '');
/** JS 字符串安全 */
const escJs = (v) => String(v == null ? '' : v).replace(/\\/g, '\\\\').replace(/'/g, "\\'");

const colMeta = (c) => ({ columnName: c.columnName, label: c.columnComment, componentType: c.componentType });

/**
 * 生成游客端表单页 Vue 源码
 * @param table 模型（{ tableName, moduleName }）
 * @param columns 模型列（驼峰）
 * @param ctx { appId, portalName?, listService?, detailService?, treeService?, tabs?: [{ columnName, title, service, subTitleField, subSummaryField, subIsHtml, subThumbField, subDateField }] }
 */
export function buildVisitorFormSfc(table, columns, ctx = {}) {
  if (!Array.isArray(columns)) {
    console.error('[buildVisitorFormSfc] columns 不是数组:', columns);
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
  const tabsMeta = ctx.tabs || [];

  const detailService = ctx.detailService || `visitor_${tableName}_detail`;
  const listService = ctx.listService || `visitor_${tableName}_list`;
  const treeService = ctx.treeService || (f.treeCol ? `visitor_${tableName}_tree` : '');
  const hasTree = !!f.treeCol && !!treeService;
  const treeField = f.treeCol ? f.treeCol.columnName : '';
  const treeNameField = f.treeCol ? treeField + 'Name' : '';
  // 文本选项静态树（optionType 非 remote 且 options 可解析）：左树直接用字段静态 options；remote 分类树走 visitor_*_tree 服务
  const treeOptions = hasTree && isStaticOptionsTreeCol(f.treeCol) ? (parseStaticOptions(f.treeCol) || []) : [];
  const treeUseOptions = treeOptions.length > 0;

  const titleField = f.titleCol ? f.titleCol.columnName : 'id';
  const secondTextField = f.secondTextCol ? f.secondTextCol.columnName : '';
  // 上区信息行（第二文本字段之后列表显示字段；second 单独副标题行展示）
  // 分类/创建时间已在 meta 行展示，剔除避免重复
  const gridCols = f.formTopCols
    .filter(c => c.columnName !== titleField && c.columnName !== secondTextField)
    .filter(c => c.columnName !== treeField && c.columnName !== 'create_time')
    .map(colMeta);
  // 下区
  const textareaCols = f.textareaCols.map(colMeta);
  const simpleCols = f.formSimpleCols.map(colMeta);
  const videoCols = f.videoCols.map(colMeta);
  const audioCols = f.audioCols.map(colMeta);
  const imageGroups = f.imageCols.map(colMeta); // 每字段一个图组
  const editorCols = f.editorCols.map(colMeta);
  const fileCols = f.fileCols.map(colMeta);
  // 选项卡（子模块）
  const tabMeta = tabsMeta.map(tb => ({
    columnName: tb.columnName,
    title: sanitize(tb.title || tb.columnName),
    service: tb.service,
    subTitleField: tb.subTitleField || 'id',
    subSummaryField: tb.subSummaryField || '',
    subIsHtml: !!tb.subIsHtml,
    subThumbField: tb.subThumbField || '',
    subDateField: tb.subDateField || 'create_time'
  }));

  const hasSections =
    textareaCols.length + simpleCols.length + videoCols.length + audioCols.length +
    imageGroups.length + editorCols.length + fileCols.length > 0;
  // 有选项卡且有正文内容时：正文收进"内容查看"页签（无选项卡保持原平铺布局）
  const hasContentTab = tabMeta.length > 0 && hasSections;

  // ============ 模板 ============
  const t = [];
  t.push('<template>');
  t.push('  <div class="vfm-page">');
  t.push('    <main class="vfm-main">');
  t.push('      <div class="vfm-container" :class="{ \'vfm-no-side\': !showSidebar }">');

  if (hasTree) {
    t.push('        <!-- 左栏分类树（点击跳回列表页并携带分类） -->');
    t.push('        <aside class="vfm-left" v-if="showSidebar">');
    t.push('          <div class="vfm-left-title"><i class="fa-solid fa-layer-group"></i> 分类筛选</div>');
    t.push('          <div class="vfm-cat-card" @click="goListWithCat(\'0\')">');
    t.push('            <i class="fa-solid fa-list-ul vfm-cat-icon"></i>');
    t.push(`            <span>全部${mn}</span>`);
    t.push('            <i class="fa-solid fa-arrow-right vfm-cat-arrow"></i>');
    t.push('          </div>');
    t.push('          <div v-for="cat in treeData" :key="cat.id" class="vfm-cat-card" @click="goListWithCat(cat.id)">');
    t.push('            <i class="fa-solid fa-folder-open vfm-cat-icon"></i>');
    t.push('            <span class="vfm-cat-name">{{ cat.name }}</span>');
    t.push('            <span v-if="cat.item_count != null" class="vfm-cat-count">{{ cat.item_count }}</span>');
    t.push('          </div>');
    t.push('          <div v-if="treeLoading" class="vfm-tree-loading"><i class="fa-solid fa-spinner fa-spin"></i> 加载中...</div>');
    t.push('        </aside>');
  }

  t.push('        <!-- 详情内容 -->');
  t.push('        <div class="vfm-content">');
  t.push('          <div class="vfm-back-row">');
  t.push('            <el-button text class="vfm-back-btn" @click="goBack">');
  t.push('              <i class="fa-solid fa-arrow-left"></i> 返回列表');
  t.push('            </el-button>');
  t.push('            <span class="vfm-breadcrumb" v-if="CAT_FIELD && detail">');
  t.push('              <i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || \'全部\' }}');
  t.push('            </span>');
  t.push('          </div>');
  t.push('          <div class="vfm-detail-card">');
  t.push('            <div v-if="loading" class="vfm-empty-tip">');
  t.push('              <i class="fa-solid fa-spinner fa-spin"></i> 数据加载中...');
  t.push('            </div>');
  t.push('            <div v-else-if="!detail" class="vfm-empty-tip">');
  t.push('              <i class="fa-solid fa-circle-exclamation"></i> 未找到相关数据');
  t.push('              <div class="vfm-empty-action"><el-button type="primary" @click="goBack">返回列表</el-button></div>');
  t.push('            </div>');
  t.push('            <template v-else>');
  t.push('              <!-- 标题区 -->');
  t.push(`              <h1 class="vfm-title">{{ detail['${titleField}'] || '${mnJs}' }}</h1>`);
  if (secondTextField) {
    t.push(`              <p v-if="detail['${secondTextField}']" class="vfm-subtitle">{{ detail['${secondTextField}'] }}</p>`);
  }
  t.push('              <!-- 上区信息行（一行 meta：分类/时间/列表显示字段同行横排，图标+值，不展示标签名称；与分类/时间重复的字段不再重复展示） -->');
  t.push('              <div class="vfm-meta-row">');
  t.push('                <span v-if="CAT_FIELD"><i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || \'-\' }}</span>');
  t.push('                <span><i class="fa-regular fa-clock"></i> {{ fmtDate(detail.create_time) }}</span>');
  if (gridCols.length > 0) {
    t.push('                <span v-for="(c, gi) in GRID_COLS" :key="gi">');
    t.push('                  <i :class="infoIconOf(c)"></i> {{ fmtCell(c, detail) }}');
    t.push('                </span>');
  }
  t.push('              </div>');

  // 下划线以下的正文分区：先收集到 body，无选项卡时平铺展示；有选项卡时收进"内容查看"页签
  const body = [];
  if (hasSections) {
    // 下划线以下分区
    if (textareaCols.length > 0) {
      body.push('              <!-- 多行文本（不展示字段标签标题行） -->');
      body.push('              <div v-for="(c, si) in TEXTAREA_COLS" :key="\'ta\' + si" class="vfm-sec">');
      body.push('                <div class="vfm-sec-text">{{ detail[c.columnName] || \'-\' }}</div>');
      body.push('              </div>');
    }
    if (simpleCols.length > 0) {
      body.push('              <!-- 其余简易字段 -->');
      body.push('              <div class="vfm-sec">');
      body.push('                <div class="vfm-info-grid">');
      body.push('                  <div v-for="(c, gi) in SIMPLE_COLS" :key="\'s\' + gi" class="vfm-info-item">');
      body.push('                    <span class="vfm-info-label">{{ c.label }}</span>');
      body.push('                    <span class="vfm-info-value">{{ fmtCell(c, detail) }}</span>');
      body.push('                  </div>');
      body.push('                </div>');
      body.push('              </div>');
    }
    videoCols.forEach(c => {
      body.push('              <!-- 视频 -->');
      body.push(`              <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vfm-sec">`);
      body.push(`                <video v-if="mediaUrlOf(detail['${c.columnName}'])" :src="mediaUrlOf(detail['${c.columnName}'])" controls class="vfm-player"></video>`);
      body.push(`                <div v-else class="vfm-sec-text">{{ detail['${c.columnName}'] }}</div>`);
      body.push('              </div>');
    });
    audioCols.forEach(c => {
      body.push('              <!-- 音频 -->');
      body.push(`              <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vfm-sec">`);
      body.push(`                <audio v-if="mediaUrlOf(detail['${c.columnName}'])" :src="mediaUrlOf(detail['${c.columnName}'])" controls class="vfm-player vfm-audio"></audio>`);
      body.push(`                <div v-else class="vfm-sec-text">{{ detail['${c.columnName}'] }}</div>`);
      body.push('              </div>');
    });
    if (imageGroups.length > 0) {
      body.push('              <!-- 图片（轮播展示，样式参考新闻资讯详情页） -->');
      imageGroups.forEach(c => {
        body.push(`              <div v-if="urlsOf(detail['${c.columnName}']).length > 0" class="vfm-carousel-wrap">`);
        body.push('                <el-carousel :interval="4000" arrow="hover" indicator-position="outside" height="280px">');
        body.push(`                  <el-carousel-item v-for="(u, ui) in urlsOf(detail['${c.columnName}'])" :key="ui">`);
        body.push(`                    <!-- 点击放大走 el-image 预览层，避免直接打开媒体流地址产生乱码 -->`);
        body.push(`                    <el-image :src="u" fit="cover" :preview-src-list="urlsOf(detail['${c.columnName}'])" :initial-index="ui" preview-teleported class="vfm-carousel-img" />`);
        body.push('                  </el-carousel-item>');
        body.push('                </el-carousel>');
        body.push('              </div>');
      });
    }
    editorCols.forEach(c => {
      body.push('              <!-- 正文详情 -->');
      body.push(`              <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vfm-sec">`);
      body.push(`                <div class="vfm-rich" v-html="detail['${c.columnName}']"></div>`);
      body.push('              </div>');
    });
    if (fileCols.length > 0) {
      body.push('              <!-- 附件资料（卡片样式参考新闻资讯详情页，含文件大小与下载按钮） -->');
      fileCols.forEach(c => {
        body.push(`              <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vfm-sec vfm-attach-sec">`);
        body.push(`                <h3 class="vfm-sec-title"><i class="fa-solid fa-paperclip"></i> ${sanitize(fileCols.length > 1 ? c.label : '附件资料')}</h3>`);
        body.push(`                <div class="vfm-file-list">`);
        body.push(`                  <div v-for="(fl, fi) in filesOf(detail, '${c.columnName}')" :key="fi" class="vfm-file-item">`);
        body.push('                    <div class="vfm-file-icon"><i :class="fileIconOf(fl.name)"></i></div>');
        body.push('                    <div class="vfm-file-info">');
        body.push('                      <span class="vfm-file-name">{{ fl.name }}</span>');
        body.push('                      <span v-if="fmtSize(fl.size)" class="vfm-file-size">{{ fmtSize(fl.size) }}</span>');
        body.push('                    </div>');
        body.push('                    <button v-if="fl.id && fileKindOf(fl.name)" type="button" class="vfm-file-preview" @click.stop="previewFile(fl)">预览</button>');
        body.push('                    <button v-if="fl.id" type="button" class="vfm-file-download" @click.stop="downloadFile(fl)"><i class="fa-solid fa-download"></i> 下载</button>');
        body.push('                    <a v-else-if="fl.url" :href="fl.url" target="_blank" rel="noopener" class="vfm-file-download"><i class="fa-solid fa-download"></i> 下载</a>');
        body.push('                  </div>');
        body.push('                </div>');
        body.push('              </div>');
      });
    }
  }

  // 选项卡（子模块列表）：置于顶部信息行之后，页签切换；内容查看页签收纳正文分区；卡片样式对齐列表页
  if (tabMeta.length > 0) {
    t.push('              <!-- 顶部选项卡：内容查看 + 子模块数据列表 -->');
    t.push('              <div class="vfm-tabs-wrap">');
    t.push('                <el-tabs v-model="activeTabName">');
    if (hasContentTab) {
      t.push('                  <!-- 内容查看：正文分区与 git 版本逐行一致，仅由本次选项卡结构包裹 -->');
      t.push('                  <el-tab-pane label="内容查看" name="__content__">');
      body.forEach(line => t.push(line));
      t.push('                  </el-tab-pane>');
    }
    tabMeta.forEach(tb => {
      t.push(`                  <el-tab-pane label="${tb.title}" :name="'${tb.columnName}'">`);
      t.push('                    <div class="vfm-sub-list">');
      t.push(`                      <div v-if="tabLoading['${tb.columnName}']" class="vfm-sub-empty"><i class="fa-solid fa-spinner fa-spin"></i> 加载中...</div>`);
      t.push(`                      <div v-else-if="tabRows['${tb.columnName}'].length === 0" class="vfm-sub-empty">暂无数据</div>`);
      t.push(`                      <div v-for="(sub, subi) in tabRows['${tb.columnName}']" :key="subi" class="vfm-sub-row">`);
      t.push('                        <div class="vfm-sub-inner">');
      t.push('                          <div class="vfm-sub-thumb">');
      if (tb.subThumbField) {
        t.push(`                            <img v-if="urlsOf(sub['${tb.subThumbField}'])[0]" :src="urlsOf(sub['${tb.subThumbField}'])[0]" class="vfm-sub-thumb-img" alt="" loading="lazy" />`);
        t.push('                            <div v-else class="vfm-sub-thumb-date">');
      } else {
        t.push('                            <div class="vfm-sub-thumb-date">');
      }
      t.push('                              <i class="fa-regular fa-calendar-days vfm-sub-thumb-date-icon"></i>');
      t.push(`                              <span class="vfm-sub-thumb-date-text">{{ fmtDate(sub['${tb.subDateField}']) }}</span>`);
      t.push('                            </div>');
      t.push('                          </div>');
      t.push('                          <div class="vfm-sub-main">');
      t.push(`                            <div class="vfm-sub-title">{{ sub['${tb.subTitleField}'] || '-' }}</div>`);
      if (tb.subSummaryField) {
        t.push(`                            <div v-if="subSummaryOf(sub, '${tb.subSummaryField}', ${tb.subIsHtml})" class="vfm-sub-summary">{{ subSummaryOf(sub, '${tb.subSummaryField}', ${tb.subIsHtml}) }}</div>`);
      }
      t.push(`                            <div class="vfm-sub-date"><i class="fa-regular fa-clock"></i> {{ fmtDate(sub['${tb.subDateField}']) }}</div>`);
      t.push('                          </div>');
      t.push('                        </div>');
      t.push('                        <div class="vfm-sub-divider"></div>');
      t.push('                      </div>');
      t.push('                    </div>');
      t.push('                  </el-tab-pane>');
    });
    t.push('                </el-tabs>');
    t.push('              </div>');
  } else {
    t.push('              <div class="vfm-rule"></div>');
    body.forEach(line => t.push(line));
  }

  t.push('            </template>');
  t.push('          </div>');
  t.push('        </div>');
  t.push('      </div>');
  t.push('    </main>');
  t.push('    <!-- 附件在线预览弹层（Blob 预览，避免直接打开媒体流地址乱码） -->');
  t.push('    <el-dialog v-model="previewVisible" :title="previewState.name || \'文件预览\'" width="90%" top="6vh" append-to-body class="vfm-preview-dialog" @closed="closePreview">');
  t.push('      <img v-if="previewState.kind === \'image\'" :src="previewState.url" class="vfm-preview-media" alt="" />');
  t.push('      <video v-else-if="previewState.kind === \'video\'" :src="previewState.url" controls class="vfm-preview-media"></video>');
  t.push('      <audio v-else-if="previewState.kind === \'audio\'" :src="previewState.url" controls class="vfm-preview-audio"></audio>');
  t.push('      <iframe v-else-if="previewState.kind === \'iframe\'" :src="previewState.url" class="vfm-preview-frame" title="文件预览"></iframe>');
  t.push('    </el-dialog>');
  t.push('  </div>');
  t.push('</template>');

  // ============ 脚本 ============
  const s = [];
  s.push('<script setup>');
  s.push("import { ref, reactive, onMounted } from 'vue';");
  s.push("import { useRoute, useRouter } from 'vue-router';");
  s.push("import { ElMessage } from 'element-plus';");
  s.push('');
  s.push('const route = useRoute();');
  s.push('const router = useRouter();');
  s.push('');
  s.push(`const appId = '${appId}';`);
  s.push('const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);');
  s.push(`const portalName = '${escJs(portalName)}';`);
  s.push(`const MODULE_NAME = '${mnJs}';`);
  s.push(`const LIST_SERVICE = '${listService}';`);
  s.push(`const DETAIL_SERVICE = '${detailService}';`);
  s.push(`const FILES_SERVICE = '${String(detailService).replace(/_detail$/, '_files')}';`);
  s.push(`// 需要展示文件名/大小的附件列（值非空时异步联查 sys_file 回填 <col>Names / <col>Sizes）`);
  s.push(`const FILE_COLS = ${JSON.stringify(fileCols.map(c => c.columnName))};`);
  if (treeUseOptions) {
    s.push('// 分类字段为文本选项：左树直接使用字段静态 options（无需树数据服务）');
    s.push(`const TREE_OPTIONS = ${JSON.stringify(treeOptions)};`);
  } else {
    s.push(`const TREE_SERVICE = '${treeService}';`);
  }
  s.push(`const TITLE_FIELD = '${titleField}';`);
  s.push(`const SECOND_TEXT_FIELD = '${secondTextField}';`);
  s.push(`const CAT_FIELD = '${treeField}';`);
  s.push(`const CAT_NAME_FIELD = '${treeNameField}';`);
  s.push(`const GRID_COLS = ${JSON.stringify(gridCols)};`);
  s.push(`const TEXTAREA_COLS = ${JSON.stringify(textareaCols)};`);
  s.push(`const SIMPLE_COLS = ${JSON.stringify(simpleCols)};`);
  s.push(`const TABS = ${JSON.stringify(tabMeta)};`);
  s.push('');
  s.push('const detail = ref(null);');
  s.push('const loading = ref(false);');
  s.push('const treeData = ref([]);');
  s.push('const treeLoading = ref(false);');
  s.push('const showSidebar = ref(' + (hasTree ? 'true' : 'false') + ');');
  // 有"内容查看"页签时默认激活它（正文优先展示），否则激活第一个子表页签
  s.push(`const activeTabName = ref('${escJs(hasContentTab ? '__content__' : (tabMeta.length > 0 ? tabMeta[0].columnName : ''))}');`);
  s.push('const tabRows = reactive({});');
  s.push('const tabLoading = reactive({});');
  s.push('');
  s.push('/* ---------- 通用工具 ---------- */');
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
  s.push('function fmtSize(bytes) {');
  s.push('  const n = Number(bytes);');
  s.push('  if (bytes == null || bytes === \'\' || isNaN(n) || n <= 0) return \'\';');
  s.push('  if (n < 1024) return n + \' B\';');
  s.push('  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + \' KB\';');
  s.push('  if (n < 1024 * 1024 * 1024) return (n / (1024 * 1024)).toFixed(1) + \' MB\';');
  s.push('  return (n / (1024 * 1024 * 1024)).toFixed(2) + \' GB\';');
  s.push('}');
  s.push('const MEDIA_TYPES = [\'upload\', \'upload-file\', \'file\', \'upload-image\', \'image\', \'image-upload\', \'audio\', \'video\'];');
  s.push('const SELECT_TYPES = [\'select\', \'radio\', \'cascader\', \'tree-select\', \'transfer\', \'checkbox\', \'checkbox-group\', \'dept\'];');
  s.push('const DATE_TYPES = [\'date-picker\', \'time-picker\', \'time-select\', \'datetime\'];');
  s.push('function fmtCell(c, row) {');
  s.push('  const raw = row[c.columnName];');
  s.push('  if (MEDIA_TYPES.indexOf(c.componentType) >= 0) return hasMediaVal(raw) ? \'有\' : \'-\';');
  s.push('  if (c.componentType === \'switch\') return fmtSwitch(raw);');
  s.push('  if (raw == null || raw === \'\') {');
  s.push('    const nv = row[c.columnName + \'Name\'];');
  s.push('    return nv != null && nv !== \'\' ? nv : \'-\';');
  s.push('  }');
  s.push('  if (SELECT_TYPES.indexOf(c.componentType) >= 0) {');
  s.push('    const nv = row[c.columnName + \'Name\'];');
  s.push('    return nv != null && nv !== \'\' ? nv : raw;');
  s.push('  }');
  s.push('  if (DATE_TYPES.indexOf(c.componentType) >= 0) return fmtDate(raw);');
  s.push('  return raw;');
  s.push('}');
  s.push('function infoIconOf(c) {');
  s.push('  const t = c && c.componentType ? String(c.componentType) : \'\';');
  s.push('  if (DATE_TYPES.indexOf(t) >= 0) return \'fa-solid fa-calendar-days\';');
  s.push('  if (SELECT_TYPES.indexOf(t) >= 0) return \'fa-solid fa-tag\';');
  s.push('  if (t === \'switch\') return \'fa-solid fa-toggle-on\';');
  s.push('  return \'fa-solid fa-circle-info\';');
  s.push('}');
  s.push('function hasMediaVal(val) {');
  s.push('  if (val == null) return false;');
  s.push('  const s = String(val).trim();');
  s.push('  if (s === \'\' || s === \'[]\' || s === \'{}\' || s === \'null\' || s === \'undefined\') return false;');
  s.push('  return true;');
  s.push('}');
  s.push('function looksUrl(u) {');
  s.push('  return /^(https?:)?\\/\\//.test(u) || /^data:/.test(u) || /^\\/profile\\//.test(u) || /^\\/common\\//.test(u) || /^\\/lowCode\\//.test(u);');
  s.push('}');
  s.push('function parseItems(val) {');
  s.push('  if (val == null || val === \'\') return [];');
  s.push('  const s = String(val).trim();');
  s.push('  if (s.startsWith(\'[\')) {');
  s.push('    try {');
  s.push('      const arr = JSON.parse(s);');
  s.push('      if (Array.isArray(arr)) return arr;');
  s.push('      return [];');
  s.push('    } catch (e) { return []; }');
  s.push('  }');
  s.push('  if (s.startsWith(\'{\')) {');
  s.push('    try { return [JSON.parse(s)]; } catch (e) { return []; }');
  s.push('  }');
  s.push('  return [];');
  s.push('}');
  s.push('function toMediaUrl(id) {');
  s.push('  return \'/lowCode/file/preview?id=\' + id + \'&appId=\' + appId;');
  s.push('}');
  s.push('function urlsOf(val) {');
  s.push('  if (val == null) return [];');
  s.push('  const s = String(val).trim();');
  s.push('  if (looksUrl(s)) return [s];');
  s.push('  // 纯文件 ID（业务表存 sys_file 雪花 ID）：映射为流接口地址');
  s.push('  if (/^\\d+$/.test(s)) return [toMediaUrl(s)];');
  s.push('  // 平台上传组件多值格式：逗号分隔的 ID/URL 串（多图）');
  s.push('  if (s.indexOf(\',\') > -1) return s.split(\',\').map(t => t.trim()).filter(Boolean).map(t => (looksUrl(t) ? t : (/^\\d+$/.test(t) ? toMediaUrl(t) : \'\'))).filter(Boolean);');
  s.push('  const arr = parseItems(val);');
  s.push('  return arr.map(it => {');
  s.push('    if (it == null) return \'\';');
  s.push('    if (typeof it === \'string\') {');
  s.push('      const t = it.trim();');
  s.push('      return looksUrl(t) ? t : (/^\\d+$/.test(t) ? toMediaUrl(t) : \'\');');
  s.push('    }');
  s.push('    if (typeof it === \'number\') return toMediaUrl(String(it));');
  s.push('    return it.url || it.src || it.fileUrl || \'\';');
  s.push('  }).filter(Boolean);');
  s.push('}');
  s.push('function mediaUrlOf(val) {');
  s.push('  const arr = urlsOf(val);');
  s.push('  return arr.length > 0 ? arr[0] : \'\';');
  s.push('}');
  s.push('function filesOf(detail, col) {');
  s.push('  if (detail == null) return [];');
  s.push('  const val = detail[col];');
  s.push('  // 附件 ID/文件名/大小由 loadAttachNames 异步回填（|| 分隔、与业务存储同序）');
  s.push('  const idsArr = (detail[col + \'Ids\'] ? String(detail[col + \'Ids\']).split(\'||\') : []).map(s => s.trim()).filter(Boolean);');
  s.push('  const names = (detail[col + \'Names\'] ? String(detail[col + \'Names\']).split(\'||\') : []).map(n => n.trim()).filter(Boolean);');
  s.push('  const sizesArr = (detail[col + \'Sizes\'] != null && detail[col + \'Sizes\'] !== \'\' ? String(detail[col + \'Sizes\']).split(\'||\') : []);');
  s.push('  const sizeOf = (i) => {');
  s.push('    const t = sizesArr[i];');
  s.push('    return t != null && t !== \'\' && !isNaN(Number(t)) ? Number(t) : null;');
  s.push('  };');
  s.push('  const fallback = (i) => ({ id: idsArr[i] || \'\', name: names[i] || (\'附件\' + (i + 1)), size: sizeOf(i) });');
  s.push('  const arr = parseItems(val);');
  s.push('  if (arr.length === 0) {');
  s.push('    const s = String(val == null ? \'\' : val).trim();');
  s.push('    if (!s) return [];');
  s.push('    if (looksUrl(s)) {');
  s.push('      return [{ name: decodeURIComponent(s.split(\'/\').pop() || s), url: s }];');
  s.push('    }');
  s.push('    // 纯文件 ID 或逗号分隔多 ID（平台上传组件保存格式）：与联表文件名配对展示（避免页面直接暴露 ID）');
  s.push('    if (/^\\d+(\\s*,\\s*\\d+)*$/.test(s)) {');
  s.push('      const parts = s.split(\',\').map(t => t.trim()).filter(Boolean);');
  s.push('      return parts.map((id, i) => ({ id: id, name: names[i] || \'附件\' + (i + 1), size: sizeOf(i) }));');
  s.push('    }');
  s.push('    return [{ name: s }];');
  s.push('  }');
  s.push('  return arr.map((it, i) => {');
  s.push('    if (it == null) return fallback(i);');
  s.push('    if (typeof it === \'string\') {');
  s.push('      const t = it.trim();');
  s.push('      if (/^\\d+$/.test(t)) return { id: t, name: fallback(i).name, size: sizeOf(i) };');
  s.push('      const u = looksUrl(t) ? t : \'\';');
  s.push('      return { name: u ? decodeURIComponent(u.split(\'/\').pop() || u) : t, url: u, size: sizeOf(i) };');
  s.push('    }');
  s.push('    if (typeof it === \'number\') return { id: String(it), name: fallback(i).name, size: sizeOf(i) };');
  s.push('    const u = it.url || it.src || it.fileUrl || \'\';');
  s.push('    const fid = it.id != null ? String(it.id) : \'\';');
  s.push('    return { name: it.name || it.fileName || (u ? decodeURIComponent(u.split(\'/\').pop() || u) : fallback(i).name), url: u, ...(fid ? { id: fid } : {}), size: sizeOf(i) };');
  s.push('  });');
  s.push('}');
  s.push('/* ---------- 附件预览 / 下载 ---------- */');
  s.push('const MIME_MAP = {');
  s.push('  png: \'image/png\', jpg: \'image/jpeg\', jpeg: \'image/jpeg\', gif: \'image/gif\', bmp: \'image/bmp\', webp: \'image/webp\', svg: \'image/svg+xml\', ico: \'image/x-icon\',');
  s.push('  mp3: \'audio/mpeg\', wav: \'audio/wav\', ogg: \'audio/ogg\', m4a: \'audio/mp4\', aac: \'audio/aac\', flac: \'audio/flac\',');
  s.push('  mp4: \'video/mp4\', webm: \'video/webm\', mov: \'video/quicktime\', m4v: \'video/mp4\', avi: \'video/x-msvideo\', mkv: \'video/x-matroska\',');
  s.push('  pdf: \'application/pdf\', txt: \'text/plain\', md: \'text/markdown\', log: \'text/plain\', json: \'application/json\', xml: \'application/xml\', csv: \'text/csv\', html: \'text/html\', htm: \'text/html\',');
  s.push('  doc: \'application/msword\', docx: \'application/vnd.openxmlformats-officedocument.wordprocessingml.document\',');
  s.push('  xls: \'application/vnd.ms-excel\', xlsx: \'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\',');
  s.push('  ppt: \'application/vnd.ms-powerpoint\', pptx: \'application/vnd.openxmlformats-officedocument.presentationml.presentation\',');
  s.push('  zip: \'application/zip\', rar: \'application/x-rar-compressed\', \'7z\': \'application/x-7z-compressed\', gz: \'application/gzip\'');
  s.push('};');
  s.push('function mimeOf(ext) {');
  s.push('  return MIME_MAP[String(ext || \'\').toLowerCase()] || \'application/octet-stream\';');
  s.push('}');
  s.push('// 支持在线预览的扩展名 → 渲染方式（不在表内仅可下载）');
  s.push('const PREVIEW_KINDS = {');
  s.push('  image: [\'png\', \'jpg\', \'jpeg\', \'gif\', \'bmp\', \'webp\', \'svg\', \'ico\'],');
  s.push('  video: [\'mp4\', \'webm\', \'mov\', \'m4v\', \'avi\', \'mkv\'],');
  s.push('  audio: [\'mp3\', \'wav\', \'ogg\', \'m4a\', \'aac\', \'flac\'],');
  s.push('  iframe: [\'pdf\', \'txt\', \'md\', \'log\', \'json\', \'xml\', \'csv\', \'html\', \'htm\']');
  s.push('};');
  s.push('function fileKindOf(name) {');
  s.push('  const ext = String((name || \'\').split(\'.\').pop() || \'\').toLowerCase();');
  s.push('  const kinds = Object.keys(PREVIEW_KINDS);');
  s.push('  for (let i = 0; i < kinds.length; i++) {');
  s.push('    if (PREVIEW_KINDS[kinds[i]].indexOf(ext) >= 0) return kinds[i];');
  s.push('  }');
  s.push('  return \'\';');
  s.push('}');
  s.push('function fileIconOf(name) {');
  s.push('  const ext = String((name || \'\').split(\'.\').pop() || \'\').toLowerCase();');
  s.push('  if (ext === \'pdf\') return \'fa-solid fa-file-pdf\';');
  s.push('  if ([\'doc\', \'docx\'].indexOf(ext) >= 0) return \'fa-solid fa-file-word\';');
  s.push('  if ([\'xls\', \'xlsx\', \'csv\'].indexOf(ext) >= 0) return \'fa-solid fa-file-excel\';');
  s.push('  if ([\'ppt\', \'pptx\'].indexOf(ext) >= 0) return \'fa-solid fa-file-powerpoint\';');
  s.push('  if ([\'png\', \'jpg\', \'jpeg\', \'gif\', \'bmp\', \'webp\', \'svg\', \'ico\'].indexOf(ext) >= 0) return \'fa-solid fa-file-image\';');
  s.push('  if ([\'mp4\', \'webm\', \'mov\', \'m4v\', \'avi\', \'mkv\'].indexOf(ext) >= 0) return \'fa-solid fa-file-video\';');
  s.push('  if ([\'mp3\', \'wav\', \'ogg\', \'m4a\', \'aac\', \'flac\'].indexOf(ext) >= 0) return \'fa-solid fa-file-audio\';');
  s.push('  if ([\'zip\', \'rar\', \'7z\', \'gz\'].indexOf(ext) >= 0) return \'fa-solid fa-file-zipper\';');
  s.push('  return \'fa-solid fa-file\';');
  s.push('}');
  s.push('const previewVisible = ref(false);');
  s.push('const previewState = ref({ name: \'\', url: \'\', kind: \'\' });');
  s.push('const previewFile = async (fl) => {');
  s.push('  if (!fl || !fl.id) return;');
  s.push('  const kind = fileKindOf(fl.name);');
  s.push('  if (!kind) {');
  s.push('    ElMessage.info(\'该文件类型暂不支持在线预览，请使用下载\');');
  s.push('    return;');
  s.push('  }');
  s.push('  try {');
  s.push('    // 游客下载接口被权限拦截，改用匿名 preview 流 + Blob 前端组装');
  s.push('    const resp = await fetch(toMediaUrl(fl.id));');
  s.push('    if (!resp.ok) {');
  s.push('      ElMessage.error(\'文件读取失败，请稍后重试\');');
  s.push('      return;');
  s.push('    }');
  s.push('    const buf = await resp.arrayBuffer();');
  s.push('    if (previewState.value.url) URL.revokeObjectURL(previewState.value.url);');
  s.push('    const blob = new Blob([buf], { type: mimeOf(String(fl.name).split(\'.\').pop()) });');
  s.push('    previewState.value = { name: fl.name || \'\', url: URL.createObjectURL(blob), kind: kind };');
  s.push('    previewVisible.value = true;');
  s.push('  } catch (e) {');
  s.push('    console.error(\'预览加载失败:\', e);');
  s.push('    ElMessage.error(\'预览加载失败，请稍后重试\');');
  s.push('  }');
  s.push('};');
  s.push('const closePreview = () => {');
  s.push('  previewVisible.value = false;');
  s.push('  if (previewState.value.url) {');
  s.push('    URL.revokeObjectURL(previewState.value.url);');
  s.push('    previewState.value.url = \'\';');
  s.push('  }');
  s.push('};');
  s.push('const downloadFile = async (fl) => {');
  s.push('  if (!fl || !fl.id) return;');
  s.push('  const name = fl.name || (\'附件_\' + fl.id);');
  s.push('  try {');
  s.push('    // 匿名 preview 流转 Blob 触发浏览器下载（download 接口对游客 403）');
  s.push('    const resp = await fetch(toMediaUrl(fl.id));');
  s.push('    if (!resp.ok) {');
  s.push('      ElMessage.error(\'文件获取失败，请稍后重试\');');
  s.push('      return;');
  s.push('    }');
  s.push('    const blob = new Blob([await resp.arrayBuffer()], { type: mimeOf(String(name).split(\'.\').pop()) });');
  s.push('    const objUrl = URL.createObjectURL(blob);');
  s.push('    const a = document.createElement(\'a\');');
  s.push('    a.href = objUrl;');
  s.push('    a.download = name;');
  s.push('    document.body.appendChild(a);');
  s.push('    a.click();');
  s.push('    document.body.removeChild(a);');
  s.push('    setTimeout(() => URL.revokeObjectURL(objUrl), 2000);');
  s.push('  } catch (e) {');
  s.push('    console.error(\'下载失败:\', e);');
  s.push('    ElMessage.error(\'下载失败，请稍后重试\');');
  s.push('  }');
  s.push('};');
  s.push('function subSummaryOf(row, field, isHtml) {');
  s.push('  const raw = row == null ? \'\' : (row[field] || \'\');');
  s.push('  if (!raw) return \'\';');
  s.push('  let text = raw;');
  s.push('  if (isHtml) {');
  s.push('    text = String(raw).replace(/<[^>]*>/g, \' \').replace(/&nbsp;/gi, \' \').replace(/&amp;/gi, \'&\').replace(/\\s+/g, \' \').trim();');
  s.push('    if (text.length > 70) return text.slice(0, 70).replace(/[，。；、,.!?！？;:：\\s]+$/, \'\') + \'.\';');
  s.push('  }');
  s.push('  return text;');
  s.push('}');
  s.push('');
  s.push('/* ---------- 数据加载 ---------- */');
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
  s.push('const fetchDetail = async () => {');
  s.push('  const id = route.query.id;');
  s.push('  if (id == null || id === \'\') {');
  s.push('    ElMessage.warning(\'缺少记录 ID\');');
  s.push('    return;');
  s.push('  }');
  s.push('  loading.value = true;');
  s.push('  try {');
  s.push('    const data = await requestService(DETAIL_SERVICE, { id: id });');
  s.push('    const row = Array.isArray(data) ? data[0] : (data && (data.id != null || data.rows) ? data : null);');
  s.push('    detail.value = (Array.isArray(data) ? data[0] : (data && data.rows ? data.rows[0] : (data && data.id != null ? data : null))) || null;');
  s.push('    if (detail.value) {');
  s.push('      document.title = (detail.value[TITLE_FIELD] || MODULE_NAME) + (portalName ? \' - \' + portalName : \'\');');
  s.push('      loadAttachNames();');
  s.push('      TABS.forEach(tb => { loadTab(tb); });');
  s.push('    }');
  s.push('  } catch (e) {');
  s.push('    console.error(\'详情加载失败:\', e);');
  s.push('    ElMessage.error(\'数据加载失败，请稍后重试\');');
  s.push('  } finally {');
  s.push('    loading.value = false;');
  s.push('  }');
  s.push('};');
  s.push('const loadAttachNames = async () => {');
  s.push('  const row = detail.value;');
  s.push('  if (!row) return;');
  s.push('  try {');
  s.push('    for (const col of FILE_COLS) {');
  s.push('      const raw = row[col];');
  s.push('      if (raw == null || raw === \'\') continue;');
  s.push('      // 附件可能是单 ID、逗号串或 JSON 数组串，统一拆出 ID 列表');
  s.push('      const ids = String(raw).replace(/[\\[\\]\"]/g, \'\').split(\',\').map(s => s.trim()).filter(Boolean);');
  s.push('      if (!ids.length) continue;');
  s.push('      const fileData = await requestService(FILES_SERVICE, { ids: ids.join(\',\') });');
  s.push('      const list = Array.isArray(fileData) ? fileData : ((fileData && fileData.rows) || []);');
  s.push('      const byId = {};');
  s.push('      (Array.isArray(list) ? list : []).forEach(f => { if (f && f.id != null) byId[String(f.id)] = { name: f.original_name || \'\', size: f.file_size != null ? f.file_size : \'\' }; });');
  s.push('      // 按业务存储顺序回填文件 ID / 文件名 / 文件大小（filesOf 依赖 detail.<col>Ids / <col>Names / <col>Sizes）');
  s.push('      const pairs = ids.map(id => (byId[id] ? { id: id, name: byId[id].name, size: byId[id].size } : null)).filter(Boolean);');
  s.push('      if (pairs.length && detail.value) {');
  s.push('        detail.value[col + \'Ids\'] = pairs.map(p => p.id).join(\'||\');');
  s.push('        detail.value[col + \'Names\'] = pairs.map(p => p.name).join(\'||\');');
  s.push('        detail.value[col + \'Sizes\'] = pairs.map(p => (p.size == null ? \'\' : String(p.size))).join(\'||\');');
  s.push('      }');
  s.push('    }');
  s.push('  } catch (e) {');
  s.push('    console.error(\'附件名加载失败:\', e);');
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
    s.push('const goListWithCat = (id) => {');
    s.push('  const p = route.path.replace(/\\/visitor-form(\\/|\\?.*)?$/, \'/visitor-list\');');
    s.push('  router.push({ path: p, query: { cat: id } });');
    s.push('};');
  }
  s.push('const loadTab = async (tb) => {');
  s.push('  if (!detail.value) return;');
  s.push('  tabRows[tb.columnName] = [];');
  s.push('  tabLoading[tb.columnName] = true;');
  s.push('  try {');
  s.push('    const ids = detail.value[tb.columnName];');
  s.push('    if (ids == null || ids === \'\') return;');
  s.push('    const data = await requestService(tb.service, { ids: String(ids) });');
  s.push('    const list = Array.isArray(data) ? data : ((data && data.rows) || []);');
  s.push('    tabRows[tb.columnName] = Array.isArray(list) ? list : [];');
  s.push('  } catch (e) {');
  s.push('    console.error(\'选项卡加载失败:\', tb.columnName, e);');
  s.push('    tabRows[tb.columnName] = [];');
  s.push('  } finally {');
  s.push('    tabLoading[tb.columnName] = false;');
  s.push('  }');
  s.push('};');
  s.push('const goBack = () => {');
  s.push('  const p = route.path.replace(/\\/visitor-form(\\/|\\?.*)?$/, \'/visitor-list\');');
  s.push('  if (window.history.length > 1) {');
  s.push('    router.back();');
  s.push('  } else {');
  s.push('    router.push({ path: p });');
  s.push('  }');
  s.push('};');
  s.push('onMounted(() => {');
  s.push('  if (!document.title || document.title.indexOf(MODULE_NAME) < 0) document.title = MODULE_NAME + (portalName ? \' - \' + portalName : \'\');');
  if (hasTree) s.push('  fetchTree();');
  s.push('  fetchDetail();');
  s.push('});');
  s.push('</script>');

  // ============ 样式 ============
  const style = VFM_STYLE;

  return [t.join('\n'), s.join('\n'), style].join('\n\n');
}

const VFM_STYLE = `<style>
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
.vfm-rich li[data-list="bullet"] > .ql-ui::before { content: '\\2022'; }
.vfm-rich li[data-list="checked"] > .ql-ui::before { content: '\\2611'; }
.vfm-rich li[data-list="unchecked"] > .ql-ui::before { content: '\\2610'; }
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
</style>`;
