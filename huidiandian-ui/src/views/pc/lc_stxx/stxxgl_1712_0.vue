<template>
  <title>试题选项管理 - 在线学习考试系统</title>
  <meta name="keywords" content="试题选项,在线考试,选项管理,试题管理">
  <meta name="description" content="试题选项管理页面，用于管理选择题、判断题等客观题的选项，支持按试题分类筛选、选项增删改查、导入导出等功能。">

  <div class="page-container">
    <!-- 左侧分类树区域 -->
    <div class="left-tree-panel">
      <div class="tree-panel-header">
        <i class="el-icon-collection-tag"></i>
        <span>试题分类</span>
      </div>
      <!-- LC_DYNAMIC_START: tree_stxx_category -->
      <div class="tree-card-container"
           data-lc-type="tree"
           data-lc-category-type="lc_stgl_category_id"
           data-lc-desc="试题分类树筛选">
        <div
          v-for="node in categoryTree"
          :key="node.id"
          class="tree-card"
          :class="{ 'tree-card-active': currentNodeId === node.id, 'tree-card-root': node.isRoot }"
          @click="handleTreeNodeClick(node)"
        >
          <div class="tree-card-content">
            <div class="tree-card-icon">
              <i :class="node.isRoot ? 'el-icon-folder-opened' : 'el-icon-folder'"></i>
            </div>
            <div class="tree-card-info">
              <span class="tree-card-name">{{ node.name }}</span>
              <span class="tree-card-count">{{ node.count }} 条</span>
            </div>
          </div>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-content-panel">
      <!-- 查询条件区域 + 操作按钮区域 -->
      <div class="query-toolbar-wrapper">
        <!-- LC_DYNAMIC_START: query_lc_stxx -->
        <el-form :inline="true" :model="queryParams" class="query-form"
                 data-lc-type="query" data-lc-desc="试题选项查询过滤">
          <el-form-item label="" prop="stbh">
            <el-input
              v-model="queryParams.stbh"
              placeholder="试题名称或试题编号"
              clearable
              style="width: 200px"
              @keyup.enter="handleQuery"
            >
              <template #prefix><i class="el-icon-search"></i></template>
            </el-input>
          </el-form-item>
          <el-form-item label="" prop="stlx">
            <el-select
              v-model="queryParams.stlx"
              placeholder="请选择试题类型"
              clearable
              style="width: 160px"
              data-lc-type="options"
              data-lc-desc="试题类型下拉选项"
            >
              <el-option label="全部" value="" />
              <el-option label="单选题" value="单选题" />
              <el-option label="多选题" value="多选题" />
              <el-option label="判断题" value="判断题" />
              <el-option label="填空题" value="填空题" />
            </el-select>
          </el-form-item>
          <el-form-item label="" prop="sfzq">
            <el-select
              v-model="queryParams.sfzq"
              placeholder="请选择是否正确"
              clearable
              style="width: 160px"
              data-lc-type="options"
              data-lc-desc="是否正确下拉选项"
            >
              <el-option label="全部" value="" />
              <el-option label="正确" :value="1" />
              <el-option label="错误" :value="0" />
            </el-select>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: toolbar_lc_stxx -->
        <div class="toolbar-buttons" data-lc-type="query" data-lc-desc="操作按钮区域">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button type="warning" plain icon="el-icon-more" @click="advancedDrawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button type="primary" plain icon="el-icon-upload2" @click="importDialogVisible = true">导入</el-button>
          <el-button type="primary" plain icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 数据列表区域 -->
      <!-- LC_DYNAMIC_START: table_lc_stxx -->
      <div class="table-wrapper"
           data-lc-type="table"
           data-lc-table="lc_stxx"
           data-lc-desc="试题选项数据列表">
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          style="width: 100%"
          row-key="id"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column label="所属试题名称" min-width="180">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewByRow(row)">{{ row.stglTitle || '--' }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="xxbh" label="选项编号" min-width="100" />
          <el-table-column prop="xxnr" label="选项内容" min-width="200" show-overflow-tooltip />
          <el-table-column label="是否正确" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.sfzq === 1 ? 'success' : 'info'" size="small">
                {{ row.sfzq === 1 ? '正确' : '错误' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="xxpx" label="选项排序" width="100" align="center" />
          <el-table-column prop="summary" label="备注说明" min-width="150" show-overflow-tooltip />
        </el-table>

        <div class="pagination-wrapper">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>
  </div>

  <!-- 添加/修改/查看弹窗 -->
  <el-dialog
    v-model="formDialogVisible"
    :title="formDialogTitle"
    width="90%"
    top="5vh"
    destroy-on-close
    @close="handleDialogClose"
  >
    <div class="dialog-form-container">
      <!-- LC_DYNAMIC_START: form_lc_stxx -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        class="stxx-form"
        data-lc-type="form"
        data-lc-table="lc_stxx"
        data-lc-desc="试题选项保存表单"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_stxx_title -->
            <el-form-item label="所属试题" prop="title" data-lc-type="relate" data-lc-table="lc_stgl" data-lc-desc="所属试题选择">
              <div class="relate-field-wrapper">
                <el-input
                  :model-value="selectedQuestionTitle"
                  placeholder="请选择所属试题"
                  readonly
                  style="flex: 1"
                />
                <el-button
                  v-if="formMode !== 'view'"
                  type="primary"
                  icon="el-icon-search"
                  @click="questionSelectDialogVisible = true"
                >选择</el-button>
              </div>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="选项编号" prop="xxbh">
              <el-input v-model="form.xxbh" placeholder="请输入选项编号" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选项内容" prop="xxnr">
              <el-input v-model="form.xxnr" placeholder="请输入选项内容" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否正确" prop="sfzq">
              <el-switch
                v-model="form.sfzq"
                :active-value="1"
                :inactive-value="0"
                active-text="正确"
                inactive-text="错误"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选项排序" prop="xxpx">
              <el-input-number
                v-model="form.xxpx"
                :min="1"
                :max="999"
                :disabled="formMode === 'view'"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备注说明" prop="summary">
              <el-input
                v-model="form.summary"
                type="textarea"
                :rows="3"
                placeholder="请输入备注说明"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </div>
    <template #footer>
      <el-button @click="formDialogVisible = false">取消</el-button>
      <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm">保存</el-button>
    </template>
  </el-dialog>

  <!-- 试题选择弹窗 -->
  <el-dialog
    v-model="questionSelectDialogVisible"
    title="选择所属试题"
    width="70%"
    top="10vh"
    destroy-on-close
    @close="handleQuestionDialogClose"
  >
    <div class="question-select-container">
      <el-input
        v-model="questionSearchKeyword"
        placeholder="搜索试题名称或编号"
        clearable
        style="width: 300px; margin-bottom: 16px"
        @keyup.enter="loadQuestionList"
      >
        <template #prefix><i class="el-icon-search"></i></template>
      </el-input>
      <el-button type="primary" style="margin-left: 8px" @click="loadQuestionList">搜索</el-button>

      <el-table
        :data="questionList"
        v-loading="questionLoading"
        style="width: 100%"
        height="400"
        row-key="id"
      >
        <el-table-column label="试题名称" min-width="200">
          <template #default="{ row }">
            <el-link type="primary" @click="handleViewQuestion(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="stbh" label="试题编号" width="120" />
        <el-table-column prop="stlx" label="试题类型" width="100" />
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button type="primary" size="small" link @click="handleSelectQuestion(row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </el-dialog>

  <!-- 高级查询抽屉 -->
  <el-drawer
    v-model="advancedDrawerVisible"
    title="高级查询"
    direction="rtl"
    size="400px"
    destroy-on-close
    @close="handleAdvancedDrawerClose"
  >
    <div class="advanced-query-content">
      <!-- LC_DYNAMIC_START: query_advanced_lc_stxx -->
      <el-form :model="advancedParams" label-width="120px" data-lc-type="query" data-lc-desc="高级查询条件">
        <el-form-item label="试题名称/编号" prop="stbh">
          <el-input v-model="advancedParams.stbh" placeholder="请输入试题名称或编号" clearable />
        </el-form-item>
        <el-form-item label="试题类型" prop="stlx">
          <el-select v-model="advancedParams.stlx" placeholder="请选择试题类型" clearable style="width: 100%">
            <el-option label="单选题" value="单选题" />
            <el-option label="多选题" value="多选题" />
            <el-option label="判断题" value="判断题" />
            <el-option label="填空题" value="填空题" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否正确" prop="sfzq">
          <el-select v-model="advancedParams.sfzq" placeholder="请选择是否正确" clearable style="width: 100%">
            <el-option label="正确" :value="1" />
            <el-option label="错误" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="选项内容" prop="xxnr">
          <el-input v-model="advancedParams.xxnr" placeholder="请输入选项内容" clearable />
        </el-form-item>
        <el-form-item label="备注说明" prop="summary">
          <el-input v-model="advancedParams.summary" placeholder="请输入备注说明" clearable />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <div class="advanced-buttons">
        <el-button @click="resetAdvancedParams">重置</el-button>
        <el-button type="primary" @click="applyAdvancedQuery">查询</el-button>
      </div>
    </div>
  </el-drawer>

  <!-- 导入弹窗 -->
  <el-dialog
    v-model="importDialogVisible"
    title="批量导入试题选项"
    width="500px"
    destroy-on-close
    @close="handleDialogClose"
  >
    <div class="import-container">
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        drag
      >
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip">
            仅支持 xlsx/xls 格式文件，请先下载模板
          </div>
        </template>
      </el-upload>
      <div class="import-buttons">
        <el-button type="primary" plain icon="el-icon-download" @click="handleDownloadTemplate">
          下载模板
        </el-button>
        <el-button type="success" icon="el-icon-upload2" @click="handleImportSubmit">
          确认导入
        </el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const route = useRoute();
const router = useRouter();

// ==================== 基础数据 ====================
const tableName = ref('lc_stxx');
const loading = ref(false);
const dataList = ref([]);
const total = ref(0);
const selectedRows = ref([]);
const tableRef = ref(null);

// ==================== 分类树数据 ====================
const categoryTree = ref([
  { id: 0, name: '全部试题分类', count: 48, isRoot: true, children: [] },
  { id: 1, name: '分类1', count: 12, isRoot: false, parentId: 0 },
  { id: 2, name: '分类2', count: 8, isRoot: false, parentId: 0 },
  { id: 3, name: '公共题库', count: 10, isRoot: false, parentId: 0 },
  { id: 4, name: '专业题库', count: 6, isRoot: false, parentId: 0 },
  { id: 5, name: '课程题库', count: 7, isRoot: false, parentId: 0 },
  { id: 6, name: '考试题库', count: 3, isRoot: false, parentId: 0 },
  { id: 7, name: '自建题库', count: 2, isRoot: false, parentId: 0 }
]);
const currentNodeId = ref(0);

// ==================== 查询参数 ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  stbh: '',     // 试题名称或试题编号（关联lc_stgl）
  stlx: '',     // 试题类型（lc_stgl）
  sfzq: ''      // 是否正确（lc_stxx）
});

