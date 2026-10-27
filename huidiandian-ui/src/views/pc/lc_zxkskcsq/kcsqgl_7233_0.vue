<template>
  <title>考场申请管理 - 在线学习考试系统</title>
  <meta name="keywords" content="考场申请,在线考试,考试管理">
  <meta name="description" content="在线学习考试系统考场申请管理页面，提供考场申请的查询、添加、修改、审核等全流程管理功能，支持按考试类型分类筛选。">

  <div class="app-container" data-lc-desc="考场申请管理页面">
    <!-- 左侧树状结构区域 -->
    <div class="left-tree-panel">
      <!-- LC_DYNAMIC_START: tree_examType -->
      <el-card class="tree-card" shadow="never" data-lc-type="tree" data-lc-category-type="lc_zxkskcsq_category_id" data-lc-desc="考试类型分类树">
        <template #header>
          <div class="tree-header">
            <i class="el-icon-guide"></i>
            <span>考试类型</span>
          </div>
        </template>
        <el-tree
          ref="treeRef"
          :data="treeData"
          :props="treeProps"
          node-key="id"
          highlight-current
          default-expand-all
          :expand-on-click-node="false"
          @node-click="handleTreeNodeClick"
          class="exam-type-tree"
        >
          <template #default="{ node, data }">
            <div class="tree-node-card" :class="{ 'active-node': currentNodeId === data.id }">
              <span class="tree-node-label">{{ data.name }}</span>
              <span v-if="data.id !== 'all'" class="tree-node-count">{{ getCountByType(data.name) }}</span>
            </div>
          </template>
        </el-tree>
      </el-card>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-content-panel">
      <!-- 查询条件区 + 操作按钮区 -->
      <el-card class="query-card" shadow="never">
        <!-- LC_DYNAMIC_START: query_lc_zxkskcsq -->
        <el-form :inline="true" :model="queryParams" class="query-form" data-lc-type="query" data-lc-desc="考场申请查询过滤">
          <el-form-item prop="sqbh">
            <el-input v-model="queryParams.sqbh" placeholder="申请编号" clearable style="width: 180px;" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="title">
            <el-input v-model="queryParams.title" placeholder="申请名称" clearable style="width: 180px;" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="ksmc">
            <el-input v-model="queryParams.ksmc" placeholder="考试名称" clearable style="width: 180px;" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="shzt">
            <el-select v-model="queryParams.shzt" placeholder="请选择审核状态" clearable style="width: 180px;">
              <el-option label="全部" value="" />
              <el-option label="待审核" value="待审核" />
              <el-option label="已通过" value="已通过" />
              <el-option label="已驳回" value="已驳回" />
            </el-select>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: actions_lc_zxkskcsq -->
        <div class="action-buttons" data-lc-type="query" data-lc-desc="考场申请操作按钮区">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button icon="el-icon-more" @click="drawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="el-icon-edit" @click="handleEdit">修改</el-button>
          <el-button type="info" icon="el-icon-view" @click="handleView">查看</el-button>
          <el-button type="primary" icon="el-icon-upload2" @click="importDialogVisible = true">导入</el-button>
          <el-button type="primary" icon="el-icon-download" @click="handleExport">导出</el-button>
          <el-button type="success" icon="el-icon-check" @click="handleAudit">审核</el-button>
          <el-button type="danger" icon="el-icon-close" @click="handleReject">驳回</el-button>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-card>

      <!-- 数据分页列表区域 -->
      <el-card class="table-card" shadow="never">
        <!-- LC_DYNAMIC_START: table_lc_zxkskcsq -->
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          border
          stripe
          style="width: 100%"
          data-lc-type="table"
          data-lc-table="lc_zxkskcsq"
          data-lc-desc="考场申请数据列表"
          @selection-change="handleSelectionChange"
          @row-click="handleRowClick"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="sqbh" label="申请编号" min-width="160" align="center">
            <template #default="{ row }">
              <el-link type="primary" @click.stop="handleViewByRow(row)">{{ row.sqbh }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="申请名称" min-width="160" show-overflow-tooltip />
          <el-table-column prop="ksmc" label="考试名称" width="180" show-overflow-tooltip />
          <el-table-column prop="category_id" label="考试类型" width="110" align="center" />
          <el-table-column prop="sqr" label="申请人" width="100" align="center" />
          <el-table-column prop="shzt" label="审核状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getStatusTagType(row.shzt)" size="small">{{ row.shzt }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <el-pagination
          class="pagination-container"
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-sizes="[5, 10, 20, 50]"
          :page-size="pageSize"
          :current-page="pageNum"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </el-card>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      direction="rtl"
      size="400px"
      :before-close="handleDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_zxkskcsq -->
      <el-form :model="advancedParams" label-width="90px" data-lc-type="query" data-lc-desc="考场申请高级查询条件">
        <el-form-item label="申请编号" prop="sqbh">
          <el-input v-model="advancedParams.sqbh" placeholder="请输入申请编号" clearable />
        </el-form-item>
        <el-form-item label="申请名称" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入申请名称" clearable />
        </el-form-item>
        <el-form-item label="考试名称" prop="ksmc">
          <el-input v-model="advancedParams.ksmc" placeholder="请输入考试名称" clearable />
        </el-form-item>
        <el-form-item label="审核状态" prop="shzt">
          <el-select v-model="advancedParams.shzt" placeholder="请选择审核状态" clearable style="width: 100%;">
            <el-option label="待审核" value="待审核" />
            <el-option label="已通过" value="已通过" />
            <el-option label="已驳回" value="已驳回" />
          </el-select>
        </el-form-item>
        <el-form-item label="申请事由" prop="summary">
          <el-input v-model="advancedParams.summary" type="textarea" :rows="3" placeholder="请输入申请事由" />
        </el-form-item>
        <el-form-item label="申请人" prop="sqr">
          <el-input v-model="advancedParams.sqr" placeholder="请输入申请人" clearable />
        </el-form-item>
        <el-form-item label="申请部门" prop="sqbm">
          <el-input v-model="advancedParams.sqbm" placeholder="请输入申请部门" clearable />
        </el-form-item>
        <el-form-item label="联系电话" prop="lxdh">
          <el-input v-model="advancedParams.lxdh" placeholder="请输入联系电话" clearable />
        </el-form-item>
        <el-form-item label="考试类型" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择考试类型" clearable style="width: 100%;">
            <el-option v-for="item in examTypeOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleAdvancedQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleAdvancedReset">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
      class="form-dialog"
    >
      <!-- LC_DYNAMIC_START: form_lc_zxkskcsq -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="110px"
        :disabled="isViewMode"
        data-lc-type="form"
        data-lc-table="lc_zxkskcsq"
        data-lc-desc="考场申请保存表单"
        class="form-content"
      >
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="申请名称" prop="title">
              <el-input v-model="form.title" placeholder="请输入申请名称" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="申请编号" prop="sqbh">
              <el-input v-model="form.sqbh" placeholder="请输入申请编号" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试名称" prop="ksmc">
              <el-input v-model="form.ksmc" placeholder="请输入考试名称" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: tree_lc_zxkskcsq_category_id -->
            <el-form-item label="考试类型" prop="category_id"
              data-lc-type="tree" data-lc-category-type="lc_zxkskcsq_category_id" data-lc-desc="考试类型树选择">
              <el-select v-model="form.category_id" placeholder="请选择考试类型" style="width: 100%;">
                <el-option v-for="item in examTypeOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="审核状态" prop="shzt">
              <el-select v-model="form.shzt" placeholder="请选择审核状态" style="width: 100%;" :disabled="formMode !== 'add'">
                <el-option label="待审核" value="待审核" />
                <el-option label="已通过" value="已通过" />
                <el-option label="已驳回" value="已驳回" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_sqr -->
            <el-form-item label="申请人" prop="sqr"
              data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="申请人关联选择">
              <el-select v-model="form.sqr" placeholder="请选择申请人" filterable style="width: 100%;">
                <el-option v-for="user in userOptions" :key="user.id" :label="user.label" :value="user.label" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="申请部门" prop="sqbm">
              <el-select v-model="form.sqbm" placeholder="请选择申请部门" style="width: 100%;">
                <el-option v-for="dept in deptOptions" :key="dept.id" :label="dept.label" :value="dept.label" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话" prop="lxdh">
              <el-input v-model="form.lxdh" placeholder="请输入联系电话" maxlength="20" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_kcgl_id -->
            <el-form-item label="关联考场" prop="kcgl_id"
              data-lc-type="relate" data-lc-table="lc_kcgl" data-lc-desc="关联考场选择">
              <el-select v-model="form.kcgl_id" placeholder="请选择关联考场" filterable style="width: 100%;">
                <el-option v-for="room in roomOptions" :key="room.id" :label="room.label" :value="room.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="24">
            <el-form-item label="申请事由" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="4" placeholder="请输入申请事由" maxlength="500" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-if="!isViewMode" type="primary" @click="handleSubmit" :loading="submitting">
          {{ formMode === 'add' ? '保存' : '更新' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入考场申请"
      width="500px"
      destroy-on-close
      @close="handleImportDialogClose"
    >
      <!-- LC_DYNAMIC_START: import_lc_zxkskcsq -->
      <div class="import-content" data-lc-type="form" data-lc-table="lc_zxkskcsq" data-lc-desc="考场申请批量导入">
        <div class="import-tip">
          <el-alert type="info" :closable="false" show-icon>
            <template #title>
              请先下载导入模板，按照模板格式填写数据后上传。
            </template>
          </el-alert>
        </div>
        <div class="import-actions">
          <el-button type="primary" icon="el-icon-download" @click="handleDownloadTemplate">
            下载模板
          </el-button>
        </div>
        <el-upload
          ref="uploadRef"
          :action="importUrl"
          :headers="uploadHeaders"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          style="margin-top: 20px;"
        >
          <el-button type="success" icon="el-icon-upload2">选择文件</el-button>
          <template #tip>
            <div class="el-upload__tip">仅支持 xlsx/xls 格式文件，大小不超过10MB</div>
          </template>
        </el-upload>
        <div class="import-submit">
          <el-button type="primary" :loading="importing" @click="handleImportSubmit">确认导入</el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRoute, useRouter } from 'vue-router';

const route = useRoute();
const router = useRouter();

// ==================== 常量定义 ====================
const tableName = 'lc_zxkskcsq';
const examTypeOptions = ['分类1', '分类2', '正式考试', '模拟考试', '补考', '练习'];

// ==================== 响应式数据 ====================
const loading = ref(false);
const submitting = ref(false);
const importing = ref(false);
const dialogVisible = ref(false);
const drawerVisible = ref(false);
const importDialogVisible = ref(false);
const isViewMode = ref(false);
const formMode = ref('add');
const dialogTitle = ref('');
const currentNodeId = ref('all');
const tableRef = ref(null);
const treeRef = ref(null);
const formRef = ref(null);
const uploadRef = ref(null);
const selectedRows = ref([]);
const importFile = ref(null);

const dataList = ref([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);

// 左侧树数据
const treeData = ref([
  {
    id: 'all',
    name: '全部考试类型',
    children: examTypeOptions.map((type, index) => ({
      id: type,
      name: type,
      children: []
    }))
  }
]);

const treeProps = {
  label: 'name',
  children: 'children'
};

// 查询参数
const queryParams = reactive({
  sqbh: '',
  title: '',
  ksmc: '',
  shzt: ''
});

// 高级查询参数
const advancedParams = reactive({
  sqbh: '',
  title: '',
  ksmc: '',
  shzt: '',
  summary: '',
  sqr: '',
  sqbm: '',
  lxdh: '',
  category_id: ''
});

// 表单对象
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  sqbh: '',
  ksmc: '',
  shzt: '待审核',
  sqr: '',
  sqbm: '',
  lxdh: '',
  kcgl_id: null
});

// 表单校验规则
const rules = {
  title: [{ required: true, message: '请输入申请名称', trigger: 'blur' }],
  sqbh: [{ required: true, message: '请输入申请编号', trigger: 'blur' }],
  ksmc: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  sqr: [{ required: true, message: '请选择申请人', trigger: 'change' }],
  sqbm: [{ required: true, message: '请选择申请部门', trigger: 'change' }],
  lxdh: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '请输入正确的电话号码', trigger: 'blur' }
  ]
};

