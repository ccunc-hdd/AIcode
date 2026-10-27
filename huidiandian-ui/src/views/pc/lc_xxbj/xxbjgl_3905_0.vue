<template>
  <title>学习笔记管理 - 在线学习考试系统</title>
  <meta name="keywords" content="学习笔记,在线学习,笔记管理,课程笔记,复习状态">
  <meta name="description" content="学习笔记管理页面，用于管理学员在课程学习过程中记录的笔记，支持笔记检索、分类查看、公开私密设置及按课程章节维度统计笔记数量。">
  <div class="app-container">
    <!-- 左侧部门树区域 -->
    <div class="left-tree-panel">
      <!-- LC_DYNAMIC_START: tree_dept_filter -->
      <div class="tree-header" data-lc-type="tree" data-lc-desc="创建者所在部门树过滤">
        <i class="fa-solid fa-sitemap"></i>
        <span>创建者所在部门</span>
      </div>
      <div class="tree-body">
        <el-tree
          ref="deptTreeRef"
          :data="deptTreeData"
          :props="deptTreeProps"
          node-key="id"
          default-expand-all
          highlight-current
          :expand-on-click-node="false"
          @node-click="handleDeptNodeClick"
        >
          <template #default="{ node, data }">
            <div class="dept-tree-node" :class="{ 'is-active': selectedDeptId === data.id }">
              <i class="fa-solid" :class="data.id === 0 ? 'fa-building' : 'fa-folder'"></i>
              <span>{{ data.label }}</span>
            </div>
          </template>
        </el-tree>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-content-panel">
      <!-- LC_DYNAMIC_START: query_lc_xxbj -->
      <div class="query-section" data-lc-type="query" data-lc-desc="学习笔记查询过滤">
        <el-form :inline="true" :model="queryParams" class="query-form">
          <el-form-item label="笔记标题" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入笔记标题" clearable style="width: 180px;" />
          </el-form-item>
          <el-form-item label="复习状态" prop="category_id">
            <el-select v-model="queryParams.category_id" placeholder="请选择复习状态" clearable style="width: 150px;">
              <el-option label="全部" :value="null" />
              <el-option label="分类1" :value="1" />
              <el-option label="分类2" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否公开" prop="is_public">
            <el-select v-model="queryParams.is_public" placeholder="请选择是否公开" clearable style="width: 150px;">
              <el-option label="全部" :value="null" />
              <el-option label="公开" :value="true" />
              <el-option label="不公开" :value="false" />
            </el-select>
          </el-form-item>
          <el-form-item label="创建时间" prop="createTimeRange">
            <el-date-picker
              v-model="queryParams.createTimeRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
              style="width: 240px;"
            />
          </el-form-item>
        </el-form>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 操作按钮区域 -->
      <div class="action-section">
        <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
        <el-button icon="Refresh" @click="handleReset">重置</el-button>
        <el-button type="info" icon="Operation" @click="advancedDrawerVisible = true">高级查询</el-button>
        <el-button type="success" icon="Plus" @click="handleAdd">添加</el-button>
        <el-button type="warning" icon="Edit" @click="handleEdit">修改</el-button>
        <el-button type="primary" icon="View" @click="handleView">查看</el-button>
        <el-button type="info" icon="Upload" @click="importVisible = true">导入</el-button>
        <el-button type="info" icon="Download" @click="handleExport">导出</el-button>
        <el-button type="danger" icon="Delete" @click="handleDelete">删除</el-button>
      </div>

      <!-- LC_DYNAMIC_START: table_lc_xxbj -->
      <div class="table-section" data-lc-type="table" data-lc-table="lc_xxbj" data-lc-desc="学习笔记数据列表">
        <el-table
          :data="dataList"
          v-loading="loading"
          @selection-change="handleSelectionChange"
          border
          stripe
          style="width: 100%"
        >
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="title" label="笔记标题" min-width="200">
            <template #default="{ row }">
              <el-link type="primary" @click="handleTitleClick(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="category_id" label="复习状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.category_id === 1 ? 'success' : 'warning'" size="small">
                {{ row.category_id === 1 ? '分类1' : '分类2' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="is_public" label="是否公开" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.is_public ? 'primary' : 'info'" size="small">
                {{ row.is_public ? '公开' : '不公开' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="create_by" label="创建者" width="110" align="center" />
          <el-table-column prop="create_time" label="创建时间" width="170" align="center">
            <template #default="{ row }">{{ row.create_time }}</template>
          </el-table-column>
          <el-table-column prop="audit_state" label="数据审核状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="auditStateTagType(row.audit_state)" size="small">
                {{ auditStateText(row.audit_state) }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <Pagination
          v-show="total > 0"
          :total="total"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          @pagination="getList"
        />
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      direction="rtl"
      size="480px"
      :before-close="handleDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_xxbj -->
      <el-form :model="advancedParams" label-width="120px" class="advanced-form" data-lc-type="query" data-lc-desc="学习笔记高级查询">
        <el-form-item label="笔记标题" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入笔记标题" clearable />
        </el-form-item>
        <el-form-item label="笔记摘要" prop="summary">
          <el-input v-model="advancedParams.summary" placeholder="请输入笔记摘要" clearable />
        </el-form-item>
        <el-form-item label="复习状态" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择复习状态" clearable style="width: 100%;">
            <el-option label="分类1" :value="1" />
            <el-option label="分类2" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否公开" prop="is_public">
          <el-select v-model="advancedParams.is_public" placeholder="请选择是否公开" clearable style="width: 100%;">
            <el-option label="公开" :value="true" />
            <el-option label="不公开" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="数据审核状态" prop="audit_state">
          <el-select v-model="advancedParams.audit_state" placeholder="请选择审核状态" clearable style="width: 100%;">
            <el-option label="待审核" :value="0" />
            <el-option label="通过" :value="1" />
            <el-option label="驳回" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建者" prop="create_by">
          <el-select v-model="advancedParams.create_by" placeholder="请选择创建者" clearable filterable style="width: 100%;">
            <el-option v-for="u in userOptions" :key="u.id" :label="u.name" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建者所在部门" prop="create_dept">
          <el-tree-select
            v-model="advancedParams.create_dept"
            :data="deptTreeData"
            :props="deptTreeProps"
            node-key="id"
            check-strictly
            placeholder="请选择部门"
            clearable
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="创建者所在单位" prop="create_org">
          <el-input v-model="advancedParams.create_org" placeholder="请输入单位名称" clearable />
        </el-form-item>
        <el-form-item label="创建时间" prop="createTimeRange">
          <el-date-picker
            v-model="advancedParams.createTimeRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%;"
          />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="resetAdvancedQuery">重置</el-button>
        <el-button type="primary" @click="applyAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formDialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_xxbj -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        class="note-form"
        :disabled="formMode === 'view'"
        data-lc-type="form"
        data-lc-table="lc_xxbj"
        data-lc-desc="学习笔记保存表单"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="笔记标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入笔记标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="复习状态" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择复习状态" style="width: 100%;">
                <el-option label="分类1" :value="1" />
                <el-option label="分类2" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="笔记颜色" prop="note_color">
              <el-color-picker v-model="form.note_color" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否公开" prop="is_public">
              <el-switch v-model="form.is_public" active-text="公开" inactive-text="私密" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="笔记摘要" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入笔记摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件上传" prop="attachment">
              <FileUpload v-model="form.attachment" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="详细内容" prop="note_content">
              <Editor v-model="form.note_content" :disabled="formMode === 'view'" :min-height="300" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm" :loading="submitLoading">保存</el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importVisible"
      title="导入学习笔记"
      width="520px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="import-body">
        <el-button type="primary" icon="Download" @click="handleDownloadTemplate">下载模板</el-button>
        <el-divider />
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
          <div class="el-upload__text">将Excel文件拖到此处，或<em>点击选择文件</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持.xlsx或.xls格式文件，单次上传1个文件</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确认导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from '@/components/Pagination';
import FileUpload from '@/components/FileUpload';
import Editor from '@/components/Editor';

const route = useRoute();
const router = useRouter();

// ============ 常量 ============
const tableName = ref('lc_xxbj');

// ============ 左侧部门树 ============
const deptTreeRef = ref(null);
const selectedDeptId = ref(0);
const deptTreeProps = { label: 'label', value: 'id', children: 'children' };

const deptTreeData = ref([
  { id: 0, label: '全部创建者所在部门', children: [
    { id: 1, label: '研发部', children: [
      { id: 11, label: '前端组' },
      { id: 12, label: '后端组' }
    ]},
    { id: 2, label: '产品部' },
    { id: 3, label: '教学部' },
    { id: 4, label: '运营部' }
  ]},
  { id: 99, label: '未分配部门' }
]);

// ============ 查询参数 ============
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: '',
  category_id: null,
  is_public: null,
  createTimeRange: [],
  create_dept: null
});

const advancedParams = reactive({
  title: '',
  summary: '',
  category_id: null,
  is_public: null,
  audit_state: null,
  create_by: null,
  create_dept: null,
  create_org: '',
  createTimeRange: []
});

// ============ 用户选项（模拟） ============
const userOptions = ref([
  { id: 1, name: '张老师' },
  { id: 2, name: '李老师' },
  { id: 3, name: '王同学' },
  { id: 4, name: '赵同学' },
  { id: 5, name: '刘同学' }
]);

// ============ 列表数据 ============
const dataList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRows = ref([]);

// ============ 表单 ============
const formDialogVisible = ref(false);
const formMode = ref('add'); // add | edit | view
const formDialogTitle = computed(() => {
  const map = { add: '添加学习笔记', edit: '修改学习笔记', view: '查看学习笔记' };
  return map[formMode.value] || '学习笔记';
});
const submitLoading = ref(false);
const formRef = ref(null);

const defaultForm = () => ({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  note_content: '',
  is_public: false,
  note_color: '#409EFF',
  create_by: '',
  create_dept: null,
  create_time: '',
  audit_state: 0
});

const form = reactive(defaultForm());

const rules = reactive({
  title: [{ required: true, message: '请输入笔记标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择复习状态', trigger: 'change' }],
  note_content: [{ required: true, message: '请输入详细内容', trigger: 'blur' }]
});

// ============ 导入 ============
const importVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const selectedFile = ref(null);

// ============ 高级查询抽屉 ============
const advancedDrawerVisible = ref(false);

// ============ 审核状态辅助 ============
const auditStateTagType = (state) => {
  const map = { 0: 'info', 1: 'success', 2: 'danger' };
  return map[state] || 'info';
};
const auditStateText = (state) => {
  const map = { 0: '待审核', 1: '通过', 2: '驳回' };
  return map[state] || '待审核';
};

// ============ 方法 ============
const getList = () => {
  loading.value = true;
  // 模拟异步请求
  setTimeout(() => {
    const mockData = generateMockData();
    // 应用查询过滤
    let filtered = [...mockData];
    if (queryParams.title) {
      filtered = filtered.filter(item => item.title.includes(queryParams.title));
    }
    if (queryParams.category_id) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.is_public !== null && queryParams.is_public !== undefined) {
      filtered = filtered.filter(item => item.is_public === queryParams.is_public);
    }
    if (queryParams.createTimeRange && queryParams.createTimeRange.length === 2) {
      const [start, end] = queryParams.createTimeRange;
      filtered = filtered.filter(item => item.create_time >= start && item.create_time <= end + ' 23:59:59');
    }
    if (selectedDeptId.value && selectedDeptId.value !== 0 && selectedDeptId.value !== 99) {
      filtered = filtered.filter(item => item.create_dept === selectedDeptId.value);
    } else if (selectedDeptId.value === 99) {
      filtered = filtered.filter(item => !item.create_dept);
    }
    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

const generateMockData = () => {
  const depts = [1, 11, 12, 2, 3, 4, null];
  const creators = ['张老师', '李老师', '王同学', '赵同学', '刘同学'];
  const titles = [
    'JavaScript闭包深入理解笔记',
    'Vue3组合式API学习心得',
    'CSS Flexbox布局总结',
    '网络协议TCP/IP基础笔记',
    '数据库索引优化实践',
    'React Hooks使用技巧',
    'Node.js异步编程笔记',
    '前端性能优化要点',
    'HTTP缓存机制详解',
    'TypeScript类型体操练习',
    '算法复杂度分析笔记',
    '微服务架构学习记录'
  ];
  const summaries = [
    '深入理解闭包的作用域链和执行上下文，结合实际案例分析了闭包在模块化和防抖节流中的应用。',
    '系统学习了Vue3的组合式API，对比了Options API的差异，总结了ref和reactive的使用场景。',
    '整理了Flexbox的常用属性和布局技巧，包含大量实战示例和注意事项。',
    '详细记录了TCP三次握手、四次挥手的流程，以及IP协议的基础概念。',
    '分析了B+树索引的结构和查询原理，总结了索引优化的实践经验。'
  ];
  const colors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#9B59B6', '#1ABC9C', '#E74C3C'];

  return Array.from({ length: 45 }, (_, i) => {
    const deptId = depts[i % depts.length];
    const now = new Date('2026-08-27T10:00:00');
    now.setDate(now.getDate() - i);
    const dateStr = now.toISOString().replace('T', ' ').substring(0, 19);
    return {
      id: i + 1,
      title: titles[i % titles.length],
      summary: summaries[i % summaries.length],
      category_id: i % 2 === 0 ? 1 : 2,
      is_public: i % 3 !== 0,
      note_color: colors[i % colors.length],
      create_by: creators[i % creators.length],
      create_dept: deptId,
      create_org: deptId ? '在线学习考试系统' : '',
      create_time: dateStr,
      audit_state: i % 3,
      attachment: i % 4 === 0 ? 'note-file-' + (i + 1) + '.pdf' : '',
      note_content: '<p>这是学习笔记的详细内容。包含了对课程知识的理解和总结。</p>'
    };
  });
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.title = '';
  queryParams.category_id = null;
  queryParams.is_public = null;
  queryParams.createTimeRange = [];
  queryParams.create_dept = null;
  selectedDeptId.value = 0;
  if (deptTreeRef.value) {
    deptTreeRef.value.setCurrentKey(0);
  }
  queryParams.pageNum = 1;
  getList();
};

const handleDeptNodeClick = (data) => {
  selectedDeptId.value = data.id;
  queryParams.create_dept = data.id === 0 ? null : data.id;
  queryParams.pageNum = 1;
  getList();
};

const handleSelectionChange = (rows) => {
  selectedRows.value = rows;
};

const handleTitleClick = (row) => {
  router.push({
    path: '/app/xxbj/detail',
    query: { id: row.id, mode: 'view', noLayout: 1 }
  });
};

const handleAdd = () => {
  formMode.value = 'add';
  Object.assign(form, defaultForm());
  formDialogVisible.value = true;
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  formMode.value = 'edit';
  Object.assign(form, selectedRows.value[0]);
  formDialogVisible.value = true;
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  formMode.value = 'view';
  Object.assign(form, selectedRows.value[0]);
  formDialogVisible.value = true;
};

const handleDelete = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请勾选要删除的数据');
    return;
  }
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${selectedRows.value.length} 条学习笔记数据吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
    );
    // 模拟删除请求
    await new Promise(resolve => setTimeout(resolve, 300));
    ElMessage.success('删除成功');
    getList();
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

const submitForm = async () => {
  try {
    await formRef.value.validate();
    submitLoading.value = true;
    // 模拟提交请求
    await new Promise(resolve => setTimeout(resolve, 500));
    submitLoading.value = false;
    ElMessage.success(formMode.value === 'edit' ? '修改成功' : '添加成功');
    formDialogVisible.value = false;
    getList();
  } catch (err) {
    submitLoading.value = false;
    if (err && err !== 'cancel') {
      ElMessage.error('保存失败，请检查表单内容');
    }
  }
};

const handleDialogClose = () => {
  getList();
};

const handleDrawerClose = () => {
  getList();
};

const resetAdvancedQuery = () => {
  Object.keys(advancedParams).forEach(key => {
    if (key === 'createTimeRange') {
      advancedParams[key] = [];
    } else {
      advancedParams[key] = null;
    }
  });
};

const applyAdvancedQuery = () => {
  // 将高级查询参数合并到主查询参数
  if (advancedParams.title) queryParams.title = advancedParams.title;
  if (advancedParams.summary) queryParams.summary = advancedParams.summary;
  if (advancedParams.category_id) queryParams.category_id = advancedParams.category_id;
  if (advancedParams.is_public !== null && advancedParams.is_public !== undefined) queryParams.is_public = advancedParams.is_public;
  if (advancedParams.audit_state !== null && advancedParams.audit_state !== undefined) queryParams.audit_state = advancedParams.audit_state;
  if (advancedParams.create_by) queryParams.create_by = advancedParams.create_by;
  if (advancedParams.create_dept) queryParams.create_dept = advancedParams.create_dept;
  if (advancedParams.create_org) queryParams.create_org = advancedParams.create_org;
  if (advancedParams.createTimeRange && advancedParams.createTimeRange.length === 2) {
    queryParams.createTimeRange = [...advancedParams.createTimeRange];
  }
  advancedDrawerVisible.value = false;
  queryParams.pageNum = 1;
  getList();
};

const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.is_public !== null && queryParams.is_public !== undefined) params.append('is_public', queryParams.is_public);
  if (queryParams.createTimeRange && queryParams.createTimeRange.length === 2) {
    params.append('startTime', queryParams.createTimeRange[0]);
    params.append('endTime', queryParams.createTimeRange[1]);
  }
  window.open(`/lowCode/data/${tableName.value}/export?${params.toString()}`, '_blank');
  ElMessage.success('导出请求已发送');
};

const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName.value}/importTemplate`, '_blank');
};

const handleFileChange = (file) => {
  selectedFile.value = file.raw;
};

const handleFileRemove = () => {
  selectedFile.value = null;
};

const handleImportSubmit = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }
  importLoading.value = true;
  try {
    // 模拟导入请求
    const formData = new FormData();
    formData.append('file', selectedFile.value);
    await new Promise(resolve => setTimeout(resolve, 800));
    importLoading.value = false;
    ElMessage.success('导入成功');
    importVisible.value = false;
    getList();
  } catch (err) {
    importLoading.value = false;
    ElMessage.error('导入失败');
  }
};

onMounted(() => {
  getList();
});
</script>

<style scoped>
.app-container {
  display: flex;
  gap: 16px;
  min-height: 600px;
  padding: 0;
  width: 100%;
}

.left-tree-panel {
  width: 260px;
  min-width: 200px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  max-height: calc(100vh - 140px);
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #e8f4fd 0%, #d1ecf9 100%);
  border-bottom: 1px solid #bee5eb;
  font-weight: 600;
  color: #0c5460;
  font-size: 15px;
  flex-shrink: 0;
}

.tree-body {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
  scrollbar-width: thin;
}

.dept-tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.dept-tree-node:hover {
  background: #f0f9ff;
  color: #409EFF;
}

.dept-tree-node.is-active {
  background: #d1ecf9;
  color: #0c5460;
  font-weight: 600;
}

.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}

.query-section {
  background: #fff;
  border-radius: 8px;
  padding: 16px 16px 0;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.query-form {
  margin-bottom: 0;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.action-section {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  background: #fff;
  border-radius: 8px;
  padding: 12px 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.table-section {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
}

.advanced-form {
  padding: 8px 4px;
}

.note-form {
  max-height: calc(90vh - 160px);
  overflow-y: auto;
  scrollbar-width: thin;
  padding-right: 8px;
}

.import-body {
  padding: 8px 4px;
}

.import-body .el-divider {
  margin: 16px 0;
}

:deep(.el-tree) {
  background: transparent;
}

:deep(.el-tree-node__content) {
  border-radius: 6px;
  margin-bottom: 2px;
  padding: 4px 8px;
  transition: all 0.2s;
}

:deep(.el-tree-node__content:hover) {
  background: #f0f9ff;
}

:deep(.el-tree--highlight-current .el-tree-node.is-current > .el-tree-node__content) {
  background: #d1ecf9;
  color: #0c5460;
  font-weight: 600;
}
</style>


















































































































































































































































































































































































































































































