const advancedParams = reactive({
  stbh: '',
  stlx: '',
  sfzq: '',
  xxnr: '',
  summary: ''
});

// ==================== 表单数据 ====================
const formDialogVisible = ref(false);
const formDialogTitle = ref('');
const formMode = ref('add'); // add | edit | view
const formRef = ref(null);
const selectedQuestionTitle = ref('');

const form = reactive({
  id: null,
  title: null,    // 所属试题ID（物理列名title）
  xxbh: '',
  xxnr: '',
  sfzq: 0,
  xxpx: 1,
  summary: ''
});

const rules = {
  title: [{ required: true, message: '请选择所属试题', trigger: 'change' }],
  xxbh: [{ required: true, message: '请输入选项编号', trigger: 'blur' }],
  xxnr: [{ required: true, message: '请输入选项内容', trigger: 'blur' }],
  xxpx: [{ required: true, message: '请输入选项排序', trigger: 'blur' }]
};

// ==================== 试题选择弹窗 ====================
const questionSelectDialogVisible = ref(false);
const questionSearchKeyword = ref('');
const questionLoading = ref(false);
const questionList = ref([]);

// ==================== 高级查询抽屉 ====================
const advancedDrawerVisible = ref(false);

// ==================== 导入弹窗 ====================
const importDialogVisible = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);

