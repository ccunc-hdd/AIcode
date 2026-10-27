<template>
  <div class="pxbsq-detail-container">
    <title>培训班申请详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班申请,培训管理,在线学习考试系统">
    <meta name="description" content="培训班申请详情页，用于维护和查看培训班的报名申请信息，支持申请提交、审核等操作。">

    <div class="detail-header">
      <div class="header-left">
        <i class="el-icon-document"></i>
        <span class="header-title">{{ pageTitle }}</span>
      </div>
      <div class="header-actions">
        <el-button v-if="formMode !== 'create'" type="primary" icon="el-icon-check" @click="handleSave" :loading="saveLoading">保存</el-button>
        <el-button v-if="formMode !== 'create' && canSubmit" type="success" icon="el-icon-s-promotion" @click="handleSubmit" :loading="submitLoading">提交</el-button>
        <el-button v-if="canApprove" type="warning" icon="el-icon-circle-check" @click="handleApprove">审核通过</el-button>
        <el-button v-if="canReject" type="danger" icon="el-icon-circle-close" @click="handleReject">审核驳回</el-button>
        <el-button icon="el-icon-back" @click="handleBack">返回列表</el-button>
      </div>
    </div>

    <!-- LC_DYNAMIC_START: form_lc_pxbsq -->
    <el-form ref="formRef" :model="form" :rules="rules" label-width="140px" class="detail-form" data-lc-type="form" data-lc-table="lc_pxbsq" data-lc-desc="培训班申请详情表单">
      <!-- 申请基本信息分组 -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('base')">
          <i :class="expandedGroups.base ? 'el-icon-arrow-down' : 'el-icon-arrow-right'" class="group-arrow"></i>
          <i class="el-icon-user-solid group-icon"></i>
          <span class="group-title">申请基本信息</span>
        </div>
        <div v-show="expandedGroups.base" class="group-body">
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="申请标题" prop="title">
                <el-input v-model="form.title" placeholder="请输入申请标题" :readonly="isView" clearable maxlength="200" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请编号" prop="sq_code">
                <el-input v-model="form.sq_code" placeholder="系统自动生成，可修改" :readonly="isView" clearable maxlength="50" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请人" prop="sq_user">
                <!-- LC_DYNAMIC_START: relate_sq_user -->
                <div data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="申请人">
                  <el-select v-model="form.sq_user" placeholder="请选择申请人" :readonly="isView" clearable filterable style="width:100%" @change="handleUserChange">
                    <el-option v-for="item in sqUserOptions" :key="item.userId" :label="item.nickName || item.userName" :value="item.userId" />
                  </el-select>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请部门" prop="sq_dept">
                <!-- LC_DYNAMIC_START: relate_sq_dept -->
                <div data-lc-type="relate" data-lc-table="sys_dept" data-lc-desc="申请部门">
                  <el-select v-model="form.sq_dept" placeholder="请选择申请部门" :readonly="isView" clearable filterable style="width:100%" @change="handleDeptChange">
                    <el-option v-for="item in deptOptions" :key="item.deptId" :label="item.deptName" :value="item.deptId" />
                  </el-select>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系电话" prop="sq_phone">
                <el-input v-model="form.sq_phone" placeholder="请输入联系电话" :readonly="isView" clearable maxlength="20" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请类型" prop="sq_type">
                <!-- LC_DYNAMIC_START: options_sq_type -->
                <div data-lc-type="options" data-lc-desc="申请类型下拉选项">
                  <el-select v-model="form.sq_type" placeholder="请选择申请类型" :readonly="isView" clearable style="width:100%">
                    <el-option v-for="item in sqTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="报名方式" prop="sq_sign_mode">
                <!-- LC_DYNAMIC_START: options_sq_sign_mode -->
                <div data-lc-type="options" data-lc-desc="报名方式下拉选项">
                  <el-select v-model="form.sq_sign_mode" placeholder="请选择报名方式" :readonly="isView" clearable style="width:100%">
                    <el-option v-for="item in signModeOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="培训方式" prop="category_id">
                <!-- LC_DYNAMIC_START: options_category_id -->
                <div data-lc-type="options" data-lc-desc="培训方式下拉选项">
                  <el-select v-model="form.category_id" placeholder="请选择培训方式" :readonly="isView" clearable style="width:100%">
                    <el-option v-for="item in trainingModeOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 培训班及日程信息分组 -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('train')">
          <i :class="expandedGroups.train ? 'el-icon-arrow-down' : 'el-icon-arrow-right'" class="group-arrow"></i>
          <i class="el-icon-notebook-2 group-icon"></i>
          <span class="group-title">培训班及日程信息</span>
        </div>
        <div v-show="expandedGroups.train" class="group-body">
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="选择培训班" prop="pxb_id">
                <!-- LC_DYNAMIC_START: relate_pxb_id -->
                <div data-lc-type="relate" data-lc-table="lc_pxb" data-lc-desc="选择培训班">
                  <div class="pxb-select-wrapper">
                    <el-button v-if="!isView" type="primary" plain icon="el-icon-search" @click="openPxbDialog" style="margin-right:8px;">选择培训班</el-button>
                    <span v-if="selectedPxb" class="pxb-info">
                      <span class="pxb-name" @click="viewPxbDetail" style="color:#409EFF;cursor:pointer;text-decoration:underline;">{{ selectedPxb.title }}</span>
                      <span class="pxb-meta" v-if="selectedPxb.pxb_mode">（培训方式：{{ getDictLabel(trainingModeOptions, selectedPxb.pxb_mode) }}）</span>
                      <span class="pxb-meta" v-if="selectedPxb.pxb_start_date"> {{ selectedPxb.pxb_start_date }} ~ {{ selectedPxb.pxb_end_date }}</span>
                    </span>
                    <span v-else-if="form.pxb_id" class="pxb-info">
                      <span class="pxb-name" @click="viewPxbDetail" style="color:#409EFF;cursor:pointer;text-decoration:underline;">{{ form.pxb_id }}</span>
                    </span>
                  </div>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="开始日期" prop="sq_start_date">
                <el-date-picker v-model="form.sq_start_date" type="date" placeholder="请选择开始日期" value-format="YYYY-MM-DD" :readonly="isView" style="width:100%" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="结束日期" prop="sq_end_date">
                <el-date-picker v-model="form.sq_end_date" type="date" placeholder="请选择结束日期" value-format="YYYY-MM-DD" :readonly="isView" style="width:100%" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="申请理由" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="4" placeholder="请输入申请理由" :readonly="isView" maxlength="1000" show-word-limit />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 审核与流程信息分组 -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('audit')">
          <i :class="expandedGroups.audit ? 'el-icon-arrow-down' : 'el-icon-arrow-right'" class="group-arrow"></i>
          <i class="el-icon-s-check group-icon"></i>
          <span class="group-title">审核与流程信息</span>
        </div>
        <div v-show="expandedGroups.audit" class="group-body">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="审核状态">
                <!-- LC_DYNAMIC_START: options_sq_audit_state -->
                <div data-lc-type="options" data-lc-desc="审核状态下拉选项">
                  <el-select v-model="form.sq_audit_state" placeholder="请选择审核状态" :readonly="true" clearable style="width:100%">
                    <el-option v-for="item in auditStateOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="数据审核状态">
                <el-tag :type="form.dataStatus === '0' ? 'success' : 'danger'" size="default">{{ form.dataStatus === '0' ? '正常' : '已删除' }}</el-tag>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="创建者">
                <el-input :model-value="form.createByName || form.createBy || '-'" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="创建者所在部门">
                <el-input :model-value="form.createDeptName || '-'" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="创建者所在单位">
                <el-input :model-value="form.createOrgName || '-'" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="创建时间">
                <el-input :model-value="form.createTime || '-'" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="修改时间">
                <el-input :model-value="form.updateTime || '-'" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="逻辑删除标识">
                <el-tag :type="form.delFlag === '0' ? 'success' : 'info'" size="default">{{ form.delFlag === '0' ? '未删除' : '已删除' }}</el-tag>
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 附件与备注分组 -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('attachment')">
          <i :class="expandedGroups.attachment ? 'el-icon-arrow-down' : 'el-icon-arrow-right'" class="group-arrow"></i>
          <i class="el-icon-paperclip group-icon"></i>
          <span class="group-title">附件与备注</span>
        </div>
        <div v-show="expandedGroups.attachment" class="group-body">
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="申请附件" prop="attachment">
                <!-- LC_DYNAMIC_START: options_attachment -->
                <div data-lc-type="options" data-lc-desc="申请附件上传">
                  <file-upload
                    v-model="form.attachment"
                    :is-edit="!isView"
                    :limit="10"
                    :file-size="50"
                    accept=".pdf,.doc,.docx,.xls,.xlsx,.zip,.rar"
                    @handle-download="handleDownloadAttachment"
                    @handle-delete="handleDeleteAttachment"
                  />
                </div>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="备注" prop="sq_remark">
                <el-input v-model="form.sq_remark" type="textarea" :rows="4" placeholder="请输入备注信息" :readonly="isView" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->

    <!-- 培训班选择弹窗 -->
    <el-dialog v-model="pxbDialogVisible" title="选择培训班" width="900px" destroy-on-close @close="handlePxbDialogClose">
      <!-- LC_DYNAMIC_START: query_lc_pxb -->
      <div class="pxb-query-bar" data-lc-type="query" data-lc-desc="培训班选择查询">
        <el-form :inline="true" :model="pxbQueryParams" style="width:100%">
          <el-form-item label="培训班名称">
            <el-input v-model="pxbQueryParams.title" placeholder="请输入培训班名称" clearable @keyup.enter="searchPxbList" />
          </el-form-item>
          <el-form-item label="培训方式">
            <el-select v-model="pxbQueryParams.pxb_mode" placeholder="请选择" clearable style="width:160px">
              <el-option v-for="item in trainingModeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="searchPxbList">查询</el-button>
            <el-button icon="el-icon-refresh" @click="resetPxbQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- LC_DYNAMIC_START: table_lc_pxb_select -->
      <el-table :data="pxbList" border stripe v-loading="pxbLoading" highlight-current-row @row-click="handlePxbRowClick" data-lc-type="table" data-lc-table="lc_pxb" data-lc-desc="培训班选择列表" max-height="400" style="margin-top:12px;">
        <el-table-column prop="title" label="培训班名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="pxb_mode" label="培训方式" width="120">
          <template #default="{ row }">
            {{ getDictLabel(trainingModeOptions, row.pxb_mode) }}
          </template>
        </el-table-column>
        <el-table-column prop="pxb_start_date" label="开始日期" width="120" />
        <el-table-column prop="pxb_end_date" label="结束日期" width="120" />
        <el-table-column prop="pxb_duration" label="学时" width="80" />
        <el-table-column prop="pxb_location" label="培训地点" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ row }">
            <el-button type="text" size="small" @click.stop="confirmPxbSelect(row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->

      <template #footer>
        <el-button @click="pxbDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="pxbDialogVisible = false">确定</el-button>
      </template>
    </el-dialog>

    <!-- 审核驳回弹窗 -->
    <el-dialog v-model="rejectDialogVisible" title="审核驳回" width="500px" destroy-on-close>
      <el-form :model="rejectForm" label-width="100px">
        <el-form-item label="驳回意见" prop="rejectRemark">
          <el-input v-model="rejectForm.rejectRemark" type="textarea" :rows="4" placeholder="请输入驳回意见" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject" :loading="rejectLoading">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileUpload from '@/components/FileUpload';

