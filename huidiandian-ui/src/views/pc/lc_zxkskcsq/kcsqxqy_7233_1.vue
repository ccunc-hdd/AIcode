<template>
  <title>考场申请详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,考场申请,考试管理,考场分配,在线学习">
  <meta name="description" content="在线学习考试系统考场申请详情页，用于集中处理考场申请的基本信息、申请事由、关联考场、审核信息及附件等内容，支持保存、提交审核及取消操作。">

  <div class="app-container room-apply-detail">
    <!-- ==================== 基本信息分组 ==================== -->
    <div class="group-card">
      <div class="group-header" @click="toggleGroup('basic')">
        <div class="group-header-left">
          <i class="fa fa-info-circle group-icon"></i>
          <span class="group-title">基本信息</span>
        </div>
        <i :class="groups.basic ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="groups.basic" class="group-body">
        <!-- LC_DYNAMIC_START: form_lc_zxkskcsq_basic -->
        <el-form ref="basicFormRef" :model="form" :rules="basicRules"
                 data-lc-type="form" data-lc-table="lc_zxkskcsq" data-lc-desc="考场申请基本信息表单">
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="申请编号" prop="sqbh">
                <el-input v-model="form.sqbh" placeholder="请输入申请编号" :disabled="isView" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请名称" prop="title">
                <el-input v-model="form.title" placeholder="请输入申请名称" :disabled="isView" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="考试名称" prop="ksmc">
                <el-input v-model="form.ksmc" placeholder="请输入考试名称" :disabled="isView" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="考试类型" prop="category_id">
                <el-select v-model="form.category_id" placeholder="请选择考试类型" style="width:100%" :disabled="isView">
                  <el-option v-for="item in examTypeOptions" :key="item.id" :value="item.id" :label="item.name" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="申请人" prop="sqr">
                <el-select v-model="form.sqr" placeholder="请选择申请人" style="width:100%" :disabled="isView">
                  <el-option v-for="item in userOptions" :key="item.id" :value="item.id" :label="item.nick_name" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请部门" prop="sqbm">
                <el-tree-select v-model="form.sqbm" :data="deptTree"
                                :props="{ label: 'label', value: 'id', children: 'children' }"
                                placeholder="请选择申请部门" style="width:100%" :disabled="isView" check-strictly />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="联系电话" prop="lxdh">
                <el-input v-model="form.lxdh" placeholder="请输入联系电话" :disabled="isView" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- ==================== 申请事由分组 ==================== -->
    <div class="group-card">
      <div class="group-header" @click="toggleGroup('reason')">
        <div class="group-header-left">
          <i class="fa fa-file-text-o group-icon"></i>
          <span class="group-title">申请事由</span>
        </div>
        <i :class="groups.reason ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="groups.reason" class="group-body">
        <!-- LC_DYNAMIC_START: form_lc_zxkskcsq_summary -->
        <el-form ref="reasonFormRef" :model="form" :rules="reasonRules"
                 data-lc-type="form" data-lc-table="lc_zxkskcsq" data-lc-desc="考场申请申请事由表单">
          <el-form-item label="申请事由" prop="summary">
            <el-input v-model="form.summary" type="textarea" :rows="4"
                      placeholder="请输入申请事由" :disabled="isView" />
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- ==================== 关联考场分组 ==================== -->
    <div class="group-card">
      <div class="group-header" @click="toggleGroup('room')">
        <div class="group-header-left">
          <i class="fa fa-building-o group-icon"></i>
          <span class="group-title">关联考场</span>
        </div>
        <i :class="groups.room ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="groups.room" class="group-body">
        <!-- LC_DYNAMIC_START: relate_kcgl_id -->
        <el-form ref="roomFormRef" :model="form"
                 data-lc-type="relate" data-lc-table="lc_kcgl" data-lc-desc="关联考场选择">
          <el-form-item label="关联考场" prop="kcgl_id">
            <div class="relate-field-wrapper">
              <el-input v-model="selectedRoomName" placeholder="点击选择关联考场"
                        readonly :disabled="isView" @click="!isView && openRoomSelectDialog()" class="relate-input" />
              <el-button v-if="!isView" type="primary" plain @click="openRoomSelectDialog" class="relate-btn">
                <i class="el-icon-search"></i> 选择
              </el-button>
              <el-button v-if="form.kcgl_id" type="info" plain @click="openRoomDetailDialog" class="relate-btn">
                <i class="el-icon-view"></i> 查看详情
              </el-button>
            </div>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- ==================== 审核信息分组 ==================== -->
    <div class="group-card">
      <div class="group-header" @click="toggleGroup('audit')">
        <div class="group-header-left">
          <i class="fa fa-check-circle-o group-icon"></i>
          <span class="group-title">审核信息</span>
        </div>
        <i :class="groups.audit ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="groups.audit" class="group-body">
        <!-- LC_DYNAMIC_START: form_lc_zxkskcsq_audit -->
        <el-form ref="auditFormRef" :model="form"
                 data-lc-type="form" data-lc-table="lc_zxkskcsq" data-lc-desc="考场申请审核信息">
          <el-form-item label="审核状态" prop="shzt">
            <el-tag :type="auditTagType" size="large" class="audit-tag">
              {{ auditStatusText }}
            </el-tag>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- ==================== 附件分组 ==================== -->
    <div class="group-card">
      <div class="group-header" @click="toggleGroup('attachment')">
        <div class="group-header-left">
          <i class="fa fa-paperclip group-icon"></i>
          <span class="group-title">附件</span>
        </div>
        <i :class="groups.attachment ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="groups.attachment" class="group-body">
        <!-- LC_DYNAMIC_START: form_lc_zxkskcsq_attachment -->
        <el-form :model="form"
                 data-lc-type="form" data-lc-table="lc_zxkskcsq" data-lc-desc="考场申请附件">
          <el-form-item label="附件">
            <div class="attachment-wrapper">
              <el-upload
                v-if="!isView"
                ref="uploadRef"
                :file-list="attachmentList"
                :auto-upload="false"
                multiple
                :on-change="handleAttachmentChange"
                :on-remove="handleAttachmentRemove"
                :on-preview="handleAttachmentPreview"
                action="#"
                class="attachment-upload">
                <el-button type="primary" plain size="small">
                  <i class="el-icon-upload2"></i> 上传附件
                </el-button>
                <template #tip>
                  <div class="el-upload__tip">支持多个附件上传，点击文件名可下载</div>
                </template>
              </el-upload>
              <div v-else class="attachment-view-list">
                <div v-for="(file, index) in attachmentList" :key="index" class="attachment-view-item">
                  <i class="el-icon-document"></i>
                  <span class="file-name" @click="handleAttachmentPreview(file)">{{ file.name }}</span>
                </div>
                <el-empty v-if="attachmentList.length === 0" description="暂无附件" :image-size="60" />
              </div>
            </div>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- ==================== 操作按钮区域 ==================== -->
    <div class="footer-actions">
      <el-button type="primary" :loading="saveLoading" @click="handleSave" v-if="!isView">
        <i class="el-icon-check"></i> 保存
      </el-button>
      <el-button type="success" :loading="submitLoading" @click="handleSubmit" v-if="!isView">
        <i class="el-icon-s-promotion"></i> 提交
      </el-button>
      <el-button @click="handleCancel">
        <i class="el-icon-back"></i> 取消
      </el-button>
    </div>

    <!-- ==================== 关联考场选择弹窗 ==================== -->
    <el-dialog v-model="roomSelectDialogVisible" title="选择关联考场" width="900px"
               destroy-on-close @close="handleRoomSelectDialogClose">
      <div class="dialog-search-bar">
        <el-input v-model="roomSearchParams.kcbh" placeholder="考场编号" clearable style="width:180px;" />
        <el-input v-model="roomSearchParams.title" placeholder="考场名称" clearable style="width:180px;" />
        <el-button type="primary" @click="filterRoomList">
          <i class="el-icon-search"></i> 查询
        </el-button>
        <el-button @click="resetRoomSearch">
          <i class="el-icon-refresh"></i> 重置
        </el-button>
      </div>
      <!-- LC_DYNAMIC_START: table_lc_kcgl_select -->
      <el-table :data="filteredRoomList" border stripe v-loading="roomListLoading"
                data-lc-type="table" data-lc-table="lc_kcgl" data-lc-desc="关联考场选择列表"
                @row-dblclick="handleSelectRoom">
        <el-table-column prop="kcbh" label="考场编号" width="140" />
        <el-table-column prop="title" label="考场名称" min-width="180" />
        <el-table-column label="考试类型" width="120">
          <template #default="scope">
            {{ getExamTypeName(scope.row.category_id) }}
          </template>
        </el-table-column>
        <el-table-column prop="kssj" label="开始时间" width="170">
          <template #default="scope">{{ formatDate(scope.row.kssj) }}</template>
        </el-table-column>
        <el-table-column prop="jssj" label="结束时间" width="170">
          <template #default="scope">{{ formatDate(scope.row.jssj) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" link @click="handleSelectRoom(scope.row)">
              选择
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <div class="dialog-pagination">
        <el-pagination
          v-model:current-page="roomPage"
          :page-size="roomPageSize"
          :total="filteredRoomList.length"
          layout="total, prev, pager, next"
          small />
      </div>
    </el-dialog>

    <!-- ==================== 考场详情查看弹窗 ==================== -->
    <el-dialog v-model="roomDetailDialogVisible" title="考场详情" width="700px"
               destroy-on-close @close="handleRoomDetailDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_kcgl_detail -->
      <el-form :model="selectedRoomDetail" label-width="110px"
               data-lc-type="form" data-lc-table="lc_kcgl" data-lc-desc="关联考场详情">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="考场编号">
              <el-input :model-value="selectedRoomDetail.kcbh" readonly />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考场名称">
              <el-input :model-value="selectedRoomDetail.title" readonly />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="考试类型">
              <el-input :model-value="getExamTypeName(selectedRoomDetail.category_id)" readonly />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试时长">
              <el-input :model-value="selectedRoomDetail.kssc + ' 分钟'" readonly />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始时间">
              <el-input :model-value="formatDate(selectedRoomDetail.kssj)" readonly />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间">
              <el-input :model-value="formatDate(selectedRoomDetail.jssj)" readonly />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="及格分数">
              <el-input :model-value="selectedRoomDetail.jgfz" readonly />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总分">
              <el-input :model-value="selectedRoomDetail.zgfz" readonly />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注说明">
          <el-input :model-value="selectedRoomDetail.summary" type="textarea" :rows="3" readonly />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const route = useRoute();
