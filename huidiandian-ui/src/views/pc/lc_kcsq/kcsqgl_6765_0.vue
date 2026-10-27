<template>
  <title>课程申请管理 - 在线学习考试系统</title>
  <meta name="keywords" content="课程申请,在线学习,学习管理,课程审批">
  <meta name="description" content="课程申请管理页面，用于在线学习考试系统中课程申请的查询、添加、修改、审核、导入导出等业务功能。">

  <div class="app-container">
    <el-row :gutter="16" class="page-wrapper">
      <!-- 左侧树状节点区域 -->
      <el-col :span="5" class="left-tree-col">
        <div class="tree-card-wrapper" data-lc-type="tree" data-lc-category-type="lc_kcsq_shzt" data-lc-desc="审核状态数据字典树">
          <!-- LC_DYNAMIC_START: tree_lc_kcsq_shzt -->
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            node-key="id"
            :default-expand-all="true"
            :highlight-current="true"
            :expand-on-click-node="true"
            @node-click="handleTreeNodeClick"
            class="audit-tree"
          >
            <template #default="{ node, data }">
              <div
                class="tree-node-card"
                :class="{ 'is-active': currentNodeId === data.id }"
                @click.stop="handleTreeNodeClick(data)"
              >
                <i :class="getTreeNodeIcon(data.id)" class="tree-node-icon"></i>
                <span class="tree-node-label">{{ data.label }}</span>
                <span v-if="data.count !== undefined" class="tree-node-count">{{ data.count }}</span>
              </div>
            </template>
          </el-tree>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-col>

      <!-- 右侧主体区域 -->
      <el-col :span="19" class="right-main-col">
        <!-- 查询条件区域 -->
        <div class="query-section">
          <!-- LC_DYNAMIC_START: query_lc_kcsq -->
          <el-form :inline="true" :model="queryParams" class="query-form" data-lc-type="query" data-lc-desc="课程申请查询过滤">
            <el-form-item prop="title">
              <el-input
                v-model="queryParams.title"
                placeholder="请输入课程名称"
                clearable
                @keyup.enter="handleQuery"
                class="query-input"
              />
            </el-form-item>
            <el-form-item prop="category_id">
              <el-select
                v-model="queryParams.category_id"
                placeholder="请选择申请类型"
                clearable
                class="query-select"
              >
                <el-option label="全部" :value="null" />
                <el-option
                  v-for="item in categoryIdOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item prop="jjcd">
              <el-select
                v-model="queryParams.jjcd"
                placeholder="请选择紧急程度"
                clearable
                class="query-select"
              >
                <el-option label="全部" :value="null" />
                <el-option
                  v-for="item in jjcdOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item prop="shzt">
              <el-select
                v-model="queryParams.shzt"
                placeholder="请选择审核状态"
                clearable
                class="query-select"
              >
                <el-option label="全部" :value="null" />
                <el-option
                  v-for="item in shztOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 操作按钮区域 -->
        <div class="action-section">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
          <el-button icon="el-icon-s-operation" @click="drawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button icon="el-icon-upload2" @click="importVisible = true">导入</el-button>
          <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
          <el-button
            type="info"
            icon="el-icon-s-promotion"
            :disabled="!canSubmitAudit"
            @click="handleSubmitAudit"
          >提交审核</el-button>
          <el-button
            type="success"
            icon="el-icon-circle-check"
            :disabled="!canApprove"
            @click="handleApprove"
          >审核通过</el-button>
          <el-button
            type="danger"
            icon="el-icon-circle-close"
            :disabled="!canReject"
            @click="handleReject"
          >审核驳回</el-button>
        </div>

        <!-- 数据分页列表区域 -->
        <div class="table-section">
          <!-- LC_DYNAMIC_START: table_lc_kcsq -->
          <el-table
            :data="dataList"
            v-loading="loading"
            @selection-change="handleSelectionChange"
            stripe
            style="width: 100%"
            data-lc-type="table"
            data-lc-table="lc_kcsq"
            data-lc-desc="课程申请列表"
          >
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column type="index" label="序号" width="70" align="center" />
            <el-table-column label="课程名称" min-width="180">
              <template #default="scope">
                <el-link type="primary" @click="handleViewByRow(scope.row)">{{ scope.row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column label="申请类型" width="120" align="center">
              <template #default="scope">
                {{ getCategoryLabel(scope.row.category_id) }}
              </template>
            </el-table-column>
            <el-table-column label="紧急程度" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getJjcdTagType(scope.row.jjcd)" size="small">{{ getJjcdLabel(scope.row.jjcd) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="审核状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getShztTagType(scope.row.shzt)" size="small">{{ getShztLabel(scope.row.shzt) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->

          <Pagination
            v-show="total > 0"
            :total="total"
            :page="queryParams.pageNum"
            :limit="queryParams.pageSize"
            @pagination="getList"
          />
        </div>
      </el-col>
    </el-row>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      direction="rtl"
      size="420px"
      @close="drawerVisible = false"
    >
      <div class="drawer-content">
        <!-- LC_DYNAMIC_START: query_advanced_lc_kcsq -->
        <el-form :model="advancedParams" label-width="110px" class="advanced-form" data-lc-type="query" data-lc-desc="课程申请高级查询">
          <el-form-item label="课程名称" prop="title">
            <el-input v-model="advancedParams.title" placeholder="请输入课程名称" clearable />
          </el-form-item>
          <el-form-item label="申请类型" prop="category_id">
            <el-select v-model="advancedParams.category_id" placeholder="请选择申请类型" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in categoryIdOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="紧急程度" prop="jjcd">
            <el-select v-model="advancedParams.jjcd" placeholder="请选择紧急程度" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in jjcdOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="审核状态" prop="shzt">
            <el-select v-model="advancedParams.shzt" placeholder="请选择审核状态" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in shztOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="申请原因" prop="summary">
            <el-input v-model="advancedParams.summary" placeholder="请输入申请原因" clearable />
          </el-form-item>
          <el-form-item label="期望开始日期" prop="qwksrq">
            <el-date-picker
              v-model="advancedParams.qwksrq"
              type="date"
              placeholder="请选择期望开始日期"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="期望结束日期" prop="qwjsrq">
            <el-date-picker
              v-model="advancedParams.qwjsrq"
              type="date"
              placeholder="请选择期望结束日期"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="学习方式" prop="xxfs">
            <el-select v-model="advancedParams.xxfs" placeholder="请选择学习方式" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in xxfsOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否加急" prop="sfjj">
            <el-switch v-model="advancedParams.sfjj" active-value="1" inactive-value="0" />
          </el-form-item>
          <el-form-item label="联系人" prop="lxr">
            <el-input v-model="advancedParams.lxr" placeholder="请输入联系人" clearable />
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
        <div class="drawer-actions">
          <el-button type="primary" icon="el-icon-search" @click="handleAdvancedQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="resetAdvancedQuery">重置</el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 添加/修改/查看模态窗口 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      :close-on-click-modal="false"
      @close="handleDialogClose"
      class="form-dialog"
    >
      <div class="dialog-body">
        <!-- LC_DYNAMIC_START: form_lc_kcsq -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="110px"
          class="course-apply-form"
          data-lc-type="form"
          data-lc-table="lc_kcsq"
          data-lc-desc="课程申请保存表单"
        >
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="课程名称" prop="title">
                <el-input v-model="form.title" placeholder="请输入课程名称" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_course_id -->
              <el-form-item label="选择课程" prop="course_id" data-lc-type="relate" data-lc-table="lc_kc" data-lc-desc="选择课程关联">
                <div class="course-select-wrapper">
                  <el-input :model-value="selectedCourseName" placeholder="点击选择课程" readonly :disabled="formMode === 'view'" @click="courseSelectVisible = true" class="course-select-input" />
                  <el-button v-if="formMode !== 'view'" icon="el-icon-search" @click="courseSelectVisible = true" class="course-select-btn">选择</el-button>
                  <el-button v-if="form.course_id && formMode !== 'view'" icon="el-icon-close" @click="clearCourseSelect" class="course-clear-btn">清除</el-button>
                </div>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="申请类型" prop="category_id">
                <el-select v-model="form.category_id" placeholder="请选择申请类型" style="width: 100%" :disabled="formMode === 'view'">
                  <el-option v-for="item in categoryIdOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="紧急程度" prop="jjcd">
                <el-radio-group v-model="form.jjcd" :disabled="formMode === 'view'">
                  <el-radio v-for="item in jjcdOptions" :key="item.id" :label="item.id">{{ item.name }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="期望开始日期" prop="qwksrq">
                <el-date-picker
                  v-model="form.qwksrq"
                  type="date"
                  placeholder="请选择期望开始日期"
                  value-format="YYYY-MM-DD"
                  style="width: 100%"
                  :disabled="formMode === 'view'"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="期望结束日期" prop="qwjsrq">
                <el-date-picker
                  v-model="form.qwjsrq"
                  type="date"
                  placeholder="请选择期望结束日期"
                  value-format="YYYY-MM-DD"
                  style="width: 100%"
                  :disabled="formMode === 'view'"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="申请课时" prop="sqks">
                <el-input-number v-model="form.sqks" :min="1" :max="500" :disabled="formMode === 'view'" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="学习方式" prop="xxfs">
                <el-radio-group v-model="form.xxfs" :disabled="formMode === 'view'">
                  <el-radio v-for="item in xxfsOptions" :key="item.id" :label="item.id">{{ item.name }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="是否加急" prop="sfjj">
                <el-switch v-model="form.sfjj" active-value="1" inactive-value="0" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系人" prop="lxr">
                <el-input v-model="form.lxr" placeholder="请输入联系人" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="联系电话" prop="lxdh">
                <el-input v-model="form.lxdh" placeholder="请输入联系电话" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="审核状态" prop="shzt">
                <el-radio-group v-model="form.shzt" :disabled="formMode === 'view'">
                  <el-radio v-for="item in shztOptions" :key="item.id" :label="item.id">{{ item.name }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="申请原因" prop="summary">
                <el-input type="textarea" :rows="3" v-model="form.summary" placeholder="请输入申请原因" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="备注说明" prop="bz">
                <el-input type="textarea" :rows="2" v-model="form.bz" placeholder="请输入备注说明" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="附件" prop="attachment">
                <FileUpload v-model="form.attachment" :disabled="formMode === 'view'" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm">确 定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 课程选择弹窗 -->
    <el-dialog
      v-model="courseSelectVisible"
      title="选择课程"
      width="700px"
      destroy-on-close
      @close="courseSelectVisible = false"
    >
      <div class="course-select-dialog">
        <!-- LC_DYNAMIC_START: relate_lc_kc_list -->
        <el-form :inline="true" :model="courseQuery" class="course-query-form" data-lc-type="query" data-lc-desc="课程选择查询">
          <el-form-item>
            <el-input v-model="courseQuery.title" placeholder="请输入课程名称" clearable @keyup.enter="loadCourseList" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="loadCourseList">查询</el-button>
          </el-form-item>
        </el-form>
        <el-table
          :data="courseList"
          v-loading="courseLoading"
          highlight-current-row
          @row-click="handleCourseRowClick"
          style="width: 100%; cursor: pointer"
          data-lc-type="table"
          data-lc-table="lc_kc"
          data-lc-desc="课程选择列表"
        >
          <el-table-column label="序号" type="index" width="60" align="center" />
          <el-table-column label="课程名称" prop="title" min-width="150" />
          <el-table-column label="课程编号" prop="course_no" width="120" />
          <el-table-column label="讲师" prop="teacher" width="100" />
          <el-table-column label="课程时长(分钟)" prop="duration" width="110" align="center" />
        </el-table>
        <!-- LC_DYNAMIC_END -->
        <Pagination
          v-show="courseTotal > 0"
          :total="courseTotal"
          :page="courseQuery.pageNum"
          :limit="courseQuery.pageSize"
          @pagination="loadCourseList"
        />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="courseSelectVisible = false">取 消</el-button>
          <el-button type="primary" @click="confirmCourseSelect">确 定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importVisible"
      title="导入课程申请"
      width="520px"
      destroy-on-close
      @close="handleImportDialogClose"
    >
      <div class="import-dialog">
        <el-upload
          ref="uploadRef"
          action="#"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          class="import-upload"
        >
          <el-button type="primary" icon="el-icon-upload2">选择文件</el-button>
          <template #tip>
            <div class="el-upload__tip">
              仅支持 xlsx/xls 格式文件，请先下载模板填写后上传
            </div>
          </template>
        </el-upload>
        <div class="import-actions">
          <el-button icon="el-icon-download" @click="downloadTemplate">下载模板</el-button>
          <el-button type="primary" :loading="importLoading" @click="handleImportSubmit">开始导入</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from '@/components/Pagination';
import FileUpload from '@/components/FileUpload';

const route = useRoute();
const router = useRouter();

// 表格名称
const tableName = 'lc_kcsq';

// 左侧树相关
const treeRef = ref(null);
const currentNodeId = ref('all');
const treeProps = { label: 'label', children: 'children' };
const treeData = ref([
  { id: 'all', label: '全部审核状态', count: 0 },
  { id: '0', label: '待审核', count: 0 },
  { id: '1', label: '已通过', count: 0 },
  { id: '2', label: '已驳回', count: 0 }
]);

// 数据字典选项
const categoryIdOptions = [
  { id: 1, name: '新课程申请' },
  { id: 2, name: '重修申请' },
  { id: 3, name: '旁听申请' },
  { id: 4, name: '换班申请' }
];

const jjcdOptions = [
  { id: '0', name: '普通' },
  { id: '1', name: '紧急' },
  { id: '2', name: '特急' }
];

const shztOptions = [
  { id: '0', name: '待审核' },
  { id: '1', name: '已通过' },
  { id: '2', name: '已驳回' }
];

const xxfsOptions = [
  { id: '0', name: '线上' },
  { id: '1', name: '线下' },
  { id: '2', name: '混合' }
];

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: null,
  category_id: null,
  jjcd: null,
  shzt: null
});

// 高级查询参数
const advancedParams = reactive({
  title: null,
  category_id: null,
  jjcd: null,
  shzt: null,
  summary: null,
  qwksrq: null,
  qwjsrq: null,
  xxfs: null,
  sfjj: null,
  lxr: null
});

// 列表数据
const dataList = ref([]);
const loading = ref(false);
const total = ref(0);
const selectedRows = ref([]);

// 表单弹窗
const dialogVisible = ref(false);
const dialogTitle = ref('');
const formMode = ref('add');
const formRef = ref(null);
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  qwksrq: '',
  qwjsrq: '',
  sqks: 1,
  xxfs: '0',
  jjcd: '0',
  sfjj: '0',
  lxr: '',
  lxdh: '',
  shzt: '0',
  bz: '',
  course_id: null
});

const rules = {
  title: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择申请类型', trigger: 'change' }],
  jjcd: [{ required: true, message: '请选择紧急程度', trigger: 'change' }],
  xxfs: [{ required: true, message: '请选择学习方式', trigger: 'change' }],
  lxr: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  lxdh: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '请输入正确的联系电话', trigger: 'blur' }
  ]
};

