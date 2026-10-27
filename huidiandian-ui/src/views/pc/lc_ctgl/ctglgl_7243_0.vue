<template>
  <title>错题管理 - 在线学习考试系统</title>
  <meta name="keywords" content="错题管理,在线考试,错题统计,错题纠正,试题分析">
  <meta name="description" content="在线学习考试系统错题管理页面，汇总考生错题记录，支持按试题、知识点、错误率等维度统计分析，提供个人错题本和班级共性错题集功能。">

  <div class="app-wrapper">
    <!-- 左侧快捷筛选卡片列表 -->
    <!-- LC_DYNAMIC_START: tree_lc_ctgl_category -->
    <div class="left-sidebar" data-lc-type="tree" data-lc-category-type="lc_ctgl_category_id" data-lc-desc="错题类别快捷筛选卡片">
      <div
        v-for="cat in categoryList"
        :key="cat.id"
        class="category-card"
        :class="{ active: activeCategory === cat.id }"
        @click="handleCategoryClick(cat)"
      >
        <span class="card-icon">
          <i :class="cat.icon"></i>
        </span>
        <span class="card-label">{{ cat.name }}</span>
        <span class="card-count">{{ cat.count }}</span>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <!-- 右侧主内容区 -->
    <div class="right-content">
      <!-- 查询条件区域 + 操作按钮区域 -->
      <!-- LC_DYNAMIC_START: query_lc_ctgl -->
      <div class="query-toolbar" data-lc-type="query" data-lc-desc="错题管理查询过滤与操作按钮">
        <el-form :inline="true" :model="queryParams" class="query-form">
          <el-form-item prop="category_id">
            <el-select v-model="queryParams.category_id" placeholder="请选择类别" clearable style="width: 160px">
              <el-option label="全部" :value="null" />
              <el-option v-for="cat in categoryList" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="sfjg">
            <el-select v-model="queryParams.sfjg" placeholder="请选择是否纠正" clearable style="width: 160px">
              <el-option label="全部" :value="null" />
              <el-option label="已纠正" :value="1" />
              <el-option label="未纠正" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item prop="ksid">
            <el-input v-model="queryParams.ksid" placeholder="请输入考生" clearable style="width: 160px" />
          </el-form-item>
          <el-form-item prop="ctsj">
            <el-date-picker
              v-model="queryParams.ctsj"
              type="date"
              placeholder="请选择错题时间"
              value-format="YYYY-MM-DD"
              style="width: 180px"
            />
          </el-form-item>
        </el-form>
        <div class="action-buttons">
          <el-button type="primary" @click="handleQuery"><i class="el-icon-search"></i> 查询</el-button>
          <el-button @click="handleReset"><i class="el-icon-refresh"></i> 重置</el-button>
          <el-button @click="drawerVisible = true"><i class="el-icon-s-operation"></i> 高级查询</el-button>
          <el-button type="success" @click="handleAdd"><i class="el-icon-plus"></i> 添加</el-button>
          <el-button type="warning" @click="handleEdit" :disabled="selectedRows.length !== 1"><i class="el-icon-edit"></i> 修改</el-button>
          <el-button type="info" @click="handleView" :disabled="selectedRows.length !== 1"><i class="el-icon-view"></i> 查看</el-button>
          <el-button type="primary" plain @click="importVisible = true"><i class="el-icon-upload2"></i> 导入</el-button>
          <el-button type="primary" plain @click="handleExport"><i class="el-icon-download"></i> 导出</el-button>
          <el-button type="danger" @click="handleBatchCorrect" :disabled="selectedRows.length === 0"><i class="el-icon-check"></i> 纠正</el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 数据分页列表区域 -->
      <!-- LC_DYNAMIC_START: table_lc_ctgl -->
      <div class="table-wrapper" data-lc-type="table" data-lc-table="lc_ctgl" data-lc-desc="错题管理数据列表">
        <el-table
          :data="dataList"
          v-loading="loading"
          style="width: 100%"
          @selection-change="handleSelectionChange"
          :row-key="(row) => row.id"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="70" align="center" />
          <el-table-column label="考生" min-width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewByLink(row)">{{ getStudentName(row.ksid) }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="试题名称" width="180">
            <template #default="{ row }">{{ getQuestionName(row.stid) }}</template>
          </el-table-column>
          <el-table-column label="试卷名称" width="180">
            <template #default="{ row }">{{ getPaperName(row.sjid) }}</template>
          </el-table-column>
          <el-table-column label="类别" width="100">
            <template #default="{ row }">{{ getCategoryName(row.category_id) }}</template>
          </el-table-column>
          <el-table-column label="错题时间" width="120" prop="ctsj" />
          <el-table-column label="错误次数" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.cwcs >= 5 ? 'danger' : row.cwcs >= 3 ? 'warning' : 'info'" size="small">{{ row.cwcs }}</el-tag>
            </template>
          </el-table-column>
        </el-table>

        <!-- LC_DYNAMIC_START: list_pagination -->
        <Pagination
          v-show="total > 0"
          :total="total"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          @pagination="getList"
          data-lc-type="list"
          data-lc-desc="错题管理分页"
        />
        <!-- LC_DYNAMIC_END -->
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>
  </div>

  <!-- 高级查询抽屉 -->
  <!-- LC_DYNAMIC_START: query_lc_ctgl_advanced -->
  <el-drawer
    v-model="drawerVisible"
    title="高级查询"
    direction="rtl"
    size="420px"
    :with-header="true"
    data-lc-type="query"
    data-lc-desc="错题管理高级查询抽屉"
  >
    <el-form :model="advancedParams" label-width="100px" class="advanced-form">
      <el-form-item label="答卷ID" prop="title">
        <el-input v-model="advancedParams.title" placeholder="请输入答卷ID" clearable />
      </el-form-item>
      <el-form-item label="类别" prop="category_id">
        <el-select v-model="advancedParams.category_id" placeholder="请选择类别" clearable style="width: 100%">
          <el-option label="全部" :value="null" />
          <el-option v-for="cat in categoryList" :key="cat.id" :label="cat.name" :value="cat.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="是否纠正" prop="sfjg">
        <el-select v-model="advancedParams.sfjg" placeholder="请选择是否纠正" clearable style="width: 100%">
          <el-option label="全部" :value="null" />
          <el-option label="已纠正" :value="1" />
          <el-option label="未纠正" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="考生" prop="ksid">
        <el-input v-model="advancedParams.ksid" placeholder="请输入考生" clearable />
      </el-form-item>
      <el-form-item label="试题ID" prop="stid">
        <el-input v-model="advancedParams.stid" placeholder="请输入试题ID" clearable />
      </el-form-item>
      <el-form-item label="试卷ID" prop="sjid">
        <el-input v-model="advancedParams.sjid" placeholder="请输入试卷ID" clearable />
      </el-form-item>
      <el-form-item label="大题ID" prop="dtid">
        <el-input v-model="advancedParams.dtid" placeholder="请输入大题ID" clearable />
      </el-form-item>
      <el-form-item label="错题时间" prop="ctsj">
        <el-date-picker
          v-model="advancedParams.ctsj"
          type="date"
          placeholder="请选择错题时间"
          value-format="YYYY-MM-DD"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="纠正时间" prop="jzsj">
        <el-date-picker
          v-model="advancedParams.jzsj"
          type="date"
          placeholder="请选择纠正时间"
          value-format="YYYY-MM-DD"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="备注" prop="summary">
        <el-input v-model="advancedParams.summary" type="textarea" :rows="2" placeholder="请输入备注" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
        <el-button @click="handleAdvancedReset">重置</el-button>
      </el-form-item>
    </el-form>
  </el-drawer>
  <!-- LC_DYNAMIC_END -->

  <!-- 添加/修改/查看弹窗 -->
  <!-- LC_DYNAMIC_START: form_lc_ctgl -->
  <el-dialog
    v-model="dialogVisible"
    :title="dialogTitle"
    width="680px"
    destroy-on-close
    @close="handleDialogClose"
    data-lc-type="form"
    data-lc-table="lc_ctgl"
    data-lc-desc="错题管理保存表单"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" :disabled="formMode === 'view'">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="答卷ID" prop="title">
            <el-input v-model="form.title" placeholder="请输入答卷ID" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="类别" prop="category_id">
            <!-- LC_DYNAMIC_START: options_category -->
            <el-select v-model="form.category_id" placeholder="请选择类别" style="width: 100%" data-lc-type="options" data-lc-desc="错题类别选项">
              <el-option v-for="cat in categoryList" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
            <!-- LC_DYNAMIC_END -->
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="考生" prop="ksid">
            <!-- LC_DYNAMIC_START: relate_ksid -->
            <el-select v-model="form.ksid" placeholder="请选择考生" filterable style="width: 100%" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="考生关联用户">
              <el-option v-for="stu in studentList" :key="stu.id" :label="stu.nick_name" :value="stu.id" />
            </el-select>
            <!-- LC_DYNAMIC_END -->
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="试题ID" prop="stid">
            <el-input v-model="form.stid" placeholder="请输入试题ID" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="试卷ID" prop="sjid">
            <el-input v-model="form.sjid" placeholder="请输入试卷ID" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="大题ID" prop="dtid">
            <el-input v-model="form.dtid" placeholder="请输入大题ID" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="错题时间" prop="ctsj">
            <el-date-picker
              v-model="form.ctsj"
              type="date"
              placeholder="请选择错题时间"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="错误次数" prop="cwcs">
            <el-input-number v-model="form.cwcs" :min="0" :max="100" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="是否纠正" prop="sfjg">
            <el-switch v-model="form.sfjg" :active-value="1" :inactive-value="0" active-text="已纠正" inactive-text="未纠正" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="纠正时间" prop="jzsj">
            <el-date-picker
              v-model="form.jzsj"
              type="date"
              placeholder="请选择纠正时间"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="备注" prop="summary">
        <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入备注" />
      </el-form-item>
      <el-form-item label="附件" prop="attachment">
        <!-- LC_DYNAMIC_START: relate_attachment -->
        <FileUpload v-model="form.attachment" :disabled="formMode === 'view'" data-lc-type="relate" data-lc-table="sys_file" data-lc-desc="错题附件上传" />
        <!-- LC_DYNAMIC_END -->
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm">保存</el-button>
    </template>
  </el-dialog>
  <!-- LC_DYNAMIC_END -->

  <!-- 导入弹窗 -->
  <!-- LC_DYNAMIC_START: form_lc_ctgl_import -->
  <el-dialog
    v-model="importVisible"
    title="导入错题数据"
    width="520px"
    destroy-on-close
    @close="handleImportDialogClose"
    data-lc-type="form"
    data-lc-table="lc_ctgl"
    data-lc-desc="错题管理导入弹窗"
  >
    <div class="import-content">
      <el-upload
        ref="uploadRef"
        drag
        action="#"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
      >
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip">支持 .xlsx / .xls 格式文件，请先下载模板填写数据</div>
        </template>
      </el-upload>
      <div class="import-actions">
        <el-button @click="handleDownloadTemplate"><i class="el-icon-download"></i> 下载模板</el-button>
        <el-button type="primary" @click="handleImportSubmit" :disabled="!importFile"><i class="el-icon-upload2"></i> 确认导入</el-button>
      </div>
    </div>
  </el-dialog>
  <!-- LC_DYNAMIC_END -->
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from "@/components/Pagination";
import FileUpload from "@/components/FileUpload";

