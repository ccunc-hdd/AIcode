<template>
  <title>课程分配管理 - 在线学习考试系统</title>
  <meta name="keywords" content="课程分配,在线学习,网络课程,学习管理">
  <meta name="description" content="课程分配管理页面，用于维护课程与培训计划、部门、岗位或学员等对象之间的分配关系，支持课程资源的定向开放与学习任务分配。">

  <div class="app-container" style="padding: 16px;">
    <el-row :gutter="16">
      <!-- 左侧树区域 -->
      <el-col :span="4">
        <!-- LC_DYNAMIC_START: tree_assignType -->
        <div class="tree-panel"
             data-lc-type="tree"
             data-lc-category-type="lc_kcfp_assign_type"
             data-lc-desc="课程分配-分配方式分类树">
          <div class="tree-title">
            <i class="fa-solid fa-filter"></i> 分配方式
          </div>
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="{ label: 'label', value: 'id', children: 'children' }"
            node-key="id"
            default-expand-all
            highlight-current
            :expand-on-click-node="false"
            @node-click="handleTreeNodeClick"
            class="assign-tree"
          >
            <template #default="{ node, data }">
              <span class="tree-node" :class="{ 'is-active': currentNodeId === data.id }">
                <i v-if="data.id === 0" class="fa-solid fa-layer-group"></i>
                <i v-else-if="data.id === 1" class="fa-solid fa-user-gear"></i>
                <i v-else-if="data.id === 2" class="fa-solid fa-user-pen"></i>
                <i v-else class="fa-solid fa-ellipsis"></i>
                {{ node.label }}
              </span>
            </template>
          </el-tree>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-col>

      <!-- 右侧内容区域 -->
      <el-col :span="20">
        <!-- LC_DYNAMIC_START: query_lc_kcfp -->
        <el-card shadow="never" class="query-card"
                 data-lc-type="query"
                 data-lc-desc="课程分配查询过滤条件">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item label="课程ID" prop="course_id">
              <el-select v-model="queryParams.course_id" placeholder="请选择课程ID" clearable style="width: 180px;">
                <el-option label="全部" :value="null" />
                <el-option v-for="c in courseOptions" :key="c.id" :label="c.title" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="用户ID" prop="title">
              <el-input v-model="queryParams.title" placeholder="请输入用户ID" clearable style="width: 180px;" />
            </el-form-item>
            <el-form-item label="完成状态" prop="category_id">
              <el-select v-model="queryParams.category_id" placeholder="请选择完成状态" clearable style="width: 180px;">
                <el-option label="全部" :value="null" />
                <el-option label="未开始" :value="1" />
                <el-option label="进行中" :value="2" />
                <el-option label="已完成" :value="3" />
              </el-select>
            </el-form-item>
            <el-form-item label="分配方式" prop="assign_type">
              <el-select v-model="queryParams.assign_type" placeholder="请选择分配方式" clearable style="width: 180px;">
                <el-option label="全部" :value="null" />
                <el-option label="人工分配" :value="1" />
                <el-option label="学员申请" :value="2" />
                <el-option label="其他" :value="3" />
              </el-select>
            </el-form-item>
          </el-form>
        </el-card>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: query_buttons -->
        <div class="button-area" data-lc-type="query" data-lc-desc="课程分配操作按钮区">
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="info" icon="Filter" @click="advancedDrawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="Plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="Edit" @click="handleUpdate">修改</el-button>
          <el-button type="primary" icon="View" plain @click="handleView">查看</el-button>
          <el-button type="info" icon="Upload" plain @click="importDialogVisible = true">导入</el-button>
          <el-button type="info" icon="Download" plain @click="handleExport">导出</el-button>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: table_lc_kcfp -->
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          @selection-change="handleSelectionChange"
          style="width: 100%;"
          :header-cell-style="{ background: '#f5f7fa', color: '#606266', fontWeight: 600 }"
          data-lc-type="table"
          data-lc-table="lc_kcfp"
          data-lc-desc="课程分配数据列表"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column label="课程名称" min-width="180">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewDetail(row)">{{ getCourseName(row.course_id) }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="用户ID" width="120" align="center" />
          <el-table-column prop="category_id" label="完成状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getStatusTagType(row.category_id)" size="small">{{ getStatusText(row.category_id) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="assign_type" label="分配方式" width="110" align="center">
            <template #default="{ row }">
              {{ getAssignTypeText(row.assign_type) }}
            </template>
          </el-table-column>
          <el-table-column prop="learn_progress" label="学习进度" width="120" align="center">
            <template #default="{ row }">
              <el-progress :percentage="row.learn_progress || 0" :stroke-width="8" />
            </template>
          </el-table-column>
          <el-table-column prop="start_time" label="开始时间" width="160" align="center" />
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: pagination_lc_kcfp -->
        <div class="pagination-area" data-lc-type="list" data-lc-desc="课程分配分页控件">
          <Pagination
            :total="total"
            :page="queryParams.pageNum"
            :limit="queryParams.pageSize"
            @pagination="handlePagination"
          />
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-col>
    </el-row>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      direction="rtl"
      size="480px"
      @close="handleAdvancedDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced -->
      <el-form :model="advancedParams" label-width="120px"
               data-lc-type="query"
               data-lc-desc="课程分配高级查询完整条件">
        <el-form-item label="课程ID" prop="course_id">
          <el-select v-model="advancedParams.course_id" placeholder="请选择课程ID" clearable style="width: 100%;">
            <el-option label="全部" :value="null" />
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.title" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="用户ID" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入用户ID" clearable />
        </el-form-item>
        <el-form-item label="完成状态" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择完成状态" clearable style="width: 100%;">
            <el-option label="全部" :value="null" />
            <el-option label="未开始" :value="1" />
            <el-option label="进行中" :value="2" />
            <el-option label="已完成" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="分配方式" prop="assign_type">
          <el-select v-model="advancedParams.assign_type" placeholder="请选择分配方式" clearable style="width: 100%;">
            <el-option label="全部" :value="null" />
            <el-option label="人工分配" :value="1" />
            <el-option label="学员申请" :value="2" />
            <el-option label="其他" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="培训班ID" prop="class_id">
          <el-input-number v-model="advancedParams.class_id" placeholder="请输入培训班ID" :min="0" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="开始时间" prop="start_time">
          <el-date-picker v-model="advancedParams.start_time" type="date" placeholder="请选择开始时间" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="结束时间" prop="end_time">
          <el-date-picker v-model="advancedParams.end_time" type="date" placeholder="请选择结束时间" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="上次学习时间" prop="last_study_time">
          <el-date-picker v-model="advancedParams.last_study_time" type="date" placeholder="请选择上次学习时间" value-format="YYYY-MM-DD" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="课程时长" prop="course_duration">
          <el-input-number v-model="advancedParams.course_duration" :min="0" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="已学时长" prop="learned_duration">
          <el-input-number v-model="advancedParams.learned_duration" :min="0" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="学习进度" prop="learn_progress">
          <el-slider v-model="advancedParams.learn_progress" :min="0" :max="100" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="advancedDrawerVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">确定查询</el-button>
        <el-button @click="handleAdvancedReset">重置条件</el-button>
      </template>
    </el-drawer>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
      class="form-dialog"
    >
      <!-- LC_DYNAMIC_START: form_lc_kcfp -->
      <el-form ref="formRef" :model="form" :rules="rules" label-width="130px"
               :disabled="formMode === 'view'"
               data-lc-type="form"
               data-lc-table="lc_kcfp"
               data-lc-desc="课程分配保存表单">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="用户ID" prop="title">
              <el-input v-model="form.title" placeholder="请输入用户ID" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_courseId -->
            <el-form-item label="课程ID" prop="course_id"
                          data-lc-type="relate"
                          data-lc-table="lc_kc"
                          data-lc-desc="关联课程选择">
              <el-select v-model="form.course_id" placeholder="请选择课程" filterable style="width: 100%;">
                <el-option v-for="c in courseOptions" :key="c.id" :label="c.title" :value="c.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="培训班ID" prop="class_id">
              <el-input-number v-model="form.class_id" :min="0" style="width: 100%;" placeholder="请输入培训班ID" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="完成状态" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择完成状态" style="width: 100%;">
                <el-option label="未开始" :value="1" />
                <el-option label="进行中" :value="2" />
                <el-option label="已完成" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="分配方式" prop="assign_type">
              <el-select v-model="form.assign_type" placeholder="请选择分配方式" style="width: 100%;">
                <el-option label="人工分配" :value="1" />
                <el-option label="学员申请" :value="2" />
                <el-option label="其他" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开始时间" prop="start_time">
              <el-date-picker v-model="form.start_time" type="date" placeholder="请选择开始时间" value-format="YYYY-MM-DD" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="结束时间" prop="end_time">
              <el-date-picker v-model="form.end_time" type="date" placeholder="请选择结束时间" value-format="YYYY-MM-DD" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上次学习时间" prop="last_study_time">
              <el-date-picker v-model="form.last_study_time" type="date" placeholder="请选择上次学习时间" value-format="YYYY-MM-DD" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="课程时长" prop="course_duration">
              <el-input-number v-model="form.course_duration" :min="0" style="width: 100%;" placeholder="请输入课程时长" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="已学时长" prop="learned_duration">
              <el-input-number v-model="form.learned_duration" :min="0" style="width: 100%;" placeholder="请输入已学时长" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="学习进度" prop="learn_progress">
              <el-slider v-model="form.learn_progress" :min="0" :max="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="附件" prop="attachment">
              <el-upload
                v-model:file-list="fileList"
                action="#"
                :auto-upload="false"
                :limit="3"
                list-type="text"
              >
                <el-button type="primary" icon="Upload" size="small">上传附件</el-button>
              </el-upload>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_discussIds -->
            <el-form-item label="学习讨论" prop="discuss_ids"
                          data-lc-type="relate"
                          data-lc-table="lc_xxtl"
                          data-lc-desc="关联学习讨论">
              <el-select v-model="form.discuss_ids" multiple placeholder="请选择学习讨论" style="width: 100%;">
                <el-option v-for="d in discussOptions" :key="d.id" :label="d.title" :value="d.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_noteIds -->
            <el-form-item label="学习笔记" prop="note_ids"
                          data-lc-type="relate"
                          data-lc-table="lc_xxbj"
                          data-lc-desc="关联学习笔记">
              <el-select v-model="form.note_ids" multiple placeholder="请选择学习笔记" style="width: 100%;">
                <el-option v-for="n in noteOptions" :key="n.id" :label="n.title" :value="n.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入课程分配数据"
      width="520px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: import_lc_kcfp -->
      <div data-lc-type="form" data-lc-table="lc_kcfp" data-lc-desc="课程分配导入上传">
        <el-upload
          ref="uploadRef"
          drag
          :action="importUrl"
          :headers="uploadHeaders"
          :auto-upload="false"
          :on-success="handleImportSuccess"
          :on-error="handleImportError"
          accept=".xlsx,.xls"
          style="margin-bottom: 16px;"
        >
          <i class="el-icon-upload"></i>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">支持 .xlsx / .xls 格式，单次上传不超过10MB</div>
          </template>
        </el-upload>
        <div style="text-align: center;">
          <el-button type="primary" icon="Download" @click="handleDownloadTemplate">下载导入模板</el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit">确认导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search, Refresh, Filter, Plus, Edit, View, Upload, Download } from '@element-plus/icons-vue';
import Pagination from '@/components/Pagination';

const router = useRouter();
const tableName = 'lc_kcfp';

// ========== 左侧树数据 ==========
const treeRef = ref(null);
const currentNodeId = ref(0);
const treeData = reactive([
  { id: 0, label: '全部分配方式', children: [
    { id: 1, label: '人工分配' },
    { id: 2, label: '学员申请' },
    { id: 3, label: '其他' }
  ]}
]);

// ========== 课程/讨论/笔记选项数据 ==========
const courseOptions = ref([
  { id: 1, title: '计算机网络基础' },
  { id: 2, title: '数据结构与算法' },
  { id: 3, title: '操作系统原理' },
  { id: 4, title: '数据库系统概论' },
  { id: 5, title: '软件工程' }
]);

const discussOptions = ref([
  { id: 1, title: '计算机网络讨论' },
  { id: 2, title: '数据结构答疑' },
  { id: 3, title: '操作系统讨论区' }
]);

const noteOptions = ref([
  { id: 1, title: 'TCP/IP协议笔记' },
  { id: 2, title: '二叉树遍历笔记' },
  { id: 3, title: '进程调度笔记' }
]);

// ========== 查询参数 ==========
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  course_id: null,
  title: '',
  category_id: null,
  assign_type: null
});

