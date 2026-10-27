<template>
  <div class="app-container">
    <title>培训班申请管理 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班申请,在线培训,报名申请,审核管理">
    <meta name="description" content="培训班申请管理页面，用于管理学员或部门对培训班的报名申请，支持在线提交、审核、退回、批量处理等操作。">

    <div class="page-layout">
      <!-- 左侧审核状态字典节点树 -->
      <div class="left-tree-panel">
        <!-- LC_DYNAMIC_START: tree_sq_audit_state -->
        <div class="tree-card-container" data-lc-type="tree" data-lc-category-type="lc_pxbsq_sq_audit_state" data-lc-desc="审核状态字典节点树">
          <div
            v-for="node in auditStateTreeNodes"
            :key="node.value"
            class="tree-card"
            :class="{ 'is-active': activeAuditState === node.value }"
            @click="handleTreeNodeClick(node)"
          >
            <span class="tree-card-label">{{ node.label }}</span>
            <span class="tree-card-count">{{ getAuditStateCount(node.value) }}</span>
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧内容区域 -->
      <div class="right-content-panel">
        <!-- 查询条件区域 + 操作按钮区域 -->
        <div class="query-and-actions">
          <!-- LC_DYNAMIC_START: query_lc_pxbsq -->
          <el-form :inline="true" :model="queryParams" class="query-form" data-lc-type="query" data-lc-desc="培训班申请查询过滤">
            <el-form-item prop="sq_code">
              <el-input v-model="queryParams.sq_code" placeholder="请输入申请编号" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="sq_user">
              <el-input v-model="queryParams.sq_user" placeholder="请输入申请人" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="sq_dept">
              <el-input v-model="queryParams.sq_dept" placeholder="请输入申请部门" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="sq_audit_state">
              <el-select v-model="queryParams.sq_audit_state" placeholder="请选择审核状态" clearable style="width: 180px;">
                <el-option label="全部" value="" />
                <el-option label="待审核" value="0" />
                <el-option label="审核中" value="1" />
                <el-option label="已通过" value="2" />
                <el-option label="已驳回" value="3" />
              </el-select>
            </el-form-item>
          </el-form>
          <!-- LC_DYNAMIC_END -->

          <!-- 操作按钮区域 -->
          <div class="action-buttons">
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
            <el-button icon="el-icon-more" @click="showAdvancedQuery = true">高级查询</el-button>
            <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
            <el-button type="warning" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleUpdate">修改</el-button>
            <el-button type="info" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
            <el-button icon="el-icon-upload2" @click="handleImport">导入</el-button>
            <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
          </div>
        </div>

        <!-- 数据分页列表区域 -->
        <!-- LC_DYNAMIC_START: table_lc_pxbsq -->
        <el-table
          :data="dataList"
          v-loading="loading"
          stripe
          border
          style="width: 100%"
          data-lc-type="table"
          data-lc-table="lc_pxbsq"
          data-lc-desc="培训班申请列表"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column label="申请编号" min-width="140">
            <template #default="scope">
              <el-link type="primary" @click="handleViewByRow(scope.row)">{{ scope.row.sq_code }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="申请标题" width="180" show-overflow-tooltip />
          <el-table-column prop="sq_user" label="申请人" width="100" align="center" />
          <el-table-column prop="sq_dept" label="申请部门" width="140" show-overflow-tooltip />
          <el-table-column prop="sq_type" label="申请类型" width="100" align="center">
            <template #default="scope">
              {{ getSqTypeLabel(scope.row.sq_type) }}
            </template>
          </el-table-column>
          <el-table-column prop="sq_audit_state" label="审核状态" width="100" align="center">
            <template #default="scope">
              <el-tag :type="getAuditStateTagType(scope.row.sq_audit_state)" size="small">
                {{ getAuditStateLabel(scope.row.sq_audit_state) }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页 -->
        <div class="pagination-container">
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
    </div>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      :close-on-click-modal="false"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="dialog-body">
        <!-- LC_DYNAMIC_START: form_lc_pxbsq -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="formRules"
          label-width="100px"
          class="detail-form"
          :disabled="dialogMode === 'view'"
          data-lc-type="form"
          data-lc-table="lc_pxbsq"
          data-lc-desc="培训班申请保存表单"
        >
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="申请编号" prop="sq_code">
                <el-input v-model="form.sq_code" placeholder="请输入申请编号" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="申请标题" prop="title">
                <el-input v-model="form.title" placeholder="请输入申请标题" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_pxb_id -->
              <el-form-item label="选择培训班" prop="pxb_id" data-lc-type="relate" data-lc-table="lc_pxb" data-lc-desc="选择培训班">
                <el-select v-model="form.pxb_id" placeholder="请选择培训班" style="width: 100%;">
                  <el-option v-for="pxb in trainingClassOptions" :key="pxb.id" :label="pxb.title" :value="pxb.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_sq_user -->
              <el-form-item label="申请人" prop="sq_user" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="申请人">
                <el-select v-model="form.sq_user" placeholder="请选择申请人" style="width: 100%;">
                  <el-option v-for="user in userOptions" :key="user.id" :label="user.nick_name" :value="user.nick_name" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <el-form-item label="申请部门" prop="sq_dept">
                <el-input v-model="form.sq_dept" placeholder="请输入申请部门" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="联系电话" prop="sq_phone">
                <el-input v-model="form.sq_phone" placeholder="请输入联系电话" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="培训方式" prop="category_id">
                <el-cascader
                  v-model="form.category_id"
                  :options="trainingModeOptions"
                  placeholder="请选择培训方式"
                  style="width: 100%;"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="申请类型" prop="sq_type">
                <el-select v-model="form.sq_type" placeholder="请选择申请类型" style="width: 100%;">
                  <el-option label="个人申请" value="0" />
                  <el-option label="部门申请" value="1" />
                  <el-option label="单位申请" value="2" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="报名方式" prop="sq_sign_mode">
                <el-select v-model="form.sq_sign_mode" placeholder="请选择报名方式" style="width: 100%;">
                  <el-option label="自主报名" value="0" />
                  <el-option label="部门推荐" value="1" />
                  <el-option label="单位分配" value="2" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="开始日期" prop="sq_start_date">
                <el-date-picker v-model="form.sq_start_date" type="date" placeholder="请选择开始日期" style="width: 100%;" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="结束日期" prop="sq_end_date">
                <el-date-picker v-model="form.sq_end_date" type="date" placeholder="请选择结束日期" style="width: 100%;" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="审核状态" prop="sq_audit_state">
                <el-radio-group v-model="form.sq_audit_state">
                  <el-radio label="0">待审核</el-radio>
                  <el-radio label="1">审核中</el-radio>
                  <el-radio label="2">已通过</el-radio>
                  <el-radio label="3">已驳回</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="申请理由" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入申请理由" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="备注" prop="sq_remark">
                <el-input v-model="form.sq_remark" type="textarea" :rows="2" placeholder="请输入备注" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="申请附件" prop="attachment">
                <el-upload
                  v-model:file-list="form.attachment"
                  action="#"
                  :auto-upload="false"
                  :disabled="dialogMode === 'view'"
                  multiple
                >
                  <el-button size="small" type="primary" icon="el-icon-upload">上传附件</el-button>
                  <template #tip>
                    <div class="el-upload__tip">支持上传多份附件</div>
                  </template>
                </el-upload>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="handleDialogClose">返回</el-button>
          <el-button v-if="dialogMode !== 'view'" type="primary" @click="handleSave">保存</el-button>
          <el-button v-if="dialogMode !== 'view'" type="success" @click="handleSubmit">提交</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="showAdvancedQuery"
      title="高级查询"
      direction="rtl"
      size="500px"
      :close-on-click-modal="true"
      @close="handleDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_pxbsq -->
      <el-form :model="advancedParams" label-width="110px" data-lc-type="query" data-lc-desc="培训班申请高级查询">
        <el-form-item label="申请编号" prop="sq_code">
          <el-input v-model="advancedParams.sq_code" placeholder="请输入申请编号" clearable />
        </el-form-item>
        <el-form-item label="申请人" prop="sq_user">
          <el-input v-model="advancedParams.sq_user" placeholder="请输入申请人" clearable />
        </el-form-item>
        <el-form-item label="申请部门" prop="sq_dept">
          <el-input v-model="advancedParams.sq_dept" placeholder="请输入申请部门" clearable />
        </el-form-item>
        <el-form-item label="审核状态" prop="sq_audit_state">
          <el-select v-model="advancedParams.sq_audit_state" placeholder="请选择审核状态" clearable style="width: 100%;">
            <el-option label="全部" value="" />
            <el-option label="待审核" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="培训方式" prop="category_id">
          <el-cascader v-model="advancedParams.category_id" :options="trainingModeOptions" placeholder="请选择培训方式" clearable style="width: 100%;" />
        </el-form-item>
        <el-form-item label="申请类型" prop="sq_type">
          <el-select v-model="advancedParams.sq_type" placeholder="请选择申请类型" clearable style="width: 100%;">
            <el-option label="个人申请" value="0" />
            <el-option label="部门申请" value="1" />
            <el-option label="单位申请" value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="报名方式" prop="sq_sign_mode">
          <el-select v-model="advancedParams.sq_sign_mode" placeholder="请选择报名方式" clearable style="width: 100%;">
            <el-option label="自主报名" value="0" />
            <el-option label="部门推荐" value="1" />
            <el-option label="单位分配" value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系电话" prop="sq_phone">
          <el-input v-model="advancedParams.sq_phone" placeholder="请输入联系电话" clearable />
        </el-form-item>
        <el-form-item label="开始日期" prop="sq_start_date">
          <el-date-picker v-model="advancedParams.sq_start_date" type="date" placeholder="请选择开始日期" style="width: 100%;" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="结束日期" prop="sq_end_date">
          <el-date-picker v-model="advancedParams.sq_end_date" type="date" placeholder="请选择结束日期" style="width: 100%;" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="选择培训班" prop="pxb_id">
          <el-select v-model="advancedParams.pxb_id" placeholder="请选择培训班" clearable style="width: 100%;">
            <el-option v-for="pxb in trainingClassOptions" :key="pxb.id" :label="pxb.title" :value="pxb.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="resetAdvancedQuery">重置</el-button>
          <el-button type="primary" @click="applyAdvancedQuery">应用查询</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入培训班申请"
      width="500px"
      :close-on-click-modal="false"
      @close="handleImportDialogClose"
    >
      <div class="import-body">
        <el-button type="primary" icon="el-icon-download" @click="handleDownloadTemplate">下载模板</el-button>
        <el-divider />
        <el-upload
          ref="uploadRef"
          action="#"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          style="margin-top: 16px;"
        >
          <el-button type="success" icon="el-icon-upload2">选择文件</el-button>
          <template #tip>
            <div class="el-upload__tip">支持 .xlsx / .xls 格式文件，单次上传一个文件</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="importDialogVisible = false">取消</el-button>
          <el-button type="primary" :disabled="!importFile" @click="handleImportSubmit">确认导入</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';

// ==================== 响应式数据 ====================
const loading = ref(false);
const dataList = ref([]);
const total = ref(0);
const selectedRows = ref([]);
const dialogVisible = ref(false);
const dialogMode = ref('add'); // add | update | view
const dialogTitle = ref('添加培训班申请');
const showAdvancedQuery = ref(false);
const importDialogVisible = ref(false);
const importFile = ref(null);
const uploadRef = ref(null);
const formRef = ref(null);

// 左侧树选中状态：'' 表示全部
const activeAuditState = ref('');

// 审核状态树节点
const auditStateTreeNodes = [
  { label: '全部审核状态', value: '' },
  { label: '待审核', value: '0' },
  { label: '审核中', value: '1' },
  { label: '已通过', value: '2' },
  { label: '已驳回', value: '3' }
];

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  sq_code: '',
  sq_user: '',
  sq_dept: '',
  sq_audit_state: ''
});

