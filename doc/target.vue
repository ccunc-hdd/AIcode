<template>
  <div class="purchase-apply-page">
    <!-- 左右布局容器 -->
    <div class="page-layout">
      <!-- 左侧树区域 -->
      <!-- LC_DYNAMIC_START: tree_cglx -->
      <div class="left-tree-panel"
           data-lc-type="tree"
           data-lc-category-type="cglx"
           data-lc-desc="采购类型分类树">
        <div class="tree-header">
          <i class="fa fa-list-alt"></i>
          <span>采购类型</span>
        </div>
        <el-tree
          ref="treeRef"
          :data="treeData"
          :props="{ label: 'name', children: 'children' }"
          node-key="id"
          default-expand-all
          :current-node-key="currentTreeNodeKey"
          highlight-current
          @node-click="handleTreeNodeClick"
        />
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 右侧内容区域 -->
      <div class="right-content-panel">
        <!-- 查询条件区域 -->
        <!-- LC_DYNAMIC_START: query_cgsqd -->
        <div class="query-section"
             data-lc-type="query"
             data-lc-desc="采购申请单查询过滤">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item>
              <el-input
                v-model="queryParams.cgsq_bt"
                placeholder="请输入申请标题"
                clearable
                style="width: 220px;"
              />
            </el-form-item>
            <el-form-item>
              <el-input
                v-model="queryParams.sqr"
                placeholder="请输入申请人"
                clearable
                style="width: 220px;"
              />
            </el-form-item>
            <el-form-item>
              <el-select
                v-model="queryParams.jxjb"
                placeholder="请选择紧急级别"
                clearable
                style="width: 220px;"
              >
                <el-option
                  v-for="item in jxjbOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="action-section">
          <div class="action-buttons">
            <el-button type="primary" @click="handleQuery">
              <i class="el-icon-search"></i> 查询
            </el-button>
            <el-button @click="handleReset">
              <i class="el-icon-refresh"></i> 重置
            </el-button>
            <el-button @click="handleAdvancedQuery">
              <i class="el-icon-more"></i> 高级查询
            </el-button>
            <el-button type="success" @click="handleAdd">
              <i class="el-icon-plus"></i> 添加
            </el-button>
            <el-button
              type="warning"
              :disabled="selectedRows.length !== 1"
              @click="handleEdit"
            >
              <i class="el-icon-edit"></i> 修改
            </el-button>
            <el-button
              type="info"
              :disabled="selectedRows.length !== 1"
              @click="handleView"
            >
              <i class="el-icon-view"></i> 查看
            </el-button>
            <el-button
              :disabled="selectedRows.length !== 1"
              @click="handleCopy"
            >
              <i class="el-icon-copy-document"></i> 复制
            </el-button>
            <el-button @click="handleImport">
              <i class="el-icon-upload2"></i> 导入
            </el-button>
            <el-button @click="handleExport">
              <i class="el-icon-download"></i> 导出
            </el-button>
            <el-button
              type="danger"
              :disabled="!canApprove"
              @click="handleApproval"
            >
              <i class="el-icon-s-check"></i> 审批
            </el-button>
            <el-button @click="handleBatchOperation">
              <i class="el-icon-s-operation"></i> 批量操作
            </el-button>
          </div>
        </div>

        <!-- 分页控件（列表顶部） -->
        <div class="pagination-top">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="total"
            layout="total, sizes, prev, pager, next, jumper"
            background
            @size-change="getList"
            @current-change="getList"
          />
        </div>

        <!-- 数据分页列表区域 -->
        <!-- LC_DYNAMIC_START: table_lc_cgsqd -->
        <div class="table-section"
             data-lc-type="table"
             data-lc-table="lc_cgsqd"
             data-lc-desc="采购申请单数据列表">
          <el-table
            ref="tableRef"
            :data="tableData"
            style="width: 100%;"
            stripe
            border
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="40" fixed="left" />
            <el-table-column
              label="序号"
              width="50"
              fixed="left"
              align="center"
            >
              <template #default="{ $index }">
                {{ (queryParams.pageNum - 1) * queryParams.pageSize + $index + 1 }}
              </template>
            </el-table-column>
            <el-table-column label="申请单号" prop="title" min-width="140">
              <template #default="{ row }">
                <el-link type="primary" :underline="false" @click="handleRowDetail(row)">
                  {{ row.title }}
                </el-link>
              </template>
            </el-table-column>
            <el-table-column label="申请标题" prop="cgsq_bt" width="120" show-overflow-tooltip />
            <el-table-column label="采购类型" prop="category_id" width="120" align="center">
              <template #default="{ row }">
                <el-tag
                  :type="getCglxTagType(row.category_id)"
                  size="small"
                >
                  {{ getCategoryName(row.category_id) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="紧急级别" prop="jxjb" width="120" align="center">
              <template #default="{ row }">
                <el-tag
                  :type="getJjjbTagType(row.jxjb)"
                  size="small"
                  effect="dark"
                >
                  {{ getJxjbName(row.jxjb) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="合计数量" prop="hjsl" width="120" align="right" />
            <el-table-column label="合计金额" prop="hjje" width="120" align="right">
              <template #default="{ row }">
                {{ formatCurrency(row.hjje) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 底部分页 -->
        <div class="pagination-bottom">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="total"
            layout="prev, pager, next, jumper"
            background
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      direction="rtl"
      size="400px"
    >
      <el-form :model="advancedQueryParams" label-width="100px">
        <el-form-item label="申请单号">
          <el-input v-model="advancedQueryParams.title" placeholder="请输入申请单号" clearable />
        </el-form-item>
        <el-form-item label="采购类型">
          <el-select v-model="advancedQueryParams.category_id" placeholder="请选择采购类型" clearable style="width: 100%;">
            <el-option
              v-for="item in flatTreeData"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="申请部门">
          <el-input v-model="advancedQueryParams.sqbm" placeholder="请输入申请部门" clearable />
        </el-form-item>
        <el-form-item label="申请人">
          <el-input v-model="advancedQueryParams.sqr" placeholder="请输入申请人" clearable />
        </el-form-item>
        <el-form-item label="申请日期范围">
          <el-date-picker
            v-model="advancedQueryParams.sqrqRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="紧急级别">
          <el-select v-model="advancedQueryParams.jxjb" placeholder="请选择紧急级别" clearable style="width: 100%;">
            <el-option
              v-for="item in jxjbOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="advancedQueryParams.shzt" placeholder="请选择审核状态" clearable style="width: 100%;">
            <el-option
              v-for="item in shztOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="executeAdvancedQuery">查询</el-button>
          <el-button @click="resetAdvancedQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-drawer>

    <!-- 通用弹窗（dynamic-renderer 模式） -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      :close-on-click-modal="false"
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

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importVisible"
      title="导入采购申请单"
      width="500px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="import-content">
        <p class="import-tip">支持Excel (.xlsx, .xls) 或 CSV 格式批量导入采购申请单数据</p>
        <el-upload
          ref="uploadRef"
          action="#"
          :auto-upload="false"
          :accept="'.xlsx,.xls,.csv'"
          :limit="1"
          :on-exceed="() => ElMessage.warning('仅支持上传一个文件')"
          :on-change="handleUploadChange"
          drag
        >
          <i class="el-icon-upload"></i>
          <div class="el-upload__text">
            将文件拖到此处，或<em>点击上传</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">
              请上传Excel或CSV格式文件，文件大小不超过10MB
            </div>
          </template>
        </el-upload>
        <div class="import-actions">
          <el-link type="primary" :underline="false" style="margin-right: 15px;" @click="handleDownloadTemplate">
            <i class="el-icon-download"></i> 下载模板
          </el-link>
          <el-button type="primary" :loading="importLoading" @click="confirmImport">
            确认导入
          </el-button>
          <el-button @click="importVisible = false">取消</el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog
      v-model="batchDialogVisible"
      title="批量操作"
      width="550px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="batchForm.field" placeholder="请选择要批量修改的字段" style="width: 100%;">
            <el-option label="紧急级别" value="jxjb" />
            <el-option label="审核状态" value="shzt" />
            <el-option label="采购类型" value="category_id" />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-select v-model="batchForm.scope" placeholder="请选择数据范围" style="width: 100%;">
            <el-option label="所选数据" value="selected" />
            <el-option label="全部数据" value="all" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="batchForm.field" label="修改后的值">
          <el-select
            v-if="batchForm.field === 'jxjb'"
            v-model="batchForm.value"
            placeholder="请选择紧急级别"
            style="width: 100%;"
          >
            <el-option
              v-for="item in jxjbOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
          <el-select
            v-else-if="batchForm.field === 'shzt'"
            v-model="batchForm.value"
            placeholder="请选择审核状态"
            style="width: 100%;"
          >
            <el-option
              v-for="item in shztOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
          <el-select
            v-else-if="batchForm.field === 'category_id'"
            v-model="batchForm.value"
            placeholder="请选择采购类型"
            style="width: 100%;"
          >
            <el-option
              v-for="item in flatTreeData"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="batchLoading" @click="executeBatchOperation">
            确认执行
          </el-button>
          <el-button @click="batchDialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, getCurrentInstance } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import useUserStore from '@/store/modules/user';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const { proxy } = getCurrentInstance();

// ============ 主表名 ============
const tableName = ref('lc_cgsqd');

// ============ 左侧树 ============
const treeRef = ref(null);
const currentTreeNodeKey = ref('0');
const treeData = ref([]);
const flatTreeData = ref([]);

// 加载分类树数据
const getCategoryTree = () => {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: {
      categoryType: `${tableName.value}_category_id`
    }
  }).then(res => {
    const rawList = res.data || [];
    flatTreeData.value = rawList;
    const tree = buildTree(rawList);
    treeData.value = [
      {
        id: '0',
        name: '全部采购类型',
        children: tree
      }
    ];
    currentTreeNodeKey.value = '0';
    if (treeRef.value) {
      treeRef.value.setCurrentKey('0');
    }
    handleQuery();
  });
};

// 扁平数组转树形
const buildTree = (list) => {
  const map = {};
  const roots = [];
  list.forEach(item => {
    map[item.id] = { ...item, children: [] };
  });
  list.forEach(item => {
    const node = map[item.id];
    if (item.parentId && map[item.parentId]) {
      map[item.parentId].children.push(node);
    } else {
      roots.push(node);
    }
  });
  return roots;
};

const selectedCategoryId = ref('');

const handleTreeNodeClick = (data) => {
  if (data.id === '0') {
    selectedCategoryId.value = '';
    currentTreeNodeKey.value = '0';
  } else {
    selectedCategoryId.value = data.id;
    currentTreeNodeKey.value = data.id;
  }
  queryParams.pageNum = 1;
  getList();
};

// 根据分类ID获取分类名称
const getCategoryName = (id) => {
  const item = flatTreeData.value.find(d => d.id === id);
  return item ? item.name : id;
};

// ============ 查询参数 ============
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  cgsq_bt: '',
  sqr: '',
  jxjb: '',
  title: '',
  sqbm: '',
  sqrqBegin: '',
  sqrqEnd: '',
  shzt: ''
});

// 高级查询抽屉
const advancedDrawerVisible = ref(false);
const advancedQueryParams = reactive({
  title: '',
  category_id: '',
  sqbm: '',
  sqr: '',
  sqrqRange: null,
  jxjb: '',
  shzt: ''
});

const applyAdvancedQuery = () => {
  queryParams.title = advancedQueryParams.title;
  queryParams.sqbm = advancedQueryParams.sqbm;
  queryParams.sqr = advancedQueryParams.sqr;
  if (advancedQueryParams.sqrqRange && advancedQueryParams.sqrqRange.length === 2) {
    queryParams.sqrqBegin = advancedQueryParams.sqrqRange[0];
    queryParams.sqrqEnd = advancedQueryParams.sqrqRange[1];
  } else {
    queryParams.sqrqBegin = '';
    queryParams.sqrqEnd = '';
  }
  queryParams.jxjb = advancedQueryParams.jxjb;
  queryParams.shzt = advancedQueryParams.shzt;
};

// ============ 表格数据 ============
const tableRef = ref(null);
const tableData = ref([]);
const total = ref(0);
const selectedRows = ref([]);

const handleSelectionChange = (rows) => {
  selectedRows.value = rows;
};

// 通用列表获取
const getList = () => {
  const params = {
    pageNum: queryParams.pageNum,
    pageSize: queryParams.pageSize,
    category_id: selectedCategoryId.value || undefined,
    cgsq_bt_like: queryParams.cgsq_bt || undefined,
    sqr_like: queryParams.sqr || undefined,
    jxjb: queryParams.jxjb || undefined,
    title_like: queryParams.title || undefined,
    sqbm_like: queryParams.sqbm || undefined,
    sqrq_ge: queryParams.sqrqBegin || undefined,
    sqrq_le: queryParams.sqrqEnd || undefined,
    shzt: queryParams.shzt || undefined
  };
  Object.keys(params).forEach(key => {
    if (params[key] === undefined) delete params[key];
  });

  request({
    url: `/lowCode/data/${tableName.value}/list`,
    method: 'get',
    params
  }).then(res => {
    tableData.value = res.rows || [];
    total.value = res.total || 0;
  });
};

// ============ 按钮逻辑 ============
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.cgsq_bt = '';
  queryParams.sqr = '';
  queryParams.jxjb = '';
  queryParams.pageNum = 1;
  queryParams.title = '';
  queryParams.sqbm = '';
  queryParams.sqrqBegin = '';
  queryParams.sqrqEnd = '';
  queryParams.shzt = '';
  advancedQueryParams.title = '';
  advancedQueryParams.category_id = '';
  advancedQueryParams.sqbm = '';
  advancedQueryParams.sqr = '';
  advancedQueryParams.sqrqRange = null;
  advancedQueryParams.jxjb = '';
  advancedQueryParams.shzt = '';
  selectedCategoryId.value = '';
  currentTreeNodeKey.value = '0';
  if (treeRef.value) {
    treeRef.value.setCurrentKey('0');
  }
  handleQuery();
  ElMessage.success('已重置查询条件');
};

const handleAdvancedQuery = () => {
  advancedDrawerVisible.value = true;
};

const executeAdvancedQuery = () => {
  applyAdvancedQuery();
  advancedDrawerVisible.value = false;
  handleQuery();
  ElMessage.success('高级查询完成');
};

const resetAdvancedQuery = () => {
  advancedQueryParams.title = '';
  advancedQueryParams.category_id = '';
  advancedQueryParams.sqbm = '';
  advancedQueryParams.sqr = '';
  advancedQueryParams.sqrqRange = null;
  advancedQueryParams.jxjb = '';
  advancedQueryParams.shzt = '';
  ElMessage.success('高级查询条件已重置');
};

// ============ 弹窗控制 ============
const dialogVisible = ref(false);
const formMode = ref('view');
const formId = ref('');
const formPagePath = ref('');

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (!appId) return path;
  if (path.startsWith(`/app/${appId}`)) return path;
  return `/app/${appId}${path}`;
};

