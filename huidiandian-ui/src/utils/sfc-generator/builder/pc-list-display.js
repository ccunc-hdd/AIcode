/**
 * 多模式列表页 SFC 生成器
 * 支持：图文、题文、画廊、卡片、折叠面板、时间轴、日历、甘特图
 * 所有模式共用统一的文字渲染规则。
 */
import { REMOTE_DATA_COMPONENTS, isTextOptionType, buildTextOptionsAssign, findLeftTreeColumn } from '../config';
import { buildTreeNodeCardsHtml, buildTreeNodeCardsScript, buildTreeNodeCardsStyle } from './tree-cards.js';

// ============== 常量 ==============

const TEXT_COMPONENTS = ['textarea', 'editor'];
const IMAGE_COMPONENTS = ['image-upload'];
const VIDEO_COMPONENTS = ['video'];
// 卡片/折叠面板：需显式配置图片/视频字段，未配置则不生成图片展示
const EXPLICIT_IMAGE_MODES = ['card', 'collapse'];
const DATE_COMPONENTS = ['date-picker'];
const OPTION_COMPONENTS = ['select', 'radio', 'checkbox', 'checkbox-group', 'cascader', 'tree-select'];
const FULL_ROW_COMPONENTS = ['textarea', 'upload', 'image-upload', 'editor', 'code-editor', 'transfer', 'map'];
const UPLOAD_COMPONENTS = ['upload', 'image-upload'];

// ============== 文字渲染规则生成 ==============

/** 生成标题表达式：取列表第一列 */
function genTitleExpr(listCols) {
  if (!Array.isArray(listCols) || !listCols.length) return "''";
  return `row['${listCols[0].columnName}'] || ''`;
}

