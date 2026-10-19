import { UPLOAD_COMPONENTS, isSelectType, DATE_FORMAT_COMPONENTS, isTextOptionType, buildTextOptionsAssign, formFieldVisibleAttr } from '../config';
import { mapToVantTag } from '../mapping/mobile-vant';

/** 块级字段：说明字段(remark)为分组标题、富文本(editor)为整行独立块，不装载进 cell 列表（对齐电脑端） */
const BLOCK_COMPONENTS = ['remark', 'editor'];

/** 关联型组件：input-relate / related / relate-user 由关联数据选择弹层接管（对齐电脑端 RelatedField） */
const RELATE_COMPONENTS = ['input-relate', 'related', 'relate-user'];
/** 相关用户组件：未配置关联表时默认关联系统用户表 */
const RELATE_USER_COMPONENT = 'relate-user';
const RELATE_USER_TABLE = 'sys_user';
/** 部门关联字段：deptTree 数据源 + van-cascader（对齐电脑端 relate-dept） */
const RELATE_DEPT_COMPONENT = 'relate-dept';

/** 是否为关联字段：相关用户固定使用关联弹窗，其余类型需配置关联表（否则降级为普通输入框） */
function isRelateField(col) {
  if (col.componentType === RELATE_USER_COMPONENT) return true;
  return RELATE_COMPONENTS.includes(col.componentType) && !!(col.relate && String(col.relate).trim());
}

/** 关联字段的数据表：相关用户未配置关联表时默认 sys_user（与电脑端相关用户控件语义一致） */
function resolveRelateTable(col) {
  const relate = String((col && col.relate) || '').trim();
  if (relate) return relate;
  return col && col.componentType === RELATE_USER_COMPONENT ? RELATE_USER_TABLE : '';
}

/** 关联字段是否多选：selectLimit>1 或相关字段类别为 multiple（其他类型降级为选择） */
function isRelateMultiple(col) {
  const type = col.relateType || 'select';
  const limit = Number(col.selectLimit) > 0 ? Number(col.selectLimit) : 1;
  return limit > 1 || type === 'multiple';
}

/** 转义生成代码中的单引号字符串 */
function escapeJsString(text) {
  return String(text == null ? '' : text).replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/\r?\n/g, ' ');
}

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

/** 关联数据选择弹层（单例，多个关联字段共用；对齐电脑端 RelatedField 的选择弹框） */
function genRelatePickerHtml() {
  return `
    <van-popup v-model:show="relatePicker.show" position="bottom" round teleport="body" class="relate-picker-popup">
      <div class="relate-picker">
        <div class="relate-picker-header">
          <div class="relate-picker-heading">
            <span class="relate-picker-title">{{ relatePicker.title }}</span>
            <span v-if="relatePicker.multiple" class="relate-picker-count">已选 {{ relatePicker.selected.length }} 项</span>
          </div>
          <van-icon name="cross" class="relate-picker-close" @click="relatePicker.show = false" />
        </div>
        <div class="relate-picker-search">
          <van-search v-model="relatePicker.keyword" shape="round" background="transparent" placeholder="请输入关键字搜索" @update:model-value="onRelateKeywordChange" />
        </div>
        <div v-if="relatePicker.multiple && relatePicker.selected.length" class="relate-picker-chips">
          <div v-for="item in getRelateSelectedList()" :key="item.id" class="relate-picker-chip" @click="removeRelateSelected(item.id)">
            <span class="relate-picker-chip-text">{{ item.name }}</span>
            <van-icon name="cross" class="relate-picker-chip-close" />
          </div>
        </div>
        <div class="relate-picker-body">
          <van-list v-model:loading="relatePicker.loading" :finished="relatePicker.finished" :finished-text="relatePicker.rows.length ? '没有更多了' : ''" @load="loadRelatePage">
            <div v-for="row in relatePicker.rows" :key="row.id" :class="['relate-picker-item', { active: isRelateSelected(row) }]" @click="toggleRelateRow(row)">
              <div class="relate-picker-item-main">
                <span class="relate-picker-name">{{ getRelateRowName(row, relatePicker.columnName) }}</span>
                <span v-if="getRelateSubLabel(row, relatePicker.columnName)" class="relate-picker-sub">{{ getRelateSubLabel(row, relatePicker.columnName) }}</span>
              </div>
              <span :class="['relate-picker-check', { checked: isRelateSelected(row) }]">
                <van-icon v-if="isRelateSelected(row)" name="success" />
              </span>
            </div>
          </van-list>
          <van-empty v-if="!relatePicker.loading && relatePicker.rows.length === 0" image-size="72" description="暂无数据" />
        </div>
        <div class="relate-picker-actions">
          <van-button v-if="currentRelateHasValue()" class="relate-picker-btn relate-picker-btn-clear" round plain @click="clearRelateValue">清空</van-button>
          <template v-if="relatePicker.multiple">
            <van-button class="relate-picker-btn" round @click="relatePicker.show = false">取消</van-button>
            <van-button class="relate-picker-btn" round type="primary" @click="confirmRelate">确定{{ relatePicker.selected.length ? '（' + relatePicker.selected.length + '）' : '' }}</van-button>
          </template>
          <van-button v-else class="relate-picker-btn" round type="primary" plain @click="relatePicker.show = false">关闭</van-button>
        </div>
      </div>
    </van-popup>`;
}

