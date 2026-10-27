<template>
  <title>学员在线考试答题工作台 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,答题工作台,考试管理,答题卡,在线学习">
  <meta name="description" content="学员在线考试答题工作台，提供考场信息展示、倒计时、答题卡导航、试题作答、标记、交卷和防作弊处理功能，聚合在线考试管理多个模块数据与业务。">

  <div class="exam-workbench">
    <!-- LC_DYNAMIC_START: metrics_exam_header -->
    <div class="exam-header" data-lc-type="metrics" data-lc-desc="考试信息头部统计区">
      <div class="header-row first-row">
        <div class="header-left">
          <div class="exam-room-name">
            <i class="el-icon-school"></i>
            <span>考场名称：{{ examRoomInfo.title }}</span>
          </div>
          <div class="exam-paper-name">
            <i class="el-icon-document"></i>
            <span>试卷名称：{{ examPaperInfo.title }}</span>
          </div>
        </div>
        <div class="header-right">
          <el-button class="countdown-btn" :class="{ 'countdown-warning': remainingSeconds < 300 }" size="large">
            <i class="el-icon-time"></i>
            {{ formatCountdown(remainingSeconds) }}
          </el-button>
          <el-button type="danger" size="large" @click="handleSubmitConfirm" :loading="submitting">
            <i class="el-icon-upload"></i>
            答完交卷
          </el-button>
        </div>
      </div>
      <div class="header-row stats-row">
        <span class="stat-item" @click="jumpToFirstUnanswered">
          <span class="stat-label">总分</span>
          <span class="stat-value">{{ examPaperInfo.zjfs }}分</span>
        </span>
        <span class="stat-item" @click="jumpToFirstUnanswered">
          <span class="stat-label">已答题数</span>
          <span class="stat-value stat-answered">{{ answeredCount }}题</span>
        </span>
        <span class="stat-item" @click="jumpToFirstUnanswered">
          <span class="stat-label">未答题数</span>
          <span class="stat-value stat-unanswered">{{ unansweredCount }}题</span>
        </span>
        <span class="stat-item" @click="jumpToFirstMarked">
          <span class="stat-label">标记题目数</span>
          <span class="stat-value stat-marked">{{ markedCount }}题</span>
        </span>
        <span class="stat-item">
          <span class="stat-label">切屏违规次数</span>
          <span class="stat-value" :class="{ 'stat-danger': examAssignInfo.qps > 0 }">{{ examAssignInfo.qps }}次</span>
        </span>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <div class="exam-body">
      <!-- LC_DYNAMIC_START: list_answer_sheet -->
      <div class="answer-sheet-panel" data-lc-type="list" data-lc-desc="答题卡导航区">
        <div class="panel-title">
          <i class="el-icon-s-grid"></i>
          <span>答题卡</span>
        </div>
        <div class="answer-sheet-content" ref="answerSheetRef">
          <div v-for="(section, secIdx) in examSections" :key="secIdx" class="section-group">
            <div class="section-header">
              <span class="section-title">{{ section.title }}（{{ section.startNum }}-{{ section.endNum }}题）</span>
              <span class="section-type-badge">{{ getSectionTypeLabel(section.category_id) }}</span>
            </div>
            <div class="question-grid">
              <div
                v-for="q in section.questions"
                :key="q.globalIndex"
                class="question-block"
                :class="getQuestionBlockClass(q)"
                @click="switchToQuestion(q.globalIndex)"
              >
                <span>{{ q.globalIndex }}</span>
                <span v-if="q.marked" class="mark-indicator">★</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- LC_DYNAMIC_START: form_exam_question -->
      <div class="question-panel" data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="试题展示与作答区">
        <div class="question-top-bar">
          <div class="question-header-row">
            <div class="question-title">{{ currentSectionTitle }}</div>
            <div class="question-actions">
              <el-button @click="prevQuestion" :disabled="currentIndex === 0" size="small">
                <i class="el-icon-arrow-left"></i> 上一题
              </el-button>
              <el-button @click="nextQuestion" :disabled="currentIndex === totalQuestions - 1" size="small">
                下一题 <i class="el-icon-arrow-right"></i>
              </el-button>
              <el-button type="warning" plain @click="clearAnswer" size="small">
                <i class="el-icon-delete"></i> 清除答案
              </el-button>
              <el-button
                :type="currentQuestion.marked ? 'warning' : 'default'"
                :plain="!currentQuestion.marked"
                @click="toggleMark"
                size="small"
              >
                <i :class="currentQuestion.marked ? 'el-icon-star-on' : 'el-icon-star-off'"></i>
                {{ currentQuestion.marked ? '取消标记' : '标记' }}
              </el-button>
            </div>
          </div>
          <div class="question-summary">{{ currentSectionSummary }}</div>
        </div>

        <div class="question-content-area" ref="questionAreaRef">
          <div class="question-stem-wrapper">
            <div class="question-stem" v-html="currentQuestion.stnr"></div>
          </div>

          <!-- 单选题 -->
          <div v-if="currentQuestion.stlx === 'single_choice'" class="options-container">
            <el-radio-group v-model="currentQuestion.yhd" @change="onAnswerChange" class="option-group">
              <el-radio
                v-for="opt in sortedOptions(currentQuestion)"
                :key="opt.xxbh"
                :value="opt.xxbh"
                class="option-item"
              >
                <span class="option-badge">{{ opt.xxbh }}</span>
                <span class="option-text">{{ opt.xxnr }}</span>
              </el-radio>
            </el-radio-group>
          </div>

          <!-- 多选题 -->
          <div v-if="currentQuestion.stlx === 'multiple_choice'" class="options-container">
            <el-checkbox-group v-model="currentQuestion.yhdArray" @change="onAnswerChange" class="option-group">
              <el-checkbox
                v-for="opt in sortedOptions(currentQuestion)"
                :key="opt.xxbh"
                :value="opt.xxbh"
                class="option-item"
              >
                <span class="option-badge">{{ opt.xxbh }}</span>
                <span class="option-text">{{ opt.xxnr }}</span>
              </el-checkbox>
            </el-checkbox-group>
          </div>

          <!-- 判断题 -->
          <div v-if="currentQuestion.stlx === 'true_false'" class="options-container">
            <el-radio-group v-model="currentQuestion.yhd" @change="onAnswerChange" class="option-group">
              <el-radio
                v-for="opt in sortedOptions(currentQuestion)"
                :key="opt.xxbh"
                :value="opt.xxbh"
                class="option-item"
              >
                <span class="option-badge">{{ opt.xxbh }}</span>
                <span class="option-text">{{ opt.xxnr }}</span>
              </el-radio>
            </el-radio-group>
          </div>

          <!-- 填空题 -->
          <div v-if="currentQuestion.stlx === 'fill_blank'" class="fill-blank-container">
            <el-input
              v-for="(blank, blankIdx) in getBlankCount(currentQuestion)"
              :key="blankIdx"
              v-model="currentQuestion.fillAnswers[blankIdx]"
              :placeholder="'填空' + (blankIdx + 1)"
              @input="onAnswerChange"
              class="fill-input"
            />
          </div>

          <!-- 主观题 -->
          <div v-if="currentQuestion.stlx === 'subjective'" class="subjective-container">
            <el-input
              v-model="currentQuestion.stnr_answer"
              type="textarea"
              :rows="6"
              class="subjective-input"
              placeholder="请输入您的答案..."
              @input="onAnswerChange"
            />
          </div>

          <!-- 解析展示 -->
          <div v-if="showAnalysis && currentQuestion.jx" class="analysis-section">
            <div class="analysis-title">解析：</div>
            <div class="analysis-content" v-html="currentQuestion.jx"></div>
          </div>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>
  </div>

  <!-- 交卷确认弹窗 -->
  <el-dialog
    v-model="submitDialogVisible"
    title="交卷确认"
    width="420px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    @close="handleSubmitDialogClose"
    destroy-on-close
  >
    <div class="submit-confirm-content">
      <div class="confirm-icon">
        <i class="el-icon-warning"></i>
      </div>
      <p class="confirm-text">确认提交答卷？交卷后将无法修改作答内容。</p>
      <div class="confirm-stats">
        <div class="confirm-stat-row">
          <span class="confirm-stat-label">未答题数：</span>
          <span class="confirm-stat-value unanswered-clickable" @click="jumpToFirstUnanswered">{{ unansweredCount }} 题</span>
        </div>
        <div class="confirm-stat-row">
          <span class="confirm-stat-label">标记题数：</span>
          <span class="confirm-stat-value marked-clickable" @click="jumpToFirstMarked">{{ markedCount }} 题</span>
        </div>
        <div class="confirm-stat-row">
          <span class="confirm-stat-label">已答题数：</span>
          <span class="confirm-stat-value">{{ answeredCount }} 题</span>
        </div>
      </div>
      <div class="confirm-warning" v-if="unansweredCount > 0">
        <i class="el-icon-info"></i> 仍有未作答题目，请确认是否直接交卷。
      </div>
    </div>
    <template #footer>
      <el-button @click="submitDialogVisible = false">继续答题</el-button>
      <el-button type="danger" @click="handleSubmit" :loading="submitting">确认交卷</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const router = useRouter();