/** 生成内容文本表达式：优先大文本字段，截取120字符；否则拼接其他字段 */
function genContentExpr(columns, listCols) {
  if (!Array.isArray(columns)) columns = [];
  if (!Array.isArray(listCols)) listCols = [];
  const bigTextFields = columns.filter(c => TEXT_COMPONENTS.includes(c.componentType));
  const titleCol = listCols[0];
  const otherFields = columns.filter(c =>
    c !== titleCol && c.columnCategory === 'business'
  );
  // 生成单字段表达式：上传组件使用 getFileDisplay 提取文件名，普通字段直接拼接
  const fieldExpr = (f) => {
    const label = (f.columnComment || f.columnName).replace(/'/g, "\\'");
    if (UPLOAD_COMPONENTS.includes(f.componentType)) {
      return `if (row['${f.columnName}'] != null && row['${f.columnName}'] !== '') parts.push('${label}: ' + getFileDisplay(row['${f.columnName}']));`;
    }
    return `if (row['${f.columnName}'] != null && row['${f.columnName}'] !== '') parts.push('${label}: ' + row['${f.columnName}']);`;
  };
  // 优先大文本截取
  if (bigTextFields.length > 0) {
    const bigTextCol = bigTextFields[0];
    const otherFallback = otherFields
      .filter(f => f.columnName !== bigTextCol.columnName && f.columnCategory === 'business')
      .slice(0, 5);
    if (otherFallback.length > 0) {
      const cats = otherFallback.map(f => fieldExpr(f)).join('\n      ');
      return `  const bigVal = row['${bigTextCol.columnName}'];\n  if (bigVal) return String(bigVal).substring(0, 120);\n  const parts = [];\n      ${cats}\n  return parts.join('; ') || '暂无描述';`;
    }
    return `  const val = row['${bigTextCol.columnName}'];\n  return val ? String(val).substring(0, 120) : '暂无描述';`;
  }
  // 无大文本：拼接其他字段
  const cats = otherFields.slice(0, 5).map(f => fieldExpr(f)).join('\n      ');
  return `  const parts = [];\n      ${cats}\n  return parts.join('; ') || '暂无描述';`;
}

/** 生成图片提取表达式（preferredColumnName：管理端配置的图片/视频字段，优先使用；requireExplicit 为 true 时未配置则不生成图片逻辑） */
function genImageUtils(columns, preferredColumnName, requireExplicit) {
  if (!Array.isArray(columns)) return null;
  const imageCols = columns.filter(c => IMAGE_COMPONENTS.includes(c.componentType));
  const videoCols = columns.filter(c => VIDEO_COMPONENTS.includes(c.componentType));
  // 显式配置可指向视频字段（卡片/折叠面板）；未配置时仅自动挑选图片字段
  const preferred = preferredColumnName && [...imageCols, ...videoCols].find(c => c.columnName === preferredColumnName);
  // 卡片/折叠面板未配置时不生成图片逻辑（纯文字展示）
  if (requireExplicit && !preferred) return null;
  const imgCol = preferred || imageCols[0];
  if (!imgCol) return null;
  return {
    columnName: imgCol.columnName,
    isVideo: imgCol.componentType === 'video',
    parseFn: `function getImages(row) {
  const val = row?.['${imgCol.columnName}'];
  if (!val) return [];
  // 提取媒体URL：纯文件ID直接拼标准预览地址；对象优先用 id/value 拼接，兜底用 url/src 字段
  function getUrl(v) {
    if (typeof v === 'string') {
      const s = v.trim();
      if (/^\\d+$/.test(s)) return '/lowCode/file/preview?id=' + s;
      return s;
    }
    if (typeof v === 'number') return '/lowCode/file/preview?id=' + v;
    if (typeof v === 'object') {
      // 优先利用文件ID拼接标准预览URL（后端返回的url可能不可用）
      const fileId = v.id || v.value;
      if (fileId) return '/lowCode/file/preview?id=' + fileId;
      // 兜底使用返回的url或src字段
      return v.url || v.src || '';
    }
    return '';
  }
  if (Array.isArray(val)) {
    return val.map(getUrl).filter(Boolean);
  }
  // 如果值是字符串，尝试解析 JSON
  if (typeof val === 'string') {
    try {
      const parsed = JSON.parse(val);
      if (Array.isArray(parsed)) return parsed.map(getUrl).filter(Boolean);
      if (typeof parsed === 'object') {
        const url = getUrl(parsed);
        return url ? [url] : [];
      }
      return [val];
    } catch {
      return val.split(',').map(s => s.trim()).filter(Boolean).map(getUrl);
    }
  }
  return [];
}`
  };
}

/** 生成日期提取表达式（preferredColumnName：管理端配置的时间字段，优先使用；preferredEndColumnName：日历/甘特图结束时间字段，可空） */
function genDateUtils(columns, preferredColumnName, preferredEndColumnName) {
  if (!Array.isArray(columns)) return null;
  const dateCols = columns.filter(c => DATE_COMPONENTS.includes(c.componentType));
  if (!dateCols.length) return null;
  const dateCol = (preferredColumnName && dateCols.find(c => c.columnName === preferredColumnName)) || dateCols[0];
  const endCol = (preferredEndColumnName && preferredEndColumnName !== dateCol.columnName
    && dateCols.find(c => c.columnName === preferredEndColumnName)) || null;
  return {
    columnName: dateCol.columnName,
    endColumnName: endCol ? endCol.columnName : null,
    parseFn: `function getDate(row) {
  return row?.['${dateCol.columnName}'] || '';
}`
  };
}

// ============== 通用缩略图渲染 ==============

/** 生成缩略图 HTML（含懒加载 + 无图占位） */
function genThumbHtml(size = 80) {
  return `<div class="display-thumb" style="width:${size}px;height:${size}px;flex-shrink:0;border-radius:4px;overflow:hidden;">
  <el-image v-if="getImages(row).length" :src="getImages(row)[0]" fit="cover" style="width:100%;height:100%;" lazy>
    <template #error><div class="img-placeholder">暂无图片</div></template>
  </el-image>
  <div v-else class="img-placeholder" style="width:100%;height:100%;display:flex;align-items:center;justify-content:center;background:#f5f7fa;color:#c0c4cc;font-size:12px;">暂无图片</div>
</div>`;
}

/** 生成两行标准文字 HTML（withSelect 为 true 时标题行左侧带选择复选框，选中联动工具栏） */
function genTwoLineTextHtml(withSelect) {
  const titleLine = withSelect
    ? `  <div style="display:flex;align-items:center;gap:6px;">
    <el-checkbox class="gallery-select" :model-value="isRowSelected(row)" @change="(val) => toggleRowSelect(row, val)" @click.stop style="flex-shrink:0;margin-right:0;height:auto;" />
    <div class="display-title" style="flex:1;min-width:0;font-size:15px;font-weight:600;color:#303133;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">{{ getTitle(row) }}</div>
  </div>`
    : `  <div class="display-title" style="font-size:15px;font-weight:600;color:#303133;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">{{ getTitle(row) }}</div>`;
  return `<div class="display-text" style="flex:1;min-width:0;overflow:hidden;">
${titleLine}
  <div class="display-content" style="font-size:13px;color:#909399;margin-top:4px;overflow:hidden;text-overflow:ellipsis;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;">{{ getContent(row) }}</div>
</div>`;
}

// ============== 各模式模板生成 ==============

function genImageTextTemplate(table, listCols, isFlow, treeCol) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const opsColumnHtml = isFlow ? genFlowOpsHtml() : genNormalOpsHtml();
  const flowColHtml = isFlow ? genFlowColumnHtml() : '';
  const galleryHtml = genGalleryDialogHtml();
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
            <el-button v-if="overflowQuery" link type="primary" @click="searchExpanded = !searchExpanded">{{ searchExpanded ? '收起' : '展开' }}<el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon></el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list image-text-list">
          <div v-for="row in dataList" :key="row.id" class="image-text-card" @click="handleView(row)">
            <div class="image-text-card-inner">
              <div class="image-text-thumb">
                <el-image v-if="getImages(row).length" :src="getImages(row)[0]" fit="cover" class="image-text-thumb-img" lazy>
                  <template #error>
                    <div class="image-text-thumb-ph" :style="{ background: thumbGradient(row) }">
                      <i :class="thumbIcon(row)" class="image-text-thumb-ph-icon"></i>
                    </div>
                  </template>
                </el-image>
                <div v-else class="image-text-thumb-ph" :style="{ background: thumbGradient(row) }">
                  <i :class="thumbIcon(row)" class="image-text-thumb-ph-icon"></i>
                </div>
              </div>
              <div class="image-text-main">
                <div class="image-text-title-row">
                  <el-checkbox class="gallery-select" :model-value="isRowSelected(row)" @change="(val) => toggleRowSelect(row, val)" @click.stop style="flex-shrink:0;margin-right:0;height:auto;align-self:center;" />
                  <div class="image-text-title" style="flex:1;min-width:0;">{{ getTitle(row) }}</div>
                  <i class="fa-solid fa-angle-right image-text-title-arrow"></i>
                </div>
                <div class="image-text-summary">{{ getContent(row) }}</div>
              </div>
            </div>
            <div class="image-text-divider"></div>
          </div>
          <el-empty v-if="!dataList.length && !loading" description="暂无数据" />
        </div>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
${treeRowEndHtml}
${galleryHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genTextOnlyTemplate(table, listCols, isFlow, treeCol) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const opsColumnHtml = isFlow ? genFlowOpsHtml() : genNormalOpsHtml();
  const flowColHtml = isFlow ? genFlowColumnHtml() : '';
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
            <el-button v-if="overflowQuery" link type="primary" @click="searchExpanded = !searchExpanded">{{ searchExpanded ? '收起' : '展开' }}<el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon></el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list text-only-list">
          <div v-for="row in dataList" :key="row.id" class="display-item text-only-item" @click="handleView(row)" style="display:flex;padding:14px 16px;border-bottom:1px solid #ebeef5;cursor:pointer;">
            <div style="flex:1;min-width:0;">
              ${genTwoLineTextHtml(true)}
            </div>
            <div style="margin-left:auto;padding-left:12px;display:flex;align-items:center;color:#c0c4cc;font-size:18px;">
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>
          <el-empty v-if="!dataList.length && !loading" description="暂无数据" />
        </div>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
${treeRowEndHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genGalleryTemplate(table, listCols, isFlow, treeCol) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();
  const galleryHtml = genGalleryDialogHtml();

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
            <el-button v-if="overflowQuery" link type="primary" @click="searchExpanded = !searchExpanded">{{ searchExpanded ? '收起' : '展开' }}<el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon></el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list gallery-list" style="display:grid;grid-template-columns:repeat(auto-fill,minmax(320px,1fr));gap:16px;">
          <div v-for="row in dataList" :key="row.id" class="gallery-item" style="background:#fff;border-radius:8px;border:1px solid #ebeef5;overflow:hidden;cursor:pointer;" @click="handleView(row)">
            <div class="gallery-cover">
              <template v-if="getImages(row).length">
                <el-image :src="getImages(row)[0]" fit="cover" class="gallery-cover-img" lazy @click.stop="openGallery(row, 0)">
                  <template #error>
                    <div class="gallery-cover-ph" :style="{ background: thumbGradient(row) }">
                      <i :class="thumbIcon(row)" class="gallery-cover-ph-icon"></i>
                    </div>
                  </template>
                </el-image>
                <span v-if="getImages(row).length > 1" class="img-count-badge" style="position:absolute;right:8px;bottom:8px;background:rgba(0,0,0,0.55);color:#fff;font-size:11px;padding:2px 8px;border-radius:10px;">{{ getImages(row).length }}图</span>
              </template>
              <div v-else class="gallery-cover-ph" :style="{ background: thumbGradient(row) }">
                <i :class="thumbIcon(row)" class="gallery-cover-ph-icon"></i>
              </div>
            </div>
            <div style="padding:12px;"><div class="display-text" style="flex:1;min-width:0;overflow:hidden;">
              <div style="display:flex;align-items:center;gap:6px;">
                <el-checkbox class="gallery-select" :model-value="isRowSelected(row)" @change="(val) => toggleRowSelect(row, val)" @click.stop style="flex-shrink:0;margin-right:0;height:auto;" />
                <div class="display-title" style="font-size:15px;font-weight:600;color:#303133;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">{{ getTitle(row) }}</div>
              </div>
              <div class="display-content" style="font-size:13px;color:#909399;margin-top:4px;overflow:hidden;text-overflow:ellipsis;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;">{{ getContent(row) }}</div>
            </div></div>
          </div>
          <el-empty v-if="!dataList.length && !loading" description="暂无数据" style="grid-column:1/-1;" />
        </div>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
${treeRowEndHtml}
${galleryHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genCardTemplate(table, listCols, isFlow, treeCol, imageInfo) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const galleryHtml = genGalleryDialogHtml();
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();
  // 图区（未选图片/视频字段时不生成，卡片为纯文字样式；视频字段用视频元素展示）
  const imageAreaHtml = !imageInfo ? '' : imageInfo.isVideo ? `            <div class="card-image-area" style="height:180px;overflow:hidden;position:relative;background:#000;">
              <template v-if="getImages(row).length">
                <div class="card-image-slider" style="display:flex;overflow-x:auto;scroll-snap-type:x mandatory;height:100%;" @click.stop>
                  <div v-for="(url, idx) in getImages(row)" :key="idx" style="flex:0 0 100%;scroll-snap-align:start;height:100%;cursor:pointer;position:relative;" @click="openVideo(url)">
                    <video :src="url" muted playsinline preload="metadata" style="width:100%;height:100%;object-fit:cover;background:#000;"></video>
                    <div style="position:absolute;top:0;left:0;right:0;bottom:0;display:flex;align-items:center;justify-content:center;pointer-events:none;">
                      <el-icon :size="36" color="#ffffff"><component is="VideoPlay" /></el-icon>
                    </div>
                  </div>
                </div>
                <span v-if="getImages(row).length > 1" class="img-count-badge" style="position:absolute;right:8px;bottom:8px;background:rgba(0,0,0,0.5);color:#fff;font-size:11px;padding:2px 8px;border-radius:10px;">{{ getImages(row).length }}个视频</span>
              </template>
              <div v-else class="img-placeholder" style="width:100%;height:100%;display:flex;align-items:center;justify-content:center;color:#8a919b;font-size:14px;">暂无视频</div>
            </div>
` : `            <div class="card-image-area" style="height:180px;overflow:hidden;position:relative;background:#f5f7fa;">
              <template v-if="getImages(row).length">
                <div class="card-image-slider" style="display:flex;overflow-x:auto;scroll-snap-type:x mandatory;height:100%;" @click.stop>
                  <div v-for="(url, idx) in getImages(row)" :key="idx" style="flex:0 0 100%;scroll-snap-align:start;height:100%;cursor:pointer;" @click="openGallery(row, idx)">
                    <el-image :src="url" fit="cover" style="width:100%;height:100%;" lazy>
                      <template #error><div class="img-placeholder">暂无图片</div></template>
                    </el-image>
                  </div>
                </div>
                <span v-if="getImages(row).length > 1" class="img-count-badge" style="position:absolute;right:8px;bottom:8px;background:rgba(0,0,0,0.5);color:#fff;font-size:11px;padding:2px 8px;border-radius:10px;">{{ getImages(row).length }}图</span>
              </template>
              <div v-else class="img-placeholder" style="width:100%;height:100%;display:flex;align-items:center;justify-content:center;color:#c0c4cc;font-size:14px;">暂无图片</div>
            </div>
`;
  // 视频预览弹窗（仅视频字段时生成）
  const videoDialogHtml = imageInfo && imageInfo.isVideo ? genVideoDialogHtml() : '';

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
            <el-button v-if="overflowQuery" link type="primary" @click="searchExpanded = !searchExpanded">{{ searchExpanded ? '收起' : '展开' }}<el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon></el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list card-grid" style="display:grid;grid-template-columns:repeat(auto-fill,minmax(280px,1fr));gap:16px;">
          <div v-for="row in dataList" :key="row.id" class="card-item" style="background:#fff;border-radius:10px;border:1px solid #ebeef5;overflow:hidden;cursor:pointer;transition:all .25s;" @click="handleView(row)">
${imageAreaHtml}            <div style="padding:12px;">
              ${genTwoLineTextHtml(true)}
            </div>
          </div>
          <el-empty v-if="!dataList.length && !loading" description="暂无数据" style="grid-column:1/-1;" />
        </div>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
${treeRowEndHtml}
${galleryHtml}
${videoDialogHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genCollapseTemplate(table, listCols, isFlow, treeCol, imageInfo) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const galleryHtml = genGalleryDialogHtml();
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();
  const expandFields = genExpandBodyFields(listCols, imageInfo ? imageInfo.columnName : null);
  // 缩略图（未选图片/视频字段时不生成；视频字段用视频元素展示首帧）
  const thumbHtml = !imageInfo ? '' : imageInfo.isVideo ? `<div class="display-thumb" style="width:50px;height:50px;flex-shrink:0;border-radius:4px;overflow:hidden;background:#000;">
  <video v-if="getImages(row).length" :src="getImages(row)[0]" muted playsinline preload="metadata" style="width:100%;height:100%;object-fit:cover;" @click.stop="openVideo(getImages(row)[0])"></video>
  <div v-else class="img-placeholder" style="width:100%;height:100%;display:flex;align-items:center;justify-content:center;background:#f5f7fa;color:#c0c4cc;font-size:12px;">暂无视频</div>
</div>` : genThumbHtml(50);
  // 视频预览弹窗（仅视频字段时生成）
  const videoDialogHtml = imageInfo && imageInfo.isVideo ? genVideoDialogHtml() : '';

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
            <el-button v-if="overflowQuery" link type="primary" @click="searchExpanded = !searchExpanded">{{ searchExpanded ? '收起' : '展开' }}<el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon></el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list collapse-list">
          <el-collapse v-if="dataList.length" accordion>
            <el-collapse-item v-for="row in dataList" :key="row.id" :title="getTitle(row)" :name="String(row.id)">
              <template #title>
                <div style="display:flex;align-items:center;width:100%;overflow:hidden;padding-right:30px;">
                  ${thumbHtml}
                  <div style="flex:1;min-width:0;padding-left:10px;">
                    <div style="display:flex;align-items:center;gap:6px;">
                      <el-checkbox class="gallery-select" :model-value="isRowSelected(row)" @change="(val) => toggleRowSelect(row, val)" @click.stop style="flex-shrink:0;margin-right:0;height:auto;" />
                      <div style="flex:1;min-width:0;font-size:14px;font-weight:600;color:#303133;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">{{ getTitle(row) }}</div>
                    </div>
                    <div style="font-size:12px;color:#909399;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">{{ getContent(row) }}</div>
                  </div>
                </div>
              </template>
              <div class="collapse-body">
${expandFields}
              </div>
            </el-collapse-item>
          </el-collapse>
          <el-empty v-if="!dataList.length && !loading" description="暂无数据" />
        </div>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
${treeRowEndHtml}
${galleryHtml}
${videoDialogHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genTimelineTemplate(table, listCols, isFlow, treeCol, imageInfo, dateInfo) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const galleryHtml = genGalleryDialogHtml();
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();
  // 缩略图（无可用图片字段时不生成，避免出现无处配置的「暂无图片」占位）
  const thumbHtml = imageInfo ? genThumbHtml(60) : '';
  // 分页（配置了日期字段的时间轴按该字段降序全量展示，不渲染分页；否则保持原分页行为）
  const paginationHtml = dateInfo ? '' : `        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />\n`;

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
            <el-button v-if="overflowQuery" link type="primary" @click="searchExpanded = !searchExpanded">{{ searchExpanded ? '收起' : '展开' }}<el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon></el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list timeline-list" style="padding:20px 0;">
          <el-timeline v-if="dataList.length">
            <el-timeline-item v-for="row in dataList" :key="row.id" :timestamp="getDate(row)" placement="top">
              <div style="display:flex;gap:12px;padding:8px 0;cursor:pointer;" @click="handleView(row)">
                ${thumbHtml}
                <div style="flex:1;min-width:0;">
                  ${genTwoLineTextHtml()}
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-if="!dataList.length && !loading" description="暂无数据" />
        </div>

${paginationHtml}${treeRowEndHtml}
${galleryHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genCalendarTemplate(table, listCols, isFlow, treeCol) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const galleryHtml = genGalleryDialogHtml();
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list calendar-view">
          <FullCalendar :options="calendarOptions" :key="'fc-' + dataList.length + '-' + (dataList[0]?.id || '')" />
        </div>

${treeRowEndHtml}
${galleryHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

function genGanttTemplate(table, listCols, isFlow, treeCol) {
  const treeRowStartHtml = genTreeRowStartHtml(treeCol);
  const treeRowEndHtml = genTreeRowEndHtml(treeCol);
  const queryHtml = genQueryFormHtml(table, listCols);
  const toolbarHtml = genToolbarHtml(isFlow);
  const galleryHtml = genGalleryDialogHtml();
  const formDialogHtml = genFormDialogHtml();
  const importHtml = genImportDialogHtml();
  const batchHtml = genBatchDialogHtml();
  const advancedQueryHtml = genAdvancedQueryDrawerHtml(listCols, isFlow);
  const previewHtml = genPreviewDialogHtml();

  return `<template>
  <div class="app-container" style="padding:20px">
${treeRowStartHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button icon="Operation" @click="showAdvancedQuery = true" v-if="hasAdvancedQuery">高级查询</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
${toolbarHtml}
        </el-row>

        <div v-loading="loading" class="display-mode-list gantt-view">
          <div ref="ganttContainer" style="width:100%;height:600px;"></div>
        </div>

${treeRowEndHtml}
${galleryHtml}
${formDialogHtml}
${importHtml}
${batchHtml}
${advancedQueryHtml}
${previewHtml}
  </div>
</template>`;
}

// ============== 通用 HTML 片段生成 ==============

// 左树固定左栏：与常规表格模式一致，任意展示形式下均可与内容同时存在
function genTreeRowStartHtml(treeCol) {
  if (!treeCol) return '';
  return `    <el-row :gutter="20">
      <!-- 左侧分类节点树：卡片式节点，支持多级展开 -->
      <el-col :span="showTree ? 4 : 0" :xs="24" v-if="showTree" class="tree-column">
        <div class="head-container">
          <el-input v-model="filterText" placeholder="搜索内容" clearable prefix-icon="Search" style="margin-bottom: 16px" />
        </div>
        <div class="head-container">
${buildTreeNodeCardsHtml()}
        </div>
      </el-col>
      <el-col :span="showTree ? 20 : 24" :xs="24" style="position: relative">
        <div class="toggle-tree" @click="showTree = !showTree" :style="{ left: showTree ? '-7px' : '0' }">
           <el-icon><component :is="showTree ? 'ArrowLeft' : 'ArrowRight'" /></el-icon>
        </div>`;
}

function genTreeRowEndHtml(treeCol) {
  if (!treeCol) return '';
  return `      </el-col>
    </el-row>`;
}

function genQueryFormHtml(table, queryCols) {
  if (!queryCols.length) return '';
  const items = queryCols.map((c, i) => {
    const isHidden = queryCols.length > 4 && i >= 4;
    let html = '';
    if (isHidden && i === 4) html += `          <template v-if="searchExpanded">\n`;
    html += `          <el-form-item prop="${c.columnName}">\n${buildQueryControlHtml(c, 'queryParams')}\n          </el-form-item>`;
    if (isHidden && i === queryCols.length - 1) html += `\n          </template>`;
    return html;
  }).join('\n');
  return items;
}

function buildQueryControlHtml(item, bindPrefix) {
  const controlWidth = `200px`;
  if (item.componentType && item.componentType.includes('-range')) {
    return `            <el-date-picker v-model="${bindPrefix}.${item.columnName}_begin" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width:48%" />\n            <span style="display:inline-block;width:4%;text-align:center">至</span>\n            <el-date-picker v-model="${bindPrefix}.${item.columnName}_end" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width:48%" />`;
  }
  if (item.componentType === 'date-picker' || (item.componentType && item.componentType.includes('date'))) {
    return `            <el-date-picker v-model="${bindPrefix}.${item.columnName}" type="date" placeholder="请选择${item.columnComment}" value-format="YYYY-MM-DD" clearable style="width:${controlWidth}" />`;
  }
  if (item.componentType === 'cascader') {
    return `            <el-cascader v-model="${bindPrefix}.${item.columnName}" :options="${item.columnName}Options" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${item.columnComment}" clearable style="width:${controlWidth}" />`;
  }
  if (item.componentType === 'tree-select') {
    return `            <el-tree-select v-model="${bindPrefix}.${item.columnName}" :data="${item.columnName}Options" :props="{ label: 'label', value: 'id', children: 'children' }" placeholder="请选择${item.columnComment}" clearable style="width:${controlWidth}" />`;
  }
  if (REMOTE_DATA_COMPONENTS.includes(item.componentType)) {
    return `            <el-select v-model="${bindPrefix}.${item.columnName}" placeholder="请选择${item.columnComment}" clearable style="width:${controlWidth}">\n              <el-option v-for="opt in ${item.columnName}Options" :key="opt.id" :label="opt.name" :value="opt.id" />\n            </el-select>`;
  }
  return `            <el-input v-model="${bindPrefix}.${item.columnName}" placeholder="请输入${item.columnComment}" clearable @keyup.enter="handleQuery" />`;
}

function genToolbarHtml(isFlow) {
  // 次要操作统一收进「更多操作」下拉：复制、批量提审、批量审核、批量操作
  const flowAuditItemsHtml = isFlow ? `
                <el-dropdown-item command="batchSubmitReview" v-if="modelPerm.canEdit === 1" :disabled="multiple">批量提审</el-dropdown-item>
                <el-dropdown-item command="batchAudit" v-if="modelPerm.canEdit === 1" :disabled="multiple">批量审核</el-dropdown-item>` : '';
  return `<el-col :span="1.5" v-if="modelPerm.canAdd === 1"><el-button type="primary" plain icon="Plus" @click="handleAdd">新增</el-button></el-col>
          <el-col :span="1.5" v-if="modelPerm.canEdit === 1"><el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button></el-col>
          <el-col :span="1.5" v-if="modelPerm.canDelete === 1"><el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button></el-col>
          <el-col :span="1.5" v-if="modelPerm.canImport === 1"><el-button type="info" plain icon="Upload" @click="handleImport">导入</el-button></el-col>
          <el-col :span="1.5" v-if="modelPerm.canExport === 1"><el-dropdown @command="handleExport"><el-button type="warning" plain icon="Download">导出<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button><template #dropdown><el-dropdown-menu><el-dropdown-item command="selected" :disabled="multiple">导出所选</el-dropdown-item><el-dropdown-item command="all">导出全部</el-dropdown-item></el-dropdown-menu></template></el-dropdown></el-col>
          <el-col :span="1.5" v-if="modelPerm.canAdd === 1 || modelPerm.canEdit === 1"><el-dropdown trigger="click" @command="handleMoreAction"><el-button type="primary" plain icon="MoreFilled">更多操作<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button><template #dropdown><el-dropdown-menu><el-dropdown-item command="copy" v-if="modelPerm.canAdd === 1" :disabled="single">复制</el-dropdown-item>${flowAuditItemsHtml}<el-dropdown-item command="batchOperate" v-if="modelPerm.canEdit === 1">批量操作</el-dropdown-item></el-dropdown-menu></template></el-dropdown></el-col>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>`;
}

function genNormalOpsHtml() {
  return `<el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="modelPerm.canEdit === 1">修改</el-button>
              <el-button link type="primary" icon="CopyDocument" @click="handleCopy(scope.row)" v-if="modelPerm.canAdd === 1">复制</el-button>
              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="modelPerm.canDelete === 1">删除</el-button>`;
}

function genFlowOpsHtml() {
  return `<el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="modelPerm.canEdit === 1 && !['1', '2'].includes(scope.row.audit_status)">修改</el-button>
              <el-button link type="primary" icon="CopyDocument" @click="handleCopy(scope.row)" v-if="modelPerm.canAdd === 1">复制</el-button>
              <el-button link type="success" icon="Promotion" @click="handleSubmit(scope.row)" v-if="modelPerm.canEdit === 1 && (scope.row.audit_status == '0' || !scope.row.audit_status)">提交审核</el-button>
              <el-button link type="warning" icon="Checked" @click="handleAudit(scope.row)" v-if="modelPerm.canEdit === 1 && scope.row.audit_status == '1'">审核</el-button>
              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="modelPerm.canDelete === 1 && !['1', '2'].includes(scope.row.audit_status)">删除</el-button>`;
}

function genFlowColumnHtml() {
  return `<el-table-column label="审核状态" align="center" width="100">
            <template #default="scope">
              <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
            </template>
          </el-table-column>`;
}

function genExpandBodyFields(listCols, imageColName) {
  if (!listCols.length) return '<div>暂无字段</div>';
  return listCols.map(c => {
    // 图片上传组件：仅当前配置的图片字段渲染图片，其余以文件名文本展示（未配置时不出现图片）
    if (c.componentType === 'image-upload') {
      if (!imageColName || c.columnName !== imageColName) {
        return `              <div class="expand-field" style="margin-bottom:8px;">
                  <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;">${c.columnComment}：</span>
                  <span style="font-size:13px;">{{ getFileDisplay(row['${c.columnName}']) || '无' }}</span>
                </div>`;
      }
      return `              <div class="expand-field" style="margin-bottom:8px;">
                  <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;">${c.columnComment}：</span>
                  <div style="display:flex;gap:4px;flex-wrap:wrap;">
                    <template v-if="getImages(row).length">
                      <el-image v-for="(url, idx) in getImages(row)" :key="idx" :src="url" fit="cover" style="width:80px;height:80px;border-radius:4px;cursor:pointer;" @click.stop="openGallery(row, idx)" lazy>
                        <template #error><div class="img-placeholder">暂无图片</div></template>
                      </el-image>
                    </template>
                    <span v-else style="font-size:12px;color:#c0c4cc;">暂无图片</span>
                  </div>
                </div>`;
    }
    // 文件上传组件
    if (c.componentType === 'upload') {
      return `              <div class="expand-field" style="margin-bottom:8px;">
                  <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;">${c.columnComment}：</span>
                  <div>
                    <template v-if="row['${c.columnName}']">
                      <el-link
                        v-for="(file, idx) in Array.isArray(row['${c.columnName}']) ? row['${c.columnName}'] : [row['${c.columnName}']]"
                        :key="idx"
                        type="primary"
                        @click.stop="handleFilePreview(file)"
                        style="display:block;margin-bottom:4px;"
                      >
                        {{ file.name || file || '附件' + (idx + 1) }}
                      </el-link>
                    </template>
                    <span v-else style="font-size:12px;color:#c0c4cc;">暂无附件</span>
                  </div>
                </div>`;
    }
    // 日期组件
    if (DATE_COMPONENTS.includes(c.componentType)) {
      return `              <div class="expand-field" style="margin-bottom:8px;">
                  <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;">${c.columnComment}：</span>
                  <span style="font-size:13px;">{{ row['${c.columnName}'] || '无' }}</span>
                </div>`;
    }
    // 下拉/树形远程字典组件
    if (REMOTE_DATA_COMPONENTS.includes(c.componentType)) {
      return `              <div class="expand-field" style="margin-bottom:8px;">
                  <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;">${c.columnComment}：</span>
                  <span style="font-size:13px;">{{ getLabel(${c.columnName}Options, row['${c.columnName}']) || '无' }}</span>
                </div>`;
    }
    // 大文本/富文本组件
    if (TEXT_COMPONENTS.includes(c.componentType)) {
      return `              <div class="expand-field" style="margin-bottom:8px;">
                  <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;display:block;">${c.columnComment}：</span>
                  <div style="font-size:13px;white-space:pre-wrap;line-height:1.4;">{{ row['${c.columnName}'] || '无' }}</div>
                </div>`;
    }
    // 普通文本字段兜底
    return `              <div class="expand-field" style="margin-bottom:8px;">
                <span class="field-label" style="font-size:12px;color:#909399;margin-right:8px;">${c.columnComment}：</span>
                <span style="font-size:13px;">{{ row['${c.columnName}'] || '无' }}</span>
              </div>`;
  }).join('\n');
}

function genGalleryDialogHtml() {
  return `
    <!-- 图集预览弹窗 -->
    <el-dialog v-model="galleryVisible" title="图片预览" width="700px" append-to-body destroy-on-close top="5vh">
      <div class="gallery-viewer" style="text-align:center;">
        <el-image v-if="galleryImages.length" :src="galleryImages[galleryIndex]" fit="contain" style="max-width:100%;max-height:60vh;border-radius:4px;" :preview-src-list="galleryImages" :initial-index="galleryIndex" preview-teleported />
        <div v-if="galleryImages.length > 1" class="gallery-thumbs" style="display:flex;gap:8px;justify-content:center;margin-top:12px;flex-wrap:wrap;">
          <div v-for="(url, idx) in galleryImages" :key="idx" class="gallery-thumb-item" :class="{ active: idx === galleryIndex }" style="width:60px;height:60px;border-radius:4px;overflow:hidden;cursor:pointer;border:2px solid transparent;" :style="idx === galleryIndex ? 'border-color:#409eff;' : ''" @click="galleryIndex = idx">
            <el-image :src="url" fit="cover" style="width:100%;height:100%;" lazy />
          </div>
        </div>
      </div>
      <template #footer>
        <span style="color:#909399;font-size:12px;">共 {{ galleryImages.length }} 张图片</span>
      </template>
    </el-dialog>`;
}

function genVideoDialogHtml() {
  return `
    <!-- 视频预览弹窗 -->
    <el-dialog v-model="videoOpen" title="视频预览" width="70%" top="6vh" append-to-body destroy-on-close @closed="videoSrc = ''">
      <div style="text-align:center;">
        <video v-if="videoSrc" :src="videoSrc" controls autoplay muted playsinline style="width:100%;max-height:70vh;border-radius:4px;background:#000;"></video>
      </div>
    </el-dialog>`;
}

function genFormDialogHtml() {
  return `
    <el-dialog v-model="formOpen" width="1120px" align-center append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleDialogClose">
       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
    </el-dialog>`;
}

function genImportDialogHtml() {
  return `
    <el-dialog v-model="importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close @close="handleDialogClose">
      <div class="import-area">
        <el-button icon="Download" @click="downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload ref="uploadRef" :action="importUploadUrl" :auto-upload="false" :on-change="handleImportFileChange" :limit="1" accept=".xlsx,.xls,.csv" drag>
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
          <template #tip><div class="el-upload__tip text-center">支持 .xlsx .xls .csv 格式</div></template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确认导入</el-button>
      </template>
    </el-dialog>`;
}

function genBatchDialogHtml() {
  return `
    <el-dialog v-model="showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%">
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="batchForm.scope">
            <el-radio value="selected">所选数据</el-radio>
            <el-radio value="all">全部数据</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="batchForm.field">
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="handleBatchSubmit" :loading="batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>`;
}

function genAdvancedQueryDrawerHtml(queryCols, isFlow) {
  if (!queryCols.length && !isFlow) return '';
  const allQueryParams = [];
  queryCols.forEach(c => allQueryParams.push(c));
  if (isFlow) allQueryParams.push({ columnName: 'audit_status', columnComment: '审核状态', componentType: 'select' });

  const items = allQueryParams.map(item =>
    `        <el-form-item label="${item.columnComment}" prop="${item.columnName}">\n${buildQueryControlHtml(item, 'advancedParams')}\n        </el-form-item>`
  ).join('\n');

  return `
    <!-- 高级查询抽屉 -->
    <el-drawer v-model="showAdvancedQuery" title="高级查询" direction="rtl" size="420px" destroy-on-close>
      <el-form :model="advancedParams" label-width="100px">
${items}
      </el-form>
      <template #footer>
        <el-button @click="handleAdvancedReset">重置</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>`;
}

function genPreviewDialogHtml() {
  return `
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container" style="height:85vh">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>`;
}

// ============== 脚本生成 ==============

function genScript(table, columns, { treeCol = null, queryCols = [], listCols = [] } = {}, displayType, isFlow) {
  // 确保 columns 是数组
  if (!Array.isArray(columns)) columns = [];
  if (!Array.isArray(queryCols)) queryCols = [];
  if (!Array.isArray(listCols)) listCols = [];
  
  const hasAdvancedQuery = queryCols.length > 0 || isFlow;
  // 左树字段已含于查询字段时无需重复初始化/重置
  const queryColNames = new Set(queryCols.map(c => c.columnName));
  const imageUtils = genImageUtils(columns, table?.displayImageField, EXPLICIT_IMAGE_MODES.includes(displayType));
  const isVideoMode = !!(imageUtils && imageUtils.isVideo);
  const dateUtils = genDateUtils(columns, table?.displayTimeField, table?.displayEndTimeField);
  const imgColName = imageUtils ? imageUtils.columnName : null;
  const dateColName = dateUtils ? dateUtils.columnName : null;
  const endDateColName = dateUtils && dateUtils.endColumnName ? dateUtils.endColumnName : null;
  const firstColName = listCols.length ? listCols[0].columnName : 'id';

  // 时间轴（配置了日期字段时）：全量加载并按该字段降序，避免分页下时间序断裂
  const timelineFullLoad = displayType === 'timeline' && dateColName ? `  // 时间轴全量加载（与日历模式一致）
  queryParams.value.pageSize = 9999;
` : '';
  const timelineRowsAssign = displayType === 'timeline' && dateColName ? `    // 按配置的日期字段降序（最新在前，空值沉底）
    const rows = res.rows || [];
    rows.sort((a, b) => {
      const va = a['${dateColName}'] == null ? '' : String(a['${dateColName}']);
      const vb = b['${dateColName}'] == null ? '' : String(b['${dateColName}']);
      if (!va && !vb) return 0;
      if (!va) return 1;
      if (!vb) return -1;
      return vb.localeCompare(va);
    });
    dataList.value = rows;` : `    dataList.value = res.rows || [];`;

  // 图文/画廊模式：无图时按标题 hash 生成稳定的渐变占位（与门户端列表一致）
  const gradientLogic = (displayType === 'image-text' || displayType === 'gallery') ? `
// === 图文占位（无图时显示类图片：渐变背景 + 小图标） ===
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',
  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',
  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'
];
const THUMB_ICONS = ['fa-solid fa-newspaper', 'fa-solid fa-file-lines', 'fa-solid fa-scroll', 'fa-solid fa-book-open', 'fa-solid fa-bullhorn', 'fa-solid fa-megaphone', 'fa-solid fa-landmark', 'fa-solid fa-star'];
function hashIdx(str) {
  let h = 0;
  const s = String(str == null ? '' : str);
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;
  return h % GRADIENTS.length;
}
function thumbGradient(row) { return GRADIENTS[hashIdx(getTitle(row) || row.id)]; }
function thumbIcon(row) { return THUMB_ICONS[hashIdx(getTitle(row) || row.id) % THUMB_ICONS.length]; }
` : '';

  // 画廊/图文/题文/卡片/折叠面板模式：列表项标题左侧复选框（选中联动工具栏：修改/删除/复制/导出所选/批量操作）
  const selectModeLabels = { gallery: '画廊', 'image-text': '图文', 'text-only': '题文', card: '卡片', collapse: '折叠面板' };
  const selectLabel = selectModeLabels[displayType];
  const gallerySelectLogic = selectLabel ? `
// === ${selectLabel}选择（复选框选中与工具栏联动） ===
const isRowSelected = (row) => selectedRows.value.some(r => String(r.id) === String(row.id));
const toggleRowSelect = (row, val) => {
  if (val) {
    if (!isRowSelected(row)) selectedRows.value = selectedRows.value.concat([row]);
  } else {
    selectedRows.value = selectedRows.value.filter(r => String(r.id) !== String(row.id));
  }
  ids.value = selectedRows.value.map(r => r.id);
  single.value = ids.value.length !== 1;
  multiple.value = ids.value.length === 0;
};

// 数据刷新后同步：已不在列表中的选中行移除（工具栏按钮回到禁用态）
watch(dataList, () => {
  const idSet = new Set(dataList.value.map(r => String(r.id)));
  const keptRows = selectedRows.value.filter(r => idSet.has(String(r.id)));
  if (keptRows.length !== selectedRows.value.length) {
    selectedRows.value = keptRows;
    ids.value = keptRows.map(r => r.id);
    single.value = ids.value.length !== 1;
    multiple.value = ids.value.length === 0;
  }
});
` : '';

  // 所有有远程数据源的列
  const usedNames = new Set([
    ...(treeCol ? [treeCol.columnName] : []),
    ...queryCols.map(c => c.columnName),
    ...listCols.map(c => c.columnName)
  ]);
  const remoteCols = columns.filter(c => usedNames.has(c.columnName) && REMOTE_DATA_COMPONENTS.includes(c.componentType));
  const uniqueRemoteCols = Array.from(new Map(remoteCols.map(c => [c.columnName, c])).values());

  const optionsInit = uniqueRemoteCols.map(c => `const ${c.columnName}Options = ref([]);`).join('\n');
  const optionsLoad = uniqueRemoteCols.map(c => {
    if (isTextOptionType(c)) {
      return buildTextOptionsAssign(c);
    }
    return `  metadataStore.getCategoryTree('${table.tableName}_${c.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${c.componentType}')) {
      ${c.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${c.columnName}Options.value = data || [];
    }
  });`;
  }).join('\n');

  const titleExpr = genTitleExpr(listCols);
  const contentExpr = genContentExpr(columns, listCols);

  // 日历模式（FullCalendar）：配置结束字段时事件按「开始~结束」时间段展示
  const calendarEventsBody = endDateColName ? `row => {
    const start = row['${dateColName}'] ? String(row['${dateColName}']).substring(0, 10) : '';
    const end = row['${endDateColName}'] ? String(row['${endDateColName}']).substring(0, 10) : '';
    return {
      id: row.id,
      title: getTitle(row) || '(无标题)',
      start: start || undefined,
      end: end && end > start ? nextDayStr(end) : undefined,
      allDay: true,
      backgroundColor: '#409eff',
      borderColor: '#409eff',
      textColor: '#fff',
      extendedProps: { ...row }
    };
  }` : `row => ({
    id: row.id,
    title: getTitle(row) || '(无标题)',
    start: row['${dateColName || ''}'] ? String(row['${dateColName || ''}']).substring(0, 10) : undefined,
    allDay: true,
    backgroundColor: '#409eff',
    borderColor: '#409eff',
    textColor: '#fff',
    extendedProps: { ...row }
  })`;
  /** 结束字段已配置：按「与视窗重叠」查询（开始 < 视窗末 且 结束 >= 视窗初），避免跨期事件漏查 */
  const calendarDateQuery = endDateColName
    ? `queryParams.value['${dateColName}_lt'] = endStr;
    queryParams.value['${endDateColName}_gte'] = startStr;`
    : `queryParams.value['${dateColName || ''}'] = startStr + ',' + endStr;`;
  const calendarLogic = displayType === 'calendar' ? `
/** 将业务数据转换为 FullCalendar 事件格式 */
const calendarEvents = computed(() => {
  return dataList.value.map(${calendarEventsBody}).filter(e => e.start);
});

/** FullCalendar 配置项 */
const calendarOptions = computed(() => ({
  plugins: [
    window?.FullCalendarPlugins?.dayGridPlugin,
    window?.FullCalendarPlugins?.timeGridPlugin,
    window?.FullCalendarPlugins?.interactionPlugin
  ].filter(Boolean),
  initialView: 'dayGridMonth',
  headerToolbar: {
    left: 'prev,next today',
    center: 'title',
    right: 'dayGridMonth,timeGridWeek,timeGridDay'
  },
  locale: zhCnLocale,
  events: calendarEvents.value,
  editable: false,
  selectable: true,
  height: 'auto',
  contentHeight: 'auto',
  aspectRatio: 1.35,
  dayMaxEvents: 3,
  moreLinkText: (num) => \`+\${num}个\`,
  eventClick: (info) => {
    handleView(info.event.extendedProps);
  },
  datesSet: (info) => {
    const start = new Date(info.start);
    const end = new Date(info.end);
    const startStr = \`\${start.getFullYear()}-\${String(start.getMonth()+1).padStart(2,'0')}-\${String(start.getDate()).padStart(2,'0')}\`;
    const endStr = \`\${end.getFullYear()}-\${String(end.getMonth()+1).padStart(2,'0')}-\${String(end.getDate()).padStart(2,'0')}\`;
    ${calendarDateQuery}
    queryParams.value.pageSize = 9999;
    queryParams.value.pageNum = 1;
    getList();
  }
}));
` : '';

  // 甘特图（dhtmlx-gantt）：配置结束字段时任务条按「开始~结束」时间段展示
  const ganttTasksBody = endDateColName ? `row => {
    const start = row['${dateColName}'] ? String(row['${dateColName}']).substring(0, 10) : '';
    const end = row['${endDateColName}'] ? String(row['${endDateColName}']).substring(0, 10) : '';
    const task = {
      id: row.id,
      text: getTitle(row) || '(无标题)',
      start_date: start || new Date().toISOString().substring(0, 10),
      progress: Math.random() * 0.8 + 0.1,
      open: true
    };
    if (end && end > start) { task.end_date = nextDayStr(end); } else { task.duration = 1; }
    return task;
  }` : `row => ({
    id: row.id,
    text: getTitle(row) || '(无标题)',
    start_date: row['${dateColName || ''}'] ? String(row['${dateColName || ''}']).substring(0, 10) : new Date().toISOString().substring(0, 10),
    duration: 1,
    progress: Math.random() * 0.8 + 0.1,
    open: true
  })`;
  const ganttLogic = displayType === 'gantt' ? `
const ganttContainer = ref(null);
let ganttReady = false;

/** 将业务数据转换为 dhtmlx-gantt 任务格式 */
function buildGanttTasks() {
  return dataList.value.map(${ganttTasksBody});
}

/** 按 Vue 选中集合同步 grid 行复选框 DOM（复选框仅作展示，状态以 selectedRows 为准） */
function syncGanttCheckboxes() {
  const gantt = window.gantt;
  if (!gantt || !ganttContainer.value) return;
  const sel = new Set(selectedRows.value.map(r => String(r.id)));
  dataList.value.forEach(r => {
    const rowNode = gantt.getTaskRowNode(String(r.id));
    const inp = rowNode ? rowNode.querySelector('input.gantt-row-checkbox') : null;
    if (inp) {
      const should = sel.has(String(r.id));
      if (inp.checked !== should) inp.checked = should;
    }
  });
}

/** 清空甘特图内部选中（多选插件下 unselectTask() 无参仅清最后一条，需按集合逐条清除） */
function clearGanttSelection() {
  const gantt = window.gantt;
  if (!gantt) return;
  if (typeof gantt.getSelectedTasks === 'function') {
    gantt.getSelectedTasks().slice().forEach((tid) => gantt.unselectTask(tid));
  }
  gantt.unselectTask();
}

/** 按 Vue 选中集合重建 dhtmlx 选中态（先全清再逐条追加，支持多选） */
function restoreGanttSelection() {
  const gantt = window.gantt;
  if (!gantt) return;
  clearGanttSelection();
  ids.value.forEach((tid) => {
    if (gantt.isTaskExists(tid)) gantt.selectTask(tid);
  });
}

/** 初始化/刷新甘特图 */
function renderGantt() {
  if (!ganttContainer.value) return;
  const gantt = window.gantt;
  if (!gantt) return;
  if (!ganttReady) {
    gantt.i18n.setLocale('cn');
    /** 只读展示：禁止拖动/拉伸任务条（时间编辑通过表单进行） */
    gantt.config.drag_move = false;
    gantt.config.drag_resize = false;
    gantt.config.drag_progress = false;
    gantt.config.drag_links = false;
    /** 启用多选插件：复选框可勾选多行（dhtmlx 多选需插件激活，config.multiselect 单独设置无效） */
    gantt.plugins({ multiselect: true });
    /** 点复选框列时阻止多选插件默认单选（改由 onTaskClick 中复选框切换逻辑接管） */
    gantt.attachEvent('onBeforeMultiSelect', (e) => {
      const hit = e && (e.target || e.srcElement);
      if (hit && hit.classList && hit.classList.contains('gantt-row-checkbox')) return false;
      return true;
    });
    /** 点击任务条/行：点复选框切换多选；点其它区域单选并打开详情 */
    gantt.attachEvent('onTaskClick', (id, e) => {
      const row = dataList.value.find(r => String(r.id) === String(id));
      if (!row) return false;
      const hit = e && (e.target || e.srcElement);
      /** 点复选框列：切换该行多选（不打开详情） */
      if (hit && hit.classList && hit.classList.contains('gantt-row-checkbox')) {
        e.preventDefault();
        const exists = selectedRows.value.some(r => String(r.id) === String(id));
        if (exists) {
          selectedRows.value = selectedRows.value.filter(r => String(r.id) !== String(id));
          gantt.unselectTask(id);
        } else {
          selectedRows.value = selectedRows.value.concat([row]);
          gantt.selectTask(id);
        }
        ids.value = selectedRows.value.map(r => r.id);
        single.value = ids.value.length !== 1;
        multiple.value = ids.value.length === 0;
        if (hit.checked !== !exists) hit.checked = !exists;
        return false;
      }
      /** 点其它区域：单选选中并打开详情 */
      ids.value = [row.id];
      selectedRows.value = [row];
      single.value = false;
      multiple.value = false;
      clearGanttSelection();
      gantt.selectTask(id);
      syncGanttCheckboxes();
      handleView(row);
      return false;
    });
    /** 点击空白区域：取消选中（工具栏按钮同步回禁用态） */
    gantt.attachEvent('onEmptyClick', () => {
      ids.value = [];
      selectedRows.value = [];
      single.value = true;
      multiple.value = true;
      clearGanttSelection();
      syncGanttCheckboxes();
    });
    gantt.config.columns = [
      { name: 'checkbox', label: '', width: 44, align: 'center', template: (obj) => (selectedRows.value.some(r => String(r.id) === String(obj.id)) ? "<input type='checkbox' class='gantt-row-checkbox' checked />" : "<input type='checkbox' class='gantt-row-checkbox' />") },
      { name: 'text', label: '任务名称', width: '*', tree: true },
      { name: 'start_date', label: '开始日期', align: 'center', width: 120 },
      { name: 'duration', label: '工期', align: 'center', width: 60 },
      { name: 'progress', label: '进度', align: 'center', width: 80, template: (obj) => Math.round(obj.progress * 100) + '%' }
    ];
    gantt.init(ganttContainer.value);
    ganttReady = true;
  }
  gantt.clearAll();
  gantt.parse({ data: buildGanttTasks(), links: [] });
  /** 重建后恢复选中高亮（clearAll 会清掉 dhtmlx 选中状态，与 Vue 侧 ids 保持同步；支持多选） */
  restoreGanttSelection();
}

watch(dataList, () => {
  nextTick(() => {
    renderGantt();
    // 数据刷新后同步选择：已不在列表中的数据取消选中（工具栏按钮回到禁用态）
    const idSet = new Set(dataList.value.map(r => String(r.id)));
    const keptRows = selectedRows.value.filter(r => idSet.has(String(r.id)));
    if (keptRows.length !== selectedRows.value.length) {
      selectedRows.value = keptRows;
      ids.value = keptRows.map(r => r.id);
      single.value = ids.value.length !== 1;
      multiple.value = ids.value.length === 0;
      restoreGanttSelection();
      syncGanttCheckboxes();
    }
  });
}, { deep: true });

onBeforeUnmount(() => { if (window.gantt) window.gantt.destructor(); });
` : '';

  // 提示词字段列（用于批量操作）
  const batchCols = columns.filter(c => c.columnCategory === 'business' && REMOTE_DATA_COMPONENTS.includes(c.componentType));
  const defaultBatchField = batchCols.length > 0 ? batchCols[0].columnName : '';
  const batchFieldOptionsHtml = batchCols.length > 0
    ? batchCols.map(c => `            <el-option label="${c.columnComment}" value="${c.columnName}" />`).join('\n')
    : '            <el-option label="暂无可批量修改字段" value="" disabled />';
  const batchValueSelectHtml = batchCols.map(c =>
    `          <el-select v-if="batchForm.field === '${c.columnName}'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="opt in ${c.columnName}Options" :key="opt.id" :label="opt.name" :value="opt.id" />
          </el-select>`
  ).join('\n');

  // 高级查询字段初始值
  const advancedDefaults = queryCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `    ${c.columnName}_begin: undefined,\n    ${c.columnName}_end: undefined,`;
    }
    return `    ${c.columnName}: undefined,`;
  }).join('\n');
  const advancedFlowDefault = isFlow ? `    audit_status: undefined,` : '';
  const flowDefault = isFlow ? `    audit_status: undefined,` : '';
  const treeDefault = treeCol && !queryColNames.has(treeCol.columnName) ? `    ${treeCol.columnName}: undefined,` : '';

  // 重置查询字段
  const resetQueryFieldLines = queryCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `  queryParams.value.${c.columnName} = undefined;\n  queryParams.value.${c.columnName}_begin = undefined;\n  queryParams.value.${c.columnName}_end = undefined;`;
    }
    return `  queryParams.value.${c.columnName} = undefined;`;
  }).join('\n');
  const flowQueryDefault = isFlow ? `  queryParams.value.audit_status = undefined;` : '';
  const treeQueryDefault = treeCol && !queryColNames.has(treeCol.columnName) ? `  queryParams.value.${treeCol.columnName} = undefined;` : '';

  // 重置高级查询字段
  const resetAdvancedFieldLines = queryCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `  advancedParams.${c.columnName}_begin = undefined;\n  advancedParams.${c.columnName}_end = undefined;`;
    }
    return `  advancedParams.${c.columnName} = undefined;`;
  }).join('\n');
  const resetAdvancedFlow = isFlow ? `  advancedParams.audit_status = undefined;` : '';

  // 范围查询标准化
  const normalizeRangeLines = queryCols
    .filter(c => c.componentType && c.componentType.includes('-range'))
    .map(c => `  if (queryParams.value.${c.columnName}_begin || queryParams.value.${c.columnName}_end) {
    queryParams.value.${c.columnName} = \`\${queryParams.value.${c.columnName}_begin || ''},\${queryParams.value.${c.columnName}_end || ''}\`;
  }`)
    .join('\n');

  // 高级查询应用
  const applyAdvancedSearchLines = queryCols.map(c => {
      if (c.componentType && c.componentType.includes('-range')) {
        return `  const ${c.columnName}Begin = advancedParams.${c.columnName}_begin;
  const ${c.columnName}End = advancedParams.${c.columnName}_end;
  if (${c.columnName}Begin || ${c.columnName}End) {
    queryParams.value.${c.columnName} = \`\${${c.columnName}Begin || ''},\${${c.columnName}End || ''}\`;
  } else {
    queryParams.value.${c.columnName} = undefined;
  }`;
      }
      return `  queryParams.value.${c.columnName} = advancedParams.${c.columnName} || undefined;`;
    }).join('\n');
  const applyFlow = isFlow ? `  queryParams.value.audit_status = advancedParams.audit_status || undefined;` : '';

  // 查询字段默认值
  const queryDefaults = queryCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `    ${c.columnName}_begin: undefined,\n    ${c.columnName}_end: undefined,`;
    }
    return `    ${c.columnName}: undefined,`;
  }).join('\n');

  // 树节点卡片交互
  const treeWatch = treeCol ? buildTreeNodeCardsScript('treeData', treeCol.columnName) : '';

  // 工作流逻辑
  const flowSubmitLogic = isFlow ? `
const showBatchFlowResult = (res, actionLabel) => {
  if (res.code !== 200) { ElMessage.error(res.msg || actionLabel + '失败'); return; }
  const result = res.data || {};
  const successCount = result.successCount || 0;
  const failCount = result.failCount || 0;
  if (failCount > 0) { ElMessage.warning(actionLabel + '完成：成功 ' + successCount + ' 条，失败 ' + failCount + ' 条'); }
  else { ElMessage.success(actionLabel + '成功，共 ' + successCount + ' 条'); }
  getList();
};
const handleSubmit = (row) => {
  ElMessageBox.confirm('确认提交审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: modelId.value, recordId: row.id } });
  }).then((res) => { if (res.code === 200) { ElMessage.success('提交成功'); getList(); } else { ElMessage.error(res.msg || '提交失败'); } }).catch(() => {});
};
const handleAudit = (row) => { openForm('audit', row.id, '流程审核'); };
const handleBatchSubmitReview = () => {
  const rows = selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status);
  if (rows.length === 0) { ElMessage.warning('请勾选待提交状态的数据'); return; }
  ElMessageBox.confirm('确认批量提交 ' + rows.length + ' 条数据审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: '/api/lc/flow/batchSubmit', method: 'post', data: { modelId: modelId.value, recordIds: rows.map(row => row.id) } });
  }).then((res) => { showBatchFlowResult(res, '批量提审'); }).catch(() => {});
};
const handleBatchAudit = async () => {
  const rows = selectedRows.value.filter(row => row.audit_status == '1');
  if (rows.length === 0) { ElMessage.warning('请勾选审核中状态的数据'); return; }
  try {
    const todoRes = await request({ url: '/flow/execute/toDoPage', method: 'get', params: { pageNum: 1, pageSize: 999 } });
    const todoList = todoRes.rows || [];
    const businessIdSet = new Set(rows.map(row => modelId.value + ':' + row.id));
    const taskMap = new Map();
    todoList.forEach(task => { if (task.businessId && businessIdSet.has(task.businessId)) taskMap.set(task.businessId, task.id); });
    const paramsList = []; const missingIds = [];
    rows.forEach(row => { const businessId = modelId.value + ':' + row.id; const taskId = taskMap.get(businessId); if (taskId) paramsList.push({ modelId: modelId.value, recordId: row.id, taskId, message: '同意', data: {} }); else missingIds.push(row.id); });
    if (paramsList.length === 0) { ElMessage.warning('未找到可办理的待办任务'); return; }
    const confirmMsg = missingIds.length > 0 ? '共选中 ' + rows.length + ' 条，可办理 ' + paramsList.length + ' 条（' + missingIds.length + ' 条无待办任务将跳过），确认批量审核通过吗？' : '确认批量审核通过 ' + paramsList.length + ' 条数据吗？';
    ElMessageBox.confirm(confirmMsg, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => { return request({ url: '/api/lc/flow/batchApprove', method: 'post', data: paramsList }); }).then((res) => { showBatchFlowResult(res, '批量审核'); }).catch(() => {});
  } catch (e) { ElMessage.error('获取待办任务失败'); }
};` : '';

  const moreActionsScript = `const moreActionHandlers = {
  copy: () => handleCopy(),
  batchOperate: () => {
    showBatchDialog.value = true;
  }${isFlow ? `,
  batchSubmitReview: () => handleBatchSubmitReview(),
  batchAudit: () => handleBatchAudit()` : ''}
};

const handleMoreAction = (command) => {
  const handler = moreActionHandlers[command];
  if (handler) handler();
};`;

  // 已选列选项行数
  const overflowQuery = queryCols.length > 4;

  const hasUploadCols = columns.some(c => UPLOAD_COMPONENTS.includes(c.componentType));

  return `<script setup>
import { ref, reactive, toRefs, onMounted, onBeforeUnmount, watch, computed, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { publishFormRecord, publishListSelection } from '@/utils/octopHostContext';
import zhCnLocale from '@fullcalendar/core/locales/zh-cn';

const metadataStore = useMetadataStore();
const router = useRouter();

// === 基础状态 ===
const loading = ref(true);
const showSearch = ref(true);
const searchExpanded = ref(false);
const showTree = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dataList = ref([]);
const filterText = ref('');
${treeCol ? 'const treeData = ref([]);' : ''}
const hasAdvancedQuery = ${hasAdvancedQuery};

// === 表单对话框 ===
const formOpen = ref(false);
const formId = ref(null);
const formMode = ref('add');
const formTitle = ref('');

// === 导入状态 ===
const importDialogVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);

// === 批量操作 ===
const showBatchDialog = ref(false);
const batchSubmitting = ref(false);
const batchForm = reactive({ field: '${defaultBatchField}', scope: 'selected', value: '' });

// === 预览 ===
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

// === 图集预览 ===
const galleryVisible = ref(false);
const galleryImages = ref([]);
const galleryIndex = ref(0);
${isVideoMode ? `const videoOpen = ref(false);
const videoSrc = ref("");` : ''}

const modelId = ref('${table.id}');
const tableName = ref('${table.tableName}');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限加载完成后再显示按钮
const modelPerm = reactive({ canList: 0, canView: 0, canAdd: 0, canEdit: 0, canDelete: 0, canImport: 0, canExport: 0 });
const loadModelPermission = async () => {
  try {
    const res = await request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId.value, method: 'get' });
    if (res.code === 200 && res.data) {
      Object.keys(modelPerm).forEach((key) => {
        if (res.data[key] !== undefined && res.data[key] !== null) {
          modelPerm[key] = Number(res.data[key]) === 1 ? 1 : 0;
        }
      });
      if (res.data.canList == null) {
        modelPerm.canList = Number(res.data.canView) === 1 ? 1 : 0;
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  }
};

// === 查询参数 ===
const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
${queryDefaults}
${flowDefault}
${treeDefault}
  }
});
const { queryParams } = toRefs(data);

${optionsInit}

// === 高级查询 ===
${hasAdvancedQuery ? `const showAdvancedQuery = ref(false);
const advancedParams = reactive({
${advancedDefaults}
${advancedFlowDefault}
});
const applyAdvancedSearch = () => {
${applyAdvancedSearchLines}
${applyFlow}
};
const handleAdvancedQuery = () => {
  applyAdvancedSearch();
  showAdvancedQuery.value = false;
  queryParams.value.pageNum = 1;
  getList();
};
const handleAdvancedReset = () => {
${resetAdvancedFieldLines}
${resetAdvancedFlow}
};` : ''}

// === 文字渲染（统一规则） ===
function getTitle(row) {
  return ${titleExpr};
}

function getContent(row) {
${contentExpr}
}

// === 图片处理 ===
${imageUtils ? imageUtils.parseFn : `function getImages(row) { return []; }`}

// === 日期处理 ===
${dateUtils ? dateUtils.parseFn : `function getDate(row) { return ''; }`}${endDateColName && (displayType === 'calendar' || displayType === 'gantt') ? `
/** 结束日期次日的日期串（FullCalendar/gantt 结束边界为排斥语义，闭区间末日需 +1 天） */
function nextDayStr(s) {
  if (!s) return '';
  const d = new Date(String(s).substring(0, 10));
  if (isNaN(d.getTime())) return '';
  d.setDate(d.getDate() + 1);
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
}
` : ''}

// === 无图占位渐变（图文/画廊模式） ===
${gradientLogic}${gallerySelectLogic}

// === 字段格式化（上传/图片组件提取文件名，避免显示 [object Object]） ===
${hasUploadCols ? `
function getFileDisplay(val) {
  if (!val) return '';
  if (Array.isArray(val)) {
    const names = val.map(v => typeof v === 'object' ? (v.name || v.fileName || '') : v).filter(Boolean);
    return names.join(', ');
  }
  if (typeof val === 'string') {
    try {
      const parsed = JSON.parse(val);
      if (Array.isArray(parsed)) {
        const names = parsed.map(v => typeof v === 'object' ? (v.name || v.fileName || '') : v).filter(Boolean);
        return names.join(', ');
      }
      return val;
    } catch {
      return val;
    }
  }
  return val;
}
` : ''}

// === 进度计算 ===
${ganttLogic}

// === 日历模式 ===
${calendarLogic}

// === 图集预览 ===
function openGallery(row, index) {
  galleryImages.value = getImages(row);
  galleryIndex.value = index || 0;
  galleryVisible.value = true;
}

${isVideoMode ? `// === 视频预览 ===
function openVideo(url) {
  videoSrc.value = url;
  videoOpen.value = true;
}` : ''}

// === 通用 CRUD ===
const importUploadUrl = computed(() => {
  const path = "/lowCode/data/" + tableName.value + "/import";
  if (typeof window.__HC_API_URL__ === "function") return window.__HC_API_URL__(path);
  return (import.meta.env.VITE_APP_BASE_API || "") + path;
});

onMounted(() => {
  loadOptions();
  loadModelPermission().finally(() => getList());
});

${treeWatch}

const loadOptions = async () => {
${optionsLoad}
${treeCol ? `  // 加载左树数据
  ${isTextOptionType(treeCol)
    ? buildTextOptionsAssign(treeCol).replace(`${treeCol.columnName}Options.value`, 'treeData.value')
    : `metadataStore.getCategoryTree('${table.tableName}_${treeCol.columnName}', appId.value).then(data => {
    treeData.value = data || [];
  });`}
