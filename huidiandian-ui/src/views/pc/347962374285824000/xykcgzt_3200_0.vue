<template>
  <title>学员考场工作台 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,考场工作台,考试管理,学员考试">
  <meta name="description" content="学员考场工作台，展示考场基本信息、考试统计、考试记录，支持开始考试与继续考试。">

  <div class="exam-workbench">
    <!-- LC_DYNAMIC_START: stats_examTopInfo -->
    <div class="top-info" data-lc-type="metrics" data-lc-desc="考场基本信息和考试统计">
      <div class="top-left">
        <div class="exam-title">{{ examRoomInfo.title }}</div>
        <div class="exam-meta">
          <span>考试类型：{{ examRoomInfo.category_idName }}</span>
          <span>开始时间：{{ examRoomInfo.kssj }}</span>
          <span>结束时间：{{ examRoomInfo.jssj }}</span>
          <span>考试时长：{{ examRoomInfo.kssc }}分钟</span>
          <span>及格分数：{{ examRoomInfo.jgfz }}分</span>
        </div>
      </div>
      <div class="top-right">
        <div class="stat-item">
          <span class="stat-label">可考次数</span>
          <span class="stat-value">{{ examStats.totalTimes }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">已考次数</span>
          <span class="stat-value">{{ examStats.takenTimes }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">最低成绩</span>
          <span class="stat-value">{{ examStats.minScore }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">最高成绩</span>
          <span class="stat-value">{{ examStats.maxScore }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">考试成绩</span>
          <span class="stat-value">{{ examStats.score }}</span>
        </div>
        <el-button type="primary" size="small" class="start-btn" @click="handleStartExam">开始考试</el-button>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <div class="bottom-layout">
      <!-- LC_DYNAMIC_START: list_tabs -->
      <div class="left-tabs" data-lc-type="list" data-lc-desc="考场页签导航">
        <div
          v-for="tab in tabs"
          :key="tab.name"
          class="tab-item"
          :class="{ active: activeTab === tab.name }"
          @click="handleTabChange(tab.name)"
        >
          <span>{{ tab.label }}</span>
          <span class="tab-sub">{{ tab.sub }}</span>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->

      <div class="right-content">
        <!-- 考场信息页签 -->
        <div v-show="activeTab === 'examInfo'" class="tab-pane">
          <!-- LC_DYNAMIC_START: form_lc_kskcfp -->
          <el-form
            ref="formRef"
            :model="assignmentInfo"
            label-width="100px"
            class="exam-info-form"
            disabled
            data-lc-type="form"
            data-lc-table="lc_kskcfp"
            data-lc-desc="在线考试考场分配信息表单"
          >
            <el-row :gutter="16">
              <el-col :span="8">
                <el-form-item label="考场ID" prop="room_id">
                  <el-input v-model="assignmentInfo.room_id" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="课程ID" prop="course_id">
                  <el-input v-model="assignmentInfo.course_id" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="培训班ID" prop="class_id">
                  <el-input v-model="assignmentInfo.class_id" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="开始时间" prop="start_time">
                  <el-input v-model="assignmentInfo.start_time" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="结束时间" prop="end_time">
                  <el-input v-model="assignmentInfo.end_time" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="分配方式" prop="assign_type">
                  <el-input v-model="assignmentInfo.assign_type" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="考试成绩" prop="score">
                  <el-input v-model="assignmentInfo.score" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="是否交卷" prop="submit_flag">
                  <el-switch v-model="assignmentInfo.submit_flag" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="是否缺考" prop="absent_flag">
                  <el-switch v-model="assignmentInfo.absent_flag" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="交卷时间" prop="submit_time">
                  <el-input v-model="assignmentInfo.submit_time" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="答题用时" prop="answer_duration">
                  <el-input v-model="assignmentInfo.answer_duration" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="是否违纪" prop="violation_flag">
                  <el-switch v-model="assignmentInfo.violation_flag" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="进入时间" prop="jrsj">
                  <el-input v-model="assignmentInfo.jrsj" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="离开时间" prop="lksj">
                  <el-input v-model="assignmentInfo.lksj" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="监控状态" prop="jkzt">
                  <el-input v-model="assignmentInfo.jkzt" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="切屏次数" prop="qps">
                  <el-input v-model="assignmentInfo.qps" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="离开次数" prop="lkcs">
                  <el-input v-model="assignmentInfo.lkcs" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="已答数量" prop="ydsl">
                  <el-input v-model="assignmentInfo.ydsl" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="总题数" prop="ztsl">
                  <el-input v-model="assignmentInfo.ztsl" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="当前得分" prop="dqdf">
                  <el-input v-model="assignmentInfo.dqdf" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="异常标记" prop="ycbs">
                  <el-switch v-model="assignmentInfo.ycbs" />
                </el-form-item>
              </el-col>
              <el-col :span="16">
                <el-form-item label="监考备注" prop="bz">
                  <el-input v-model="assignmentInfo.bz" type="textarea" />
                </el-form-item>
              </el-col>
              <el-col :span="24" class="form-actions">
                <el-button type="primary" @click="handleStartExam">开始考试</el-button>
              </el-col>
            </el-row>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 考试记录页签 -->
        <div v-show="activeTab === 'examRecords'" class="tab-pane">
          <!-- LC_DYNAMIC_START: table_lc_djjl -->
          <el-table
            :data="dataList"
            border
            stripe
            style="width: 100%"
            data-lc-type="table"
            data-lc-table="lc_djjl"
            data-lc-desc="答卷记录列表"
          >
            <el-table-column prop="paper_title" label="试卷名称" min-width="150">
              <template #default="scope">
                <el-link type="primary" @click="goToRecordDetail(scope.row)">{{ scope.row.paper_title || scope.row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="jjsj" label="交卷时间" min-width="150" />
            <el-table-column prop="dqfz" label="得分" min-width="80" />
            <el-table-column prop="sfjg" label="是否及格" min-width="80">
              <template #default="scope">
                <el-tag :type="isTrue(scope.row.sfjg) ? 'success' : 'danger'">{{ isTrue(scope.row.sfjg) ? '是' : '否' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="yjztName" label="阅卷状态" min-width="100" />
            <el-table-column prop="category_idName" label="考试状态" min-width="100">
              <template #default="scope">
                <el-tag :type="getExamStatusType(scope.row.category_idName)">{{ scope.row.category_idName }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" min-width="120">
              <template #default="scope">
                <el-button
                  v-if="scope.row.category_idName === '作答中'"
                  type="primary"
                  size="small"
                  @click="continueExam(scope.row)"
                >继续考试</el-button>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}

// 页签定义
const tabs = [
  { name: 'examInfo', label: '考场信息', sub: '在线考试考场分配' },
  { name: 'examRecords', label: '考试记录', sub: '答卷记录' }
]
const activeTab = ref('examInfo')

// 考场管理数据（来自 lc_kcgl）
const examRoomInfo = reactive({
  title: '',
  category_idName: '',
  kssj: '',
  jssj: '',
  kssc: '',
  jgfz: '',
  zgfz: '',
  cjcs: 0,
  sfqy: false
})

// 考场分配数据（来自 lc_kskcfp）
const assignmentInfo = reactive({
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  room_id: '',
  course_id: '',
  class_id: '',
  start_time: '',
  end_time: '',
  assign_type: '',
  score: 0,
  submit_flag: false,
  absent_flag: false,
  submit_time: '',
  answer_duration: 0,
  violation_flag: false,
  jrsj: '',
  lksj: '',
  jkzt: '',
  qps: 0,
  lkcs: 0,
  ydsl: 0,
  ztsl: 0,
  dqdf: 0,
  ycbs: false,
  bz: ''
})

// 考试统计
const examStats = reactive({
  totalTimes: 0,
  takenTimes: 0,
  minScore: 0,
  maxScore: 0,
  score: 0
})

// 答卷记录
const dataList = ref([])

// 布尔字段兼容判断（varchar '1'/'0' 或整型 0/1）
const isTrue = (val) => val === true || val === 1 || val === '1'

// 获取考试状态对应的 tag 类型
const getExamStatusType = (status) => {
  if (status === '已交卷') return 'success'
  if (status === '作答中' || status === '考试中') return 'warning'
  if (status === '超时交卷' || status === '中断') return 'danger'
  return 'info'
}

// 页签切换
const handleTabChange = (name) => {
  activeTab.value = name
}

// 加载工作台主信息
const loadWorkbench = async () => {
  const id = route.query.id || ''
  if (!id) {
    ElMessage.warning('缺少考场分配ID参数')
    return
  }
  const res = await request({
    url: '/api/lc/data-service/xykcgzt_workbench_info',
    method: 'post',
    data: { id }
  })
  if (res.code === 200 && res.data) {
    const row = Array.isArray(res.data) ? res.data[0] : res.data
    if (!row) return
    // 考场管理信息
    examRoomInfo.title = row.exam_title || ''
    examRoomInfo.category_idName = row.exam_type_name || ''
    examRoomInfo.kssj = row.kssj || ''
    examRoomInfo.jssj = row.jssj || ''
    examRoomInfo.kssc = row.kssc || ''
    examRoomInfo.jgfz = row.jgfz || ''
    examRoomInfo.zgfz = row.zgfz || ''
    examRoomInfo.cjcs = Number(row.cjcs ?? 0)
    examRoomInfo.sfqy = isTrue(row.sfqy)
    // 考场分配信息
    assignmentInfo.title = row.title || ''
    assignmentInfo.summary = row.summary || ''
    assignmentInfo.category_id = row.category_id || ''
    assignmentInfo.attachment = row.attachment || ''
    assignmentInfo.room_id = row.room_id || ''
    assignmentInfo.course_id = row.course_id || ''
    assignmentInfo.class_id = row.class_id || ''
    assignmentInfo.start_time = row.start_time || ''
    assignmentInfo.end_time = row.end_time || ''
    assignmentInfo.assign_type = row.assign_type || ''
    assignmentInfo.score = Number(row.score ?? 0)
    assignmentInfo.submit_flag = isTrue(row.submit_flag)
    assignmentInfo.absent_flag = isTrue(row.absent_flag)
    assignmentInfo.submit_time = row.submit_time || ''
    assignmentInfo.answer_duration = Number(row.answer_duration ?? 0)
    assignmentInfo.violation_flag = isTrue(row.violation_flag)
    assignmentInfo.jrsj = row.jrsj || ''
    assignmentInfo.lksj = row.lksj || ''
    assignmentInfo.jkzt = row.jkzt || ''
    assignmentInfo.qps = Number(row.qps ?? 0)
    assignmentInfo.lkcs = Number(row.lkcs ?? 0)
    assignmentInfo.ydsl = Number(row.ydsl ?? 0)
    assignmentInfo.ztsl = Number(row.ztsl ?? 0)
    assignmentInfo.dqdf = Number(row.dqdf ?? 0)
    assignmentInfo.ycbs = isTrue(row.ycbs)
    assignmentInfo.bz = row.bz || ''
    // 考试统计
    examStats.totalTimes = Number(row.cjcs ?? 0)
    examStats.takenTimes = Number(row.taken_times ?? 0)
    examStats.minScore = Number(row.min_score ?? 0)
    examStats.maxScore = Number(row.max_score ?? 0)
    examStats.score = Number(row.score ?? 0)
    // 加载考试记录
    await loadRecords(row.title, row.room_id)
  }
}

// 加载考试记录列表
const loadRecords = async (ksid, kcid) => {
  if (!ksid || !kcid) return
  const res = await request({
    url: '/api/lc/data-service/xykcgzt_exam_records',
    method: 'post',
    data: { ksid, kcid }
  })
  if (res.code === 200) {
    dataList.value = Array.isArray(res.data) ? res.data : []
  }
}

// 开始考试
const handleStartExam = () => {
  if (isTrue(assignmentInfo.submit_flag)) {
    ElMessage.warning('您已交卷，不能再次参加考试')
    return
  }
  if (isTrue(assignmentInfo.absent_flag)) {
    ElMessage.warning('您已标记为缺考，不能参加考试')
    return
  }
  if (isTrue(assignmentInfo.violation_flag)) {
    ElMessage.warning('您有违纪记录，不能参加考试')
    return
  }
  if (!isTrue(examRoomInfo.sfqy)) {
    ElMessage.warning('该考场已禁用，不能参加考试')
    return
  }
  const now = new Date()
  const start = new Date(examRoomInfo.kssj)
  const end = new Date(examRoomInfo.jssj)
  if (examRoomInfo.kssj && examRoomInfo.jssj && (now < start || now > end)) {
    ElMessage.warning('不在考试时间范围内')
    return
  }
  if (examStats.takenTimes >= examStats.totalTimes) {
    ElMessage.warning('已超过可考次数')
    return
  }
  ElMessage.success('校验通过，即将进入考试')
  router.push(getRoutePath('/dynamic/347962374285824000/xyzxksdtgzt_576_0?assignmentId=' + (route.query.id || '') + '&roomId=' + assignmentInfo.room_id + '&userId=' + assignmentInfo.title))
}

// 继续考试
const continueExam = (row) => {
  ElMessage.success('继续考试，跳转至答题页面')
  router.push(getRoutePath('/dynamic/347962374285824000/xyzxksdtgzt_576_0?recordId=' + row.id + '&roomId=' + row.kcid + '&userId=' + row.ksid))
}

// 打开答卷记录详情
const goToRecordDetail = (row) => {
  router.push(getRoutePath('/dynamic/lc_djjl/djjlxqy_7524_0?id=' + row.id + '&mode=view'))
}

onMounted(() => {
  loadWorkbench()
})
</script>

<style scoped>
.exam-workbench {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  overflow: hidden;
}

.top-info {
  height: 90px;
  background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.top-left {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.exam-title {
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.exam-meta {
  display: flex;
  gap: 20px;
  font-size: 13px;
  opacity: 0.9;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 60px;
}

.stat-label {
  font-size: 12px;
  opacity: 0.85;
}

.stat-value {
  font-size: 20px;
  font-weight: 600;
  margin-top: 4px;
}

.start-btn {
  margin-left: 12px;
}

.bottom-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.left-tabs {
  width: 25%;
  min-width: 200px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  padding: 16px;
  overflow-y: auto;
  scrollbar-width: thin;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.tab-item {
  padding: 14px 16px;
  border-radius: 8px;
  cursor: pointer;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  border: 1px solid #ebeef5;
  transition: all 0.3s;
  background: #fafafa;
}

.tab-item.active {
  background: #ecf5ff;
  border-color: #409eff;
  color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tab-item span {
  display: block;
  font-size: 15px;
  font-weight: 500;
}

.tab-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.right-content {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.tab-pane {
  width: 100%;
}

.exam-info-form {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
}

.form-actions {
  text-align: right;
  padding-top: 8px;
}

.el-table {
  border-radius: 8px;
  overflow: hidden;
}
</style>