// ==================== 考场信息（lc_kcgl） ====================
const examRoomInfo = reactive({
  title: '',
  kcbh: '',
  kssj: '',
  jssj: '',
  kssc: 0,
  jgfz: 0,
  zgfz: 0,
  sfjk: 1,
  sfxsda: 0
});

// ==================== 试卷信息（lc_sjgl） ====================
const examPaperInfo = reactive({
  title: '',
  zjfs: 0,
  jgx: 0,
  kssc: 0,
  sfjs: 1,
  sfxads: 0
});

// ==================== 考场分配信息（lc_kskcfp） ====================
const examAssignInfo = reactive({
  qps: 0,
  ydsl: 0,
  ztsl: 0,
  dqdf: 0,
  jkzt: '',
  submit_flag: 0,
  submit_time: '',
  answer_duration: 0,
  jrsj: '',
  lksj: '',
  lkcs: 0,
  ycbs: 0,
  bz: '',
  room_id: '',
  score: 0,
  absent_flag: 0,
  violation_flag: 0
});

// ==================== 答题状态 ====================
const currentIndex = ref(0);
const remainingSeconds = ref(0);
const submitting = ref(false);
const submitDialogVisible = ref(false);
const answerSheetRef = ref(null);
const questionAreaRef = ref(null);
let countdownTimer = null;
let blurHandlerAttached = false;
const MAX_QP = 3;