` : ''}
};

const getList = () => {
  loading.value = true;
${timelineFullLoad}  request({
    url: "/lowCode/data/" + tableName.value + "/list",
    method: "get",
    params: queryParams.value
  }).then(res => {
${timelineRowsAssign}
    total.value = res.total || 0;
    loading.value = false;
  });
};

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
${resetQueryFieldLines}
${flowQueryDefault}
${treeQueryDefault}
${hasAdvancedQuery ? resetAdvancedFieldLines : ""}
${treeCol ? "  resetTreeNodeSelection();" : ""}
  handleQuery();
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
  ids.value = selection.map(item => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
  publishListSelection(selection, { pageName: tableName.value });
};

const openForm = (mode, id, title) => {
  formMode.value = mode;
  formId.value = id || null;
  formTitle.value = title || "";
  formOpen.value = true;
  if (mode !== "add" && id != null && id !== "") {
    publishFormRecord(id, { pageName: tableName.value, source: "form" });
  }
};

const handleFormSuccess = () => {
  formOpen.value = false;
  getList();
};

const handleDialogClose = () => {
  getList();
};

const handleSwitchMode = (mode, id) => {
  formMode.value = mode;
  if (id) formId.value = id;
};

const getFormPath = () => {
  const path = "/dynamic/" + tableName.value + "/form";
  const appId = sessionStorage.getItem("App-Id");
  if (appId) return "/app/" + appId + path;
  return path;
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === "") return value;
  let valArr = value;
  if (typeof value === "string" && value.startsWith("[") && value.endsWith("]")) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map(v => getValueLabel(v)).join(", ");
  return getValueLabel(valArr);
};

const handleFilePreview = (file) => {
  let url = file.url || "";
  if (url && url.startsWith("/lowCode/file/preview") && !url.includes(import.meta.env.VITE_APP_BASE_API)) {
    url = (import.meta.env.VITE_APP_BASE_API || "") + url;
  }
  previewTitle.value = file.name || "";
  previewSrc.value = url;
  previewOpen.value = true;
};

const handleAdd = () => {
  if (modelPerm.canAdd !== 1) { ElMessage.warning('没有新增权限'); return; }
  openForm("add", null, "新增");
};
const handleUpdate = (row) => {
  if (modelPerm.canEdit !== 1) { ElMessage.warning('没有修改权限'); return; }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) { ElMessage.warning("请选择一条数据"); return; }
  openForm("edit", id, "修改");
};
const handleCopy = (row) => {
  if (modelPerm.canAdd !== 1) { ElMessage.warning('没有新增权限'); return; }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) { ElMessage.warning("请选择一条数据"); return; }
  openForm("copy", id, "复制");
};
const handleView = (row) => {
  if (modelPerm.canView !== 1) { ElMessage.warning('没有查看详情权限'); return; }
  openForm("view", row?.id, "查看");
};

const buildExportUrl = (mode) => {
  const params = new URLSearchParams();
  if (mode === "selected") params.set("ids", ids.value.join(","));
  Object.entries(queryParams.value).forEach(([key, val]) => {
    if (["pageNum", "pageSize"].includes(key)) return;
    if (val !== undefined && val !== null && val !== "") params.set(key, val);
  });
  const qs = params.toString();
  const path = "/lowCode/data/" + tableName.value + "/export" + (qs ? "?" + qs : "");
  return typeof window.__HC_API_URL__ === "function" ? window.__HC_API_URL__(path) : (import.meta.env.VITE_APP_BASE_API || "") + path;
};

const handleExport = (mode) => {
  if (modelPerm.canExport !== 1) { ElMessage.warning("没有导出权限"); return; }
  if (mode === "selected" && ids.value.length === 0) { ElMessage.warning("请先勾选要导出的数据"); return; }
  window.open(buildExportUrl(mode), "_blank");
};

const handleImport = () => {
  if (modelPerm.canImport !== 1) { ElMessage.warning("没有导入权限"); return; }
  importFile.value = null;
  uploadRef.value?.clearFiles?.();
  importDialogVisible.value = true;
};

const downloadTemplate = () => {
  const path = "/lowCode/data/" + tableName.value + "/importTemplate";
  const url = typeof window.__HC_API_URL__ === "function" ? window.__HC_API_URL__(path) : (import.meta.env.VITE_APP_BASE_API || "") + path;
  window.open(url, "_blank");
};

const handleImportFileChange = (file) => { importFile.value = file.raw; };

const handleImportSubmit = async () => {
  if (!importFile.value) { ElMessage.warning("请选择文件"); return; }
  importLoading.value = true;
  try {
    const formData = new FormData();
    formData.append("file", importFile.value);
    const res = await request({ url: "/lowCode/data/" + tableName.value + "/import", method: "post", data: formData, headers: { "Content-Type": "multipart/form-data" } });
    if (res.code === 200) { ElMessage.success("导入成功"); importDialogVisible.value = false; getList(); }
    else { ElMessage.error(res.msg || "导入失败"); }
  } catch (e) { ElMessage.error("导入失败"); }
  finally { importLoading.value = false; }
};

const handleBatchSubmit = async () => {
  if (modelPerm.canEdit !== 1) { ElMessage.warning("没有修改权限"); return; }
  if (!batchForm.field || batchForm.value === "" || batchForm.value === undefined) { ElMessage.warning("请选择字段和值"); return; }
  let targetIds = [];
  if (batchForm.scope === "selected") {
    targetIds = [...ids.value];
    if (targetIds.length === 0) { ElMessage.warning("请选择数据"); return; }
  } else {
    targetIds = dataList.value.map(item => item.id);
    if (targetIds.length === 0) { ElMessage.warning("当前列表无数据"); return; }
  }
  batchSubmitting.value = true;
  try {
    const payload = targetIds.map(id => ({ id, [batchForm.field]: batchForm.value }));
    const res = await request({ url: "/lowCode/data/" + tableName.value + "/batch", method: "put", data: payload });
    if (res.code === 200) { ElMessage.success("批量更新成功"); showBatchDialog.value = false; getList(); }
    else { ElMessage.error(res.msg || "批量更新失败"); }
  } finally { batchSubmitting.value = false; }
};

${flowSubmitLogic}

${moreActionsScript}

const handleDelete = (row) => {
  if (modelPerm.canDelete !== 1) { ElMessage.warning("没有删除权限"); return; }
  const delIds = row?.id || ids.value.join(",");
  ElMessageBox.confirm("是否确认删除选中的数据项？", "提示", { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" }).then(() => {
    return request({ url: "/lowCode/data/" + tableName.value + "/" + delIds, method: "delete" });
  }).then(() => { getList(); ElMessage.success("删除成功"); }).catch(() => {});
};
</script>`;
}

