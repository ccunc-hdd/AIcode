<template>
  <title>试题选项详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="试题选项,在线考试,选项管理,试题答案">
  <meta name="description" content="在线学习考试系统的试题选项详情页，用于维护选择题、判断题等客观题的选项内容、排序和正确答案标记，支持关联试题选择与查看。">

  <div class="app-container">
    <!-- LC_DYNAMIC_START: form_lc_stxx -->
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="120px"
      class="detail-form"
      data-lc-type="form"
      data-lc-table="lc_stxx"
      data-lc-desc="试题选项详情表单"
    >
      <!-- ========== 分组一：基本信息 ========== -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('basic')">
          <span class="group-icon"><i class="fa fa-info-circle"></i></span>
          <span class="group-title">基本信息</span>
          <span class="group-toggle">
            <i :class="groupState.basic ? 'fa fa-chevron-up' : 'fa fa-chevron-down'"></i>
          </span>
        </div>
        <el-collapse-transition>
          <div v-show="groupState.basic" class="group-body">
            <el-row :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_stxx_title -->
                <el-form-item label="所属试题" prop="title" data-lc-type="relate" data-lc-table="lc_stgl" data-lc-desc="所属试题关联选择">
                  <div class="relate-field-wrapper">
                    <el-input
                      v-model="selectedQuestionDisplay"
                      placeholder="请选择所属试题"
                      readonly
                      class="relate-display-input"
                    />
                    <el-button
                      type="primary"
                      plain
                      size="small"
                      class="relate-select-btn"
                      @click="openQuestionDialog"
                    >
                      <i class="fa fa-search"></i> 选择试题
                    </el-button>
                    <el-tooltip content="查看试题详情" placement="top">
                      <el-button
                        type="info"
                        circle
                        size="small"
                        class="relate-view-btn"
                        :disabled="!form.title"
                        @click="handleViewQuestion"
                      >
                        <i class="fa fa-external-link"></i>
                      </el-button>
                    </el-tooltip>
                  </div>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <el-form-item label="选项编号" prop="xxbh">
                  <el-input
                    v-model="form.xxbh"
                    placeholder="请输入选项编号"
                    clearable
                    maxlength="50"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="选项排序" prop="xxpx">
                  <el-input-number
                    v-model="form.xxpx"
                    :min="0"
                    :max="9999"
                    controls-position="right"
                    placeholder="请输入排序号"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否正确" prop="sfzq">
                  <el-switch
                    v-model="form.sfzq"
                    active-text="是"
                    inactive-text="否"
                    active-value="1"
                    inactive-value="0"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </div>
        </el-collapse-transition>
      </div>

      <!-- ========== 分组二：选项内容与备注 ========== -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('content')">
          <span class="group-icon"><i class="fa fa-file-text-o"></i></span>
          <span class="group-title">选项内容与备注</span>
          <span class="group-toggle">
            <i :class="groupState.content ? 'fa fa-chevron-up' : 'fa fa-chevron-down'"></i>
          </span>
        </div>
        <el-collapse-transition>
          <div v-show="groupState.content" class="group-body">
            <el-form-item label="选项内容" prop="xxnr">
              <el-input
                v-model="form.xxnr"
                type="textarea"
                :rows="4"
                placeholder="请输入选项内容，支持较长文本"
                resize="vertical"
                show-word-limit
                maxlength="2000"
              />
            </el-form-item>
            <el-form-item label="备注说明" prop="summary">
              <el-input
                v-model="form.summary"
                type="textarea"
                :rows="3"
                placeholder="请输入备注说明"
                resize="vertical"
                show-word-limit
                maxlength="1000"
              />
            </el-form-item>
          </div>
        </el-collapse-transition>
      </div>

      <!-- ========== 分组三：审核与操作信息 ========== -->
      <div class="form-group">
        <div class="group-header" @click="toggleGroup('audit')">
          <span class="group-icon"><i class="fa fa-clock-o"></i></span>
          <span class="group-title">审核与操作信息</span>
          <span class="group-toggle">
            <i :class="groupState.audit ? 'fa fa-chevron-up' : 'fa fa-chevron-down'"></i>
          </span>
        </div>
        <el-collapse-transition>
          <div v-show="groupState.audit" class="group-body">
            <!-- LC_DYNAMIC_START: list_auditInfo -->
            <div class="audit-info-panel" data-lc-type="list" data-lc-desc="审核与操作留痕信息">
              <el-row :gutter="16">
                <el-col :span="8">
                  <div class="info-item">
                    <span class="info-label">数据审核状态：</span>
                    <el-tag type="success" size="small">已通过</el-tag>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item">
                    <span class="info-label">创建者：</span>
                    <span class="info-value link-text" @click="handleViewUser">张明</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item">
                    <span class="info-label">创建者所在部门：</span>
                    <span class="info-value link-text" @click="handleViewDept">教务处</span>
                  </div>
                </el-col>
              </el-row>
              <el-row :gutter="16" style="margin-top: 8px">
                <el-col :span="8">
                  <div class="info-item">
                    <span class="info-label">创建者所在单位：</span>
                    <span class="info-value">某某大学</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item">
                    <span class="info-label">创建时间：</span>
                    <span class="info-value">2026-01-15 10:30:00</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item">
                    <span class="info-label">修改时间：</span>
                    <span class="info-value">2026-08-20 14:00:00</span>
                  </div>
                </el-col>
              </el-row>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-collapse-transition>
      </div>

      <!-- 操作按钮 -->
      <div class="form-actions">
        <el-button type="primary" :loading="saveLoading" @click="handleSave">
          <i class="fa fa-save"></i> 保存
        </el-button>
        <el-button @click="handleBack">
          <i class="fa fa-arrow-left"></i> 返回
        </el-button>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->

    <!-- ========== 试题选择弹窗 ========== -->
    <el-dialog
      v-model="questionDialogVisible"
      title="选择试题"
      width="800px"
      :close-on-click-modal="true"
      destroy-on-close
      @close="handleQuestionDialogClose"
    >
      <div class="question-dialog-content">
        <!-- LC_DYNAMIC_START: query_lc_stgl_select -->
        <el-form :inline="true" :model="questionQueryParams" data-lc-type="query" data-lc-desc="试题选择查询">
          <el-form-item label="试题名称">
            <el-input
              v-model="questionQueryParams.title"
              placeholder="请输入试题名称"
              clearable
              style="width: 180px"
              @keyup.enter="handleQuestionSearch"
            />
          </el-form-item>
          <el-form-item label="试题编号">
            <el-input
              v-model="questionQueryParams.stbh"
              placeholder="请输入试题编号"
              clearable
              style="width: 160px"
              @keyup.enter="handleQuestionSearch"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuestionSearch">
              <i class="fa fa-search"></i> 查询
            </el-button>
            <el-button @click="handleQuestionReset">
              <i class="fa fa-refresh"></i> 重置
            </el-button>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: table_lc_stgl_select -->
        <el-table
          :data="questionList"
          v-loading="questionLoading"
          border
          stripe
          highlight-current-row
          style="width: 100%"
          data-lc-type="table"
          data-lc-table="lc_stgl"
          data-lc-desc="试题管理列表（选择弹窗）"
          @row-click="handleQuestionRowClick"
        >
          <el-table-column prop="stbh" label="试题编号" width="120" align="center" />
          <el-table-column prop="title" label="试题名称" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="link-text" @click.stop="handleViewQuestionDetail(row)">{{ row.title }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="stlx" label="试题类型" width="100" align="center" />
          <el-table-column prop="nddj" label="难度等级" width="90" align="center" />
          <el-table-column label="操作" width="90" align="center">
            <template #default="{ row }">
              <el-button type="primary" link size="small" @click.stop="handleSelectQuestion(row)">
                选择
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <div class="question-pagination">
          <el-pagination
            v-model:current-page="questionPage.pageNum"
            v-model:page-size="questionPage.pageSize"
            :total="questionPage.total"
            layout="total, prev, pager, next"
            @current-change="loadQuestionList"
          />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const route = useRoute();
const router = useRouter();

// ==================== 表单数据 ====================
const formRef = ref(null);
const saveLoading = ref(false);

// 表单对象（字段名严格来自附录A lc_stxx表）
const form = reactive({
  id: null,
  title: null,        // 所属试题ID（关联lc_stgl主键）
  xxbh: '',           // 选项编号
  xxnr: '',           // 选项内容
  sfzq: '0',          // 是否正确（0否 1是）
  xxpx: 0,            // 选项排序
  summary: ''         // 备注说明
});

// 表单校验规则（键名与字段名一致）
const rules = reactive({
  title: [{ required: true, message: '请选择所属试题', trigger: 'change' }],
  xxbh: [
    { required: true, message: '请输入选项编号', trigger: 'blur' },
    { max: 50, message: '长度不能超过50个字符', trigger: 'blur' }
  ],
  xxnr: [
    { required: true, message: '请输入选项内容', trigger: 'blur' },
    { max: 2000, message: '长度不能超过2000个字符', trigger: 'blur' }
  ],
  xxpx: [{ type: 'number', min: 0, max: 9999, message: '请输入0-9999之间的数字', trigger: 'change' }],
  summary: [{ max: 1000, message: '长度不能超过1000个字符', trigger: 'blur' }]
});

// 分组展开/收起状态
const groupState = reactive({
  basic: true,
  content: true,
  audit: true
});

// 切换分组展开状态
const toggleGroup = (key) => {
  groupState[key] = !groupState[key];
};

// ==================== 所属试题关联数据 ====================
const selectedQuestionDisplay = ref(''); // 显示所选试题的名称和编号

// 试题选择弹窗
const questionDialogVisible = ref(false);
const questionLoading = ref(false);
const questionList = ref([]);
const questionQueryParams = reactive({
  title: '',
  stbh: ''
});
const questionPage = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
});