const route = useRoute();
const router = useRouter();

// ============ 主表配置 ============
const tableName = ref('lc_ctgl');

// ============ 左侧分类卡片数据 ============
const categoryList = ref([
  { id: 0, name: '全部错题', icon: 'el-icon-document', count: 26 },
  { id: 1, name: '分类1', icon: 'el-icon-collection', count: 12 },
  { id: 2, name: '分类2', icon: 'el-icon-folder', count: 14 }
]);
const activeCategory = ref(0);

// ============ 关联数据（模拟） ============
const studentList = ref([
  { id: 1, nick_name: '张明', user_name: 'zhangming' },
  { id: 2, nick_name: '李华', user_name: 'lihua' },
  { id: 3, nick_name: '王芳', user_name: 'wangfang' },
  { id: 4, nick_name: '赵强', user_name: 'zhaoqiang' },
  { id: 5, nick_name: '刘洋', user_name: 'liuyang' },
  { id: 6, nick_name: '陈静', user_name: 'chenjing' },
  { id: 7, nick_name: '杨磊', user_name: 'yanglei' },
  { id: 8, nick_name: '周敏', user_name: 'zhoumin' }
]);

const questionMap = {
  'ST001': '二次函数求值',
  'ST002': '三角函数基础',
  'ST003': '概率统计初步',
  'ST004': '导数与极值',
  'ST005': '数列求和',
  'ST006': '解析几何-椭圆',
  'ST007': '立体几何-体积',
  'ST008': '不等式证明',
  'ST009': '向量运算',
  'ST010': '极限与连续',
  'ST011': '积分应用',
  'ST012': '矩阵运算'
};