// 高级查询抽屉
const drawerVisible = ref(false);

// 课程选择弹窗
const courseSelectVisible = ref(false);
const courseQuery = reactive({ pageNum: 1, pageSize: 10, title: null });
const courseList = ref([]);
const courseLoading = ref(false);
const courseTotal = ref(0);
const selectedCourse = ref(null);
const selectedCourseName = computed(() => {
  if (form.course_id && selectedCourse.value) {
    return selectedCourse.value.title || '';
  }
  return '';
});

// 导入弹窗
const importVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);

// 模拟课程数据
const mockCourseData = [
  { id: 1, title: 'Vue 3 从入门到精通', course_no: 'KC2026001', teacher: '张老师', duration: 360, category_id: 1 },
  { id: 2, title: 'Java 高级程序设计', course_no: 'KC2026002', teacher: '李老师', duration: 480, category_id: 2 },
  { id: 3, title: '数据结构与算法', course_no: 'KC2026003', teacher: '王老师', duration: 300, category_id: 3 },
  { id: 4, title: '网络基础知识', course_no: 'KC2026004', teacher: '赵老师', duration: 240, category_id: 1 },
  { id: 5, title: '数据库原理与应用', course_no: 'KC2026005', teacher: '孙老师', duration: 320, category_id: 2 },
  { id: 6, title: 'Python 数据分析', course_no: 'KC2026006', teacher: '周老师', duration: 400, category_id: 3 },
  { id: 7, title: '软件工程导论', course_no: 'KC2026007', teacher: '吴老师', duration: 280, category_id: 1 },
  { id: 8, title: '操作系统原理', course_no: 'KC2026008', teacher: '郑老师', duration: 360, category_id: 2 }
];

