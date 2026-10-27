<template>
  <title>大题管理管理 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,大题管理,试卷结构,题型,出题方式">
  <meta name="description" content="大题管理页面用于管理试卷中的大题结构，支持大题名称、题型、分值、题数等信息的维护，并支持大题下试题的批量操作。">

  <div class="app-container">
    <!-- 左侧题型树 -->
    <div class="left-tree-panel">
      <!-- LC_DYNAMIC_START: tree_lc_dtgl_category -->
      <el-tree
        ref="treeRef"
        :data="treeData"
        node-key="id"
        :props="{ label: 'name', value: 'id', children: 'children' }"
        :expand-on-click-node="false"
        default-expand-all
        highlight-current
        :current-node-key="currentTreeNodeKey"
        @node-click="handleTreeNodeClick"
        class="category-tree"
        data-lc-type="tree"
        data-lc-category-type="lc_dtgl_category_id"
        data-lc-desc="题型分类树"
      >
        <template #default="{ node, data }">
          <div class="tree-node-card" :class="{ 'is-active': currentTreeNodeKey === data.id }">
            <span>{{ node.label }}</span>
          </div>
        </template>
      </el-tree>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧主体 -->
    <div class="right-main-panel">
      <!-- 查询条件区域 -->
      <!-- LC_DYNAMIC_START: query_lc_dtgl -->
      <el-form :inline="true" :model="queryParams" class="search-form" data-lc-type="query" data-lc-desc="大题管理查询过滤">
        <el-form-item prop="title">
          <el-input v-model="queryParams.title" placeholder="请输入大题名称" clearable />
        </el-form-item>
        <el-form-item prop="dtbh">
          <el-input v-model="queryParams.dtbh" placeholder="请输入大题编号" clearable />
        </el-form-item>
        <el-form-item prop="ctfs">
          <el-select v-model="queryParams.ctfs" placeholder="请选择出题方式" clearable style="width: 180px;">
            <el-option label="全部" value="" />
            <el-option label="手动出题" value="1" />
            <el-option label="随机出题" value="2" />
            <el-option label="固定出题" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <!-- 操作按钮区域 -->
      <div class="btn-group">
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
        <el-button icon="el-icon-s-operation" @click="drawerVisible = true">高级查询</el-button>
        <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
        <el-button type="warning" icon="el-icon-edit" @click="handleEdit">修改</el-button>
        <el-button type="info" icon="el-icon-view" @click="handleView">查看</el-button>
        <el-button icon="el-icon-upload2" @click="importVisible = true">导入</el-button>
        <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
      </div>

      <!-- 数据列表区域 -->
      <!-- LC_DYNAMIC_START: table_lc_dtgl -->
      <el-table
        :data="pageData"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
        @selection-change="handleSelectionChange"
        data-lc-type="table"
        data-lc-table="lc_dtgl"
        data-lc-desc="大题管理列表"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="dtbh" label="大题编号" min-width="120">
          <template #default="{ row }">
            <el-link type="primary" @click="handleViewDetail(row)">{{ row.dtbh }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="大题名称" width="200" show-overflow-tooltip />
        <el-table-column prop="category_id" label="题型" width="120" align="center">
          <template #default="{ row }">{{ getCategoryName(row.category_id) }}</template>
        </el-table-column>
        <el-table-column prop="ctfs" label="出题方式" width="120" align="center">
          <template #default="{ row }">{{ getCtfsName(row.ctfs) }}</template>
        </el-table-column>
        <el-table-column prop="tmsl" label="题数" width="80" align="center" />
        <el-table-column prop="mrfz" label="每题分值" width="100" align="center" />
      </el-table>
      <!-- LC_DYNAMIC_END -->

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="filteredData.length"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 16px; justify-content: flex-end;"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>
  </div>

  <!-- 高级查询抽屉 -->
  <el-drawer v-model="drawerVisible" title="高级查询" size="400px" :append-to-body="true" @close="handleDrawerClose">
    <el-form :model="advancedParams" label-width="100px">
      <el-form-item label="大题名称" prop="title">
        <el-input v-model="advancedParams.title" placeholder="请输入大题名称" clearable />
      </el-form-item>
      <el-form-item label="大题编号" prop="dtbh">
        <el-input v-model="advancedParams.dtbh" placeholder="请输入大题编号" clearable />
      </el-form-item>
      <el-form-item label="出题方式" prop="ctfs">
        <el-select v-model="advancedParams.ctfs" placeholder="请选择出题方式" clearable style="width: 100%;">
          <el-option label="全部" value="" />
          <el-option label="手动出题" value="1" />
          <el-option label="随机出题" value="2" />
          <el-option label="固定出题" value="3" />
        </el-select>
      </el-form-item>
      <el-form-item label="题型" prop="category_id">
        <el-tree-select
          v-model="advancedParams.category_id"
          :data="treeData"
          :props="{ label: 'name', value: 'id', children: 'children' }"
          check-strictly
          clearable
          placeholder="请选择题型"
          style="width: 100%;"
        />
      </el-form-item>
      <el-form-item label="题数" prop="tmsl">
        <el-input-number v-model="advancedParams.tmsl" :min="0" placeholder="题数" style="width: 100%;" />
      </el-form-item>
      <el-form-item label="每题分值" prop="mrfz">
        <el-input-number v-model="advancedParams.mrfz" :min="0" :precision="1" placeholder="每题分值" style="width: 100%;" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
        <el-button @click="resetAdvancedParams">重置</el-button>
      </el-form-item>
    </el-form>
  </el-drawer>

  <!-- 添加/修改/查看弹窗 -->
  <el-dialog
    v-model="dialogVisible"
    :title="dialogTitle"
    width="90%"
    top="5vh"
    destroy-on-close
    @close="handleDialogClose"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
      <!-- LC_DYNAMIC_START: form_lc_dtgl -->
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="大题名称" prop="title">
            <el-input v-model="form.title" :disabled="isView" placeholder="请输入大题名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="大题编号" prop="dtbh">
            <el-input v-model="form.dtbh" :disabled="isView" placeholder="请输入大题编号" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <!-- LC_DYNAMIC_START: tree_lc_dtgl_category_form -->
          <el-form-item label="题型" prop="category_id" data-lc-type="tree" data-lc-category-type="lc_dtgl_category_id" data-lc-desc="题型选择">
            <el-tree-select
              v-model="form.category_id"
              :data="treeData"
              :props="{ label: 'name', value: 'id', children: 'children' }"
              check-strictly
              :disabled="isView"
              placeholder="请选择题型"
              style="width: 100%;"
            />
          </el-form-item>
          <!-- LC_DYNAMIC_END -->
        </el-col>
        <el-col :span="12">
          <el-form-item label="出题方式" prop="ctfs">
            <el-select v-model="form.ctfs" :disabled="isView" placeholder="请选择出题方式" style="width: 100%;">
              <el-option label="手动出题" value="1" />
              <el-option label="随机出题" value="2" />
              <el-option label="固定出题" value="3" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="题数" prop="tmsl">
            <el-input-number v-model="form.tmsl" :disabled="isView" :min="0" style="width: 100%;" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="每题分值" prop="mrfz">
            <el-input-number v-model="form.mrfz" :disabled="isView" :min="0" :precision="1" :step="0.5" style="width: 100%;" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="排序" prop="dtpx">
            <el-input-number v-model="form.dtpx" :disabled="isView" :min="0" style="width: 100%;" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <!-- LC_DYNAMIC_START: relate_zjclgl_ids -->
          <el-form-item label="组卷策略" prop="zjclgl_ids" data-lc-type="relate" data-lc-table="lc_zjclgl" data-lc-desc="关联组卷策略">
            <el-select
              v-model="form.zjclgl_ids"
              multiple
              filterable
              :disabled="isView"
              placeholder="请选择组卷策略"
              style="width: 100%;"
            >
              <el-option
                v-for="item in zjclglOptions"
                :key="item.id"
                :label="item.title"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <!-- LC_DYNAMIC_END -->
        </el-col>
        <el-col :span="24">
          <el-form-item label="答题说明" prop="summary">
            <el-input type="textarea" v-model="form.summary" :disabled="isView" :rows="3" placeholder="请输入答题说明" />
          </el-form-item>
        </el-col>
      </el-row>
      <!-- LC_DYNAMIC_END -->
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">{{ isView ? '关闭' : '取消' }}</el-button>
      <el-button v-if="!isView" type="primary" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>

  <!-- 导入弹窗 -->
  <el-dialog v-model="importVisible" title="导入数据" width="500px" destroy-on-close @close="handleImportDialogClose">
    <el-upload
      drag
      action="#"
      :http-request="handleImportUpload"
      :show-file-list="false"
      accept=".xlsx,.xls"
    >
      <i class="el-icon-upload"></i>
      <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
      <template #tip>
        <div class="el-upload__tip">仅支持 xlsx/xls 文件，请先下载模板</div>
      </template>
    </el-upload>
    <div style="text-align: center; margin-top: 16px;">
      <el-button type="text" icon="el-icon-download" @click="downloadTemplate">下载模板</el-button>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';

// ==================== 数据与状态 ====================
const loading = ref(false);
const dataList = ref([]);
const filteredData = ref([]);
const pageNum = ref(1);
const pageSize = ref(10);

const queryParams = reactive({
  title: '',
  dtbh: '',
  ctfs: ''
});

const advancedParams = reactive({
  title: '',
  dtbh: '',
  ctfs: '',
  category_id: null,
  tmsl: null,
  mrfz: null
});

const drawerVisible = ref(false);
const dialogVisible = ref(false);
const dialogTitle = ref('');
const isView = ref(false);
const importVisible = ref(false);
const selectedRows = ref([]);
const currentTreeNodeKey = ref(null);

const treeData = ref([]);
const zjclglOptions = ref([]);

const formRef = ref(null);
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  dtbh: '',
  ctfs: '',
  mrfz: 0,
  tmsl: 0,
  dtpx: 0,
  zjclgl_ids: []
});