// 高级查询参数
const advancedParams = reactive({
  sq_code: '',
  sq_user: '',
  sq_dept: '',
  sq_audit_state: '',
  category_id: [],
  sq_type: '',
  sq_sign_mode: '',
  sq_phone: '',
  sq_start_date: '',
  sq_end_date: '',
  pxb_id: ''
});

// 表单数据
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: [],
  attachment: [],
  sq_code: '',
  sq_user: '',
  sq_dept: '',
  sq_start_date: '',
  sq_end_date: '',
  sq_type: '0',
  sq_sign_mode: '0',
  sq_phone: '',
  sq_audit_state: '0',
  sq_remark: '',
  pxb_id: ''
});

// 表单校验规则
const formRules = {
  title: [{ required: true, message: '请输入申请标题', trigger: 'blur' }],
  sq_code: [{ required: true, message: '请输入申请编号', trigger: 'blur' }],
  sq_user: [{ required: true, message: '请选择申请人', trigger: 'change' }],
  sq_dept: [{ required: true, message: '请输入申请部门', trigger: 'blur' }],
  pxb_id: [{ required: true, message: '请选择培训班', trigger: 'change' }]
};

// 培训方式级联选项
const trainingModeOptions = [
  {
    value: 'online',
    label: '线上培训',
    children: [
      { value: 'live', label: '直播授课' },
      { value: 'recorded', label: '录播课程' },
      { value: 'mixed', label: '混合教学' }
    ]
  },
  {
    value: 'offline',
    label: '线下培训',
    children: [
      { value: 'classroom', label: '教室授课' },
      { value: 'workshop', label: '工作坊' },
      { value: 'seminar', label: '研讨会' }
    ]
  },
  {
    value: 'blended',
    label: '混合培训',
    children: [
      { value: 'blend_1', label: '线上线下结合' },
      { value: 'blend_2', label: '实践与理论结合' }
    ]
  }
];