// ==================== Mock数据生成 ====================
const mockQuestionData = [
  { id: 101, title: '计算机基础单选题1', stbh: 'ST001', stlx: '单选题', category_id: 1 },
  { id: 102, title: '计算机基础单选题2', stbh: 'ST002', stlx: '单选题', category_id: 1 },
  { id: 103, title: '数据结构多选题', stbh: 'ST003', stlx: '多选题', category_id: 2 },
  { id: 104, title: '网络知识判断题', stbh: 'ST004', stlx: '判断题', category_id: 3 },
  { id: 105, title: '操作系统填空题', stbh: 'ST005', stlx: '填空题', category_id: 4 },
  { id: 106, title: '数据库原理单选题', stbh: 'ST006', stlx: '单选题', category_id: 5 },
  { id: 107, title: '软件工程多选题', stbh: 'ST007', stlx: '多选题', category_id: 6 },
  { id: 108, title: '算法分析判断题', stbh: 'ST008', stlx: '判断题', category_id: 7 },
  { id: 109, title: '编译原理单选题', stbh: 'ST009', stlx: '单选题', category_id: 2 },
  { id: 110, title: '人工智能填空题', stbh: 'ST010', stlx: '填空题', category_id: 3 },
  { id: 111, title: '计算机网络多选题', stbh: 'ST011', stlx: '多选题', category_id: 4 },
  { id: 112, title: '信息安全单选题', stbh: 'ST012', stlx: '单选题', category_id: 5 }
];

