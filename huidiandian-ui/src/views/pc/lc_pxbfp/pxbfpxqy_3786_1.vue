<template>
  <title>培训班分配详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="在线学习考试系统,网上培训班,培训班分配">
  <meta name="description" content="在线学习考试系统培训班分配详情页，用于维护培训班分配数据，包括用户、培训班、完成状态、分配方式、培训时间、课程进度、摘要与附件等信息。">

  <div class="app-container">
    <!-- LC_DYNAMIC_START: form_lc_pxbfp -->
    <el-form ref="formRef" :model="form" :rules="rules" :disabled="isView"
             data-lc-type="form" data-lc-table="lc_pxbfp" data-lc-desc="培训班分配保存表单">
      <el-collapse v-model="activeNames" class="group-collapse">
        <!-- 分配基本信息分组 -->
        <el-collapse-item name="basic" class="group-item">
          <template #title>
            <div class="group-title">
              <i class="fa fa-user" style="margin-right: 8px;"></i>
              <span>分配基本信息</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_user_lc_pxbfp -->
              <el-form-item label="用户" prop="title" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="分配用户">
                <div class="select-with-btn">
                  <el-input :model-value="selectedUserName || (form.title ? '用户ID：' + form.title : '')" readonly placeholder="请选择用户" />
                  <el-button type="primary" @click="openUserDialog" :disabled="isView">选择</el-button>
                </div>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_train_lc_pxbfp -->
              <el-form-item label="培训班" prop="train_id" data-lc-type="relate" data-lc-table="lc_pxb" data-lc-desc="分配培训班">
                <div class="select-with-btn">
                  <el-input :model-value="selectedTrainName || (form.train_id ? '培训班ID：' + form.train_id : '')" readonly placeholder="请选择培训班" />
                  <el-button type="primary" @click="openTrainDialog" :disabled="isView">选择</el-button>
                  <el-button type="text" @click="goTrainDetail" :disabled="!form.train_id" style="margin-left: 4px;">查看</el-button>
                </div>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: options_status_lc_pxbfp -->
              <el-form-item label="完成状态" prop="category_id" data-lc-type="options" data-lc-desc="完成状态">
                <el-select v-model="form.category_id" placeholder="请选择完成状态" clearable style="width: 100%;">
                  <el-option v-for="item in finishStatusOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: options_assign_type_lc_pxbfp -->
              <el-form-item label="分配方式" prop="assign_type" data-lc-type="options" data-lc-desc="分配方式">
                <el-select v-model="form.assign_type" placeholder="请选择分配方式" clearable style="width: 100%;">
                  <el-option v-for="item in assignTypeOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="24" v-if="selectedTrainInfo && Object.keys(selectedTrainInfo).length">
              <!-- LC_DYNAMIC_START: relate_train_info_lc_pxb -->
              <div class="train-info-box" data-lc-type="relate" data-lc-table="lc_pxb" data-lc-desc="培训班参考信息">
                <div class="info-title">培训班参考信息</div>
                <el-row :gutter="16">
                  <el-col :span="6"><span class="info-label">培训开始日期：</span>{{ selectedTrainInfo.pxb_start_date || '-' }}</el-col>
                  <el-col :span="6"><span class="info-label">培训结束日期：</span>{{ selectedTrainInfo.pxb_end_date || '-' }}</el-col>
                  <el-col :span="6"><span class="info-label">培训学时：</span>{{ selectedTrainInfo.pxb_duration || '-' }}</el-col>
                  <el-col :span="6"><span class="info-label">培训地点：</span>{{ selectedTrainInfo.pxb_location || '-' }}</el-col>
                </el-row>
              </div>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>
        </el-collapse-item>

        <!-- 培训时间信息分组 -->
        <el-collapse-item name="time" class="group-item">
          <template #title>
            <div class="group-title">
              <i class="fa fa-clock-o" style="margin-right: 8px;"></i>
              <span>培训时间信息</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="开始时间" prop="start_time">
                <el-date-picker v-model="form.start_time" type="date" placeholder="选择开始时间" value-format="YYYY-MM-DD" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="结束时间" prop="end_time">
                <el-date-picker v-model="form.end_time" type="date" placeholder="选择结束时间" value-format="YYYY-MM-DD" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="上次学习时间" prop="last_study_time">
                <el-date-picker v-model="form.last_study_time" type="date" placeholder="选择上次学习时间" value-format="YYYY-MM-DD" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-collapse-item>

        <!-- 课程完成信息分组 -->
        <el-collapse-item name="course" class="group-item">
          <template #title>
            <div class="group-title">
              <i class="fa fa-book" style="margin-right: 8px;"></i>
              <span>课程完成信息</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="总课程数" prop="total_course_count">
                <el-input-number v-model="form.total_course_count" :min="0" :max="999" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="已完成课程数" prop="finished_course_count">
                <el-input-number v-model="form.finished_course_count" :min="0" :max="999" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="完成进度" prop="finish_progress">
                <div class="progress-wrap">
                  <el-slider v-model="form.finish_progress" :min="0" :max="100" style="flex: 1; margin-right: 16px;" />
                  <el-input-number v-model="form.finish_progress" :min="0" :max="100" :step="1" style="width: 120px;" />
                  <span style="margin-left: 8px;">%</span>
                </div>
              </el-form-item>
            </el-col>
          </el-row>
        </el-collapse-item>

        <!-- 摘要与附件分组 -->
        <el-collapse-item name="summary" class="group-item">
          <template #title>
            <div class="group-title">
              <i class="fa fa-file-text-o" style="margin-right: 8px;"></i>
              <span>摘要与附件</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="摘要" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="4" placeholder="请输入摘要" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="附件" prop="attachment">
                <FileUpload v-model="form.attachment" :disabled="isView" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-collapse-item>
      </el-collapse>

      <div class="bottom-actions">
        <template v-if="!isView">
          <el-button type="primary" :loading="submitLoading" @click="submitForm">提交</el-button>
          <el-button :loading="submitLoading" @click="saveDraft">保存草稿</el-button>
        </template>
        <el-button @click="goBack">返回</el-button>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->

    <!-- 用户选择弹窗 -->
    <el-dialog v-model="userDialogVisible" title="选择用户" width="650px" destroy-on-close>
      <!-- LC_DYNAMIC_START: list_sys_user -->
      <div data-lc-type="list" data-lc-table="sys_user" data-lc-desc="用户列表">
        <el-table :data="userList" highlight-current-row @current-change="handleUserCurrentChange" height="360">
          <el-table-column prop="user_name" label="用户账号" width="120" />
          <el-table-column prop="nick_name" label="用户昵称" width="140" />
          <el-table-column prop="dept_id" label="所属部门" />
          <el-table-column prop="phonenumber" label="手机号码" width="140" />
        </el-table>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmUserSelect">确定</el-button>
      </template>
    </el-dialog>

    <!-- 培训班选择弹窗 -->
    <el-dialog v-model="trainDialogVisible" title="选择培训班" width="800px" destroy-on-close>
      <!-- LC_DYNAMIC_START: list_lc_pxb -->
      <div data-lc-type="list" data-lc-table="lc_pxb" data-lc-desc="培训班列表">
        <el-table :data="trainList" highlight-current-row @current-change="handleTrainCurrentChange" height="400">
          <el-table-column prop="title" label="培训班名称" min-width="180" />
          <el-table-column prop="pxb_start_date" label="开始日期" width="110" />
          <el-table-column prop="pxb_end_date" label="结束日期" width="110" />
          <el-table-column prop="pxb_duration" label="学时" width="80" />
          <el-table-column prop="pxb_location" label="培训地点" width="140" />
          <el-table-column prop="pxb_teacher" label="讲师" width="100" />
        </el-table>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="trainDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmTrainSelect">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import FileUpload from '@/components/FileUpload';

