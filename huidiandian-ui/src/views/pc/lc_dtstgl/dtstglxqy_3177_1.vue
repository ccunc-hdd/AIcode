<template>
  <title>大题试题管理详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="大题试题管理,在线考试,试题关联">
  <meta name="description" content="大题试题管理详情页用于维护大题与试题的关联关系，支持选择试题、所属大题，查看试题选项，保存与提交数据。">
  <div class="app-container">
    <!-- 顶部操作栏 -->
    <div class="toolbar">
      <el-button type="primary" icon="el-icon-check" @click="handleSave">保存</el-button>
      <el-button type="success" icon="el-icon-s-promotion" @click="handleSubmit">提交</el-button>
      <el-button icon="el-icon-back" @click="goBack">返回</el-button>
    </div>

    <!-- 基础信息分组 -->
    <el-collapse v-model="activeCollapse" class="lc-collapse">
      <el-collapse-item name="baseInfo">
        <template #title>
          <div class="collapse-title">
            <i class="el-icon-info"></i>
            <span>基础信息</span>
            <i class="el-icon-arrow-down collapse-arrow"></i>
          </div>
        </template>
        <!-- LC_DYNAMIC_START: form_lc_dtstgl_base -->
        <el-form ref="baseFormRef" :model="form" :rules="baseRules" label-width="110px"
                 data-lc-type="form" data-lc-table="lc_dtstgl" data-lc-desc="大题试题管理基础信息表单">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="所属大题" prop="dt_id">
                <el-input v-model="form.dt_id" readonly placeholder="点击选择所属大题" @click.native="openDtDialog">
                  <template #append>
                    <el-button icon="el-icon-search" @click="openDtDialog"></el-button>
                  </template>
                </el-input>
                <div v-if="currentDt" class="link-text" @click="goToDtDetail">{{ currentDt.title }}</div>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="试题名称" prop="title">
                <el-input v-model="form.title" readonly placeholder="点击选择试题" @click.native="openStDialog('single')">
                  <template #append>
                    <el-button icon="el-icon-search" @click="openStDialog('single')"></el-button>
                  </template>
                </el-input>
                <div v-if="currentSt" class="link-text" @click="goToStDetail">{{ currentSt.title }}</div>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="序号" prop="xh">
                <el-input-number v-model="form.xh" :min="1" :max="999" controls-position="right" style="width:100%;"></el-input-number>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="大题编号">
                <span v-if="currentDt">{{ currentDt.dtbh }}</span>
                <span v-else>—</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="试题编号">
                <span v-if="currentSt">{{ currentSt.stbh }}</span>
                <span v-else>—</span>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-collapse-item>

      <!-- 试题属性分组 -->
      <el-collapse-item name="stAttr">
        <template #title>
          <div class="collapse-title">
            <i class="el-icon-s-grid"></i>
            <span>试题属性</span>
            <i class="el-icon-arrow-down collapse-arrow"></i>
          </div>
        </template>
        <!-- LC_DYNAMIC_START: form_lc_dtstgl_attr -->
        <el-form ref="attrFormRef" :model="form" label-width="110px"
                 data-lc-type="form" data-lc-table="lc_dtstgl" data-lc-desc="试题属性展示表单">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="试题类型">
                <span v-if="currentSt">{{ currentSt.stlx }}</span>
                <span v-else>—</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="难度等级">
                <span v-if="currentSt">{{ currentSt.nddj }}</span>
                <span v-else>—</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="建议分数">
                <span v-if="currentSt">{{ currentSt.sjfs }}</span>
                <span v-else>—</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="试题分类">
                <span v-if="currentSt">{{ currentSt.categoryText }}</span>
                <span v-else>—</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否启用">
                <el-switch v-model="currentStSfqy" :disabled="true"></el-switch>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-collapse-item>

      <!-- 试题内容与答案分组 -->
      <el-collapse-item name="stContent">
        <template #title>
          <div class="collapse-title">
            <i class="el-icon-document"></i>
            <span>试题内容与答案</span>
            <i class="el-icon-arrow-down collapse-arrow"></i>
          </div>
        </template>
        <!-- LC_DYNAMIC_START: form_lc_dtstgl_content -->
        <div data-lc-type="form" data-lc-table="lc_dtstgl" data-lc-desc="试题内容与答案展示区">
          <el-row :gutter="20">
            <el-col :span="24">
              <div class="field-label">试题内容：</div>
              <div class="field-value rich-text" v-html="currentSt ? currentSt.stnr : '—'"></div>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <div class="field-label">参考答案：</div>
              <div class="field-value rich-text" v-html="currentSt ? currentSt.da : '—'"></div>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <div class="field-label">解析：</div>
              <div class="field-value rich-text" v-html="currentSt ? currentSt.jx : '—'"></div>
            </el-col>
          </el-row>
          <el-divider content-position="left">试题选项列表</el-divider>
          <!-- 试题选项表格 -->
          <el-table :data="stxxList" border stripe style="width:100%"
                    data-lc-type="table" data-lc-table="lc_stxx" data-lc-desc="试题选项列表">
            <el-table-column prop="xxbh" label="选项编号" width="100"></el-table-column>
            <el-table-column prop="xxnr" label="选项内容"></el-table-column>
            <el-table-column prop="sfzq" label="是否正确" width="100">
              <template #default="{ row }">
                <el-tag v-if="row.sfzq" type="success" size="small">正确</el-tag>
                <el-tag v-else type="info" size="small">错误</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="xxpx" label="选项排序" width="100"></el-table-column>
          </el-table>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-collapse-item>

      <!-- 关联及审核信息分组 -->
      <el-collapse-item name="auditInfo">
        <template #title>
          <div class="collapse-title">
            <i class="el-icon-user"></i>
            <span>关联及审核信息</span>
            <i class="el-icon-arrow-down collapse-arrow"></i>
          </div>
        </template>
        <!-- LC_DYNAMIC_START: info_lc_dtstgl_audit -->
        <div data-lc-type="list" data-lc-desc="关联及审核信息展示">
          <el-row :gutter="20">
            <el-col :span="8">
              <div class="field-label">创建者：</div>
              <div class="field-value">{{ detailInfo.createByName || '—' }}</div>
            </el-col>
            <el-col :span="8">
              <div class="field-label">创建部门：</div>
              <div class="field-value">{{ detailInfo.createDeptName || '—' }}</div>
            </el-col>
            <el-col :span="8">
              <div class="field-label">创建单位：</div>
              <div class="field-value">{{ detailInfo.createCompanyName || '—' }}</div>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <div class="field-label">创建时间：</div>
              <div class="field-value">{{ detailInfo.createTime || '—' }}</div>
            </el-col>
            <el-col :span="8">
              <div class="field-label">修改时间：</div>
              <div class="field-value">{{ detailInfo.updateTime || '—' }}</div>
            </el-col>
            <el-col :span="8">
              <div class="field-label">数据审核状态：</div>
              <div class="field-value">
                <el-tag :type="auditStatusTag">{{ auditStatusText }}</el-tag>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <div class="field-label">逻辑删除标识：</div>
              <div class="field-value">{{ detailInfo.delFlag || '未删除' }}</div>
            </el-col>
          </el-row>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-collapse-item>
    </el-collapse>

    <!-- 选择题库试题弹窗 -->
    <el-dialog v-model="stDialogVisible" :title="stDialogTitle" width="900px"
               destroy-on-close @close="handleStDialogClose">
      <!-- LC_DYNAMIC_START: query_lc_stgl -->
      <el-form :inline="true" :model="stQueryParams" class="demo-form-inline"
               data-lc-type="query" data-lc-desc="试题查询过滤">
        <el-form-item label="试题分类">
          <el-select v-model="stQueryParams.category_id" placeholder="请选择" clearable style="width:160px;">
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="试题类型">
          <el-select v-model="stQueryParams.stlx" placeholder="请选择" clearable style="width:160px;">
            <el-option label="单选题" value="single"></el-option>
            <el-option label="多选题" value="multiple"></el-option>
            <el-option label="判断题" value="judge"></el-option>
            <el-option label="填空题" value="fill"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="难度等级">
          <el-select v-model="stQueryParams.nddj" placeholder="请选择" clearable style="width:160px;">
            <el-option label="简单" value="easy"></el-option>
            <el-option label="中等" value="medium"></el-option>
            <el-option label="困难" value="hard"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="searchStList">查询</el-button>
          <el-button icon="el-icon-refresh" @click="resetStQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <!-- LC_DYNAMIC_START: table_lc_stgl -->
      <el-table ref="stTableRef" :data="stList" border stripe highlight-current-row
                @row-click="handleStRowClick" @selection-change="handleStSelectionChange"
                data-lc-type="table" data-lc-table="lc_stgl" data-lc-desc="试题列表">
        <el-table-column v-if="stDialogMode === 'multiple'" type="selection" width="55"></el-table-column>
        <el-table-column prop="title" label="试题名称" min-width="180"></el-table-column>
        <el-table-column prop="stbh" label="试题编号" width="120"></el-table-column>
        <el-table-column prop="stlx" label="试题类型" width="100"></el-table-column>
        <el-table-column prop="nddj" label="难度等级" width="100"></el-table-column>
        <el-table-column prop="sjfs" label="建议分数" width="100"></el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <el-pagination
        v-model:current-page="stPage"
        v-model:page-size="stPageSize"
        :total="stTotal"
        layout="total, prev, pager, next"
        style="margin-top:10px; text-align:right;"
        @current-change="loadStList">
      </el-pagination>
      <template #footer>
        <el-button @click="stDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmStSelection">确定</el-button>
      </template>
    </el-dialog>

    <!-- 选择所属大题弹窗 -->
    <el-dialog v-model="dtDialogVisible" title="选择所属大题" width="800px"
               destroy-on-close @close="handleDtDialogClose">
      <!-- LC_DYNAMIC_START: table_lc_dtgl -->
      <el-table ref="dtTableRef" :data="dtList" border stripe highlight-current-row
                @row-click="handleDtRowClick"
                data-lc-type="table" data-lc-table="lc_dtgl" data-lc-desc="大题列表">
        <el-table-column prop="title" label="大题名称" min-width="160"></el-table-column>
        <el-table-column prop="dtbh" label="大题编号" width="120"></el-table-column>
        <el-table-column prop="categoryText" label="题型" width="120"></el-table-column>
        <el-table-column prop="mrfz" label="每题分值" width="100"></el-table-column>
        <el-table-column prop="tmsl" label="题数" width="80"></el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <el-pagination
        v-model:current-page="dtPage"
        v-model:page-size="dtPageSize"
        :total="dtTotal"
        layout="total, prev, pager, next"
        style="margin-top:10px; text-align:right;"
        @current-change="loadDtList">
      </el-pagination>
      <template #footer>
        <el-button @click="dtDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmDtSelection">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request'; // 假设有 request 工具