const router = useRouter();

// ============ 页面模式 ============
const pageId = ref(route.query.id || '');
const pageMode = ref(route.query.mode || (pageId.value ? 'edit' : 'add'));
const isView = computed(() => pageMode.value === 'view');

// ============ 分组折叠状态 ============
const groups = reactive({
  basic: true,
  reason: true,
  room: true,
  audit: true,
  attachment: true
});

const toggleGroup = (key) => {
  groups[key] = !groups[key];
};

// ============ 数据字典选项 ============
const examTypeOptions = [
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' },
  { id: 3, name: '正式考试' },
  { id: 4, name: '模拟考试' },
  { id: 5, name: '补考' },
  { id: 6, name: '练习' }
];

const auditStatusOptions = [
  { id: 0, name: '待审核' },
  { id: 1, name: '已通过' },
  { id: 2, name: '已驳回' }
];

const getExamTypeName = (val) => {
  const item = examTypeOptions.find(o => o.id === val);
  return item ? item.name : '—';
};

// ============ 用户与部门模拟数据 ============
const userOptions = [
  { id: 1, user_name: 'zhangsan', nick_name: '张三', dept_id: 1 },
  { id: 2, user_name: 'lisi', nick_name: '李四', dept_id: 2 },
  { id: 3, user_name: 'wangwu', nick_name: '王五', dept_id: 1 },
  { id: 4, user_name: 'zhaoliu', nick_name: '赵六', dept_id: 3 }
];

