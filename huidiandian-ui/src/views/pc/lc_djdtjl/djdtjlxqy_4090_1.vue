<template>
  <title>答卷大题记录详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,答卷大题记录,大题评分,阅卷管理">
  <meta name="description" content="答卷大题记录详情页，用于维护单条大题记录并聚合展示该大题下的答卷试题记录，支持手动评分、阅卷评语及关联数据管理。">
  <div class="app-container">
    <!-- 页签布局 -->
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 页签一：大题记录信息 -->
      <el-tab-pane label="大题记录信息" name="info">
        <!-- LC_DYNAMIC_START: form_lc_djdtjl -->
        <el-form
          ref="mainFormRef"
          :model="mainForm"
          :rules="mainRules"
          label-width="120px"
          class="main-form"
          data-lc-type="form"
          data-lc-table="lc_djdtjl"
          data-lc-desc="答卷大题记录信息表单"
        >
          <!-- 分组：基础信息 -->
          <el-collapse v-model="activeCollapse" class="group-collapse">
            <el-collapse-item name="baseInfo">
              <template #title>
                <div class="group-title">
                  <i class="el-icon-info group-icon"></i>
                  <span>基础信息</span>
                  <i class="el-icon-arrow-down group-arrow"></i>
                </div>
              </template>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="答卷ID" prop="title">
                    <el-link type="primary" @click="handleOpenAnswerRecord">{{ mainForm.title }}</el-link>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="大题ID" prop="dtid">
                    <el-link type="primary" @click="handleOpenQuestion">{{ mainForm.dtid }}</el-link>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="大题名称" prop="dtmc">
                    <el-input v-model="mainForm.dtmc" placeholder="请输入大题名称" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="大题类型" prop="category_id">
                    <el-select v-model="mainForm.category_id" placeholder="请选择大题类型" style="width: 100%">
                      <el-option label="分类1" value="1" />
                      <el-option label="分类2" value="2" />
                      <el-option label="单选题" value="3" />
                      <el-option label="多选题" value="4" />
                      <el-option label="判断题" value="5" />
                      <el-option label="填空题" value="6" />
                      <el-option label="简答题" value="7" />
                      <el-option label="综合题" value="8" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="大题序号" prop="dtpx">
                    <el-input-number v-model="mainForm.dtpx" :min="1" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="满分" prop="mrfz">
                    <el-input-number v-model="mainForm.mrfz" :min="0" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="得分" prop="dtdf">
                    <el-input-number v-model="mainForm.dtdf" :min="0" :max="mainForm.mrfz" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-collapse-item>

            <!-- 分组：答题与阅卷信息 -->
            <el-collapse-item name="answerInfo">
              <template #title>
                <div class="group-title">
                  <i class="el-icon-edit-outline group-icon"></i>
                  <span>答题与阅卷信息</span>
                  <i class="el-icon-arrow-down group-arrow"></i>
                </div>
              </template>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="答题状态" prop="dtzt">
                    <el-select v-model="mainForm.dtzt" placeholder="请选择答题状态" style="width: 100%">
                      <el-option label="未答" value="0" />
                      <el-option label="已答" value="1" />
                      <el-option label="待批改" value="2" />
                      <el-option label="已批改" value="3" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="阅卷人" prop="yjr">
                    <el-select v-model="mainForm.yjr" placeholder="请选择阅卷人" style="width: 100%">
                      <el-option label="张老师" value="1001" />
                      <el-option label="李老师" value="1002" />
                      <el-option label="王老师" value="1003" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="阅卷状态" prop="yjzt">
                    <el-select v-model="mainForm.yjzt" placeholder="请选择阅卷状态" style="width: 100%">
                      <el-option label="待阅" value="0" />
                      <el-option label="阅卷中" value="1" />
                      <el-option label="已阅" value="2" />
                      <el-option label="复核中" value="3" />
                      <el-option label="已复核" value="4" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="阅卷时间" prop="yjsj">
                    <el-date-picker v-model="mainForm.yjsj" type="date" value-format="yyyy-MM-dd" placeholder="选择日期" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="阅卷评语" prop="yjpy">
                    <el-input v-model="mainForm.yjpy" type="textarea" :rows="3" placeholder="请输入阅卷评语" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="阅卷备注" prop="yjbz">
                    <el-input v-model="mainForm.yjbz" type="textarea" :rows="3" placeholder="请输入阅卷备注" />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-collapse-item>
          </el-collapse>

          <!-- 按钮区域 -->
          <div class="form-actions">
            <el-button type="primary" @click="handleSaveMain">保存</el-button>
            <el-button type="success" @click="handleSubmitMain">提交</el-button>
            <el-button @click="handleBack">返回</el-button>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 页签二：答卷试题记录 -->
      <el-tab-pane label="答卷试题记录" name="questions">
        <!-- LC_DYNAMIC_START: query_lc_djstjl -->
        <el-form :inline="true" :model="queryParams" class="search-form" data-lc-type="query" data-lc-desc="答卷试题记录查询过滤">
          <el-form-item>
            <el-select v-model="queryParams.category_id" placeholder="请选择试题类型" clearable style="width: 160px">
              <el-option label="单选题" value="1" />
              <el-option label="多选题" value="2" />
              <el-option label="判断题" value="3" />
              <el-option label="填空题" value="4" />
              <el-option label="简答题" value="5" />
              <el-option label="综合题" value="6" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.sfzq" placeholder="请选择是否正确" clearable style="width: 160px">
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.yjzt" placeholder="请选择阅卷状态" clearable style="width: 160px">
              <el-option label="待阅" value="0" />
              <el-option label="阅卷中" value="1" />
              <el-option label="已阅" value="2" />
              <el-option label="复核中" value="3" />
              <el-option label="已复核" value="4" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮 -->
        <div class="table-toolbar">
          <el-button type="primary" icon="el-icon-plus" @click="handleAddQuestion">添加</el-button>
          <el-button type="success" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEditQuestion">修改</el-button>
          <el-button type="info" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleViewQuestion">查看</el-button>
          <el-button type="warning" icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>

        <!-- LC_DYNAMIC_START: table_lc_djstjl -->
        <el-table
          :data="questionList"
          border
          stripe
          @selection-change="handleSelectionChange"
          data-lc-type="table"
          data-lc-table="lc_djstjl"
          data-lc-desc="答卷试题记录列表"
          style="width: 100%"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="stid" label="试题ID" min-width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="handleOpenQuestionDetail(row)">{{ row.stid }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="stpx" label="试题序号" width="100" align="center" />
          <el-table-column prop="category_id" label="试题类型" width="120" align="center">
            <template #default="{ row }">
              {{ getDictLabel('question_type', row.category_id) }}
            </template>
          </el-table-column>
          <el-table-column prop="mrfz" label="满分" width="100" align="center" />
          <el-table-column prop="dtdf" label="得分" width="100" align="center" />
          <el-table-column prop="sfzq" label="是否正确" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.sfzq === '1' ? 'success' : 'danger'">
                {{ row.sfzq === '1' ? '是' : '否' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="yjzt" label="阅卷状态" width="120" align="center">
            <template #default="{ row }">
              {{ getDictLabel('mark_status', row.yjzt) }}
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页组件（模拟，可以不使用真实分页） -->
        <el-pagination
          v-if="false"
          background
          layout="total, prev, pager, next, sizes"
          :total="questionList.length"
          :page-sizes="[10, 20, 50]"
          :page-size="10"
          style="margin-top: 10px;"
        />
      </el-tab-pane>
    </el-tabs>

    <!-- 添加/修改/查看答卷试题记录弹窗 -->
    <el-dialog
      v-model="questionDialogVisible"
      :title="questionDialogTitle"
      width="600px"
      destroy-on-close
      @close="handleQuestionDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_djstjl_dialog -->
      <el-form
        ref="questionFormRef"
        :model="questionForm"
        :rules="questionRules"
        label-width="100px"
        :disabled="questionDialogMode === 'view'"
        data-lc-type="form"
        data-lc-table="lc_djstjl"
        data-lc-desc="答卷试题记录操作表单"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="试题ID" prop="stid">
              <el-input v-model="questionForm.stid" placeholder="请输入试题ID" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试题序号" prop="stpx">
              <el-input-number v-model="questionForm.stpx" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试题类型" prop="category_id">
              <el-select v-model="questionForm.category_id" placeholder="请选择试题类型" style="width: 100%">
                <el-option label="单选题" value="1" />
                <el-option label="多选题" value="2" />
                <el-option label="判断题" value="3" />
                <el-option label="填空题" value="4" />
                <el-option label="简答题" value="5" />
                <el-option label="综合题" value="6" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="满分" prop="mrfz">
              <el-input-number v-model="questionForm.mrfz" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="得分" prop="dtdf">
              <el-input-number v-model="questionForm.dtdf" :min="0" :max="questionForm.mrfz" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否正确" prop="sfzq">
              <el-radio-group v-model="questionForm.sfzq">
                <el-radio label="1">是</el-radio>
                <el-radio label="0">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="阅卷状态" prop="yjzt">
              <el-select v-model="questionForm.yjzt" placeholder="请选择阅卷状态" style="width: 100%">
                <el-option label="待阅" value="0" />
                <el-option label="阅卷中" value="1" />
                <el-option label="已阅" value="2" />
                <el-option label="复核中" value="3" />
                <el-option label="已复核" value="4" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="questionDialogVisible = false">取消</el-button>
        <el-button v-if="questionDialogMode !== 'view'" type="primary" @click="saveQuestion">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const route = useRoute();
const router = useRouter();

// 当前记录ID（从路由参数获取，若无则模拟）
const recordId = ref(route.query.id || 'DTJL001');

// 页签激活项
const activeTab = ref('info');

// 主表表单
const mainFormRef = ref(null);
const mainForm = reactive({
  title: '', // 答卷ID
  summary: '', // 备注说明（未展示）
  category_id: '', // 大题类型
  dtid: '', // 大题ID
  dtmc: '', // 大题名称
  dtpx: 1, // 大题序号
  mrfz: 0, // 满分
  dtdf: 0, // 得分
  dtzt: '', // 答题状态
  yjr: '', // 阅卷人
  yjzt: '', // 阅卷状态
  yjsj: '', // 阅卷时间
  yjpy: '', // 阅卷评语
  yjbz: '' // 阅卷备注
});

const mainRules = {
  title: [{ required: true, message: '答卷ID不能为空', trigger: 'blur' }],
  dtid: [{ required: true, message: '大题ID不能为空', trigger: 'blur' }],
  dtmc: [{ required: true, message: '大题名称不能为空', trigger: 'blur' }],
  category_id: [{ required: true, message: '大题类型不能为空', trigger: 'change' }],
  mrfz: [{ required: true, message: '满分不能为空', trigger: 'blur' }],
  dtdf: [{ required: true, message: '得分不能为空', trigger: 'blur' }],
  dtzt: [{ required: true, message: '答题状态不能为空', trigger: 'change' }],
  yjzt: [{ required: true, message: '阅卷状态不能为空', trigger: 'change' }]
};

// 折叠面板展开项
const activeCollapse = ref(['baseInfo', 'answerInfo']);

// 子表查询参数
const queryParams = reactive({
  category_id: '',
  sfzq: '',
  yjzt: ''
});

// 子表数据
const questionList = ref([]);
const selectedRows = ref([]);

// 子表弹窗
const questionDialogVisible = ref(false);
const questionDialogTitle = ref('');
const questionDialogMode = ref('add'); // add / edit / view
const questionFormRef = ref(null);
const questionForm = reactive({
  stid: '',
  stpx: 1,
  category_id: '',
  mrfz: 0,
  dtdf: 0,
  sfzq: '0',
  yjzt: '0',
  dtid: '', // 大题ID
  title: '' // 答卷ID
});

const questionRules = {
  stid: [{ required: true, message: '试题ID不能为空', trigger: 'blur' }],
  stpx: [{ required: true, message: '试题序号不能为空', trigger: 'blur' }],
  category_id: [{ required: true, message: '试题类型不能为空', trigger: 'change' }],
  mrfz: [{ required: true, message: '满分不能为空', trigger: 'blur' }],
  dtdf: [{ required: true, message: '得分不能为空', trigger: 'blur' }],
  sfzq: [{ required: true, message: '是否正确不能为空', trigger: 'change' }],
  yjzt: [{ required: true, message: '阅卷状态不能为空', trigger: 'change' }]
};

// 字典模拟
const dictMap = {
  question_type: {
    '1': '单选题',
    '2': '多选题',
    '3': '判断题',
    '4': '填空题',
    '5': '简答题',
    '6': '综合题'
  },
  mark_status: {
    '0': '待阅',
    '1': '阅卷中',
    '2': '已阅',
    '3': '复核中',
    '4': '已复核'
  }
};

function getDictLabel(type, value) {
  return dictMap[type]?.[value] || value;
}

// 加载主表详情
const loadMainDetail = () => {
  // 模拟数据
  Object.assign(mainForm, {
    title: recordId.value,
    summary: '',
    category_id: '3',
    dtid: 'DT001',
    dtmc: '单选题专项练习',
    dtpx: 1,
    mrfz: 50,
    dtdf: 42,
    dtzt: '3',
    yjr: '1001',
    yjzt: '2',
    yjsj: '2024-05-20',
    yjpy: '整体掌握较好，部分题目粗心。',
    yjbz: '重点关注选择题第3题。'
  });
};

// 加载子表列表
const loadQuestionList = () => {
  // 模拟数据，过滤条件可忽略，实际应请求后端
  const allData = [
    { id: 1, stid: 'ST001', stpx: 1, category_id: '3', mrfz: 10, dtdf: 10, sfzq: '1', yjzt: '2', dtid: 'DT001', title: recordId.value },
    { id: 2, stid: 'ST002', stpx: 2, category_id: '3', mrfz: 10, dtdf: 8, sfzq: '1', yjzt: '2', dtid: 'DT001', title: recordId.value },
    { id: 3, stid: 'ST003', stpx: 3, category_id: '3', mrfz: 10, dtdf: 6, sfzq: '0', yjzt: '2', dtid: 'DT001', title: recordId.value },
    { id: 4, stid: 'ST004', stpx: 4, category_id: '3', mrfz: 10, dtdf: 10, sfzq: '1', yjzt: '2', dtid: 'DT001', title: recordId.value },
    { id: 5, stid: 'ST005', stpx: 5, category_id: '3', mrfz: 10, dtdf: 8, sfzq: '1', yjzt: '2', dtid: 'DT001', title: recordId.value }
  ];
  // 过滤
  let filtered = allData;
  if (queryParams.category_id) {
    filtered = filtered.filter(item => item.category_id === queryParams.category_id);
  }
  if (queryParams.sfzq) {
    filtered = filtered.filter(item => item.sfzq === queryParams.sfzq);
  }
  if (queryParams.yjzt) {
    filtered = filtered.filter(item => item.yjzt === queryParams.yjzt);
  }
  questionList.value = filtered;
};

// 主表保存
const handleSaveMain = async () => {
  try {
    await mainFormRef.value.validate();
    // 模拟保存请求
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('保存成功');
    loadMainDetail();
  } catch (error) {
    console.error(error);
  }
};

// 主表提交
const handleSubmitMain = async () => {
  try {
    await mainFormRef.value.validate();
    // 模拟提交请求
    await new Promise(resolve => setTimeout(resolve, 800));
    ElMessage.success('提交成功');
    router.push('/online-exam/answer-question-record');
  } catch (error) {
    console.error(error);
  }
};

// 返回列表
const handleBack = () => {
  router.push('/online-exam/answer-question-record');
};

// 打开答卷记录详情
const handleOpenAnswerRecord = () => {
  ElMessage.info(`打开答卷记录详情：${mainForm.title}`);
  // 实际应跳转：router.push({ path: '/answer-record-detail', query: { id: mainForm.title } })
};

// 打开大题管理详情
const handleOpenQuestion = () => {
  ElMessage.info(`打开大题管理详情：${mainForm.dtid}`);
  // 实际应跳转：router.push({ path: '/question-manage-detail', query: { id: mainForm.dtid } })
};

// 子表查询
const handleQuery = () => {
  loadQuestionList();
};

// 重置查询
const resetQuery = () => {
  queryParams.category_id = '';
  queryParams.sfzq = '';
  queryParams.yjzt = '';
  loadQuestionList();
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 添加试题记录
const handleAddQuestion = () => {
  questionDialogTitle.value = '添加答卷试题记录';
  questionDialogMode.value = 'add';
  Object.assign(questionForm, {
    stid: '',
    stpx: questionList.value.length + 1,
    category_id: '',
    mrfz: 0,
    dtdf: 0,
    sfzq: '0',
    yjzt: '0',
    dtid: mainForm.dtid,
    title: mainForm.title
  });
  questionDialogVisible.value = true;
};

// 修改试题记录
const handleEditQuestion = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录');
    return;
  }
  const row = selectedRows.value[0];
  questionDialogTitle.value = '修改答卷试题记录';
  questionDialogMode.value = 'edit';
  Object.assign(questionForm, row);
  questionDialogVisible.value = true;
};

// 查看试题记录
const handleViewQuestion = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录');
    return;
  }
  const row = selectedRows.value[0];
  questionDialogTitle.value = '查看答卷试题记录';
  questionDialogMode.value = 'view';
  Object.assign(questionForm, row);
  questionDialogVisible.value = true;
};