// 试题管理(lc_stgl)模拟数据
const mockQuestionList = [
  { id: 1, stbh: 'ST-2026-001', title: '增值税的基本税率是多少？', stlx: '单选题', nddj: '简单', category_id: 1 },
  { id: 2, stbh: 'ST-2026-002', title: '下列哪些属于企业所得税的纳税义务人？', stlx: '多选题', nddj: '中等', category_id: 2 },
  { id: 3, stbh: 'ST-2026-003', title: '会计等式"资产=负债+所有者权益"反映了什么？', stlx: '单选题', nddj: '简单', category_id: 1 },
  { id: 4, stbh: 'ST-2026-004', title: '判断：企业发生的合理的工资薪金支出准予在税前扣除。', stlx: '判断题', nddj: '简单', category_id: 3 },
  { id: 5, stbh: 'ST-2026-005', title: '简述借贷记账法的基本原理。', stlx: '简答题', nddj: '中等', category_id: 4 },
  { id: 6, stbh: 'ST-2026-006', title: '下列项目中，属于企业无形资产的有哪些？', stlx: '多选题', nddj: '较难', category_id: 2 },
  { id: 7, stbh: 'ST-2026-007', title: '现金流量表的主要作用是什么？', stlx: '单选题', nddj: '中等', category_id: 1 },
  { id: 8, stbh: 'ST-2026-008', title: '判断：资产负债表是反映企业一定会计期间经营成果的报表。', stlx: '判断题', nddj: '简单', category_id: 3 },
  { id: 9, stbh: 'ST-2026-009', title: '企业并购中商誉的确认条件有哪些？', stlx: '多选题', nddj: '较难', category_id: 2 },
  { id: 10, stbh: 'ST-2026-010', title: '简述审计证据的充分性和适当性。', stlx: '简答题', nddj: '中等', category_id: 4 },
  { id: 11, stbh: 'ST-2026-011', title: '个人所得税中综合所得包括哪些项目？', stlx: '多选题', nddj: '中等', category_id: 2 },
  { id: 12, stbh: 'ST-2026-012', title: '企业财务报表分析中偿债能力指标有哪些？', stlx: '简答题', nddj: '较难', category_id: 4 }
];

