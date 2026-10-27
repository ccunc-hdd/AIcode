<template>
  <div class="exam-assign-detail-container">
    <title>考试考场分配详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="在线考试,考场分配,考试管理,考试详情">
    <meta name="description" content="考试考场分配详情页，用于查看和编辑单个考试考场分配信息，包括考生、考场、课程、培训班等关联数据，以及考试状态、监控信息、成绩等。">

    <!-- LC_DYNAMIC_START: form_lc_kskcfp -->
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="120px"
      class="assign-form"
      data-lc-type="form"
      data-lc-table="lc_kskcfp"
      data-lc-desc="考试考场分配维护表单"
    >
      <!-- ========== 第一组：基本信息组 ========== -->
      <div class="group-card">
        <div class="group-header" @click="toggleGroup('basic')">
          <i class="fa fa-user"></i>
          <span class="group-title">基本信息</span>
          <i :class="groupState.basic ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle"></i>
        </div>
        <div v-show="groupState.basic" class="group-body">
          <el-row :gutter="20">
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_user_id -->
              <el-form-item label="用户ID" prop="title" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="考生用户选择">
                <el-select v-model="form.title" placeholder="请选择用户" style="width:100%">
                  <el-option v-for="user in userOptions" :key="user.id" :label="user.nick_name" :value="user.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_room_id -->
              <el-form-item label="考场ID" prop="room_id" data-lc-type="relate" data-lc-table="lc_kcgl" data-lc-desc="考场选择">
                <div class="relate-wrapper">
                  <el-input v-model="form.room_id" placeholder="请选择考场" readonly />
                  <el-button icon="el-icon-search" @click="openSelectDialog('room')" />
                </div>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_course_id -->
              <el-form-item label="课程ID" prop="course_id" data-lc-type="relate" data-lc-table="lc_kc" data-lc-desc="课程选择">
                <div class="relate-wrapper">
                  <el-input v-model="form.course_id" placeholder="请选择课程" readonly />
                  <el-button icon="el-icon-search" @click="openSelectDialog('course')" />
                </div>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_class_id -->
              <el-form-item label="培训班ID" prop="class_id" data-lc-type="relate" data-lc-table="lc_pxb" data-lc-desc="培训班选择">
                <div class="relate-wrapper">
                  <el-input v-model="form.class_id" placeholder="请选择培训班" readonly />
                  <el-button icon="el-icon-search" @click="openSelectDialog('class')" />
                </div>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: options_assign_type -->
              <el-form-item label="分配方式" prop="assign_type" data-lc-type="options" data-lc-desc="分配方式选项">
                <el-select v-model="form.assign_type" placeholder="请选择分配方式" style="width:100%">
                  <el-option label="人工分配" value="1" />
                  <el-option label="学员申请" value="2" />
                  <el-option label="其他" value="3" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 第二组：时间信息组 ========== -->
      <div class="group-card">
        <div class="group-header" @click="toggleGroup('time')">
          <i class="fa fa-clock-o"></i>
          <span class="group-title">时间信息</span>
          <i :class="groupState.time ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle"></i>
        </div>
        <div v-show="groupState.time" class="group-body">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="开始时间" prop="start_time">
                <el-date-picker v-model="form.start_time" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择开始时间" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="结束时间" prop="end_time">
                <el-date-picker v-model="form.end_time" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择结束时间" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="进入时间" prop="jrsj">
                <el-date-picker v-model="form.jrsj" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择进入时间" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="离开时间" prop="lksj">
                <el-date-picker v-model="form.lksj" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择离开时间" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="交卷时间" prop="submit_time">
                <el-date-picker v-model="form.submit_time" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择交卷时间" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="答题用时(分钟)" prop="answer_duration">
                <el-input-number v-model="form.answer_duration" :disabled="true" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 第三组：考试状态组 ========== -->
      <div class="group-card">
        <div class="group-header" @click="toggleGroup('status')">
          <i class="fa fa-tasks"></i>
          <span class="group-title">考试状态</span>
          <i :class="groupState.status ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle"></i>
        </div>
        <div v-show="groupState.status" class="group-body">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="考试状态" prop="category_id">
                <el-select v-model="form.category_id" placeholder="请选择考试状态" style="width:100%">
                  <el-option label="分类1" value="1" />
                  <el-option label="分类2" value="2" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="监控状态" prop="jkzt">
                <el-select v-model="form.jkzt" placeholder="请选择监控状态" style="width:100%">
                  <el-option label="在线" value="1" />
                  <el-option label="离线" value="2" />
                  <el-option label="交卷" value="3" />
                  <el-option label="异常" value="4" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="是否交卷" prop="submit_flag">
                <el-switch v-model="form.submit_flag" active-value="1" inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否缺考" prop="absent_flag">
                <el-switch v-model="form.absent_flag" active-value="1" inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否违纪" prop="violation_flag">
                <el-switch v-model="form.violation_flag" active-value="1" inactive-value="0" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 第四组：监控信息组 ========== -->
      <div class="group-card">
        <div class="group-header" @click="toggleGroup('monitor')">
          <i class="fa fa-desktop"></i>
          <span class="group-title">监控信息</span>
          <i :class="groupState.monitor ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle"></i>
        </div>
        <div v-show="groupState.monitor" class="group-body">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="切屏次数" prop="qps">
                <el-input-number v-model="form.qps" :min="0" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="离开次数" prop="lkcs">
                <el-input-number v-model="form.lkcs" :min="0" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="已答数量" prop="ydsl">
                <el-input-number v-model="form.ydsl" :min="0" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="总题数" prop="ztsl">
                <el-input-number v-model="form.ztsl" :min="0" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="异常标记" prop="ycbs">
                <el-switch v-model="form.ycbs" active-value="1" inactive-value="0" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="24">
              <el-form-item label="监考备注" prop="bz">
                <el-input v-model="form.bz" type="textarea" :rows="2" placeholder="请输入监考备注" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 第五组：成绩信息组 ========== -->
      <div class="group-card">
        <div class="group-header" @click="toggleGroup('score')">
          <i class="fa fa-bar-chart"></i>
          <span class="group-title">成绩信息</span>
          <i :class="groupState.score ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle"></i>
        </div>
        <div v-show="groupState.score" class="group-body">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="考试成绩" prop="score">
                <el-input-number v-model="form.score" :min="0" :max="100" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="当前得分" prop="dqdf">
                <el-input-number v-model="form.dqdf" :min="0" :max="100" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 第六组：附件备注组 ========== -->
      <div class="group-card">
        <div class="group-header" @click="toggleGroup('attachment')">
          <i class="fa fa-paperclip"></i>
          <span class="group-title">附件备注</span>
          <i :class="groupState.attachment ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle"></i>
        </div>
        <div v-show="groupState.attachment" class="group-body">
          <el-row>
            <el-col :span="24">
              <el-form-item label="附件资料" prop="attachment">
                <file-upload v-model="form.attachment" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="24">
              <el-form-item label="备注说明" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入备注说明" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->

    <!-- 底部操作按钮区 -->
    <div class="bottom-actions">
      <el-button type="primary" @click="handleSave">保存</el-button>
      <el-button @click="handleCancel">取消</el-button>
      <el-button type="danger" @click="handleDelete">删除</el-button>
      <el-button @click="handleViewAnswerRecord">查看答卷记录</el-button>
    </div>

    <!-- 关联选择弹窗 -->
    <el-dialog
      v-model="selectDialogVisible"
      :title="selectDialogTitle"
      width="600px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <el-table
        :data="selectDialogData"
        highlight-current-row
        @current-change="handleSelectCurrent"
        v-loading="selectLoading"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="名称" />
      </el-table>
      <template #footer>
        <el-button @click="selectDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileUpload from '@/components/FileUpload';