// 保存试题记录
const saveQuestion = async () => {
  try {
    await questionFormRef.value.validate();
    // 模拟保存请求
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('保存成功');
    questionDialogVisible.value = false;
    loadQuestionList();
  } catch (error) {
    console.error(error);
  }
};

// 弹窗关闭刷新（无论何种方式关闭）
const handleQuestionDialogClose = () => {
  loadQuestionList();
};

// 导出
const handleExport = () => {
  // 模拟导出
  ElMessage.info('导出成功（模拟）');
  // 实际应调用 window.open(`/lowCode/data/lc_djstjl/export?dtid=${mainForm.dtid}`)
};

// 打开试题详情
const handleOpenQuestionDetail = (row) => {
  ElMessage.info(`打开试题详情：${row.stid}`);
  // 实际应跳转
};

onMounted(() => {
  loadMainDetail();
  loadQuestionList();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
  background: #fff;
  border-radius: 4px;
}

.main-form {
  padding: 0 10px;
}

.group-collapse {
  border: none;
}

:deep(.el-collapse-item__header) {
  background: linear-gradient(90deg, #f5f7fa 0%, #e8eef5 100%);
  border-radius: 4px;
  padding: 0 15px;
  height: 45px;
  line-height: 45px;
  margin-bottom: 10px;
  font-weight: bold;
}

:deep(.el-collapse-item__wrap) {
  background: #fafafa;
  border-radius: 4px;
  padding: 10px;
  margin-bottom: 15px;
}

.group-title {
  flex: 1;
  display: flex;
  align-items: center;
}

.group-icon {
  margin-right: 8px;
  color: #409EFF;
}

.group-arrow {
  margin-left: auto;
  font-size: 14px;
  color: #909399;
}

.form-actions {
  text-align: center;
  margin-top: 30px;
}

.search-form {
  margin-bottom: 15px;
}

.table-toolbar {
  margin-bottom: 15px;
  display: flex;
  gap: 10px;
}

.el-table {
  margin-top: 10px;
}
</style>


















































































































































































































































































































































































































































































