const route = useRoute();
const router = useRouter();

// ========== 页面模式 ==========
const formMode = computed(() => route.query.mode || 'view');
const isView = computed(() => formMode.value === 'view');
const recordId = computed(() => route.query.id || '');
const pageTitle = computed(() => {
  if (formMode.value === 'create') return '新增培训班申请';
  if (formMode.value === 'edit') return '编辑培训班申请';
  return '培训班申请详情';
});

// ========== 权限判断 ==========
const canSubmit = computed(() => {
  const state = form.sq_audit_state;
  return (!state || state === '0') && formMode.value !== 'view';
});
const canApprove = computed(() => {
  return form.sq_audit_state === '1' && formMode.value !== 'create';
});
const canReject = computed(() => {
  return form.sq_audit_state === '1' && formMode.value !== 'create';
});

// ========== 表单数据 ==========
const formRef = ref(null);
const form = reactive({
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  sq_code: '',
  sq_user: '',
  sq_dept: '',
  sq_start_date: '',
  sq_end_date: '',
  sq_type: '',
  sq_sign_mode: '',
  sq_phone: '',
  sq_audit_state: '0',
  sq_remark: '',
  pxb_id: '',
  // 只读字段
  createBy: '',
  createByName: '',
  createDeptName: '',
  createOrgName: '',
  createTime: '',
  updateTime: '',
  dataStatus: '0',
  delFlag: '0'
});