// ==================== 试卷结构（动态加载） ====================
const examSections = reactive([]);
const sjId = ref('');
const djId = ref('');

// 题型映射：字典ID/中文名 → 前端英文类型
const mapQuestionType = (stlx, typeName) => {
  const s = String(stlx || '');
  const n = String(typeName || '');
  if (s === '单选题' || n === '单选题' || s === '349362199824830464' || s === '349363979983917056') return 'single_choice';
  if (s === '多选题' || n === '多选题' || s === '349362199833219072' || s === '349363979992305664') return 'multiple_choice';
  if (s === '判断题' || n === '判断题' || s === '349362199841607680' || s === '349363980000694272') return 'true_false';
  if (s === '填空题' || n === '填空题' || s === '349362199849996288' || s === '349363980013277184') return 'fill_blank';
  if (s === '简答题' || n === '简答题' || s === '综合题' || n === '综合题' || s === '349362199858384896' || s === '349362199866773504' || s === '349363980021665792' || s === '349363980030054400') return 'subjective';
  return 'single_choice';
};

const buildExamSections = (rows) => {
  const sectionMap = new Map();
  const order = [];
  rows.forEach(row => {
    const dtId = row.dt_id;
    if (!sectionMap.has(dtId)) {
      sectionMap.set(dtId, {
        title: row.dt_name || '',
        summary: row.dt_summary || '',
        category_id: mapQuestionType(row.dt_category_id, row.dt_type_name),
        dtbh: row.dtbh,
        mrfz: row.mrfz,
        tmsl: row.tmsl,
        dtpx: row.dtpx,
        startNum: 0,
        endNum: 0,
        questions: []
      });
      order.push(dtId);
    }
    const section = sectionMap.get(dtId);
    const stId = row.st_id;
    let q = section.questions.find(x => x.stid === stId);
    if (!q) {
      q = {
        stid: stId,
        dt_id: dtId,
        xh: row.dts_xh,
        globalIndex: 0,
        title: '',
        stlx: mapQuestionType(row.stlx, row.st_type_name),
        nddj: row.nddj,
        sjfs: row.sjfs,
        stnr: row.stnr || '',
        jx: row.jx || '',
        options: [],
        yhd: '', yhdArray: [], xxda: '', sfzq: 0, dtdf: 0, yhsj: 0,
        marked: false, answered: false, stnr_answer: '', fillAnswers: []
      };
      if (q.stlx === 'fill_blank') {
        const answers = String(row.da || '').split('|').filter(Boolean);
        q.fillAnswers = new Array(answers.length > 0 ? answers.length : 1).fill('');
      }
      section.questions.push(q);
    }
    if (row.xx_id) {
      q.options.push({ xxbh: row.xxbh, xxnr: row.xxnr, sfzq: row.sfzq, xxpx: row.xxpx });
    }
  });
  let idx = 0;
  order.forEach(dtId => {
    const section = sectionMap.get(dtId);
    section.startNum = idx + 1;
    section.questions.forEach(q => { q.globalIndex = ++idx; });
    section.endNum = idx;
  });
  return order.map(dtId => sectionMap.get(dtId));
};