// 培训班选项
const trainingClassOptions = [
  { id: 1, title: '2026年新员工入职培训班' },
  { id: 2, title: '中层管理能力提升培训班' },
  { id: 3, title: '专业技能进阶培训班' },
  { id: 4, title: '安全生产知识培训班' },
  { id: 5, title: '数字化办公技能培训班' }
];

// 用户选项
const userOptions = [
  { id: 1, nick_name: '张伟' },
  { id: 2, nick_name: '李娜' },
  { id: 3, nick_name: '王芳' },
  { id: 4, nick_name: '刘强' },
  { id: 5, nick_name: '陈静' },
  { id: 6, nick_name: '杨洋' },
  { id: 7, nick_name: '赵敏' }
];

// ==================== 模拟数据 ====================
const mockData = [
  { id: 1, title: '新员工入职培训申请', summary: '申请参加新员工入职培训班，提升岗位技能和公司文化认知。', category_id: ['offline', 'classroom'], sq_code: 'SQ20260801001', sq_user: '张伟', sq_dept: '技术部', sq_start_date: '2026-08-15', sq_end_date: '2026-08-20', sq_type: '0', sq_sign_mode: '0', sq_phone: '13800138001', sq_audit_state: '0', sq_remark: '期望尽快安排', pxb_id: 1 },
  { id: 2, title: '管理能力提升培训申请', summary: '申请参加中层管理能力提升班，学习团队管理和沟通技巧。', category_id: ['offline', 'workshop'], sq_code: 'SQ20260801002', sq_user: '李娜', sq_dept: '人事部', sq_start_date: '2026-08-22', sq_end_date: '2026-08-25', sq_type: '1', sq_sign_mode: '1', sq_phone: '13800138002', sq_audit_state: '1', sq_remark: '', pxb_id: 2 },
  { id: 3, title: '专业技能进阶学习申请', summary: '希望参加专业技能进阶培训，掌握最新技术趋势。', category_id: ['online', 'live'], sq_code: 'SQ20260801003', sq_user: '王芳', sq_dept: '研发部', sq_start_date: '2026-09-01', sq_end_date: '2026-09-05', sq_type: '0', sq_sign_mode: '0', sq_phone: '13800138003', sq_audit_state: '2', sq_remark: '已通过审核', pxb_id: 3 },
  { id: 4, title: '安全生产知识培训申请', summary: '申请参加安全生产知识培训，提高安全意识。', category_id: ['offline', 'seminar'], sq_code: 'SQ20260801004', sq_user: '刘强', sq_dept: '生产部', sq_start_date: '2026-09-10', sq_end_date: '2026-09-12', sq_type: '2', sq_sign_mode: '2', sq_phone: '13800138004', sq_audit_state: '3', sq_remark: '材料不完整，需补充', pxb_id: 4 },
  { id: 5, title: '数字化办公技能培训申请', summary: '申请参加数字化办公技能培训班，提升办公效率。', category_id: ['online', 'recorded'], sq_code: 'SQ20260801005', sq_user: '陈静', sq_dept: '行政部', sq_start_date: '2026-09-15', sq_end_date: '2026-09-18', sq_type: '0', sq_sign_mode: '0', sq_phone: '13800138005', sq_audit_state: '0', sq_remark: '', pxb_id: 5 },
  { id: 6, title: '团队协作能力提升申请', summary: '申请参加团队协作培训，提升跨部门协作效率。', category_id: ['blended', 'blend_1'], sq_code: 'SQ20260801006', sq_user: '杨洋', sq_dept: '市场部', sq_start_date: '2026-09-20', sq_end_date: '2026-09-23', sq_type: '1', sq_sign_mode: '1', sq_phone: '13800138006', sq_audit_state: '1', sq_remark: '部门推荐', pxb_id: 2 },
  { id: 7, title: '项目管理实战培训申请', summary: '希望参加项目管理实战培训，学习项目规划与执行。', category_id: ['offline', 'classroom'], sq_code: 'SQ20260801007', sq_user: '赵敏', sq_dept: '项目部', sq_start_date: '2026-10-08', sq_end_date: '2026-10-12', sq_type: '0', sq_sign_mode: '0', sq_phone: '13800138007', sq_audit_state: '0', sq_remark: '希望增加实践环节', pxb_id: 3 },
  { id: 8, title: '领导力发展培训申请', summary: '申请参加领导力发展培训，提升管理视野。', category_id: ['offline', 'workshop'], sq_code: 'SQ20260801008', sq_user: '张伟', sq_dept: '技术部', sq_start_date: '2026-10-15', sq_end_date: '2026-10-18', sq_type: '1', sq_sign_mode: '1', sq_phone: '13800138001', sq_audit_state: '2', sq_remark: '已通过', pxb_id: 2 },
  { id: 9, title: '数据安全培训申请', summary: '申请参加数据安全培训，了解数据保护法规。', category_id: ['online', 'mixed'], sq_code: 'SQ20260801009', sq_user: '李娜', sq_dept: '人事部', sq_start_date: '2026-10-20', sq_end_date: '2026-10-22', sq_type: '2', sq_sign_mode: '2', sq_phone: '13800138002', sq_audit_state: '3', sq_remark: '培训时间冲突', pxb_id: 4 },
  { id: 10, title: '客户服务技巧培训申请', summary: '申请参加客户服务技巧培训，提升服务质量。', category_id: ['blended', 'blend_2'], sq_code: 'SQ20260801010', sq_user: '王芳', sq_dept: '客服部', sq_start_date: '2026-11-01', sq_end_date: '2026-11-03', sq_type: '0', sq_sign_mode: '0', sq_phone: '13800138003', sq_audit_state: '0', sq_remark: '', pxb_id: 5 },
  { id: 11, title: '创新思维培训申请', summary: '申请参加创新思维培训，激发创新意识。', category_id: ['offline', 'seminar'], sq_code: 'SQ20260801011', sq_user: '刘强', sq_dept: '生产部', sq_start_date: '2026-11-08', sq_end_date: '2026-11-10', sq_type: '1', sq_sign_mode: '1', sq_phone: '13800138004', sq_audit_state: '1', sq_remark: '', pxb_id: 3 },
  { id: 12, title: '职业规划培训申请', summary: '申请参加职业规划培训，明确职业发展方向。', category_id: ['online', 'live'], sq_code: 'SQ20260801012', sq_user: '陈静', sq_dept: '行政部', sq_start_date: '2026-11-15', sq_end_date: '2026-11-17', sq_type: '0', sq_sign_mode: '0', sq_phone: '13800138005', sq_audit_state: '2', sq_remark: '已完成', pxb_id: 1 }
];