// 模拟关联数据
const userOptions = [
  { id: 1, label: '张伟' },
  { id: 2, label: '李娜' },
  { id: 3, label: '王强' },
  { id: 4, label: '刘敏' },
  { id: 5, label: '陈杰' },
  { id: 6, label: '赵丽' }
];

const deptOptions = [
  { id: 1, label: '教务处' },
  { id: 2, label: '计算机学院' },
  { id: 3, label: '外语学院' },
  { id: 4, label: '数学学院' },
  { id: 5, label: '物理学院' },
  { id: 6, label: '化学学院' }
];

const roomOptions = [
  { id: 101, label: '考场101 - 期末高等数学' },
  { id: 102, label: '考场102 - 大学英语四级模拟' },
  { id: 103, label: '考场103 - 计算机基础' },
  { id: 104, label: '考场104 - 线性代数补考' },
  { id: 105, label: '考场105 - 数据结构' },
  { id: 106, label: '考场106 - 操作系统' }
];

const importUrl = `/lowCode/data/${tableName}/import`;
const uploadHeaders = {};

// ==================== 计算属性 ====================
const currentTypeFilter = computed(() => {
  return currentNodeId.value === 'all' ? '' : currentNodeId.value;
});

// ==================== Mock 数据 ====================
let mockData = [
  { id: 1, title: '2026年春季高等数学期末考试申请', summary: '申请在2026年6月进行高等数学期末考试', category_id: '正式考试', attachment: '', sqbh: 'SQB202601001', ksmc: '高等数学期末考试', shzt: '待审核', sqr: '张伟', sqbm: '教务处', lxdh: '13800138001', kcgl_id: 101 },
  { id: 2, title: '大学英语四级模拟考试申请', summary: '申请进行大学英语四级模拟考试', category_id: '模拟考试', attachment: '', sqbh: 'SQB202601002', ksmc: '大学英语四级模拟', shzt: '待审核', sqr: '李娜', sqbm: '外语学院', lxdh: '13800138002', kcgl_id: 102 },
  { id: 3, title: '计算机基础课程结业考试申请', summary: '计算机基础课程结业考试', category_id: '正式考试', attachment: '', sqbh: 'SQB202601003', ksmc: '计算机基础结业考试', shzt: '已通过', sqr: '王强', sqbm: '计算机学院', lxdh: '13800138003', kcgl_id: 103 },
  { id: 4, title: '线性代数补考申请', summary: '线性代数不及格学生补考安排', category_id: '补考', attachment: '', sqbh: 'SQB202601004', ksmc: '线性代数补考', shzt: '已通过', sqr: '刘敏', sqbm: '数学学院', lxdh: '13800138004', kcgl_id: 104 },
  { id: 5, title: '数据结构课程考试申请', summary: '数据结构课程期末考试', category_id: '正式考试', attachment: '', sqbh: 'SQB202601005', ksmc: '数据结构期末考试', shzt: '已驳回', sqr: '陈杰', sqbm: '计算机学院', lxdh: '13800138005', kcgl_id: 105 },
  { id: 6, title: '操作系统随堂练习申请', summary: '操作系统章节随堂练习', category_id: '练习', attachment: '', sqbh: 'SQB202601006', ksmc: '操作系统随堂练习', shzt: '待审核', sqr: '赵丽', sqbm: '计算机学院', lxdh: '13800138006', kcgl_id: 106 },
  { id: 7, title: '分类1练习测试申请', summary: '分类1模拟测试', category_id: '分类1', attachment: '', sqbh: 'SQB202601007', ksmc: '分类1测试考试', shzt: '待审核', sqr: '张伟', sqbm: '教务处', lxdh: '13800138001', kcgl_id: 101 },
  { id: 8, title: '分类2练习测试申请', summary: '分类2模拟测试', category_id: '分类2', attachment: '', sqbh: 'SQB202601008', ksmc: '分类2测试考试', shzt: '已通过', sqr: '李娜', sqbm: '外语学院', lxdh: '13800138002', kcgl_id: 102 },
  { id: 9, title: '操作系统期末考试申请', summary: '操作系统课程期末考试安排', category_id: '正式考试', attachment: '', sqbh: 'SQB202601009', ksmc: '操作系统期末考试', shzt: '待审核', sqr: '王强', sqbm: '计算机学院', lxdh: '13800138003', kcgl_id: 106 },
  { id: 10, title: '高等数学补考申请', summary: '高等数学补考安排', category_id: '补考', attachment: '', sqbh: 'SQB202601010', ksmc: '高等数学补考', shzt: '已通过', sqr: '刘敏', sqbm: '数学学院', lxdh: '13800138004', kcgl_id: 101 },
  { id: 11, title: '英语四级模拟第二次申请', summary: '英语四级第二次模拟考试', category_id: '模拟考试', attachment: '', sqbh: 'SQB202601011', ksmc: '英语四级模拟（二）', shzt: '待审核', sqr: '陈杰', sqbm: '外语学院', lxdh: '13800138005', kcgl_id: 102 },
  { id: 12, title: 'C语言随堂练习申请', summary: 'C语言课程随堂练习', category_id: '练习', attachment: '', sqbh: 'SQB202601012', ksmc: 'C语言随堂练习', shzt: '已驳回', sqr: '赵丽', sqbm: '计算机学院', lxdh: '13800138006', kcgl_id: 103 },
  { id: 13, title: '概率论期末考试申请', summary: '概率论与数理统计期末考试', category_id: '正式考试', attachment: '', sqbh: 'SQB202601013', ksmc: '概率论期末考试', shzt: '待审核', sqr: '张伟', sqbm: '数学学院', lxdh: '13800138001', kcgl_id: 104 },
  { id: 14, title: '大学物理补考申请', summary: '大学物理不及格学生补考', category_id: '补考', attachment: '', sqbh: 'SQB202601014', ksmc: '大学物理补考', shzt: '已通过', sqr: '李娜', sqbm: '物理学院', lxdh: '13800138002', kcgl_id: 105 },
  { id: 15, title: '有机化学模拟考试申请', summary: '有机化学课程模拟考试', category_id: '模拟考试', attachment: '', sqbh: 'SQB202601015', ksmc: '有机化学模拟', shzt: '待审核', sqr: '王强', sqbm: '化学学院', lxdh: '13800138003', kcgl_id: 106 }
];