const advancedParams = reactive({
  course_id: null,
  title: '',
  category_id: null,
  assign_type: null,
  class_id: null,
  start_time: '',
  end_time: '',
  last_study_time: '',
  course_duration: null,
  learned_duration: null,
  learn_progress: 0
});

// ========== 列表数据 ==========
const dataList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRows = ref([]);
const tableRef = ref(null);

// ========== 表单弹窗 ==========
const formDialogVisible = ref(false);
const formMode = ref('add'); // add / update / view
const formRef = ref(null);
const fileList = ref([]);
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  course_id: null,
  class_id: null,
  start_time: '',
  end_time: '',
  last_study_time: '',
  course_duration: 0,
  learned_duration: 0,
  learn_progress: 0,
  assign_type: null,
  discuss_ids: [],
  note_ids: []
});

const rules = {
  title: [{ required: true, message: '请输入用户ID', trigger: 'blur' }],
  course_id: [{ required: true, message: '请选择课程', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择完成状态', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
};

// ========== 高级查询抽屉 ==========
const advancedDrawerVisible = ref(false);

// ========== 导入弹窗 ==========
const importDialogVisible = ref(false);
const uploadRef = ref(null);
const importUrl = `/lowCode/data/${tableName}/import`;
const uploadHeaders = { Authorization: 'Bearer token' };

// ========== 工具函数 ==========
const getCourseName = (courseId) => {
  const course = courseOptions.value.find(c => c.id === courseId);
  return course ? course.title : `课程ID:${courseId}`;
};

const getStatusText = (status) => {
  const map = { 1: '未开始', 2: '进行中', 3: '已完成' };
  return map[status] || '未知';
};

const getStatusTagType = (status) => {
  const map = { 1: 'info', 2: 'warning', 3: 'success' };
  return map[status] || 'info';
};

const getAssignTypeText = (type) => {
  const map = { 1: '人工分配', 2: '学员申请', 3: '其他' };
  return map[type] || '未知';
};

// ========== Mock数据生成 ==========
const generateMockData = () => {
  const mockList = [];
  const userPrefixes = ['U1001', 'U1002', 'U1003', 'U1004', 'U1005', 'U1006', 'U1007', 'U1008', 'U1009', 'U1010', 'U1011', 'U1012'];
  const courseIds = [1, 2, 3, 4, 5];
  const statuses = [1, 2, 3];
  const assignTypes = [1, 2, 3];
  
  for (let i = 0; i < 12; i++) {
    const courseId = courseIds[i % 5];
    const status = statuses[i % 3];
    const assignType = assignTypes[i % 3];
    const progress = status === 3 ? 100 : (status === 2 ? Math.floor(Math.random() * 80) + 20 : Math.floor(Math.random() * 10));
    const startDate = new Date(2026, 0, i + 1);
    const endDate = new Date(2026, 5, i + 15);
    mockList.push({
      id: i + 1,
      title: userPrefixes[i],
      summary: `课程分配记录${i + 1}的摘要信息`,
      category_id: status,
      attachment: '',
      course_id: courseId,
      class_id: (i % 3 === 0) ? 101 : (i % 3 === 1 ? 102 : 0),
      start_time: startDate.toISOString().split('T')[0],
      end_time: endDate.toISOString().split('T')[0],
      last_study_time: status === 1 ? '' : startDate.toISOString().split('T')[0],
      course_duration: 60 + (i % 5) * 10,
      learned_duration: status === 3 ? 60 + (i % 5) * 10 : Math.floor((60 + (i % 5) * 10) * (progress / 100)),
      learn_progress: progress,
      assign_type: assignType,
      discuss_ids: i % 2 === 0 ? [1, 2] : [3],
      note_ids: i % 3 === 0 ? [1] : [2, 3]
    });
  }
  return mockList;
};

let allMockData = generateMockData();

// ========== 获取列表数据 ==========
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filtered = [...allMockData];
    // 树节点过滤
    if (currentNodeId.value !== 0 && currentNodeId.value !== null) {
      filtered = filtered.filter(item => item.assign_type === currentNodeId.value);
    }
    // 查询条件过滤
    if (queryParams.course_id) {
      filtered = filtered.filter(item => item.course_id === queryParams.course_id);
    }
    if (queryParams.title) {
      filtered = filtered.filter(item => item.title.includes(queryParams.title));
    }
    if (queryParams.category_id) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.assign_type) {
      filtered = filtered.filter(item => item.assign_type === queryParams.assign_type);
    }
    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

// ========== 树节点点击 ==========
const handleTreeNodeClick = (data) => {
  currentNodeId.value = data.id;
  queryParams.pageNum = 1;
  if (data.id === 0) {
    queryParams.assign_type = null;
  } else {
    queryParams.assign_type = data.id;
  }
  getList();
};

// ========== 查询操作 ==========
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.course_id = null;
  queryParams.title = '';
  queryParams.category_id = null;
  queryParams.assign_type = null;
  queryParams.pageNum = 1;
  currentNodeId.value = 0;
  if (treeRef.value) {
    treeRef.value.setCurrentKey(0);
  }
  getList();
};