// 模拟申请数据
const mockApplyData = [
  { id: 1, title: 'Vue 3 从入门到精通', summary: '希望系统学习Vue 3框架知识', category_id: 1, qwksrq: '2026-09-01', qwjsrq: '2026-10-31', sqks: 40, xxfs: '0', jjcd: '1', sfjj: '1', lxr: '张三', lxdh: '13800138001', shzt: '0', bz: '希望尽快安排', course_id: 1, attachment: '' },
  { id: 2, title: 'Java 高级程序设计', summary: '提升Java编程能力', category_id: 1, qwksrq: '2026-09-15', qwjsrq: '2026-12-15', sqks: 56, xxfs: '1', jjcd: '0', sfjj: '0', lxr: '李四', lxdh: '13800138002', shzt: '0', bz: '', course_id: 2, attachment: '' },
  { id: 3, title: '数据结构与算法', summary: '备考算法面试', category_id: 2, qwksrq: '2026-08-20', qwjsrq: '2026-11-20', sqks: 35, xxfs: '2', jjcd: '2', sfjj: '1', lxr: '王五', lxdh: '13800138003', shzt: '1', bz: '', course_id: 3, attachment: '' },
  { id: 4, title: '网络基础知识', summary: '网络知识入门学习', category_id: 3, qwksrq: '2026-10-01', qwjsrq: '2026-12-31', sqks: 28, xxfs: '0', jjcd: '0', sfjj: '0', lxr: '赵六', lxdh: '13800138004', shzt: '2', bz: '已被驳回，重新申请', course_id: 4, attachment: '' },
  { id: 5, title: '数据库原理与应用', summary: '数据库进阶学习', category_id: 1, qwksrq: '2026-09-10', qwjsrq: '2026-11-30', sqks: 38, xxfs: '1', jjcd: '1', sfjj: '0', lxr: '孙七', lxdh: '13800138005', shzt: '0', bz: '', course_id: 5, attachment: '' },
  { id: 6, title: 'Python 数据分析', summary: '数据分析技能提升', category_id: 4, qwksrq: '2026-09-20', qwjsrq: '2026-12-20', sqks: 45, xxfs: '2', jjcd: '1', sfjj: '1', lxr: '周八', lxdh: '13800138006', shzt: '0', bz: '想转行做数据分析', course_id: 6, attachment: '' },
  { id: 7, title: '软件工程导论', summary: '软件工程课程学习', category_id: 1, qwksrq: '2026-08-25', qwjsrq: '2026-10-25', sqks: 30, xxfs: '0', jjcd: '0', sfjj: '0', lxr: '吴九', lxdh: '13800138007', shzt: '1', bz: '', course_id: 7, attachment: '' },
  { id: 8, title: '操作系统原理', summary: '操作系统基础学习', category_id: 1, qwksrq: '2026-10-10', qwjsrq: '2026-12-10', sqks: 36, xxfs: '1', jjcd: '2', sfjj: '1', lxr: '郑十', lxdh: '13800138008', shzt: '2', bz: '申请被驳回，重新提交', course_id: 8, attachment: '' },
  { id: 9, title: 'Java 高级程序设计', summary: 'Java 二次学习', category_id: 2, qwksrq: '2026-11-01', qwjsrq: '2027-01-31', sqks: 56, xxfs: '0', jjcd: '0', sfjj: '0', lxr: '钱十一', lxdh: '13800138009', shzt: '0', bz: '', course_id: 2, attachment: '' },
  { id: 10, title: 'Vue 3 从入门到精通', summary: 'Vue3 二次复习', category_id: 2, qwksrq: '2026-09-05', qwjsrq: '2026-11-05', sqks: 40, xxfs: '2', jjcd: '1', sfjj: '0', lxr: '冯十二', lxdh: '13800138010', shzt: '0', bz: '', course_id: 1, attachment: '' }
];