// ==================== 方法 ====================
// 获取列表数据
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filteredData = [...mockData];
    // 按查询条件筛选
    if (queryParams.sq_code) {
      filteredData = filteredData.filter(item => item.sq_code.includes(queryParams.sq_code));
    }
    if (queryParams.sq_user) {
      filteredData = filteredData.filter(item => item.sq_user.includes(queryParams.sq_user));
    }
    if (queryParams.sq_dept) {
      filteredData = filteredData.filter(item => item.sq_dept.includes(queryParams.sq_dept));
    }
    if (queryParams.sq_audit_state !== '' && queryParams.sq_audit_state !== null && queryParams.sq_audit_state !== undefined) {
      filteredData = filteredData.filter(item => item.sq_audit_state === queryParams.sq_audit_state);
    }
    total.value = filteredData.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filteredData.slice(start, end);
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
  queryParams.sq_code = '';
  queryParams.sq_user = '';
  queryParams.sq_dept = '';
  queryParams.sq_audit_state = '';
  activeAuditState.value = '';
  queryParams.pageNum = 1;
  getList();
};

// 重置高级查询
const resetAdvancedQuery = () => {
  advancedParams.sq_code = '';
  advancedParams.sq_user = '';
  advancedParams.sq_dept = '';
  advancedParams.sq_audit_state = '';
  advancedParams.category_id = [];
  advancedParams.sq_type = '';
  advancedParams.sq_sign_mode = '';
  advancedParams.sq_phone = '';
  advancedParams.sq_start_date = '';
  advancedParams.sq_end_date = '';
  advancedParams.pxb_id = '';
};