const handleAdvancedQuery = () => {
  Object.assign(queryParams, advancedParams);
  queryParams.pageNum = 1;
  advancedDrawerVisible.value = false;
  getList();
};

const handleAdvancedReset = () => {
  advancedParams.course_id = null;
  advancedParams.title = '';
  advancedParams.category_id = null;
  advancedParams.assign_type = null;
  advancedParams.class_id = null;
  advancedParams.start_time = '';
  advancedParams.end_time = '';
  advancedParams.last_study_time = '';
  advancedParams.course_duration = null;
  advancedParams.learned_duration = null;
  advancedParams.learn_progress = 0;
};

const handleAdvancedDrawerClose = () => {
  // 抽屉关闭不刷新列表（无数据变更）
};

// ========== 分页 ==========
const handlePagination = ({ page, limit }) => {
  queryParams.pageNum = page;
  queryParams.pageSize = limit;
  getList();
};

// ========== 选择行 ==========
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// ========== 添加/修改/查看 ==========
const dialogTitle = computed(() => {
  const map = { add: '新增课程分配', update: '修改课程分配', view: '查看课程分配' };
  return map[formMode.value] || '课程分配';
});

const handleAdd = () => {
  formMode.value = 'add';
  Object.keys(form).forEach(key => {
    if (key === 'discuss_ids' || key === 'note_ids') {
      form[key] = [];
    } else if (key === 'course_duration' || key === 'learned_duration' || key === 'learn_progress' || key === 'class_id') {
      form[key] = 0;
    } else {
      form[key] = null;
    }
  });
  fileList.value = [];
  formDialogVisible.value = true;
};