function genTemplate(table, columns) {
  const businessCols = columns.filter(col => col.columnCategory === "business");
  const relateCols = businessCols.filter(isRelateField);
  const relatePickerHtml = relateCols.length > 0 ? genRelatePickerHtml() : '';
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
    </van-pull-refresh>${relatePickerHtml}
    <van-image-preview v-model:show="showPreview" :images="previewImages" teleport="body" />
    <van-dialog v-model:show="errorVisible" title="提示" :message="errorMsg" theme="round-button" />
  </div>
</template>`;
}

function genScript(table, columns) {
  const businessCols = columns.filter(col => col.columnCategory === "business");
  const relateCols = businessCols.filter(isRelateField);
  const relateDeptCols = businessCols.filter(col => col.componentType === RELATE_DEPT_COMPONENT);

  // 省市区数据包仅在存在 city-select 字段时引入（避免无用 import 导致编译解析失败）
  const hasCitySelect = businessCols.some(col => col.componentType === 'city-select');
  const areaDataImport = hasCitySelect ? `import { areaList } from '@vant/area-data';\n` : '';

  const optionsInit = businessCols
    .filter(col => isSelectType(col.componentType) || DATE_FORMAT_COMPONENTS.includes(col.componentType) || col.componentType === 'city-select' || col.componentType === RELATE_DEPT_COMPONENT)
    .map(col => {
      let code = '';
      if (isSelectType(col.componentType) || col.componentType === RELATE_DEPT_COMPONENT) {
        code += `const ${col.columnName}Options = ref([]);\n`;
      }
      if (col.componentType === RELATE_DEPT_COMPONENT) {
        code += `const show${col.columnName}DeptPicker = ref(false);`;
      } else {
        code += `const show${col.columnName}Picker = ref(false);`;
      }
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

  // 选项加载：仅按 optionType（text→options；remote/空→分类树）；部门关联固定取 deptTree
  const loadOptionsLogic = businessCols
    .filter(col => isSelectType(col.componentType) || col.componentType === RELATE_DEPT_COMPONENT)
    .map(col => {
      if (col.componentType === RELATE_DEPT_COMPONENT) {
        return `  promises.push(request({ url: '/system/user/deptTree', method: 'get' }).then(res => {
    ${col.columnName}Options.value = normalizeDeptTree(res.data);
  }));`;
      }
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

  const fileSubmitLogic = columns
    .filter(col => MOBILE_FILE_COMPONENTS.includes(col.componentType))
    .map(col => `    if (Array.isArray(postData.${col.columnName})) {
      postData.${col.columnName} = postData.${col.columnName}.map(f => f.id || f).filter(Boolean).join(',');
    }`)
    .join('\n');

  // 关联型字段多选提交：数组转逗号串（后端按逗号解析并写入中间表）
  const relateSubmitLogic = relateCols
    .map(col => `    if (Array.isArray(postData.${col.columnName})) {
      postData.${col.columnName} = postData.${col.columnName}.join(',');
    }`)
    .join('\n');

  const submitLogic = [fileSubmitLogic, relateSubmitLogic].filter(Boolean).join('\n');

  // 部门树节点归一化：统一为 { id, name, children }，供 getLabel 与 van-cascader 取值
  const deptTreeHelper = relateDeptCols.length > 0 ? `
/** 部门树节点归一化（label → name，供 getLabel 与 van-cascader 统一取值） */
const normalizeDeptTree = (nodes) => (nodes || []).map(node => ({
  id: node.id,
  name: node.label || node.name,
  children: node.children && node.children.length > 0 ? normalizeDeptTree(node.children) : undefined
}));
` : '';

  // 关联字段：配置常量 + 名称回显 + 选择弹层逻辑（对齐电脑端 RelatedField）
  const relateScript = relateCols.length > 0 ? `
// === 关联型字段：选择弹层与名称回显（对齐电脑端 RelatedField） ===
const RELATE_FIELDS = [
${relateCols.map(col => `  { columnName: '${col.columnName}', table: '${escapeJsString(resolveRelateTable(col))}', title: '${escapeJsString(col.columnComment || col.columnName)}', componentType: '${escapeJsString(col.componentType || '')}', multiple: ${isRelateMultiple(col)}, limit: ${Number(col.selectLimit) > 0 ? Number(col.selectLimit) : 0}, relateSearch: ${JSON.stringify(col.relateSearch == null ? '' : String(col.relateSearch))} }`).join(',\n')}
];
const relateFieldMap = {};
RELATE_FIELDS.forEach(field => { relateFieldMap[field.columnName] = field; });
const relateMeta = reactive({});
const relateDisplay = reactive({});
const relatePicker = reactive({
  show: false,
  columnName: '',
  title: '',
  multiple: false,
  limit: 0,
  keyword: '',
  rows: [],
  pageNum: 1,
  pageSize: 20,
  loading: false,
  finished: false,
  selected: []
});

/** 解析关联字段值（单值 / 逗号串 / 数组）为 id 数组 */
const parseRelateIds = (val) => {
  if (val === null || val === undefined || val === '') return [];
  if (Array.isArray(val)) {
    return val.map(item => String(item && typeof item === 'object' ? item.id : item)).filter(Boolean);
  }
  return String(val).split(',').map(item => item.trim()).filter(Boolean);
};

/** 关联显示列：优先字段配置的显示列，其次通用名称列 */
const getRelateShowColumn = (columnName) => {
  const meta = relateMeta[columnName] || {};
  if (meta.showColumnName) return meta.showColumnName;
  const field = relateFieldMap[columnName];
  return field && field.componentType === 'relate-user' ? 'user_name' : 'name';
};

/** 关联搜索列：取字段配置的搜索列；相关用户未配置时用账号列，其余未配置时不做关键字过滤（避免拼出不存在的列） */
const getRelateSearchColumn = (columnName) => {
  const meta = relateMeta[columnName] || {};
  if (meta.searchColumn) return meta.searchColumn;
  const field = relateFieldMap[columnName];
  return field && field.componentType === 'relate-user' ? 'user_name' : '';
};

const getRelateRowName = (row, columnName) => {
  if (!row) return '';
  const showKey = getRelateShowColumn(columnName || relatePicker.columnName);
  const keys = [showKey, 'name', 'title', 'nickName', 'nick_name', 'label', 'userName', 'user_name', 'code'];
  for (const key of keys) {
    if (key && row[key] !== undefined && row[key] !== null && row[key] !== '') return row[key];
  }
  return row.id ? '数据#' + row.id : '';
};

/** 关联副标题：取关联表列表列中除显示列外的首个简单值（相关用户默认显示昵称） */
const getRelateSubLabel = (row, columnName) => {
  if (!row) return '';
  const meta = relateMeta[columnName] || {};
  const field = relateFieldMap[columnName];
  const subKey = meta.subColumn || (field && field.componentType === 'relate-user' ? 'nick_name' : '');
  if (!subKey || subKey === getRelateShowColumn(columnName)) return '';
  const val = row[subKey];
  if (val === null || val === undefined || val === '' || typeof val === 'object') return '';
  const text = String(val);
  return text === String(getRelateRowName(row, columnName)) ? '' : text;
};

/** 弹层已选项（用于多选已选标签展示） */
const getRelateSelectedList = () => {
  const columnName = relatePicker.columnName;
  const list = relateDisplay[columnName] || [];
  return relatePicker.selected.map(id => {
    const found = list.find(item => String(item.id) === String(id));
    return { id, name: found ? found.name : String(id) };
  });
};

/** 取消已选（仅从待确认集合移除，点确定后生效） */
const removeRelateSelected = (id) => {
  relatePicker.selected = relatePicker.selected.filter(item => String(item) !== String(id));
};

/** 关联字段回显名称（多选以顿号连接） */
const getRelateLabel = (columnName) => {
  const ids = parseRelateIds(form[columnName]);
  if (ids.length === 0) return '';
  const list = relateDisplay[columnName] || [];
  return ids.map(id => {
    const found = list.find(item => String(item.id) === String(id));
    return found ? found.name : id;
  }).join('、');
};

/** 加载关联字段配置（显示列 / 是否多选），与电脑端 RelatedField 一致 */
const loadRelateMeta = async () => {
  await Promise.all(RELATE_FIELDS.map(async field => {
    try {
      const config = await metadataStore.getFieldConfig(tableName, field.columnName, appId);
      if (config) {
        const firstSearch = config.searchColumns && config.searchColumns[0];
        const dialogType = config.dialogType || 'select';
        const multipleDialog = dialogType === 'multiple' || dialogType === 'part_fill' || dialogType === 'partial_fill';
        const isRelateUser = field.componentType === 'relate-user';
        const showColumnName = config.showColumnName || (isRelateUser ? 'user_name' : 'name');
        const skipSubColumns = [showColumnName, 'create_time', 'update_time', 'create_by', 'update_by', 'del_flag'];
        const listCols = (config.listColumns || []).filter(item => item && item.columnName && item.columnName !== 'id'
          && !skipSubColumns.includes(item.columnName) && !/file|image|img|upload|photo|avatar/i.test(item.columnName));
        const subCol = listCols[0];
        const limit = Number(config.selectLimit) || field.limit || 0;
        relateMeta[field.columnName] = {
          showColumnName,
          subColumn: subCol ? subCol.columnName : (isRelateUser ? 'nick_name' : ''),
          searchColumn: (firstSearch && firstSearch.columnName) || showColumnName,
          relate: config.relate || field.table,
          limit,
          multiple: limit > 1 || multipleDialog || field.multiple
        };
      }
    } catch (e) {
      // 配置缺失时回退生成时的列元数据
    }
  }));
};

/** 关联字段回显：按 id 批量拉取关联表数据补全名称 */
const loadRelateDisplay = async () => {
  await Promise.all(RELATE_FIELDS.map(async field => {
    const ids = parseRelateIds(form[field.columnName]);
    if (ids.length === 0) {
      relateDisplay[field.columnName] = [];
      return;
    }
    const meta = relateMeta[field.columnName] || {};
    const relateTable = meta.relate || field.table;
    try {
      const res = await request({
        url: '/lowCode/data/' + relateTable + '/list',
        method: 'get',
        params: { ids: ids.join(','), pageNum: 1, pageSize: ids.length }
      });
      const rows = (res && res.rows) || [];
      relateDisplay[field.columnName] = rows.map(row => ({ id: row.id, name: getRelateRowName(row, field.columnName) }));
    } catch (e) {
      relateDisplay[field.columnName] = [];
    }
  }));
};

const isRelateSelected = (row) => relatePicker.selected.some(id => String(id) === String(row.id));

const currentRelateHasValue = () => parseRelateIds(form[relatePicker.columnName]).length > 0;

const openRelate = (columnName) => {
  const field = relateFieldMap[columnName];
  if (!field) return;
  const meta = relateMeta[columnName] || {};
  relatePicker.columnName = columnName;
  relatePicker.title = field.title;
  relatePicker.multiple = meta.multiple === true || field.multiple;
  relatePicker.limit = meta.limit || field.limit || 0;
  relatePicker.keyword = '';
  relatePicker.rows = [];
  relatePicker.pageNum = 1;
  relatePicker.finished = false;
  relatePicker.loading = true;
  relatePicker.selected = parseRelateIds(form[columnName]);
  relatePicker.show = true;
  loadRelatePage();
};

/** 关联数据分页加载（滚动到底部由 van-list 触发） */
const loadRelatePage = async () => {
  if (relatePicker.finished) {
    relatePicker.loading = false;
    return;
  }
  const field = relateFieldMap[relatePicker.columnName];
  if (!field) {
    relatePicker.loading = false;
    return;
  }
  try {
    const params = { pageNum: relatePicker.pageNum, pageSize: relatePicker.pageSize };
    if (field.relateSearch) params.relate_search = field.relateSearch;
    const searchColumn = getRelateSearchColumn(relatePicker.columnName);
    if (relatePicker.keyword && searchColumn) params[searchColumn] = relatePicker.keyword;
    const relateTable = (relateMeta[relatePicker.columnName] || {}).relate || field.table;
    const res = await request({
      url: '/lowCode/data/' + relateTable + '/relateList',
      method: 'get',
      params
    });
    const rows = (res && res.rows) || [];
    relatePicker.rows = relatePicker.pageNum === 1 ? rows : relatePicker.rows.concat(rows);
    relatePicker.pageNum += 1;
    if (rows.length < relatePicker.pageSize) relatePicker.finished = true;
  } catch (e) {
    relatePicker.finished = true;
  } finally {
    relatePicker.loading = false;
  }
};

let relateSearchTimer = null;
const onRelateKeywordChange = () => {
  if (relateSearchTimer) clearTimeout(relateSearchTimer);
  relateSearchTimer = setTimeout(() => {
    relatePicker.pageNum = 1;
    relatePicker.rows = [];
    relatePicker.finished = false;
    relatePicker.loading = true;
    loadRelatePage();
  }, 300);
};

/** 已选项名称同步（多选跨页勾选时保持回显） */
const applyRelateDisplay = (rows) => {
  const columnName = relatePicker.columnName;
  const list = (relateDisplay[columnName] || []).slice();
  rows.forEach(row => {
    const idx = list.findIndex(item => String(item.id) === String(row.id));
    const item = { id: row.id, name: getRelateRowName(row, columnName) };
    if (idx > -1) list.splice(idx, 1, item);
    else list.push(item);
  });
  relateDisplay[columnName] = list;
};

const toggleRelateRow = (row) => {
  const id = String(row.id);
  if (relatePicker.multiple) {
    const idx = relatePicker.selected.findIndex(item => String(item) === id);
    if (idx > -1) {
      relatePicker.selected.splice(idx, 1);
    } else {
      if (relatePicker.limit > 0 && relatePicker.selected.length >= relatePicker.limit) {
        vant.showToast('最多选择' + relatePicker.limit + '项');
        return;
      }
      relatePicker.selected.push(id);
      applyRelateDisplay([row]);
    }
    return;
  }
  form[relatePicker.columnName] = row.id;
  relateDisplay[relatePicker.columnName] = [{ id: row.id, name: getRelateRowName(row) }];
  relatePicker.show = false;
};

const confirmRelate = () => {
  form[relatePicker.columnName] = relatePicker.selected.slice();
  relatePicker.show = false;
};

const clearRelateValue = () => {
  const columnName = relatePicker.columnName;
  form[columnName] = relatePicker.multiple ? [] : null;
  relateDisplay[columnName] = [];
  relatePicker.selected = [];
  relatePicker.show = false;
};
` : '';

  // 详情回显：多选字段逗号串转数组，再按 id 批量拉取名称
  const relateNormalizeLogic = relateCols.length > 0 ? `
    RELATE_FIELDS.forEach(field => {
      const meta = relateMeta[field.columnName] || {};
      if (meta.multiple === true || field.multiple) {
        form[field.columnName] = parseRelateIds(form[field.columnName]);
      }
    });
    await loadRelateDisplay();` : '';

  // onMounted 阶段预先加载关联字段配置（显示列 / 是否多选）
  const relateMetaInit = relateCols.length > 0 ? `
  await loadRelateMeta();` : '';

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
${relateScript}

onMounted(async () => {
  await loadModelPermission();
  loadOptions();${relateMetaInit}
  if (currentId.value && currentMode.value !== 'add') {
    loadDetail();
  }
});

${deptTreeHelper}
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
    Object.assign(form, row);${relateNormalizeLogic}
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

function genStyle(table, columns) {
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
  // 关联型字段：底部选择弹层样式（仅存在关联字段时输出）
  const relateStyleCss = (columns || []).some(isRelateField) ? `/* 关联型字段：选择弹层（移动端美化） */
.relate-picker-popup {
  overflow: hidden;
}
.relate-picker {
  display: flex;
  flex-direction: column;
  height: 78vh;
  background: #fff;
}
.relate-picker-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  padding: 18px 16px 6px;
}
.relate-picker-heading {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.relate-picker-title {
  font-size: 17px;
  font-weight: 600;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.relate-picker-count {
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: 999px;
  background: #eef4ff;
  color: #1989fa;
  font-size: 12px;
  line-height: 18px;
}
.relate-picker-close {
  flex-shrink: 0;
  padding: 4px;
  margin-right: -4px;
  font-size: 18px;
  color: #969799;
}
.relate-picker-search {
  flex-shrink: 0;
  padding: 0 8px;
}
.relate-picker-search :deep(.van-search) {
  padding: 8px;
}
.relate-picker-search :deep(.van-search__content) {
  background: #f5f6f8;
}
.relate-picker-chips {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
  padding: 2px 16px 10px;
  overflow-x: auto;
  scrollbar-width: none;
}
.relate-picker-chips::-webkit-scrollbar {
  display: none;
}
.relate-picker-chip {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
  max-width: 60%;
  padding: 5px 8px 5px 10px;
  border-radius: 999px;
  background: #eef4ff;
  color: #1989fa;
}
.relate-picker-chip-text {
  max-width: 160px;
  font-size: 12px;
  line-height: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.relate-picker-chip-close {
  margin-left: 4px;
  font-size: 12px;
}
.relate-picker-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  border-top: 1px solid #f2f3f5;
}
.relate-picker-item {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 13px 16px;
  border-bottom: 1px solid #f5f6f8;
}
.relate-picker-item:active {
  background: #f7f8fa;
}
.relate-picker-item.active {
  background: #f2f8ff;
}
.relate-picker-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  bottom: 10px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: #1989fa;
}
.relate-picker-item-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
  margin-right: 12px;
}
.relate-picker-name {
  font-size: 15px;
  line-height: 21px;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.relate-picker-sub {
  font-size: 12px;
  line-height: 17px;
  color: #969799;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.relate-picker-check {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 22px;
  height: 22px;
  border: 1px solid #dcdee0;
  border-radius: 50%;
  color: #fff;
  font-size: 13px;
  transition: all 0.2s;
}
.relate-picker-check.checked {
  border-color: #1989fa;
  background: #1989fa;
}
.relate-picker-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  border-top: 1px solid #f2f3f5;
  background: #fff;
}
.relate-picker-btn {
  flex: 1;
  height: 40px;
  font-size: 15px;
}
.relate-picker-btn-clear {
  flex: 0 0 auto;
  min-width: 72px;
  color: #646566;
  border-color: #dcdee0;
  background: #f7f8fa;
}
` : '';
  return `<style scoped>
${formStyleCss}${relateStyleCss}.mobile-form-container {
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
    genStyle(table, columns)
  ].join('\n\n');
}