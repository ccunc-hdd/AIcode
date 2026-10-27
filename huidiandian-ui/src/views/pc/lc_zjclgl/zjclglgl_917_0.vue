<template>
  <title>组卷策略管理 - 在线学习考试系统</title>
  <meta name="keywords" content="组卷策略,在线考试,自动组卷,随机组卷,试题库">
  <meta name="description" content="组卷策略管理页面，支持配置自动或随机组卷规则，包括策略名称、所属试卷、抽题范围、知识点分布、题型数量、难度比例、分值设置、选项乱序、试题去重等，确保组卷过程可配置、可复用、可追溯。">

  <div class="app-container strategy-page">
    <!-- 左侧树区域 -->
    <div class="left-tree-panel">
      <!-- LC_DYNAMIC_START: tree_lc_zjclgl_category -->
      <el-tree
        ref="treeRef"
        :data="treeData"
        :props="treeProps"
        node-key="id"
        highlight-current
        default-expand-all
        :current-node-key="currentTreeNodeKey"
        @node-click="handleTreeNodeClick"
        class="strategy-tree"
        data-lc-type="tree"
        data-lc-category-type="lc_zjclgl_category_id"
        data-lc-desc="选择试题库分类树"
      >
        <template #default="{ node, data }">
          <div class="tree-node-card" :class="{ 'is-root': data.id === 0 }">
            <span class="tree-node-label">{{ data.name }}</span>
          </div>
        </template>
      </el-tree>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-content-panel">
      <!-- 查询条件与操作按钮区块 -->
      <div class="query-action-block">
        <!-- LC_DYNAMIC_START: query_lc_zjclgl -->
        <el-form
          :inline="true"
          :model="queryParams"
          label-width="0"
          class="query-form"
          data-lc-type="query"
          data-lc-desc="组卷策略查询过滤"
        >
          <el-form-item prop="title">
            <el-input
              v-model="queryParams.title"
              placeholder="策略名称"
              clearable
              @keyup.enter="handleQuery"
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item prop="clbh">
            <el-input
              v-model="queryParams.clbh"
              placeholder="策略编号"
              clearable
              @keyup.enter="handleQuery"
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item prop="nddj">
            <el-select
              v-model="queryParams.nddj"
              placeholder="请选择难度等级"
              clearable
              style="width: 160px"
            >
              <el-option label="全部" :value="null" />
              <el-option label="简单" :value="1" />
              <el-option label="中等" :value="2" />
              <el-option label="困难" :value="3" />
            </el-select>
          </el-form-item>
          <el-form-item prop="category_id">
            <el-select
              v-model="queryParams.category_id"
              placeholder="请选择选择试题库"
              clearable
              style="width: 180px"
            >
              <el-option label="全部" :value="null" />
              <el-option
                v-for="item in categoryOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区 -->
        <div class="action-buttons">
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
          <el-button icon="Operation" @click="drawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="Plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="Edit" @click="handleEdit">修改</el-button>
          <el-button type="info" icon="View" @click="handleView">查看</el-button>
          <el-button type="primary" icon="CopyDocument" @click="handleCopy">复制</el-button>
          <el-button type="primary" icon="Upload" @click="importDialogVisible = true">导入</el-button>
          <el-button type="primary" icon="Download" @click="handleExport">导出</el-button>
          <el-button type="danger" icon="Delete" @click="handleDelete">删除</el-button>
        </div>
      </div>

      <!-- 数据列表区域 -->
      <!-- LC_DYNAMIC_START: table_lc_zjclgl -->
      <el-table
        :data="dataList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        style="width: 100%"
        data-lc-type="table"
        data-lc-table="lc_zjclgl"
        data-lc-desc="组卷策略列表"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column label="策略编号" min-width="180">
          <template #default="{ row }">
            <el-link type="primary" @click="handleViewByLink(row)">{{ row.clbh }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="策略名称" width="220" show-overflow-tooltip />
        <el-table-column label="选择试题库" width="140" align="center">
          <template #default="{ row }">
            {{ getCategoryName(row.category_id) }}
          </template>
        </el-table-column>
        <el-table-column prop="cjsl" label="抽题数量" width="100" align="center" />
        <el-table-column label="难度等级" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getNddjTagType(row.nddj)" size="small">{{ getNddjName(row.nddj) }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        class="pagination-wrap"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 表单弹窗（添加/修改/查看/复制） -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      append-to-body
      @close="handleDialogClose"
      class="strategy-dialog"
    >
      <!-- LC_DYNAMIC_START: form_lc_zjclgl -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        class="strategy-form"
        :disabled="formMode === 'view'"
        data-lc-type="form"
        data-lc-table="lc_zjclgl"
        data-lc-desc="组卷策略保存表单"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="策略名称" prop="title">
              <el-input v-model="form.title" placeholder="请输入策略名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="策略编号" prop="clbh">
              <el-input v-model="form.clbh" placeholder="请输入策略编号" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选择试题库" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择试题库" style="width: 100%">
                <el-option
                  v-for="item in categoryOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="抽题数量" prop="cjsl">
              <el-input-number v-model="form.cjsl" :min="1" :max="500" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="难度等级" prop="nddj">
              <el-select v-model="form.nddj" placeholder="请选择难度等级" style="width: 100%">
                <el-option label="简单" :value="1" />
                <el-option label="中等" :value="2" />
                <el-option label="困难" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="备注说明" prop="summary">
              <el-input
                v-model="form.summary"
                type="textarea"
                :rows="4"
                placeholder="请输入备注说明"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm">保存</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入组卷策略"
      width="500px"
      destroy-on-close
      append-to-body
      @close="handleImportDialogClose"
    >
      <div class="import-content">
        <el-button icon="Download" @click="handleDownloadTemplate">下载模板</el-button>
        <el-upload
          :action="uploadUrl"
          :headers="uploadHeaders"
          :on-success="handleImportSuccess"
          :on-error="handleImportError"
          accept=".xlsx,.xls"
          style="margin-top: 16px; width: 100%"
        >
          <el-button type="primary" icon="Upload">选择文件上传</el-button>
        </el-upload>
      </div>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      direction="rtl"
      size="400px"
      append-to-body
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_zjclgl -->
      <el-form :model="queryParams" label-width="90px" data-lc-type="query" data-lc-desc="组卷策略高级查询">
        <el-form-item label="策略名称" prop="title">
          <el-input v-model="queryParams.title" placeholder="请输入策略名称" clearable />
        </el-form-item>
        <el-form-item label="策略编号" prop="clbh">
          <el-input v-model="queryParams.clbh" placeholder="请输入策略编号" clearable />
        </el-form-item>
        <el-form-item label="难度等级" prop="nddj">
          <el-select v-model="queryParams.nddj" placeholder="请选择难度等级" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option label="简单" :value="1" />
            <el-option label="中等" :value="2" />
            <el-option label="困难" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择试题库" prop="category_id">
          <el-select v-model="queryParams.category_id" placeholder="请选择选择试题库" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option
              v-for="item in categoryOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="备注说明" prop="summary">
          <el-input v-model="queryParams.summary" placeholder="请输入备注说明" clearable />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="drawerVisible = false">取消</el-button>
          <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';

// ==================== 常量与选项 ====================
const tableName = 'lc_zjclgl';

// 选择试题库分类选项（对应左侧树节点）
const categoryOptions = [
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' },
  { id: 3, name: '公共题库' },
  { id: 4, name: '专业题库' },
  { id: 5, name: '课程题库' },
  { id: 6, name: '考试题库' },
  { id: 7, name: '自建题库' }
];

// 难度等级选项
const nddjOptions = [
  { value: 1, label: '简单', tagType: 'success' },
  { value: 2, label: '中等', tagType: 'warning' },
  { value: 3, label: '困难', tagType: 'danger' }
];

// 左侧树数据
const treeData = [
  {
    id: 0,
    name: '全部选择试题库',
    children: [
      { id: 1, name: '分类1' },
      { id: 2, name: '分类2' },
      { id: 3, name: '公共题库' },
      { id: 4, name: '专业题库' },
      { id: 5, name: '课程题库' },
      { id: 6, name: '考试题库' },
      { id: 7, name: '自建题库' }
    ]
  }
];

const treeProps = { label: 'name', children: 'children', value: 'id' };

// ==================== 响应式数据 ====================
const loading = ref(false);
const dialogVisible = ref(false);
const importDialogVisible = ref(false);
const drawerVisible = ref(false);
const formRef = ref(null);
const treeRef = ref(null);
const selectedRows = ref([]);
const currentTreeNodeKey = ref(0);

const formMode = ref('add'); // add | edit | view | copy
const dialogTitle = computed(() => {
  const map = { add: '添加组卷策略', edit: '修改组卷策略', view: '查看组卷策略', copy: '复制组卷策略' };
  return map[formMode.value] || '组卷策略';
});

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: null,
  clbh: null,
  nddj: null,
  category_id: null,
  summary: null
});