const handleUpdate = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  formMode.value = 'update';
  const row = selectedRows.value[0];
  Object.assign(form, {
    id: row.id,
    title: row.title,
    summary: row.summary,
    category_id: row.category_id,
    attachment: row.attachment,
    course_id: row.course_id,
    class_id: row.class_id,
    start_time: row.start_time,
    end_time: row.end_time,
    last_study_time: row.last_study_time,
    course_duration: row.course_duration,
    learned_duration: row.learned_duration,
    learn_progress: row.learn_progress,
    assign_type: row.assign_type,
    discuss_ids: row.discuss_ids || [],
    note_ids: row.note_ids || []
  });
  fileList.value = [];
  formDialogVisible.value = true;
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  formMode.value = 'view';
  const row = selectedRows.value[0];
  Object.assign(form, {
    id: row.id,
    title: row.title,
    summary: row.summary,
    category_id: row.category_id,
    attachment: row.attachment,
    course_id: row.course_id,
    class_id: row.class_id,
    start_time: row.start_time,
    end_time: row.end_time,
    last_study_time: row.last_study_time,
    course_duration: row.course_duration,
    learned_duration: row.learned_duration,
    learn_progress: row.learn_progress,
    assign_type: row.assign_type,
    discuss_ids: row.discuss_ids || [],
    note_ids: row.note_ids || []
  });
  fileList.value = [];
  formDialogVisible.value = true;
};