// ========== 校验规则 ==========
const rules = {
  title: [{ required: true, message: '申请标题不能为空', trigger: 'blur' }],
  sq_user: [{ required: true, message: '申请人不能为空', trigger: 'change' }],
  sq_dept: [{ required: true, message: '申请部门不能为空', trigger: 'change' }],
  sq_phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
    { pattern: /^0\d{2,3}-?\d{7,8}$/, message: '座机格式不正确', trigger: 'blur' }
  ],
  pxb_id: [{ required: true, message: '请选择培训班', trigger: 'change' }]
};

// ========== 分组展开收起 ==========
const expandedGroups = reactive({
  base: true,
  train: true,
  audit: true,
  attachment: true
});
const toggleGroup = (key) => {
  expandedGroups[key] = !expandedGroups[key];
};

// ========== 下拉选项数据 ==========
const sqUserOptions = ref([]);
const deptOptions = ref([]);
const sqTypeOptions = ref([
  { label: '个人申请', value: '1' },
  { label: '部门申请', value: '2' },
  { label: '集体申请', value: '3' }
]);
const signModeOptions = ref([
  { label: '线上报名', value: '1' },
  { label: '线下报名', value: '2' },
  { label: '代为报名', value: '3' }
]);
const trainingModeOptions = ref([
  { label: '线上培训', value: '1' },
  { label: '线下培训', value: '2' },
  { label: '混合培训', value: '3' }
]);
const auditStateOptions = ref([
  { label: '待提交', value: '0' },
  { label: '审核中', value: '1' },
  { label: '已通过', value: '2' },
  { label: '已驳回', value: '3' }
]);