// 应用高级查询
const applyAdvancedQuery = () => {
  // 将高级查询参数合并到查询参数
  queryParams.sq_code = advancedParams.sq_code || '';
  queryParams.sq_user = advancedParams.sq_user || '';
  queryParams.sq_dept = advancedParams.sq_dept || '';
  queryParams.sq_audit_state = advancedParams.sq_audit_state || '';
  queryParams.pageNum = 1;
  showAdvancedQuery.value = false;
  getList();
  ElMessage.success('高级查询已应用');
};

// 左侧树节点点击
const handleTreeNodeClick = (node) => {
  activeAuditState.value = node.value;
  queryParams.sq_audit_state = node.value;
  queryParams.pageNum = 1;
  getList();
};

// 获取审核状态对应数量
const getAuditStateCount = (stateValue) => {
  if (stateValue === '') {
    return mockData.length;
  }
  return mockData.filter(item => item.sq_audit_state === stateValue).length;
};

// 获取审核状态标签
const getAuditStateLabel = (value) => {
  const map = { '0': '待审核', '1': '审核中', '2': '已通过', '3': '已驳回' };
  return map[value] || value;
};

// 获取审核状态标签类型
const getAuditStateTagType = (value) => {
  const map = { '0': 'warning', '1': 'primary', '2': 'success', '3': 'danger' };
  return map[value] || 'info';
};

