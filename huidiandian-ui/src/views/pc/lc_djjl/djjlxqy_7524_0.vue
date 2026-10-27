<template>
  <Teleport to="head">
    <title>答卷大题记录详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="答卷大题记录,在线考试,大题阅卷,答卷试题记录">
    <meta name="description" content="答卷大题记录详情页，用于查看和编辑单条答卷大题记录信息，支持手动评分、添加阅卷评语，并聚合展示该大题下所有答卷试题记录数据。">
  </Teleport>

  <div class="djdtjl-detail-container" v-loading="pageLoading">
    <!-- 顶部操作栏（不含页面名称和导航） -->
    <div class="detail-action-bar">
      <el-button type="primary" :icon="'el-icon-check'" @click="handleSave" :disabled="formMode === 'view'">
        保存
      </el-button>
      <el-button type="success" :icon="'el-icon-s-promotion'" @click="handleSubmit" :disabled="formMode === 'view'">
        提交
      </el-button>
      <el-button :icon="'el-icon-back'" @click="handleBack">返回</el-button>
    </div>

    <!-- 页签布局 -->
    <el-tabs v-model="activeTab" type="border-card" class="detail-tabs">
      <!-- 页签一：大题记录信息 -->
      <el-tab-pane label="大题记录信息" name="info">
        <!-- LC_DYNAMIC_START: form_lc_djdtjl -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="140px"
          class="djdtjl-form"
          data-lc-type="form"
          data-lc-table="lc_djdtjl"
          data-lc-desc="答卷大题记录详情表单"
        >
          <!-- 分组一：基础信息 -->
          <div class="field-group" v-show="groupVisible.base">
            <div class="group-header" @click="toggleGroup('base')">
              <span class="group-title">
                <i class="el-icon-document group-icon"></i>基础信息
              </span>
              <i :class="groupVisible.base ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="collapse-icon"></i>
            </div>
            <div class="group-body">
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: relate_title -->
                  <el-form-item label="答卷ID" prop="title" data-lc-type="relate" data-lc-table="lc_djjl" data-lc-desc="答卷ID关联答卷记录">
                    <el-input v-model="form.title" placeholder="请输入答卷ID" :disabled="formMode === 'view'" @click="openDjJlDetail" class="link-input">
                      <template #append>
                        <el-icon><Link /></el-icon>
                      </template>
                    </el-input>
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: relate_dtid -->
                  <el-form-item label="大题ID" prop="dtid" data-lc-type="relate" data-lc-table="lc_dtgl" data-lc-desc="大题ID关联大题管理">
                    <el-input v-model="form.dtid" placeholder="请输入大题ID" :disabled="formMode === 'view'" @click="openDtglDetail" class="link-input">
                      <template #append>
                        <el-icon><Link /></el-icon>
                      </template>
                    </el-input>
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="大题名称" prop="dtmc">
                    <el-input v-model="form.dtmc" placeholder="请输入大题名称" :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="大题类型" prop="category_id">
                    <!-- LC_DYNAMIC_START: options_category_id -->
                    <el-select v-model="form.category_id" placeholder="请选择大题类型" :disabled="formMode === 'view'" style="width: 100%"
                      data-lc-type="options" data-lc-desc="大题类型下拉选项">
                      <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                    <!-- LC_DYNAMIC_END -->
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="大题序号" prop="dtpx">
                    <el-input-number v-model="form.dtpx" :min="1" :disabled="formMode === 'view'" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="满分" prop="mrfz">
                    <el-input-number v-model="form.mrfz" :min="0" :precision="1" :disabled="formMode === 'view'" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="得分" prop="dtdf">
                    <el-input-number v-model="form.dtdf" :min="0" :max="form.mrfz || 999" :precision="1"
                      :disabled="formMode === 'view'" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 分组二：答题与阅卷信息 -->
          <div class="field-group" v-show="groupVisible.score">
            <div class="group-header" @click="toggleGroup('score')">
              <span class="group-title">
                <i class="el-icon-edit-outline group-icon"></i>答题与阅卷信息
              </span>
              <i :class="groupVisible.score ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="collapse-icon"></i>
            </div>
            <div class="group-body">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="答题状态" prop="dtzt">
                    <!-- LC_DYNAMIC_START: options_dtzt -->
                    <el-select v-model="form.dtzt" placeholder="请选择答题状态" :disabled="formMode === 'view'" style="width: 100%"
                      data-lc-type="options" data-lc-desc="答题状态下拉选项">
                      <el-option v-for="item in dtztOptions" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                    <!-- LC_DYNAMIC_END -->
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="阅卷人" prop="yjr">
                    <!-- LC_DYNAMIC_START: relate_yjr -->
                    <el-select v-model="form.yjr" placeholder="请选择阅卷人" :disabled="formMode === 'view'" style="width: 100%"
                      data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="阅卷人关联用户">
                      <el-option v-for="user in userOptions" :key="user.id" :label="user.nick_name || user.user_name" :value="user.id" />
                    </el-select>
                    <!-- LC_DYNAMIC_END -->
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="阅卷状态" prop="yjzt">
                    <!-- LC_DYNAMIC_START: options_yjzt -->
                    <el-select v-model="form.yjzt" placeholder="请选择阅卷状态" :disabled="formMode === 'view'" style="width: 100%"
                      data-lc-type="options" data-lc-desc="阅卷状态下拉选项">
                      <el-option v-for="item in yjztOptions" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                    <!-- LC_DYNAMIC_END -->
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="阅卷时间" prop="yjsj">
                    <el-date-picker
                      v-model="form.yjsj"
                      type="date"
                      placeholder="请选择阅卷时间"
                      format="yyyy-MM-dd"
                      value-format="yyyy-MM-dd"
                      :disabled="formMode === 'view'"
                      style="width: 100%"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="阅卷评语" prop="yjpy">
                    <el-input v-model="form.yjpy" type="textarea" :rows="3" placeholder="请填写阅卷评语"
                      :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="阅卷备注" prop="yjbz">
                    <el-input v-model="form.yjbz" type="textarea" :rows="3" placeholder="请填写阅卷备注"
                      :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 分组三：系统信息 -->
          <div class="field-group" v-show="groupVisible.system">
            <div class="group-header" @click="toggleGroup('system')">
              <span class="group-title">
                <i class="el-icon-info group-icon"></i>系统信息
              </span>
              <i :class="groupVisible.system ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="collapse-icon"></i>
            </div>
            <div class="group-body">
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="备注说明" prop="summary">
                    <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="备注说明"
                      :disabled="formMode === 'view'" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 页签二：答卷试题记录 -->
      <el-tab-pane label="答卷试题记录" name="questions" lazy>
        <div class="sub-table-container">
          <!-- 查询条件区 -->
          <!-- LC_DYNAMIC_START: query_lc_djstjl -->
          <el-form :inline="true" :model="queryParams" class="query-form"
            data-lc-type="query" data-lc-desc="答卷试题记录查询过滤">
            <el-form-item prop="category_id">
              <el-select v-model="queryParams.category_id" placeholder="请选择试题类型" clearable style="width: 180px">
                <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item prop="sfzq">
              <el-select v-model="queryParams.sfzq" placeholder="请选择是否正确" clearable style="width: 180px">
                <el-option label="是" :value="1" />
                <el-option label="否" :value="0" />
              </el-select>
            </el-form-item>
            <el-form-item prop="yjzt">
              <el-select v-model="queryParams.yjzt" placeholder="请选择阅卷状态" clearable style="width: 180px">
                <el-option v-for="item in yjztOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="'el-icon-search'" @click="handleSubQuery">查询</el-button>
              <el-button :icon="'el-icon-refresh'" @click="handleSubReset">重置</el-button>
            </el-form-item>
          </el-form>
          <!-- LC_DYNAMIC_END -->

          <!-- 操作按钮区 -->
          <div class="sub-table-actions">
            <el-button type="primary" :icon="'el-icon-plus'" @click="handleSubAdd">添加</el-button>
            <el-button type="warning" :icon="'el-icon-edit'" :disabled="selectedSubRows.length !== 1" @click="handleSubEdit">修改</el-button>
            <el-button type="info" :icon="'el-icon-view'" :disabled="selectedSubRows.length !== 1" @click="handleSubView">查看</el-button>
            <el-button type="success" :icon="'el-icon-download'" @click="handleSubExport">导出</el-button>
          </div>

          <!-- 答卷试题记录表格 -->
          <!-- LC_DYNAMIC_START: table_lc_djstjl -->
          <el-table
            ref="subTableRef"
            :data="subDataList"
            v-loading="subTableLoading"
            style="width: 100%"
            data-lc-type="table"
            data-lc-table="lc_djstjl"
            data-lc-desc="答卷试题记录列表"
            @selection-change="handleSubSelectionChange"
          >
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column type="index" label="序号" width="60" align="center" />
            <el-table-column prop="stid" label="试题ID" min-width="120">
              <template #default="{ row }">
                <el-link type="primary" @click="openDjstjlDetail(row)">{{ row.stid }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="stpx" label="试题序号" width="100" align="center" />
            <el-table-column prop="category_id" label="试题类型" width="120" align="center">
              <template #default="{ row }">
                {{ getCategoryName(row.category_id) }}
              </template>
            </el-table-column>
            <el-table-column prop="mrfz" label="满分" width="90" align="center" />
            <el-table-column prop="dtdf" label="得分" width="90" align="center" />
            <el-table-column prop="sfzq" label="是否正确" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.sfzq === 1 ? 'success' : 'danger'" size="small">
                  {{ row.sfzq === 1 ? '是' : '否' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="yjzt" label="阅卷状态" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="getYjztTagType(row.yjzt)" size="small">
                  {{ getYjztName(row.yjzt) }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->

          <!-- 分页 -->
          <Pagination
            :total="subTotal"
            :page="queryParams.pageNum"
            :limit="queryParams.pageSize"
            @pagination="handleSubPagination"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 答卷试题记录 - 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="subDialogVisible"
      :title="subDialogTitle"
      width="700px"
      destroy-on-close
      @close="handleSubDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_djstjl_dialog -->
      <el-form
        ref="subFormRef"
        :model="subForm"
        :rules="subRules"
        label-width="120px"
        data-lc-type="form"
        data-lc-table="lc_djstjl"
        data-lc-desc="答卷试题记录弹窗表单"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="试题ID" prop="stid">
              <el-input v-model="subForm.stid" placeholder="请输入试题ID" :disabled="subDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试题序号" prop="stpx">
              <el-input-number v-model="subForm.stpx" :min="1" :disabled="subDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="试题类型" prop="category_id">
              <el-select v-model="subForm.category_id" placeholder="请选择试题类型" :disabled="subDialogMode === 'view'" style="width: 100%">
                <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否正确" prop="sfzq">
              <el-switch v-model="subForm.sfzq" :active-value="1" :inactive-value="0" :disabled="subDialogMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="满分" prop="mrfz">
              <el-input-number v-model="subForm.mrfz" :min="0" :precision="1" :disabled="subDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="得分" prop="dtdf">
              <el-input-number v-model="subForm.dtdf" :min="0" :max="subForm.mrfz || 999" :precision="1"
                :disabled="subDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="阅卷状态" prop="yjzt">
              <el-select v-model="subForm.yjzt" placeholder="请选择阅卷状态" :disabled="subDialogMode === 'view'" style="width: 100%">
                <el-option v-for="item in yjztOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="答题用时" prop="yhsj">
              <el-input-number v-model="subForm.yhsj" :min="0" :disabled="subDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="用户选项" prop="yhd">
              <el-input v-model="subForm.yhd" placeholder="请输入用户选项" :disabled="subDialogMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="选项答案" prop="xxda">
              <el-input v-model="subForm.xxda" placeholder="请输入选项答案" :disabled="subDialogMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="阅卷评语" prop="yjpy">
              <el-input v-model="subForm.yjpy" type="textarea" :rows="2" placeholder="请填写阅卷评语"
                :disabled="subDialogMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="subDialogVisible = false">取消</el-button>
        <el-button v-if="subDialogMode !== 'view'" type="primary" @click="handleSubSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Link } from '@element-plus/icons-vue';
import Pagination from '@/components/Pagination';

const route = useRoute();
const router = useRouter();

// ==================== 页面状态 ====================
const pageLoading = ref(false);
const activeTab = ref('info');
const formMode = ref('view'); // view | update

// ==================== 分组折叠状态 ====================
const groupVisible = reactive({
  base: true,
  score: true,
  system: true
});

const toggleGroup = (key) => {
  groupVisible[key] = !groupVisible[key];
};

// ==================== 字典模拟数据 ====================
const categoryOptions = [
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' },
  { id: 3, name: '单选题' },
  { id: 4, name: '多选题' },
  { id: 5, name: '判断题' },
  { id: 6, name: '填空题' },
  { id: 7, name: '简答题' },
  { id: 8, name: '综合题' }
];

const dtztOptions = [
  { id: 1, name: '未答' },
  { id: 2, name: '已答' },
  { id: 3, name: '待批改' },
  { id: 4, name: '已批改' }
];

const yjztOptions = [
  { id: 1, name: '待阅' },
  { id: 2, name: '阅卷中' },
  { id: 3, name: '已阅' },
  { id: 4, name: '复核中' },
  { id: 5, name: '已复核' }
];

const userOptions = [
  { id: 1001, user_name: 'zhangsan', nick_name: '张三' },
  { id: 1002, user_name: 'lisi', nick_name: '李四' },
  { id: 1003, user_name: 'wangwu', nick_name: '王五' },
  { id: 1004, user_name: 'zhaoliu', nick_name: '赵六' }
];

const getCategoryName = (id) => {
  const item = categoryOptions.find(c => c.id === id);
  return item ? item.name : '--';
};

const getDtztName = (id) => {
  const item = dtztOptions.find(c => c.id === id);
  return item ? item.name : '--';
};

const getYjztName = (id) => {
  const item = yjztOptions.find(c => c.id === id);
  return item ? item.name : '--';
};

const getYjztTagType = (id) => {
  const map = { 1: 'info', 2: 'warning', 3: 'success', 4: 'warning', 5: 'success' };
  return map[id] || 'info';
};

// ==================== 主表单 ====================
const formRef = ref(null);
const form = reactive({
  title: '',
  summary: '',
  category_id: null,
  dtid: '',
  dtmc: '',
  dtpx: 1,
  mrfz: 0,
  dtdf: 0,
  dtzt: null,
  yjr: null,
  yjzt: null,
  yjsj: '',
  yjpy: '',
  yjbz: ''
});

const rules = {
  title: [{ required: true, message: '请输入答卷ID', trigger: 'blur' }],
  dtid: [{ required: true, message: '请输入大题ID', trigger: 'blur' }],
  dtmc: [{ required: true, message: '请输入大题名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择大题类型', trigger: 'change' }],
  mrfz: [{ required: true, message: '请输入满分', trigger: 'blur' }],
  dtdf: [
    { required: true, message: '请输入得分', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value > form.mrfz) {
          callback(new Error('得分不能大于满分'));
        } else {
          callback();
        }
      },
      trigger: 'blur'
    }
  ]
};

// ==================== 答卷试题记录 - 列表 ====================
const subTableRef = ref(null);
const subTableLoading = ref(false);
const subDataList = ref([]);
const subTotal = ref(0);
const selectedSubRows = ref([]);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  category_id: null,
  sfzq: null,
  yjzt: null
});

