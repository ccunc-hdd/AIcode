<template>
  <title>学员培训班在线学习工作台 - 在线学习考试系统</title>
  <meta name="keywords" content="在线学习,培训班,课程学习,结业考试,学习工作台">
  <meta name="description" content="学员培训班在线学习工作台，聚合培训班信息查看、课程学习、结业考试的一体化工作台，提供学习进度总览、课程列表与考试入口。">

  <div class="workbench-container">
    <el-tabs v-model="activeTab" class="workbench-tabs" @tab-change="handleTabChange">
      <!-- 培训班信息页签 -->
      <el-tab-pane label="培训班信息" name="info">
        <div class="tab-content" v-loading="loading">
          <!-- LC_DYNAMIC_START: form_lc_pxb -->
          <el-card class="section-card" shadow="never"
                   data-lc-type="form" data-lc-table="lc_pxb" data-lc-desc="培训班基本信息展示">
            <div class="section-header">
              <i class="fa-solid fa-graduation-cap section-icon"></i>
              <span class="section-title">培训班基本信息</span>
              <div class="section-actions">
                <el-button type="primary" @click="openPxbDetail">查看详情</el-button>
                <el-button @click="switchTab('course')">进入课程学习</el-button>
                <el-button @click="switchTab('exam')">进入结业考试</el-button>
              </div>
            </div>
            <el-descriptions :column="3" border class="loose-descriptions">
              <el-descriptions-item label="培训班名称">{{ pxbInfo.title }}</el-descriptions-item>
              <el-descriptions-item label="培训班编号">{{ pxbInfo.pxb_code }}</el-descriptions-item>
              <el-descriptions-item label="培训分类">{{ getCategoryName(pxbInfo.category_id) }}</el-descriptions-item>
              <el-descriptions-item label="培训方式">{{ pxbInfo.pxb_mode }}</el-descriptions-item>
              <el-descriptions-item label="培训开始日期">{{ pxbInfo.pxb_start_date }}</el-descriptions-item>
              <el-descriptions-item label="培训结束日期">{{ pxbInfo.pxb_end_date }}</el-descriptions-item>
              <el-descriptions-item label="培训学时">{{ pxbInfo.pxb_duration }} 学时</el-descriptions-item>
              <el-descriptions-item label="培训地点">{{ pxbInfo.pxb_location }}</el-descriptions-item>
              <el-descriptions-item label="培训讲师">{{ pxbInfo.pxb_teacher }}</el-descriptions-item>
              <el-descriptions-item label="负责人">{{ pxbInfo.pxb_owner_user }}</el-descriptions-item>
              <el-descriptions-item label="培训标签">{{ pxbInfo.pxb_tags.join('、') }}</el-descriptions-item>
              <el-descriptions-item label="报名方式">{{ pxbInfo.pxb_sign_mode }}</el-descriptions-item>
              <el-descriptions-item label="考核方式">{{ pxbInfo.pxb_exam_mode }}</el-descriptions-item>
              <el-descriptions-item label="是否发放证书">{{ pxbInfo.pxb_certificate ? '是' : '否' }}</el-descriptions-item>
              <el-descriptions-item label="是否允许回看">{{ pxbInfo.pxb_allow_replay ? '是' : '否' }}</el-descriptions-item>
              <el-descriptions-item label="培训简介摘要" :span="3">{{ pxbInfo.summary }}</el-descriptions-item>
            </el-descriptions>
          </el-card>
          <!-- LC_DYNAMIC_END -->

          <!-- LC_DYNAMIC_START: stats_study_progress -->
          <div class="stats-row" data-lc-type="metrics" data-lc-table="lc_pxbfp" data-lc-desc="学习进度总览卡片">
            <div class="stat-card gradient-blue">
              <div class="stat-label">总课程数</div>
              <div class="stat-value">{{ studyProgress.total_course_count }}</div>
              <i class="el-icon-notebook-2 stat-icon"></i>
            </div>
            <div class="stat-card gradient-green">
              <div class="stat-label">已完成课程数</div>
              <div class="stat-value">{{ studyProgress.finished_course_count }}</div>
              <i class="el-icon-finished stat-icon"></i>
            </div>
            <div class="stat-card gradient-orange">
              <div class="stat-label">完成进度</div>
              <div class="stat-value">{{ studyProgress.finish_progress }}%</div>
              <el-progress :percentage="studyProgress.finish_progress" :stroke-width="8" color="#ff8c42" />
              <i class="el-icon-data-line stat-icon"></i>
            </div>
            <div class="stat-card gradient-purple">
              <div class="stat-label">上次学习时间</div>
              <div class="stat-value stat-small">{{ studyProgress.last_study_time }}</div>
              <i class="el-icon-time stat-icon"></i>
            </div>
            <div class="stat-card gradient-cyan">
              <div class="stat-label">完成状态</div>
              <div class="stat-value stat-small">{{ getCompletionStatus(studyProgress.finish_progress) }}</div>
              <i class="el-icon-circle-check stat-icon"></i>
            </div>
          </div>
          <!-- LC_DYNAMIC_END -->

          <!-- LC_DYNAMIC_START: list_todo_reminders -->
          <el-card class="section-card todo-card" shadow="never"
                   data-lc-type="list" data-lc-table="lc_pxb" data-lc-desc="关键待办提醒">
            <div class="section-header">
              <i class="fa-solid fa-bell section-icon"></i>
              <span class="section-title">关键待办提醒</span>
            </div>
            <div class="todo-grid">
              <div class="todo-item">
                <span class="todo-label">报名截止日期：</span>
                <span class="todo-value">{{ pxbInfo.pxb_sign_end_date }}</span>
              </div>
              <div class="todo-item">
                <span class="todo-label">培训开始倒计时：</span>
                <span class="todo-value">{{ countdownDays }} 天</span>
              </div>
              <div class="todo-item">
                <span class="todo-label">结业考试时间：</span>
                <span class="todo-value">{{ examInfo.kssj || '暂无' }}</span>
              </div>
              <div class="todo-item">
                <span class="todo-label">未完成课程数：</span>
                <span class="todo-value">{{ unfinishedCount }} 门</span>
              </div>
            </div>
          </el-card>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>

      <!-- 课程学习页签 -->
      <el-tab-pane label="课程学习" name="course">
        <div class="tab-content" v-loading="loading">
          <!-- 必修课列表 -->
          <!-- LC_DYNAMIC_START: table_lc_kc_required -->
          <el-card class="section-card" shadow="never"
                   data-lc-type="table" data-lc-table="lc_kc" data-lc-desc="必修课列表">
            <div class="section-header">
              <i class="fa-solid fa-book-open section-icon"></i>
              <span class="section-title">必修课列表</span>
            </div>
            <el-table
              :data="requiredCourseList"
              highlight-current-row
              style="width: 100%"
              row-key="id"
            >
              <el-table-column label="课程名称" min-width="180">
                <template #default="{ row }">
                  <el-link type="primary" @click="goCourseDetail(row)">{{ row.title }}</el-link>
                </template>
              </el-table-column>
              <el-table-column prop="category_id" label="课程分类" min-width="120">
                <template #default="{ row }">{{ getCategoryName(row.category_id) }}</template>
              </el-table-column>
              <el-table-column prop="duration" label="课程学时" min-width="100" />
              <el-table-column prop="status" label="学习状态" min-width="110">
                <template #default="{ row }">
                  <el-tag :type="getStatusTagType(row.status)">{{ getStatusText(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="完成进度" min-width="180">
                <template #default="{ row }">
                  <el-progress :percentage="row.learn_progress" :stroke-width="12" :color="getProgressColor(row.learn_progress)" />
                </template>
              </el-table-column>
              <el-table-column prop="last_study_time" label="上次学习时间" min-width="160" />
              <el-table-column label="开始学习" min-width="120" fixed="right">
                <template #default="{ row }">
                  <el-button
                    type="primary"
                    size="small"
                    :disabled="row.learn_progress >= 100"
                    @click="handleStudyClick(row)"
                  >
                    {{ row.learn_progress === 0 ? '开始学习' : '继续学习' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
          <!-- LC_DYNAMIC_END -->

          <!-- 选修课列表 -->
          <!-- LC_DYNAMIC_START: table_lc_kc_elective -->
          <el-card class="section-card" shadow="never"
                   data-lc-type="table" data-lc-table="lc_kc" data-lc-desc="选修课列表">
            <div class="section-header">
              <i class="fa-solid fa-book section-icon"></i>
              <span class="section-title">选修课列表</span>
            </div>
            <el-table
              :data="electiveCourseList"
              highlight-current-row
              style="width: 100%"
              row-key="id"
            >
              <el-table-column label="课程名称" min-width="180">
                <template #default="{ row }">
                  <el-link type="primary" @click="goCourseDetail(row)">{{ row.title }}</el-link>
                </template>
              </el-table-column>
              <el-table-column prop="category_id" label="课程分类" min-width="120">
                <template #default="{ row }">{{ getCategoryName(row.category_id) }}</template>
              </el-table-column>
              <el-table-column prop="duration" label="课程学时" min-width="100" />
              <el-table-column prop="status" label="学习状态" min-width="110">
                <template #default="{ row }">
                  <el-tag :type="getStatusTagType(row.status)">{{ getStatusText(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="完成进度" min-width="180">
                <template #default="{ row }">
                  <el-progress :percentage="row.learn_progress" :stroke-width="12" :color="getProgressColor(row.learn_progress)" />
                </template>
              </el-table-column>
              <el-table-column prop="last_study_time" label="上次学习时间" min-width="160" />
              <el-table-column label="开始学习" min-width="120" fixed="right">
                <template #default="{ row }">
                  <el-button
                    type="primary"
                    size="small"
                    :disabled="row.learn_progress >= 100"
                    @click="handleStudyClick(row)"
                  >
                    {{ row.learn_progress === 0 ? '开始学习' : '继续学习' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>

      <!-- 结业考试页签 -->
      <el-tab-pane label="结业考试" name="exam">
        <div class="tab-content" v-loading="loading">
          <!-- LC_DYNAMIC_START: form_lc_kcgl_exam -->
          <el-card class="section-card" shadow="never"
                   data-lc-type="form" data-lc-table="lc_kcgl" data-lc-desc="结业考试信息展示">
            <div class="section-header">
              <i class="fa-solid fa-file-circle-check section-icon"></i>
              <span class="section-title">结业考试信息</span>
            </div>
            <template v-if="hasExam">
              <el-descriptions :column="3" border class="loose-descriptions">
                <el-descriptions-item label="考场名称">{{ examInfo.title }}</el-descriptions-item>
                <el-descriptions-item label="考试开始时间">{{ examInfo.kssj }}</el-descriptions-item>
                <el-descriptions-item label="考试结束时间">{{ examInfo.jssj }}</el-descriptions-item>
                <el-descriptions-item label="考试时长">{{ examInfo.kssc }} 分钟</el-descriptions-item>
                <el-descriptions-item label="考试状态">{{ examStatusText }}</el-descriptions-item>
                <el-descriptions-item label="已参加次数">{{ examInfo.cjcs }} 次</el-descriptions-item>
                <el-descriptions-item label="考试成绩">{{ examInfo.score }} 分</el-descriptions-item>
                <el-descriptions-item label="是否通过">{{ examPassed ? '通过' : '未通过' }}</el-descriptions-item>
              </el-descriptions>
              <div class="exam-actions">
                <el-button type="primary" :disabled="!canEnterExam" @click="enterExam">进入考试</el-button>
                <el-button @click="showScoreDetail">查看成绩</el-button>
              </div>
            </template>
            <template v-else>
              <el-empty description="暂无结业考试" />
            </template>
          </el-card>
          <!-- LC_DYNAMIC_END -->

          <!-- LC_DYNAMIC_START: list_exam_notice -->
          <el-card class="section-card notice-card" shadow="never"
                   data-lc-type="list" data-lc-desc="考试须知说明">
            <div class="section-header">
              <i class="fa-solid fa-circle-info section-icon"></i>
              <span class="section-title">考试须知</span>
            </div>
            <div class="notice-content">
              <p><strong>考试要求：</strong>请在规定时间内完成答题，考试过程中请勿切屏，切屏超过3次将自动交卷。</p>
              <p><strong>允许提交次数：</strong>{{ examInfo.cjcs }} 次，请在有效次数内完成考试。</p>
              <p><strong>成绩合格标准：</strong>达到 {{ examInfo.jgfz }} 分即为通过。</p>
            </div>
          </el-card>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 培训班详情弹窗 -->
    <el-dialog v-model="dialogVisiblePxb" title="培训班完整详情" width="800px" destroy-on-close @close="handleDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_pxb_detail -->
      <div data-lc-type="form" data-lc-table="lc_pxb" data-lc-desc="培训班完整详情弹窗">
        <el-descriptions :column="2" border class="loose-descriptions">
          <el-descriptions-item label="培训班名称">{{ pxbInfo.title }}</el-descriptions-item>
          <el-descriptions-item label="培训班编号">{{ pxbInfo.pxb_code }}</el-descriptions-item>
          <el-descriptions-item label="培训分类">{{ getCategoryName(pxbInfo.category_id) }}</el-descriptions-item>
          <el-descriptions-item label="培训方式">{{ pxbInfo.pxb_mode }}</el-descriptions-item>
          <el-descriptions-item label="培训开始日期">{{ pxbInfo.pxb_start_date }}</el-descriptions-item>
          <el-descriptions-item label="培训结束日期">{{ pxbInfo.pxb_end_date }}</el-descriptions-item>
          <el-descriptions-item label="报名开始日期">{{ pxbInfo.pxb_sign_start_date || '--' }}</el-descriptions-item>
          <el-descriptions-item label="报名截止日期">{{ pxbInfo.pxb_sign_end_date || '--' }}</el-descriptions-item>
          <el-descriptions-item label="培训学时">{{ pxbInfo.pxb_duration }} 学时</el-descriptions-item>
          <el-descriptions-item label="人数上限">{{ pxbInfo.pxb_max_students }} 人</el-descriptions-item>
          <el-descriptions-item label="培训地点">{{ pxbInfo.pxb_location }}</el-descriptions-item>
          <el-descriptions-item label="培训讲师">{{ pxbInfo.pxb_teacher }}</el-descriptions-item>
          <el-descriptions-item label="负责人">{{ pxbInfo.pxb_owner_user }}</el-descriptions-item>
          <el-descriptions-item label="所属部门">{{ pxbInfo.pxb_dept || '--' }}</el-descriptions-item>
          <el-descriptions-item label="培训标签">{{ pxbInfo.pxb_tags.join('、') }}</el-descriptions-item>
          <el-descriptions-item label="报名方式">{{ pxbInfo.pxb_sign_mode }}</el-descriptions-item>
          <el-descriptions-item label="考核方式">{{ pxbInfo.pxb_exam_mode }}</el-descriptions-item>
          <el-descriptions-item label="发放证书">{{ pxbInfo.pxb_certificate ? '是' : '否' }}</el-descriptions-item>
          <el-descriptions-item label="允许回看">{{ pxbInfo.pxb_allow_replay ? '是' : '否' }}</el-descriptions-item>
          <el-descriptions-item label="是否启用">{{ pxbInfo.pxb_enabled ? '是' : '否' }}</el-descriptions-item>
          <el-descriptions-item label="是否公开">{{ pxbInfo.pxb_public ? '是' : '否' }}</el-descriptions-item>
          <el-descriptions-item label="排序号">{{ pxbInfo.pxb_sort }}</el-descriptions-item>
          <el-descriptions-item label="培训内容" :span="2">{{ pxbInfo.pxb_content }}</el-descriptions-item>
          <el-descriptions-item label="培训简介" :span="2">{{ pxbInfo.summary }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>

    <!-- 课程学习播放弹窗 -->
    <el-dialog v-model="dialogVisibleStudy" :title="`课程学习 - ${currentCourse ? currentCourse.title : ''}`" width="700px" destroy-on-close @close="handleDialogClose">
      <div class="video-container">
        <video controls autoplay style="width:100%; height:380px;" :src="studyVideoUrl"></video>
      </div>
      <div class="dialog-actions">
        <el-button @click="dialogVisibleStudy = false">关闭</el-button>
        <el-button type="success" @click="finishStudy">完成学习</el-button>
      </div>
    </el-dialog>

    <!-- 课程回看弹窗 -->
    <el-dialog v-model="dialogVisibleReplay" :title="`课程回看 - ${currentCourse ? currentCourse.title : ''}`" width="700px" destroy-on-close @close="handleDialogClose">
      <div class="video-container">
        <video controls style="width:100%; height:380px;" :src="studyVideoUrl"></video>
      </div>
      <div class="dialog-actions">
        <el-button @click="dialogVisibleReplay = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 考试入口弹窗 -->
    <el-dialog v-model="dialogVisibleExam" title="进入考试" width="500px" destroy-on-close @close="handleDialogClose">
      <el-alert type="info" :closable="false" show-icon>
        <template #title>
          您即将进入「{{ examInfo.title }}」在线考试答题页。
        </template>
        考试时长 {{ examInfo.kssc }} 分钟，请确认时间后开始。
      </el-alert>
      <div class="dialog-actions">
        <el-button @click="dialogVisibleExam = false">取消</el-button>
        <el-button type="primary" @click="startExam">开始答题</el-button>
      </div>
    </el-dialog>

    <!-- 成绩详情弹窗 -->
    <el-dialog v-model="dialogVisibleScore" title="考试成绩详情" width="500px" destroy-on-close @close="handleDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_kskcfp_score -->
      <div data-lc-type="form" data-lc-table="lc_kskcfp" data-lc-desc="考试成绩详情">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="考场名称">{{ examInfo.title }}</el-descriptions-item>
          <el-descriptions-item label="考试成绩">{{ examInfo.score }} 分</el-descriptions-item>
          <el-descriptions-item label="及格分数">{{ examInfo.jgfz }} 分</el-descriptions-item>
          <el-descriptions-item label="是否通过">{{ examPassed ? '通过' : '未通过' }}</el-descriptions-item>
          <el-descriptions-item label="已参加次数">{{ examInfo.cjcs }} 次</el-descriptions-item>
        </el-descriptions>
      </div>
      <!-- LC_DYNAMIC_END -->
      <div class="dialog-actions">
        <el-button @click="dialogVisibleScore = false">关闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const router = useRouter();
const templateDetailPage = '/app/detail';
const loading = ref(false);
const activeTab = ref('info');

// 培训班基本信息（lc_pxb 字段）
const pxbInfo = reactive({
  id: 101,
  title: '2026年新员工入职培训班',
  pxb_code: 'PX2026001',
  category_id: 1,
  pxb_mode: '线上直播',
  pxb_start_date: '2026-09-01',
  pxb_end_date: '2026-09-30',
  pxb_sign_start_date: '2026-08-15',
  pxb_sign_end_date: '2026-08-28',
  pxb_duration: 40,
  pxb_max_students: 120,
  pxb_location: '在线学习平台',
  pxb_teacher: '张老师',
  pxb_owner_user: 1001,
  pxb_dept: '人力资源部',
  pxb_tags: ['新员工', '入职', '企业文化'],
  pxb_sign_mode: '自主报名',
  pxb_exam_mode: '在线考试',
  pxb_certificate: true,
  pxb_allow_replay: true,
  pxb_enabled: true,
  pxb_public: true,
  pxb_sort: 1,
  pxb_content: '本次培训班旨在帮助新员工快速了解公司制度、企业文化及岗位技能，通过系统化课程和结业考试检验学习成果。',
  summary: '新员工入职培训，涵盖公司介绍、规章制度、岗位技能等内容。'
});

// 学习进度（lc_pxbfp 字段）
const studyProgress = reactive({
  total_course_count: 8,
  finished_course_count: 6,
  finish_progress: 75,
  last_study_time: '2026-08-22 14:30',
  category_id: 1
});

// 结业考试信息（lc_kcgl / lc_kskcfp 字段）
const examInfo = reactive({
  id: 201,
  title: '2026新员工结业考试',
  kssj: '2026-09-15 09:00',
  jssj: '2026-09-15 11:00',
  kssc: 120,
  cjcs: 3,
  score: 88,
  jgfz: 60,
  sfqy: true
});

const hasExam = computed(() => !!examInfo.title);
const examPassed = computed(() => (examInfo.score || 0) >= (examInfo.jgfz || 0));
const examStatusText = computed(() => {
  const now = new Date();
  const start = new Date(examInfo.kssj);
  const end = new Date(examInfo.jssj);
  if (now < start) return '未开始';
  if (now > end) return '已结束';
  return '进行中';
});
const canEnterExam = computed(() => examStatusText.value === '进行中');
const countdownDays = computed(() => {
  const now = new Date();
  const start = new Date(pxbInfo.pxb_start_date);
  const diff = Math.ceil((start - now) / (1000 * 60 * 60 * 24));
  return diff > 0 ? diff : 0;
});
const unfinishedCount = computed(() => studyProgress.total_course_count - studyProgress.finished_course_count);

// 分类选项
const categoryOptions = ref([
  { id: 1, name: '新员工培训' },
  { id: 2, name: '岗位技能' },
  { id: 3, name: '管理能力' },
  { id: 4, name: '职业素养' },
  { id: 5, name: '技术专题' }
]);

const getCategoryName = (categoryId) => {
  const found = categoryOptions.value.find(item => item.id === categoryId);
  return found ? found.name : '未分类';
};

const getCompletionStatus = (progress) => {
  if (progress >= 100) return '已完成';
  if (progress > 0) return '进行中';
  return '未开始';
};

// 课程列表原始数据（字段取自 lc_kc / lc_kcfp）
const courseListAll = ref([
  { id: 1, title: '公司文化与价值观', category_id: 1, duration: 3, status: 2, learn_progress: 100, last_study_time: '2026-08-20 10:00', course_type: '必修' },
  { id: 2, title: '员工手册解读', category_id: 1, duration: 2, status: 2, learn_progress: 100, last_study_time: '2026-08-21 11:30', course_type: '必修' },
  { id: 3, title: '信息安全意识培训', category_id: 1, duration: 2, status: 1, learn_progress: 50, last_study_time: '2026-08-22 14:30', course_type: '必修' },
  { id: 4, title: '岗位技能基础', category_id: 2, duration: 6, status: 0, learn_progress: 0, last_study_time: '--', course_type: '必修' },
  { id: 5, title: '职场沟通技巧', category_id: 4, duration: 4, status: 1, learn_progress: 60, last_study_time: '2026-08-22 09:15', course_type: '必修' },
  { id: 6, title: '时间管理方法', category_id: 4, duration: 3, status: 2, learn_progress: 100, last_study_time: '2026-08-19 16:00', course_type: '必修' },
  { id: 7, title: '项目管理入门', category_id: 3, duration: 5, status: 0, learn_progress: 0, last_study_time: '--', course_type: '选修' },
  { id: 8, title: '数据分析基础', category_id: 5, duration: 5, status: 1, learn_progress: 40, last_study_time: '2026-08-18 13:45', course_type: '选修' }
]);

const requiredCourseList = computed(() => courseListAll.value.filter(course => course.course_type === '必修'));
const electiveCourseList = computed(() => courseListAll.value.filter(course => course.course_type === '选修'));

// 弹窗状态
const dialogVisiblePxb = ref(false);
const dialogVisibleStudy = ref(false);
const dialogVisibleReplay = ref(false);
const dialogVisibleExam = ref(false);
const dialogVisibleScore = ref(false);
const currentCourse = ref(null);

const studyVideoUrl = 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_1mb.mp4';

// 方法
const switchTab = (tabName) => {
  activeTab.value = tabName;
};

const handleTabChange = () => {
  loadData();
};

const openPxbDetail = () => {
  dialogVisiblePxb.value = true;
};

const handleStudyClick = (row) => {
  currentCourse.value = row;
  if (row.learn_progress >= 100) {
    ElMessage.info('该课程已完成，可进行回看');
    return;
  }
  dialogVisibleStudy.value = true;
};

const finishStudy = () => {
  if (currentCourse.value) {
    currentCourse.value.learn_progress = 100;
    currentCourse.value.status = 2;
    currentCourse.value.last_study_time = '2026-08-23 10:00';
    ElMessage.success('学习完成，进度已更新');
  }
  dialogVisibleStudy.value = false;
  loadData();
};

const goCourseDetail = (row) => {
  router.push({
    path: templateDetailPage,
    query: { id: row.id, mode: 'view', noLayout: '1' }
  });
};

const enterExam = () => {
  if (!canEnterExam.value) {
    ElMessage.warning('当前不在考试时间范围内');
    return;
  }
  dialogVisibleExam.value = true;
};

const startExam = () => {
  dialogVisibleExam.value = false;
  ElMessageBox.alert(`即将跳转到「${examInfo.title}」在线考试答题页`, '进入考试', {
    confirmButtonText: '知道了',
    type: 'info'
  }).then(() => {
    router.push({
      path: templateDetailPage,
      query: { id: examInfo.id, mode: 'exam', noLayout: '1' }
    });
  });
};

const showScoreDetail = () => {
  dialogVisibleScore.value = true;
};

const getStatusText = (status) => {
  switch (status) {
    case 0: return '未开始';
    case 1: return '学习中';
    case 2: return '已完成';
    default: return '未知';
  }
};

const getStatusTagType = (status) => {
  switch (status) {
    case 0: return 'info';
    case 1: return 'warning';
    case 2: return 'success';
    default: return 'info';
  }
};

const getProgressColor = (progress) => {
  if (progress >= 100) return '#67c23a';
  if (progress > 0) return '#409eff';
  return '#c0c4cc';
};

const handleDialogClose = () => {
  loadData();
};

const loadData = () => {
  loading.value = true;
  setTimeout(() => {
    // 模拟重新加载数据
    loading.value = false;
  }, 300);
};

onMounted(() => {
  nextTick(() => {
    loadData();
  });
});
</script>

<style scoped>
.workbench-container {
  height: 100%;
  padding: 24px;
  box-sizing: border-box;
  background: #f5f7fa;
  overflow: hidden;
}

.workbench-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.workbench-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.workbench-tabs :deep(.el-tab-pane) {
  height: 100%;
}

.tab-content {
  height: 100%;
  overflow-y: auto;
  padding: 16px 8px;
  box-sizing: border-box;
  scrollbar-width: thin;
}

.section-card,
.todo-card,
.notice-card {
  margin-bottom: 20px;
  border-radius: 8px;
  padding: 16px;
}

.section-header {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
  background: linear-gradient(90deg, #f0f7ff 0%, #ffffff 100%);
}

.section-icon {
  margin-right: 8px;
  color: #409eff;
  font-size: 18px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  flex: 1;
}

.section-actions {
  display: flex;
  gap: 8px;
}

.loose-descriptions :deep(.el-descriptions__label) {
  width: 140px;
  font-weight: 500;
}

.loose-descriptions :deep(.el-descriptions__content) {
  padding: 12px 16px;
  line-height: 1.8;
}

.stats-row {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-bottom: 20px;
}

.stat-card {
  flex: 1 1 200px;
  min-width: 180px;
  padding: 20px;
  border-radius: 10px;
  color: #fff;
  position: relative;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.gradient-blue { background: linear-gradient(135deg, #409eff, #2b6cb0); }
.gradient-green { background: linear-gradient(135deg, #67c23a, #3e8e2f); }
.gradient-orange { background: linear-gradient(135deg, #ff8c42, #d96c1f); }
.gradient-purple { background: linear-gradient(135deg, #9b59b6, #6c3483); }
.gradient-cyan { background: linear-gradient(135deg, #00bcd4, #00838f); }

.stat-label {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 8px;
}

.stat-small {
  font-size: 20px;
}

.stat-icon {
  position: absolute;
  right: 16px;
  bottom: 16px;
  font-size: 40px;
  opacity: 0.3;
}

.todo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 16px;
}

.todo-item {
  display: flex;
  align-items: center;
  padding: 12px;
  background: #f8f9fb;
  border-radius: 6px;
  border-left: 4px solid #409eff;
}

.todo-label {
  font-weight: 500;
  color: #606266;
  margin-right: 8px;
}

.todo-value {
  color: #303133;
  font-weight: 600;
}

.notice-content {
  padding: 8px 4px;
  line-height: 2;
  color: #606266;
}

.notice-content p {
  margin: 8px 0;
}

.exam-actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
}

.video-container {
  background: #000;
  border-radius: 6px;
  overflow: hidden;
}

.dialog-actions {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>