const route = useRoute();
const router = useRouter();

// 主表名称
const tableName = ref('lc_dtstgl');

// 表单数据
const form = reactive({
  id: null,
  title: '',   // 试题ID/名称
  dt_id: '',   // 大题ID
  xh: 1        // 序号
});

// 校验规则
const baseRules = {
  title: [{ required: true, message: '请选择试题', trigger: 'change' }],
  dt_id: [{ required: true, message: '请选择所属大题', trigger: 'change' }],
  xh: [{ required: true, message: '请输入序号', trigger: 'blur' }]
};

// 折叠面板激活项
const activeCollapse = ref(['baseInfo', 'stAttr', 'stContent', 'auditInfo']);

// 当前关联的试题和大题信息
const currentSt = ref(null);
const currentDt = ref(null);
const currentStSfqy = ref(false);

// 试题选项列表
const stxxList = ref([]);

// 详情信息（关联及审核分组）
const detailInfo = reactive({
  createByName: '张三',
  createDeptName: '技术部',
  createCompanyName: '某科技公司',
  createTime: '2026-08-20 10:30:00',
  updateTime: '2026-08-22 14:20:00',
  auditStatus: '2', // 0待提交 1审核中 2已通过 3已驳回
  delFlag: '未删除'
});

const auditStatusText = computed(() => {
  const map = { '0': '待审核', '1': '审核中', '2': '已审核', '3': '已驳回' };
  return map[detailInfo.auditStatus] || '待审核';
});
const auditStatusTag = computed(() => {
  const map = { '0': 'warning', '1': 'primary', '2': 'success', '3': 'danger' };
  return map[detailInfo.auditStatus] || 'warning';
});