const handleViewDetail = (row) => {
  formMode.value = 'view';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    summary: row.summary,
    category_id: row.category_id,
    attachment: row.attachment,
    course_id: row.course_id,
    class_id: row.class_id,
    start_time: row.start_time,
    end_time: row.end_time,
    last_study_time: row.last_study_time,
    course_duration: row.course_duration,
    learned_duration: row.learned_duration,
    learn_progress: row.learn_progress,
    assign_type: row.assign_type,
    discuss_ids: row.discuss_ids || [],
    note_ids: row.note_ids || []
  });
  fileList.value = [];
  formDialogVisible.value = true;
};

// ========== 表单提交 ==========
const submitForm = async () => {
  if (!formRef.value) return;
  await formRef.value.validate((valid) => {
    if (!valid) {
      ElMessage.error('请完善表单必填项');
      return;
    }
    if (formMode.value === 'add') {
      const newId = Math.max(...allMockData.map(d => d.id), 0) + 1;
      allMockData.push({ ...form, id: newId });
      ElMessage.success('新增成功');
    } else if (formMode.value === 'update') {
      const idx = allMockData.findIndex(d => d.id === form.id);
      if (idx !== -1) {
        allMockData[idx] = { ...form };
      }
      ElMessage.success('修改成功');
    }
    formDialogVisible.value = false;
    getList();
  });
};