// ==================== 答卷试题记录 - 弹窗 ====================
const subDialogVisible = ref(false);
const subDialogTitle = ref('');
const subDialogMode = ref('add'); // add | edit | view
const subFormRef = ref(null);
const subForm = reactive({
  stid: '',
  stpx: 1,
  category_id: null,
  mrfz: 0,
  dtdf: 0,
  sfzq: 1,
  yjzt: null,
  yhsj: 0,
  yhd: '',
  xxda: '',
  yjpy: '',
  yjbz: ''
});

const subRules = {
  stid: [{ required: true, message: '请输入试题ID', trigger: 'blur' }],
  stpx: [{ required: true, message: '请输入试题序号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试题类型', trigger: 'change' }],
  mrfz: [{ required: true, message: '请输入满分', trigger: 'blur' }],
  dtdf: [
    { required: true, message: '请输入得分', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value > subForm.mrfz) {
          callback(new Error('得分不能大于满分'));
        } else {
          callback();
        }
      },
      trigger: 'blur'
    }
  ]
};

// ==================== 数据加载 ====================
const tableName = 'lc_djdtjl';

const getDetail = async () => {
  pageLoading.value = true;
  try {
    // 模拟API请求
    await new Promise(resolve => setTimeout(resolve, 500));
    const mockDetail = {
      id: 1,
      title: 'DJ20260001',
      summary: '本次考试答卷大题记录，包含单选题、多选题和简答题。',
      category_id: 3,
      dtid: 'DT20260001',
      dtmc: '第一大题：选择题',
      dtpx: 1,
      mrfz: 50,
      dtdf: 42.5,
      dtzt: 4,
      yjr: 1002,
      yjzt: 3,
      yjsj: '2026-08-25',
      yjpy: '答题思路清晰，部分题目存在审题不仔细的情况，整体表现良好。',
      yjbz: '建议加强多选题的排除法训练。'
    };
    Object.keys(form).forEach(key => {
      if (mockDetail[key] !== undefined) {
        form[key] = mockDetail[key];
      }
    });
  } finally {
    pageLoading.value = false;
  }
};