// ==================== 试题选择弹窗 ====================
const stDialogVisible = ref(false);
const stDialogMode = ref('single'); // 'single' 单选, 'multiple' 多选
const stDialogTitle = computed(() => stDialogMode.value === 'single' ? '选择试题' : '批量选择试题');
const stQueryParams = reactive({
  category_id: null,
  stlx: null,
  nddj: null
});
const stList = ref([]);
const stPage = ref(1);
const stPageSize = ref(10);
const stTotal = ref(0);
const selectedStRows = ref([]); // 表格选中行（多选）
const currentSelectedSt = ref(null); // 单行选中（单选）

// 分类选项模拟
const categoryOptions = ref([
  { id: 1, name: '分类一' },
  { id: 2, name: '分类二' },
  { id: 3, name: '分类三' }
]);

// 加载试题列表
const loadStList = async () => {
  // 模拟请求
  const mockSts = [
    { id: 101, title: '什么是Vue？', stbh: 'ST001', stlx: '单选题', nddj: '简单', sjfs: 5, category_id: 1, stnr: '<p>Vue是一款前端框架</p>', da: '<p>A</p>', jx: '<p>常识</p>', sfqy: true },
    { id: 102, title: 'Vue3新特性', stbh: 'ST002', stlx: '多选题', nddj: '中等', sjfs: 10, category_id: 2, stnr: '<p>Vue3引入了哪些新特性？</p>', da: '<p>A,B,C</p>', jx: '<p>详见官方文档</p>', sfqy: true },
    { id: 103, title: '判断正误', stbh: 'ST003', stlx: '判断题', nddj: '困难', sjfs: 5, category_id: 3, stnr: '<p>Vue是MVC框架</p>', da: '<p>错误</p>', jx: '<p>Vue是MVVM</p>', sfqy: true },
    { id: 104, title: '填写答案', stbh: 'ST004', stlx: '填空题', nddj: '简单', sjfs: 5, category_id: 1, stnr: '<p>Vue的指令以 ____ 开头</p>', da: '<p>v-</p>', jx: '<p>基础</p>', sfqy: true },
    { id: 105, title: '计算属性', stbh: 'ST005', stlx: '单选题', nddj: '中等', sjfs: 5, category_id: 2, stnr: '<p>计算属性基于什么缓存？</p>', da: '<p>依赖</p>', jx: '<p>响应式依赖</p>', sfqy: false },
  ];
  const filtered = mockSts.filter(item => {
    if (stQueryParams.category_id && item.category_id !== stQueryParams.category_id) return false;
    if (stQueryParams.stlx && item.stlx !== stQueryParams.stlx) return false;
    if (stQueryParams.nddj && item.nddj !== stQueryParams.nddj) return false;
    return true;
  });
  stTotal.value = filtered.length;
  const start = (stPage.value - 1) * stPageSize.value;
  stList.value = filtered.slice(start, start + stPageSize.value);
  // 清空选择
  if (stDialogMode.value === 'single') {
    currentSelectedSt.value = null;
  } else {
    selectedStRows.value = [];
  }
};