// 获取申请类型标签
const getSqTypeLabel = (value) => {
  const map = { '0': '个人申请', '1': '部门申请', '2': '单位申请' };
  return map[value] || value;
};

// 列表选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 添加
const handleAdd = () => {
  dialogMode.value = 'add';
  dialogTitle.value = '添加培训班申请';
  resetForm();
  dialogVisible.value = true;
};

// 修改
const handleUpdate = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  const row = selectedRows.value[0];
  dialogMode.value = 'update';
  dialogTitle.value = '修改培训班申请';
  fillFormFromRow(row);
  dialogVisible.value = true;
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  const row = selectedRows.value[0];
  dialogMode.value = 'view';
  dialogTitle.value = '查看培训班申请';
  fillFormFromRow(row);
  dialogVisible.value = true;
};

// 通过列表行查看
const handleViewByRow = (row) => {
  dialogMode.value = 'view';
  dialogTitle.value = '查看培训班申请';
  fillFormFromRow(row);
  dialogVisible.value = true;
};

// 从行数据填充表单
const fillFormFromRow = (row) => {
  form.id = row.id;
  form.title = row.title || '';
  form.summary = row.summary || '';
  form.category_id = row.category_id || [];
  form.attachment = row.attachment || [];
  form.sq_code = row.sq_code || '';
  form.sq_user = row.sq_user || '';
  form.sq_dept = row.sq_dept || '';
  form.sq_start_date = row.sq_start_date || '';
  form.sq_end_date = row.sq_end_date || '';
  form.sq_type = row.sq_type || '0';
  form.sq_sign_mode = row.sq_sign_mode || '0';
  form.sq_phone = row.sq_phone || '';
  form.sq_audit_state = row.sq_audit_state || '0';
  form.sq_remark = row.sq_remark || '';
  form.pxb_id = row.pxb_id || '';
};

// 重置表单
const resetForm = () => {
  form.id = null;
  form.title = '';
  form.summary = '';
  form.category_id = [];
  form.attachment = [];
  form.sq_code = '';
  form.sq_user = '';
  form.sq_dept = '';
  form.sq_start_date = '';
  form.sq_end_date = '';
  form.sq_type = '0';
  form.sq_sign_mode = '0';
  form.sq_phone = '';
  form.sq_audit_state = '0';
  form.sq_remark = '';
  form.pxb_id = '';
};