// 按钮禁用状态
const canApprove = computed(() => {
  return selectedRows.value.length > 0 && selectedRows.value.every(row => row.shzt === '0');
});

const canReject = computed(() => {
  return selectedRows.value.length > 0 && selectedRows.value.every(row => row.shzt === '0');
});

const canSubmitAudit = computed(() => {
  return selectedRows.value.length > 0 && selectedRows.value.every(row => row.shzt === '2');
});

// 获取字典标签
const getCategoryLabel = (val) => {
  const item = categoryIdOptions.find(o => o.id === val);
  return item ? item.name : '-';
};

const getJjcdLabel = (val) => {
  const item = jjcdOptions.find(o => o.id === String(val));
  return item ? item.name : '-';
};

const getShztLabel = (val) => {
  const item = shztOptions.find(o => o.id === String(val));
  return item ? item.name : '-';
};

const getJjcdTagType = (val) => {
  const map = { '0': 'info', '1': 'warning', '2': 'danger' };
  return map[String(val)] || 'info';
};

const getShztTagType = (val) => {
  const map = { '0': 'warning', '1': 'success', '2': 'danger' };
  return map[String(val)] || 'info';
};

// 获取树节点图标
const getTreeNodeIcon = (id) => {
  if (id === 'all') return 'el-icon-menu';
  if (id === '0') return 'el-icon-time';
  if (id === '1') return 'el-icon-circle-check';
  if (id === '2') return 'el-icon-circle-close';
  return 'el-icon-folder';
};