// 表单对象
const form = reactive({
  id: null,
  title: '',
  clbh: '',
  category_id: null,
  cjsl: 50,
  nddj: 2,
  summary: ''
});

// 表单验证规则
const rules = {
  title: [{ required: true, message: '请输入策略名称', trigger: 'blur' }],
  clbh: [{ required: true, message: '请输入策略编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试题库', trigger: 'change' }],
  cjsl: [{ required: true, message: '请输入抽题数量', trigger: 'blur' }],
  nddj: [{ required: true, message: '请选择难度等级', trigger: 'change' }]
};

// 上传相关
const uploadUrl = `/lowCode/data/${tableName}/import`;
const uploadHeaders = {};

// ==================== Mock 数据 ====================
const allMockData = [
  { id: 1, title: '数学期末考试组卷策略', summary: '用于数学期末考试自动组卷，覆盖高数、线代、概率统计等章节', category_id: 3, clbh: 'ZJCL20240001', cjsl: 50, nddj: 2 },
  { id: 2, title: '英语四级模拟考试策略', summary: '英语四级模拟考试组卷，侧重阅读理解和听力训练', category_id: 4, clbh: 'ZJCL20240002', cjsl: 80, nddj: 2 },
  { id: 3, title: '计算机基础课程考试策略', summary: '计算机基础课程期末考试组卷，涵盖计算机组成原理、操作系统等', category_id: 5, clbh: 'ZJCL20240003', cjsl: 60, nddj: 1 },
  { id: 4, title: '数据结构期中考试策略', summary: '数据结构期中考试组卷，重点考察二叉树、图、排序算法', category_id: 5, clbh: 'ZJCL20240004', cjsl: 40, nddj: 3 },
  { id: 5, title: '公共基础知识测试策略', summary: '公共基础知识测试组卷，包括政治、经济、法律等模块', category_id: 3, clbh: 'ZJCL20240005', cjsl: 100, nddj: 1 },
  { id: 6, title: '专业课程综合考试策略', summary: '专业课程综合考试组卷，整合多门专业核心课程知识点', category_id: 4, clbh: 'ZJCL20240006', cjsl: 70, nddj: 3 },
  { id: 7, title: '自建题库精选组卷策略', summary: '从自建题库中精选高质量试题进行组卷', category_id: 7, clbh: 'ZJCL20240007', cjsl: 30, nddj: 2 },
  { id: 8, title: '课程题库随机抽题策略', summary: '从课程题库中随机抽取试题，保证题型分布均匀', category_id: 5, clbh: 'ZJCL20240008', cjsl: 55, nddj: 1 },
  { id: 9, title: '考试题库综合组卷策略', summary: '考试题库综合组卷，难度适中，适合正式考试使用', category_id: 6, clbh: 'ZJCL20240009', cjsl: 90, nddj: 2 },
  { id: 10, title: '分类1基础组卷策略', summary: '分类1题库基础组卷，用于日常练习和单元测试', category_id: 1, clbh: 'ZJCL20240010', cjsl: 35, nddj: 1 },
  { id: 11, title: '分类2进阶组卷策略', summary: '分类2题库进阶组卷，难度较高，适合选拔考试', category_id: 2, clbh: 'ZJCL20240011', cjsl: 45, nddj: 3 },
  { id: 12, title: '综合能力评估组卷策略', summary: '综合能力评估组卷，覆盖多个试题库，全面考察', category_id: 6, clbh: 'ZJCL20240012', cjsl: 120, nddj: 3 }
];