const generateMockData = () => {
  const list = [];
  const options = ['A', 'B', 'C', 'D', 'E', 'F'];
  const contents = [
    '选项内容：这是正确答案的描述',
    '选项内容：这是干扰项的描述',
    '选项内容：这是另一个干扰项',
    '选项内容：这是一个合理的选项',
    '选项内容：需要仔细判断的选项',
    '选项内容：常见错误选项'
  ];
  const remarks = [
    '这是第一个选项',
    '需要仔细辨别',
    '容易混淆的选项',
    '基础知识点',
    '进阶知识点',
    '综合应用'
  ];

  let idx = 1;
  mockQuestionData.forEach((q, qi) => {
    const optionCount = q.stlx === '判断题' ? 2 : (q.stlx === '多选题' ? 4 : 4);
    for (let oi = 0; oi < optionCount; oi++) {
      list.push({
        id: idx,
        title: q.id,                    // 所属试题ID
        xxbh: options[oi],
        xxnr: `${q.title} - ${contents[oi % contents.length]}`,
        sfzq: oi === 0 ? 1 : 0,
        xxpx: oi + 1,
        summary: remarks[oi % remarks.length],
        // 关联展示字段
        stglTitle: q.title,
        stglStbh: q.stbh,
        stglStlx: q.stlx,
        stglCategoryId: q.category_id
      });
      idx++;
    }
  });
  return list;
};

let allMockData = generateMockData();

