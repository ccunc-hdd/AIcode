<template>
  <title>课程申请详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="在线学习,课程申请,网络课程,网上学习管理">
  <meta name="description" content="课程申请详情页，集中处理课程申请的单条数据，支持保存、提交、审核通过、审核驳回、返回列表，并支持关联课程选择，实现在线学习课程申请业务全流程。">
  <div class="app-container">
    <!-- LC_DYNAMIC_START: form_lc_kcsq -->
    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
             :disabled="isReadonly"
             data-lc-type="form" data-lc-table="lc_kcsq" data-lc-desc="课程申请详情表单">

      <el-card class="section-card" shadow="never">
        <div class="section-header">
          <i class="fa fa-book"></i>
          <span>选择课程</span>
        </div>
        <el-row :gutter="24">
          <el-col :xs="24" :sm="12">
            <el-form-item label="课程名称" prop="title">
              <div class="input-with-link">
                <el-input v-model="form.title" placeholder="可手动填写课程名称" />
                <el-link v-if="form.course_id" type="primary" @click="goCourseDetail">查看课程</el-link>
              </div>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <!-- LC_DYNAMIC_START: relate_course_id -->
            <el-form-item label="选择课程" prop="course_id"
                          data-lc-type="relate" data-lc-table="lc_kc" data-lc-desc="选择课程关联">
              <div class="course-picker">
                <el-input v-model="form.course_id" class="hidden-input" />
                <el-input :model-value="selectedCourseName" readonly placeholder="请选择课程" />
                <el-button type="primary" plain @click="openCourseDialog">选择课程</el-button>
              </div>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
      </el-card>

      <el-card class="section-card" shadow="never">
        <div class="section-header">
          <i class="fa fa-info-circle"></i>
          <span>申请基本信息</span>
        </div>
        <el-row :gutter="24">
          <el-col :xs="24" :sm="12">
            <!-- LC_DYNAMIC_START: tree_lc_kcsq_category_id -->
            <el-form-item label="申请类型" prop="category_id"
                          data-lc-type="tree" data-lc-category-type="lc_kcsq_category_id" data-lc-desc="申请类型分类树">
              <el-tree-select v-model="form.category_id" :data="categoryTreeOptions"
                              :props="{ label: 'name', value: 'id', children: 'children' }"
                              check-strictly default-expand-all
                              placeholder="请选择申请类型" style="width:100%" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="申请课时" prop="sqks">
              <el-input-number v-model="form.sqks" :min="0" :max="500" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <!-- LC_DYNAMIC_START: options_xxfs -->
            <el-form-item label="学习方式" prop="xxfs" data-lc-type="options" data-lc-desc="学习方式选项">
              <el-radio-group v-model="form.xxfs">
                <el-radio v-for="opt in xxfsOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="期望开始日期" prop="qwksrq">
              <el-date-picker v-model="form.qwksrq" type="date" value-format="YYYY-MM-DD"
                              placeholder="选择开始日期" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="期望结束日期" prop="qwjsrq">
              <el-date-picker v-model="form.qwjsrq" type="date" value-format="YYYY-MM-DD"
                              placeholder="选择结束日期" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card class="section-card" shadow="never">
        <div class="section-header">
          <i class="fa fa-align-left"></i>
          <span>申请事由与备注</span>
        </div>
        <el-row :gutter="24">
          <el-col :span="24">
            <el-form-item label="申请原因" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="4" placeholder="请输入申请原因" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注说明" prop="bz">
              <el-input v-model="form.bz" type="textarea" :rows="4" placeholder="请输入备注说明" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card class="section-card" shadow="never">
        <div class="section-header">
          <i class="fa fa-address-book"></i>
          <span>联系与紧急程度</span>
        </div>
        <el-row :gutter="24">
          <el-col :xs="24" :sm="12">
            <el-form-item label="联系人" prop="lxr">
              <el-input v-model="form.lxr" placeholder="请输入联系人" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="联系电话" prop="lxdh">
              <el-input v-model="form.lxdh" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <!-- LC_DYNAMIC_START: options_jjcd -->
            <el-form-item label="紧急程度" prop="jjcd" data-lc-type="options" data-lc-desc="紧急程度选项">
              <el-radio-group v-model="form.jjcd">
                <el-radio v-for="opt in jjcdOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="是否加急" prop="sfjj">
              <el-switch v-model="form.sfjj" active-text="加急" inactive-text="普通" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card class="section-card" shadow="never">
        <div class="section-header">
          <i class="fa fa-paperclip"></i>
          <span>附件与审核信息</span>
        </div>
        <el-row :gutter="24">
          <el-col :span="24">
            <el-form-item label="附件上传" prop="attachment">
              <FileUpload v-model="form.attachment" :limit="3" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <!-- LC_DYNAMIC_START: options_shzt -->
            <el-form-item label="审核状态" prop="shzt" data-lc-type="options" data-lc-desc="审核状态选项">
              <el-radio-group v-model="form.shzt" disabled>
                <el-radio v-for="opt in shztOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
      </el-card>

      <div class="footer-actions">
        <el-button v-if="!isReadonly" type="primary" icon="Document" :loading="loading" @click="saveForm">保存</el-button>
        <el-button v-if="!isReadonly" type="success" icon="Promotion" :loading="loading" @click="submitForm">提交</el-button>
        <el-button v-if="!isReadonly" type="warning" icon="Check" :loading="loading" @click="approveForm">审核通过</el-button>
        <el-button v-if="!isReadonly" type="danger" icon="Close" :loading="loading" @click="rejectForm">审核驳回</el-button>
        <el-button icon="Back" @click="goBack">返回列表</el-button>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->

    <el-dialog v-model="courseDialogVisible" title="选择课程" width="900px" destroy-on-close
               @close="handleCourseDialogClose">
      <!-- LC_DYNAMIC_START: query_lc_kc -->
      <el-form :inline="true" :model="courseQuery" data-lc-type="query" data-lc-desc="课程查询过滤">
        <el-form-item label="课程名称" prop="title">
          <el-input v-model="courseQuery.title" placeholder="请输入课程名称" clearable @keyup.enter="searchCourse" />
        </el-form-item>
        <el-form-item label="课程编号" prop="course_no">
          <el-input v-model="courseQuery.course_no" placeholder="请输入课程编号" clearable @keyup.enter="searchCourse" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="searchCourse">搜索</el-button>
          <el-button icon="Refresh" @click="resetCourseQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <!-- LC_DYNAMIC_START: table_lc_kc -->
      <el-table :data="courseList" border stripe height="420"
                data-lc-type="table" data-lc-table="lc_kc" data-lc-desc="课程选择列表"
                @row-click="handleCourseSelect">
        <el-table-column prop="course_no" label="课程编号" width="140" />
        <el-table-column prop="title" label="课程名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="teacher" label="讲师" width="120" />
        <el-table-column prop="duration" label="课程时长" width="100" />
        <el-table-column prop="charge_type" label="收费方式" width="100" />
        <el-table-column prop="status" label="状态" width="90" />
      </el-table>
      <!-- LC_DYNAMIC_END -->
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
const formRef = ref(null);
const loading = ref(false);
const courseDialogVisible = ref(false);
const selectedCourseName = ref('');
const isReadonly = computed(() => route.query.mode === 'view');

