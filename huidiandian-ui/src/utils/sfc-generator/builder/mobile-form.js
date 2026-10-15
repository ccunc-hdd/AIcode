import { UPLOAD_COMPONENTS, isSelectType, DATE_FORMAT_COMPONENTS, isTextOptionType, buildTextOptionsAssign, formFieldVisibleAttr } from '../config';
import { mapToVantTag } from '../mapping/mobile-vant';

/** 块级字段：说明字段(remark)为分组标题、富文本(editor)为整行独立块，不装载进 cell 列表（对齐电脑端） */
const BLOCK_COMPONENTS = ['remark', 'editor'];

/** 移动端文件类字段：通用上传（upload/image-upload）+ 视频/音频（自定义播放器列表） */
const MOBILE_FILE_COMPONENTS = [...UPLOAD_COMPONENTS, 'video', 'audio'];
/** 视频/音频字段：详情回显时非纯数字 id（历史文本值）按名称展示，不生成无效播放器 url */
const MEDIA_COMPONENTS = ['video', 'audio'];

/** 手机版内容页样式（模块配置 mobileFormStyle）：single 一行一字段 / double 两行一字段；bg 标题带背景 / plain 标题无背景 */
const MOBILE_FORM_STYLES = ['single-bg', 'double-bg', 'single-plain', 'double-plain'];
const DEFAULT_MOBILE_FORM_STYLE = 'single-plain';

/** 解析模块配置的手机版内容页样式，非法值回退为默认样式（一行一字段且标题无背景） */
function resolveMobileFormStyle(table) {
  const style = table && table.mobileFormStyle;
  return MOBILE_FORM_STYLES.includes(style) ? style : DEFAULT_MOBILE_FORM_STYLE;
}

function genTemplate(table, columns) {
  const businessCols = columns.filter(col => col.columnCategory === "business");
  const formStyle = resolveMobileFormStyle(table);
  // 两行一字段：字段标题独立一行（vant label-align=top），输入内容在下方
  const twoLine = formStyle.startsWith('double');

  // 逐列编排：普通字段装入 van-cell-group；块级字段(说明/富文本)独立成块，避免被渲染成普通输入框
  const blocks = [];
  let cellBuffer = [];
  const flushCells = () => {
    if (cellBuffer.length > 0) {
      blocks.push(`      <van-cell-group inset class="form-group">
${cellBuffer.join('\n')}
      </van-cell-group>`);
      cellBuffer = [];
    }
  };
  businessCols.forEach(col => {
    let html = mapToVantTag(col, table.tableName, table.id);
    if (twoLine) {
      html = html.replace(/<van-field(\s)/g, '<van-field label-align="top"$1');
    }
    const visibleAttr = formFieldVisibleAttr(col);
    if (visibleAttr) {
      html = `<template${visibleAttr}>${html}</template>`;
    }
    if (BLOCK_COMPONENTS.includes(col.componentType)) {
      flushCells();
      blocks.push(`      ${html}`);
    } else {
      cellBuffer.push(`        ${html}`);
    }
  });
  flushCells();
  const formItems = blocks.join('\n');

  return `<template>
  <div class="mobile-form-container form-${formStyle}">
    <van-nav-bar :title="modeText" left-arrow @click-left="onBack">
      <template #right>
        <van-button v-if="currentMode === 'view' && modelPerm.canEdit === 1" size="small" type="primary" plain @click="handleEdit">编辑</van-button>
      </template>
    </van-nav-bar>
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" style="min-height: calc(100vh - 46px);">
      <van-form @submit="onSubmit" class="custom-form">
${formItems}
      <div style="margin: 16px;" v-if="canSubmit">
        <van-button round block type="primary" native-type="submit" :loading="submitLoading">提交</van-button>
      </div>
      </van-form>
    </van-pull-refresh>
    <van-image-preview v-model:show="showPreview" :images="previewImages" teleport="body" />
    <van-dialog v-model:show="errorVisible" title="提示" :message="errorMsg" theme="round-button" />
  </div>
</template>`;
}