let dataSource = [...allMockData];
const dataList = ref([]);
const total = ref(0);

// ==================== 方法 ====================
const getCategoryName = (categoryId) => {
  const item = categoryOptions.find((c) => c.id === categoryId);
  return item ? item.name : '-';
};

const getNddjName = (nddj) => {
  const item = nddjOptions.find((n) => n.value === nddj);
  return item ? item.label : '-';
};

const getNddjTagType = (nddj) => {
  const item = nddjOptions.find((n) => n.value === nddj);
  return item ? item.tagType : 'info';
};

// 获取列表数据（mock 实现）
const getList = () => {
  loading.value = true;
  // 模拟API请求延迟
  setTimeout(() => {
    let filtered = [...dataSource];

    if (queryParams.title) {
      filtered = filtered.filter((item) => item.title.includes(queryParams.title));
    }
    if (queryParams.clbh) {
      filtered = filtered.filter((item) => item.clbh.includes(queryParams.clbh));
    }
    if (queryParams.nddj !== null && queryParams.nddj !== undefined && queryParams.nddj !== '') {
      filtered = filtered.filter((item) => item.nddj === queryParams.nddj);
    }
    if (queryParams.category_id !== null && queryParams.category_id !== undefined && queryParams.category_id !== '') {
      filtered = filtered.filter((item) => item.category_id === queryParams.category_id);
    }
    if (queryParams.summary) {
      filtered = filtered.filter((item) => item.summary && item.summary.includes(queryParams.summary));
    }

    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

// 查询
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

// 重置
const handleReset = () => {
  queryParams.title = null;
  queryParams.clbh = null;
  queryParams.nddj = null;
  queryParams.category_id = null;
  queryParams.summary = null;
  queryParams.pageNum = 1;
  currentTreeNodeKey.value = 0;
  treeRef.value && treeRef.value.setCurrentKey(0);
  getList();
};

// 高级查询
const handleAdvancedQuery = () => {
  drawerVisible.value = false;
  queryParams.pageNum = 1;
  getList();
};

// 树节点点击
const handleTreeNodeClick = (data) => {
  currentTreeNodeKey.value = data.id;
  queryParams.category_id = data.id === 0 ? null : data.id;
  queryParams.pageNum = 1;
  getList();
};

// 表格选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 添加
const handleAdd = () => {
  formMode.value = 'add';
  Object.assign(form, {
    id: null,
    title: '',
    clbh: '',
    category_id: null,
    cjsl: 50,
    nddj: 2,
    summary: ''
  });
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value && formRef.value.clearValidate();
  });
};

// 修改
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'edit';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    clbh: row.clbh,
    category_id: row.category_id,
    cjsl: row.cjsl,
    nddj: row.nddj,
    summary: row.summary
  });
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value && formRef.value.clearValidate();
  });
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'view';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    clbh: row.clbh,
    category_id: row.category_id,
    cjsl: row.cjsl,
    nddj: row.nddj,
    summary: row.summary
  });
  dialogVisible.value = true;
};

