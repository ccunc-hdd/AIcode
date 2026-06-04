<template>
  <title>采购申请单 - 档案管理软件公司官网门户网站系统</title>
  <meta name="keywords" content="采购申请单,采购管理,档案管理">
  <meta name="description" content="档案管理软件公司官网门户网站系统的采购申请单管理页面，支持采购申请单的查询、新增、修改、审批、导入导出等操作，实现采购业务全流程管理。">

  <div class="purchase-apply-container">
    <!-- 左侧树形结构区域 -->
    <div class="left-tree-panel">
      <!-- LC_DYNAMIC_START: tree_purchase_type -->
      <div class="tree-header" data-lc-type="tree" data-lc-category-type="lc_cgsqd_category_id" data-lc-desc="采购类型分类树">
        <i class="el-icon-folder-opened"></i>
        <span>采购类型</span>
      </div>
      <el-tree
        ref="treeRef"
        :data="purchaseTypeTree"
        :props="{ label: 'name', children: 'children' }"
        node-key="id"
        highlight-current
        @node-click="handleTreeNodeClick"
        class="purchase-type-tree"
      />
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-content-panel">
      <!-- LC_DYNAMIC_START: query_lc_cgsqd -->
      <el-form :inline="true" :model="queryParams" class="query-form"
               data-lc-type="query" data-lc-desc="采购申请单查询过滤">
        <el-form-item>
          <el-input v-model="queryParams.cgsq_bt" placeholder="请输入申请标题" clearable />
        </el-form-item>
        <el-form-item>
          <el-input v-model="queryParams.sqr" placeholder="请输入申请人" clearable />
        </el-form-item>
        <el-form-item>
          <!-- LC_DYNAMIC_START: options_jxjb -->
          <el-select v-model="queryParams.jxjb" placeholder="请选择紧急级别" clearable
                     data-lc-type="options" data-lc-desc="紧急级别下拉选项">
            <el-option v-for="item in jxjbOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <!-- LC_DYNAMIC_END -->
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <!-- 操作按钮区域 -->
      <div class="action-btn-area">
        <el-button type="primary" @click="handleQuery"><i class="el-icon-search"></i> 查询</el-button>
        <el-button @click="handleReset"><i class="el-icon-refresh"></i> 重置</el-button>
        <el-button @click="showAdvancedQuery = true"><i class="el-icon-s-operation"></i> 高级查询</el-button>
        <el-button type="success" @click="handleAdd"><i class="el-icon-plus"></i> 添加</el-button>
        <el-button type="warning" :disabled="!selectedRow" @click="handleEdit"><i class="el-icon-edit"></i> 修改</el-button>
        <el-button type="info" :disabled="!selectedRow" @click="handleView"><i class="el-icon-view"></i> 查看</el-button>
        <el-button :disabled="!selectedRow" @click="handleCopy"><i class="el-icon-document-copy"></i> 复制</el-button>
        <el-button @click="importDialogVisible = true"><i class="el-icon-upload2"></i> 导入</el-button>
        <el-button @click="handleExport"><i class="el-icon-download"></i> 导出</el-button>
        <el-button type="danger" :disabled="!selectedRow || (selectedRow.shzt !== 'daudit' && selectedRow.shzt !== 'reviewing')" @click="handleApproval()"><i class="el-icon-s-check"></i> 审批</el-button>
        <el-button @click="showBatchDialog = true"><i class="el-icon-s-operation"></i> 批量操作</el-button>
      </div>

      <!-- LC_DYNAMIC_START: table_lc_cgsqd -->
      <el-table
        ref="tableRef"
        :data="dataList"
        stripe
        border
        v-loading="loading"
        style="width: 100%"
        @selection-change="handleSelectionChange"
        data-lc-type="table"
        data-lc-table="lc_cgsqd"
        data-lc-desc="采购申请单分页列表"
      >
        <el-table-column type="selection" width="40" />
        <el-table-column type="index" label="序号" width="50" />
        <el-table-column prop="title" label="申请单号" min-width="180">
          <template #default="scope">
            <el-link type="primary" @click="handleViewByRow(scope.row)">{{ scope.row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="cgsq_bt" label="申请标题" width="120" show-overflow-tooltip />
        <el-table-column prop="category_id" label="采购类型" width="120">
          <template #default="scope">
            {{ getDictLabel(categoryIdOptions, scope.row.category_id) }}
          </template>
        </el-table-column>
        <el-table-column prop="jxjb" label="紧急级别" width="120">
          <template #default="scope">
            <el-tag :type="getUrgencyTagType(scope.row.jxjb)" size="small">
              {{ getDictLabel(jxjbOptions, scope.row.jxjb) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="hjsl" label="合计数量" width="120" />
        <el-table-column prop="hjje" label="合计金额" width="120" />
      </el-table>
      <!-- LC_DYNAMIC_END -->

      <!-- 分页 -->
      <div class="pagination-area">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 添加/修改/查看/复制 表单弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'view' ? '查看采购申请单' : (formMode === 'update' ? '修改采购申请单' : '新增采购申请单')"
      width="90%"
      top="5vh"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="iframe-container">
        <dynamic-renderer
          v-if="dialogVisible"
          :path="getRoutePath(formPagePath)"
          :mode="formMode"
          :id="formId"
          @success="handleFormSuccess"
        />
      </div>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="showAdvancedQuery" title="高级查询" direction="rtl" size="400px">
      <el-form :model="advancedParams" label-width="100px">
        <el-form-item label="申请单号">
          <el-input v-model="advancedParams.title" placeholder="请输入申请单号" />
        </el-form-item>
        <el-form-item label="采购类型">
          <el-select v-model="advancedParams.category_id" placeholder="请选择" style="width:100%">
            <el-option v-for="item in categoryIdOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="申请部门">
          <el-input v-model="advancedParams.sqbm" placeholder="请输入申请部门" />
        </el-form-item>
        <el-form-item label="申请人">
          <el-input v-model="advancedParams.sqr" placeholder="请输入申请人" />
        </el-form-item>
        <el-form-item label="申请日期范围">
          <el-date-picker v-model="advancedParams.sqrq_begin" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width:48%" />
          <span style="width:4%;text-align:center">至</span>
          <el-date-picker v-model="advancedParams.sqrq_end" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width:48%" />
        </el-form-item>
        <el-form-item label="紧急级别">
          <el-select v-model="advancedParams.jxjb" placeholder="请选择" style="width:100%">
            <el-option v-for="item in jxjbOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="advancedParams.shzt" placeholder="请选择" style="width:100%">
            <el-option v-for="item in shztOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAdvancedQuery = false">取消</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog v-model="importDialogVisible" title="导入采购申请单" width="500px" :close-on-click-modal="false">
      <div class="import-area">
        <el-button @click="downloadTemplate" style="margin-bottom:15px">
          <i class="el-icon-download"></i> 下载模板
        </el-button>
        <el-upload
          ref="uploadRef"
          :action="`/lowCode/data/lc_cgsqd/import`"
          :auto-upload="false"
          :on-change="handleImportFileChange"
          :limit="1"
          accept=".xlsx,.xls,.csv"
          drag
        >
          <div class="upload-tip">
            <i class="el-icon-upload"></i>
            <div>拖拽文件到此处或 <em>点击上传</em></div>
            <div class="sub-tip">支持 .xlsx .xls .csv 格式</div>
          </div>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="showBatchDialog" title="批量操作" width="500px" :close-on-click-modal="false">
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%">
            <el-option label="紧急级别" value="jxjb" />
            <el-option label="审核状态" value="shzt" />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="batchForm.scope">
            <el-radio value="selected">所选数据</el-radio>
            <el-radio value="all">全部数据</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="batchForm.field">
          <el-select v-if="batchForm.field === 'jxjb'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="item in jxjbOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <el-select v-else-if="batchForm.field === 'shzt'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="item in shztOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="handleBatchSubmit" :loading="batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, getCurrentInstance } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const total = ref(0);
const dataList = ref([]);
const selectedRows = ref([]);
const selectedRow = ref(null);

const tableName = 'lc_cgsqd';
const detailPagePath = '/dynamic/lc_cgsqd/cgsqdxqy_5220_1';

// 弹窗与表单状态
const dialogVisible = ref(false);
const formModeVal = ref('view');
const formId = ref('');
const formPagePath = ref(detailPagePath);
const formRef = ref(null);

// 树相关
const treeRef = ref(null);
const purchaseTypeTree = ref([]);

// 下拉选项（按物理字段命名）
const categoryIdOptions = ref([]);
const jxjbOptions = ref([]);
const shztOptions = ref([]);
const unitOptions = ref([]);  // 物品明细单位

// 保持旧模板兼容别名
const purchase_typeOptions = categoryIdOptions;
const urgency_levelOptions = jxjbOptions;
const audit_statusOptions = shztOptions;

// 采购单下拉列表
const purchaseOrderList = ref([]);

// 查询参数（物理列名）
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  cgsq_bt: '',
  sqr: '',
  jxjb: '',
  category_id: ''
});

const advancedParams = reactive({
  title: '',
  category_id: '',
  sqbm: '',
  sqr: '',
  sqrq_begin: '',
  sqrq_end: '',
  jxjb: '',
  shzt: ''
});

// 表单对象（物理列名）
const form = reactive({
  id: undefined,
  title: '',
  cgsq_bt: '',
  sqbm: '',
  sqr: '',
  category_id: '',
  jxjb: 'normal',
  shzt: 'daudit',
  sqrq: '',
  yjsj: '',
  yfdd: '',
  summary: '',
  cgyy: '',
  attachment: '',
  bz: '',
  cgd_id: null,
  hjsl: 0,
  hjje: 0,
  item_details: []
});

const rules = {
  cgsq_bt: [{ required: true, message: '请输入申请标题', trigger: 'blur' }],
  sqbm: [{ required: true, message: '请输入申请部门', trigger: 'blur' }],
  sqr: [{ required: true, message: '请输入申请人', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择采购类型', trigger: 'change' }],
  jxjb: [{ required: true, message: '请选择紧急级别', trigger: 'change' }],
  sqrq: [{ required: true, message: '请选择申请日期', trigger: 'change' }]
};

// 高级查询与批量操作弹窗
const showAdvancedQuery = ref(false);
const showBatchDialog = ref(false);
const batchForm = reactive({ field: 'jxjb', scope: 'selected', value: '' });
const batchSubmitting = ref(false);

// 导入相关
const importDialogVisible = ref(false);
const importFile = ref(null);
const importLoading = ref(false);

// Props
const props = defineProps({
  id: [String, Number],
  mode: { type: String }
});

// 计算属性
const recordId = computed(() => props.id || route.query.id || route.params.id || '');
const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'update';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['copy', 'clone'].includes(m)) return 'copy';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  return recordId.value ? 'view' : 'add';
});

// 字典标签工具
function getDictLabel(options, value) {
  const found = options.find(item => item.id === value);
  return found ? found.name : value;
}
function getUrgencyTagType(level) {
  const map = { normal: 'info', urgent: 'warning', expedited: 'danger' };
  return map[level] || 'info';
}

// ========== 字典及分类树加载 ==========
async function loadPurchaseTypeTree() {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_cgsqd_category_id' } });
  const treeData = res.data || res;
  // 转换为树组件需要的格式
  const convert = (nodes) => nodes.map(n => ({ id: n.id, name: n.node_name, children: n.children ? convert(n.children) : [] }));
  purchaseTypeTree.value = [{ id: '', name: '全部采购类型', children: convert(Array.isArray(treeData) ? treeData : []) }];
  // 同时填充采购类型下拉选项（取子节点扁平化）
  const flat = [];
  const flatten = (nodes) => {
    nodes.forEach(n => { flat.push({ id: n.id, name: n.name }); if (n.children) flatten(n.children); });
  };
  flatten(Array.isArray(treeData) ? treeData : []);
  categoryIdOptions.value = flat;
}

async function loadJxjbOptions() {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_cgsqd_jxjb' } });
  const data = res.data || res;
  const list = Array.isArray(data) ? data : (data.rows || []);
  jxjbOptions.value = list.map(item => ({ id: item.id, name: item.name }));
}

async function loadShztOptions() {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_cgsqd_shzt' } });
  const data = res.data || res;
  const list = Array.isArray(data) ? data : (data.rows || []);
  shztOptions.value = list.map(item => ({ id: item.id, name: item.name }));
}

async function loadUnitOptions() {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_wpmx_category_id' } });
  const data = res.data || res;
  const list = Array.isArray(data) ? data : (data.rows || []);
  unitOptions.value = list.map(item => ({ id: item.id, name: item.name }));
}

// 加载采购单外键列表
async function loadPurchaseOrderList() {
  const res = await request.get('/lowCode/data/lc_cgd/list', { params: { pageSize: 999 } });
  purchaseOrderList.value = res.data?.rows || res.data || [];
}

// ========== 列表查询 ==========
async function getList() {
  loading.value = true;
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      cgsq_bt: queryParams.cgsq_bt || undefined,
      sqr: queryParams.sqr || undefined,
      jxjb: queryParams.jxjb || undefined,
      category_id: queryParams.category_id || undefined
    };
    if (advancedParams.title) params.title = advancedParams.title;
    if (advancedParams.category_id) params.category_id = advancedParams.category_id;
    if (advancedParams.sqbm) params.sqbm = advancedParams.sqbm;
    if (advancedParams.sqr) params.sqr = advancedParams.sqr;
    if (advancedParams.jxjb) params.jxjb = advancedParams.jxjb;
    if (advancedParams.shzt) params.shzt = advancedParams.shzt;
    if (advancedParams.sqrq_begin || advancedParams.sqrq_end) {
      params.sqrq = `${advancedParams.sqrq_begin || ''},${advancedParams.sqrq_end || ''}`;
    }
    const res = await request.get(`/lowCode/data/${tableName}/list`, { params });
    const data = res.data || res;
    dataList.value = data.rows || data || [];
    total.value = data.total || dataList.value.length;
  } finally {
    loading.value = false;
  }
}