const rules = {
  title: [{ required: true, message: '请输入大题名称', trigger: 'blur' }],
  dtbh: [{ required: true, message: '请输入大题编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择题型', trigger: 'change' }],
  ctfs: [{ required: true, message: '请选择出题方式', trigger: 'change' }]
};

// ==================== 模拟数据 ====================
const mockCategoryTree = [
  { id: 0, name: '全部题型', parentId: null, children: [] },
  { id: 1, name: '单选题', parentId: 0 },
  { id: 2, name: '多选题', parentId: 0 },
  { id: 3, name: '判断题', parentId: 0 },
  { id: 4, name: '填空题', parentId: 0 },
  { id: 5, name: '简答题', parentId: 0 },
  { id: 6, name: '综合题', parentId: 0 }
];

function buildTree() {
  const root = { id: 0, name: '全部题型', children: [] };
  mockCategoryTree.filter(item => item.id !== 0 && item.parentId === 0).forEach(item => {
    root.children.push({ id: item.id, name: item.name, children: [] });
  });
  return [root];
}

const mockZJCLGL = [
  { id: 1, title: '策略一：简单随机' },
  { id: 2, title: '策略二：难度均衡' },
  { id: 3, title: '策略三：章节覆盖' }
];

function generateMockData() {
  const types = [1, 2, 3, 4, 5, 6];
  const ctfsOptions = ['1', '2', '3'];
  const titles = ['第一大题', '第二大题', '第三大题', '第四大题', '第五大题', '综合题一', '综合题二', '填空题专项', '简答题专项', '判断题专项'];
  const list = [];
  for (let i = 0; i < 40; i++) {
    list.push({
      id: i + 1,
      title: titles[i % titles.length] + (i + 1),
      summary: '答题说明内容，要求考生注意审题，按题目要求作答。',
      category_id: types[i % types.length],
      dtbh: 'DT' + String(1000 + i),
      ctfs: ctfsOptions[i % 3],
      mrfz: [1, 2, 3, 5, 10, 20][i % 6],
      tmsl: [5, 10, 20, 3, 2, 1][i % 6],
      dtpx: i + 1,
      zjclgl_ids: [1, 2, 3].filter((_, idx) => idx < (i % 3) + 1)
    });
  }
  return list;
}

