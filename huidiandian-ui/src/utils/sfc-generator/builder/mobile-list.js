import { REMOTE_DATA_COMPONENTS, isTextOptionType, buildTextOptionsAssign, findLeftTreeColumn } from '../config';

const IMAGE_COMPONENTS = ['image-upload', 'video'];

/** 下划线列名转 PascalCase（用于生成 picker 状态名） */
function pascal(name) {
  return String(name || '').replace(/(^|_)(\w)/g, (m, p1, p2) => p2.toUpperCase());
}

/** 右侧高级查询抽屉内的查询控件（vant 4：picker/date-picker 需由 popup 承载） */
function genAdvancedFieldsHtml(cols) {
  return cols.map(c => {
    const cap = pascal(c.columnName);
    if (c.componentType && c.componentType.includes('-range')) {
      return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <div class="ml-adv-range">
            <van-field :model-value="queryParams.${c.columnName}_begin" readonly is-link placeholder="开始日期" @click="show${cap}Begin = true" />
            <span class="ml-adv-sep">至</span>
            <van-field :model-value="queryParams.${c.columnName}_end" readonly is-link placeholder="结束日期" @click="show${cap}End = true" />
          </div>
        </div>
        <van-popup v-model:show="show${cap}Begin" position="bottom" round>
          <van-date-picker v-model="dateVal${cap}Begin" title="选择开始日期" @confirm="(val) => { queryParams.${c.columnName}_begin = val.selectedValues.join('-'); show${cap}Begin = false; }" @cancel="show${cap}Begin = false" />
        </van-popup>
        <van-popup v-model:show="show${cap}End" position="bottom" round>
          <van-date-picker v-model="dateVal${cap}End" title="选择结束日期" @confirm="(val) => { queryParams.${c.columnName}_end = val.selectedValues.join('-'); show${cap}End = false; }" @cancel="show${cap}End = false" />
        </van-popup>`;
    }
    if (c.componentType === 'date-picker' || (c.componentType && c.componentType.includes('date'))) {
      return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <van-field :model-value="queryParams.${c.columnName}" readonly is-link placeholder="请选择${c.columnComment}" @click="show${cap}Date = true" />
        </div>
        <van-popup v-model:show="show${cap}Date" position="bottom" round>
          <van-date-picker v-model="dateVal${cap}" :title="'选择${c.columnComment}'" @confirm="(val) => { queryParams.${c.columnName} = val.selectedValues.join('-'); show${cap}Date = false; }" @cancel="show${cap}Date = false" />
        </van-popup>`;
    }
    if (REMOTE_DATA_COMPONENTS.includes(c.componentType)) {
      return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <van-field :model-value="getLabel(${c.columnName}Options, queryParams.${c.columnName})" readonly is-link placeholder="请选择${c.columnComment}" @click="show${cap}Picker = true" />
        </div>
        <van-popup v-model:show="show${cap}Picker" position="bottom" round>
          <van-picker :columns="pickerColumns${cap}" :title="'选择${c.columnComment}'" @confirm="(val) => { queryParams.${c.columnName} = val.selectedValues[0]; show${cap}Picker = false; }" @cancel="show${cap}Picker = false" />
        </van-popup>`;
    }
    return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <van-field v-model="queryParams.${c.columnName}" placeholder="请输入${c.columnComment}" />
        </div>`;
  }).join('\n');
}

function genTemplate(table, columns, ctx) {
  const { isFlow, mainCol, labelCols, queryCol, treeCol, advancedCols, isImageText, isGallery } = ctx;

  const labelHtml = labelCols.map(col => {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      return `            <div class="custom-label">${col.columnComment}: {{ getLabel(${col.columnName}Options, item.${col.columnName}) || '无' }}</div>`;
    } else if (col.componentType === 'image-upload') {
      return `            <div class="custom-label">
              <div style="display:flex; align-items:center;">
                <span style="margin-right:8px">${col.columnComment}:</span>
                <div v-if="item.${col.columnName}">
                  <van-image v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" :src="getPreviewUrl(file)" width="35" height="35" radius="4" style="margin-right: 5px;" />
                </div>
                <span v-else>无</span>
              </div>
            </div>`;
    } else if (col.componentType === 'upload') {
      return `            <div class="custom-label">
              ${col.columnComment}: 
              <template v-if="item.${col.columnName}">
                <span v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" style="margin-right:8px; font-size:12px; color:#1989fa;">{{ file.name || '附件' }}</span>
              </template>
              <span v-else>无</span>
            </div>`;
    } else if (col.componentType === 'city-select' || col.componentType === 'input-relate') {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>`;
    } else if (col.componentType === 'switch') {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} ? '是' : '否' }}</div>`;
    } else {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>`;
    }
  }).join('\n');

  const fallbackLabel = labelCols.length === 0 ? `            <div class="custom-label">ID: {{ item.id }}</div>` : '';
  const infoHtml = [labelHtml, fallbackLabel].filter(Boolean).join('\n');

  const flowButtonHtml = isFlow 
    ? `              <van-button v-if="modelPerm.canEdit === 1 && (item.audit_status == '0' || !item.audit_status)" size="mini" type="success" plain @click="handleSubmit(item)">提交审核</van-button>\n`
    : '';

  // 顶部工具条按钮（分类 / 筛选）
  const treeButtonHtml = treeCol ? `
      <div class="ml-topbar-btn" @click="catDrawerVisible = true">
        <van-icon name="apps-o" />
        <span>分类</span>
      </div>` : '';
  const advButtonHtml = advancedCols.length ? `
      <div class="ml-topbar-btn" @click="advDrawerVisible = true">
        <van-icon name="filter-o" />
        <span>筛选</span>
      </div>` : '';

  // 左侧分类抽屉
  const catDrawerHtml = treeCol ? `
    <!-- 左侧分类抽屉 -->
    <van-popup v-model:show="catDrawerVisible" position="left" :style="{ width: '78%', height: '100%' }">
      <div class="ml-drawer-head">
        <span>分类筛选</span>
        <van-icon name="cross" @click="catDrawerVisible = false" />
      </div>
      <div class="ml-cat-list">
        <div class="ml-cat-item" :class="{ active: queryParams.${treeCol.columnName} === '' }" @click="selectCat('')">全部</div>
        <div v-for="cat in flatTreeOptions" :key="cat.id" class="ml-cat-item" :class="{ active: String(queryParams.${treeCol.columnName}) === String(cat.id) }" :style="{ paddingLeft: (14 + cat._depth * 16) + 'px' }" @click="selectCat(cat.id)">{{ cat.label }}</div>
        <div v-if="!flatTreeOptions.length" class="ml-cat-empty">暂无分类数据</div>
      </div>
    </van-popup>` : '';

  // 右侧高级查询抽屉
  const advDrawerHtml = advancedCols.length ? `
    <!-- 右侧高级查询抽屉 -->
    <van-popup v-model:show="advDrawerVisible" position="right" :style="{ width: '86%', height: '100%' }">
      <div class="ml-drawer-head">
        <span>高级查询</span>
        <van-icon name="cross" @click="advDrawerVisible = false" />
      </div>
      <div class="ml-adv-body">
${genAdvancedFieldsHtml(advancedCols)}
        <div class="ml-adv-actions">
          <van-button block plain @click="resetAdvanced">重置</van-button>
          <van-button block type="primary" @click="applyAdvanced">查询</van-button>
        </div>
      </div>
    </van-popup>` : '';

  // 标题区：图文模式为「左图位 + 右题文」，画廊模式为「全宽封面 + 下方题文」，否则纯标题
  const titleHtml = isImageText ? `            <div class="ml-card-row">
              <div class="ml-thumb">
                <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-thumb-img">
                  <template #error>
                    <div class="ml-thumb-ph" :style="{ background: thumbGradient(item) }">
                      <van-icon :name="thumbIcon(item)" class="ml-thumb-ph-icon" />
                    </div>
                  </template>
                </van-image>
                <div v-else class="ml-thumb-ph" :style="{ background: thumbGradient(item) }">
                  <van-icon :name="thumbIcon(item)" class="ml-thumb-ph-icon" />
                </div>
              </div>
              <div class="ml-card-main">
                <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>
${infoHtml}
              </div>
            </div>` : isGallery ? `            <div class="ml-gallery-card">
              <div class="ml-gallery-cover">
                <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-gallery-cover-img">
                  <template #error>
                    <div class="ml-gallery-cover-ph" :style="{ background: thumbGradient(item) }">
                      <van-icon :name="thumbIcon(item)" class="ml-gallery-cover-ph-icon" />
                    </div>
                  </template>
                </van-image>
                <div v-else class="ml-gallery-cover-ph" :style="{ background: thumbGradient(item) }">
                  <van-icon :name="thumbIcon(item)" class="ml-gallery-cover-ph-icon" />
                </div>
              </div>
              <div class="ml-gallery-body">
                <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>
${infoHtml}
              </div>
            </div>` : `            <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>`;

  const labelSlotHtml = (isImageText || isGallery) ? '' : `          <template #label>
${infoHtml}
          </template>
`;

  return `<template>
  <div class="mobile-list-container">
    <div class="ml-topbar">
      <van-search v-model="queryParams.${queryCol.columnName}" placeholder="请输入${queryCol.columnComment}" @search="onSearch" />${treeButtonHtml}${advButtonHtml}
    </div>
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多了" @load="onLoad">
        <van-cell v-for="item in dataList" :key="item.id" class="list-item" @click="handleView(item)">
          <template #title>
${titleHtml}
          </template>
${labelSlotHtml}          <template #value>
            <div class="item-ops" @click.stop>
              <van-button v-if="modelPerm.canEdit === 1" size="mini" type="primary" plain @click="handleUpdate(item)">修改</van-button>
              <van-button v-if="modelPerm.canDelete === 1" size="mini" type="danger" plain @click="handleDelete(item)">删除</van-button>
${flowButtonHtml}            </div>
          </template>
        </van-cell>
      </van-list>
    </van-pull-refresh>
    
    <van-button v-if="modelPerm.canAdd === 1" icon="plus" type="primary" round class="add-btn" @click="handleAdd" />
${catDrawerHtml}${advDrawerHtml}

    <!-- 侧边栏表单 -->
    <van-popup v-model:show="showDetail" position="right" closeable :style="{ width: '100%', height: '100%' }">
      <dynamic-renderer v-if="showDetail" :path="getFormPath()" :id="currentId" :mode="formMode" @success="handleSuccess" @cancel="showDetail = false" />
    </van-popup>
    <!-- 确认弹窗 -->
    <van-dialog 
      v-model:show="confirmVisible" 
      title="提示" 
      :message="confirmMsg" 
      show-cancel-button 
      @confirm="onConfirmAction" 
    />
  </div>
</template>`;
}

function genScript(table, columns, ctx) {
  const { isFlow, queryCol, treeCol, advancedCols, isImageText, isGallery, imgColName, mainCol } = ctx;

  const optionsInit = columns
    .filter(col => REMOTE_DATA_COMPONENTS.includes(col.componentType))
    .map(col => `const ${col.columnName}Options = ref([]);`)
    .join('\n');

  const optionsLoad = columns
    .filter(col => REMOTE_DATA_COMPONENTS.includes(col.componentType))
    .map(col => {
      if (isTextOptionType(col)) {
        return buildTextOptionsAssign(col);
      }
      return `  metadataStore.getCategoryTree(tableName + '_${col.columnName}', appId).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group'].includes('${col.componentType}')) {
      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${col.columnName}Options.value = data || [];
    }
  });`;
    })
    .join('\n');

  // 查询参数初始化行（顶部搜索 + 树字段 + 高级字段）
  const queryInitLines = [`  ${queryCol.columnName}: '',`];
  if (treeCol && treeCol.columnName !== queryCol.columnName) {
    queryInitLines.push(`  ${treeCol.columnName}: '',`);
  }
  advancedCols.forEach(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      queryInitLines.push(`  ${c.columnName}_begin: '',`);
      queryInitLines.push(`  ${c.columnName}_end: '',`);
    } else {
      queryInitLines.push(`  ${c.columnName}: '',`);
    }
  });

  // 请求参数收集（空值不下发，范围字段拼为 begin,end）
  const collectLines = [];
  collectLines.push(`  if (queryParams.${queryCol.columnName} !== '' && queryParams.${queryCol.columnName} != null) params.${queryCol.columnName} = queryParams.${queryCol.columnName};`);
  if (treeCol && treeCol.columnName !== queryCol.columnName) {
    collectLines.push(`  if (queryParams.${treeCol.columnName} !== '' && queryParams.${treeCol.columnName} != null) params.${treeCol.columnName} = queryParams.${treeCol.columnName};`);
  }
  advancedCols.forEach(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      collectLines.push(`  if (queryParams.${c.columnName}_begin || queryParams.${c.columnName}_end) params.${c.columnName} = [queryParams.${c.columnName}_begin, queryParams.${c.columnName}_end].join(',');`);
    } else {
      collectLines.push(`  if (queryParams.${c.columnName} !== '' && queryParams.${c.columnName} != null) params.${c.columnName} = queryParams.${c.columnName};`);
    }
  });

  // 高级查询重置
  const advResetLines = advancedCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `  queryParams.${c.columnName}_begin = '';\n  queryParams.${c.columnName}_end = '';`;
    }
    return `  queryParams.${c.columnName} = '';`;
  }).join('\n');

  // 高级查询弹层状态（picker / 日期）
  const advStateDecls = advancedCols.map(c => {
    const cap = pascal(c.columnName);
    if (c.componentType && c.componentType.includes('-range')) {
      return `const show${cap}Begin = ref(false);
const show${cap}End = ref(false);
const dateVal${cap}Begin = ref(todayArr());
const dateVal${cap}End = ref(todayArr());`;
    }
    if (c.componentType === 'date-picker' || (c.componentType && c.componentType.includes('date'))) {
      return `const show${cap}Date = ref(false);
const dateVal${cap} = ref(todayArr());`;
    }
    if (REMOTE_DATA_COMPONENTS.includes(c.componentType)) {
      return `const show${cap}Picker = ref(false);
const pickerColumns${cap} = computed(() => flattenOptions(${c.columnName}Options.value).map(o => ({ text: o.label, value: o.id })));`;
    }
    return '';
  }).filter(Boolean).join('\n');

  // 左树抽屉逻辑
  const treeLogic = treeCol ? `
const catDrawerVisible = ref(false);
const flatTreeOptions = computed(() => flattenOptions(${treeCol.columnName}Options.value));
const selectCat = (id) => {
  queryParams.${treeCol.columnName} = id;
  catDrawerVisible.value = false;
  onRefresh();
};` : '';

  // 高级查询抽屉逻辑
  const advLogic = advancedCols.length ? `
const advDrawerVisible = ref(false);
${advStateDecls}
const applyAdvanced = () => {
  advDrawerVisible.value = false;
  onRefresh();
};
const resetAdvanced = () => {
${advResetLines}
};` : '';

  // 是否有日期类高级字段（决定是否生成 todayArr）
  const hasDateAdv = advancedCols.some(c => c.componentType && c.componentType.includes('date'));

  // 图文/画廊模式：图片提取 + 渐变占位
  const getFirstImageFn = imgColName
    ? `const getFirstImage = (item) => {
  const files = parseFiles(item.${imgColName});
  return files.length ? getPreviewUrl(files[0]) : '';
};`
    : `const getFirstImage = () => '';`;
  const imageTextLogic = (isImageText || isGallery) ? `
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',
  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',
  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'
];
const THUMB_ICONS = ['photo-o', 'records', 'description', 'notes-o', 'orders-o', 'flag-o', 'star-o', 'fire-o'];
function hashIdx(str) {
  let h = 0;
  const s = String(str == null ? '' : str);
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;
  return h % GRADIENTS.length;
}
const thumbGradient = (item) => GRADIENTS[hashIdx(item.${mainCol.columnName} || item.id)];
const thumbIcon = (item) => THUMB_ICONS[hashIdx(item.${mainCol.columnName} || item.id) % THUMB_ICONS.length];
${getFirstImageFn}` : '';

  const flowFinishedCheck = isFlow
    ? `      if (dataList.value.length >= res.total) finished.value = true;`
    : `      if (dataList.value.length >= (res.total || 0)) finished.value = true;`;

  const flowSubmitLogic = isFlow
    ? `const handleSubmit = (item) => {
  confirmMsg.value = '确认提交审核吗？';
  confirmAction.value = async () => {
    const res = await request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: ${table.id}, recordId: item.id } });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('提交成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};` : '';

  return `<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue';
import * as vant from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { getToken } from '@/utils/auth';
import DynamicRenderer from '@/components/lowCode/DynamicRenderer';

const metadataStore = useMetadataStore();
const dataList = ref([]);
const loading = ref(false);
const finished = ref(false);
const refreshing = ref(false);
const queryParams = reactive({
${queryInitLines.join('\n')}
  pageNum: 1,
  pageSize: 20
});

// 通用工具：把树形选项展平（分类抽屉 / 选择器共用）
const flattenOptions = (list, depth) => {
  const out = [];
  (list || []).forEach(n => {
    out.push({ id: n.id, label: n.name || n.label || n.id, _depth: depth || 0 });
    if (n.children && n.children.length) out.push(...flattenOptions(n.children, (depth || 0) + 1));
  });
  return out;
};
${hasDateAdv ? `const todayArr = () => {
  const d = new Date();
  return [String(d.getFullYear()), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')];
};` : ''}

${optionsInit}

const showDetail = ref(false);
const currentId = ref(null);
const formMode = ref('view');

const tableName = '${table.tableName}';
const modelId = '${table.id}';
// 默认无权，权限加载完成后再显示按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canView: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      Object.keys(modelPerm).forEach((key) => {
        if (key === 'loaded') return;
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
  } finally {
    modelPerm.loaded = true;
  }
};

const confirmVisible = ref(false);
const confirmMsg = ref('');
const confirmAction = ref(null);

onMounted(async () => {
  const appId = sessionStorage.getItem('App-Id');
${optionsLoad}
  await loadModelPermission();
  onRefresh();
});

/** 收集请求参数：空值不下发，范围字段拼为 begin,end */
const buildQueryParams = () => {
  const params = { pageNum: queryParams.pageNum, pageSize: queryParams.pageSize };
${collectLines.join('\n')}
  return params;
};

const onLoad = async () => {
  loading.value = true;
  if (queryParams.pageNum === 1) {
    dataList.value = [];
    refreshing.value = false;
  }
  try {
    const res = await request({ url: \`/lowCode/data/\${tableName}/list\`, method: 'get', params: buildQueryParams() });
    if (res.code === 200) {
      dataList.value.push(...res.rows);
${flowFinishedCheck}
      queryParams.pageNum++;
    }
  } finally {
    loading.value = false;
  }
};

const onSearch = () => {
  onRefresh();
};

const onRefresh = () => {
  // 已有请求在加载中（如首次 van-list 自动加载）时跳过，避免并发重复请求
  if (loading.value) {
    refreshing.value = false;
    return;
  }
  queryParams.pageNum = 1;
  finished.value = false;
  loading.value = true;
  onLoad();
};
${treeLogic}
${advLogic}
${imageTextLogic}

const handleAdd = () => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    vant.showToast('没有新增权限');
    return;
  }
  currentId.value = null;
  formMode.value = 'add';
  showDetail.value = true;
};

const handleView = (item) => {
  if (!modelPerm.loaded || modelPerm.canView !== 1) {
    vant.showToast('没有查看详情权限');
    return;
  }
  currentId.value = item.id;
  formMode.value = 'view';
  showDetail.value = true;
};

const handleUpdate = (item) => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    vant.showToast('没有修改权限');
    return;
  }
  currentId.value = item.id;
  formMode.value = 'edit';
  showDetail.value = true;
};

const handleDelete = (item) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    vant.showToast('没有删除权限');
    return;
  }
  confirmMsg.value = '确定要删除该数据吗？';
  confirmAction.value = async () => {
    const res = await request({ url: \`/lowCode/data/\${tableName}/\${item.id}\`, method: 'delete' });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('删除成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};

${flowSubmitLogic}

const onConfirmAction = () => {
  if (confirmAction.value) confirmAction.value();
};

const handleSuccess = () => {
  showDetail.value = false;
  onRefresh();
};

const getFormPath = () => {
  const path = \`/dynamic/\${tableName}/form\`;
  const appId = sessionStorage.getItem('App-Id');
  const base = appId ? \`/app/\${appId}\` : '';
  return \`\${base}/mobile\${path}\`;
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

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || file.value || (typeof file === 'string' ? file : null);
  if (file.url && file.url.startsWith('http')) return file.url;
  // 后端返回的 url 是预览页地址（viewer 页），不能直接作图片 src，优先用文件 ID 拼媒体流地址
  let url = id ? \`/lowCode/file/preview?id=\${id}\` : (file.url || '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  return url;
};

const parseFiles = (val) => {
  if (!val) return [];
  let list = [];
  if (typeof val === 'string') {
    if (val.startsWith('[')) {
      try { list = JSON.parse(val); } catch (e) { list = []; }
    } else {
      list = val.split(',').filter(Boolean).map(i => ({ id: i }));
    }
  } else {
    list = Array.isArray(val) ? val : [val];
  }
  return list.map(i => (typeof i === 'object' ? i : { id: i }));
};
</script>`;
}

function genStyle() {
  return `<style scoped>
.mobile-list-container {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 80px;
}
.list-item {
  position: relative;
  margin-bottom: 8px;
  /* 底部预留悬浮操作行，按钮浮于卡片右下角、不占内容横向空间 */
  padding-bottom: 44px;
  min-height: 92px;
}
.custom-title {
  display: block;
  font-weight: 500;
  font-size: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* flex 子项默认 min-width:auto 会被 nowrap 标题撑破容器，置 0 使省略号生效 */
.list-item :deep(.van-cell__title) {
  min-width: 0;
}
.custom-label {
  color: #969799;
  font-size: 13px;
  margin-top: 4px;
}
/* 操作按钮悬浮于卡片右下角：脱离文档流、不占内容横向空间（原左右两栏布局标题仅剩半屏） */
.list-item :deep(.van-cell__value) {
  position: absolute;
  right: 12px;
  bottom: 6px;
  top: auto;
  min-width: 0;
}
.item-ops {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}
.add-btn {
  position: fixed !important;
  right: 20px !important;
  left: auto !important;
  bottom: 100px !important;
  width: 56px !important;
  height: 56px !important;
  border-radius: 50% !important;
  padding: 0 !important;
  background: linear-gradient(135deg, #1989fa, #0570e1) !important;
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.4) !important;
  border: none !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  z-index: 2000 !important;
  cursor: pointer;
  transition: transform 0.2s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}
.add-btn:active {
  transform: scale(0.9);
  opacity: 0.9;
}
.add-btn :deep(.van-icon),
.add-btn :deep(.van-button__icon) {
  font-size: 28px !important;
  color: #ffffff !important;
  font-weight: bold !important;
}
/* 顶部工具条（搜索框 + 分类/筛选按钮） */
.ml-topbar {
  display: flex;
  align-items: center;
  background: #fff;
}
.ml-topbar :deep(.van-search) {
  flex: 1;
  min-width: 0;
}
.ml-topbar-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 4px 12px 4px 0;
  color: #646566;
  font-size: 11px;
  flex-shrink: 0;
}
.ml-topbar-btn .van-icon {
  font-size: 20px;
}
/* 抽屉头部 */
.ml-drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  font-size: 16px;
  font-weight: 600;
  color: #323233;
  border-bottom: 1px solid #f2f3f5;
}
/* 左侧分类抽屉 */
.ml-cat-list {
  padding: 8px 0;
  overflow-y: auto;
  height: calc(100% - 57px);
  box-sizing: border-box;
}
.ml-cat-item {
  padding: 12px 14px;
  font-size: 14px;
  color: #323233;
}
.ml-cat-item.active {
  color: #1989fa;
  font-weight: 600;
  background: #f0f7ff;
}
.ml-cat-empty {
  padding: 40px 0;
  text-align: center;
  color: #969799;
  font-size: 13px;
}
/* 右侧高级查询抽屉 */
.ml-adv-body {
  padding: 12px;
  overflow-y: auto;
  height: calc(100% - 57px);
  box-sizing: border-box;
}
.ml-adv-field {
  margin-bottom: 8px;
}
.ml-adv-label {
  font-size: 13px;
  color: #646566;
  margin-bottom: 6px;
}
.ml-adv-range {
  display: flex;
  align-items: center;
  gap: 6px;
}
.ml-adv-range :deep(.van-field) {
  flex: 1;
  min-width: 0;
  border-radius: 6px;
}
.ml-adv-sep {
  color: #969799;
  font-size: 12px;
  flex-shrink: 0;
}
.ml-adv-actions {
  display: flex;
  gap: 10px;
  padding: 12px 0 4px;
}
/* 图文模式：左图右题文 */
.ml-card-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.ml-thumb {
  width: 100px;
  height: 72px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
  background: #eef2f8;
}
.ml-thumb-img {
  width: 100%;
  height: 100%;
  display: block;
}
.ml-thumb-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-thumb-ph-icon {
  font-size: 26px;
  color: rgba(255, 255, 255, 0.85);
}
.ml-card-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
/* 信息行单行展示，超长文本省略，避免撑高卡片 */
.ml-card-main .custom-label {
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 画廊模式：全宽封面 + 下方题文（负 margin 抵消 van-cell 内边距，使封面铺满卡片宽度） */
.ml-gallery-cover {
  width: calc(100% + var(--van-cell-horizontal-padding, 16px) * 2);
  height: 160px;
  margin: calc(var(--van-cell-vertical-padding, 10px) * -1) 0 10px calc(var(--van-cell-horizontal-padding, 16px) * -1);
  overflow: hidden;
  background: #eef2f8;
}
.ml-gallery-cover-img {
  width: 100%;
  height: 100%;
  display: block;
}
.ml-gallery-cover-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-gallery-cover-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-gallery-cover-ph-icon {
  font-size: 40px;
  color: rgba(255, 255, 255, 0.85);
}
</style>`;
}

export function buildMobileListSfcTemplate(table, columns) {
  const bizListCols = columns.filter(c => c.isList === 1 && c.columnCategory === 'business');
  const mainCol = bizListCols[0] || columns[0];
  const labelCols = bizListCols.slice(1, 4);
  const isFlow = table.isWorkflowEnabled === '1';

  // 左树字段（isTree=1 优先，回退首个查询类树字段）
  const treeCol = findLeftTreeColumn(columns);
  const queryCols = columns.filter(c => c.isQuery === 1 && c.columnCategory === 'business');
  // 顶部搜索字段：优先非树字段
  const queryCol = queryCols.find(c => !treeCol || c.columnName !== treeCol.columnName) || queryCols[0] || mainCol;
  // 高级查询字段：排除树字段与顶部搜索字段
  const advancedCols = queryCols.filter(c =>
    (!treeCol || c.columnName !== treeCol.columnName) && c.columnName !== queryCol.columnName
  );

  // 图文模式（listDisplayType==='image-text'）：左侧图片位字段（配置优先，否则首个图片/视频字段）
  // 画廊模式（listDisplayType==='gallery'）：全宽封面 + 下方题文，共用同一图片字段解析
  const isImageText = table.listDisplayType === 'image-text';
  const isGallery = table.listDisplayType === 'gallery';
  const imgCols = columns.filter(c => IMAGE_COMPONENTS.includes(c.componentType));
  const imgCol = (table.displayImageField && imgCols.find(c => c.columnName === table.displayImageField)) || imgCols[0];
  const imgColName = imgCol ? imgCol.columnName : null;

  const ctx = { isFlow, mainCol, labelCols, queryCol, treeCol, advancedCols, isImageText, isGallery, imgColName };

  return [
    genTemplate(table, columns, ctx),
    genScript(table, columns, ctx),
    genStyle()
  ].join('\n\n');
}