function resetQuery() {
  queryParams.cgsq_bt = '';
  queryParams.sqr = '';
  queryParams.jxjb = '';
  queryParams.category_id = '';
  Object.assign(advancedParams, {
    title: '', category_id: '', sqbm: '', sqr: '',
    sqrq_begin: '', sqrq_end: '', jxjb: '', shzt: ''
  });
  queryParams.pageNum = 1;
  if (treeRef.value) treeRef.value.setCurrentKey('');
  getList();
}

// ========== 详情与物品明细 ==========
async function getDetail(id) {
  const res = await request.get(`/lowCode/data/${tableName}/${id}`);
  const data = res.data || res;
  Object.assign(form, data);
  form.id = data.id;
  await loadItemDetails(data.id);
}

async function loadItemDetails(mainId) {
  const res = await request.get(`/lowCode/data/lc_wpmx/list`, {
    params: { pageSize: 999, cgsqd_id: mainId }
  });
  const rows = res.data?.rows || res.data || [];
  form.item_details = rows.map(r => ({ ...r }));
}

async function syncItemDetails(mainId) {
  const items = form.item_details || [];
  await request.delete(`/lowCode/data/lc_wpmx?cgsqd_id=${mainId}`).catch(() => {});
  for (let item of items) {
    item.cgsqd_id = mainId;
    delete item.id;
    await request.post('/lowCode/data/lc_wpmx', item);
  }
}