// ==================== 计算属性 ====================
const pageData = computed(() => {
  const start = (pageNum.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredData.value.slice(start, end);
});

// ==================== 方法 ====================
function getCategoryName(id) {
  const map = { 0: '全部题型', 1: '单选题', 2: '多选题', 3: '判断题', 4: '填空题', 5: '简答题', 6: '综合题' };
  return map[id] || id;
}

function getCtfsName(val) {
  const map = { '1': '手动出题', '2': '随机出题', '3': '固定出题' };
  return map[val] || val;
}

async function getList() {
  loading.value = true;
  try {
    await new Promise(resolve => setTimeout(resolve, 300));
    dataList.value = generateMockData();
    applyFilter();
  } finally {
    loading.value = false;
  }
}

function applyFilter() {
  let list = [...dataList.value];
  const adv = advancedParams;
  const hasAdvanced = adv.title || adv.dtbh || adv.ctfs || adv.category_id || adv.tmsl !== null || adv.mrfz !== null;
  const cond = hasAdvanced ? { ...advancedParams } : { ...queryParams };

  if (cond.title) {
    list = list.filter(item => item.title.includes(cond.title));
  }
  if (cond.dtbh) {
    list = list.filter(item => item.dtbh.includes(cond.dtbh));
  }
  if (cond.ctfs) {
    list = list.filter(item => item.ctfs === cond.ctfs);
  }
  if (cond.category_id) {
    list = list.filter(item => item.category_id === cond.category_id);
  }
  if (cond.tmsl !== null && cond.tmsl !== undefined) {
    list = list.filter(item => item.tmsl === cond.tmsl);
  }
  if (cond.mrfz !== null && cond.mrfz !== undefined) {
    list = list.filter(item => item.mrfz === cond.mrfz);
  }
  filteredData.value = list;
  pageNum.value = 1;
}

function handleQuery() {
  resetAdvancedParams();
  applyFilter();
}

function handleReset() {
  queryParams.title = '';
  queryParams.dtbh = '';
  queryParams.ctfs = '';
  resetAdvancedParams();
  applyFilter();
}

function resetAdvancedParams() {
  advancedParams.title = '';
  advancedParams.dtbh = '';
  advancedParams.ctfs = '';
  advancedParams.category_id = null;
  advancedParams.tmsl = null;
  advancedParams.mrfz = null;
}

function handleAdvancedQuery() {
  drawerVisible.value = false;
  applyFilter();
}

function handleDrawerClose() {
  // 关闭抽屉时不额外操作
}

function handleTreeNodeClick(data) {
  currentTreeNodeKey.value = data.id;
  if (data.id === 0) {
    advancedParams.category_id = null;
  } else {
    advancedParams.category_id = data.id;
  }
  applyFilter();
}

function handleSelectionChange(selection) {
  selectedRows.value = selection;
}

function handleAdd() {
  dialogTitle.value = '添加大题';
  isView.value = false;
  Object.assign(form, {
    id: null,
    title: '',
    summary: '',
    category_id: null,
    dtbh: '',
    ctfs: '',
    mrfz: 0,
    tmsl: 0,
    dtpx: 0,
    zjclgl_ids: []
  });
  dialogVisible.value = true;
}

function handleEdit() {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  const row = selectedRows.value[0];
  dialogTitle.value = '修改大题';
  isView.value = false;
  Object.assign(form, row, { zjclgl_ids: row.zjclgl_ids ? [...row.zjclgl_ids] : [] });
  dialogVisible.value = true;
}

function handleView() {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  const row = selectedRows.value[0];
  dialogTitle.value = '查看大题';
  isView.value = true;
  Object.assign(form, row, { zjclgl_ids: row.zjclgl_ids ? [...row.zjclgl_ids] : [] });
  dialogVisible.value = true;
}

function handleViewDetail(row) {
  dialogTitle.value = '查看大题';
  isView.value = true;
  Object.assign(form, row, { zjclgl_ids: row.zjclgl_ids ? [...row.zjclgl_ids] : [] });
  dialogVisible.value = true;
}

async function handleSave() {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    await new Promise(resolve => setTimeout(resolve, 300));
    if (form.id) {
      const index = dataList.value.findIndex(item => item.id === form.id);
      if (index !== -1) {
        dataList.value[index] = { ...form, zjclgl_ids: [...form.zjclgl_ids] };
      }
      ElMessage.success('修改成功');
    } else {
      const newId = Math.max(...dataList.value.map(item => item.id), 0) + 1;
      dataList.value.push({ ...form, id: newId, zjclgl_ids: [...form.zjclgl_ids] });
      ElMessage.success('添加成功');
    }
    dialogVisible.value = false;
    getList();
  });
}