const searchStList = () => {
  stPage.value = 1;
  loadStList();
};

const resetStQuery = () => {
  stQueryParams.category_id = null;
  stQueryParams.stlx = null;
  stQueryParams.nddj = null;
  searchStList();
};

const handleStRowClick = (row) => {
  if (stDialogMode.value === 'single') {
    currentSelectedSt.value = row;
  }
};

const handleStSelectionChange = (selection) => {
  if (stDialogMode.value === 'multiple') {
    selectedStRows.value = selection;
  }
};

const confirmStSelection = () => {
  if (stDialogMode.value === 'single') {
    if (!currentSelectedSt.value) {
      ElMessage.warning('请选择一条试题');
      return;
    }
    // 回填表单
    form.title = currentSelectedSt.value.title; // 试题名称或ID
    currentSt.value = currentSelectedSt.value;
    // 加载选项
    loadStxx(currentSelectedSt.value.id);
    stDialogVisible.value = false;
  } else {
    if (selectedStRows.value.length === 0) {
      ElMessage.warning('请选择至少一条试题');
      return;
    }
    // 批量选择，这里简化：仅提示，实际可批量创建
    ElMessage.info(`已选择 ${selectedStRows.value.length} 条试题，批量创建功能模拟`);
    stDialogVisible.value = false;
  }
};

const openStDialog = (mode) => {
  stDialogMode.value = mode;
  stDialogVisible.value = true;
  searchStList();
};

const handleStDialogClose = () => {
  // 弹窗关闭后刷新详情（可选）
  // 对于选择弹窗，关闭后不需要刷新主数据，但按规则需要刷新，可调用getDetail
  getDetail();
};

// ==================== 大题选择弹窗 ====================
const dtDialogVisible = ref(false);
const dtList = ref([]);
const dtPage = ref(1);
const dtPageSize = ref(10);
const dtTotal = ref(0);
const currentSelectedDt = ref(null);

const loadDtList = async () => {
  // 模拟数据
  const mockDts = [
    { id: 1, title: '第一章 选择题', dtbh: 'DT001', categoryText: '单选题', ctfs: '随机', mrfz: 5, tmsl: 10 },
    { id: 2, title: '第二章 判断题', dtbh: 'DT002', categoryText: '判断题', ctfs: '随机', mrfz: 5, tmsl: 10 },
    { id: 3, title: '第三章 填空题', dtbh: 'DT003', categoryText: '填空题', ctfs: '手动', mrfz: 10, tmsl: 5 },
  ];
  dtTotal.value = mockDts.length;
  const start = (dtPage.value - 1) * dtPageSize.value;
  dtList.value = mockDts.slice(start, start + dtPageSize.value);
  currentSelectedDt.value = null;
};