// ==================== 方法 ====================
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filtered = [...allMockData];

    // 分类筛选
    if (currentNodeId.value !== 0) {
      filtered = filtered.filter(item => item.stglCategoryId === currentNodeId.value);
    }

    // 试题名称/编号模糊查询
    if (queryParams.stbh) {
      const keyword = queryParams.stbh.toLowerCase();
      filtered = filtered.filter(item =>
        (item.stglTitle && item.stglTitle.toLowerCase().includes(keyword)) ||
        (item.stglStbh && item.stglStbh.toLowerCase().includes(keyword))
      );
    }

    // 试题类型筛选
    if (queryParams.stlx) {
      filtered = filtered.filter(item => item.stglStlx === queryParams.stlx);
    }

    // 是否正确筛选
    if (queryParams.sfzq !== '' && queryParams.sfzq !== null && queryParams.sfzq !== undefined) {
      filtered = filtered.filter(item => item.sfzq === Number(queryParams.sfzq));
    }

    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.pageNum = 1;
  queryParams.stbh = '';
  queryParams.stlx = '';
  queryParams.sfzq = '';
  currentNodeId.value = 0;
  getList();
};

const handleTreeNodeClick = (node) => {
  currentNodeId.value = node.id;
  queryParams.pageNum = 1;
  getList();
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

const handleAdd = () => {
  formMode.value = 'add';
  formDialogTitle.value = '添加试题选项';
  Object.assign(form, {
    id: null,
    title: null,
    xxbh: '',
    xxnr: '',
    sfzq: 0,
    xxpx: 1,
    summary: ''
  });
  selectedQuestionTitle.value = '';
  formDialogVisible.value = true;
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'edit';
  formDialogTitle.value = '修改试题选项';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    xxbh: row.xxbh,
    xxnr: row.xxnr,
    sfzq: row.sfzq,
    xxpx: row.xxpx,
    summary: row.summary
  });
  selectedQuestionTitle.value = row.stglTitle || '';
  formDialogVisible.value = true;
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  const row = selectedRows.value[0];
  openViewDialog(row);
};

const handleViewByRow = (row) => {
  openViewDialog(row);
};

const openViewDialog = (row) => {
  formMode.value = 'view';
  formDialogTitle.value = '查看试题选项';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    xxbh: row.xxbh,
    xxnr: row.xxnr,
    sfzq: row.sfzq,
    xxpx: row.xxpx,
    summary: row.summary
  });
  selectedQuestionTitle.value = row.stglTitle || '';
  formDialogVisible.value = true;
};

const submitForm = async () => {
  try {
    await formRef.value.validate();
    if (!form.title) {
      ElMessage.warning('请选择所属试题');
      return;
    }

    if (formMode.value === 'add') {
      const newId = Math.max(...allMockData.map(d => d.id)) + 1;
      const selectedQuestion = mockQuestionData.find(q => q.id === form.title);
      const newRow = {
        id: newId,
        title: form.title,
        xxbh: form.xxbh,
        xxnr: form.xxnr,
        sfzq: form.sfzq,
        xxpx: form.xxpx,
        summary: form.summary,
        stglTitle: selectedQuestion ? selectedQuestion.title : '',
        stglStbh: selectedQuestion ? selectedQuestion.stbh : '',
        stglStlx: selectedQuestion ? selectedQuestion.stlx : '',
        stglCategoryId: selectedQuestion ? selectedQuestion.category_id : null
      };
      allMockData.unshift(newRow);
      ElMessage.success('添加成功');
    } else if (formMode.value === 'edit') {
      const idx = allMockData.findIndex(d => d.id === form.id);
      if (idx !== -1) {
        const selectedQuestion = mockQuestionData.find(q => q.id === form.title);
        allMockData[idx] = {
          ...allMockData[idx],
          title: form.title,
          xxbh: form.xxbh,
          xxnr: form.xxnr,
          sfzq: form.sfzq,
          xxpx: form.xxpx,
          summary: form.summary,
          stglTitle: selectedQuestion ? selectedQuestion.title : allMockData[idx].stglTitle,
          stglStbh: selectedQuestion ? selectedQuestion.stbh : allMockData[idx].stglStbh,
          stglStlx: selectedQuestion ? selectedQuestion.stlx : allMockData[idx].stglStlx,
          stglCategoryId: selectedQuestion ? selectedQuestion.category_id : allMockData[idx].stglCategoryId
        };
      }
      ElMessage.success('修改成功');
    }

    formDialogVisible.value = false;
    getList();
  } catch (error) {
    console.error('表单校验失败:', error);
  }
};