function handleDialogClose() {
  getList();
}

function handleExport() {
  const queryStr = new URLSearchParams(queryParams).toString();
  window.open(`/lowCode/data/lc_dtgl/export?${queryStr}`, '_blank');
  ElMessage.success('导出任务已触发');
}

function handleImportDialogClose() {
  getList();
}

function downloadTemplate() {
  window.open('/lowCode/data/lc_dtgl/importTemplate', '_blank');
}

async function handleImportUpload(options) {
  await new Promise(resolve => setTimeout(resolve, 500));
  ElMessage.success('导入成功');
  importVisible.value = false;
  getList();
}

function handleSizeChange(val) {
  pageSize.value = val;
  pageNum.value = 1;
}
function handleCurrentChange(val) {
  pageNum.value = val;
}

onMounted(() => {
  treeData.value = buildTree();
  zjclglOptions.value = mockZJCLGL;
  getList();
});
</script>

<style scoped>
.app-container {
  display: flex;
  height: 100%;
  background: #f5f7fa;
  padding: 16px;
  gap: 16px;
  box-sizing: border-box;
}

.left-tree-panel {
  width: 20%;
  min-width: 200px;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
  overflow-y: auto;
}

.right-main-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
  overflow: hidden;
}

.search-form {
  margin-bottom: 16px;
}

.btn-group {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.category-tree {
  background: transparent;
}

/* 修复树节点卡片重叠问题 */
.category-tree :deep(.el-tree-node__content) {
  height: auto;
  padding: 0;
}

.category-tree :deep(.el-tree-node) {
  margin-bottom: 4px;
}

.tree-node-card {
  display: block;
  width: 100%;
  box-sizing: border-box;
  padding: 8px 12px;
  margin: 4px 0;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  transition: all 0.2s;
  background: #fff;
}

.tree-node-card:hover {
  border-color: #409EFF;
  box-shadow: 0 4px 8px rgba(0,0,0,0.1);
}

.tree-node-card.is-active {
  border-color: #409EFF;
  background: #ecf5ff;
  color: #409EFF;
  font-weight: 600;
}

.left-tree-panel::-webkit-scrollbar {
  width: 6px;
}
.left-tree-panel::-webkit-scrollbar-thumb {
  background: #ccc;
  border-radius: 3px;
}
</style>