// 打开试题选择弹窗
const openQuestionDialog = () => {
  questionDialogVisible.value = true;
  questionPage.pageNum = 1;
  questionQueryParams.title = '';
  questionQueryParams.stbh = '';
  loadQuestionList();
};

// 加载试题列表
const loadQuestionList = () => {
  questionLoading.value = true;
  // 模拟API请求延迟
  setTimeout(() => {
    let filtered = [...mockQuestionList];
    if (questionQueryParams.title) {
      filtered = filtered.filter(q => q.title.includes(questionQueryParams.title));
    }
    if (questionQueryParams.stbh) {
      filtered = filtered.filter(q => q.stbh.includes(questionQueryParams.stbh));
    }
    const start = (questionPage.pageNum - 1) * questionPage.pageSize;
    const end = start + questionPage.pageSize;
    questionList.value = filtered.slice(start, end);
    questionPage.total = filtered.length;
    questionLoading.value = false;
  }, 300);
};

// 查询试题
const handleQuestionSearch = () => {
  questionPage.pageNum = 1;
  loadQuestionList();
};

// 重置查询
const handleQuestionReset = () => {
  questionQueryParams.title = '';
  questionQueryParams.stbh = '';
  questionPage.pageNum = 1;
  loadQuestionList();
};

// 选择试题行
const handleQuestionRowClick = (row) => {
  // 行点击也可选择
};