// ==================== 方法 ====================
const getStatusTagType = (status) => {
  const map = { '待审核': 'warning', '已通过': 'success', '已驳回': 'danger' };
  return map[status] || 'info';
};

const getCountByType = (type) => {
  return mockData.filter(item => item.category_id === type).length;
};

const getFilteredData = () => {
  let filtered = [...mockData];
  if (currentTypeFilter.value) {
    filtered = filtered.filter(item => item.category_id === currentTypeFilter.value);
  }
  if (queryParams.sqbh) {
    filtered = filtered.filter(item => item.sqbh.includes(queryParams.sqbh));
  }
  if (queryParams.title) {
    filtered = filtered.filter(item => item.title.includes(queryParams.title));
  }
  if (queryParams.ksmc) {
    filtered = filtered.filter(item => item.ksmc.includes(queryParams.ksmc));
  }
  if (queryParams.shzt) {
    filtered = filtered.filter(item => item.shzt === queryParams.shzt);
  }
  return filtered;
};

const getList = () => {
  loading.value = true;
  setTimeout(() => {
    const filtered = getFilteredData();
    total.value = filtered.length;
    const start = (pageNum.value - 1) * pageSize.value;
    dataList.value = filtered.slice(start, start + pageSize.value);
    loading.value = false;
  }, 300);
};

