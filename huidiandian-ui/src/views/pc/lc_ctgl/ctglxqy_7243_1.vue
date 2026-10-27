<template>
  <title>错题管理详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="错题管理,在线考试,错题本,试题解析,学习分析">
  <meta name="description" content="错题管理详情页用于查看和修改错题记录，展示关联试题、试卷、答卷信息，支持错题纠正与学习分析，帮助教师掌握学生薄弱知识点。">

  <div class="app-container">
    <!-- 分组1：错题基础信息 -->
    <div class="section-group">
      <div class="section-header" @click="toggleSection('base')">
        <span class="header-left"><i class="el-icon-document"></i> 错题基础信息</span>
        <i :class="sectionStates.base ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="sectionStates.base" class="section-content">
        <!-- LC_DYNAMIC_START: form_lc_ctgl_base -->
        <el-form :model="form" :rules="rules" ref="formRef" label-width="120px"
                 data-lc-type="form" data-lc-table="lc_ctgl" data-lc-desc="错题管理基础信息表单">
          <el-row :gutter="20">
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_lc_ctgl_ksid -->
              <el-form-item label="考生" prop="ksid" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="考生姓名关联">
                <el-select v-model="form.ksid" placeholder="请选择考生" :disabled="isView" filterable>
                  <el-option v-for="u in userOptions" :key="u.id" :label="u.nick_name || u.user_name" :value="u.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <el-form-item label="类别" prop="category_id">
                <el-select v-model="form.category_id" placeholder="请选择类别" :disabled="isView">
                  <el-option v-for="opt in categoryOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="错题时间" prop="ctsj">
                <el-date-picker v-model="form.ctsj" type="datetime" placeholder="选择错题时间" :disabled="isView"
                                style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="错误次数" prop="cwcs">
                <el-input-number v-model="form.cwcs" :min="1" :max="999" :disabled="isView" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="是否纠正" prop="sfjg">
                <el-switch v-model="form.sfjg" :disabled="isView" active-text="已纠正" inactive-text="未纠正"
                           :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="纠正时间" prop="jzsj">
                <el-date-picker v-model="form.jzsj" type="datetime" placeholder="选择纠正时间" :disabled="isView || !form.sfjg"
                                style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_lc_ctgl_sjid -->
              <el-form-item label="试卷名称" prop="sjid" data-lc-type="relate" data-lc-table="lc_sjgl" data-lc-desc="试卷名称关联">
                <el-select v-model="form.sjid" placeholder="请选择试卷" :disabled="isView" filterable>
                  <el-option v-for="p in paperOptions" :key="p.id" :label="p.title" :value="p.id" />
                </el-select>
                <el-link v-if="form.sjid" type="primary" class="field-link" @click="openRelated('paper', form.sjid)">
                  <i class="el-icon-link"></i> 查看试卷
                </el-link>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_lc_ctgl_dtid -->
              <el-form-item label="大题名称" prop="dtid" data-lc-type="relate" data-lc-table="lc_dtgl" data-lc-desc="大题名称关联">
                <el-select v-model="form.dtid" placeholder="请选择大题" :disabled="isView" filterable>
                  <el-option v-for="d in sectionOptions" :key="d.id" :label="d.title" :value="d.id" />
                </el-select>
                <el-link v-if="form.dtid" type="primary" class="field-link" @click="openRelated('section', form.dtid)">
                  <i class="el-icon-link"></i> 查看大题
                </el-link>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_lc_ctgl_stid -->
              <el-form-item label="试题名称" prop="stid" data-lc-type="relate" data-lc-table="lc_stgl" data-lc-desc="试题名称关联">
                <el-select v-model="form.stid" placeholder="请选择试题" :disabled="isView" filterable>
                  <el-option v-for="q in questionOptions" :key="q.id" :label="q.title" :value="q.id" />
                </el-select>
                <el-link v-if="form.stid" type="primary" class="field-link" @click="openRelated('question', form.stid)">
                  <i class="el-icon-link"></i> 查看试题
                </el-link>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_lc_ctgl_title -->
              <el-form-item label="答卷ID" prop="title" data-lc-type="relate" data-lc-table="lc_djjl" data-lc-desc="答卷记录关联">
                <el-select v-model="form.title" placeholder="请选择答卷" :disabled="isView" filterable>
                  <el-option v-for="a in answerOptions" :key="a.id" :label="a.title" :value="a.id" />
                </el-select>
                <el-link v-if="form.title" type="primary" class="field-link" @click="openRelated('answer', form.title)">
                  <i class="el-icon-link"></i> 查看答卷
                </el-link>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 分组2：关联试题与参考答案信息 -->
    <div class="section-group">
      <div class="section-header" @click="toggleSection('question')">
        <span class="header-left"><i class="el-icon-reading"></i> 关联试题与参考答案信息</span>
        <i :class="sectionStates.question ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="sectionStates.question" class="section-content">
        <!-- LC_DYNAMIC_START: form_lc_ctgl_question_related -->
        <div data-lc-type="form" data-lc-desc="关联试题与参考答案只读展示">
          <el-form label-width="120px" :model="relatedQuestion">
            <el-form-item label="试题内容">
              <el-input :model-value="relatedQuestion.stnr" type="textarea" :rows="4" readonly />
            </el-form-item>
            <el-form-item label="参考答案">
              <el-input :model-value="relatedQuestion.da" type="textarea" :rows="4" readonly />
            </el-form-item>
            <el-form-item label="解析">
              <el-input :model-value="relatedQuestion.jx" type="textarea" :rows="4" readonly />
            </el-form-item>
          </el-form>

          <!-- 试题选项列表 -->
          <div v-if="relatedQuestion.options && relatedQuestion.options.length" class="option-list">
            <div class="option-title"><i class="el-icon-menu"></i> 试题选项</div>
            <el-table :data="relatedQuestion.options" border stripe size="small"
                      data-lc-type="table" data-lc-table="lc_stxx" data-lc-desc="试题选项列表">
              <el-table-column prop="xxbh" label="选项编号" width="100" align="center" />
              <el-table-column prop="xxnr" label="选项内容" min-width="200" />
              <el-table-column prop="sfzq" label="是否正确" width="100" align="center">
                <template #default="{ row }">
                  <el-tag :type="row.sfzq === 1 ? 'success' : 'info'" size="small">
                    {{ row.sfzq === 1 ? '正确' : '错误' }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 分组3：错题备注与附件 -->
    <div class="section-group">
      <div class="section-header" @click="toggleSection('remark')">
        <span class="header-left"><i class="el-icon-paperclip"></i> 错题备注与附件</span>
        <i :class="sectionStates.remark ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="sectionStates.remark" class="section-content">
        <!-- LC_DYNAMIC_START: form_lc_ctgl_remark_attachment -->
        <el-form :model="form" label-width="120px" data-lc-type="form" data-lc-table="lc_ctgl" data-lc-desc="错题备注与附件表单">
          <el-form-item label="备注" prop="summary">
            <el-input v-model="form.summary" type="textarea" :rows="4" :disabled="isView" style="width:100%" />
          </el-form-item>
          <el-form-item label="附件" prop="attachment">
            <FileUpload v-model="form.attachment" :disabled="isView" />
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 分组4：系统与答卷信息 -->
    <div class="section-group">
      <div class="section-header" @click="toggleSection('system')">
        <span class="header-left"><i class="el-icon-info"></i> 系统与答卷信息</span>
        <i :class="sectionStates.system ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="toggle-icon"></i>
      </div>
      <div v-show="sectionStates.system" class="section-content">
        <!-- LC_DYNAMIC_START: form_lc_ctgl_system_info -->
        <el-form label-width="120px" :model="systemInfo" data-lc-type="form" data-lc-desc="系统与答卷信息只读展示">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="错题时间">
                <el-input :model-value="systemInfo.ctsj" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="纠正时间">
                <el-input :model-value="systemInfo.jzsj || '未纠正'" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="错误次数">
                <el-input :model-value="systemInfo.cwcs" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="答卷状态">
                <el-tag :type="answerStatusType" size="small">{{ answerStatusText }}</el-tag>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="答卷得分">
                <el-input :model-value="systemInfo.dqfz" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否纠正">
                <el-tag :type="form.sfjg === 1 ? 'success' : 'warning'" size="small">
                  {{ form.sfjg === 1 ? '已纠正' : '未纠正' }}
                </el-tag>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 底部操作按钮 -->
    <div class="footer-actions" v-if="!isView">
      <el-button type="primary" :loading="submitting" @click="submitForm">
        <i class="el-icon-check"></i> 提交
      </el-button>
      <el-button @click="cancelForm">
        <i class="el-icon-close"></i> 取消
      </el-button>
    </div>
    <div class="footer-actions" v-else>
      <el-button type="primary" @click="goBack">
        <i class="el-icon-back"></i> 返回
      </el-button>
      <el-button @click="editMode">
        <i class="el-icon-edit"></i> 编辑
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileUpload from '@/components/FileUpload';

// 路由
const route = useRoute();
const router = useRouter();

// 当前模式：view / edit / add
const formMode = ref(route.query.mode || 'view');
const isView = computed(() => formMode.value === 'view');
const id = ref(route.query.id || '');

// 表单数据（主表 lc_ctgl）
const form = reactive({
  ksid: null,
  category_id: null,
  ctsj: '',
  cwcs: 1,
  sfjg: 0,
  jzsj: '',
  sjid: null,
  dtid: null,
  stid: null,
  title: null,
  summary: '',
  attachment: ''
});

// 关联试题信息（来自 lc_stgl）
const relatedQuestion = reactive({
  stnr: '',
  da: '',
  jx: '',
  options: []
});

// 系统与答卷信息（只读展示）
const systemInfo = reactive({
  ctsj: '',
  jzsj: '',
  cwcs: '',
  dqfz: '',
  answer_category_id: null
});

// 答卷状态
const answerStatusText = computed(() => {
  const map = { 1: '待阅卷', 2: '阅卷中', 3: '已完成', 4: '已发布' };
  return map[systemInfo.answer_category_id] || '未知';
});
const answerStatusType = computed(() => {
  const map = { 1: 'warning', 2: 'primary', 3: 'success', 4: 'info' };
  return map[systemInfo.answer_category_id] || 'info';
});

// 下拉选项数据（模拟，实际应从接口获取）
const userOptions = ref([
  { id: 1001, user_name: 'zhangsan', nick_name: '张三' },
  { id: 1002, user_name: 'lisi', nick_name: '李四' },
  { id: 1003, user_name: 'wangwu', nick_name: '王五' }
]);
const categoryOptions = ref([
  { id: 1, name: '概念混淆' },
  { id: 2, name: '计算错误' },
  { id: 3, name: '审题不清' },
  { id: 4, name: '记忆遗忘' }
]);
const paperOptions = ref([
  { id: 2001, title: '2026年期中考试数学试卷' },
  { id: 2002, title: '2026年期末考试数学试卷' },
  { id: 2003, title: '2026年模拟考试语文试卷' }
]);
const sectionOptions = ref([
  { id: 3001, title: '一、选择题' },
  { id: 3002, title: '二、填空题' },
  { id: 3003, title: '三、解答题' }
]);
const questionOptions = ref([
  { id: 4001, title: '第1题：二次函数顶点坐标求解' },
  { id: 4002, title: '第2题：一元二次方程根的判别' },
  { id: 4003, title: '第3题：三角函数基本关系' },
  { id: 4004, title: '第4题：阅读理解-中心思想' }
]);
const answerOptions = ref([
  { id: 5001, title: '答卷-张三-2026期中数学' },
  { id: 5002, title: '答卷-李四-2026期中数学' },
  { id: 5003, title: '答卷-王五-2026期末数学' }
]);

// 表单校验规则
const rules = {
  ksid: [{ required: true, message: '请选择考生', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择类别', trigger: 'change' }],
  ctsj: [{ required: true, message: '请选择错题时间', trigger: 'change' }],
  cwcs: [{ required: true, message: '请输入错误次数', trigger: 'blur' }],
  sjid: [{ required: true, message: '请选择试卷', trigger: 'change' }],
  dtid: [{ required: true, message: '请选择大题', trigger: 'change' }],
  stid: [{ required: true, message: '请选择试题', trigger: 'change' }],
  title: [{ required: true, message: '请选择答卷', trigger: 'change' }]
};

// 分组展开状态
const sectionStates = reactive({
  base: true,
  question: true,
  remark: true,
  system: true
});

// 切换分组展开/收起
const toggleSection = (key) => {
  sectionStates[key] = !sectionStates[key];
};

// 提交状态
const submitting = ref(false);

// 模拟加载详情数据
const loadDetail = async () => {
  // 模拟接口请求：GET /lowCode/data/lc_ctgl/{id}
  // 实际项目中替换为真实 API 调用
  if (id.value) {
    // 模拟数据填充
    form.ksid = 1001;
    form.category_id = 1;
    form.ctsj = '2026-05-10 09:30:00';
    form.cwcs = 2;
    form.sfjg = 0;
    form.jzsj = '';
    form.sjid = 2001;
    form.dtid = 3001;
    form.stid = 4001;
    form.title = 5001;
    form.summary = '二次函数顶点坐标公式记忆混淆，需要加强练习。';
    form.attachment = '';

    // 关联试题信息
    relatedQuestion.stnr = '已知二次函数 y = x² + 2x - 3，求其顶点坐标。';
    relatedQuestion.da = '顶点坐标为 (-1, -4)。';
    relatedQuestion.jx = '将一般式配方为 y = (x+1)² - 4，顶点坐标为 (-1, -4)。';
    relatedQuestion.options = [
      { xxbh: 'A', xxnr: '(-1, -4)', sfzq: 1 },
      { xxbh: 'B', xxnr: '(1, 4)', sfzq: 0 },
      { xxbh: 'C', xxnr: '(-1, 4)', sfzq: 0 },
      { xxbh: 'D', xxnr: '(1, -4)', sfzq: 0 }
    ];

    // 系统与答卷信息
    systemInfo.ctsj = form.ctsj;
    systemInfo.jzsj = form.jzsj;
    systemInfo.cwcs = form.cwcs;
    systemInfo.dqfz = 85;
    systemInfo.answer_category_id = 3;
  }
};

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    submitting.value = true;
    try {
      // 模拟提交：POST /lowCode/data/lc_ctgl 或 PUT /lowCode/data/lc_ctgl/{id}
      // 实际项目中替换为真实 API 调用
      await new Promise(resolve => setTimeout(resolve, 500));
      ElMessage.success('保存成功');
      // 刷新数据
      await loadDetail();
      // 如果有父页面，通知刷新列表
      if (formMode.value === 'update' || formMode.value === 'add') {
        formMode.value = 'view';
        isView.value = true;
      }
    } catch (e) {
      ElMessage.error('保存失败');
    } finally {
      submitting.value = false;
    }
  });
};