// 选择试题
const handleSelectQuestion = (row) => {
  form.title = row.id;
  selectedQuestionDisplay.value = `${row.title}（${row.stbh}）`;
  questionDialogVisible.value = false;
  ElMessage.success(`已选择试题：${row.title}`);
};

// 查看试题详情（从弹窗中点击试题名称）
const handleViewQuestionDetail = (row) => {
  // 模拟跳转到试题详情页
  router.push({
    path: '/exam/stgl/detail',
    query: { id: row.id, noLayout: 1, mode: 'view' }
  });
};

// 查看当前所选试题详情
const handleViewQuestion = () => {
  if (!form.title) {
    ElMessage.warning('请先选择所属试题');
    return;
  }
  router.push({
    path: '/exam/stgl/detail',
    query: { id: form.title, noLayout: 1, mode: 'view' }
  });
};

// 弹窗关闭时刷新
const handleQuestionDialogClose = () => {
  // 弹窗关闭时无需刷新主表单数据，但保持列表数据一致性
  // 重新加载试题选择列表（如果再次打开）
};

// ==================== 审核与操作信息中的链接跳转 ====================
const handleViewUser = () => {
  router.push({
    path: '/system/user/detail',
    query: { id: 1, noLayout: 1, mode: 'view' }
  });
};

const handleViewDept = () => {
  router.push({
    path: '/system/dept/detail',
    query: { id: 1, noLayout: 1, mode: 'view' }
  });
};

// ==================== 保存与返回 ====================
const handleSave = async () => {
  if (!formRef.value) return;

  try {
    await formRef.value.validate();
  } catch (error) {
    ElMessage.warning('请完善必填字段');
    return;
  }

  saveLoading.value = true;
  const mode = route.query.mode || 'update';
  const tableName = 'lc_stxx';

  // 模拟API请求
  setTimeout(() => {
    saveLoading.value = false;
    ElMessage.success('保存成功');
    // 保存成功后刷新详情数据
    loadDetailData();
  }, 500);
};

// 返回列表页
const handleBack = () => {
  router.push({
    path: '/exam/stxx/list',
    query: { noLayout: 1 }
  });
};