const getSubList = async () => {
  subTableLoading.value = true;
  try {
    // 模拟API请求
    await new Promise(resolve => setTimeout(resolve, 400));
    const mockSubData = [
      { id: 1, stid: 'ST20260001', stpx: 1, category_id: 3, mrfz: 10, dtdf: 10, sfzq: 1, yjzt: 3, yhsj: 35, yhd: 'A', xxda: 'A', yjpy: '回答正确', yjbz: '' },
      { id: 2, stid: 'ST20260002', stpx: 2, category_id: 3, mrfz: 10, dtdf: 8, sfzq: 0, yjzt: 3, yhsj: 42, yhd: 'B', xxda: 'C', yjpy: '审题不清', yjbz: '注意区分选项B和C' },
      { id: 3, stid: 'ST20260003', stpx: 3, category_id: 4, mrfz: 15, dtdf: 12, sfzq: 1, yjzt: 3, yhsj: 68, yhd: 'ABD', xxda: 'ABD', yjpy: '回答正确', yjbz: '' },
      { id: 4, stid: 'ST20260004', stpx: 4, category_id: 4, mrfz: 15, dtdf: 10, sfzq: 0, yjzt: 3, yhsj: 55, yhd: 'ABC', xxda: 'ABD', yjpy: '漏选选项D', yjbz: '需加强多选题完整性' },
      { id: 5, stid: 'ST20260005', stpx: 5, category_id: 7, mrfz: 20, dtdf: 12.5, sfzq: 0, yjzt: 3, yhsj: 120, yhd: '简答内容...', xxda: '参考答案...', yjpy: '要点不完整', yjbz: '需补充关键得分点' }
    ];
    // 简单筛选模拟
    let filtered = mockSubData;
    if (queryParams.category_id) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.sfzq !== null && queryParams.sfzq !== undefined && queryParams.sfzq !== '') {
      filtered = filtered.filter(item => item.sfzq === queryParams.sfzq);
    }
    if (queryParams.yjzt) {
      filtered = filtered.filter(item => item.yjzt === queryParams.yjzt);
    }
    subTotal.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    subDataList.value = filtered.slice(start, end);
  } finally {
    subTableLoading.value = false;
  }
};