// ============== 样式生成 ==============

function genStyle(treeCol) {
  return `<style scoped>
.app-container {
  background: #f5f7fa;
  min-height: 100%;
}

/* 左侧分类树（与常规表格模式一致，可与任意展示形式同时存在） */
.tree-column {
  border-right: 1px solid #ebeef5;
  transition: width 0.3s;
}
.head-container {
  margin-bottom: 20px;
}
.toggle-tree {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 14px;
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border-radius: 15px;
  border: 1px solid #409eff;
  z-index: 100;
  box-shadow: 0 0 4px rgba(0,0,0,0.1);
  color: #409eff;
  opacity: 0.6;
  transition: all 0.3s;
}
.toggle-tree:hover {
  opacity: 1;
  width: 18px;
  background: #f0f7ff;
}
${treeCol ? buildTreeNodeCardsStyle() : ''}
.display-mode-list {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}

/* 图文模式（与门户端一致：卡片、左图右题文、无图渐变占位） */
.image-text-list {
  padding: 8px 16px;
}
.image-text-card {
  cursor: pointer;
}
.image-text-card-inner {
  display: flex;
  gap: 18px;
  padding: 14px 6px;
  border-radius: 10px;
  transition: all 0.3s;
}
.image-text-card-inner:hover {
  background: #f8fafd;
}
.image-text-thumb {
  width: 220px;
  height: 128px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
  background: #eef2f8;
}
.image-text-thumb-img {
  width: 100%;
  height: 100%;
  display: block;
}
.image-text-thumb-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.image-text-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.image-text-thumb-ph-icon {
  font-size: 40px;
  color: rgba(255, 255, 255, 0.92);
}
.image-text-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
  padding: 2px 0;
}
.image-text-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}
.image-text-title {
  font-size: 17px;
  font-weight: 700;
  color: #2d3a4a;
  line-height: 1.4;
  transition: color 0.3s;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.image-text-card:hover .image-text-title {
  color: #2d5fa8;
}
.image-text-title-arrow {
  color: #c3ccd6;
  font-size: 16px;
  flex-shrink: 0;
  margin-top: 3px;
}
.image-text-summary {
  font-size: 14px;
  color: #6a7a8a;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.image-text-divider {
  height: 1px;
  background: #f0f2f5;
}

/* 题文模式 */
.text-only-item:hover {
  background: #f5f8ff;
}

/* 卡片模式 */
.card-item:hover {
  box-shadow: 0 4px 20px rgba(0,0,0,0.1);
  transform: translateY(-2px);
}
.card-image-slider::-webkit-scrollbar {
  display: none;
}

/* 画廊模式 */
.gallery-item:hover {
  box-shadow: 0 2px 12px rgba(0,0,0,0.1);
}
.gallery-cover {
  width: 100%;
  height: 180px;
  overflow: hidden;
  position: relative;
  background: #eef2f8;
}
.gallery-cover-img {
  width: 100%;
  height: 100%;
  display: block;
}
.gallery-cover-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.gallery-cover-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.gallery-cover-ph-icon {
  font-size: 42px;
  color: rgba(255, 255, 255, 0.92);
}

/* 折叠面板 */
.collapse-list :deep(.el-collapse-item__header) {
  padding: 0 12px;
}
.collapse-body {
  padding: 8px 12px;
}
.expand-field {
  display: flex;
  align-items: flex-start;
}
.expand-field .field-label {
  white-space: nowrap;
  flex-shrink: 0;
}

/* 日历模式 - FullCalendar */
.calendar-view :deep(.fc) {
  font-family: inherit;
  background: #fff;
  border-radius: 8px;
}
.calendar-view :deep(.fc-toolbar-title) {
  font-size: 16px;
  font-weight: 600;
}
.calendar-view :deep(.fc-daygrid-day) {
  min-height: 80px;
  cursor: pointer;
}
.calendar-view :deep(.fc-daygrid-day-number) {
  font-size: 12px;
  color: #606266;
  padding: 4px 6px;
}
.calendar-view :deep(.fc-day-today) {
  background: #f0f7ff !important;
}
.calendar-view :deep(.fc-event) {
  border-radius: 3px;
  padding: 1px 4px;
  font-size: 11px;
  cursor: pointer;
  margin: 1px 2px;
}
.calendar-view :deep(.fc-button) {
  font-size: 12px;
}
.calendar-view :deep(.fc-button-primary) {
  background: #fff;
  border-color: #d9d9d9;
  color: #333;
}
.calendar-view :deep(.fc-button-primary:not(:disabled):active),
.calendar-view :deep(.fc-button-primary:not(:disabled).fc-button-active) {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
}
.calendar-view :deep(.fc-button-primary:hover) {
  background: #ecf5ff;
  border-color: #c6e2ff;
}
.calendar-view :deep(.fc-today-button) {
  font-size: 12px;
}
.calendar-view :deep(.fc-col-header-cell) {
  font-size: 12px;
  font-weight: 500;
  color: #606266;
  padding: 8px 0;
}

/* 甘特图 */
.gantt-view :deep(.gantt_container) {
  border-radius: 4px;
  border: 1px solid #ebeef5;
}
/* 甘特图选中任务条高亮（强化 dhtmlx 默认弱阴影，明确反馈工具栏选中对象） */
.gantt-view :deep(.gantt_task_line.gantt_selected) {
  box-shadow: 0 0 0 2px #409eff, 0 0 10px rgba(64, 158, 255, 0.55) !important;
}

/* 图片占位 */
.img-placeholder {
  background: #f5f7fa;
  color: #c0c4cc;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 图集预览缩略图激活 */
.gallery-thumb-item.active {
  border-color: #409eff;
}

/* 查询表单：与工具栏、列表左对齐，压缩上下留白 */
.query-form {
  margin-bottom: 10px;
  background: #fff;
  padding: 8px 0 0;
  border-radius: 4px;
}
.query-form :deep(.el-form-item) {
  margin-bottom: 8px;
}

/* 表单弹窗：高度固定为 90% */
.form-dialog {
  display: flex;
  flex-direction: column;
  height: 90vh;
}
.form-dialog :deep(.el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  display: none;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  flex: 1;
  overflow: auto;
}
.form-dialog :deep(.app-container) {
  padding: 0 !important;
}
.form-dialog :deep(.el-card) {
  border: none;
}

/* 预览弹窗 */
.preview-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  overflow: hidden;
}
.preview-dialog :deep(.el-dialog__header) {
  margin: 0;
  padding: 15px 20px;
  border-bottom: 1px solid #f2f2f2;
}
</style>`;
}