const deptTree = [
  { id: 1, label: '技术部', children: [
    { id: 11, label: '研发一组' },
    { id: 12, label: '研发二组' }
  ]},
  { id: 2, label: '人事部' },
  { id: 3, label: '财务部' },
  { id: 4, label: '运营部' }
];

// ============ 表单数据 ============
const form = reactive({
  id: '',
  sqbh: '',
  title: '',
  ksmc: '',
  category_id: null,
  sqr: null,
  sqbm: null,
  lxdh: '',
  summary: '',
  kcgl_id: null,
  shzt: 0,
  attachment: ''
});

const selectedRoomName = ref('');

// ============ 表单校验规则 ============
const basicRules = {
  sqbh: [{ required: true, message: '请输入申请编号', trigger: 'blur' }],
  title: [{ required: true, message: '请输入申请名称', trigger: 'blur' }],
  ksmc: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  sqr: [{ required: true, message: '请选择申请人', trigger: 'change' }],
  sqbm: [{ required: true, message: '请选择申请部门', trigger: 'change' }],
  lxdh: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号格式', trigger: 'blur' }
  ]
};

const reasonRules = {
  summary: [{ required: true, message: '请输入申请事由', trigger: 'blur' }]
};

// ============ 附件列表 ============
const attachmentList = ref([]);
const uploadRef = ref(null);