const handleQuery = () => {
  pageNum.value = 1;
  getList();
};

const handleReset = () => {
  queryParams.sqbh = '';
  queryParams.title = '';
  queryParams.ksmc = '';
  queryParams.shzt = '';
  pageNum.value = 1;
  getList();
};

const handleAdvancedQuery = () => {
  queryParams.sqbh = advancedParams.sqbh;
  queryParams.title = advancedParams.title;
  queryParams.ksmc = advancedParams.ksmc;
  queryParams.shzt = advancedParams.shzt;
  pageNum.value = 1;
  drawerVisible.value = false;
  getList();
};

const handleAdvancedReset = () => {
  advancedParams.sqbh = '';
  advancedParams.title = '';
  advancedParams.ksmc = '';
  advancedParams.shzt = '';
  advancedParams.summary = '';
  advancedParams.sqr = '';
  advancedParams.sqbm = '';
  advancedParams.lxdh = '';
  advancedParams.category_id = '';
};

const handleDrawerClose = () => {
  drawerVisible.value = false;
  getList();
};

const handleTreeNodeClick = (data) => {
  currentNodeId.value = data.id;
  pageNum.value = 1;
  nextTick(() => {
    treeRef.value && treeRef.value.setCurrentKey(data.id);
  });
  getList();
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

const handleRowClick = (row) => {
  // 行点击不触发选择，仅用于处理其他逻辑
};

const handleAdd = () => {
  formMode.value = 'add';
  isViewMode.value = false;
  dialogTitle.value = '添加考场申请';
  Object.keys(form).forEach(key => {
    if (key === 'id') form.id = null;
    else if (key === 'shzt') form.shzt = '待审核';
    else if (key === 'kcgl_id') form.kcgl_id = null;
    else if (key === 'attachment') form.attachment = '';
    else form[key] = '';
  });
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value && formRef.value.clearValidate();
  });
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条要修改的记录');
    return;
  }
  const row = selectedRows.value[0];
  if (row.shzt === '已通过') {
    ElMessage.warning('已通过的申请不可修改');
    return;
  }
  formMode.value = 'edit';
  isViewMode.value = false;
  dialogTitle.value = '修改考场申请';
  Object.assign(form, row);
  dialogVisible.value = true;
  nextTick(() => {
    formRef.value && formRef.value.clearValidate();
  });
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条要查看的记录');
    return;
  }
  const row = selectedRows.value[0];
  handleViewByRow(row);
};