const handleDtRowClick = (row) => {
  currentSelectedDt.value = row;
};

const confirmDtSelection = () => {
  if (!currentSelectedDt.value) {
    ElMessage.warning('请选择一条大题');
    return;
  }
  form.dt_id = currentSelectedDt.value.id.toString();
  currentDt.value = currentSelectedDt.value;
  dtDialogVisible.value = false;
};

const openDtDialog = () => {
  dtDialogVisible.value = true;
  loadDtList();
};

const handleDtDialogClose = () => {
  getDetail();
};

// ==================== 试题选项加载 ====================
const loadStxx = async (stId) => {
  // 模拟加载选项
  const mockOptions = [
    { xxbh: 'A', xxnr: '选项A内容', sfzq: true, xxpx: 1 },
    { xxbh: 'B', xxnr: '选项B内容', sfzq: false, xxpx: 2 },
    { xxbh: 'C', xxnr: '选项C内容', sfzq: false, xxpx: 3 },
    { xxbh: 'D', xxnr: '选项D内容', sfzq: false, xxpx: 4 },
  ];
  stxxList.value = mockOptions;
};

// ==================== 详情加载 ====================
const getDetail = async () => {
  // 模拟根据路由id获取详情
  const id = route.query.id;
  if (id) {
    // 模拟已有数据
    form.id = Number(id);
    form.title = '什么是Vue？';
    form.dt_id = '1';
    form.xh = 1;
    currentSt.value = { id: 101, title: '什么是Vue？', stbh: 'ST001', stlx: '单选题', nddj: '简单', sjfs: 5, category_id: 1, categoryText: '分类一', stnr: '<p>Vue是一款前端框架</p>', da: '<p>A</p>', jx: '<p>常识</p>', sfqy: true };
    currentDt.value = { id: 1, title: '第一章 选择题', dtbh: 'DT001', categoryText: '单选题', ctfs: '随机', mrfz: 5, tmsl: 10 };
    currentStSfqy.value = currentSt.value.sfqy;
    loadStxx(currentSt.value.id);
  } else {
    // 新增模式，可无数据
  }
};

// ==================== 保存与提交 ====================
const handleSave = async () => {
  // 校验表单
  try {
    await baseFormRef.value.validate();
  } catch (e) {
    ElMessage.warning('请完善必填项');
    return;
  }
  // 校验同一大题下试题不允许重复（模拟）
  // 调用保存接口
  const res = await request({
    url: `/lowCode/data/${tableName.value}`,
    method: form.id ? 'put' : 'post',
    data: form
  });
  if (res.code === 200) {
    ElMessage.success('保存成功');
    getDetail(); // 刷新
  } else {
    ElMessage.error(res.msg || '保存失败');
  }
};

const handleSubmit = async () => {
  // 先保存，再提交审核（模拟）
  await handleSave();
  // 提交审核更新状态（模拟）
  ElMessage.success('提交成功，已进入审核流程');
  detailInfo.auditStatus = '1';
};

// ==================== 跳转 ====================
const goBack = () => {
  router.back();
};

const goToDtDetail = () => {
  if (currentDt.value && currentDt.value.id) {
    router.push({ path: '/onlineExam/dtglDetail', query: { id: currentDt.value.id, noLayout: 1 } });
  }
};

const goToStDetail = () => {
  if (currentSt.value && currentSt.value.id) {
    router.push({ path: '/onlineExam/stglDetail', query: { id: currentSt.value.id, noLayout: 1 } });
  }
};

// ==================== 初始化 ====================
onMounted(() => {
  getDetail();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
  background: #f0f2f5;
  min-height: 100vh;
}
.toolbar {
  margin-bottom: 20px;
  display: flex;
  gap: 10px;
}
.collapse-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: bold;
  font-size: 15px;
  width: 100%;
}
.collapse-title i:first-child {
  color: #409EFF;
}
.collapse-arrow {
  margin-left: auto;
  transition: transform 0.3s;
}
.el-collapse-item.is-active .collapse-arrow {
  transform: rotate(180deg);
}
.link-text {
  color: #409EFF;
  cursor: pointer;
  font-size: 14px;
  margin-top: 5px;
}
.link-text:hover {
  text-decoration: underline;
}
.field-label {
  font-size: 14px;
  font-weight: bold;
  color: #606266;
  margin-bottom: 5px;
}
.field-value {
  font-size: 14px;
  color: #333;
  line-height: 1.5;
}
.rich-text {
  background: #f9f9f9;
  padding: 10px;
  border-radius: 4px;
}
.demo-form-inline .el-form-item {
  margin-bottom: 10px;
}
</style>


















































































































































































































































































































































































































































































