const handleAttachmentChange = (uploadFile, uploadFiles) => {
  attachmentList.value = uploadFiles.map(f => ({
    name: f.name,
    url: f.url || URL.createObjectURL(f.raw),
    raw: f.raw
  }));
};

const handleAttachmentRemove = (uploadFile, uploadFiles) => {
  attachmentList.value = uploadFiles.map(f => ({
    name: f.name,
    url: f.url || (f.raw ? URL.createObjectURL(f.raw) : ''),
    raw: f.raw
  }));
};

const handleAttachmentPreview = (file) => {
  if (file.url) {
    window.open(file.url, '_blank');
  } else if (file.raw) {
    const url = URL.createObjectURL(file.raw);
    window.open(url, '_blank');
  } else {
    ElMessage.info(`模拟下载附件：${file.name}`);
  }
};

// ============ 关联考场数据 ============
const roomSelectDialogVisible = ref(false);
const roomDetailDialogVisible = ref(false);
const roomListLoading = ref(false);
const roomPage = ref(1);
const roomPageSize = ref(10);
const selectedRoomDetail = ref({});

const roomSearchParams = reactive({
  kcbh: '',
  title: ''
});

const examRoomMockList = [
  { id: 1, kcbh: 'KC2026001', title: '第一考场', category_id: 3, kssj: '2026-09-01 09:00:00', jssj: '2026-09-01 11:00:00', kssc: 120, jgfz: 60, zgfz: 100, summary: '位于主教学楼301室，配备50台电脑。' },
  { id: 2, kcbh: 'KC2026002', title: '第二考场', category_id: 3, kssj: '2026-09-02 09:00:00', jssj: '2026-09-02 11:00:00', kssc: 120, jgfz: 60, zgfz: 100, summary: '位于主教学楼302室，配备45台电脑。' },
  { id: 3, kcbh: 'KC2026003', title: '第三考场', category_id: 4, kssj: '2026-09-15 14:00:00', jssj: '2026-09-15 16:00:00', kssc: 120, jgfz: 60, zgfz: 100, summary: '位于实验楼201室，配备60台电脑。' },
  { id: 4, kcbh: 'KC2026004', title: '第四考场', category_id: 5, kssj: '2026-10-10 09:00:00', jssj: '2026-10-10 11:00:00', kssc: 120, jgfz: 60, zgfz: 100, summary: '位于实验楼202室，配备40台电脑。' },
  { id: 5, kcbh: 'KC2026005', title: '第五考场', category_id: 6, kssj: '2026-11-01 14:00:00', jssj: '2026-11-01 16:00:00', kssc: 90, jgfz: 60, zgfz: 100, summary: '位于图书馆报告厅，配备80台电脑。' }
];