const handleViewByRow = (row) => {
  formMode.value = 'view';
  isViewMode.value = true;
  dialogTitle.value = '查看考场申请详情';
  Object.assign(form, row);
  dialogVisible.value = true;
};

const handleAudit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条要审核的记录');
    return;
  }
  const row = selectedRows.value[0];
  if (row.shzt !== '待审核') {
    ElMessage.warning('仅待审核状态的申请可执行审核操作');
    return;
  }
  ElMessageBox.confirm(`确认通过申请「${row.title}」的审核？`, '审核确认', {
    type: 'warning',
    confirmButtonText: '确认通过',
    cancelButtonText: '取消'
  }).then(() => {
    const target = mockData.find(item => item.id === row.id);
    if (target) {
      target.shzt = '已通过';
      ElMessage.success('审核通过成功');
      getList();
    }
  }).catch(() => {});
};

const handleReject = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条要驳回的记录');
    return;
  }
  const row = selectedRows.value[0];
  if (row.shzt !== '待审核') {
    ElMessage.warning('仅待审核状态的申请可执行驳回操作');
    return;
  }
  ElMessageBox.confirm(`确认驳回申请「${row.title}」？`, '驳回确认', {
    type: 'warning',
    confirmButtonText: '确认驳回',
    cancelButtonText: '取消'
  }).then(() => {
    const target = mockData.find(item => item.id === row.id);
    if (target) {
      target.shzt = '已驳回';
      ElMessage.success('驳回成功');
      getList();
    }
  }).catch(() => {});
};