// 左侧树点击
const handleTreeNodeClick = (data) => {
  currentNodeId.value = data.id;
  if (data.id === 'all') {
    queryParams.shzt = null;
  } else {
    queryParams.shzt = String(data.id);
  }
  queryParams.pageNum = 1;
  getList();
};

// 查询
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

// 重置查询
const resetQuery = () => {
  queryParams.title = null;
  queryParams.category_id = null;
  queryParams.jjcd = null;
  queryParams.shzt = null;
  queryParams.pageNum = 1;
  currentNodeId.value = 'all';
  getList();
};

// 高级查询
const handleAdvancedQuery = () => {
  // 将高级查询参数同步到基础查询参数
  queryParams.title = advancedParams.title;
  queryParams.category_id = advancedParams.category_id;
  queryParams.jjcd = advancedParams.jjcd;
  queryParams.shzt = advancedParams.shzt;
  queryParams.pageNum = 1;
  drawerVisible.value = false;
  getList();
};

// 重置高级查询
const resetAdvancedQuery = () => {
  advancedParams.title = null;
  advancedParams.category_id = null;
  advancedParams.jjcd = null;
  advancedParams.shzt = null;
  advancedParams.summary = null;
  advancedParams.qwksrq = null;
  advancedParams.qwjsrq = null;
  advancedParams.xxfs = null;
  advancedParams.sfjj = null;
  advancedParams.lxr = null;
};