const filteredRoomList = computed(() => {
  let list = examRoomMockList;
  if (roomSearchParams.kcbh) {
    list = list.filter(r => r.kcbh.includes(roomSearchParams.kcbh));
  }
  if (roomSearchParams.title) {
    list = list.filter(r => r.title.includes(roomSearchParams.title));
  }
  return list;
});

const openRoomSelectDialog = () => {
  roomSelectDialogVisible.value = true;
  loadRoomList();
};

const loadRoomList = async () => {
  roomListLoading.value = true;
  // 模拟异步加载
  await new Promise(resolve => setTimeout(resolve, 300));
  roomListLoading.value = false;
};

const filterRoomList = () => {
  roomPage.value = 1;
  loadRoomList();
};

const resetRoomSearch = () => {
  roomSearchParams.kcbh = '';
  roomSearchParams.title = '';
  roomPage.value = 1;
  loadRoomList();
};

const handleSelectRoom = (row) => {
  form.kcgl_id = row.id;
  selectedRoomName.value = row.title;
  selectedRoomDetail.value = { ...row };
  ElMessage.success(`已选择考场：${row.title}`);
  roomSelectDialogVisible.value = false;
};

const handleRoomSelectDialogClose = () => {
  loadRoomList();
};

const openRoomDetailDialog = () => {
  if (!form.kcgl_id) {
    ElMessage.warning('请先选择关联考场');
    return;
  }
  const room = examRoomMockList.find(r => r.id === form.kcgl_id);
  if (room) {
    selectedRoomDetail.value = { ...room };
    roomDetailDialogVisible.value = true;
  } else {
    ElMessage.warning('考场信息不存在');
  }
};

const handleRoomDetailDialogClose = () => {
  // 关闭考场详情弹窗后刷新关联考场数据
  loadRoomList();
};

// ============ 审核状态展示 ============
const auditStatusText = computed(() => {
  const item = auditStatusOptions.find(o => o.id === form.shzt);
  return item ? item.name : '待审核';
});

const auditTagType = computed(() => {
  if (form.shzt === 1) return 'success';
  if (form.shzt === 2) return 'danger';
  return 'warning';
});

// ============ 工具函数 ============
const formatDate = (dateStr) => {
  if (!dateStr) return '—';
  return dateStr.replace('T', ' ').slice(0, 16);
};

// ============ 数据加载 ============
const getDetail = async () => {
  // 模拟从后端加载数据
  if (pageId.value) {
    // 模拟已有数据
    const mockData = {
      id: pageId.value,
      sqbh: 'SQ20260827001',
      title: '2026年第三季度在线考试考场申请',
      ksmc: '系统架构师认证考试',
      category_id: 3,
      sqr: 1,
      sqbm: 11,
      lxdh: '13800138000',
      summary: '为了保障2026年第三季度系统架构师认证考试的顺利进行，特申请在线考试考场及相关资源，请予以审核批准。',
      kcgl_id: 1,
      shzt: 0,
      attachment: '[{"name":"考场申请表.pdf","url":""},{"name":"考试计划.docx","url":""}]'
    };
    Object.assign(form, mockData);
    selectedRoomName.value = '第一考场';
    selectedRoomDetail.value = { ...examRoomMockList[0] };
    // 解析附件
    try {
      const attArr = JSON.parse(mockData.attachment);
      attachmentList.value = attArr.map(a => ({ name: a.name, url: a.url }));
    } catch (e) {
      attachmentList.value = [];
    }
  } else {
    // 新增模式默认值
    form.sqbh = 'SQ' + new Date().toISOString().slice(0, 10).replace(/-/g, '') + String(Math.floor(Math.random() * 900) + 100);
    form.shzt = 0;
    attachmentList.value = [];
  }
};

// ============ 保存与提交 ============
const saveLoading = ref(false);
const submitLoading = ref(false);