const dialogTitle = computed(() => {
  const map = { add: '添加采购申请单', update: '修改采购申请单', view: '查看采购申请单', copy: '复制采购申请单' };
  return map[formMode.value] || '';
});

const detailPageTemplates = [
  { name: '采购申请单详情页', path: '/dynamic/lc_cgsqd/cgsqdxqy_5220_1', modes: ['add', 'update', 'view', 'copy'] }
];

const openDialog = (mode, row = {}) => {
  formMode.value = mode;
  formId.value = row.id || '';
  const basePath =
    detailPageTemplates.find(t => t.name === '采购申请单详情页' && t.modes.includes(mode))?.path ||
    `/dynamic/${tableName.value}/form`;
  let fullPath = basePath;
  if (mode === 'copy') {
    fullPath = `${basePath}?copyFrom=${row.id}`;
  } else if (row.id) {
    fullPath = `${basePath}?id=${row.id}`;
  }
  formPagePath.value = getRoutePath(fullPath);
  dialogVisible.value = true;
};

const handleFormSuccess = () => {
  dialogVisible.value = false;
  ElMessage.success('操作成功');
  getList();
};

// 添加
const handleAdd = () => {
  openDialog('add');
};

// 修改
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  openDialog('update', selectedRows.value[0]);
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  openDialog('view', selectedRows.value[0]);
};