const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.sqbh) params.append('sqbh', queryParams.sqbh);
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.ksmc) params.append('ksmc', queryParams.ksmc);
  if (queryParams.shzt) params.append('shzt', queryParams.shzt);
  const queryStr = params.toString();
  const url = `/lowCode/data/${tableName}/export${queryStr ? '?' + queryStr : ''}`;
  window.open(url, '_blank');
  ElMessage.success('导出任务已提交');
};

const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

const handleFileChange = (file) => {
  importFile.value = file.raw;
};

const handleFileRemove = () => {
  importFile.value = null;
};

const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要上传的文件');
    return;
  }
  importing.value = true;
  setTimeout(() => {
    importing.value = false;
    importDialogVisible.value = false;
    importFile.value = null;
    ElMessage.success('导入成功');
    getList();
  }, 1500);
};

const handleImportDialogClose = () => {
  importFile.value = null;
  getList();
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate((valid) => {
    if (!valid) return;
    submitting.value = true;
    setTimeout(() => {
      submitting.value = false;
      if (formMode.value === 'add') {
        const newId = mockData.length > 0 ? Math.max(...mockData.map(item => item.id)) + 1 : 1;
        mockData.push({ ...form, id: newId });
        ElMessage.success('添加成功');
      } else if (formMode.value === 'edit') {
        const index = mockData.findIndex(item => item.id === form.id);
        if (index !== -1) {
          mockData[index] = { ...form };
        }
        ElMessage.success('修改成功');
      }
      dialogVisible.value = false;
      getList();
    }, 500);
  });
};