// 通过链接查看
const handleViewByLink = (row) => {
  formMode.value = 'view';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    clbh: row.clbh,
    category_id: row.category_id,
    cjsl: row.cjsl,
    nddj: row.nddj,
    summary: row.summary
  });
  dialogVisible.value = true;
};

// 复制
const handleCopy = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行复制');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'copy';
  Object.assign(form, {
    id: null,
    title: row.title + '（副本）',
    clbh: '',
    category_id: row.category_id,
    cjsl: row.cjsl,
    nddj: row.nddj,
    summary: row.summary
  });
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value && formRef.value.clearValidate();
  });
};

// 删除
const handleDelete = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请至少勾选一条数据进行删除');
    return;
  }
  const ids = selectedRows.value.map((row) => row.id);
  ElMessageBox.confirm(
    `确认删除选中的 ${ids.length} 条组卷策略数据吗？`,
    '删除确认',
    { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
  )
    .then(() => {
      // mock 删除
      dataSource = dataSource.filter((item) => !ids.includes(item.id));
      selectedRows.value = [];
      ElMessage.success('删除成功');
      getList();
    })
    .catch(() => {});
};

// 导出
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.clbh) params.append('clbh', queryParams.clbh);
  if (queryParams.nddj !== null && queryParams.nddj !== undefined) params.append('nddj', queryParams.nddj);
  if (queryParams.category_id !== null && queryParams.category_id !== undefined) params.append('category_id', queryParams.category_id);
  if (queryParams.summary) params.append('summary', queryParams.summary);
  const queryString = params.toString();
  const url = `/lowCode/data/${tableName}/export${queryString ? '?' + queryString : ''}`;
  window.open(url, '_blank');
};