// ========== 培训班选择相关 ==========
const pxbDialogVisible = ref(false);
const pxbLoading = ref(false);
const pxbList = ref([]);
const selectedPxb = ref(null);
const pxbQueryParams = reactive({
  title: '',
  pxb_mode: ''
});

const openPxbDialog = () => {
  pxbDialogVisible.value = true;
  searchPxbList();
};
const searchPxbList = () => {
  pxbLoading.value = true;
  // 模拟培训班列表数据
  const mockData = [
    { id: 1, title: '2026年度安全管理专题培训班', pxb_mode: '2', pxb_start_date: '2026-03-01', pxb_end_date: '2026-03-15', pxb_duration: 40, pxb_location: '北京市朝阳区培训中心' },
    { id: 2, title: '数字化转型与创新管理研修班', pxb_mode: '1', pxb_start_date: '2026-04-10', pxb_end_date: '2026-04-20', pxb_duration: 60, pxb_location: '线上平台' },
    { id: 3, title: '中层管理干部领导力提升培训班', pxb_mode: '3', pxb_start_date: '2026-05-05', pxb_end_date: '2026-05-12', pxb_duration: 48, pxb_location: '上海国际会议中心' },
    { id: 4, title: '新能源技术应用与实践班', pxb_mode: '2', pxb_start_date: '2026-06-01', pxb_end_date: '2026-06-10', pxb_duration: 56, pxb_location: '深圳南山科技园' },
    { id: 5, title: '大数据与人工智能前沿技术培训班', pxb_mode: '1', pxb_start_date: '2026-07-15', pxb_end_date: '2026-07-30', pxb_duration: 72, pxb_location: '杭州云栖小镇' }
  ];
  setTimeout(() => {
    pxbList.value = mockData.filter(item => {
      const matchTitle = !pxbQueryParams.title || item.title.includes(pxbQueryParams.title);
      const matchMode = !pxbQueryParams.pxb_mode || item.pxb_mode === pxbQueryParams.pxb_mode;
      return matchTitle && matchMode;
    });
    pxbLoading.value = false;
  }, 300);
};
const resetPxbQuery = () => {
  pxbQueryParams.title = '';
  pxbQueryParams.pxb_mode = '';
  searchPxbList();
};
const handlePxbRowClick = (row) => {
  confirmPxbSelect(row);
};
const confirmPxbSelect = (row) => {
  selectedPxb.value = row;
  form.pxb_id = row.id;
  form.sq_start_date = row.pxb_start_date;
  form.sq_end_date = row.pxb_end_date;
  pxbDialogVisible.value = false;
};
const viewPxbDetail = () => {
  if (selectedPxb.value) {
    window.open(`/#/pxb-detail?id=${selectedPxb.value.id}`, '_blank');
  }
};
const handlePxbDialogClose = () => {
  pxbDialogVisible.value = false;
};