const handleSave = async () => {
  // 校验表单
  const validBasic = await validateForm('basicFormRef');
  const validReason = await validateForm('reasonFormRef');
  if (!validBasic || !validReason) {
    ElMessage.warning('请完善必填字段');
    return;
  }
  // 序列化附件
  form.attachment = JSON.stringify(attachmentList.value.map(f => ({ name: f.name, url: f.url || '' })));
  
  saveLoading.value = true;
  // 模拟保存接口调用
  await new Promise(resolve => setTimeout(resolve, 600));
  saveLoading.value = false;
  ElMessage.success('保存成功');
  getDetail();
};

const handleSubmit = async () => {
  const validBasic = await validateForm('basicFormRef');
  const validReason = await validateForm('reasonFormRef');
  if (!validBasic || !validReason) {
    ElMessage.warning('请完善必填字段');
    return;
  }
  // 序列化附件
  form.attachment = JSON.stringify(attachmentList.value.map(f => ({ name: f.name, url: f.url || '' })));
  // 提交时设置审核状态为待审核
  form.shzt = 0;
  
  submitLoading.value = true;
  // 模拟提交接口调用
  await new Promise(resolve => setTimeout(resolve, 600));
  submitLoading.value = false;
  ElMessage.success('提交成功，审核状态已更新为待审核');
  getDetail();
};

const validateForm = (refName) => {
  const formRef = refName === 'basicFormRef' ? basicFormRef.value : reasonFormRef.value;
  if (!formRef) return Promise.resolve(true);
  return new Promise((resolve) => {
    formRef.validate((valid) => {
      resolve(valid);
    });
  });
};

const handleCancel = () => {
  // 跳转到父页面（考场申请管理页面）
  router.push('/exam/room-apply?noLayout=1');
};

// ============ 表单引用 ============
const basicFormRef = ref(null);
const reasonFormRef = ref(null);
const roomFormRef = ref(null);
const auditFormRef = ref(null);

// ============ 生命周期 ============
onMounted(() => {
  getDetail();
});
</script>

<style scoped>
.app-container.room-apply-detail {
  padding: 16px 20px;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

/* 分组卡片样式 */
.group-card {
  background: #fff;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.group-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 20px;
  cursor: pointer;
  user-select: none;
  background: linear-gradient(90deg, #e8f0fe 0%, #f0f5ff 50%, #f8faff 100%);
  border-bottom: 1px solid #e8eef5;
  transition: background 0.2s;
}

.group-header:hover {
  background: linear-gradient(90deg, #dde8f8 0%, #e8f0fe 50%, #f0f5ff 100%);
}

.group-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.group-icon {
  font-size: 18px;
  color: #3b7cd9;
}

.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  letter-spacing: 0.5px;
}

.toggle-icon {
  font-size: 14px;
  color: #909399;
  transition: transform 0.2s;
}

.group-body {
  padding: 20px 20px 8px;
}

/* 关联考场字段 */
.relate-field-wrapper {
  display: flex;
  gap: 8px;
  width: 100%;
  align-items: center;
}

.relate-input {
  flex: 1;
}

.relate-btn {
  flex-shrink: 0;
}

/* 审核状态标签 */
.audit-tag {
  font-size: 15px;
  padding: 6px 16px;
  border-radius: 4px;
}

/* 附件区域 */
.attachment-wrapper {
  width: 100%;
}

.attachment-upload {
  width: 100%;
}

.attachment-view-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.attachment-view-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  background: #f5f7fa;
  border-radius: 4px;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.2s;
}

.attachment-view-item:hover {
  background: #e8f0fe;
  border-color: #3b7cd9;
}

.file-name {
  font-size: 13px;
  color: #3b7cd9;
}

/* 操作按钮区域 */
.footer-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  padding: 20px 0;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  margin-bottom: 16px;
}

/* 弹窗样式 */
.dialog-search-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.dialog-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* 滚动条美化 */
.el-table {
  scrollbar-width: thin;
}

.el-table ::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.el-table ::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}
</style>


















































































































































































































































































































































































































































































