function genScript(table, columns) {
  const businessCols = columns.filter(col => col.columnCategory === "business");

  // 省市区数据包仅在存在 city-select 字段时引入（避免无用 import 导致编译解析失败）
  const hasCitySelect = businessCols.some(col => col.componentType === 'city-select');
  const areaDataImport = hasCitySelect ? `import { areaList } from '@vant/area-data';\n` : '';

  const optionsInit = businessCols
    .filter(col => isSelectType(col.componentType) || DATE_FORMAT_COMPONENTS.includes(col.componentType) || col.componentType === 'city-select')
    .map(col => {
      let code = '';
      if (isSelectType(col.componentType)) {
        code += `const ${col.columnName}Options = ref([]);\n`;
      }
      code += `const show${col.columnName}Picker = ref(false);`;
      return code;
    })
    .join('\n');

  // 说明字段仅作分组标题展示，不加入表单模型（对齐电脑端）
  const formFields = businessCols
    .filter(col => col.componentType !== 'remark')
    .map(col => {
      const defaultValue = MOBILE_FILE_COMPONENTS.includes(col.componentType) ? '[]' : 'undefined';
      return `  ${col.columnName}: ${defaultValue},`;
    })
    .join('\n');

  // 选项加载：仅按 optionType（text→options；remote/空→分类树）
  const loadOptionsLogic = businessCols
    .filter(col => isSelectType(col.componentType))
    .map(col => {
      if (isTextOptionType(col)) {
        return buildTextOptionsAssign(col);
      }
      return `  promises.push(metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId).then(data => {
    ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
  }));`;
    })
    .join('\n');

  const parseFilesLogic = columns
    .filter(col => MOBILE_FILE_COMPONENTS.includes(col.componentType))
    .map(col => {
      const bodyLogic = MEDIA_COMPONENTS.includes(col.componentType)
        ? `      if (f.id && /^\\d+$/.test(String(f.id))) {
        f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + f.id;
      } else if (f.id) {
        f.name = f.name || String(f.id);
      }
`
        : `      if (f.id) {
        f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + f.id;
      }
${['image-upload'].includes(col.componentType) ? `      f.isImage = true;\n` : ''}`;
      return `    const ${col.columnName}Files = parseFiles(row.${col.columnName});
    for (const f of ${col.columnName}Files) {
${bodyLogic}      f.status = 'done';
    }
    row.${col.columnName} = ${col.columnName}Files;`;
    })
    .join('\n');

  const submitLogic = columns
    .filter(col => MOBILE_FILE_COMPONENTS.includes(col.componentType))
    .map(col => `    if (Array.isArray(postData.${col.columnName})) {
      postData.${col.columnName} = postData.${col.columnName}.map(f => f.id || f).filter(Boolean).join(',');
    }`)
    .join('\n');

  const watchLogic = '';

  return `<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as vant from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
${areaDataImport}
const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined }
});

const router = useRouter();
const route = useRoute();
const emit = defineEmits(['success', 'cancel', 'switch-mode']);

const currentMode = computed(() => props.mode || route.query?.mode || 'add');
const currentId = computed(() => props.id || route.query?.id);
const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));
const modeText = computed(() => {
  const map = { add: '新增', edit: '修改', view: '详情', audit: '审核' };
  return map[currentMode.value] || '表单';
});

const metadataStore = useMetadataStore();
const submitLoading = ref(false);
const modelId = '${table.id}';
const tableName = '${table.tableName}';
const appId = sessionStorage.getItem('App-Id');
// 默认无权，权限加载完成后再显示提交按钮
const modelPerm = reactive({
  loaded: false,
  canView: 0,
  canAdd: 0,
  canEdit: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      modelPerm.canView = Number(res.data.canView) === 1 ? 1 : 0;
      modelPerm.canAdd = Number(res.data.canAdd) === 1 ? 1 : 0;
      modelPerm.canEdit = Number(res.data.canEdit) === 1 ? 1 : 0;
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};
const canSubmit = computed(() => {
  if (!modelPerm.loaded || isReadOnly.value) return false;
  if (currentMode.value === 'edit') return modelPerm.canEdit === 1;
  return modelPerm.canAdd === 1;
});
const refreshing = ref(false);
const showPreview = ref(false);
const previewImages = ref([]);
const errorVisible = ref(false);
const errorMsg = ref('');

${optionsInit}

const form = reactive({
${formFields}
});

onMounted(async () => {
  await loadModelPermission();
  loadOptions();
  if (currentId.value && currentMode.value !== 'add') {
    loadDetail();
  }
});

const loadOptions = async () => {
  const promises = [];
${loadOptionsLogic}
  await Promise.all(promises);
};

const onRefresh = async () => {
  await loadOptions();
  if (currentId.value && currentMode.value !== 'add') {
    await loadDetail();
  }
  refreshing.value = false;
  // \`showToast\` handled correctly internally by project framework
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\\s*(-?\\d{15,})(?=\\s*[,}\\]])/g, ': "$1"')
        .replace(/([\\[,]\\s*)(-?\\d{15,})(?=\\s*[,}\\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
};

const parseFiles = (val) => {
  if (!val) return [];
  let list = [];
  if (typeof val === 'string') {
    if (val.startsWith('[')) {
      try { list = safeJsonParse(val); } catch (e) { list = []; }
    } else {
      list = val.split(',').filter(Boolean).map(i => ({ id: i }));
    }
  } else {
    list = Array.isArray(val) ? val : [val];
  }
  return list.map(i => {
    const obj = typeof i === 'object' ? { ...i } : { id: i };
    return obj;
  });
};

const loadDetail = async () => {
  const res = await request({ url: \`/lowCode/data/\${tableName}/\${currentId.value}\`, method: 'get' });
  if (res.code === 200 && res.data) {
    const row = res.data;
${parseFilesLogic}
    Object.assign(form, row);
  }
};

const onSubmit = async () => {
  const requiredPerm = currentMode.value === 'edit' ? modelPerm.canEdit : modelPerm.canAdd;
  if (!modelPerm.loaded || requiredPerm !== 1) {
    vant.showToast(currentMode.value === 'edit' ? '没有修改权限' : '没有新增权限');
    return;
  }
  submitLoading.value = true;
  try {
    const isEdit = currentMode.value === 'edit';
    const postData = reactive({ ...form });
${submitLogic}
    const res = await request({
      url: isEdit ? \`/lowCode/data/\${tableName}/\${currentId.value}\` : \`/lowCode/data/\${tableName}\`,
      method: isEdit ? 'put' : 'post',
      data: postData
    });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('保存成功');
      emit('success');
      if (!props.mode) router.back();
    }
  } catch (error) {
    console.error(error);
    errorMsg.value = error.message || '保存失败';
    errorVisible.value = true;
  } finally {
    submitLoading.value = false;
  }
};

const onBack = () => {
  if (props.mode) emit('cancel');
  else router.back();
};

const handleEdit = () => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    vant.showToast('没有修改权限');
    return;
  }
  emit('switch-mode', 'edit');
};

const onSelectLocation = (columnName) => {
  // 这里可以接入具体的地图选择逻辑
  vant.showToast('地图选择功能开发中...');
};

const getLabel = (options, value) => {
  if (!options || !Array.isArray(options) || value === undefined || value === null) return value;
  const findItem = (list, val) => {
    for (const item of list) {
      if (String(item.id) === String(val)) return item;
      if (item.children && item.children.length > 0) {
        const found = findItem(item.children, val);
        if (found) return found;
      }
    }
    return null;
  };
  const item = findItem(options, value);
  return item ? item.name : value;
};

const onClickPreview = async (file) => {
  let url = file.url || getPreviewUrl(file);
  previewImages.value = [url];
  showPreview.value = true;
};

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || (typeof file === 'string' ? file : null);
  if (file.url && file.url.startsWith('http')) return file.url;
  let url = file.url || (id ? \`/lowCode/file/preview?id=\${id}\` : '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  return url;
};

const onAfterRead = async (file, columnName, isImageField) => {
  const files = Array.isArray(file) ? file : [file];
  for (const f of files) {
    f.status = 'uploading';
    f.message = '上传中...';
    const formData = new FormData();
    formData.append('file', f.file);
    try {
      const res = await request({
        url: \`/lowCode/file/upload/\${tableName}\`,
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
      });
      if (res.code === 200) {
        const serverFile = res.data;
        if (serverFile.id) {
          serverFile.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + serverFile.id;
        }
        Object.assign(f, serverFile);
        if (isImageField) {
          f.isImage = true;
        }
        f.status = 'done';
      } else {
        f.status = 'failed';
        f.message = res.msg || '上传失败';
      }
    } catch (error) {
      f.status = 'failed';
      f.message = '上传出错';
    }
  }
};
</script>`;
}