const form = reactive({
  id: '',
  title: '',
  course_id: '',
  category_id: '',
  summary: '',
  qwksrq: '',
  qwjsrq: '',
  sqks: 0,
  xxfs: '0',
  jjcd: '1',
  sfjj: false,
  lxr: '',
  lxdh: '',
  shzt: '0',
  bz: '',
  attachment: ''
});

const rules = reactive({
  title: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  course_id: [{ required: true, message: '请选择课程', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择申请类型', trigger: 'change' }],
  summary: [{ required: true, message: '请输入申请原因', trigger: 'blur' }],
  xxfs: [{ required: true, message: '请选择学习方式', trigger: 'change' }],
  lxr: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  lxdh: [{ required: true, message: '请输入联系电话', trigger: 'blur' }]
});

const xxfsOptions = [
  { label: '线上学习', value: '0' },
  { label: '线下学习', value: '1' },
  { label: '混合学习', value: '2' }
];

const jjcdOptions = [
  { label: '普通', value: '0' },
  { label: '紧急', value: '1' },
  { label: '非常紧急', value: '2' }
];

const shztOptions = [
  { label: '待审核', value: '0' },
  { label: '已通过', value: '1' },
  { label: '已驳回', value: '2' }
];

const defaultCategoryTree = [
  { id: '1', name: '个人申请', children: [
    { id: '11', name: '技能提升' },
    { id: '12', name: '职业资格' }
  ]},
  { id: '2', name: '企业申请', children: [
    { id: '21', name: '企业内训' },
    { id: '22', name: '团体报名' }
  ]}
];
const categoryTreeOptions = ref([]);

const serverDetail = reactive({
  id: '1',
  title: 'Vue3 前端开发实战',
  course_id: '3',
  category_id: '11',
  summary: '希望通过系统学习Vue3组合式API、Element Plus以及工程化开发，提升项目实战能力，并能独立完成课程申请模块开发。',
  qwksrq: '2026-09-01',
  qwjsrq: '2026-09-30',
  sqks: 32,
  xxfs: '0',
  jjcd: '1',
  sfjj: true,
  lxr: '张三',
  lxdh: '13800001234',
  shzt: '0',
  bz: '请尽快安排审核，谢谢。',
  attachment: '/upload/2026/08/course_apply.docx'
});

const fullCourseList = [
  { id: '1', title: 'JavaScript 核心编程', course_no: 'KC2026001', teacher: '王老师', duration: 24, charge_type: '免费', status: '已发布' },
  { id: '2', title: 'CSS 高级布局实战', course_no: 'KC2026002', teacher: '李老师', duration: 18, charge_type: '免费', status: '已发布' },
  { id: '3', title: 'Vue3 前端开发实战', course_no: 'KC2026003', teacher: '赵老师', duration: 32, charge_type: '付费', status: '已发布' },
  { id: '4', title: 'React 18 入门到精通', course_no: 'KC2026004', teacher: '孙老师', duration: 40, charge_type: '付费', status: '已发布' },
  { id: '5', title: 'Node.js 服务端开发', course_no: 'KC2026005', teacher: '周老师', duration: 28, charge_type: '会员', status: '已下架' }
];
const courseList = ref([]);
const courseQuery = reactive({
  title: '',
  course_no: ''
});

const loadCategoryTree = async () => {
  try {
    const res = await fetch('/system/categoryTree/tree?categoryType=lc_kcsq_category_id');
    const data = await res.json();
    if (data && data.code === 200 && Array.isArray(data.data)) {
      categoryTreeOptions.value = data.data;
      return;
    }
    categoryTreeOptions.value = defaultCategoryTree;
  } catch (e) {
    categoryTreeOptions.value = defaultCategoryTree;
  }
};

const getDetail = () => {
  loading.value = true;
  setTimeout(() => {
    Object.assign(form, serverDetail);
    const matchedCourse = fullCourseList.find(item => String(item.id) === String(form.course_id));
    selectedCourseName.value = matchedCourse ? matchedCourse.title : '';
    loading.value = false;
  }, 300);
};

const openCourseDialog = () => {
  courseDialogVisible.value = true;
  loadCourseList();
};

const loadCourseList = () => {
  courseList.value = fullCourseList.filter(item => {
    const titleMatch = !courseQuery.title || item.title.includes(courseQuery.title);
    const noMatch = !courseQuery.course_no || item.course_no.includes(courseQuery.course_no);
    return titleMatch && noMatch;
  });
};

const searchCourse = () => {
  loadCourseList();
};

const resetCourseQuery = () => {
  courseQuery.title = '';
  courseQuery.course_no = '';
  loadCourseList();
};

const handleCourseSelect = (row) => {
  form.course_id = row.id;
  form.title = row.title;
  selectedCourseName.value = row.title;
  courseDialogVisible.value = false;
  ElMessage.success(`已选择课程：${row.title}`);
};

const handleCourseDialogClose = () => {
  getDetail();
};

const goCourseDetail = () => {
  ElMessage.info(`打开课程详情：${selectedCourseName.value || form.title}`);
};

const saveForm = async () => {
  await formRef.value.validate();
  loading.value = true;
  setTimeout(() => {
    Object.assign(serverDetail, form);
    loading.value = false;
    ElMessage.success('保存成功');
    getDetail();
  }, 400);
};

const submitForm = async () => {
  await formRef.value.validate();
  loading.value = true;
  setTimeout(() => {
    serverDetail.shzt = '0';
    form.shzt = '0';
    Object.assign(serverDetail, form);
    loading.value = false;
    ElMessage.success('提交成功');
    getDetail();
  }, 400);
};

const approveForm = async () => {
  await ElMessageBox.confirm('确认审核通过当前课程申请？', '审核确认', { type: 'warning' });
  loading.value = true;
  setTimeout(() => {
    serverDetail.shzt = '1';
    form.shzt = '1';
    loading.value = false;
    ElMessage.success('审核通过');
    getDetail();
  }, 400);
};

const rejectForm = async () => {
  await ElMessageBox.confirm('确认审核驳回当前课程申请？', '审核确认', { type: 'warning' });
  loading.value = true;
  setTimeout(() => {
    serverDetail.shzt = '2';
    form.shzt = '2';
    loading.value = false;
    ElMessage.success('审核驳回');
    getDetail();
  }, 400);
};

const goBack = () => {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push('/courseApplication/index');
  }
};

onMounted(() => {
  loadCategoryTree();
  getDetail();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

.section-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border: 1px solid #e8ecf1;
  background: #ffffff;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  margin-bottom: 12px;
  background: linear-gradient(90deg, #eef5ff 0%, #f8fbff 100%);
  border-radius: 6px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}

.section-header i {
  color: #409eff;
  font-size: 18px;
}

.course-picker {
  display: flex;
  gap: 8px;
  width: 100%;
}

.hidden-input {
  display: none;
}

.input-with-link {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.footer-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 8px;
  padding: 16px 0 32px;
}

.el-form-item {
  margin-bottom: 18px;
}

.el-input-number {
  width: 100%;
}

:deep(.el-dialog__body) {
  padding-top: 16px;
}
</style>