// 获取列表数据
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filtered = [...mockApplyData];

    // 应用查询条件
    if (queryParams.title) {
      filtered = filtered.filter(item => item.title && item.title.includes(queryParams.title));
    }
    if (queryParams.category_id) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.jjcd) {
      filtered = filtered.filter(item => String(item.jjcd) === String(queryParams.jjcd));
    }
    if (queryParams.shzt) {
      filtered = filtered.filter(item => String(item.shzt) === String(queryParams.shzt));
    }
    // 高级查询额外条件
    if (advancedParams.summary) {
      filtered = filtered.filter(item => item.summary && item.summary.includes(advancedParams.summary));
    }
    if (advancedParams.qwksrq) {
      filtered = filtered.filter(item => item.qwksrq >= advancedParams.qwksrq);
    }
    if (advancedParams.qwjsrq) {
      filtered = filtered.filter(item => item.qwjsrq <= advancedParams.qwjsrq);
    }
    if (advancedParams.xxfs) {
      filtered = filtered.filter(item => String(item.xxfs) === String(advancedParams.xxfs));
    }
    if (advancedParams.sfjj) {
      filtered = filtered.filter(item => String(item.sfjj) === String(advancedParams.sfjj));
    }
    if (advancedParams.lxr) {
      filtered = filtered.filter(item => item.lxr && item.lxr.includes(advancedParams.lxr));
    }

    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);

    // 更新树节点计数
    updateTreeCounts();

    loading.value = false;
  }, 300);
};