const loadAllData = () => {
  getDetail();
  getSubList();
};

// ==================== 交互方法 ====================
const handleSave = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    // 模拟保存
    await new Promise(resolve => setTimeout(resolve, 400));
    ElMessage.success('保存成功');
    getDetail();
    getSubList();
  } catch (err) {
    if (err?.message) {
      ElMessage.error(err.message);
    }
  }
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    await ElMessageBox.confirm('确认提交？提交后将返回答卷大题记录管理页。', '提示', { type: 'warning' });
    // 模拟提交
    await new Promise(resolve => setTimeout(resolve, 400));
    ElMessage.success('提交成功');
    router.push('/exam/djdtjl');
  } catch (err) {
    if (err === 'cancel') return;
    if (err?.message) {
      ElMessage.error(err.message);
    }
  }
};

const handleBack = () => {
  router.push('/exam/djdtjl');
};

const openDjJlDetail = () => {
  if (formMode.value === 'view' && form.title) {
    router.push(`/exam/djjl/detail?noLayout=1&id=${encodeURIComponent(form.title)}`);
  }
};

const openDtglDetail = () => {
  if (form.dtid) {
    router.push(`/exam/dtgl/detail?noLayout=1&id=${encodeURIComponent(form.dtid)}`);
  }
};

// ==================== 子表操作 ====================
const handleSubQuery = () => {
  queryParams.pageNum = 1;
  getSubList();
};