const handleDialogClose = () => {
  // 弹窗关闭统一刷新
  getList();
  formRef.value?.clearValidate();
};

// ==================== 试题选择弹窗逻辑 ====================
const loadQuestionList = () => {
  questionLoading.value = true;
  setTimeout(() => {
    let filtered = [...mockQuestionData];
    if (questionSearchKeyword.value) {
      const kw = questionSearchKeyword.value.toLowerCase();
      filtered = filtered.filter(q =>
        (q.title && q.title.toLowerCase().includes(kw)) ||
        (q.stbh && q.stbh.toLowerCase().includes(kw))
      );
    }
    questionList.value = filtered;
    questionLoading.value = false;
  }, 300);
};

const handleSelectQuestion = (row) => {
  form.title = row.id;
  selectedQuestionTitle.value = row.title;
  questionSelectDialogVisible.value = false;
  ElMessage.success(`已选择试题：${row.title}`);
};

const handleViewQuestion = (row) => {
  ElMessage.info(`查看试题：${row.title}（编号：${row.stbh}）`);
};

const handleQuestionDialogClose = () => {
  // 试题选择弹窗关闭时刷新列表（保持数据一致性）
  loadQuestionList();
};

// ==================== 高级查询逻辑 ====================
const applyAdvancedQuery = () => {
  Object.assign(queryParams, {
    stbh: advancedParams.stbh,
    stlx: advancedParams.stlx,
    sfzq: advancedParams.sfzq,
    xxnr: advancedParams.xxnr || '',
    summary: advancedParams.summary || ''
  });
  queryParams.pageNum = 1;
  advancedDrawerVisible.value = false;
  getList();
};

const resetAdvancedParams = () => {
  Object.assign(advancedParams, {
    stbh: '',
    stlx: '',
    sfzq: '',
    xxnr: '',
    summary: ''
  });
};

const handleAdvancedDrawerClose = () => {
  // 抽屉关闭时刷新列表
  getList();
};

// ==================== 导入导出逻辑 ====================
const handleFileChange = (file) => {
  importFile.value = file.raw;
};

const handleFileRemove = () => {
  importFile.value = null;
};