// ==================== 计算属性 ====================
const allQuestions = computed(() => {
  const result = [];
  examSections.forEach(section => {
    section.questions.forEach(q => {
      result.push(q);
    });
  });
  return result;
});

const totalQuestions = computed(() => allQuestions.value.length);

const currentQuestion = computed(() => allQuestions.value[currentIndex.value] || allQuestions.value[0] || {});

const currentSection = computed(() => {
  return examSections.find(section => section.questions.some(q => q.globalIndex === currentQuestion.value.globalIndex)) || examSections[0];
});

const currentSectionTitle = computed(() => currentSection.value?.title || '');

const currentSectionSummary = computed(() => currentSection.value?.summary || '');

const answeredCount = computed(() => {
  return allQuestions.value.filter(q => q.answered).length;
});

const unansweredCount = computed(() => {
  return totalQuestions.value - answeredCount.value;
});

const markedCount = computed(() => {
  return allQuestions.value.filter(q => q.marked).length;
});

const showAnalysis = computed(() => {
  return examRoomInfo.sfxsda === 1 || examPaperInfo.sfxads === 1;
});

// ==================== 方法 ====================
const formatCountdown = (seconds) => {
  if (!seconds || seconds < 0) seconds = 0;
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = seconds % 60;
  return [h, m, s].map(n => String(n).padStart(2, '0')).join(':');
};

const getSectionTypeLabel = (categoryId) => {
  const map = {
    'single_choice': '单选题',
    'multiple_choice': '多选题',
    'true_false': '判断题',
    'fill_blank': '填空题',
    'subjective': '问答题'
  };
  return map[categoryId] || categoryId;
};

const getQuestionTypeLabel = (stlx) => {
  const map = {
    'single_choice': '单选题',
    'multiple_choice': '多选题',
    'true_false': '判断题',
    'fill_blank': '填空题',
    'subjective': '问答题'
  };
  return map[stlx] || stlx;
};

const sortedOptions = (question) => {
  if (!question || !question.options) return [];
  return [...question.options].sort((a, b) => (a.xxpx || 0) - (b.xxpx || 0));
};

const getQuestionBlockClass = (q) => {
  const classes = [];
  if (q.marked) classes.push('block-marked');
  else if (q.answered) classes.push('block-answered');
  else classes.push('block-unanswered');
  if (q.globalIndex === currentQuestion.value.globalIndex) classes.push('block-current');
  return classes.join(' ');
};

const switchToQuestion = (globalIndex) => {
  const idx = allQuestions.value.findIndex(q => q.globalIndex === globalIndex);
  if (idx !== -1) {
    currentIndex.value = idx;
    scrollQuestionIntoView();
  }
};

const scrollQuestionIntoView = () => {
  nextTick(() => {
    if (questionAreaRef.value) {
      questionAreaRef.value.scrollTop = 0;
    }
  });
};

const prevQuestion = () => {
  if (currentIndex.value > 0) {
    currentIndex.value--;
    scrollQuestionIntoView();
  }
};

const nextQuestion = () => {
  if (currentIndex.value < totalQuestions.value - 1) {
    currentIndex.value++;
    scrollQuestionIntoView();
  }
};

const onAnswerChange = () => {
  const q = currentQuestion.value;
  if (!q || !q.stlx) return;
  if (q.stlx === 'multiple_choice') {
    if (q.yhdArray && q.yhdArray.length > 0) {
      q.yhd = q.yhdArray.join(',');
      q.answered = true;
    } else {
      q.yhd = '';
      q.answered = false;
    }
  } else if (q.stlx === 'fill_blank') {
    const hasValue = q.fillAnswers?.some(ans => ans && ans.trim() !== '');
    q.answered = hasValue;
    if (hasValue) {
      q.yhd = q.fillAnswers.join('|');
    } else {
      q.yhd = '';
    }
  } else if (q.stlx === 'subjective') {
    q.answered = !!(q.stnr_answer && q.stnr_answer.trim());
    q.yhd = q.stnr_answer || '';
  } else {
    q.answered = !!(q.yhd && q.yhd !== '');
  }
  updateAnsweredCount();
};

const updateAnsweredCount = () => {
  examAssignInfo.ydsl = answeredCount.value;
  examAssignInfo.ztsl = totalQuestions.value;
};