// 保存
const handleSave = async () => {
  if (!formRef.value) return;
  await formRef.value.validate((valid) => {
    if (!valid) {
      ElMessage.warning('请完善必填字段');
      return;
    }
    ElMessage.success(dialogMode.value === 'add' ? '新增成功' : '修改成功');
    dialogVisible.value = false;
    getList();
  });
};

// 提交
const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate((valid) => {
    if (!valid) {
      ElMessage.warning('请完善必填字段');
      return;
    }
    ElMessage.success('提交成功');
    dialogVisible.value = false;
    getList();
  });
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  dialogVisible.value = false;
  getList();
};

// 抽屉关闭
const handleDrawerClose = () => {
  // 抽屉关闭不刷新主列表，仅做状态清理
};

// 导入
const handleImport = () => {
  importFile.value = null;
  importDialogVisible.value = true;
};

// 导入弹窗关闭
const handleImportDialogClose = () => {
  importDialogVisible.value = false;
  importFile.value = null;
  getList();
};

// 文件选择
const handleFileChange = (file) => {
  importFile.value = file;
};

// 下载模板
const handleDownloadTemplate = () => {
  window.open('/lowCode/data/lc_pxbsq/importTemplate', '_blank');
  ElMessage.info('正在下载导入模板...');
};

// 导入提交
const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择导入文件');
    return;
  }
  ElMessage.success('导入成功');
  importDialogVisible.value = false;
  importFile.value = null;
  getList();
};

// 导出
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.sq_code) params.append('sq_code', queryParams.sq_code);
  if (queryParams.sq_user) params.append('sq_user', queryParams.sq_user);
  if (queryParams.sq_dept) params.append('sq_dept', queryParams.sq_dept);
  if (queryParams.sq_audit_state) params.append('sq_audit_state', queryParams.sq_audit_state);
  const url = `/lowCode/data/lc_pxbsq/export?${params.toString()}`;
  window.open(url, '_blank');
  ElMessage.success('导出任务已提交');
};

// 初始化
onMounted(() => {
  getList();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: 100%;
}

.page-layout {
  display: flex;
  gap: 16px;
  height: calc(100vh - 120px);
}

/* 左侧树面板 */
.left-tree-panel {
  width: 220px;
  flex-shrink: 0;
  overflow-y: auto;
}

.tree-card-container {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.tree-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: all 0.3s ease;
  margin: 2px 4px;
}

.tree-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
}

.tree-card.is-active {
  border-color: #409eff;
  background: linear-gradient(135deg, #e8f4ff 0%, #d0e8ff 100%);
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.3);
}

.tree-card-label {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.tree-card.is-active .tree-card-label {
  color: #409eff;
}

.tree-card-count {
  font-size: 13px;
  color: #909399;
  background: #f0f2f5;
  padding: 2px 10px;
  border-radius: 12px;
  min-width: 28px;
  text-align: center;
}

.tree-card.is-active .tree-card-count {
  background: #409eff;
  color: #fff;
}

/* 右侧内容面板 */
.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

.query-and-actions {
  background: #fff;
  border-radius: 8px;
  padding: 16px 20px 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.query-form {
  margin-bottom: 8px;
}

.query-form .el-form-item {
  margin-right: 12px;
  margin-bottom: 8px;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 4px;
  border-top: 1px solid #ebeef5;
}

.action-buttons .el-button {
  margin-left: 0;
}

/* 列表区域 */
.pagination-container {
  display: flex;
  justify-content: flex-end;
  padding: 12px 0;
  background: #fff;
  border-radius: 8px;
  padding: 12px 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

/* 弹窗样式 */
.dialog-body {
  max-height: calc(90vh - 200px);
  overflow-y: auto;
  scrollbar-width: thin;
  padding: 8px 4px;
}

.detail-form {
  padding: 8px 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 抽屉样式 */
.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 导入弹窗 */
.import-body {
  padding: 8px 0;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .left-tree-panel {
    width: 180px;
  }
}

@media (max-width: 768px) {
  .page-layout {
    flex-direction: column;
    height: auto;
  }
  .left-tree-panel {
    width: 100%;
  }
  .tree-card-container {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .tree-card {
    flex: 1;
    min-width: 140px;
  }
}
</style>


















































































































































































































































































































































































































































































