// ==================== 加载详情数据 ====================
const loadDetailData = () => {
  const id = route.query.id;
  const mode = route.query.mode || 'update';

  if (mode === 'add') {
    // 新增模式，初始化空表单
    form.id = null;
    form.title = null;
    form.xxbh = '';
    form.xxnr = '';
    form.sfzq = '0';
    form.xxpx = 0;
    form.summary = '';
    selectedQuestionDisplay.value = '';
    return;
  }

  // 模拟加载已有数据
  const mockDetailData = {
    id: Number(id) || 1,
    title: 1,           // 所属试题ID
    xxbh: 'XX-001',
    xxnr: '增值税的基本税率是13%',
    sfzq: '1',
    xxpx: 1,
    summary: '本题选项对应单选题的第一选项'
  };

  form.id = mockDetailData.id;
  form.title = mockDetailData.title;
  form.xxbh = mockDetailData.xxbh;
  form.xxnr = mockDetailData.xxnr;
  form.sfzq = mockDetailData.sfzq;
  form.xxpx = mockDetailData.xxpx;
  form.summary = mockDetailData.summary;

  // 根据试题ID获取试题名称和编号用于展示
  const question = mockQuestionList.find(q => q.id === mockDetailData.title);
  if (question) {
    selectedQuestionDisplay.value = `${question.title}（${question.stbh}）`;
  } else {
    selectedQuestionDisplay.value = '试题ID: ' + mockDetailData.title;
  }
};

// ==================== 生命周期 ====================
onMounted(() => {
  loadDetailData();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: 100vh;
}

.detail-form {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

/* ========== 分组样式 ========== */
.form-group {
  margin-bottom: 16px;
  border: 1px solid #e8ecf1;
  border-radius: 6px;
  overflow: hidden;
}

.group-header {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  cursor: pointer;
  background: linear-gradient(135deg, #f0f5ff 0%, #e6f0fa 100%);
  border-bottom: 1px solid #dce3ed;
  user-select: none;
  transition: background 0.3s ease;
}

.group-header:hover {
  background: linear-gradient(135deg, #e8f0fe 0%, #dce8f5 100%);
}

.group-icon {
  margin-right: 10px;
  color: #409eff;
  font-size: 16px;
}

.group-title {
  flex: 1;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.group-toggle {
  color: #909399;
  font-size: 14px;
  transition: transform 0.2s ease;
}

.group-body {
  padding: 18px 16px 4px;
  background: #fafbfc;
}

/* ========== 关联字段 ========== */
.relate-field-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.relate-display-input {
  flex: 1;
}

.relate-select-btn {
  flex-shrink: 0;
}

.relate-view-btn {
  flex-shrink: 0;
}

/* ========== 审核信息面板 ========== */
.audit-info-panel {
  padding: 12px 16px;
  background: #f7f9fc;
  border-radius: 4px;
  border: 1px dashed #d5dbe5;
}

.info-item {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #606266;
  line-height: 32px;
}

.info-label {
  color: #909399;
  white-space: nowrap;
}

.info-value {
  color: #303133;
}

.link-text {
  color: #409eff;
  cursor: pointer;
  text-decoration: none;
}

.link-text:hover {
  text-decoration: underline;
  color: #66b1ff;
}

/* ========== 操作按钮 ========== */
.form-actions {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #e8ecf1;
  text-align: center;
}

.form-actions .el-button {
  min-width: 100px;
  margin: 0 8px;
}

/* ========== 弹窗内容 ========== */
.question-dialog-content {
  padding: 0 4px;
}

.question-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* ========== 响应式调整 ========== */
@media (max-width: 768px) {
  .detail-form {
    padding: 12px;
  }

  .group-body {
    padding: 12px 8px 4px;
  }

  .relate-field-wrapper {
    flex-wrap: wrap;
  }

  .relate-display-input {
    min-width: 100%;
  }
}

/* 细滚动条 */
.group-body::-webkit-scrollbar {
  width: 6px;
}

.group-body::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

.group-body {
  scrollbar-width: thin;
  scrollbar-color: #c0c4cc transparent;
}
</style>


















































































































































































































































































































































































































































































