const clearAnswer = () => {
  const q = currentQuestion.value;
  if (!q || !q.stlx) return;
  q.yhd = '';
  q.yhdArray = [];
  q.xxda = '';
  q.sfzq = 0;
  q.dtdf = 0;
  q.answered = false;
  q.stnr_answer = '';
  if (q.stlx === 'fill_blank') {
    q.fillAnswers = q.fillAnswers.map(() => '');
  }
  updateAnsweredCount();
  ElMessage.info('已清除当前试题答案');
};

const toggleMark = () => {
  const q = currentQuestion.value;
  if (!q || !q.stlx) return;
  q.marked = !q.marked;
  ElMessage.success(q.marked ? '已标记' : '已取消标记');
};

const jumpToFirstUnanswered = () => {
  submitDialogVisible.value = false;
  const firstUnanswered = allQuestions.value.find(q => !q.answered);
  if (firstUnanswered) {
    switchToQuestion(firstUnanswered.globalIndex);
  } else {
    ElMessage.success('所有题目均已作答');
  }
};

const jumpToFirstMarked = () => {
  submitDialogVisible.value = false;
  const firstMarked = allQuestions.value.find(q => q.marked);
  if (firstMarked) {
    switchToQuestion(firstMarked.globalIndex);
  } else {
    ElMessage.info('暂无标记题目');
  }
};

const handleSubmitConfirm = () => {
  submitDialogVisible.value = true;
};

const handleSubmitDialogClose = () => {
  updateAnsweredCount();
};

const handleSubmit = () => {
  submitting.value = true;
  setTimeout(() => {
    submitting.value = false;
    submitDialogVisible.value = false;
    examAssignInfo.submit_flag = 1;
    examAssignInfo.submit_time = new Date().toLocaleString();
    examAssignInfo.jkzt = 'submitted';
    examAssignInfo.answer_duration = examPaperInfo.kssc * 60 - remainingSeconds.value;

    let totalScore = 0;
    allQuestions.value.forEach(q => {
      if (q.stlx === 'single_choice' || q.stlx === 'true_false') {
        if (q.answered && q.sfzq === 1) {
          totalScore += q.dtdf || q.sjfs;
        }
      } else if (q.stlx === 'multiple_choice') {
        if (q.answered && q.sfzq === 1) {
          totalScore += q.dtdf || q.sjfs;
        }
      }
    });
    examAssignInfo.dqdf = totalScore;
    examAssignInfo.score = totalScore;
    examAssignInfo.ydsl = answeredCount.value;
    examAssignInfo.ztsl = totalQuestions.value;

    ElMessage.success('交卷成功！');
    setTimeout(() => {
      router.push({ path: '/dynamic/lc_djjl/djjlxqy_7524_0', query: { id: djId.value } }).catch(() => {});
    }, 800);
  }, 1200);
};

const handleCountdownEnd = () => {
  ElMessageBox.alert('考试时间已到，系统将自动交卷。', '时间到', {
    confirmButtonText: '确定',
    type: 'warning',
    callback: () => {
      examAssignInfo.jkzt = 'timeout_submit';
      handleSubmit();
    }
  });
};

const startCountdown = () => {
  if (countdownTimer) {
    clearInterval(countdownTimer);
  }
  countdownTimer = setInterval(() => {
    if (remainingSeconds.value > 0) {
      remainingSeconds.value--;
      if (remainingSeconds.value === 0) {
        clearInterval(countdownTimer);
        handleCountdownEnd();
      }
    }
  }, 1000);
};

const handleBlur = () => {
  if (examAssignInfo.submit_flag === 1) return;
  examAssignInfo.qps += 1;
  if (examAssignInfo.qps >= MAX_QP) {
    ElMessageBox.alert(
      `切屏次数已达${MAX_QP}次，超过设定阈值，系统将强制交卷。`,
      '防作弊警告',
      {
        confirmButtonText: '确定',
        type: 'error',
        callback: () => {
          examAssignInfo.violation_flag = 1;
          handleSubmit();
        }
      }
    );
  } else {
    ElMessage.warning(`检测到切屏行为！第${examAssignInfo.qps}次，超过${MAX_QP}次将强制交卷。`);
  }
};

const handleCopyPaste = (e) => {
  if (examAssignInfo.submit_flag !== 1) {
    e.preventDefault();
    ElMessage.warning('考试过程中禁止复制粘贴');
  }
};

const getBlankCount = (question) => {
  if (question.fillAnswers && question.fillAnswers.length > 0) {
    return question.fillAnswers.length;
  }
  return 1;
};