const handleDialogClose = () => {
  getList();
};

const handleSizeChange = (size) => {
  pageSize.value = size;
  pageNum.value = 1;
  getList();
};

const handleCurrentChange = (page) => {
  pageNum.value = page;
  getList();
};

// ==================== 生命周期 ====================
onMounted(() => {
  getList();
  nextTick(() => {
    treeRef.value && treeRef.value.setCurrentKey('all');
  });
});
</script>

<style scoped>
.app-container {
  display: flex;
  gap: 16px;
  padding: 16px;
  min-height: calc(100vh - 120px);
  background: #f5f7fa;
}

.left-tree-panel {
  width: 240px;
  min-width: 240px;
  flex-shrink: 0;
}

.tree-card {
  height: 100%;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
  font-size: 15px;
}

.tree-header i {
  color: #409EFF;
  font-size: 18px;
}

.exam-type-tree {
  background: transparent;
}

.exam-type-tree :deep(.el-tree-node__content) {
  height: auto;
  min-height: 44px;
  padding: 4px 8px;
  margin: 4px 0;
  border-radius: 6px;
  transition: all 0.2s;
}

.exam-type-tree :deep(.el-tree-node__content:hover) {
  background: #ecf5ff;
}

.tree-node-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 8px 12px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  background: #fff;
  margin: 2px 0;
  transition: all 0.2s;
  cursor: pointer;
}

.tree-node-card:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

.tree-node-card.active-node {
  border-color: #409EFF;
  background: #ecf5ff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.2);
}

.tree-node-label {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.tree-node-count {
  display: inline-block;
  min-width: 24px;
  height: 20px;
  line-height: 20px;
  text-align: center;
  background: #f0f2f5;
  border-radius: 10px;
  font-size: 12px;
  color: #909399;
  padding: 0 6px;
}

.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.query-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.query-form {
  margin-bottom: 0;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
  margin-right: 12px;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

.action-buttons .el-button {
  margin-left: 0;
}

.table-card {
  flex: 1;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
}

.table-card :deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.table-card :deep(.el-table) {
  flex: 1;
}

.pagination-container {
  padding: 16px 0 4px;
  display: flex;
  justify-content: flex-end;
}

.form-dialog :deep(.el-dialog__body) {
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

.form-content {
  padding: 4px 8px;
}

.import-content {
  padding: 8px 0;
}

.import-tip {
  margin-bottom: 16px;
}

.import-actions {
  margin-bottom: 12px;
}

.import-submit {
  margin-top: 20px;
  text-align: center;
}

@media (max-width: 1200px) {
  .left-tree-panel {
    width: 200px;
    min-width: 200px;
  }
}

@media (max-width: 768px) {
  .app-container {
    flex-direction: column;
    padding: 8px;
  }
  .left-tree-panel {
    width: 100%;
    min-width: unset;
  }
}
</style>


















































































































































































































































































































































































































































































