// 更新树节点计数
const updateTreeCounts = () => {
  const counts = { all: mockApplyData.length, '0': 0, '1': 0, '2': 0 };
  mockApplyData.forEach(item => {
    if (counts[String(item.shzt)] !== undefined) {
      counts[String(item.shzt)]++;
    }
  });
  treeData.value = [
    { id: 'all', label: '全部审核状态', count: counts.all },
    { id: '0', label: '待审核', count: counts['0'] },
    { id: '1', label: '已通过', count: counts['1'] },
    { id: '2', label: '已驳回', count: counts['2'] }
  ];
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 添加
const handleAdd = () => {
  formMode.value = 'add';
  dialogTitle.value = '添加课程申请';
  resetForm();
  dialogVisible.value = true;
};

// 修改
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据进行修改');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'edit';
  dialogTitle.value = '修改课程申请';
  Object.assign(form, JSON.parse(JSON.stringify(row)));
  selectedCourse.value = mockCourseData.find(c => c.id === row.course_id) || null;
  dialogVisible.value = true;
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据进行查看');
    return;
  }
  const row = selectedRows.value[0];
  handleViewByRow(row);
};

// 点击行查看
const handleViewByRow = (row) => {
  formMode.value = 'view';
  dialogTitle.value = '查看课程申请';
  Object.assign(form, JSON.parse(JSON.stringify(row)));
  selectedCourse.value = mockCourseData.find(c => c.id === row.course_id) || null;
  dialogVisible.value = true;
};

// 重置表单
const resetForm = () => {
  form.id = null;
  form.title = '';
  form.summary = '';
  form.category_id = null;
  form.attachment = '';
  form.qwksrq = '';
  form.qwjsrq = '';
  form.sqks = 1;
  form.xxfs = '0';
  form.jjcd = '0';
  form.sfjj = '0';
  form.lxr = '';
  form.lxdh = '';
  form.shzt = '0';
  form.bz = '';
  form.course_id = null;
  selectedCourse.value = null;
};

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    // 模拟保存
    setTimeout(() => {
      ElMessage.success(formMode.value === 'add' ? '添加成功' : '修改成功');
      dialogVisible.value = false;
      // 模拟添加/修改数据
      if (formMode.value === 'add') {
        const newId = Math.max(...mockApplyData.map(d => d.id)) + 1;
        const newRecord = { ...form, id: newId };
        mockApplyData.unshift(newRecord);
      } else {
        const idx = mockApplyData.findIndex(d => d.id === form.id);
        if (idx !== -1) {
          mockApplyData[idx] = { ...mockApplyData[idx], ...form };
        }
      }
      getList();
    }, 300);
  } catch (error) {
    ElMessage.error('请检查表单必填项');
  }
};

// 弹窗关闭
const handleDialogClose = () => {
  getList();
};

// 提交审核
const handleSubmitAudit = () => {
  if (selectedRows.value.length === 0) return;
  ElMessageBox.confirm('确认将选中的已驳回申请提交审核？', '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const idx = mockApplyData.findIndex(d => d.id === row.id);
        if (idx !== -1) {
          mockApplyData[idx].shzt = '0';
        }
      });
      ElMessage.success('提交审核成功');
      getList();
    })
    .catch(() => {});
};

// 审核通过
const handleApprove = () => {
  if (selectedRows.value.length === 0) return;
  ElMessageBox.confirm('确认审核通过选中的申请？', '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const idx = mockApplyData.findIndex(d => d.id === row.id);
        if (idx !== -1) {
          mockApplyData[idx].shzt = '1';
        }
      });
      ElMessage.success('审核通过成功');
      getList();
    })
    .catch(() => {});
};

// 审核驳回
const handleReject = () => {
  if (selectedRows.value.length === 0) return;
  ElMessageBox.confirm('确认驳回选中的申请？', '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const idx = mockApplyData.findIndex(d => d.id === row.id);
        if (idx !== -1) {
          mockApplyData[idx].shzt = '2';
        }
      });
      ElMessage.success('审核驳回成功');
      getList();
    })
    .catch(() => {});
};

// 导出
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.jjcd) params.append('jjcd', queryParams.jjcd);
  if (queryParams.shzt) params.append('shzt', queryParams.shzt);
  const url = `/lowCode/data/${tableName}/export?${params.toString()}`;
  window.open(url, '_blank');
  ElMessage.success('导出任务已提交');
};

// 下载导入模板
const downloadTemplate = () => {
  window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

// 文件选择
const handleFileChange = (file) => {
  importFile.value = file.raw;
};

const handleFileRemove = () => {
  importFile.value = null;
};

// 导入提交
const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }
  importLoading.value = true;
  setTimeout(() => {
    importLoading.value = false;
    importVisible.value = false;
    importFile.value = null;
    ElMessage.success('导入成功');
    getList();
  }, 800);
};

