/**
 * 游客端页面生成器 - 移动端表单页/详情页（van 风格：返回行 + 标题卡片 + 内容/选项卡卡片 + 附件预览下载）
 *
 * 移动端游客端表单页规格（信息结构对齐电脑端游客端表单页，交互适配手机触屏）：
 * 上区=标题、第二个文本字段（副标题）、列表显示字段（meta 行）；下区=多行文本、其余简易字段、
 * 视频/音频/图片轮播/正文详情/附件资料（值非空才显示）；选项卡：相关字段设置"选项卡显示"（tab_display='1'）
 * 时生成锚点导航（sticky 吸顶 + 点击平滑定位到对应区块 + 滚动高亮 scrollspy；有选项卡且有正文时正文收进"内容查看"区块）。
 * 输出仅内容区（头部/底部由手机端门户壳 mobile/portal.vue 渲染）。数据经 SysLcDataService 游客通道匿名访问。
 */
import { classifyVisitorFields } from './visitor-common.js';

/** HTML 文本/属性安全 */
const sanitize = (v) => String(v == null ? '' : v).replace(/["'<>&\\]/g, '');
/** JS 字符串安全 */
const escJs = (v) => String(v == null ? '' : v).replace(/\\/g, '\\\\').replace(/'/g, "\\'");

const colMeta = (c) => ({ columnName: c.columnName, label: c.columnComment, componentType: c.componentType });

/**
 * 生成游客端移动端表单页 Vue 源码
 * @param table 模型（{ tableName, moduleName }）
 * @param columns 模型列（驼峰）
 * @param ctx { appId, portalName?, listService?, detailService?, tabs?: [{ columnName, title, service, subTitleField, subSummaryField, subIsHtml, subThumbField, subDateField }] }
 */
export function buildVisitorMobileFormSfc(table, columns, ctx = {}) {
  if (!Array.isArray(columns)) {
    console.error('[buildVisitorMobileFormSfc] columns 不是数组:', columns);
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
  const treeField = f.treeCol ? f.treeCol.columnName : '';
  const treeNameField = f.treeCol ? treeField + 'Name' : '';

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
  // 锚点导航项：内容查看（有正文时）+ 各子模块；key 与 sectionRefs 对应
  const anchorItems = [];
  if (hasContentTab) anchorItems.push({ key: '__content__', title: '内容查看' });
  tabMeta.forEach(tb => anchorItems.push({ key: tb.columnName, title: tb.title }));

  // ============ 模板 ============
  const t = [];
  t.push('<template>');
  if (tabMeta.length > 0) {
    t.push('  <div class="vmlf-page" :style="{ \'--vmlf-anchor-top\': anchorTop + \'px\' }">');
  } else {
    t.push('  <div class="vmlf-page">');
  }
  t.push('    <!-- 返回行（移动端无左树，分类信息在标题卡片 meta 行展示） -->');
  t.push('    <div class="vmlf-back-row">');
  t.push('      <span class="vmlf-back" @click="goBack"><i class="fa-solid fa-arrow-left"></i> 返回列表</span>');
  t.push('      <span v-if="CAT_FIELD && detail" class="vmlf-breadcrumb">');
  t.push('        <i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || \'全部\' }}');
  t.push('      </span>');
  t.push('    </div>');
  t.push('    <div v-if="loading" class="vmlf-tip"><i class="fa-solid fa-spinner fa-spin"></i> 数据加载中...</div>');
  t.push('    <div v-else-if="!detail" class="vmlf-tip">');
  t.push('      <i class="fa-solid fa-circle-exclamation"></i> 未找到相关数据');
  t.push('      <van-button type="primary" size="small" round @click="goBack">返回列表</van-button>');
  t.push('    </div>');
  t.push('    <template v-else>');
  t.push('      <!-- 标题卡片：标题 + 副标题 + meta 信息行（分类/时间/列表显示字段同行横排） -->');
  t.push('      <div class="vmlf-card">');
  t.push(`        <h1 class="vmlf-title">{{ detail['${titleField}'] || '${mnJs}' }}</h1>`);
  if (secondTextField) {
    t.push(`        <p v-if="detail['${secondTextField}']" class="vmlf-subtitle">{{ detail['${secondTextField}'] }}</p>`);
  }
  t.push('        <div class="vmlf-meta-row">');
  t.push('          <span v-if="CAT_FIELD"><i class="fa-solid fa-folder-open"></i> {{ detail[CAT_NAME_FIELD] || detail[CAT_FIELD] || \'-\' }}</span>');
  t.push('          <span><i class="fa-regular fa-clock"></i> {{ fmtDate(detail.create_time) }}</span>');
  if (gridCols.length > 0) {
    t.push('          <span v-for="(c, gi) in GRID_COLS" :key="gi" class="vmlf-meta-item">');
    t.push('            <i :class="infoIconOf(c)"></i> {{ fmtCell(c, detail) }}');
    t.push('          </span>');
  }
  t.push('        </div>');
  t.push('      </div>');

  // 下划线以下的正文分区：先收集到 body，无选项卡时平铺展示；有选项卡时收进"内容查看"页签
  const body = [];
  if (hasSections) {
    // 下划线以下分区
    if (textareaCols.length > 0) {
      body.push('            <!-- 多行文本（不展示字段标签标题行） -->');
      body.push('            <div v-for="(c, si) in TEXTAREA_COLS" :key="\'ta\' + si" class="vmlf-sec">');
      body.push('              <div class="vmlf-text">{{ detail[c.columnName] || \'-\' }}</div>');
      body.push('            </div>');
    }
    if (simpleCols.length > 0) {
      body.push('            <!-- 其余简易字段 -->');
      body.push('            <div class="vmlf-sec">');
      body.push('              <div class="vmlf-info-grid">');
      body.push('                <div v-for="(c, gi) in SIMPLE_COLS" :key="\'s\' + gi" class="vmlf-info-item">');
      body.push('                  <span class="vmlf-info-label">{{ c.label }}</span>');
      body.push('                  <span class="vmlf-info-value">{{ fmtCell(c, detail) }}</span>');
      body.push('                </div>');
      body.push('              </div>');
      body.push('            </div>');
    }
    videoCols.forEach(c => {
      body.push('            <!-- 视频 -->');
      body.push(`            <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vmlf-sec">`);
      body.push(`              <video v-if="mediaUrlOf(detail['${c.columnName}'])" :src="mediaUrlOf(detail['${c.columnName}'])" controls class="vmlf-player"></video>`);
      body.push(`              <div v-else class="vmlf-text">{{ detail['${c.columnName}'] }}</div>`);
      body.push('            </div>');
    });
    audioCols.forEach(c => {
      body.push('            <!-- 音频 -->');
      body.push(`            <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vmlf-sec">`);
      body.push(`              <audio v-if="mediaUrlOf(detail['${c.columnName}'])" :src="mediaUrlOf(detail['${c.columnName}'])" controls class="vmlf-player vmlf-audio"></audio>`);
      body.push(`              <div v-else class="vmlf-text">{{ detail['${c.columnName}'] }}</div>`);
      body.push('            </div>');
    });
    if (imageGroups.length > 0) {
      body.push('            <!-- 图片（van-swipe 轮播，点击全屏预览） -->');
      imageGroups.forEach(c => {
        body.push(`            <div v-if="urlsOf(detail['${c.columnName}']).length > 0" class="vmlf-sec vmlf-swipe-wrap">`);
        body.push('              <van-swipe :autoplay="4000" indicator-color="#ffffff" class="vmlf-swipe">');
        body.push(`                <van-swipe-item v-for="(u, ui) in urlsOf(detail['${c.columnName}'])" :key="ui">`);
        body.push(`                  <img :src="u" class="vmlf-swipe-img" alt="" @click="openImgPreview(urlsOf(detail['${c.columnName}']), ui)" />`);
        body.push('                </van-swipe-item>');
        body.push('              </van-swipe>');
        body.push('            </div>');
      });
    }
    editorCols.forEach(c => {
      body.push('            <!-- 正文详情 -->');
      body.push(`            <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vmlf-sec">`);
      body.push(`              <div class="vmlf-rich" v-html="detail['${c.columnName}']"></div>`);
      body.push('            </div>');
    });
    if (fileCols.length > 0) {
      body.push('            <!-- 附件资料（含文件大小与预览/下载按钮；游客下载接口被权限拦截，走匿名 preview 流） -->');
      fileCols.forEach(c => {
        body.push(`            <div v-if="hasMediaVal(detail['${c.columnName}'])" class="vmlf-sec vmlf-attach-sec">`);
        body.push(`              <h3 class="vmlf-sec-title"><i class="fa-solid fa-paperclip"></i> ${sanitize(fileCols.length > 1 ? c.label : '附件资料')}</h3>`);
        body.push('              <div class="vmlf-file-list">');
        body.push(`                <div v-for="(fl, fi) in filesOf(detail, '${c.columnName}')" :key="fi" class="vmlf-file-item">`);
        body.push('                  <div class="vmlf-file-icon"><i :class="fileIconOf(fl.name)"></i></div>');
        body.push('                  <div class="vmlf-file-info">');
        body.push('                    <span class="vmlf-file-name">{{ fl.name }}</span>');
        body.push('                    <span v-if="fmtSize(fl.size)" class="vmlf-file-size">{{ fmtSize(fl.size) }}</span>');
        body.push('                  </div>');
        body.push('                  <button v-if="fl.id && fileKindOf(fl.name)" type="button" class="vmlf-file-btn" @click.stop="previewFile(fl)">预览</button>');
        body.push('                  <button v-if="fl.id" type="button" class="vmlf-file-btn vmlf-file-download" @click.stop="downloadFile(fl)"><i class="fa-solid fa-download"></i></button>');
        body.push('                  <a v-else-if="fl.url" :href="fl.url" target="_blank" rel="noopener" class="vmlf-file-btn vmlf-file-download"><i class="fa-solid fa-download"></i></a>');
        body.push('                </div>');
        body.push('              </div>');
        body.push('            </div>');
      });
    }
  }

  // 选项卡（子模块列表）：置于标题卡片之后，作锚点导航——sticky 吸顶、点击平滑定位、滚动高亮（scrollspy）；
  // 内容查看区块收纳正文分区，各子模块区块依次平铺展示
  if (tabMeta.length > 0) {
    t.push('      <!-- 选项卡：锚点导航（sticky 吸顶 + 点击定位到锚点 + 滚动高亮） -->');
    t.push('      <div class="vmlf-anchor-wrap">');
    t.push('        <div class="vmlf-anchor-bar" ref="anchorBarRef">');
    t.push('          <span v-for="(it, ai) in ANCHOR_ITEMS" :key="ai" class="vmlf-anchor-item" :class="{ active: activeAnchor === it.key }" @click="scrollToAnchor(it.key)">{{ it.title }}</span>');
    t.push('        </div>');
    t.push('      </div>');
    if (hasContentTab) {
      t.push('      <!-- 锚点区块：内容查看（正文分区） -->');
      t.push('      <section class="vmlf-card vmlf-anchor-sec" :ref="el => setSectionRef(\'__content__\', el)">');
      body.forEach(line => t.push(line));
      t.push('      </section>');
    }
    tabMeta.forEach(tb => {
      t.push(`      <!-- 锚点区块：${tb.title} -->`);
      t.push(`      <section class="vmlf-card vmlf-anchor-sec" :ref="el => setSectionRef('${tb.columnName}', el)">`);
      t.push(`        <h3 class="vmlf-sec-title"><i class="fa-solid fa-list-ul"></i> ${tb.title}</h3>`);
      t.push('        <div class="vmlf-sub-list">');
      t.push(`              <div v-if="tabLoading['${tb.columnName}']" class="vmlf-sub-empty"><i class="fa-solid fa-spinner fa-spin"></i> 加载中...</div>`);
      t.push(`              <div v-else-if="tabRows['${tb.columnName}'].length === 0" class="vmlf-sub-empty">暂无数据</div>`);
      t.push(`              <div v-for="(sub, subi) in tabRows['${tb.columnName}']" :key="subi" class="vmlf-sub-row">`);
      t.push('                <div class="vmlf-sub-thumb">');
      if (tb.subThumbField) {
        t.push(`                  <img v-if="urlsOf(sub['${tb.subThumbField}'])[0]" :src="urlsOf(sub['${tb.subThumbField}'])[0]" alt="" loading="lazy" />`);
        t.push('                  <div v-else class="vmlf-sub-thumb-date">');
      } else {
        t.push('                  <div class="vmlf-sub-thumb-date">');
      }
      t.push('                    <i class="fa-regular fa-calendar-days"></i>');
      t.push(`                    <span>{{ fmtDate(sub['${tb.subDateField}']) }}</span>`);
      t.push('                  </div>');
      t.push('                </div>');
      t.push('                <div class="vmlf-sub-main">');
      t.push(`                  <div class="vmlf-sub-title">{{ sub['${tb.subTitleField}'] || '-' }}</div>`);
      if (tb.subSummaryField) {
        t.push(`                  <div v-if="subSummaryOf(sub, '${tb.subSummaryField}', ${tb.subIsHtml})" class="vmlf-sub-summary">{{ subSummaryOf(sub, '${tb.subSummaryField}', ${tb.subIsHtml}) }}</div>`);
      }
      t.push(`                  <div class="vmlf-sub-date"><i class="fa-regular fa-clock"></i> {{ fmtDate(sub['${tb.subDateField}']) }}</div>`);
      t.push('                </div>');
      t.push('              </div>');
      t.push('        </div>');
      t.push('      </section>');
    });
  } else {
    t.push('      <!-- 正文分区 -->');
    t.push('      <div class="vmlf-card">');
    body.forEach(line => t.push(line));
    t.push('      </div>');
  }

  t.push('    </template>');
  t.push('    <!-- 图片全屏预览 -->');
  t.push('    <van-image-preview v-model:show="imgPreviewVisible" :images="imgPreviewList" :start-position="imgPreviewIndex" />');
  t.push('    <!-- 附件在线预览弹层（Blob 预览，避免直接打开媒体流地址乱码） -->');
  t.push('    <van-popup v-model:show="previewVisible" position="bottom" round :style="{ height: \'88%\' }" @closed="closePreview">');
  t.push('      <div class="vmlf-preview">');
  t.push('        <div class="vmlf-preview-head">');
  t.push('          <span class="vmlf-preview-name">{{ previewState.name || \'文件预览\' }}</span>');
  t.push('          <span class="vmlf-preview-close" @click="previewVisible = false"><i class="fa-solid fa-xmark"></i></span>');
  t.push('        </div>');
  t.push('        <div class="vmlf-preview-body">');
  t.push('          <img v-if="previewState.kind === \'image\'" :src="previewState.url" class="vmlf-preview-media" alt="" />');
  t.push('          <video v-else-if="previewState.kind === \'video\'" :src="previewState.url" controls class="vmlf-preview-media"></video>');
  t.push('          <audio v-else-if="previewState.kind === \'audio\'" :src="previewState.url" controls class="vmlf-preview-audio"></audio>');
  t.push('          <iframe v-else-if="previewState.kind === \'iframe\'" :src="previewState.url" class="vmlf-preview-frame" title="文件预览"></iframe>');
  t.push('        </div>');
  t.push('      </div>');
  t.push('    </van-popup>');
  t.push('  </div>');
  t.push('</template>');

  // ============ 脚本 ============
  const s = [];
  s.push('<script setup>');
  if (tabMeta.length > 0) {
    s.push("import { ref, reactive, onMounted, onBeforeUnmount, watch, nextTick } from 'vue';");
  } else {
    s.push("import { ref, reactive, onMounted } from 'vue';");
  }
  s.push("import { useRoute, useRouter } from 'vue-router';");
  s.push("import { showToast } from 'vant';");
  s.push('');
  s.push('const route = useRoute();');
  s.push('const router = useRouter();');
  s.push('');
  s.push(`const appId = '${appId}';`);
  s.push('const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path);');
  s.push(`const portalName = '${escJs(portalName)}';`);
  s.push(`const MODULE_NAME = '${mnJs}';`);
  s.push(`const LIST_SERVICE = '${ctx.listService || `visitor_${tableName}_list`}';`);
  s.push(`const DETAIL_SERVICE = '${detailService}';`);
  s.push(`const FILES_SERVICE = '${String(detailService).replace(/_detail$/, '_files')}';`);
  s.push('// 需要展示文件名/大小的附件列（值非空时异步联查 sys_file 回填 <col>Names / <col>Sizes）');
  s.push(`const FILE_COLS = ${JSON.stringify(fileCols.map(c => c.columnName))};`);
  s.push(`const TITLE_FIELD = '${titleField}';`);
  s.push(`const SECOND_TEXT_FIELD = '${secondTextField}';`);
  s.push(`const CAT_FIELD = '${treeField}';`);
  s.push(`const CAT_NAME_FIELD = '${treeNameField}';`);
  s.push(`const GRID_COLS = ${JSON.stringify(gridCols)};`);
  s.push(`const TEXTAREA_COLS = ${JSON.stringify(textareaCols)};`);
  s.push(`const SIMPLE_COLS = ${JSON.stringify(simpleCols)};`);
  s.push(`const TABS = ${JSON.stringify(tabMeta)};`);
  if (tabMeta.length > 0) {
    s.push(`const ANCHOR_ITEMS = ${JSON.stringify(anchorItems)};`);
  }
  s.push('');
  s.push('const detail = ref(null);');
  s.push('const loading = ref(false);');
  if (tabMeta.length > 0) {
    s.push('// 锚点导航（sticky 吸顶 + scrollspy 滚动高亮）：anchorTop 为门户头部实测高度（回退 52px）');
    s.push("const activeAnchor = ref(ANCHOR_ITEMS.length ? ANCHOR_ITEMS[0].key : '');");
    s.push('const anchorTop = ref(52);');
    s.push('const anchorBarRef = ref(null);');
    s.push('const sectionRefs = {};');
    s.push("const setSectionRef = (key, el) => { if (el) sectionRefs[key] = el; };");
    s.push('let spyLockUntil = 0;');
    s.push('let spyRaf = 0;');
  }
  s.push('const tabRows = reactive({});');
  s.push('const tabLoading = reactive({});');
  s.push('const imgPreviewVisible = ref(false);');
  s.push('const imgPreviewList = ref([]);');
  s.push('const imgPreviewIndex = ref(0);');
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
  s.push('    if (showToast) showToast(\'该文件类型暂不支持在线预览，请使用下载\');');
  s.push('    return;');
  s.push('  }');
  s.push('  try {');
  s.push('    // 游客下载接口被权限拦截，改用匿名 preview 流 + Blob 前端组装');
  s.push('    const resp = await fetch(toMediaUrl(fl.id));');
  s.push('    if (!resp.ok) {');
  s.push('      if (showToast) showToast(\'文件读取失败，请稍后重试\');');
  s.push('      return;');
  s.push('    }');
  s.push('    const buf = await resp.arrayBuffer();');
  s.push('    if (previewState.value.url) URL.revokeObjectURL(previewState.value.url);');
  s.push('    const blob = new Blob([buf], { type: mimeOf(String(fl.name).split(\'.\').pop()) });');
  s.push('    previewState.value = { name: fl.name || \'\', url: URL.createObjectURL(blob), kind: kind };');
  s.push('    previewVisible.value = true;');
  s.push('  } catch (e) {');
  s.push('    console.error(\'预览加载失败:\', e);');
  s.push('    if (showToast) showToast(\'预览加载失败，请稍后重试\');');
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
  s.push('      if (showToast) showToast(\'文件获取失败，请稍后重试\');');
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
  s.push('    if (showToast) showToast(\'下载失败，请稍后重试\');');
  s.push('  }');
  s.push('};');
  s.push('const openImgPreview = (urls, idx) => {');
  s.push('  imgPreviewList.value = Array.isArray(urls) ? urls : [];');
  s.push('  imgPreviewIndex.value = idx || 0;');
  s.push('  imgPreviewVisible.value = true;');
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
  s.push('    if (showToast) showToast(\'缺少记录 ID\');');
  s.push('    return;');
  s.push('  }');
  s.push('  loading.value = true;');
  s.push('  try {');
  s.push('    const data = await requestService(DETAIL_SERVICE, { id: id });');
  s.push('    detail.value = (Array.isArray(data) ? data[0] : (data && data.rows ? data.rows[0] : (data && data.id != null ? data : null))) || null;');
  s.push('    if (detail.value) {');
  s.push('      document.title = (detail.value[TITLE_FIELD] || MODULE_NAME) + (portalName ? \' - \' + portalName : \'\');');
  s.push('      loadAttachNames();');
  s.push('      TABS.forEach(tb => { loadTab(tb); });');
  s.push('    }');
  s.push('  } catch (e) {');
  s.push('    console.error(\'详情加载失败:\', e);');
  s.push('    if (showToast) showToast(\'数据加载失败，请稍后重试\');');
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
  if (tabMeta.length > 0) {
    s.push('/* ---------- 锚点导航：点击定位 + 滚动高亮 ---------- */');
    s.push('const scrollToAnchor = (key) => {');
    s.push('  const el = sectionRefs[key];');
    s.push('  if (!el) return;');
    s.push('  activeAnchor.value = key;');
    s.push('  spyLockUntil = Date.now() + 700; // 平滑滚动期间锁定 scrollspy，避免高亮抖动');
    s.push("  try { el.scrollIntoView({ behavior: 'smooth', block: 'start' }); } catch (e) { el.scrollIntoView(); }");
    s.push('};');
    s.push('const ensureActiveVisible = () => {');
    s.push('  const bar = anchorBarRef.value;');
    s.push('  if (!bar) return;');
    s.push("  const el = bar.querySelector('.vmlf-anchor-item.active');");
    s.push('  if (!el) return;');
    s.push('  const target = el.offsetLeft - (bar.clientWidth - el.offsetWidth) / 2;');
    s.push("  bar.scrollTo({ left: target > 0 ? target : 0, behavior: 'smooth' });");
    s.push('};');
    s.push('const updateSpy = () => {');
    s.push('  if (Date.now() < spyLockUntil) return;');
    s.push('  const line = anchorTop.value + 58; // 吸顶线下方 58px 内视为当前区块（导航条高约 46px + 余量）');
    s.push("  let current = ANCHOR_ITEMS.length ? ANCHOR_ITEMS[0].key : '';");
    s.push('  ANCHOR_ITEMS.forEach(it => {');
    s.push('    const el = sectionRefs[it.key];');
    s.push('    if (el && el.getBoundingClientRect().top <= line) current = it.key;');
    s.push('  });');
    s.push('  // 滚到底部时激活最后一项（末区块高度不足时也能命中）');
    s.push('  const last = ANCHOR_ITEMS[ANCHOR_ITEMS.length - 1];');
    s.push('  const lastEl = last ? sectionRefs[last.key] : null;');
    s.push('  if (lastEl && lastEl.getBoundingClientRect().bottom <= window.innerHeight + 8) current = last.key;');
    s.push('  activeAnchor.value = current;');
    s.push('};');
    s.push('const onSpyScroll = () => {');
    s.push('  if (spyRaf) return;');
    s.push('  spyRaf = requestAnimationFrame(() => { spyRaf = 0; updateSpy(); });');
    s.push('};');
    s.push('const measureAnchorTop = () => {');
    s.push('  // 门户壳头部（配置化 .m-header / 默认品牌条 .m-default-header）实测高度作为吸顶偏移');
    s.push("  const hdr = document.querySelector('.m-header') || document.querySelector('.m-default-header');");
    s.push('  const h = hdr ? hdr.offsetHeight : 0;');
    s.push('  if (h > 0) anchorTop.value = h;');
    s.push('};');
    s.push('watch(activeAnchor, () => { nextTick(ensureActiveVisible); });');
  }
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
  s.push('  fetchDetail();');
  if (tabMeta.length > 0) {
    s.push('  // 锚点导航：按门户头部实测高度计算吸顶偏移；滚动监听走捕获阶段，兼容内嵌滚动容器');
    s.push('  measureAnchorTop();');
    s.push("  window.addEventListener('scroll', onSpyScroll, true);");
    s.push('  setTimeout(updateSpy, 300);');
  }
  s.push('});');
  if (tabMeta.length > 0) {
    s.push('onBeforeUnmount(() => {');
    s.push("  window.removeEventListener('scroll', onSpyScroll, true);");
    s.push('});');
  }
  s.push('</script>');

  // ============ 样式 ============
  const style = VMF_STYLE;

  return [t.join('\n'), s.join('\n'), style].join('\n\n');
}

const VMF_STYLE = `<style scoped>
/* ===== 游客端移动端表单页/详情页（vmlf- 前缀，防与门户壳样式冲突） ===== */
.vmlf-page {
  min-height: 100%;
  background: #f0f5fa;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
  padding-bottom: 16px;
  /* 锚点吸顶偏移默认值（有锚点时运行时按门户头部实测高度覆盖） */
  --vmlf-anchor-top: 52px;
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
/* 锚点导航条：sticky 吸顶（top 由门户头部实测高度 --vmlf-anchor-top 控制） */
.vmlf-anchor-wrap {
  position: sticky;
  top: var(--vmlf-anchor-top, 52px);
  z-index: 900;
  margin-top: 10px;
  background: rgba(255, 255, 255, 0.97);
  backdrop-filter: blur(6px);
  border-bottom: 1px solid #eef2f7;
  box-shadow: 0 2px 8px rgba(10, 30, 60, 0.05);
}
.vmlf-anchor-bar {
  display: flex;
  overflow-x: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;
}
.vmlf-anchor-bar::-webkit-scrollbar {
  display: none;
}
.vmlf-anchor-item {
  position: relative;
  flex-shrink: 0;
  padding: 12px 14px 14px;
  font-size: 14px;
  color: #6a7a8a;
  cursor: pointer;
  white-space: nowrap;
  transition: color 0.2s;
}
.vmlf-anchor-item:active {
  opacity: 0.75;
}
.vmlf-anchor-item.active {
  color: #2d5fa8;
  font-weight: 600;
}
.vmlf-anchor-item::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 6px;
  width: 22px;
  height: 3px;
  border-radius: 2px;
  background: #2d5fa8;
  transform: translateX(-50%) scaleX(0);
  transition: transform 0.2s;
}
.vmlf-anchor-item.active::after {
  transform: translateX(-50%) scaleX(1);
}
/* 锚点区块：滚动定位偏移（scrollIntoView 配合 scroll-margin 让区块停在导航条下方） */
.vmlf-anchor-sec {
  scroll-margin-top: calc(var(--vmlf-anchor-top, 52px) + 56px);
}
/* 子模块列表 */
.vmlf-sub-list {
  padding: 4px 0 0;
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
</style>`;