const paperMap = {
  'SJ001': '期中考试数学卷',
  'SJ002': '期末考试数学卷',
  'SJ003': '单元测试-二次函数',
  'SJ004': '模拟考试-综合卷',
  'SJ005': '章节练习-三角函数',
  'SJ006': '月考-概率统计',
  'SJ007': '周测-导数',
  'SJ008': '综合测评卷'
};

const categoryMap = {
  1: '分类1',
  2: '分类2'
};

// ============ 查询参数 ============
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  category_id: null,
  sfjg: null,
  ksid: '',
  ctsj: ''
});

const advancedParams = reactive({
  title: '',
  category_id: null,
  sfjg: null,
  ksid: '',
  stid: '',
  sjid: '',
  dtid: '',
  ctsj: '',
  jzsj: '',
  summary: ''
});

// ============ 列表数据 ============
const dataList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRows = ref([]);

// ============ 弹窗状态 ============
const dialogVisible = ref(false);
const dialogTitle = ref('');
const formMode = ref('add'); // add / edit / view
const formRef = ref(null);
const drawerVisible = ref(false);
const importVisible = ref(false);
const importFile = ref(null);
const uploadRef = ref(null);

// ============ 表单数据 ============
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  ksid: null,
  stid: '',
  sjid: '',
  dtid: '',
  ctsj: '',
  cwcs: 0,
  sfjg: 0,
  jzsj: ''
});