// 取消操作
const cancelForm = () => {
  ElMessageBox.confirm('确定要放弃修改吗？', '提示', { type: 'warning' })
    .then(() => {
      // 放弃修改，重新加载数据
      loadDetail();
      formMode.value = 'view';
      ElMessage.info('已取消修改');
    })
    .catch(() => {});
};

// 返回列表
const goBack = () => {
  router.push({ path: '/online-exam/error-management', query: { noLayout: 1 } });
};

// 进入编辑模式
const editMode = () => {
  formMode.value = 'edit';
  isView.value = false;
};

// 打开关联模块详情页
const openRelated = (type, relatedId) => {
  const pathMap = {
    question: '/online-exam/question-detail',
    paper: '/online-exam/paper-detail',
    section: '/online-exam/section-detail',
    answer: '/online-exam/answer-detail'
  };
  const path = pathMap[type];
  if (path) {
    router.push({ path, query: { id: relatedId, noLayout: 1 } }).catch(() => {
      // 路由不存在时降级提示
      ElMessage.info(`打开${type === 'question' ? '试题' : type === 'paper' ? '试卷' : type === 'section' ? '大题' : '答卷'}详情：ID ${relatedId}`);
    });
  }
};

// 表单引用
const formRef = ref(null);

onMounted(() => {
  loadDetail();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 80px);
}

.section-group {
  margin-bottom: 20px;
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  background: #fff;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 20px;
  cursor: pointer;
  background: linear-gradient(135deg, #e8f0fe 0%, #f0f5ff 100%);
  border-bottom: 1px solid #d9e8fc;
  user-select: none;
}

.header-left {
  display: flex;
  align-items: center;
  font-weight: 600;
  font-size: 15px;
  color: #2c3e50;
}

.header-left i {
  margin-right: 8px;
  color: #409eff;
  font-size: 18px;
}

.toggle-icon {
  font-size: 18px;
  color: #606266;
  transition: transform 0.3s;
}

.section-content {
  padding: 20px;
}

.field-link {
  margin-left: 8px;
  font-size: 13px;
}

.option-list {
  margin-top: 20px;
  border-top: 1px dashed #e4e7ed;
  padding-top: 16px;
}

.option-title {
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
  font-size: 14px;
}

.option-title i {
  margin-right: 6px;
  color: #409eff;
}

.footer-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  padding: 20px 0;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.footer-actions .el-button {
  min-width: 100px;
}

/* 滚动条美化 */
.section-content::-webkit-scrollbar {
  width: 6px;
}

.section-content::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}
</style>


















































































































































































































































































































































































































































































