const route = useRoute();
const router = useRouter();

// 当前记录ID（从路由获取）
const id = ref(route.query.id || null);
const mode = ref(route.query.mode || 'edit'); // edit / view

const formRef = ref(null);
const form = reactive({
  title: null,
  summary: '',
  category_id: null,
  attachment: [],
  room_id: null,
  course_id: null,
  class_id: null,
  start_time: null,
  end_time: null,
  assign_type: null,
  score: 0,
  submit_flag: '0',
  absent_flag: '0',
  submit_time: null,
  answer_duration: 0,
  violation_flag: '0',
  jrsj: null,
  lksj: null,
  jkzt: null,
  qps: 0,
  lkcs: 0,
  ydsl: 0,
  ztsl: 0,
  dqdf: 0,
  ycbs: '0',
  bz: ''
});

// 校验规则
const rules = reactive({
  title: [{ required: true, message: '请选择用户', trigger: 'change' }],
  room_id: [{ required: true, message: '请选择考场', trigger: 'change' }],
  course_id: [{ required: true, message: '请选择课程', trigger: 'change' }],
  class_id: [{ required: true, message: '请选择培训班', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
});

// 分组折叠状态
const groupState = reactive({
  basic: true,
  time: true,
  status: true,
  monitor: true,
  score: true,
  attachment: true
});

const toggleGroup = (key) => {
  groupState[key] = !groupState[key];
};

// 模拟用户选项数据
const userOptions = ref([
  { id: 1, nick_name: '张三' },
  { id: 2, nick_name: '李四' },
  { id: 3, nick_name: '王五' }
]);

// 关联选择弹窗
const selectDialogVisible = ref(false);
const selectDialogTitle = ref('');
const selectDialogData = ref([]);
const selectLoading = ref(false);
let currentSelectType = ''; // room / course / class

// 模拟关联表数据
const roomList = ref([
  { id: 1, title: '第一考场' },
  { id: 2, title: '第二考场' },
  { id: 3, title: '第三考场' }
]);
const courseList = ref([
  { id: 1, title: '高等数学' },
  { id: 2, title: '大学英语' },
  { id: 3, title: '计算机基础' }
]);
const classList = ref([
  { id: 1, title: '2026春季培训班' },
  { id: 2, title: '2026暑期强化班' }
]);

const openSelectDialog = (type) => {
  currentSelectType = type;
  selectDialogVisible.value = true;
  selectLoading.value = true;
  // 模拟异步加载
  setTimeout(() => {
    if (type === 'room') {
      selectDialogTitle.value = '选择考场';
      selectDialogData.value = roomList.value;
    } else if (type === 'course') {
      selectDialogTitle.value = '选择课程';
      selectDialogData.value = courseList.value;
    } else if (type === 'class') {
      selectDialogTitle.value = '选择培训班';
      selectDialogData.value = classList.value;
    }
    selectLoading.value = false;
  }, 300);
};

const handleSelectCurrent = (row) => {
  if (!row) return;
  if (currentSelectType === 'room') {
    form.room_id = row.id;
  } else if (currentSelectType === 'course') {
    form.course_id = row.id;
  } else if (currentSelectType === 'class') {
    form.class_id = row.id;
  }
  selectDialogVisible.value = false;
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  // 详情页可重新加载数据
  if (id.value) {
    getDetail();
  }
};

// 获取详情数据（模拟）
const getDetail = async () => {
  // 模拟异步请求
  await new Promise(resolve => setTimeout(resolve, 300));
  // 模拟数据填充
  Object.assign(form, {
    title: 1,
    summary: '这是考试考场分配的备注信息',
    category_id: '1',
    attachment: [],
    room_id: 1,
    course_id: 1,
    class_id: 1,
    start_time: '2026-08-01 09:00:00',
    end_time: '2026-08-01 11:00:00',
    assign_type: '1',
    score: 85,
    submit_flag: '1',
    absent_flag: '0',
    submit_time: '2026-08-01 10:55:00',
    answer_duration: 115,
    violation_flag: '0',
    jrsj: '2026-08-01 08:50:00',
    lksj: '2026-08-01 10:55:00',
    jkzt: '1',
    qps: 0,
    lkcs: 0,
    ydsl: 48,
    ztsl: 50,
    dqdf: 84,
    ycbs: '0',
    bz: '无异常'
  });
  // 自动计算答题用时
  calcAnswerDuration();
};

// 计算答题用时（分钟）
const calcAnswerDuration = () => {
  const enterTime = form.jrsj;
  const leaveTime = form.lksj;
  const submitTime = form.submit_time;
  const endRef = leaveTime || submitTime;
  if (enterTime && endRef) {
    const enter = new Date(enterTime.replace(/-/g, '/'));
    const end = new Date(endRef.replace(/-/g, '/'));
    const diffMinutes = Math.round((end - enter) / 60000);
    form.answer_duration = diffMinutes > 0 ? diffMinutes : 0;
  }
};

// 监听时间变化自动计算
const watchTimeFields = () => {
  // 使用Vue的watch或计算属性，这里简单在输入时触发
  // 由于使用el-date-picker，可以用@change
  // 简便起见，在保存前调用calcAnswerDuration
};

// 保存
const handleSave = async () => {
  try {
    await formRef.value.validate();
    // 计算答题用时
    calcAnswerDuration();
    // 模拟保存请求
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('保存成功');
    if (mode.value === 'view') {
      // 查看模式下不保存？实际上保存应该可用
    }
    // 刷新详情
    getDetail();
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('请检查表单必填项');
    }
  }
};

// 取消（返回上一页）
const handleCancel = () => {
  router.back();
};

// 删除
const handleDelete = async () => {
  try {
    await ElMessageBox.confirm('确认删除该考试考场分配记录吗？', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    });
    // 模拟删除请求
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('删除成功');
    router.back();
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

// 查看答卷记录
const handleViewAnswerRecord = () => {
  const kcid = form.room_id;
  router.push({
    path: '/exam/djjl',
    query: { kcid }
  });
};

// 初始化
onMounted(() => {
  if (id.value) {
    getDetail();
  } else {
    // 新增模式，初始化空表单
    Object.assign(form, {
      submit_flag: '0',
      absent_flag: '0',
      violation_flag: '0',
      ycbs: '0',
      qps: 0,
      lkcs: 0,
      ydsl: 0,
      ztsl: 0,
      dqdf: 0,
      score: 0,
      answer_duration: 0
    });
  }
});
</script>

<style scoped>
.exam-assign-detail-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 100px);
}

.assign-form {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.group-card {
  margin-bottom: 20px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;
}

.group-header {
  display: flex;
  align-items: center;
  padding: 12px 15px;
  background: linear-gradient(to right, #f0f9ff, #e6f7ff);
  cursor: pointer;
  user-select: none;
}

.group-header:hover {
  background: linear-gradient(to right, #e6f7ff, #d9f0ff);
}

.group-title {
  font-weight: 600;
  margin-left: 8px;
  flex: 1;
}

.group-toggle {
  font-size: 14px;
  color: #909399;
}

.group-body {
  padding: 20px 20px 0;
}

.relate-wrapper {
  display: flex;
  gap: 8px;
  width: 100%;
}

.bottom-actions {
  margin-top: 20px;
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}

/* 滚动条优化 */
.group-body {
  max-height: 500px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.group-body::-webkit-scrollbar {
  width: 6px;
}

.group-body::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}
</style>


















































































































































































































































































































































































































































































