const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName.value}/importTemplate`, '_blank');
  ElMessage.success('模板下载已开始');
};

const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }

  ElMessageBox.confirm('确认导入该文件？导入将覆盖或新增数据。', '导入确认', { type: 'warning' })
    .then(() => {
      // 模拟导入成功
      const importCount = 3;
      const lastId = Math.max(...allMockData.map(d => d.id));
      const newImports = [
        { id: lastId + 1, title: 101, xxbh: 'A', xxnr: '导入选项1', sfzq: 1, xxpx: 1, summary: '导入数据1', stglTitle: '计算机基础单选题1', stglStbh: 'ST001', stglStlx: '单选题', stglCategoryId: 1 },
        { id: lastId + 2, title: 102, xxbh: 'B', xxnr: '导入选项2', sfzq: 0, xxpx: 2, summary: '导入数据2', stglTitle: '计算机基础单选题2', stglStbh: 'ST002', stglStlx: '单选题', stglCategoryId: 1 },
        { id: lastId + 3, title: 103, xxbh: 'A', xxnr: '导入选项3', sfzq: 1, xxpx: 1, summary: '导入数据3', stglTitle: '数据结构多选题', stglStbh: 'ST003', stglStlx: '多选题', stglCategoryId: 2 }
      ];
      allMockData = [...newImports, ...allMockData];
      importDialogVisible.value = false;
      importFile.value = null;
      uploadRef.value?.clearFiles();
      ElMessage.success(`成功导入 ${importCount} 条数据`);
      getList();
    })
    .catch(() => {
      ElMessage.info('已取消导入');
    });
};

const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.stbh) params.append('stbh', queryParams.stbh);
  if (queryParams.stlx) params.append('stlx', queryParams.stlx);
  if (queryParams.sfzq !== '' && queryParams.sfzq !== null) params.append('sfzq', queryParams.sfzq);
  params.append('pageNum', '1');
  params.append('pageSize', '9999');

  window.open(`/lowCode/data/${tableName.value}/export?${params.toString()}`, '_blank');
  ElMessage.success('导出已开始，请查看浏览器下载');
};

// ==================== 删除功能 ====================
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该试题选项？', '提示', { type: 'warning' });
    const idx = allMockData.findIndex(d => d.id === row.id);
    if (idx !== -1) {
      allMockData.splice(idx, 1);
      ElMessage.success('删除成功');
      getList();
    }
  } catch (error) {
    console.log('取消删除');
  }
};

// ==================== 生命周期 ====================
onMounted(() => {
  getList();
  loadQuestionList();
});
</script>

<style scoped>
.page-container {
  display: flex;
  height: 100%;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
  overflow: hidden;
}

/* 左侧分类树面板 */
.left-tree-panel {
  width: 220px;
  min-width: 220px;
  background: #ffffff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
  scrollbar-width: thin;
}

.tree-panel-header {
  display: flex;
  align-items: center;
  padding: 16px 16px 12px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  border-bottom: 1px solid #f0f0f0;
}

.tree-panel-header i {
  margin-right: 8px;
  color: #409eff;
  font-size: 18px;
}

.tree-card-container {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.tree-card {
  cursor: pointer;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 12px 14px;
  transition: all 0.25s ease;
  background: #ffffff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.05);
}

.tree-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.15);
  transform: translateY(-1px);
}

.tree-card-active {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.25);
}

.tree-card-root {
  background: #f8fafc;
  border-width: 2px;
  border-color: #c6e2ff;
}

.tree-card-content {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tree-card-icon {
  width: 32px;
  height: 32px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f7ff;
  color: #409eff;
  font-size: 16px;
  flex-shrink: 0;
}

.tree-card-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  overflow: hidden;
}

.tree-card-name {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.tree-card-count {
  font-size: 12px;
  color: #909399;
}

/* 右侧内容面板 */
.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 16px;
  gap: 12px;
}

.query-toolbar-wrapper {
  background: #ffffff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
  margin-right: 16px;
}

.toolbar-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.table-wrapper {
  flex: 1;
  background: #ffffff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

/* 弹窗表单 */
.dialog-form-container {
  padding: 10px 0;
}

.stxx-form {
  max-width: 100%;
}

.relate-field-wrapper {
  display: flex;
  gap: 8px;
  width: 100%;
}

/* 试题选择弹窗 */
.question-select-container {
  padding: 8px 0;
}

/* 高级查询抽屉 */
.advanced-query-content {
  padding: 8px 0;
}

.advanced-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

/* 导入弹窗 */
.import-container {
  padding: 10px 0;
}

.import-buttons {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 20px;
}

/* 滚动条优化 */
.left-tree-panel::-webkit-scrollbar {
  width: 4px;
}

.left-tree-panel::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 4px;
}

.table-wrapper :deep(.el-table) {
  flex: 1;
}

.table-wrapper :deep(.el-table__body-wrapper) {
  scrollbar-width: thin;
}
</style>


















































































































































































































































































































































































































































































