// ==================== 数据加载 ====================
const applyAnswerRecords = (records) => {
  const qMap = new Map();
  allQuestions.value.forEach(q => qMap.set(String(q.stid), q));
  records.forEach(rec => {
    const q = qMap.get(String(rec.stid));
    if (!q) return;
    q.sfzq = rec.sfzq;
    q.dtdf = rec.dtdf;
    q.yhsj = rec.yhsj;
    const stlx = q.stlx;
    const yhd = String(rec.yhd || '');
    const stnr = String(rec.stnr || '');
    if (stlx === 'multiple_choice') {
      q.yhdArray = yhd ? yhd.split(',').filter(Boolean) : [];
      q.yhd = yhd;
      q.answered = q.yhdArray.length > 0;
    } else if (stlx === 'fill_blank') {
      const parts = stnr ? stnr.split('|') : [];
      if (parts.length > 0) {
        q.fillAnswers = parts;
      }
      q.yhd = stnr;
      q.answered = parts.some(p => p && p.trim() !== '');
    } else if (stlx === 'subjective') {
      q.stnr_answer = stnr;
      q.yhd = stnr;
      q.answered = !!(stnr && stnr.trim());
    } else {
      q.yhd = yhd;
      q.answered = !!yhd;
    }
  });
  updateAnsweredCount();
};

const loadExamData = async () => {
  try {
    const query = router.currentRoute.value.query || {};
    const kcid = query.kcid || query.room_id || query.roomId || '';
    let ksid = query.ksid || query.user_id || query.userId || '';
    if (!ksid) {
      try {
        const infoRes = await request({ url: '/getInfo', method: 'get' });
        if (infoRes && infoRes.user) {
          ksid = infoRes.user.userId;
        }
      } catch (e) {
        // 忽略，继续以空考生ID查询
      }
    }
    // 1. 考试信息聚合
    const infoRes = await request({
      url: '/api/lc/data-service/xyzxksdtgzt_576_0_exam_info',
      method: 'post',
      data: { kcid, ksid }
    });
    const infoList = infoRes && infoRes.code === 200 ? (Array.isArray(infoRes.data) ? infoRes.data : [infoRes.data]) : [];
    const infoData = infoList[0] || null;
    if (infoData) {
      examRoomInfo.title = infoData.kc_name || '';
      examRoomInfo.kcbh = infoData.kcbh || '';
      examRoomInfo.kssj = infoData.kc_kssj || '';
      examRoomInfo.jssj = infoData.kc_jssj || '';
      examRoomInfo.kssc = infoData.kc_kssc || 0;
      examRoomInfo.jgfz = infoData.kc_jgfz || 0;
      examRoomInfo.zgfz = infoData.kc_zgfz || 0;
      examRoomInfo.sfxsda = infoData.kc_sfxsda || 0;
      examPaperInfo.title = infoData.sj_name || '';
      examPaperInfo.zjfs = infoData.zjfs || 0;
      examPaperInfo.jgx = infoData.jgx || 0;
      examPaperInfo.kssc = infoData.sj_kssc || 0;
      examPaperInfo.sfjs = infoData.sfjs || 1;
      examPaperInfo.sfxads = infoData.sfxads || 0;
      examAssignInfo.qps = infoData.qps || 0;
      examAssignInfo.ydsl = infoData.ydsl || 0;
      examAssignInfo.ztsl = infoData.ztsl || 0;
      examAssignInfo.dqdf = infoData.dqdf || 0;
      examAssignInfo.jkzt = infoData.jkzt || '';
      examAssignInfo.submit_flag = infoData.submit_flag || 0;
      examAssignInfo.submit_time = infoData.submit_time || '';
      examAssignInfo.answer_duration = infoData.answer_duration || 0;
      examAssignInfo.jrsj = infoData.jrsj || '';
      examAssignInfo.lksj = infoData.lksj || '';
      examAssignInfo.lkcs = infoData.lkcs || 0;
      examAssignInfo.ycbs = infoData.ycbs || 0;
      examAssignInfo.bz = infoData.bz || '';
      examAssignInfo.room_id = infoData.room_id || '';
      examAssignInfo.score = infoData.score || 0;
      examAssignInfo.absent_flag = infoData.absent_flag || 0;
      examAssignInfo.violation_flag = infoData.violation_flag || 0;
      djId.value = infoData.dj_id || '';
      sjId.value = infoData.sj_id || '';
    }
    // 2. 试卷结构
    if (sjId.value) {
      const structRes = await request({
        url: '/api/lc/data-service/xyzxksdtgzt_576_0_paper_structure',
        method: 'post',
        data: { sj_id: sjId.value }
      });
      const rows = structRes && structRes.code === 200 && Array.isArray(structRes.data) ? structRes.data : [];
      examSections.length = 0;
      buildExamSections(rows).forEach(s => examSections.push(s));
    }
    // 3. 答卷试题记录回显
    if (djId.value) {
      const ansRes = await request({
        url: '/api/lc/data-service/xyzxksdtgzt_576_0_answer_records',
        method: 'post',
        data: { dj_id: djId.value }
      });
      const records = ansRes && ansRes.code === 200 && Array.isArray(ansRes.data) ? ansRes.data : [];
      applyAnswerRecords(records);
    }
    // 4. 倒计时
    const durationMin = Number(examPaperInfo.kssc || examRoomInfo.kssc || 0);
    remainingSeconds.value = durationMin * 60;
    updateAnsweredCount();
    startCountdown();
  } catch (e) {
    ElMessage.error('试卷加载失败，请刷新重试');
  }
};