// ============ 表单校验规则 ============
const rules = {
  title: [{ required: true, message: '请输入答卷ID', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择类别', trigger: 'change' }],
  ksid: [{ required: true, message: '请选择考生', trigger: 'change' }],
  stid: [{ required: true, message: '请输入试题ID', trigger: 'blur' }],
  sjid: [{ required: true, message: '请输入试卷ID', trigger: 'blur' }],
  ctsj: [{ required: true, message: '请选择错题时间', trigger: 'change' }],
  cwcs: [{ required: true, message: '请输入错误次数', trigger: 'blur' }]
};

// ============ Mock 数据生成 ============
const generateMockData = () => {
  const mockRows = [];
  const students = [1, 2, 3, 4, 5, 6, 7, 8];
  const questions = ['ST001', 'ST002', 'ST003', 'ST004', 'ST005', 'ST006', 'ST007', 'ST008', 'ST009', 'ST010', 'ST011', 'ST012'];
  const papers = ['SJ001', 'SJ002', 'SJ003', 'SJ004', 'SJ005', 'SJ006', 'SJ007', 'SJ008'];
  const categories = [1, 2];
  const dates = ['2026-08-25', '2026-08-24', '2026-08-23', '2026-08-22', '2026-08-21', '2026-08-20', '2026-08-19', '2026-08-18', '2026-08-17', '2026-08-16', '2026-08-15', '2026-08-14', '2026-08-13', '2026-08-12', '2026-08-11'];
  const errorCounts = [1, 2, 3, 4, 5, 6, 7, 8, 2, 3, 4, 5, 6, 3, 4];
  const corrected = [0, 1, 0, 1, 0, 1, 0, 1, 0, 0, 1, 0, 1, 0, 1];
  
  for (let i = 0; i < 26; i++) {
    const sIdx = i % students.length;
    const qIdx = i % questions.length;
    const pIdx = i % papers.length;
    const cIdx = i % categories.length;
    const dIdx = i % dates.length;
    const cwcs = errorCounts[i % errorCounts.length];
    const sfjg = corrected[i % corrected.length];
    mockRows.push({
      id: i + 1,
      title: `DJ${String(i + 1).padStart(4, '0')}`,
      summary: i % 3 === 0 ? '考生在该题目上反复出错，需要重点关注知识点' : i % 3 === 1 ? '建议进行专项练习' : '已安排辅导',
      category_id: categories[cIdx],
      attachment: '',
      ksid: students[sIdx],
      stid: questions[qIdx],
      sjid: papers[pIdx],
      dtid: `DT${String((i % 5) + 1).padStart(3, '0')}`,
      ctsj: dates[dIdx],
      cwcs: cwcs,
      sfjg: sfjg,
      jzsj: sfjg === 1 ? '2026-08-28' : ''
    });
  }
  return mockRows;
};

const allMockData = ref(generateMockData());

// ============ 辅助方法 ============
const getStudentName = (ksid) => {
  const stu = studentList.value.find(s => s.id === ksid);
  return stu ? stu.nick_name : `用户${ksid}`;
};

const getQuestionName = (stid) => {
  return questionMap[stid] || stid || '未知试题';
};

const getPaperName = (sjid) => {
  return paperMap[sjid] || sjid || '未知试卷';
};

const getCategoryName = (categoryId) => {
  return categoryMap[categoryId] || `分类${categoryId}`;
};

// ============ 获取列表数据 ============
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filtered = [...allMockData.value];

    // 左侧类别筛选
    if (activeCategory.value !== 0) {
      filtered = filtered.filter(item => item.category_id === activeCategory.value);
    }

    // 查询条件过滤
    if (queryParams.category_id !== null && queryParams.category_id !== undefined && queryParams.category_id !== '') {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.sfjg !== null && queryParams.sfjg !== undefined && queryParams.sfjg !== '') {
      filtered = filtered.filter(item => item.sfjg === queryParams.sfjg);
    }
    if (queryParams.ksid) {
      filtered = filtered.filter(item => {
        const stuName = getStudentName(item.ksid);
        return stuName.includes(queryParams.ksid) || String(item.ksid).includes(queryParams.ksid);
      });
    }
    if (queryParams.ctsj) {
      filtered = filtered.filter(item => item.ctsj === queryParams.ctsj);
    }

    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

// ============ 左侧分类点击 ============
const handleCategoryClick = (cat) => {
  activeCategory.value = cat.id;
  queryParams.pageNum = 1;
  getList();
};

// ============ 查询操作 ============
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
  ElMessage.success('查询完成');
};

const handleReset = () => {
  queryParams.category_id = null;
  queryParams.sfjg = null;
  queryParams.ksid = '';
  queryParams.ctsj = '';
  queryParams.pageNum = 1;
  activeCategory.value = 0;
  getList();
  ElMessage.info('已重置查询条件');
};

const handleAdvancedQuery = () => {
  Object.assign(queryParams, {
    category_id: advancedParams.category_id,
    sfjg: advancedParams.sfjg,
    ksid: advancedParams.ksid,
    ctsj: advancedParams.ctsj
  });
  if (advancedParams.title) {
    // title字段用于过滤答卷ID
    queryParams.title = advancedParams.title;
  }
  if (advancedParams.stid) {
    queryParams.stid = advancedParams.stid;
  }
  if (advancedParams.sjid) {
    queryParams.sjid = advancedParams.sjid;
  }
  if (advancedParams.dtid) {
    queryParams.dtid = advancedParams.dtid;
  }
  queryParams.pageNum = 1;
  drawerVisible.value = false;
  getList();
  ElMessage.success('高级查询完成');
};

const handleAdvancedReset = () => {
  Object.keys(advancedParams).forEach(key => {
    advancedParams[key] = key === 'category_id' || key === 'sfjg' ? null : '';
  });
};

// ============ 表格选择 ============
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// ============ 添加/修改/查看 ============
const resetForm = () => {
  form.id = null;
  form.title = '';
  form.summary = '';
  form.category_id = null;
  form.attachment = '';
  form.ksid = null;
  form.stid = '';
  form.sjid = '';
  form.dtid = '';
  form.ctsj = '';
  form.cwcs = 0;
  form.sfjg = 0;
  form.jzsj = '';
};

const handleAdd = () => {
  formMode.value = 'add';
  dialogTitle.value = '添加错题记录';
  resetForm();
  dialogVisible.value = true;
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录进行修改');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'edit';
  dialogTitle.value = '修改错题记录';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    summary: row.summary,
    category_id: row.category_id,
    attachment: row.attachment || '',
    ksid: row.ksid,
    stid: row.stid,
    sjid: row.sjid,
    dtid: row.dtid,
    ctsj: row.ctsj,
    cwcs: row.cwcs,
    sfjg: row.sfjg,
    jzsj: row.jzsj || ''
  });
  dialogVisible.value = true;
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录进行查看');
    return;
  }
  const row = selectedRows.value[0];
  formMode.value = 'view';
  dialogTitle.value = '查看错题详情';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    summary: row.summary,
    category_id: row.category_id,
    attachment: row.attachment || '',
    ksid: row.ksid,
    stid: row.stid,
    sjid: row.sjid,
    dtid: row.dtid,
    ctsj: row.ctsj,
    cwcs: row.cwcs,
    sfjg: row.sfjg,
    jzsj: row.jzsj || ''
  });
  dialogVisible.value = true;
};