function genStyle(table) {
  const formStyle = resolveMobileFormStyle(table);
  const twoLine = formStyle.startsWith('double');
  const titleBg = formStyle.endsWith('bg');
  const styleRules = [];
  if (titleBg) {
    // 标题带背景：字段标题加浅色底（与说明分组标题同色系）
    styleRules.push(`/* 手机版内容页配置：标题带背景 */
.form-${formStyle} :deep(.van-field__label) {
  background: linear-gradient(90deg, #eef3fb 0%, #f5f8fc 100%);
  border-radius: 4px;
  padding: 2px 8px;
}`);
  }
  if (twoLine && titleBg) {
    // 两行一字段时标题占满整行，内边距加大
    styleRules.push(`.form-${formStyle} :deep(.van-field__label--top) {
  padding: 6px 10px;
  margin-bottom: 8px;
}`);
  }
  const formStyleCss = styleRules.length ? styleRules.join('\n') + '\n' : '';
  return `<style scoped>
${formStyleCss}.mobile-form-container {
  min-height: 100vh;
  background: #f7f8fa;
}
.form-group {
  margin-top: 12px !important;
}
/* 说明字段：分组标题（对齐电脑端分组头：左侧竖条 + 圆形图标 + 标题） */
.form-remark-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 16px 16px 0;
  padding: 10px 12px;
  background: linear-gradient(90deg, #eef3fb 0%, #f5f8fc 100%);
  border-radius: 8px;
  position: relative;
  overflow: hidden;
}
.form-remark-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: #1989fa;
}
.form-remark-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #1989fa;
  color: #fff;
  font-size: 13px;
  flex-shrink: 0;
  margin-left: 4px;
}
.form-remark-title {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}
/* 富文本字段：整行独立块（对齐电脑端：只读渲染富文本，编辑使用 Editor） */
.form-editor-field {
  margin: 12px 16px 0;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
}
.form-editor-label {
  font-size: 14px;
  color: #646566;
  margin-bottom: 8px;
  line-height: 20px;
}
.editor-content-view {
  width: 100%;
  box-sizing: border-box;
  min-height: 60px;
  font-size: 14px;
  color: #323233;
  line-height: 1.75;
  word-break: break-word;
}
.editor-content-view :deep(img) {
  max-width: 100%;
  height: auto;
}
.editor-content-view :deep(a) {
  color: #1989fa;
  text-decoration: underline;
}
.editor-content-view :deep(blockquote) {
  border-left: 4px solid #ccc;
  margin: 5px 0;
  padding-left: 16px;
}
.editor-content-view :deep(pre),
.editor-content-view :deep(.ql-code-block-container) {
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
.editor-content-view :deep(.ql-size-small) { font-size: 0.75em; }
.editor-content-view :deep(.ql-size-large) { font-size: 1.5em; }
.editor-content-view :deep(.ql-size-huge) { font-size: 2.5em; }
.editor-content-view :deep(.ql-font-serif) { font-family: Georgia, Times New Roman, serif; }
.editor-content-view :deep(.ql-font-monospace) { font-family: Monaco, Courier New, monospace; }
.editor-content-view :deep(.ql-font-songti) { font-family: "SimSun", "宋体", "Songti SC", serif; }
.editor-content-view :deep(.ql-font-fangsong) { font-family: "FangSong", "仿宋", "STFangsong", serif; }
.editor-content-view :deep(.ql-font-kaiti) { font-family: "KaiTi", "楷体", "STKaiti", serif; }
.editor-content-view :deep(.ql-font-heiti) { font-family: "SimHei", "黑体", "Heiti SC", sans-serif; }
.editor-content-view :deep(.ql-font-yahei) { font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif; }
.editor-content-view :deep(.ql-align-center) { text-align: center; }
.editor-content-view :deep(.ql-align-right) { text-align: right; }
.editor-content-view :deep(.ql-align-justify) { text-align: justify; }
/* 列表（Quill 2：ol + li[data-list]，符号由 li 内 span.ql-ui 伪元素承载） */
.editor-content-view :deep(ol),
.editor-content-view :deep(ul) {
  padding-left: 1.5em;
}
.editor-content-view :deep(li[data-list]) {
  list-style-type: none;
  padding-left: 1.5em;
  position: relative;
  counter-reset: list-1 list-2 list-3;
}
.editor-content-view :deep(li[data-list] > .ql-ui)::before {
  display: inline-block;
  margin-left: -1.5em;
  margin-right: 0.3em;
  text-align: right;
  white-space: nowrap;
  width: 1.2em;
}
.editor-content-view :deep(li[data-list="bullet"] > .ql-ui)::before { content: '\\2022'; }
.editor-content-view :deep(li[data-list="checked"] > .ql-ui)::before { content: '\\2611'; }
.editor-content-view :deep(li[data-list="unchecked"] > .ql-ui)::before { content: '\\2610'; }
.editor-content-view :deep(li[data-list="ordered"]) { counter-increment: list-0; }
.editor-content-view :deep(li[data-list="ordered"] > .ql-ui)::before { content: counter(list-0, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1) { counter-increment: list-1; counter-reset: list-2 list-3; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1 > .ql-ui)::before { content: counter(list-1, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2) { counter-increment: list-2; counter-reset: list-3; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2 > .ql-ui)::before { content: counter(list-2, lower-roman) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3) { counter-increment: list-3; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3 > .ql-ui)::before { content: counter(list-3, decimal) '. '; }
/* 缩进（li 的 padding 规则须保持在 li[data-list] 基础规则之后，避免被基础 padding 覆盖） */
.editor-content-view :deep(.ql-indent-1) { padding-left: 3em; }
.editor-content-view :deep(.ql-indent-2) { padding-left: 6em; }
.editor-content-view :deep(.ql-indent-3) { padding-left: 9em; }
.editor-content-view :deep(li.ql-indent-1) { padding-left: 4.5em; }
.editor-content-view :deep(li.ql-indent-2) { padding-left: 7.5em; }
.editor-content-view :deep(li.ql-indent-3) { padding-left: 10.5em; }
.editor-content-view :deep(.ql-color-white) { color: #fff; }
.editor-content-view :deep(.ql-color-red) { color: #e60000; }
.editor-content-view :deep(.ql-color-orange) { color: #f90; }
.editor-content-view :deep(.ql-color-yellow) { color: #ff0; }
.editor-content-view :deep(.ql-color-green) { color: #008a00; }
.editor-content-view :deep(.ql-color-blue) { color: #06c; }
.editor-content-view :deep(.ql-color-purple) { color: #93f; }
.editor-content-view :deep(.ql-bg-black) { background-color: #000; }
.editor-content-view :deep(.ql-bg-red) { background-color: #e60000; }
.editor-content-view :deep(.ql-bg-orange) { background-color: #f90; }
.editor-content-view :deep(.ql-bg-yellow) { background-color: #ff0; }
.editor-content-view :deep(.ql-bg-green) { background-color: #008a00; }
.editor-content-view :deep(.ql-bg-blue) { background-color: #06c; }
.editor-content-view :deep(.ql-bg-purple) { background-color: #93f; }
.editor-content-view :deep(.ql-video) { display: block; max-width: 100%; }
.editor-content-view :deep(.ql-video.ql-align-center) { margin: 0 auto; }
.editor-content-view :deep(.ql-video.ql-align-right) { margin: 0 0 0 auto; }
.mobile-file-list {
  margin-top: 10px;
}
.mobile-file-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: #f7f8fa;
  border-radius: 4px;
  margin-bottom: 6px;
}
.file-icon {
  font-size: 18px;
  color: #1989fa;
  margin-right: 8px;
}
.file-name {
  flex: 1;
  font-size: 14px;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.file-delete {
  font-size: 16px;
  color: #969799;
  margin-left: 8px;
}
</style>`;
}

export function buildMobileSfcTemplate(table, columns) {
  return [
    genTemplate(table, columns),
    genScript(table, columns),
    genStyle(table)
  ].join('\n\n');
}