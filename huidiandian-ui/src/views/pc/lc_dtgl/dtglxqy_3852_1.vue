<template>
  <teleport to="head">
    <title>大题管理详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="在线考试,大题管理,试卷管理,组卷策略">
    <meta name="description" content="大题管理详情页，集中维护大题基本信息、关联试题与组卷策略，支持编辑、添加、选择和删除操作。">
  </teleport>

  <div class="app-container">
    <el-tabs v-model="activeTab" class="detail-tabs">
      <!-- 基本信息页签 -->
      <el-tab-pane label="基本信息" name="base">
        <!-- LC_DYNAMIC_START: form_lc_dtgl -->
        <el-form ref="formRef" :model="form" :rules="rules"
                 data-lc-type="form" data-lc-table="lc_dtgl" data-lc-desc="大题基本信息表单">
          <!-- 基本信息分组 -->
          <div class="group-card">
            <div class="group-header" @click="toggleGroup('baseInfo')">
              <div class="group-title">
                <i class="el-icon-document"></i>
                <span>基本信息</span>
              </div>
              <el-icon class="group-toggle">
                <ArrowDown v-if="groupVisible.baseInfo" />
                <ArrowUp v-else />
              </el-icon>
            </div>
            <div v-show="groupVisible.baseInfo" class="group-body">
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="大题编号" prop="dtbh">
                    <el-input v-model="form.dtbh" placeholder="请输入大题编号" :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="大题名称" prop="title">
                    <el-input v-model="form.title" placeholder="请输入大题名称" :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="题型" prop="category_id">
                    <el-select v-model="form.category_id" placeholder="请选择题型" style="width:100%" :disabled="formMode === 'view'">
                      <el-option label="单选题" value="1" />
                      <el-option label="多选题" value="2" />
                      <el-option label="判断题" value="3" />
                      <el-option label="填空题" value="4" />
                      <el-option label="简答题" value="5" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="出题方式" prop="ctfs">
                    <el-select v-model="form.ctfs" placeholder="请选择出题方式" style="width:100%" :disabled="formMode === 'view'">
                      <el-option label="手动出题" value="manual" />
                      <el-option label="随机出题" value="random" />
                      <el-option label="题库抽取" value="pool" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="每题分值" prop="mrfz">
                    <el-input-number v-model="form.mrfz" :min="0" :max="100" :disabled="formMode === 'view'" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="题数" prop="tmsl">
                    <el-input-number v-model="form.tmsl" :min="0" :max="200" :disabled="formMode === 'view'" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="排序" prop="dtpx">
                    <el-input-number v-model="form.dtpx" :min="0" :max="999" :disabled="formMode === 'view'" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 答题说明分组 -->
          <div class="group-card">
            <div class="group-header" @click="toggleGroup('answerInfo')">
              <div class="group-title">
                <i class="el-icon-edit-outline"></i>
                <span>答题说明</span>
              </div>
              <el-icon class="group-toggle">
                <ArrowDown v-if="groupVisible.answerInfo" />
                <ArrowUp v-else />
              </el-icon>
            </div>
            <div v-show="groupVisible.answerInfo" class="group-body">
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="答题说明" prop="summary">
                    <el-input type="textarea" v-model="form.summary" :rows="4" placeholder="请输入答题说明" style="width:100%" :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 系统信息分组 -->
          <div class="group-card">
            <div class="group-header" @click="toggleGroup('systemInfo')">
              <div class="group-title">
                <i class="el-icon-info"></i>
                <span>系统信息</span>
              </div>
              <el-icon class="group-toggle">
                <ArrowDown v-if="groupVisible.systemInfo" />
                <ArrowUp v-else />
              </el-icon>
            </div>
            <div v-show="groupVisible.systemInfo" class="group-body">
              <el-row :gutter="20">
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">创建者：</span>张三</div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">创建者部门：</span>教务处</div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">创建者单位：</span>某某大学</div>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">创建时间：</span>2026-08-01 10:20:30</div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">修改时间：</span>2026-08-20 14:30:00</div>
                </el-col>
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">数据审核状态：</span>已通过</div>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="8">
                  <div class="info-item"><span class="info-label">逻辑删除标识：</span>正常</div>
                </el-col>
              </el-row>
            </div>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <div class="form-actions">
          <el-button type="primary" @click="submitForm" v-if="formMode !== 'view'">保存</el-button>
          <el-button v-if="formMode === 'view'" @click="formMode = 'edit'">编辑</el-button>
          <el-button @click="resetForm">重置</el-button>
        </div>
      </el-tab-pane>

      <!-- 试题管理页签 -->
      <el-tab-pane label="试题管理" name="questions" lazy>
        <!-- LC_DYNAMIC_START: query_lc_stgl -->
        <el-form :inline="true" :model="questionQuery" data-lc-type="query" data-lc-desc="试题管理查询过滤">
          <el-form-item label="试题编号">
            <el-input v-model="questionQuery.stbh" placeholder="请输入编号" clearable />
          </el-form-item>
          <el-form-item label="试题名称">
            <el-input v-model="questionQuery.title" placeholder="请输入名称" clearable />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="getQuestionList"><el-icon><Search /></el-icon>查询</el-button>
            <el-button @click="resetQuestionQuery"><el-icon><Refresh /></el-icon>重置</el-button>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <div class="table-toolbar">
          <el-button type="primary" @click="openAddQuestion"><el-icon><Plus /></el-icon>添加明细</el-button>
          <el-button type="success" @click="openSelectQuestion"><el-icon><FolderOpened /></el-icon>选择试题</el-button>
          <el-button type="danger" :disabled="selectedQuestions.length === 0" @click="batchDeleteQuestion"><el-icon><Delete /></el-icon>批量删除</el-button>
        </div>

        <!-- LC_DYNAMIC_START: table_lc_stgl -->
        <el-table :data="questionList" data-lc-type="table" data-lc-table="lc_stgl" data-lc-desc="本大题关联试题列表"
                  @selection-change="handleQuestionSelectionChange" v-loading="questionLoading">
          <el-table-column type="selection" width="55" />
          <el-table-column prop="stbh" label="试题编号" min-width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="viewQuestion(row)">{{ row.stbh }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="试题名称" min-width="160" show-overflow-tooltip />
          <el-table-column prop="stlx" label="试题类型" width="100">
            <template #default="{ row }">
              {{ getStlxLabel(row.stlx) }}
            </template>
          </el-table-column>
          <el-table-column prop="nddj" label="难度等级" width="100">
            <template #default="{ row }">
              {{ getNddjLabel(row.nddj) }}
            </template>
          </el-table-column>
          <el-table-column prop="sjfs" label="建议分数" width="100" />
          <el-table-column prop="sfqy" label="是否启用" width="100">
            <template #default="{ row }">
              <el-tag :type="row.sfqy === 1 ? 'success' : 'info'">{{ row.sfqy === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <el-button type="text" @click="editQuestion(row)"><el-icon><Edit /></el-icon>修改</el-button>
              <el-button type="text" @click="viewQuestion(row)"><el-icon><View /></el-icon>查看</el-button>
              <el-button type="text" style="color:#f56c6c" @click="deleteQuestion(row)"><el-icon><Delete /></el-icon>删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 组卷策略管理页签 -->
      <el-tab-pane label="组卷策略管理" name="strategies" lazy>
        <div class="table-toolbar">
          <el-button type="primary" @click="openSelectStrategy"><el-icon><FolderOpened /></el-icon>选择组卷策略</el-button>
        </div>

        <!-- LC_DYNAMIC_START: table_lc_zjclgl -->
        <el-table :data="strategyList" data-lc-type="table" data-lc-table="lc_zjclgl" data-lc-desc="本大题关联组卷策略列表">
          <el-table-column prop="clbh" label="策略编号" min-width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="viewStrategy(row)">{{ row.clbh }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="策略名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="category_id" label="选择试题库" width="120">
            <template #default="{ row }">
              {{ getCategoryLabel(row.category_id) }}
            </template>
          </el-table-column>
          <el-table-column prop="cjsl" label="抽题数量" width="100" />
          <el-table-column prop="nddj" label="难度等级" width="100">
            <template #default="{ row }">
              {{ getNddjLabel(row.nddj) }}
            </template>
          </el-table-column>
          <el-table-column prop="summary" label="备注说明" min-width="160" show-overflow-tooltip />
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button type="text" @click="viewStrategy(row)"><el-icon><View /></el-icon>查看</el-button>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>
    </el-tabs>

    <!-- 试题表单弹窗（添加/修改/查看） -->
    <el-dialog v-model="questionDialogVisible" :title="questionDialogTitle" width="650px"
               destroy-on-close @close="handleQuestionDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_stgl_dialog -->
      <el-form ref="questionFormRef" :model="currentQuestion" :rules="questionRules"
               data-lc-type="form" data-lc-table="lc_stgl" data-lc-desc="试题表单弹窗">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="试题编号" prop="stbh">
              <el-input v-model="currentQuestion.stbh" :disabled="questionMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试题名称" prop="title">
              <el-input v-model="currentQuestion.title" :disabled="questionMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="试题类型" prop="stlx">
              <el-select v-model="currentQuestion.stlx" style="width:100%" :disabled="questionMode === 'view'">
                <el-option label="单选题" value="1" />
                <el-option label="多选题" value="2" />
                <el-option label="判断题" value="3" />
                <el-option label="填空题" value="4" />
                <el-option label="简答题" value="5" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="难度等级" prop="nddj">
              <el-select v-model="currentQuestion.nddj" style="width:100%" :disabled="questionMode === 'view'">
                <el-option label="简单" value="1" />
                <el-option label="中等" value="2" />
                <el-option label="困难" value="3" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="建议分数" prop="sjfs">
              <el-input-number v-model="currentQuestion.sjfs" :min="0" :max="100" :disabled="questionMode === 'view'" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否启用" prop="sfqy">
              <el-switch v-model="currentQuestion.sfqy" :active-value="1" :inactive-value="0" :disabled="questionMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <el-input type="textarea" v-model="currentQuestion.summary" :rows="3" :disabled="questionMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="questionDialogVisible = false">取消</el-button>
          <el-button v-if="questionMode !== 'view'" type="primary" @click="saveQuestion">保存</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 选择试题弹窗 -->
    <el-dialog v-model="selectQuestionDialogVisible" title="选择试题" width="700px"
               destroy-on-close @close="handleSelectQuestionDialogClose">
      <div class="toolbar">
        <el-input v-model="selectQuestionKeyword" placeholder="搜索试题名称" clearable style="width:220px" />
        <el-button type="primary" @click="loadAvailableQuestions">搜索</el-button>
      </div>
      <!-- LC_DYNAMIC_START: list_lc_stgl_select -->
      <el-table :data="availableQuestions" data-lc-type="list" data-lc-table="lc_stgl" data-lc-desc="可选试题列表"
                @selection-change="handleAvailableQuestionSelect" ref="selectQuestionTable">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="stbh" label="试题编号" />
        <el-table-column prop="title" label="试题名称" />
        <el-table-column prop="stlx" label="类型" width="100">
          <template #default="{ row }">{{ getStlxLabel(row.stlx) }}</template>
        </el-table-column>
        <el-table-column prop="nddj" label="难度" width="80">
          <template #default="{ row }">{{ getNddjLabel(row.nddj) }}</template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="selectQuestionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSelectQuestions">确定选择</el-button>
      </template>
    </el-dialog>

    <!-- 策略详情弹窗 -->
    <el-dialog v-model="strategyDialogVisible" title="策略详情" width="600px"
               destroy-on-close @close="handleStrategyDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_zjclgl_dialog -->
      <el-form :model="currentStrategy" data-lc-type="form" data-lc-table="lc_zjclgl" data-lc-desc="组卷策略详情表单">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="策略编号">{{ currentStrategy.clbh }}</el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="策略名称">{{ currentStrategy.title }}</el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选择试题库">{{ getCategoryLabel(currentStrategy.category_id) }}</el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="抽题数量">{{ currentStrategy.cjsl }}</el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="难度等级">{{ getNddjLabel(currentStrategy.nddj) }}</el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备注说明">{{ currentStrategy.summary }}</el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button type="primary" @click="strategyDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 选择组卷策略弹窗 -->
    <el-dialog v-model="selectStrategyDialogVisible" title="选择组卷策略" width="700px"
               destroy-on-close @close="handleSelectStrategyDialogClose">
      <!-- LC_DYNAMIC_START: list_lc_zjclgl_select -->
      <el-table :data="availableStrategies" data-lc-type="list" data-lc-table="lc_zjclgl" data-lc-desc="可选组卷策略列表"
                @selection-change="handleAvailableStrategySelect" ref="selectStrategyTable">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="clbh" label="策略编号" />
        <el-table-column prop="title" label="策略名称" />
        <el-table-column prop="category_id" label="选择试题库" width="120">
          <template #default="{ row }">{{ getCategoryLabel(row.category_id) }}</template>
        </el-table-column>
        <el-table-column prop="cjsl" label="抽题数量" width="100" />
        <el-table-column prop="nddj" label="难度等级" width="100">
          <template #default="{ row }">{{ getNddjLabel(row.nddj) }}</template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="selectStrategyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSelectStrategies">确定选择</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Edit, Delete, View, Plus, Search, Refresh, FolderOpened, ArrowDown, ArrowUp } from '@element-plus/icons-vue';

const route = useRoute();
const activeTab = ref('base');
const formMode = ref('edit'); // 或 'view'

// 分组展开状态
const groupVisible = reactive({
  baseInfo: true,
  answerInfo: true,
  systemInfo: true
});

const toggleGroup = (group) => {
  groupVisible[group] = !groupVisible[group];
};

// 基本信息表单
const formRef = ref(null);
const form = reactive({
  id: 1,
  dtbh: 'DT-2026-001',
  title: '第一章 选择题',
  category_id: '1', // 题型
  ctfs: 'manual',
  mrfz: 2,
  tmsl: 10,
  dtpx: 1,
  summary: '本题包括10道单选题，每题2分，共20分。请认真作答。',
  zjclgl_ids: [] // 关联策略ID列表
});

const rules = {
  dtbh: [{ required: true, message: '请输入大题编号', trigger: 'blur' }],
  title: [{ required: true, message: '请输入大题名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择题型', trigger: 'change' }],
  ctfs: [{ required: true, message: '请选择出题方式', trigger: 'change' }],
  mrfz: [{ required: true, message: '请输入每题分值', trigger: 'blur' }],
  tmsl: [{ required: true, message: '请输入题数', trigger: 'blur' }]
};

// 试题列表
const questionList = ref([]);
const questionLoading = ref(false);
const selectedQuestions = ref([]);
const questionQuery = reactive({
  stbh: '',
  title: ''
});

// 试题弹窗
const questionDialogVisible = ref(false);
const questionDialogTitle = ref('');
const questionMode = ref('add'); // add/edit/view
const currentQuestion = reactive({
  id: null,
  stbh: '',
  title: '',
  stlx: '1',
  nddj: '1',
  sjfs: 2,
  sfqy: 1,
  summary: ''
});
const questionFormRef = ref(null);
const questionRules = {
  stbh: [{ required: true, message: '请输入试题编号', trigger: 'blur' }],
  title: [{ required: true, message: '请输入试题名称', trigger: 'blur' }],
  stlx: [{ required: true, message: '请选择试题类型', trigger: 'change' }],
  nddj: [{ required: true, message: '请选择难度等级', trigger: 'change' }],
  sjfs: [{ required: true, message: '请输入建议分数', trigger: 'blur' }]
};

// 选择试题弹窗
const selectQuestionDialogVisible = ref(false);
const selectQuestionKeyword = ref('');
const availableQuestions = ref([]);
const selectedAvailableQuestions = ref([]);

// 组卷策略列表
const strategyList = ref([]);
const strategyDialogVisible = ref(false);
const currentStrategy = reactive({
  id: null,
  clbh: '',
  title: '',
  category_id: '',
  cjsl: 0,
  nddj: '',
  summary: ''
});

// 选择策略弹窗
const selectStrategyDialogVisible = ref(false);
const availableStrategies = ref([]);
const selectedAvailableStrategies = ref([]);

// Mock 数据
const mockDetail = {
  id: 1,
  dtbh: 'DT-2026-001',
  title: '第一章 选择题',
  category_id: '1',
  ctfs: 'manual',
  mrfz: 2,
  tmsl: 10,
  dtpx: 1,
  summary: '本题包括10道单选题，每题2分，共20分。请认真作答。',
  zjclgl_ids: [1, 2]
};

const mockQuestions = [
  { id: 101, stbh: 'ST-001', title: '1+1等于几？', stlx: '1', nddj: '1', sjfs: 2, sfqy: 1, summary: '基础加法' },
  { id: 102, stbh: 'ST-002', title: '中国的首都是？', stlx: '1', nddj: '1', sjfs: 2, sfqy: 1, summary: '常识' },
  { id: 103, stbh: 'ST-003', title: '判断：太阳从西边升起。', stlx: '3', nddj: '1', sjfs: 2, sfqy: 1, summary: '判断题' },
  { id: 104, stbh: 'ST-004', title: '请简述牛顿第一定律。', stlx: '5', nddj: '3', sjfs: 5, sfqy: 1, summary: '简答题' },
  { id: 105, stbh: 'ST-005', title: '以下哪些是水果？', stlx: '2', nddj: '2', sjfs: 3, sfqy: 0, summary: '多选题' }
];

const mockStrategies = [
  { id: 1, clbh: 'CL-001', title: '单选题随机组卷策略', category_id: '1', cjsl: 10, nddj: '2', summary: '从题库随机抽取10道单选题' },
  { id: 2, clbh: 'CL-002', title: '综合难度组卷策略', category_id: '2', cjsl: 20, nddj: '3', summary: '抽取20道综合难度题目' }
];

const mockAvailableQuestions = [
  { id: 106, stbh: 'ST-006', title: '地球绕太阳转一圈需要多久？', stlx: '1', nddj: '1', sjfs: 2 },
  { id: 107, stbh: 'ST-007', title: '水的化学式是？', stlx: '1', nddj: '1', sjfs: 2 },
  { id: 108, stbh: 'ST-008', title: '以下哪些是编程语言？', stlx: '2', nddj: '2', sjfs: 3 },
  { id: 109, stbh: 'ST-009', title: '判断：1是质数。', stlx: '3', nddj: '1', sjfs: 2 },
  { id: 110, stbh: 'ST-010', title: '简述勾股定理。', stlx: '5', nddj: '3', sjfs: 5 }
];

const mockAvailableStrategies = [
  { id: 3, clbh: 'CL-003', title: '高难度组卷策略', category_id: '3', cjsl: 5, nddj: '3', summary: '高难度题目' },
  { id: 4, clbh: 'CL-004', title: '快速组卷策略', category_id: '1', cjsl: 15, nddj: '1', summary: '快速出题' }
];

// 初始化加载
onMounted(() => {
  // 模拟从路由获取id并加载详情
  const id = route.query.id || '1';
  loadDetail(id);
  getQuestionList();
  getStrategyList();
});

const loadDetail = async (id) => {
  // 模拟接口
  await new Promise(resolve => setTimeout(resolve, 300));
  Object.assign(form, mockDetail);
  form.id = id;
};

const resetForm = () => {
  loadDetail(form.id);
  ElMessage.info('已重置表单');
};

const submitForm = async () => {
  try {
    await formRef.value.validate();
    // 模拟提交
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('保存成功');
    loadDetail(form.id);
  } catch (error) {
    console.error(error);
  }
};

// 试题列表方法
const getQuestionList = async () => {
  questionLoading.value = true;
  // 模拟过滤
  await new Promise(resolve => setTimeout(resolve, 300));
  let list = [...mockQuestions];
  if (questionQuery.stbh) {
    list = list.filter(item => item.stbh.includes(questionQuery.stbh));
  }
  if (questionQuery.title) {
    list = list.filter(item => item.title.includes(questionQuery.title));
  }
  questionList.value = list;
  questionLoading.value = false;
};

const resetQuestionQuery = () => {
  questionQuery.stbh = '';
  questionQuery.title = '';
  getQuestionList();
};

const handleQuestionSelectionChange = (selection) => {
  selectedQuestions.value = selection;
};

const openAddQuestion = () => {
  questionMode.value = 'add';
  questionDialogTitle.value = '添加试题';
  Object.assign(currentQuestion, { id: null, stbh: '', title: '', stlx: '1', nddj: '1', sjfs: 2, sfqy: 1, summary: '' });
  questionDialogVisible.value = true;
};

const editQuestion = (row) => {
  questionMode.value = 'edit';
  questionDialogTitle.value = '修改试题';
  Object.assign(currentQuestion, row);
  questionDialogVisible.value = true;
};

const viewQuestion = (row) => {
  questionMode.value = 'view';
  questionDialogTitle.value = '查看试题';
  Object.assign(currentQuestion, row);
  questionDialogVisible.value = true;
};

const saveQuestion = async () => {
  try {
    await questionFormRef.value.validate();
    await new Promise(resolve => setTimeout(resolve, 500));
    if (questionMode.value === 'add') {
      // 添加到列表
      const newId = Date.now();
      questionList.value.push({ ...currentQuestion, id: newId });
      ElMessage.success('添加成功');
    } else {
      // 修改
      const index = questionList.value.findIndex(item => item.id === currentQuestion.id);
      if (index !== -1) {
        questionList.value[index] = { ...currentQuestion };
      }
      ElMessage.success('修改成功');
    }
    questionDialogVisible.value = false;
  } catch (error) {
    console.error(error);
  }
};

const deleteQuestion = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除试题 "${row.title}"？`, '提示', { type: 'warning' });
    await new Promise(resolve => setTimeout(resolve, 300));
    questionList.value = questionList.value.filter(item => item.id !== row.id);
    ElMessage.success('删除成功');
  } catch (error) {
    // 取消删除
  }
};

const batchDeleteQuestion = async () => {
  if (selectedQuestions.value.length === 0) return;
  try {
    await ElMessageBox.confirm(`确认删除选中的 ${selectedQuestions.value.length} 道试题？`, '提示', { type: 'warning' });
    await new Promise(resolve => setTimeout(resolve, 500));
    const ids = selectedQuestions.value.map(item => item.id);
    questionList.value = questionList.value.filter(item => !ids.includes(item.id));
    selectedQuestions.value = [];
    ElMessage.success('批量删除成功');
  } catch (error) {
    // 取消
  }
};

// 选择试题
const openSelectQuestion = () => {
  selectQuestionDialogVisible.value = true;
  loadAvailableQuestions();
};

const loadAvailableQuestions = async () => {
  await new Promise(resolve => setTimeout(resolve, 300));
  let list = [...mockAvailableQuestions];
  if (selectQuestionKeyword.value) {
    list = list.filter(item => item.title.includes(selectQuestionKeyword.value) || item.stbh.includes(selectQuestionKeyword.value));
  }
  availableQuestions.value = list;
};

const handleAvailableQuestionSelect = (selection) => {
  selectedAvailableQuestions.value = selection;
};

const confirmSelectQuestions = async () => {
  if (selectedAvailableQuestions.value.length === 0) {
    ElMessage.warning('请选择试题');
    return;
  }
  await new Promise(resolve => setTimeout(resolve, 300));
  // 将选择的试题加入关联列表（去重）
  const existingIds = new Set(questionList.value.map(item => item.id));
  selectedAvailableQuestions.value.forEach(item => {
    if (!existingIds.has(item.id)) {
      questionList.value.push({ ...item, sfqy: 1, summary: '' });
    }
  });
  ElMessage.success('试题关联成功');
  selectQuestionDialogVisible.value = false;
};

// 组卷策略列表
const getStrategyList = async () => {
  await new Promise(resolve => setTimeout(resolve, 300));
  strategyList.value = [...mockStrategies];
};

const viewStrategy = (row) => {
  Object.assign(currentStrategy, row);
  strategyDialogVisible.value = true;
};

// 选择策略
const openSelectStrategy = () => {
  selectStrategyDialogVisible.value = true;
  loadAvailableStrategies();
};

const loadAvailableStrategies = async () => {
  await new Promise(resolve => setTimeout(resolve, 300));
  availableStrategies.value = [...mockAvailableStrategies];
};

const handleAvailableStrategySelect = (selection) => {
  selectedAvailableStrategies.value = selection;
};

const confirmSelectStrategies = async () => {
  if (selectedAvailableStrategies.value.length === 0) {
    ElMessage.warning('请选择策略');
    return;
  }
  await new Promise(resolve => setTimeout(resolve, 300));
  const existingIds = new Set(strategyList.value.map(item => item.id));
  selectedAvailableStrategies.value.forEach(item => {
    if (!existingIds.has(item.id)) {
      strategyList.value.push({ ...item });
    }
  });
  // 更新 form.zjclgl_ids
  form.zjclgl_ids = strategyList.value.map(item => item.id);
  ElMessage.success('策略关联成功');
  selectStrategyDialogVisible.value = false;
};

// 弹窗关闭刷新
const handleQuestionDialogClose = () => {
  // 刷新试题列表
  getQuestionList();
};

const handleSelectQuestionDialogClose = () => {
  getQuestionList();
};

const handleStrategyDialogClose = () => {
  getStrategyList();
};

const handleSelectStrategyDialogClose = () => {
  getStrategyList();
};

// 辅助函数
const getStlxLabel = (stlx) => {
  const map = { '1': '单选题', '2': '多选题', '3': '判断题', '4': '填空题', '5': '简答题' };
  return map[stlx] || stlx;
};

const getNddjLabel = (nddj) => {
  const map = { '1': '简单', '2': '中等', '3': '困难' };
  return map[nddj] || nddj;
};

const getCategoryLabel = (categoryId) => {
  const map = { '1': '题库A', '2': '题库B', '3': '题库C' };
  return map[categoryId] || categoryId;
};
</script>

<style scoped>
.app-container {
  padding: 10px;
}

.detail-tabs {
  background: #fff;
  border-radius: 4px;
  padding: 0 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.group-card {
  margin-bottom: 20px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;
}

.group-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: linear-gradient(90deg, #f0f7ff 0%, #f9fafc 100%);
  cursor: pointer;
  user-select: none;
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
}

.group-title i {
  color: #409eff;
  font-size: 16px;
}

.group-toggle {
  color: #909399;
}

.group-body {
  padding: 16px 20px;
  background: #fff;
}

.info-item {
  padding: 6px 0;
  color: #606266;
  font-size: 14px;
}

.info-label {
  color: #909399;
}

.form-actions {
  padding: 16px 0;
  text-align: center;
}

.table-toolbar {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
}

.toolbar {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
  align-items: center;
}
</style>


















































































































































































































































































































































































































































































