// ========== 附件相关 ==========
const handleDownloadAttachment = (file) => {
  ElMessage.success(`下载附件: ${file.name}`);
};
const handleDeleteAttachment = (file) => {
  ElMessage.success(`删除附件: ${file.name}`);
};

// ========== 用户/部门选择相关 ==========
const handleUserChange = (val) => {
  const user = sqUserOptions.value.find(item => item.userId === val);
  if (user) {
    form.createByName = user.nickName || user.userName;
    if (user.deptId) {
      form.sq_dept = user.deptId;
      loadDeptName(user.deptId);
    }
  }
};
const handleDeptChange = (val) => {
  loadDeptName(val);
};
const loadDeptName = (deptId) => {
  const dept = deptOptions.value.find(item => item.deptId === deptId);
  if (dept) {
    form.createDeptName = dept.deptName;
  }
};

// ========== 字典标签工具 ==========
const getDictLabel = (options, value) => {
  if (!value && value !== 0) return '-';
  const item = options.find(opt => String(opt.value) === String(value));
  return item ? item.label : (value || '-');
};

// ========== 审核驳回 ==========
const rejectDialogVisible = ref(false);
const rejectForm = reactive({ rejectRemark: '' });
const rejectLoading = ref(false);

// ========== 操作按钮 ==========
const saveLoading = ref(false);
const submitLoading = ref(false);

const handleSave = async () => {
  try {
    await formRef.value.validate();
    saveLoading.value = true;
    // 模拟保存接口
    await new Promise(resolve => setTimeout(resolve, 800));
    ElMessage.success('保存成功');
    if (formMode.value === 'create') {
      router.replace({ path: route.path, query: { id: Date.now(), mode: 'edit' } });
    }
  } catch (e) {
    // 校验失败
  } finally {
    saveLoading.value = false;
  }
};

const handleSubmit = async () => {
  try {
    await formRef.value.validate();
    await ElMessageBox.confirm('确认提交此申请？提交后将进入审核流程。', '提交确认', { type: 'warning' });
    submitLoading.value = true;
    await new Promise(resolve => setTimeout(resolve, 800));
    form.sq_audit_state = '1';
    ElMessage.success('提交成功，审核状态已更新为审核中');
    submitLoading.value = false;
  } catch (e) {
    submitLoading.value = false;
  }
};

const handleApprove = async () => {
  try {
    await ElMessageBox.confirm('确认审核通过此申请？', '审核确认', { type: 'warning' });
    await new Promise(resolve => setTimeout(resolve, 800));
    form.sq_audit_state = '2';
    ElMessage.success('审核通过');
  } catch (e) {}
};

const handleReject = () => {
  rejectForm.rejectRemark = '';
  rejectDialogVisible.value = true;
};

const confirmReject = async () => {
  try {
    rejectLoading.value = true;
    await new Promise(resolve => setTimeout(resolve, 800));
    form.sq_audit_state = '3';
    ElMessage.success('已驳回');
    rejectDialogVisible.value = false;
  } catch (e) {
  } finally {
    rejectLoading.value = false;
  }
};

const handleBack = () => {
  router.push('/pxbsq-list');
};