const handleViewByLink = (row) => {
  formMode.value = 'view';
  dialogTitle.value = '查看错题详情';
  Object.assign(form, {
    id: row.id,
    title: row.title,
    summary: row.summary,
    category_id: row.category_id,
    attachment: row.attachment || '',
    ksid: row.ksid,
    stid: row.stid,
    sjid: row.sjid,
    dtid: row.dtid,
    ctsj: row.ctsj,
    cwcs: row.cwcs,
    sfjg: row.sfjg,
    jzsj: row.jzsj || ''
  });
  dialogVisible.value = true;
};

// ============ 提交表单 ============
const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    // 模拟API调用
    setTimeout(() => {
      if (formMode.value === 'edit') {
        const idx = allMockData.value.findIndex(item => item.id === form.id);
        if (idx !== -1) {
          allMockData.value[idx] = { ...form };
        }
        ElMessage.success('修改成功');
      } else {
        const newId = Math.max(...allMockData.value.map(item => item.id), 0) + 1;
        allMockData.value.unshift({ ...form, id: newId });
        ElMessage.success('添加成功');
      }
      dialogVisible.value = false;
      getList();
    }, 500);
  } catch (err) {
    ElMessage.warning('请完善必填字段');
  }
};

// ============ 弹窗关闭刷新 ============
const handleDialogClose = () => {
  getList();
};