// 导入弹窗关闭
const handleImportDialogClose = () => {
  importFile.value = null;
  if (uploadRef.value) {
    uploadRef.value.clearFiles();
  }
  getList();
};

// 加载课程列表
const loadCourseList = () => {
  courseLoading.value = true;
  setTimeout(() => {
    let filtered = [...mockCourseData];
    if (courseQuery.title) {
      filtered = filtered.filter(item => item.title && item.title.includes(courseQuery.title));
    }
    courseTotal.value = filtered.length;
    const start = (courseQuery.pageNum - 1) * courseQuery.pageSize;
    const end = start + courseQuery.pageSize;
    courseList.value = filtered.slice(start, end);
    courseLoading.value = false;
  }, 200);
};

// 课程行点击
const handleCourseRowClick = (row) => {
  selectedCourse.value = row;
};

// 确认课程选择
const confirmCourseSelect = () => {
  if (!selectedCourse.value) {
    ElMessage.warning('请选择一门课程');
    return;
  }
  form.course_id = selectedCourse.value.id;
  if (form.title === '') {
    form.title = selectedCourse.value.title;
  }
  courseSelectVisible.value = false;
};

// 清除课程选择
const clearCourseSelect = () => {
  form.course_id = null;
  selectedCourse.value = null;
};

onMounted(() => {
  getList();
  loadCourseList();
});
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  padding: 16px;
  background: #f0f2f5;
}

.page-wrapper {
  height: 100%;
}

/* 左侧树样式 */
.left-tree-col {
  padding-right: 8px;
}

.tree-card-wrapper {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  height: calc(100vh - 48px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.audit-tree {
  background: transparent;
}

.audit-tree :deep(.el-tree-node) {
  margin: 4px 0;
}

.audit-tree :deep(.el-tree-node__content) {
  height: auto;
  padding: 0;
  background: transparent;
}

.tree-node-card {
  width: 100%;
  padding: 12px 14px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  margin: 4px 0;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.25s;
  background: #fafbfc;
}

.tree-node-card:hover {
  border-color: #409eff;
  box-shadow: 0 3px 10px rgba(64, 158, 255, 0.25);
  background: #ecf5ff;
}

.tree-node-card.is-active {
  border-color: #409eff;
  background: #409eff;
  color: #fff;
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.35);
}

.tree-node-icon {
  font-size: 16px;
  flex-shrink: 0;
}

.tree-node-label {
  flex: 1;
  font-size: 14px;
  font-weight: 500;
}

.tree-node-count {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.08);
  flex-shrink: 0;
}

.tree-node-card.is-active .tree-node-count {
  background: rgba(255, 255, 255, 0.25);
}

/* 右侧主体 */
.right-main-col {
  padding-left: 8px;
}

.query-section {
  background: #fff;
  border-radius: 12px;
  padding: 16px 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  margin-bottom: 12px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
  margin-right: 12px;
}

.query-input {
  width: 200px;
}

.query-select {
  width: 160px;
}

.action-section {
  background: #fff;
  border-radius: 12px;
  padding: 12px 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.action-section .el-button {
  margin-left: 0;
}

.table-section {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
}

.table-section :deep(.el-table) {
  margin-bottom: 12px;
}

/* 抽屉样式 */
.drawer-content {
  padding: 8px 4px;
}

.advanced-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.drawer-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #e4e7ed;
}

/* 模态窗口样式 */
.form-dialog :deep(.el-dialog__body) {
  padding: 20px 24px;
  height: calc(90vh - 130px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.dialog-body {
  max-height: 100%;
}

.course-apply-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.course-select-wrapper {
  display: flex;
  gap: 8px;
  width: 100%;
}

.course-select-input {
  flex: 1;
}

.course-select-btn,
.course-clear-btn {
  flex-shrink: 0;
}

.dialog-footer {
  text-align: right;
}

/* 课程选择弹窗 */
.course-select-dialog {
  padding: 4px 0;
}

.course-query-form {
  margin-bottom: 12px;
}

/* 导入弹窗 */
.import-dialog {
  padding: 8px 0;
}

.import-upload {
  margin-bottom: 16px;
}

.import-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .query-input {
    width: 150px;
  }
  .query-select {
    width: 130px;
  }
}
</style>


















































































































































































































































































































































































































































































