// ========== 表单提交 ==========
async function submitForm() {
  if (formRef.value) {
    try { await formRef.value.validate(); } catch { return; }
  }
  loading.value = true;
  try {
    form.hjsl = form.item_details.reduce((s, it) => s + (Number(it.sl) || 0), 0);
    form.hjje = form.item_details.reduce((s, it) => s + (Number(it.sl) || 0) * (Number(it.dj) || 0), 0);
    let res;
    if (formMode.value === 'update') {
      res = await request.put(`/lowCode/data/${tableName}`, form);
    } else {
      res = await request.post(`/lowCode/data/${tableName}`, form);
    }
    const mainId = res.data?.id || res.id || form.id;
    await syncItemDetails(mainId);
    ElMessage.success('保存成功');
    dialogVisible.value = false;
    getList();
  } finally {
    loading.value = false;
  }
}

// ========== 删除与批量删除 ==========
function handleDelete(row) {
  ElMessageBox.confirm('确认删除该数据？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/lowCode/data/${tableName}/${row.id}`);
    ElMessage.success('删除成功');
    getList();
  });
}
function handleBatchDelete() {
  if (selectedRows.value.length === 0) return ElMessage.warning('请选择数据');
  const ids = selectedRows.value.map(r => r.id).join(',');
  ElMessageBox.confirm('确认删除选中数据？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/lowCode/data/${tableName}/${ids}`);
    ElMessage.success('批量删除成功');
    getList();
  });
}