const route = useRoute();
const router = useRouter();

const formRef = ref(null);
const activeNames = ref(['basic', 'time', 'course', 'summary']);
const submitLoading = ref(false);
const isView = computed(() => route.query.mode === 'view');

const form = reactive({
  id: '',
  title: '',
  summary: '',
  category_id: null,
  attachment: [],
  train_id: null,
  start_time: '',
  end_time: '',
  last_study_time: '',
  total_course_count: 0,
  finished_course_count: 0,
  finish_progress: 0,
  assign_type: null
});

const rules = {
  title: [{ required: true, message: '请选择用户', trigger: 'change' }],
  train_id: [{ required: true, message: '请选择培训班', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择完成状态', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
};

const finishStatusOptions = [
  { id: 1, name: '待分配' },
  { id: 2, name: '培训中' },
  { id: 3, name: '已完成' },
  { id: 4, name: '已延期' },
  { id: 5, name: '已取消' }
];

const assignTypeOptions = [
  { id: 1, name: '人工分配' },
  { id: 2, name: '学员申请' },
  { id: 3, name: '其他' }
];

const selectedUserName = ref('');
const selectedTrainName = ref('');
const selectedTrainInfo = ref(null);

const userDialogVisible = ref(false);
const trainDialogVisible = ref(false);
const selectedUserRow = ref(null);
const selectedTrainRow = ref(null);

const userList = ref([
  { id: 1, user_name: 'zhangsan', nick_name: '张三', dept_id: 101, phonenumber: '13800001111' },
  { id: 2, user_name: 'lisi', nick_name: '李四', dept_id: 102, phonenumber: '13800002222' },
  { id: 3, user_name: 'wangwu', nick_name: '王五', dept_id: 103, phonenumber: '13800003333' },
  { id: 4, user_name: 'zhaoliu', nick_name: '赵六', dept_id: 101, phonenumber: '13800004444' },
  { id: 5, user_name: 'sunqi', nick_name: '孙七', dept_id: 102, phonenumber: '13800005555' }
]);

const trainList = ref([
  { id: 1, title: 'Java开发培训班', pxb_start_date: '2026-03-01', pxb_end_date: '2026-05-30', pxb_duration: 80, pxb_location: '北京', pxb_teacher: '张老师' },
  { id: 2, title: '前端开发培训班', pxb_start_date: '2026-04-01', pxb_end_date: '2026-06-30', pxb_duration: 60, pxb_location: '上海', pxb_teacher: '李老师' },
  { id: 3, title: '数据分析培训班', pxb_start_date: '2026-05-01', pxb_end_date: '2026-07-30', pxb_duration: 70, pxb_location: '广州', pxb_teacher: '王老师' },
  { id: 4, title: '人工智能培训班', pxb_start_date: '2026-06-01', pxb_end_date: '2026-08-30', pxb_duration: 100, pxb_location: '深圳', pxb_teacher: '赵老师' },
  { id: 5, title: '项目管理培训班', pxb_start_date: '2026-03-15', pxb_end_date: '2026-06-15', pxb_duration: 50, pxb_location: '杭州', pxb_teacher: '孙老师' }
]);

const mockDetail = {
  id: 1001,
  title: 1,
  summary: '该学员被分配至Java开发培训班，需完成全部课程并参加结业考试。',
  category_id: 2,
  attachment: [{ id: 1, name: '培训计划.pdf', url: 'https://example.com/train-plan.pdf' }],
  train_id: 1,
  start_time: '2026-03-01',
  end_time: '2026-05-30',
  last_study_time: '2026-04-15',
  total_course_count: 10,
  finished_course_count: 6,
  finish_progress: 60,
  assign_type: 1
};

// 自动计算完成进度
watch(
  () => [form.total_course_count, form.finished_course_count],
  ([total, finished]) => {
    if (total && total > 0 && finished !== undefined && finished !== null) {
      const autoProgress = Math.round((finished / total) * 100);
      form.finish_progress = Math.min(100, Math.max(0, autoProgress));
    }
  }
);

const getDetail = async () => {
  // 模拟加载详情
  return new Promise((resolve) => {
    setTimeout(() => {
      resolve(mockDetail);
    }, 300);
  });
};

const loadDetail = async () => {
  const detail = await getDetail();
  Object.assign(form, detail);
  // 根据用户ID查询用户名
  const user = userList.value.find(u => u.id === detail.title);
  if (user) {
    selectedUserName.value = user.nick_name;
  }
  // 根据培训班ID查询培训班信息
  if (detail.train_id) {
    const train = trainList.value.find(t => t.id === detail.train_id);
    if (train) {
      selectedTrainName.value = train.title;
      selectedTrainInfo.value = { ...train };
    }
  }
};

const openUserDialog = () => {
  selectedUserRow.value = null;
  userDialogVisible.value = true;
};

const handleUserCurrentChange = (row) => {
  selectedUserRow.value = row;
};

const confirmUserSelect = () => {
  if (!selectedUserRow.value) {
    ElMessage.warning('请选择一个用户');
    return;
  }
  form.title = selectedUserRow.value.id;
  selectedUserName.value = selectedUserRow.value.nick_name;
  userDialogVisible.value = false;
};

const openTrainDialog = () => {
  selectedTrainRow.value = null;
  trainDialogVisible.value = true;
};

const handleTrainCurrentChange = (row) => {
  selectedTrainRow.value = row;
};

const confirmTrainSelect = () => {
  if (!selectedTrainRow.value) {
    ElMessage.warning('请选择一个培训班');
    return;
  }
  form.train_id = selectedTrainRow.value.id;
  selectedTrainName.value = selectedTrainRow.value.title;
  selectedTrainInfo.value = { ...selectedTrainRow.value };
  trainDialogVisible.value = false;
};

const goTrainDetail = () => {
  if (!form.train_id) return;
  router.push({
    path: '/online-training/train-class/detail',
    query: { id: form.train_id, noLayout: 1 }
  });
};

const submitForm = async () => {
  if (isView.value) return;
  await formRef.value.validate();
  submitLoading.value = true;
  try {
    // 模拟提交
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('提交成功');
    loadDetail(); // 刷新详情
  } catch (error) {
    ElMessage.error('提交失败');
  } finally {
    submitLoading.value = false;
  }
};

const saveDraft = async () => {
  if (isView.value) return;
  submitLoading.value = true;
  try {
    // 模拟保存草稿
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('草稿保存成功');
    loadDetail(); // 刷新详情
  } catch (error) {
    ElMessage.error('保存失败');
  } finally {
    submitLoading.value = false;
  }
};

const goBack = () => {
  router.push({ path: '/online-training/train-assign/list', query: { noLayout: 1 } });
};

onMounted(() => {
  loadDetail();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
}

.group-collapse {
  border: none;
}

.group-item {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  margin-bottom: 12px;
  overflow: hidden;
}

.group-item :deep(.el-collapse-item__header) {
  background: linear-gradient(90deg, #f0f2f5 0%, #fafafa 100%);
  padding: 0 16px;
  height: 46px;
  line-height: 46px;
  border-bottom: 1px solid #ebeef5;
}

.group-item :deep(.el-collapse-item__content) {
  padding: 16px;
}

.group-title {
  display: flex;
  align-items: center;
  font-weight: 600;
  color: #303133;
}

.select-with-btn {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 8px;
}

.select-with-btn .el-input {
  flex: 1;
}

.train-info-box {
  background: #f5f7fa;
  border: 1px dashed #c0c4cc;
  border-radius: 4px;
  padding: 12px 16px;
  margin-top: 8px;
}

.info-title {
  font-weight: 600;
  margin-bottom: 10px;
  color: #409eff;
}

.info-label {
  color: #606266;
  font-weight: 500;
}

.progress-wrap {
  display: flex;
  align-items: center;
  width: 100%;
}

.bottom-actions {
  text-align: center;
  margin-top: 24px;
  padding-bottom: 20px;
}
</style>