// 复制
const handleCopy = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行复制');
    return;
  }
  openDialog('copy', selectedRows.value[0]);
};

// 申请单号链接点击
const handleRowDetail = (row) => {
  openDialog('view', row);
};

// ============ 导入 ============
const importVisible = ref(false);
const importFile = ref(null);
const importLoading = ref(false);

const handleImport = () => {
  importFile.value = null;
  importVisible.value = true;
};

const handleDownloadTemplate = () => {
  proxy.download(
    `/lowCode/data/${tableName.value}/importTemplate`,
    {},
    `${tableName.value}_template_${new Date().getTime()}.xlsx`
  );
};

const handleUploadChange = (file) => {
  importFile.value = file.raw;
};

const confirmImport = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }
  importLoading.value = true;
  const formData = new FormData();
  formData.append('file', importFile.value);
  request({
    url: `/lowCode/data/${tableName.value}/importData`,
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(() => {
    ElMessage.success('导入成功');
    importVisible.value = false;
    importFile.value = null;
    getList();
  }).finally(() => {
    importLoading.value = false;
  });
};

// ============ 导出 ============
const handleExport = () => {
  ElMessageBox.confirm('确认根据当前过滤条件导出数据吗？', '提示', { type: 'info' }).then(() => {
    const params = {
      category_id: selectedCategoryId.value || undefined,
      cgsq_bt_like: queryParams.cgsq_bt || undefined,
      sqr_like: queryParams.sqr || undefined,
      jxjb: queryParams.jxjb || undefined,
      title_like: queryParams.title || undefined,
      sqbm_like: queryParams.sqbm || undefined,
      sqrq_ge: queryParams.sqrqBegin || undefined,
      sqrq_le: queryParams.sqrqEnd || undefined,
      shzt: queryParams.shzt || undefined
    };
    Object.keys(params).forEach(key => {
      if (params[key] === undefined) delete params[key];
    });
    proxy.download(
      `/lowCode/data/${tableName.value}/export`,
      params,
      `${tableName.value}_${new Date().getTime()}.xlsx`
    );
  }).catch(() => {});
};

// ============ 审批 ============
const canApprove = computed(() => {
  if (selectedRows.value.length !== 1) return false;
  const row = selectedRows.value[0];
  return row.shzt === '待审核' || row.shzt === '审核中';
});

const handleApproval = () => {
  if (!canApprove.value) {
    ElMessage.warning('只有待审核或审核中的申请单才能进行审批');
    return;
  }
  const row = selectedRows.value[0];
  router.push(`/approval/process?id=${row.id}&noLayout=1`);
};

// ============ 批量操作 ============
const batchDialogVisible = ref(false);
const batchForm = reactive({
  field: '',
  scope: 'selected',
  value: ''
});
const batchLoading = ref(false);

const handleBatchOperation = () => {
  batchForm.field = '';
  batchForm.scope = 'selected';
  batchForm.value = '';
  batchDialogVisible.value = true;
};

const executeBatchOperation = () => {
  if (!batchForm.field) {
    ElMessage.warning('请选择要批量修改的字段');
    return;
  }
  if (!batchForm.value) {
    ElMessage.warning('请设置修改后的值');
    return;
  }

  let targetIds = [];
  let operationDesc = '';
  if (batchForm.scope === 'selected') {
    if (selectedRows.value.length === 0) {
      ElMessage.warning('请先在列表中勾选数据');
      return;
    }
    targetIds = selectedRows.value.map(row => row.id);
    operationDesc = `对所选${targetIds.length}条数据进行批量更新`;
  } else {
    targetIds = [];
    operationDesc = '对全部数据进行批量更新';
  }

  ElMessageBox.confirm(
    `确认${operationDesc}？将字段"${batchForm.field}"的值修改为"${batchForm.value}"`,
    '批量操作确认',
    { type: 'warning' }
  ).then(() => {
    batchLoading.value = true;
    const payload = {
      field: batchForm.field,
      value: batchForm.value,
      ids: batchForm.scope === 'selected' ? targetIds : undefined,
      all: batchForm.scope === 'all'
    };
    request({
      url: `/lowCode/data/${tableName.value}/batchUpdate`,
      method: 'put',
      data: payload
    }).then(() => {
      ElMessage.success('批量操作成功');
      batchDialogVisible.value = false;
      getList();
    }).finally(() => {
      batchLoading.value = false;
    });
  }).catch(() => {});
};

// ============ 字典加载 ============
const jxjbOptions = ref([]);
const shztOptions = ref([]);

const loadDictOptions = () => {
  // 紧急级别
  request({
    url: '/system/dict/data/type/lc_cgsqd_jxjb',
    method: 'get'
  }).then(res => {
    jxjbOptions.value = (res.data || []).map(item => ({
      name: item.dictLabel,
      id: item.dictValue
    }));
  }).catch(() => {
    jxjbOptions.value = [
      { name: '普通', id: '普通' },
      { name: '紧急', id: '紧急' },
      { name: '加急', id: '加急' }
    ];
  });

  // 审核状态
  request({
    url: '/system/dict/data/type/lc_cgsqd_shzt',
    method: 'get'
  }).then(res => {
    shztOptions.value = (res.data || []).map(item => ({
      name: item.dictLabel,
      id: item.dictValue
    }));
  }).catch(() => {
    shztOptions.value = [
      { name: '待审核', id: '待审核' },
      { name: '审核中', id: '审核中' },
      { name: '已通过', id: '已通过' },
      { name: '已驳回', id: '已驳回' }
    ];
  });
};

// ============ 标签类型 ============
const getCglxTagType = (cglx) => {
  const map = {
    '物资采购': '',
    '服务采购': 'success',
    '软件采购': 'warning',
    '硬件采购': 'info'
  };
  return map[cglx] || '';
};

const getJjjbTagType = (jjjb) => {
  const map = {
    '普通': 'info',
    '紧急': 'warning',
    '加急': 'danger'
  };
  return map[jjjb] || 'info';
};

const getJxjbName = (id) => {
  const item = jxjbOptions.value.find(d => d.id === id);
  return item ? item.name : id;
};

// ============ 格式化 ============
const formatCurrency = (val) => {
  if (val == null) return '¥0.00';
  return '¥' + Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
};

// ============ 初始化 ============
onMounted(() => {
  getCategoryTree();
  loadDictOptions();
});

watch(
  () => queryParams.pageNum,
  () => getList()
);
watch(
  () => queryParams.pageSize,
  () => getList()
);
</script>

<style scoped>
.purchase-apply-page {
  height: 100%;
  min-height: calc(100vh - 60px);
  background: #f5f7fa;
  padding: 12px;
  box-sizing: border-box;
}

.page-layout {
  display: flex;
  height: 100%;
  gap: 12px;
}

/* 左侧树面板 */
.left-tree-panel {
  width: 240px;
  min-width: 240px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.tree-header i {
  font-size: 16px;
}

.left-tree-panel .el-tree {
  flex: 1;
  padding: 10px 8px;
  overflow-y: auto;
}

.left-tree-panel .el-tree :deep(.el-tree-node__content) {
  padding: 6px 8px;
  border-radius: 4px;
  transition: background 0.2s;
}

.left-tree-panel .el-tree :deep(.el-tree-node__content:hover) {
  background: #f0f2f5;
}

.left-tree-panel .el-tree :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: #e8f0fe;
  color: #409eff;
  font-weight: 600;
}

/* 右侧内容面板 */
.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  gap: 10px;
}