// ========== 导出导入 ==========
function handleExport() {
  const ids = selectedRows.value.map(r => r.id).join(',') || '';
  window.open(import.meta.env.VITE_APP_BASE_API + `/lowCode/data/${tableName}/export?ids=${ids}`, '_blank');
}
function downloadTemplate() {
  window.open(import.meta.env.VITE_APP_BASE_API + `/lowCode/data/${tableName}/export?pageNum=1&pageSize=0`, '_blank');
}
function handleImportFileChange(file) {
  importFile.value = file.raw;
}
async function handleImportSubmit() {
  if (!importFile.value) return ElMessage.warning('请选择文件');
  importLoading.value = true;
  try {
    const formData = new FormData();
    formData.append('file', importFile.value);
    await request.post(`/lowCode/data/${tableName}/import`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    ElMessage.success('导入成功');
    importDialogVisible.value = false;
    getList();
  } catch {
    ElMessage.error('导入失败');
  } finally {
    importLoading.value = false;
  }
}

// ========== 批量更新 ==========
async function handleBatchSubmit() {
  if (!batchForm.field || !batchForm.value) return ElMessage.warning('请选择字段和值');
  batchSubmitting.value = true;
  try {
    let ids = null;
    if (batchForm.scope === 'selected') {
      ids = selectedRows.value.map(r => r.id);
      if (ids.length === 0) return ElMessage.warning('请选择数据');
    }
    await request.put(`/lowCode/data/${tableName}/batch`, {
      ids,
      field: batchForm.field,
      value: batchForm.value
    });
    ElMessage.success('批量更新成功');
    showBatchDialog.value = false;
    getList();
  } finally {
    batchSubmitting.value = false;
  }
}

// ========== 审批 ==========
function handleApproval(row) {
  const target = row || selectedRow.value;
  if (!target) return ElMessage.warning('请选择一条数据');
  if (target.shzt !== 'daudit' && target.shzt !== 'reviewing') {
    return ElMessage.warning('当前审核状态不支持审批操作');
  }
  router.push(`/approval/process?id=${target.id}&noLayout=1`);
}

// ========== 弹窗导航 ==========
function openDialog(mode, row) {
  formModeVal.value = mode;
  formId.value = (row && row.id) ? row.id : '';
  dialogVisible.value = true;
}
function handleFormSuccess() {
  dialogVisible.value = false;
  getList();
}

// ========== 物品明细行操作 ==========
function addItemDetailRow() {
  form.item_details.push({
    title: '',
    wpmc: '',
    ggxh: '',
    category_id: 'ge',
    sl: 1,
    dj: 0,
    je: 0,
    pp: '',
    xingh: '',
    ys: '',
    slv: 13,
    hsje: 0,
    cclx: 'consumable',
    wplx: 'hardware',
    cjrq: '',
    yxq: '',
    summary: '',
    cgsqd_id: null
  });
}
function removeItemDetailRow(index) {
  form.item_details.splice(index, 1);
}

// ========== 分页与选择 ==========
function handleSizeChange(val) {
  queryParams.pageSize = val;
  queryParams.pageNum = 1;
  getList();
}
function handleCurrentChange(val) {
  queryParams.pageNum = val;
  getList();
}
function handleSelectionChange(rows) {
  selectedRows.value = rows;
  selectedRow.value = rows.length === 1 ? rows[0] : null;
}

// ========== 树点击 ==========
function handleTreeNodeClick(data) {
  queryParams.category_id = data.id || '';
  queryParams.pageNum = 1;
  getList();
}

// ========== 交互按钮包装 ==========
function handleQuery() { getList(); ElMessage.success('查询完成'); }
function handleReset() { resetQuery(); }
function handleAdvancedQuery() { showAdvancedQuery.value = false; getList(); }
function handleAdd() { openDialog('add'); }
function handleEdit() {
  if (!selectedRow.value) return ElMessage.warning('请先选择一条数据');
  openDialog('edit', selectedRow.value);
}
function handleView() {
  if (!selectedRow.value) return ElMessage.warning('请先选择一条数据');
  openDialog('view', selectedRow.value);
}
function handleCopy() {
  if (!selectedRow.value) return ElMessage.warning('请先选择一条数据');
  openDialog('copy', selectedRow.value);
}
function handleViewByRow(row) {
  openDialog('view', row);
}

// ========== 初始化 ==========
onMounted(async () => {
  await Promise.all([
    loadPurchaseTypeTree(),
    loadJxjbOptions(),
    loadShztOptions(),
    loadUnitOptions(),
    loadPurchaseOrderList()
  ]);
  getList();
});
</script>

<style scoped>
.purchase-apply-container {
  display: flex;
  height: 100%;
  min-height: calc(100vh - 120px);
  background: #f5f7fa;
}

.left-tree-panel {
  width: 220px;
  min-width: 220px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  padding: 15px 10px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  padding: 8px 12px;
  margin-bottom: 8px;
  background: linear-gradient(135deg, #f0f5ff, #e6f0ff);
  border-radius: 6px;
}

.tree-header i {
  font-size: 18px;
  color: #409eff;
}

.purchase-type-tree {
  margin-top: 5px;
}

.purchase-type-tree :deep(.el-tree-node__content) {
  height: 36px;
}

.right-content-panel {
  flex: 1;
  padding: 15px 20px;
  overflow-y: auto;
  scrollbar-width: thin;
  display: flex;
  flex-direction: column;
}

.query-form {
  background: #fff;
  padding: 15px 15px 5px 15px;
  border-radius: 6px;
  margin-bottom: 10px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.query-form .el-form-item {
  margin-bottom: 10px;
  margin-right: 12px;
}

.action-btn-area {
  background: #fff;
  padding: 10px 15px;
  border-radius: 6px;
  margin-bottom: 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.pagination-area {
  background: #fff;
  padding: 12px 15px;
  border-radius: 6px;
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.form-row {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.form-row .el-form-item {
  flex: 1;
  min-width: 250px;
}

.item-detail-section {
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px solid #e4e7ed;
}

.section-title {
  display: flex;
  align-items: center;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
  padding: 8px 12px;
  background: linear-gradient(135deg, #f5f7fa, #ecf5ff);
  border-radius: 6px;
}

.section-title i {
  font-size: 18px;
  color: #409eff;
  margin-right: 6px;
}

.import-area {
  text-align: center;
  padding: 10px 0;
}

.upload-tip {
  padding: 20px;
  color: #909399;
}

.upload-tip i {
  font-size: 40px;
  color: #c0c4cc;
  margin-bottom: 10px;
  display: block;
}

.upload-tip em {
  color: #409eff;
  font-style: normal;
  cursor: pointer;
}

.sub-tip {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 5px;
}

.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>