const handleSubReset = () => {
  queryParams.category_id = null;
  queryParams.sfzq = null;
  queryParams.yjzt = null;
  queryParams.pageNum = 1;
  getSubList();
};

const handleSubSelectionChange = (selection) => {
  selectedSubRows.value = selection;
};

const handleSubAdd = () => {
  subDialogMode.value = 'add';
  subDialogTitle.value = '添加答卷试题记录';
  Object.keys(subForm).forEach(key => {
    subForm[key] = key === 'sfzq' ? 1 : key === 'stpx' ? 1 : key === 'mrfz' ? 0 : key === 'dtdf' ? 0 : key === 'yhsj' ? 0 : null;
  });
  subDialogVisible.value = true;
};

const handleSubEdit = () => {
  if (selectedSubRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  const row = selectedSubRows.value[0];
  subDialogMode.value = 'edit';
  subDialogTitle.value = '修改答卷试题记录';
  Object.keys(subForm).forEach(key => {
    if (row[key] !== undefined) {
      subForm[key] = row[key];
    }
  });
  subDialogVisible.value = true;
};

const handleSubView = () => {
  if (selectedSubRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  const row = selectedSubRows.value[0];
  subDialogMode.value = 'view';
  subDialogTitle.value = '查看答卷试题记录';
  Object.keys(subForm).forEach(key => {
    if (row[key] !== undefined) {
      subForm[key] = row[key];
    }
  });
  subDialogVisible.value = true;
};

const handleSubExport = () => {
  const params = new URLSearchParams();
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.sfzq !== null && queryParams.sfzq !== undefined && queryParams.sfzq !== '') params.append('sfzq', queryParams.sfzq);
  if (queryParams.yjzt) params.append('yjzt', queryParams.yjzt);
  const url = `/lowCode/data/lc_djstjl/export?${params.toString()}`;
  window.open(url, '_blank');
  ElMessage.success('导出任务已启动');
};

const handleSubSubmit = async () => {
  if (!subFormRef.value) return;
  try {
    await subFormRef.value.validate();
    // 模拟保存
    await new Promise(resolve => setTimeout(resolve, 400));
    ElMessage.success(subDialogMode.value === 'add' ? '添加成功' : '修改成功');
    subDialogVisible.value = false;
    getSubList();
  } catch (err) {
    if (err?.message) {
      ElMessage.error(err.message);
    }
  }
};

const handleSubDialogClose = () => {
  // 弹窗关闭后刷新子表数据
  getSubList();
};

const handleSubPagination = ({ page, limit }) => {
  queryParams.pageNum = page;
  queryParams.pageSize = limit;
  getSubList();
};

const openDjstjlDetail = (row) => {
  router.push(`/exam/djstjl/detail?noLayout=1&id=${encodeURIComponent(row.stid)}`);
};

// ==================== 生命周期 ====================
onMounted(() => {
  const mode = route.query.mode;
  if (mode === 'update' || mode === 'edit') {
    formMode.value = 'update';
  } else {
    formMode.value = 'view';
  }
  loadAllData();
});

// 监听页签切换
watch(activeTab, (newTab) => {
  if (newTab === 'questions') {
    nextTick(() => {
      getSubList();
    });
  }
});
</script>

<style scoped>
.djdtjl-detail-container {
  padding: 16px 20px;
  min-height: calc(100vh - 80px);
  background: #f5f7fa;
}

.detail-action-bar {
  display: flex;
  gap: 12px;
  padding: 12px 0;
}

.detail-tabs {
  border-radius: 8px;
  overflow: hidden;
}

/* 表单样式 */
.djdtjl-form {
  padding: 16px 20px;
}

.field-group {
  margin-bottom: 20px;
  border: 1px solid #e8ecf1;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  cursor: pointer;
  background: linear-gradient(135deg, #f0f4ff 0%, #e8f0fe 100%);
  user-select: none;
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 14px;
  color: #1f2d3d;
}

.group-icon {
  font-size: 16px;
  color: #409eff;
}

.collapse-icon {
  font-size: 14px;
  color: #909399;
  transition: transform 0.3s;
}

.group-body {
  padding: 16px 16px 4px;
}

.link-input .el-input__inner {
  cursor: pointer;
}

/* 子表容器 */
.sub-table-container {
  padding: 16px 20px;
  background: #fff;
  border-radius: 8px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
  margin-bottom: 12px;
}

.sub-table-actions {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

/* 滚动条 */
.djdtjl-detail-container {
  scrollbar-width: thin;
}

.djdtjl-detail-container::-webkit-scrollbar {
  width: 6px;
}

.djdtjl-detail-container::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

/* 表格内链接 */
:deep(.el-link) {
  font-size: 13px;
}
</style>


















































































































































































































































































































































































































































































