// ============ 导入导出 ============
const handleDownloadTemplate = () => {
  const templateUrl = `/lowCode/data/${tableName.value}/importTemplate`;
  window.open(templateUrl, '_blank');
  ElMessage.info('正在下载导入模板...');
};

const handleFileChange = (file) => {
  importFile.value = file.raw;
};

const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要上传的文件');
    return;
  }
  // 模拟导入
  setTimeout(() => {
    ElMessage.success('导入成功');
    importVisible.value = false;
    importFile.value = null;
    if (uploadRef.value) {
      uploadRef.value.clearFiles();
    }
    getList();
  }, 800);
};

const handleImportDialogClose = () => {
  importFile.value = null;
  if (uploadRef.value) {
    uploadRef.value.clearFiles();
  }
  getList();
};

const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.category_id !== null && queryParams.category_id !== undefined && queryParams.category_id !== '') {
    params.append('category_id', queryParams.category_id);
  }
  if (queryParams.sfjg !== null && queryParams.sfjg !== undefined && queryParams.sfjg !== '') {
    params.append('sfjg', queryParams.sfjg);
  }
  if (queryParams.ksid) {
    params.append('ksid', queryParams.ksid);
  }
  if (queryParams.ctsj) {
    params.append('ctsj', queryParams.ctsj);
  }
  const exportUrl = `/lowCode/data/${tableName.value}/export?${params.toString()}`;
  window.open(exportUrl, '_blank');
  ElMessage.success('导出任务已提交');
};