// 下载导入模板
const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

// 导入成功
const handleImportSuccess = () => {
  ElMessage.success('导入成功');
  importDialogVisible.value = false;
  getList();
};

// 导入失败
const handleImportError = () => {
  ElMessage.error('导入失败，请检查文件格式');
};

// 提交表单
const submitForm = async () => {
  try {
    await formRef.value.validate();
    if (formMode.value === 'add' || formMode.value === 'copy') {
      // mock 新增
      const newId = Math.max(...dataSource.map((item) => item.id), 0) + 1;
      const newRow = {
        id: newId,
        title: form.title,
        clbh: form.clbh,
        category_id: form.category_id,
        cjsl: form.cjsl,
        nddj: form.nddj,
        summary: form.summary
      };
      dataSource.push(newRow);
      ElMessage.success('新增成功');
    } else if (formMode.value === 'edit') {
      // mock 修改
      const index = dataSource.findIndex((item) => item.id === form.id);
      if (index !== -1) {
        dataSource[index] = {
          id: form.id,
          title: form.title,
          clbh: form.clbh,
          category_id: form.category_id,
          cjsl: form.cjsl,
          nddj: form.nddj,
          summary: form.summary
        };
      }
      ElMessage.success('修改成功');
    }
    dialogVisible.value = false;
    getList();
  } catch (error) {
    // 验证失败
  }
};

// 弹窗关闭统一处理
const handleDialogClose = () => {
  getList();
};

// 导入弹窗关闭
const handleImportDialogClose = () => {
  getList();
};

// ==================== 生命周期 ====================
onMounted(() => {
  getList();
});
</script>

<style scoped>
.strategy-page {
  display: flex;
  gap: 16px;
  padding: 16px;
  min-height: calc(100vh - 80px);
  background: #f5f7fa;
}

/* 左侧树面板 */
.left-tree-panel {
  width: 220px;
  min-width: 220px;
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  overflow-y: auto;
}

.strategy-tree {
  background: transparent;
}

.strategy-tree :deep(.el-tree-node__content) {
  height: auto;
  padding: 4px 0;
  background: transparent;
}

.strategy-tree :deep(.el-tree-node__content:hover) {
  background: transparent;
}

.strategy-tree :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: transparent;
}

.tree-node-card {
  width: 100%;
  padding: 10px 14px;
  margin: 4px 0;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  transition: all 0.2s;
  cursor: pointer;
}

.tree-node-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tree-node-card.is-root {
  background: linear-gradient(135deg, #e8f4fd 0%, #d4e9fc 100%);
  border-color: #409eff;
  font-weight: 600;
}

.strategy-tree :deep(.el-tree-node.is-current > .el-tree-node__content .tree-node-card) {
  border-color: #409eff;
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
  box-shadow: 0 2px 10px rgba(64, 158, 255, 0.3);
}

.tree-node-label {
  font-size: 14px;
  color: #333;
}

/* 右侧内容面板 */
.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

/* 查询与操作按钮区块 */
.query-action-block {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.query-form :deep(.el-form-item) {
  margin-right: 12px;
  margin-bottom: 0;
}

.query-form :deep(.el-form-item:last-child) {
  margin-right: 0;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

.action-buttons .el-button {
  margin-left: 0;
}

/* 表格区域 */
.el-table {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  padding: 12px 0;
}

/* 弹窗样式 */
.strategy-dialog :deep(.el-dialog) {
  height: 90%;
  display: flex;
  flex-direction: column;
}

.strategy-dialog :deep(.el-dialog__body) {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}

.strategy-form {
  max-width: 100%;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.import-content {
  padding: 8px 0;
}

/* 滚动条美化 */
.left-tree-panel::-webkit-scrollbar,
.strategy-dialog :deep(.el-dialog__body)::-webkit-scrollbar {
  width: 6px;
}

.left-tree-panel::-webkit-scrollbar-thumb,
.strategy-dialog :deep(.el-dialog__body)::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

.left-tree-panel::-webkit-scrollbar-track,
.strategy-dialog :deep(.el-dialog__body)::-webkit-scrollbar-track {
  background: transparent;
}

.left-tree-panel {
  scrollbar-width: thin;
}
</style>


















































































































































































































































































































































































































































































