/* 查询条件区域 */
.query-section {
  background: #fff;
  border-radius: 6px;
  padding: 14px 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.query-form {
  margin: 0;
}

.query-form .el-form-item {
  margin-bottom: 0;
  margin-right: 12px;
}

/* 操作按钮区域 */
.action-section {
  background: #fff;
  border-radius: 6px;
  padding: 12px 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.action-buttons .el-button {
  font-size: 13px;
}

/* 分页顶部 */
.pagination-top {
  background: #fff;
  border-radius: 6px;
  padding: 10px 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  justify-content: flex-end;
}

/* 表格区域 */
.table-section {
  flex: 1;
  background: #fff;
  border-radius: 6px;
  padding: 0 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  overflow: auto;
  min-height: 300px;
}

.table-section :deep(.el-table) {
  font-size: 13px;
}

.table-section :deep(.el-table th) {
  background: #f8f9fb;
  color: #333;
  font-weight: 600;
  padding: 10px 0;
}

.table-section :deep(.el-table td) {
  padding: 8px 0;
}

.table-section :deep(.el-table .el-link) {
  font-weight: 500;
}

/* 底部分页 */
.pagination-bottom {
  background: #fff;
  border-radius: 6px;
  padding: 8px 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  justify-content: flex-end;
}

/* dynamic-renderer 弹窗容器 */
.iframe-container {
  width: 100%;
  height: auto;
  max-height: 70vh;
  overflow-y: auto;
}

/* 导入弹窗 */
.import-content {
  padding: 10px 0;
}

.import-tip {
  margin-bottom: 16px;
  color: #666;
  font-size: 14px;
  line-height: 1.6;
}

.import-actions {
  margin-top: 20px;
  text-align: right;
}

/* 响应式调整 */
@media (max-width: 1400px) {
  .left-tree-panel {
    width: 200px;
    min-width: 200px;
  }
}

@media (max-width: 1200px) {
  .left-tree-panel {
    width: 180px;
    min-width: 180px;
  }
  .action-buttons .el-button {
    font-size: 12px;
    padding: 7px 10px;
  }
}

/* 滚动条样式 */
.left-tree-panel .el-tree::-webkit-scrollbar,
.table-section::-webkit-scrollbar,
.iframe-container::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.left-tree-panel .el-tree::-webkit-scrollbar-thumb,
.table-section::-webkit-scrollbar-thumb,
.iframe-container::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.left-tree-panel .el-tree::-webkit-scrollbar-track,
.table-section::-webkit-scrollbar-track,
.iframe-container::-webkit-scrollbar-track {
  background: transparent;
}
</style>