// ==================== 生命周期 ====================
onMounted(() => {
  window.addEventListener('blur', handleBlur);
  document.addEventListener('copy', handleCopyPaste);
  document.addEventListener('paste', handleCopyPaste);
  document.addEventListener('cut', handleCopyPaste);
  blurHandlerAttached = true;
  loadExamData();
});

onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer);
  }
  if (blurHandlerAttached) {
    window.removeEventListener('blur', handleBlur);
    document.removeEventListener('copy', handleCopyPaste);
    document.removeEventListener('paste', handleCopyPaste);
    document.removeEventListener('cut', handleCopyPaste);
  }
});

</script>

<style scoped>
.exam-workbench {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f0f2f5;
  overflow: hidden;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

/* ========== 顶部考试信息区 ========== */
.exam-header {
  flex-shrink: 0;
  background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
  color: #fff;
  padding: 12px 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.header-row.first-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.header-left {
  display: flex;
  gap: 24px;
  align-items: center;
  flex-wrap: wrap;
}

.exam-room-name,
.exam-paper-name {
  font-size: 16px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 6px;
}

.exam-room-name i,
.exam-paper-name i {
  font-size: 18px;
  opacity: 0.85;
}

.header-right {
  display: flex;
  gap: 12px;
  align-items: center;
}

.countdown-btn {
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.4);
  color: #fff;
  font-size: 20px;
  font-weight: bold;
  padding: 12px 20px;
  border-radius: 6px;
}

.countdown-btn.countdown-warning {
  background: rgba(255, 77, 79, 0.7);
  border-color: #ff4d4f;
  animation: pulse 1s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

.header-row.stats-row {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  padding: 6px 0 2px;
  border-top: 1px solid rgba(255, 255, 255, 0.15);
  padding-top: 10px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  cursor: pointer;
  transition: opacity 0.2s;
}

.stat-item:hover {
  opacity: 0.8;
}

.stat-label {
  color: rgba(255, 255, 255, 0.75);
}

.stat-value {
  font-weight: 600;
  font-size: 14px;
}

.stat-answered { color: #40a9ff; }
.stat-unanswered { color: #ffccc7; }
.stat-marked { color: #ffa940; }
.stat-danger { color: #ff4d4f; font-weight: 700; }

/* ========== 主体区域 ========== */
.exam-body {
  flex: 1;
  display: flex;
  gap: 12px;
  padding: 12px;
  overflow: hidden;
  min-height: 0;
}

/* ========== 左侧答题卡 ========== */
.answer-sheet-panel {
  width: 25%;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  font-size: 15px;
  font-weight: 600;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;
  flex-shrink: 0;
}

.panel-title i {
  font-size: 18px;
  color: #2a5298;
}

.answer-sheet-content {
  flex: 1;
  overflow-y: auto;
  padding: 12px 16px;
  scrollbar-width: thin;
  scrollbar-color: #ccc #f5f5f5;
}

.answer-sheet-content::-webkit-scrollbar {
  width: 6px;
}

.answer-sheet-content::-webkit-scrollbar-track {
  background: #f5f5f5;
}

.answer-sheet-content::-webkit-scrollbar-thumb {
  background: #ccc;
  border-radius: 3px;
}

.section-group {
  margin-bottom: 18px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px dashed #e8e8e8;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.section-type-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  background: #e6f4ff;
  color: #2a5298;
}

.question-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
}

.question-block {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
  user-select: none;
  border: 2px solid transparent;
}

.block-unanswered {
  background: #f0f0f0;
  color: #666;
}

.block-answered {
  background: #d6e4ff;
  color: #2a5298;
}

.block-marked {
  background: #fff3e0;
  color: #e65100;
}

.block-current {
  border-color: #ff4d4f;
  box-shadow: 0 0 8px rgba(255, 77, 79, 0.4);
  transform: scale(1.05);
}

.question-block:hover {
  transform: scale(1.08);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}

.mark-indicator {
  position: absolute;
  top: -6px;
  right: -6px;
  font-size: 12px;
  color: #e65100;
}

/* ========== 右侧试题展示 ========== */
.question-panel {
  width: 75%;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.question-top-bar {
  display: flex;
  flex-direction: column;
  padding: 12px 20px;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;
  flex-shrink: 0;
  gap: 6px;
}

.question-header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.question-title {
  font-size: 16px;
  font-weight: 600;
  color: #2a5298;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.question-actions {
  display: flex;
  gap: 8px;
  flex-wrap: nowrap;
  align-items: center;
}

.question-summary {
  font-size: 13px;
  color: #888;
  line-height: 1.5;
  text-align: left;
}

.question-content-area {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
  scrollbar-width: thin;
  scrollbar-color: #ccc #f5f5f5;
}

.question-content-area::-webkit-scrollbar {
  width: 6px;
}

.question-content-area::-webkit-scrollbar-track {
  background: #f5f5f5;
}

.question-content-area::-webkit-scrollbar-thumb {
  background: #ccc;
  border-radius: 3px;
}

.question-stem-wrapper {
  margin-bottom: 20px;
}

.question-stem {
  font-size: 15px;
  line-height: 1.8;
  color: #333;
  text-align: left;
}

.question-stem :deep(p) {
  margin: 0;
  text-align: left;
}

/* 选项样式 */
.options-container {
  margin-top: 12px;
}

.option-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.option-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 6px;
  background: #fafafa;
  transition: all 0.2s;
  text-align: left;
  margin: 0 !important;
  height: auto !important;
  width: 100%;
  border: 1px solid #f0f0f0;
}

.option-item:hover {
  background: #f0f5ff;
  border-color: #c5d9f8;
}

.option-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #e6f4ff;
  color: #2a5298;
  font-weight: 600;
  font-size: 14px;
  flex-shrink: 0;
}

.option-text {
  font-size: 14px;
  color: #333;
  text-align: left;
  flex: 1;
}

.fill-blank-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 12px;
}

.fill-input {
  width: 100%;
}

.subjective-container {
  margin-top: 12px;
}

.subjective-input :deep(.el-textarea__inner) {
  min-height: 500px;
}

.analysis-section {
  margin-top: 20px;
  padding: 14px 16px;
  background: #f9fafc;
  border-radius: 6px;
  border-left: 3px solid #2a5298;
  text-align: left;
}

.analysis-title {
  font-weight: 600;
  font-size: 14px;
  color: #2a5298;
  margin-bottom: 6px;
}

.analysis-content {
  font-size: 13px;
  color: #555;
  line-height: 1.6;
  text-align: left;
}

/* ========== 交卷确认弹窗 ========== */
.submit-confirm-content {
  text-align: center;
  padding: 8px 0;
}

.confirm-icon {
  font-size: 48px;
  color: #ffa940;
  margin-bottom: 12px;
}

.confirm-text {
  font-size: 15px;
  color: #333;
  margin-bottom: 16px;
}

.confirm-stats {
  background: #f9fafc;
  border-radius: 6px;
  padding: 14px 20px;
  margin-bottom: 14px;
  text-align: left;
}

.confirm-stat-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 0;
  font-size: 14px;
}

.confirm-stat-label {
  color: #666;
}

.confirm-stat-value {
  font-weight: 600;
  color: #333;
}

.unanswered-clickable {
  cursor: pointer;
  color: #ff4d4f;
}

.unanswered-clickable:hover {
  text-decoration: underline;
}

.marked-clickable {
  cursor: pointer;
  color: #e65100;
}

.marked-clickable:hover {
  text-decoration: underline;
}

.confirm-warning {
  font-size: 13px;
  color: #ff4d4f;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

/* ========== 响应式 ========== */
@media (max-width: 900px) {
  .answer-sheet-panel {
    width: 30%;
  }
  .question-panel {
    width: 70%;
  }
  .header-row.first-row {
    flex-direction: column;
    gap: 10px;
  }
  .header-right {
    width: 100%;
    justify-content: flex-end;
  }
  .question-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 640px) {
  .answer-sheet-panel {
    width: 35%;
  }
  .question-panel {
    width: 65%;
  }
  .question-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .question-block {
    width: 30px;
    height: 30px;
    font-size: 12px;
  }
  .header-left {
    flex-direction: column;
    gap: 6px;
    align-items: flex-start;
  }
  .question-actions {
    flex-wrap: wrap;
    gap: 4px;
  }
}
</style>