// ========== 加载详情 ==========
const loadDetail = async () => {
  if (!recordId.value) {
    initNewForm();
    return;
  }
  try {
    // 模拟加载详情接口
    await new Promise(resolve => setTimeout(resolve, 500));
    const mockDetail = {
      id: recordId.value,
      title: '2026年度安全管理专题培训班报名申请',
      summary: '为提升公司安全管理水平，拟组织安全管理人员参加本次安全管理专题培训班。',
      category_id: '2',
      attachment: '安全管理培训计划书.pdf,报名表.docx',
      sq_code: 'SQ2026030001',
      sq_user: 1001,
      sq_dept: 2001,
      sq_start_date: '2026-03-01',
      sq_end_date: '2026-03-15',
      sq_type: '1',
      sq_sign_mode: '1',
      sq_phone: '13812345678',
      sq_audit_state: '0',
      sq_remark: '优先安排生产一线安全管理人员参加。',
      pxb_id: 1,
      createBy: 'admin',
      createByName: '系统管理员',
      createDeptName: '人力资源部',
      createOrgName: '总公司',
      createTime: '2026-02-15 10:30:00',
      updateTime: '2026-02-15 10:30:00',
      dataStatus: '0',
      delFlag: '0'
    };
    Object.assign(form, mockDetail);
    if (mockDetail.pxb_id) {
      selectedPxb.value = {
        id: mockDetail.pxb_id,
        title: '2026年度安全管理专题培训班',
        pxb_mode: '2',
        pxb_start_date: '2026-03-01',
        pxb_end_date: '2026-03-15'
      };
    }
  } catch (e) {
    ElMessage.error('加载详情失败');
  }
};

const initNewForm = () => {
  // 新增时设置默认值
  form.sq_audit_state = '0';
  form.sq_code = 'SQ' + new Date().getFullYear() + String(Date.now()).slice(-8);
  form.dataStatus = '0';
  form.delFlag = '0';
  form.createTime = new Date().toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false }).replace(/\//g, '-');
  // 模拟当前登录用户
  form.sq_user = 1001;
  form.sq_dept = 2001;
  form.createByName = '张三';
  form.createDeptName = '研发部';
};

// ========== 加载下拉选项数据 ==========
const loadOptions = async () => {
  // 模拟用户列表
  sqUserOptions.value = [
    { userId: 1001, userName: 'admin', nickName: '张三' },
    { userId: 1002, userName: 'user2', nickName: '李四' },
    { userId: 1003, userName: 'user3', nickName: '王五' }
  ];
  // 模拟部门列表
  deptOptions.value = [
    { deptId: 2001, deptName: '研发部' },
    { deptId: 2002, deptName: '市场部' },
    { deptId: 2003, deptName: '人力资源部' },
    { deptId: 2004, deptName: '财务部' }
  ];
};

onMounted(() => {
  loadOptions();
  loadDetail();
});
</script>

<style scoped>
.pxbsq-detail-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
}

.header-left .el-icon-document {
  font-size: 22px;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
  color: #fff;
}

.header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.header-actions .el-button {
  border-radius: 20px;
  font-weight: 500;
}

.header-actions .el-button:not(.is-plain) {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.4);
  color: #fff;
}

.detail-form {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.form-group {
  margin-bottom: 16px;
  border: 1px solid #e8e8e8;
  border-radius: 6px;
  overflow: hidden;
}

.group-header {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: linear-gradient(90deg, #f0f2ff 0%, #e8edff 100%);
  cursor: pointer;
  user-select: none;
  border-bottom: 1px solid #e8e8e8;
  transition: background 0.2s;
}

.group-header:hover {
  background: linear-gradient(90deg, #e8edff 0%, #dce3ff 100%);
}

.group-arrow {
  font-size: 14px;
  color: #666;
  margin-right: 8px;
  transition: transform 0.2s;
}

.group-icon {
  font-size: 16px;
  color: #667eea;
  margin-right: 8px;
}

.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #333;
  flex: 1;
}

.group-body {
  padding: 20px;
  background: #fff;
}

.pxb-select-wrapper {
  display: flex;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 8px;
}

.pxb-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  font-size: 14px;
}

.pxb-name {
  font-weight: 500;
  color: #409EFF;
}

.pxb-meta {
  color: #666;
  font-size: 13px;
}

.pxb-query-bar {
  padding: 12px 0;
  border-bottom: 1px solid #eee;
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-input.is-readonly .el-input__inner),
:deep(.el-textarea.is-readonly .el-textarea__inner) {
  color: #606266;
  cursor: default;
}

:deep(.el-tag) {
  font-size: 13px;
}
</style>