// ========== 弹窗关闭刷新 ==========
const handleDialogClose = () => {
  getList();
};

// ========== 导入导出 ==========
const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

const handleImportSubmit = () => {
  if (!uploadRef.value) {
    ElMessage.warning('请选择要上传的文件');
    return;
  }
  // 模拟导入成功
  ElMessage.success('导入成功');
  importDialogVisible.value = false;
  getList();
};

const handleImportSuccess = (response, file) => {
  ElMessage.success('导入成功');
  importDialogVisible.value = false;
  getList();
};

const handleImportError = (error) => {
  ElMessage.error('导入失败：' + (error.message || '未知错误'));
};

const handleExport = () => {
  // 构建导出查询参数
  const params = new URLSearchParams();
  if (queryParams.course_id) params.append('course_id', queryParams.course_id);
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.assign_type) params.append('assign_type', queryParams.assign_type);
  if (currentNodeId.value !== 0) params.append('assign_type', currentNodeId.value);
  const url = `/lowCode/data/${tableName}/export?${params.toString()}`;
  window.open(url, '_blank');
  ElMessage.success('导出已触发，请查看下载');
};

// ========== 初始化 ==========
onMounted(() => {
  getList();
  // 默认选中根节点
  if (treeRef.value) {
    treeRef.value.setCurrentKey(0);
  }
});
</script>

<style scoped>
.app-container {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
}

/* 左侧树面板 */
.tree-panel {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 16px;
  min-height: calc(100vh - 180px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.tree-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  gap: 8px;
}

.tree-title i {
  color: #409eff;
}

.assign-tree {
  --el-tree-node-hover-bg-color: #f5f7fa;
}

.tree-node {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 8px;
  border-radius: 6px;
  width: 100%;
  transition: all 0.2s;
}

.tree-node.is-active {
  background: #ecf5ff;
  color: #409eff;
  font-weight: 600;
  border: 1px solid #b3d8ff;
}

.tree-node i {
  font-size: 14px;
}

/* 查询卡片 */
.query-card {
  margin-bottom: 12px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.query-form {
  margin-bottom: 0;
}

.query-form .el-form-item {
  margin-bottom: 8px;
  margin-right: 16px;
}

/* 按钮区域 */
.button-area {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding: 8px 0;
}

/* 分页区域 */
.pagination-area {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

/* 表单弹窗 */
.form-dialog :deep(.el-dialog__body) {
  max-height: calc(90vh - 160px);
  overflow-y: auto;
  padding: 20px 24px;
  scrollbar-width: thin;
}

.form-dialog :deep(.el-dialog) {
  border-radius: 10px;
}

/* 导入弹窗上传区 */
.el-upload__tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}

/* 表格样式 */
:deep(.el-table) {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

:deep(.el-table .el-table__row) {
  cursor: pointer;
}

:deep(.el-table .el-table__row:hover) {
  background-color: #f5f7fa;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .query-form .el-form-item {
    width: calc(50% - 16px);
  }
}
</style>


















































































































































































































































































































































































































































































