// ============== 展示形式名称映射 ==============

const DISPLAY_TYPE_MAP = {
  'image-text': 'imageText',
  'text-only': 'textOnly',
  'gallery': 'gallery',
  'card': 'card',
  'collapse': 'collapse',
  'timeline': 'timeline',
  'calendar': 'calendar',
  'gantt': 'gantt'
};

// ============== 主入口 ==============

/**
 * 生成多模式列表页 SFC
 * @param {Object} table - 模型表元数据
 * @param {Array} columns - 模型列列表
 * @param {string} displayType - 展示形式（table/image-text/text-only/gallery/card/collapse/timeline/calendar/gantt）
 * @returns {string} 完整的 Vue SFC 文本
 */
export function buildListDisplaySfc(table, columns, displayType) {
  // 参数验证
  if (!Array.isArray(columns)) {
    console.error('[buildListDisplaySfc] columns 不是数组:', columns);
    columns = [];
  }
  
  // 左树：优先 isTree=1，排除文本选项字段（与 pc-list 一致）；is_query 字段一律生成查询条件
  const treeCol = findLeftTreeColumn(columns);
  const queryCols = columns.filter((c) => c.isQuery == 1);
  const listCols = columns.filter((c) => c.isList == 1);
  const isFlow = table.isWorkflowEnabled === '1';

  // 根据展示形式选择模板生成函数
  const templateGen = DISPLAY_TYPE_MAP[displayType];
  // 卡片/折叠面板：需显式配置图片/视频字段，未配置则不生成图片展示
  const imageInfo = genImageUtils(columns, table?.displayImageField, EXPLICIT_IMAGE_MODES.includes(displayType));
  // 时间轴：配置了日期字段时按该字段降序全量展示（不再分页）
  const timelineDateInfo = displayType === 'timeline' ? genDateUtils(columns, table?.displayTimeField, table?.displayEndTimeField) : null;
  let template = '';

  switch (displayType) {
    case 'image-text':
      template = genImageTextTemplate(table, listCols, isFlow, treeCol);
      break;
    case 'text-only':
      template = genTextOnlyTemplate(table, listCols, isFlow, treeCol);
      break;
    case 'gallery':
      template = genGalleryTemplate(table, listCols, isFlow, treeCol);
      break;
    case 'card':
      template = genCardTemplate(table, listCols, isFlow, treeCol, imageInfo);
      break;
    case 'collapse':
      template = genCollapseTemplate(table, listCols, isFlow, treeCol, imageInfo);
      break;
    case 'timeline':
      template = genTimelineTemplate(table, listCols, isFlow, treeCol, imageInfo, timelineDateInfo);
      break;
    case 'calendar':
      template = genCalendarTemplate(table, listCols, isFlow, treeCol);
      break;
    case 'gantt':
      template = genGanttTemplate(table, listCols, isFlow, treeCol);
      break;
    default:
      // 默认使用图文模式
      template = genImageTextTemplate(table, listCols, isFlow, treeCol);
  }

  const script = genScript(table, columns, { treeCol, queryCols, listCols }, displayType, isFlow);
  const style = genStyle(treeCol);

  return [template, script, style].join('\n\n');
}