// ============ 批量纠正 ============
const handleBatchCorrect = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请至少选择一条记录');
    return;
  }
  try {
    await ElMessageBox.confirm(
      `确认将选中的 ${selectedRows.value.length} 条错题记录标记为已纠正？`,
      '批量纠正确认',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
    );
    // 模拟更新
    const selectedIds = selectedRows.value.map(row => row.id);
    allMockData.value = allMockData.value.map(item => {
      if (selectedIds.includes(item.id)) {
        return { ...item, sfjg: 1, jzsj: '2026-08-28' };
      }
      return item;
    });
    ElMessage.success(`已纠正 ${selectedIds.length} 条记录`);
    selectedRows.value = [];
    getList();
  } catch (err) {
    // 用户取消
  }
};

// ============ 初始化 ============
onMounted(() => {
  getList();
});
</script>

<style scoped>
.app-wrapper {
  display: flex;
  gap: 16px;
  padding: 16px;
  min-height: calc(100vh - 80px);
  background: #f5f7fa;
}

/* 左侧快捷筛选卡片 */
.left-sidebar {
  width: 200px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.category-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  background: #fff;
  border: 2px solid #e4e7ed;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  user-select: none;
}

.category-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.15);
  transform: translateY(-1px);
}

.category-card.active {
  border-color: #409eff;
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.25);
}

.card-icon {
  font-size: 18px;
  color: #409eff;
}

.card-label {
  flex: 1;
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.card-count {
  font-size: 12px;
  color: #909399;
  background: #f0f2f5;
  padding: 2px 8px;
  border-radius: 10px;
}

.category-card.active .card-count {
  background: #409eff;
  color: #fff;
}

/* 右侧内容 */
.right-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

/* 查询+按钮区域 */
.query-toolbar {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
  margin-right: 8px;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
}

/* 表格区域 */
.table-wrapper {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  flex: 1;
  overflow: hidden;
}

.table-wrapper :deep(.el-table) {
  border-radius: 6px;
}

.table-wrapper :deep(.el-table th) {
  background: #f5f7fa;
  color: #303133;
  font-weight: 600;
}

.table-wrapper :deep(.el-table .el-link) {
  font-weight: 500;
}

/* 高级查询抽屉 */
.advanced-form {
  padding: 8px 0;
}

.advanced-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

/* 导入弹窗 */
.import-content {
  padding: 10px 0;
}

.import-content :deep(.el-upload) {
  width: 100%;
}

.import-content :deep(.el-upload-dragger) {
  padding: 30px 20px;
}

.import-actions {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 滚动条样式 */
.table-wrapper {
  scrollbar-width: thin;
  scrollbar-color: #c0c4cc transparent;
}

.table-wrapper::-webkit-scrollbar {
  width: 6px;
}

.table-wrapper::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}
</style>


















































































































































































































































































































































































































































































































