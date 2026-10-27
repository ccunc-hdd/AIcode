<template>
  <title>试题管理 - 在线学习考试系统</title>
  <meta name="keywords" content="试题管理,在线考试,题库管理,试题选项">
  <meta name="description" content="在线学习考试系统试题管理页面，用于管理题库节点下的试题资源，支持试题新增编辑删除导入导出及选项维护。">

  <div class="app-container stgl-container">
    <!-- 左侧分类树 -->
    <div class="left-tree-panel">
      <div class="tree-card-header">
        <i class="fa-solid fa-folder-tree"></i>
        <span>试题分类</span>
      </div>
      <!-- LC_DYNAMIC_START: tree_lc_stgl_category_id -->
      <el-tree
        ref="categoryTreeRef"
        :data="categoryTreeData"
        :props="categoryTreeProps"
        node-key="id"
        :default-expand-all="true"
        :expand-on-click-node="false"
        highlight-current
        :current-node-key="currentCategoryNodeKey"
        class="category-tree"
        @node-click="handleTreeNodeClick"
        data-lc-type="tree"
        data-lc-category-type="lc_stgl_category_id"
        data-lc-desc="试题分类树"
      >
        <template #default="{ data }">
          <div class="tree-node-card" :class="{ 'is-active': currentCategoryNodeKey === data.id }">
            <i class="fa-solid" :class="data.id === 0 ? 'fa-list' : 'fa-folder'"></i>
            <span class="node-label">{{ data.name }}</span>
          </div>
        </template>
      </el-tree>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧主区域 -->
    <div class="right-main-panel">
      <!-- 查询条件区 -->
      <!-- LC_DYNAMIC_START: query_lc_stgl -->
      <div class="query-section" data-lc-type="query" data-lc-desc="试题管理查询过滤区">
        <el-form :inline="true" :model="queryParams" class="query-form" @submit.prevent>
          <el-form-item prop="title">
            <el-input
              v-model="queryParams.title"
              placeholder="请输入试题名称"
              clearable
              class="query-input"
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item prop="stlx">
            <el-select v-model="queryParams.stlx" placeholder="请选择试题类型" clearable class="query-select">
              <el-option label="全部" :value="null" />
              <el-option v-for="opt in stlxOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </el-form-item>
          <el-form-item prop="nddj">
            <el-select v-model="queryParams.nddj" placeholder="请选择难度等级" clearable class="query-select">
              <el-option label="全部" :value="null" />
              <el-option v-for="opt in nddjOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </el-form-item>
          <el-form-item prop="sfqy">
            <el-select v-model="queryParams.sfqy" placeholder="请选择是否启用" clearable class="query-select">
              <el-option label="全部" :value="null" />
              <el-option v-for="opt in sfqyOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </el-form-item>
        </el-form>
        <!-- 操作按钮区 -->
        <div class="action-buttons">
          <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
          <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
          <el-button :icon="Operation" @click="advancedVisible = true">高级查询</el-button>
          <el-button type="success" :icon="Plus" @click="openAddDialog">添加</el-button>
          <el-button type="warning" :icon="Edit" :disabled="selectedRows.length !== 1" @click="openEditDialog">修改</el-button>
          <el-button type="info" :icon="View" :disabled="selectedRows.length !== 1" @click="openViewDialog">查看</el-button>
          <el-button type="primary" plain :icon="Upload" @click="importVisible = true">导入</el-button>
          <el-button type="primary" plain :icon="Download" @click="handleExport">导出</el-button>
          <el-button type="success" plain :icon="CircleCheck" :disabled="selectedRows.length === 0" @click="handleBatchEnable">启用</el-button>
          <el-button type="danger" plain :icon="CircleClose" :disabled="selectedRows.length === 0" @click="handleBatchDisable">禁用</el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 数据列表区 -->
      <!-- LC_DYNAMIC_START: table_lc_stgl -->
      <el-table
        ref="tableRef"
        :data="dataList"
        v-loading="loading"
        class="data-table"
        stripe
        @selection-change="handleSelectionChange"
        data-lc-type="table"
        data-lc-table="lc_stgl"
        data-lc-desc="试题管理列表"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column type="index" label="序号" width="70" align="center" />
        <el-table-column prop="title" label="试题名称" min-width="220">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="handleTitleClick(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="stbh" label="试题编号" width="130" align="center" />
        <el-table-column prop="stlx" label="试题类型" width="110" align="center">
          <template #default="{ row }">
            {{ getStlxLabel(row.stlx) }}
          </template>
        </el-table-column>
        <el-table-column prop="nddj" label="难度等级" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getNddjTagType(row.nddj)" size="small">{{ getNddjLabel(row.nddj) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sjfs" label="建议分数" width="100" align="center">
          <template #default="{ row }">{{ row.sjfs }} 分</template>
        </el-table-column>
        <el-table-column prop="sfqy" label="是否启用" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.sfqy === 1 ? 'success' : 'info'" size="small">
              {{ row.sfqy === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pageParams.pageNum"
          v-model:page-size="pageParams.pageSize"
          :total="pageParams.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="advancedVisible" title="高级查询" direction="rtl" size="400px" @close="handleAdvancedClose">
      <!-- LC_DYNAMIC_START: query_lc_stgl_advanced -->
      <el-form :model="advancedParams" label-width="100px" data-lc-type="query" data-lc-desc="试题管理高级查询">
        <el-form-item label="试题名称" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入试题名称" clearable />
        </el-form-item>
        <el-form-item label="试题分类" prop="category_id">
          <el-tree-select
            v-model="advancedParams.category_id"
            :data="categoryTreeData"
            :props="categoryTreeProps"
            node-key="id"
            check-strictly
            clearable
            placeholder="请选择试题分类"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="试题类型" prop="stlx">
          <el-select v-model="advancedParams.stlx" placeholder="请选择试题类型" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option v-for="opt in stlxOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度等级" prop="nddj">
          <el-select v-model="advancedParams.nddj" placeholder="请选择难度等级" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option v-for="opt in nddjOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否启用" prop="sfqy">
          <el-select v-model="advancedParams.sfqy" placeholder="请选择是否启用" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option v-for="opt in sfqyOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="试题编号" prop="stbh">
          <el-input v-model="advancedParams.stbh" placeholder="请输入试题编号" clearable />
        </el-form-item>
        <el-form-item label="摘要" prop="summary">
          <el-input v-model="advancedParams.summary" type="textarea" :rows="2" placeholder="请输入摘要" />
        </el-form-item>
        <div class="drawer-actions">
          <el-button type="primary" :icon="Search" @click="handleAdvancedQuery">查询</el-button>
          <el-button :icon="Refresh" @click="resetAdvancedQuery">重置</el-button>
        </div>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleFormDialogClose"
    >
      <el-tabs v-model="formActiveTab" class="form-tabs">
        <!-- 基本信息页签 -->
        <el-tab-pane label="基本信息" name="base">
          <!-- LC_DYNAMIC_START: form_lc_stgl -->
          <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px" 
                   data-lc-type="form" data-lc-table="lc_stgl" data-lc-desc="试题管理表单">
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="试题名称" prop="title">
                  <el-input v-model="form.title" placeholder="请输入试题名称" :disabled="formMode === 'view'" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="试题编号" prop="stbh">
                  <el-input v-model="form.stbh" placeholder="请输入试题编号" :disabled="formMode === 'view'" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: tree_lc_stgl_category_id_form -->
                <el-form-item label="试题分类" prop="category_id" data-lc-type="tree" 
                              data-lc-category-type="lc_stgl_category_id" data-lc-desc="试题分类树选择">
                  <el-tree-select
                    v-model="form.category_id"
                    :data="categoryTreeData"
                    :props="categoryTreeProps"
                    node-key="id"
                    check-strictly
                    clearable
                    placeholder="请选择试题分类"
                    :disabled="formMode === 'view'"
                    style="width: 100%"
                  />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="试题类型" prop="stlx">
                  <el-select v-model="form.stlx" placeholder="请选择试题类型" :disabled="formMode === 'view'" style="width: 100%">
                    <el-option v-for="opt in stlxOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="难度等级" prop="nddj">
                  <el-select v-model="form.nddj" placeholder="请选择难度等级" :disabled="formMode === 'view'" style="width: 100%">
                    <el-option v-for="opt in nddjOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="建议分数" prop="sjfs">
                  <el-input-number v-model="form.sjfs" :min="0" :max="100" :disabled="formMode === 'view'" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="是否启用" prop="sfqy">
                  <el-switch v-model="form.sfqy" :active-value="1" :inactive-value="0" 
                             :disabled="formMode === 'view'" active-text="启用" inactive-text="禁用" />
                </el-form-item>
              </el-col>
              <el-col :span="16">
                <el-form-item label="摘要" prop="summary">
                  <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="请输入摘要" :disabled="formMode === 'view'" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="试题内容" prop="stnr">
              <el-input v-model="form.stnr" type="textarea" :rows="4" placeholder="请输入试题内容" :disabled="formMode === 'view'" />
            </el-form-item>
            <el-form-item label="参考答案" prop="da">
              <el-input v-model="form.da" type="textarea" :rows="3" placeholder="请输入参考答案" :disabled="formMode === 'view'" />
            </el-form-item>
            <el-form-item label="解析" prop="jx">
              <el-input v-model="form.jx" type="textarea" :rows="3" placeholder="请输入解析" :disabled="formMode === 'view'" />
            </el-form-item>
            <el-form-item label="附件" prop="attachment">
              <el-upload
                :auto-upload="false"
                :limit="3"
                :disabled="formMode === 'view'"
                drag
                action="#"
                class="form-upload"
              >
                <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
                <div class="el-upload__text">拖拽文件到此处或<em>点击上传</em></div>
              </el-upload>
            </el-form-item>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </el-tab-pane>

        <!-- 试题选项页签 -->
        <el-tab-pane label="试题选项" name="options">
          <!-- LC_DYNAMIC_START: table_lc_stxx -->
          <div class="option-section" data-lc-type="table" data-lc-table="lc_stxx" data-lc-desc="试题选项列表">
            <div class="option-toolbar" v-if="formMode !== 'view'">
              <el-button type="primary" size="small" :icon="Plus" @click="addOptionRow">添加选项</el-button>
              <el-button type="danger" size="small" :icon="Delete" :disabled="selectedOptionRows.length === 0" @click="removeOptionRows">删除选中</el-button>
            </div>
            <el-table
              ref="optionTableRef"
              :data="optionDataList"
              border
              stripe
              @selection-change="handleOptionSelectionChange"
              class="option-table"
            >
              <el-table-column type="selection" width="50" align="center" v-if="formMode !== 'view'" />
              <el-table-column type="index" label="序号" width="60" align="center" />
              <el-table-column prop="xxbh" label="选项编号" width="110" align="center">
                <template #default="{ row }">
                  <el-input v-model="row.xxbh" size="small" :disabled="formMode === 'view'" />
                </template>
              </el-table-column>
              <el-table-column prop="xxnr" label="选项内容" min-width="180">
                <template #default="{ row }">
                  <el-input v-model="row.xxnr" size="small" :disabled="formMode === 'view'" />
                </template>
              </el-table-column>
              <el-table-column prop="sfzq" label="是否正确" width="100" align="center">
                <template #default="{ row }">
                  <el-switch v-model="row.sfzq" :active-value="1" :inactive-value="0" :disabled="formMode === 'view'" />
                </template>
              </el-table-column>
              <el-table-column prop="xxpx" label="选项排序" width="100" align="center">
                <template #default="{ row }">
                  <el-input-number v-model="row.xxpx" :min="0" size="small" :disabled="formMode === 'view'" style="width: 80px" />
                </template>
              </el-table-column>
              <el-table-column prop="summary" label="备注说明" min-width="120">
                <template #default="{ row }">
                  <el-input v-model="row.summary" size="small" :disabled="formMode === 'view'" />
                </template>
              </el-table-column>
            </el-table>
          </div>
          <!-- LC_DYNAMIC_END -->
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="formDialogVisible = false">取消</el-button>
          <el-button v-if="formMode !== 'view'" type="primary" :loading="submitLoading" @click="handleFormSubmit">保存</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="importVisible" title="导入试题" width="500px" destroy-on-close @close="handleImportDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_stgl_import -->
      <div class="import-section" data-lc-type="form" data-lc-table="lc_stgl" data-lc-desc="试题导入">
        <div class="import-template-download">
          <el-button :icon="Download" @click="handleDownloadTemplate">下载导入模板</el-button>
          <span class="import-tip">请先下载模板，按格式填写后上传导入</span>
        </div>
        <el-upload
          ref="importUploadRef"
          :auto-upload="false"
          :limit="1"
          drag
          action="#"
          accept=".xlsx,.xls"
          class="import-upload"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">拖拽文件到此处或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 xlsx/xls 格式文件</div>
          </template>
        </el-upload>
        <div class="import-actions">
          <el-button @click="importVisible = false">取消</el-button>
          <el-button type="primary" :loading="importLoading" @click="handleImportSubmit">确认导入</el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search, Refresh, Operation, Plus, Edit, View, Upload, Download, CircleCheck, CircleClose, Delete, UploadFilled } from '@element-plus/icons-vue';

// ==================== 常量与选项 ====================
const tableName = ref('lc_stgl');
const stxxTableName = ref('lc_stxx');

const stlxOptions = [
  { label: '单选题', value: 1 },
  { label: '多选题', value: 2 },
  { label: '判断题', value: 3 },
  { label: '填空题', value: 4 },
  { label: '简答题', value: 5 },
  { label: '综合题', value: 6 }
];

const nddjOptions = [
  { label: '简单', value: 1 },
  { label: '中等', value: 2 },
  { label: '较难', value: 3 },
  { label: '困难', value: 4 }
];

const sfqyOptions = [
  { label: '启用', value: 1 },
  { label: '禁用', value: 0 }
];

const getStlxLabel = (val) => {
  const opt = stlxOptions.find(o => o.value === val);
  return opt ? opt.label : '-';
};

const getNddjLabel = (val) => {
  const opt = nddjOptions.find(o => o.value === val);
  return opt ? opt.label : '-';
};

const getNddjTagType = (val) => {
  const map = { 1: 'success', 2: 'info', 3: 'warning', 4: 'danger' };
  return map[val] || 'info';
};

// ==================== 分类树 ====================
const categoryTreeRef = ref(null);
const currentCategoryNodeKey = ref(0);
const categoryTreeProps = { label: 'name', value: 'id', children: 'children' };
const categoryTreeData = ref([
  { id: 0, name: '全部试题分类', children: [
    { id: 1, name: '分类1', children: [] },
    { id: 2, name: '分类2', children: [] },
    { id: 3, name: '公共题库', children: [] },
    { id: 4, name: '专业题库', children: [] },
    { id: 5, name: '课程题库', children: [] },
    { id: 6, name: '考试题库', children: [] },
    { id: 7, name: '自建题库', children: [] }
  ]}
]);

const handleTreeNodeClick = (data) => {
  currentCategoryNodeKey.value = data.id;
  if (data.id === 0) {
    queryParams.value.category_id = null;
  } else {
    queryParams.value.category_id = data.id;
  }
  pageParams.pageNum = 1;
  getList();
};

// ==================== 查询参数 ====================
const queryParams = ref({
  title: null,
  stlx: null,
  nddj: null,
  sfqy: null,
  category_id: null,
  stbh: null,
  summary: null
});

const advancedVisible = ref(false);
const advancedParams = reactive({
  title: null,
  category_id: null,
  stlx: null,
  nddj: null,
  sfqy: null,
  stbh: null,
  summary: null
});

const handleQuery = () => {
  pageParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.value = { title: null, stlx: null, nddj: null, sfqy: null, category_id: null, stbh: null, summary: null };
  currentCategoryNodeKey.value = 0;
  if (categoryTreeRef.value) {
    categoryTreeRef.value.setCurrentKey(0);
  }
  pageParams.pageNum = 1;
  getList();
};

const handleAdvancedQuery = () => {
  Object.assign(queryParams.value, {
    title: advancedParams.title,
    category_id: advancedParams.category_id,
    stlx: advancedParams.stlx,
    nddj: advancedParams.nddj,
    sfqy: advancedParams.sfqy,
    stbh: advancedParams.stbh,
    summary: advancedParams.summary
  });
  pageParams.pageNum = 1;
  advancedVisible.value = false;
  getList();
};

const resetAdvancedQuery = () => {
  Object.assign(advancedParams, { title: null, category_id: null, stlx: null, nddj: null, sfqy: null, stbh: null, summary: null });
};

const handleAdvancedClose = () => {
  // 关闭抽屉无需特殊处理，但保持数据一致
};

// ==================== 列表数据 ====================
const dataList = ref([]);
const loading = ref(false);
const tableRef = ref(null);
const selectedRows = ref([]);
const pageParams = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
});

const mockQuestionData = [
  { id: 1, title: 'Vue 3 中 Composition API 的核心函数是？', summary: '考查 Vue 3 组合式 API 基础', category_id: 1, stbh: 'ST001', stlx: 1, nddj: 1, sjfs: 5, sfqy: 1, stnr: 'Vue 3 中用于创建响应式数据的核心函数是？', da: 'ref 和 reactive', jx: 'ref 用于基本类型，reactive 用于对象类型。' },
  { id: 2, title: 'JavaScript 中以下哪些是基本数据类型？', summary: '多选基础题', category_id: 2, stbh: 'ST002', stlx: 2, nddj: 2, sjfs: 10, sfqy: 1, stnr: '以下哪些属于 JavaScript 基本数据类型？', da: 'String, Number, Boolean, Undefined, Null, Symbol, BigInt', jx: '共 7 种基本数据类型。' },
  { id: 3, title: 'HTTP 协议中 404 状态码表示什么？', summary: '判断题', category_id: 3, stbh: 'ST003', stlx: 3, nddj: 1, sjfs: 3, sfqy: 1, stnr: 'HTTP 404 表示服务器内部错误。', da: '错误，404 表示资源未找到', jx: '404 Not Found 表示请求的资源不存在。' },
  { id: 4, title: 'CSS 中用于设置文字颜色的属性是____。', summary: '填空题', category_id: 4, stbh: 'ST004', stlx: 4, nddj: 1, sjfs: 3, sfqy: 1, stnr: 'CSS 中设置文字颜色使用 ____ 属性。', da: 'color', jx: 'color 属性用于设置文字颜色。' },
  { id: 5, title: '简述 RESTful API 的设计原则。', summary: '简答题', category_id: 5, stbh: 'ST005', stlx: 5, nddj: 3, sjfs: 15, sfqy: 1, stnr: '请简述 RESTful API 的 5 个核心设计原则。', da: '1. 资源导向 2. 无状态 3. 统一接口 4. 可缓存 5. 分层系统', jx: 'REST 架构风格的核心约束。' },
  { id: 6, title: '设计一个用户登录功能的前后端交互流程。', summary: '综合题', category_id: 6, stbh: 'ST006', stlx: 6, nddj: 4, sjfs: 25, sfqy: 1, stnr: '请完整描述用户登录功能的交互流程，包含前端校验、后端验证、token 管理等。', da: '前端表单校验 -> 发送登录请求 -> 后端验证密码 -> 生成 JWT token -> 前端存储 token -> 后续请求携带 token', jx: '完整登录流程需包含安全考量。' },
  { id: 7, title: 'CSS Flexbox 中 justify-content 的默认值是？', summary: '考查 Flex 布局', category_id: 7, stbh: 'ST007', stlx: 1, nddj: 2, sjfs: 5, sfqy: 1, stnr: 'CSS Flexbox 中 justify-content 属性的默认值是什么？', da: 'flex-start', jx: '默认从主轴起始位置排列。' },
  { id: 8, title: '以下哪些属于 HTTP 请求方法？', summary: '多选 HTTP 方法', category_id: 1, stbh: 'ST008', stlx: 2, nddj: 2, sjfs: 10, sfqy: 0, stnr: '以下哪些属于 HTTP 请求方法？', da: 'GET, POST, PUT, DELETE, PATCH', jx: '常见 HTTP 方法包括 GET/POST/PUT/DELETE/PATCH 等。' },
  { id: 9, title: 'MySQL 中 InnoDB 存储引擎支持事务。', summary: '判断题 - 数据库', category_id: 2, stbh: 'ST009', stlx: 3, nddj: 1, sjfs: 3, sfqy: 1, stnr: 'MySQL 中 InnoDB 存储引擎支持事务。', da: '正确', jx: 'InnoDB 支持事务，MyISAM 不支持。' },
  { id: 10, title: 'JavaScript 中用于将字符串转为数字的函数是____。', summary: '填空题', category_id: 3, stbh: 'ST010', stlx: 4, nddj: 1, sjfs: 3, sfqy: 1, stnr: 'JavaScript 中将字符串转为数字使用 ____ 函数。', da: 'parseInt 或 parseFloat 或 Number', jx: 'parseInt 转整数，parseFloat 转浮点数。' },
  { id: 11, title: '解释 Vue 中 watch 和 computed 的区别。', summary: '简答题 - Vue', category_id: 4, stbh: 'ST011', stlx: 5, nddj: 3, sjfs: 15, sfqy: 0, stnr: '请解释 Vue 中 watch 和 computed 的区别及适用场景。', da: 'computed 有缓存、基于依赖计算、同步；watch 监听数据变化执行回调、支持异步操作。', jx: 'computed 适合派生状态，watch 适合副作用操作。' },
  { id: 12, title: '设计一个简单的在线考试系统的数据模型。', summary: '综合设计题', category_id: 5, stbh: 'ST012', stlx: 6, nddj: 4, sjfs: 30, sfqy: 1, stnr: '请设计一个在线考试系统的基础数据模型，包含至少 5 张表及其关系。', da: '用户表、试题表、试卷表、答卷表、成绩表等，设计合理的关联关系。', jx: '重点关注表结构设计和关联关系。' }
];

const mockOptionsData = {
  1: [
    { id: 101, title: 1, xxbh: 'A', xxnr: 'ref 和 reactive', sfzq: 1, xxpx: 1, summary: '' },
    { id: 102, title: 1, xxbh: 'B', xxnr: 'setup 和 data', sfzq: 0, xxpx: 2, summary: '' },
    { id: 103, title: 1, xxbh: 'C', xxnr: 'computed 和 watch', sfzq: 0, xxpx: 3, summary: '' },
    { id: 104, title: 1, xxbh: 'D', xxnr: 'mounted 和 created', sfzq: 0, xxpx: 4, summary: '' }
  ],
  2: [
    { id: 201, title: 2, xxbh: 'A', xxnr: 'String', sfzq: 1, xxpx: 1, summary: '' },
    { id: 202, title: 2, xxbh: 'B', xxnr: 'Number', sfzq: 1, xxpx: 2, summary: '' },
    { id: 203, title: 2, xxbh: 'C', xxnr: 'Object', sfzq: 0, xxpx: 3, summary: '' },
    { id: 204, title: 2, xxbh: 'D', xxnr: 'Array', sfzq: 0, xxpx: 4, summary: '' }
  ],
  3: [
    { id: 301, title: 3, xxbh: 'A', xxnr: '正确', sfzq: 0, xxpx: 1, summary: '' },
    { id: 302, title: 3, xxbh: 'B', xxnr: '错误', sfzq: 1, xxpx: 2, summary: '' }
  ],
  4: [
    { id: 401, title: 4, xxbh: '', xxnr: 'color', sfzq: 1, xxpx: 1, summary: '' }
  ],
  5: [
    { id: 501, title: 5, xxbh: '', xxnr: '资源导向、无状态、统一接口、可缓存、分层系统', sfzq: 1, xxpx: 1, summary: '' }
  ],
  6: [
    { id: 601, title: 6, xxbh: '', xxnr: '前端校验 -> 请求后端 -> 验证密码 -> 生成token -> 存储token', sfzq: 1, xxpx: 1, summary: '' }
  ],
  7: [
    { id: 701, title: 7, xxbh: 'A', xxnr: 'flex-start', sfzq: 1, xxpx: 1, summary: '' },
    { id: 702, title: 7, xxbh: 'B', xxnr: 'center', sfzq: 0, xxpx: 2, summary: '' },
    { id: 703, title: 7, xxbh: 'C', xxnr: 'flex-end', sfzq: 0, xxpx: 3, summary: '' },
    { id: 704, title: 7, xxbh: 'D', xxnr: 'space-between', sfzq: 0, xxpx: 4, summary: '' }
  ],
  8: [
    { id: 801, title: 8, xxbh: 'A', xxnr: 'GET', sfzq: 1, xxpx: 1, summary: '' },
    { id: 802, title: 8, xxbh: 'B', xxnr: 'POST', sfzq: 1, xxpx: 2, summary: '' },
    { id: 803, title: 8, xxbh: 'C', xxnr: 'QUERY', sfzq: 0, xxpx: 3, summary: '' },
    { id: 804, title: 8, xxbh: 'D', xxnr: 'DELETE', sfzq: 1, xxpx: 4, summary: '' }
  ],
  9: [
    { id: 901, title: 9, xxbh: 'A', xxnr: '正确', sfzq: 1, xxpx: 1, summary: '' },
    { id: 902, title: 9, xxbh: 'B', xxnr: '错误', sfzq: 0, xxpx: 2, summary: '' }
  ],
  10: [
    { id: 1001, title: 10, xxbh: '', xxnr: 'parseInt', sfzq: 1, xxpx: 1, summary: '' }
  ],
  11: [
    { id: 1101, title: 11, xxbh: '', xxnr: 'computed 有缓存基于依赖计算，watch 监听变化执行回调', sfzq: 1, xxpx: 1, summary: '' }
  ],
  12: [
    { id: 1201, title: 12, xxbh: '', xxnr: '用户表、试题表、试卷表、答卷表、成绩表', sfzq: 1, xxpx: 1, summary: '' }
  ]
};

const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filteredData = [...mockQuestionData];
    const q = queryParams.value;
    if (q.title) filteredData = filteredData.filter(d => d.title.includes(q.title));
    if (q.category_id) filteredData = filteredData.filter(d => d.category_id === q.category_id);
    if (q.stlx) filteredData = filteredData.filter(d => d.stlx === q.stlx);
    if (q.nddj) filteredData = filteredData.filter(d => d.nddj === q.nddj);
    if (q.sfqy !== null && q.sfqy !== undefined) filteredData = filteredData.filter(d => d.sfqy === q.sfqy);
    if (q.stbh) filteredData = filteredData.filter(d => d.stbh.includes(q.stbh));
    if (q.summary) filteredData = filteredData.filter(d => d.summary.includes(q.summary));

    pageParams.total = filteredData.length;
    const start = (pageParams.pageNum - 1) * pageParams.pageSize;
    const end = start + pageParams.pageSize;
    dataList.value = filteredData.slice(start, end);
    loading.value = false;
  }, 300);
};

const handleSelectionChange = (rows) => {
  selectedRows.value = rows;
};

// ==================== 弹窗表单 ====================
const formDialogVisible = ref(false);
const formActiveTab = ref('base');
const formMode = ref('add'); // 'add' | 'edit' | 'view'
const formRef = ref(null);
const submitLoading = ref(false);
const dialogTitle = computed(() => {
  const map = { add: '添加试题', edit: '修改试题', view: '查看试题' };
  return map[formMode.value] || '试题';
});

const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  stbh: '',
  stlx: null,
  nddj: null,
  sjfs: 5,
  sfqy: 1,
  stnr: '',
  da: '',
  jx: '',
  attachment: null
});

const formRules = {
  title: [{ required: true, message: '请输入试题名称', trigger: 'blur' }],
  stbh: [{ required: true, message: '请输入试题编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试题分类', trigger: 'change' }],
  stlx: [{ required: true, message: '请选择试题类型', trigger: 'change' }],
  nddj: [{ required: true, message: '请选择难度等级', trigger: 'change' }],
  sjfs: [{ required: true, message: '请输入建议分数', trigger: 'blur' }]
};

// 试题选项子表
const optionDataList = ref([]);
const selectedOptionRows = ref([]);
const optionTableRef = ref(null);

const resetForm = () => {
  Object.assign(form, {
    id: null, title: '', summary: '', category_id: null, stbh: '',
    stlx: null, nddj: null, sjfs: 5, sfqy: 1, stnr: '', da: '', jx: '', attachment: null
  });
  optionDataList.value = [];
  selectedOptionRows.value = [];
  formActiveTab.value = 'base';
};

const openAddDialog = () => {
  formMode.value = 'add';
  resetForm();
  formDialogVisible.value = true;
};

const openEditDialog = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据');
    return;
  }
  formMode.value = 'edit';
  const row = selectedRows.value[0];
  Object.assign(form, {
    id: row.id, title: row.title, summary: row.summary, category_id: row.category_id,
    stbh: row.stbh, stlx: row.stlx, nddj: row.nddj, sjfs: row.sjfs, sfqy: row.sfqy,
    stnr: row.stnr, da: row.da, jx: row.jx, attachment: row.attachment || null
  });
  optionDataList.value = JSON.parse(JSON.stringify(mockOptionsData[row.id] || []));
  selectedOptionRows.value = [];
  formActiveTab.value = 'base';
  formDialogVisible.value = true;
};

const openViewDialog = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据');
    return;
  }
  formMode.value = 'view';
  const row = selectedRows.value[0];
  Object.assign(form, {
    id: row.id, title: row.title, summary: row.summary, category_id: row.category_id,
    stbh: row.stbh, stlx: row.stlx, nddj: row.nddj, sjfs: row.sjfs, sfqy: row.sfqy,
    stnr: row.stnr, da: row.da, jx: row.jx, attachment: row.attachment || null
  });
  optionDataList.value = JSON.parse(JSON.stringify(mockOptionsData[row.id] || []));
  selectedOptionRows.value = [];
  formActiveTab.value = 'base';
  formDialogVisible.value = true;
};

const handleTitleClick = (row) => {
  selectedRows.value = [row];
  openViewDialog();
};

const handleOptionSelectionChange = (rows) => {
  selectedOptionRows.value = rows;
};

const addOptionRow = () => {
  const maxPx = optionDataList.value.length > 0 ? Math.max(...optionDataList.value.map(o => o.xxpx || 0)) : 0;
  optionDataList.value.push({
    id: Date.now(),
    title: form.id || 0,
    xxbh: String.fromCharCode(65 + optionDataList.value.length),
    xxnr: '',
    sfzq: 0,
    xxpx: maxPx + 1,
    summary: ''
  });
};

const removeOptionRows = () => {
  if (selectedOptionRows.value.length === 0) {
    ElMessage.warning('请先勾选要删除的选项');
    return;
  }
  const removedIds = selectedOptionRows.value.map(r => r.id);
  optionDataList.value = optionDataList.value.filter(o => !removedIds.includes(o.id));
  selectedOptionRows.value = [];
};

const handleFormSubmit = async () => {
  if (formMode.value === 'view') return;
  try {
    await formRef.value.validate();
  } catch {
    return;
  }
  if (!form.title.trim()) { ElMessage.warning('请输入试题名称'); return; }
  if (!form.stbh.trim()) { ElMessage.warning('请输入试题编号'); return; }
  if (form.category_id === null || form.category_id === undefined) { ElMessage.warning('请选择试题分类'); return; }
  if (!form.stlx) { ElMessage.warning('请选择试题类型'); return; }
  if (!form.nddj) { ElMessage.warning('请选择难度等级'); return; }

  submitLoading.value = true;
  setTimeout(() => {
    submitLoading.value = false;
    if (formMode.value === 'add') {
      const newId = Math.max(...mockQuestionData.map(d => d.id)) + 1;
      mockQuestionData.push({
        id: newId,
        title: form.title,
        summary: form.summary,
        category_id: form.category_id,
        stbh: form.stbh,
        stlx: form.stlx,
        nddj: form.nddj,
        sjfs: form.sjfs,
        sfqy: form.sfqy,
        stnr: form.stnr,
        da: form.da,
        jx: form.jx,
        attachment: form.attachment
      });
      if (optionDataList.value.length > 0) {
        mockOptionsData[newId] = JSON.parse(JSON.stringify(optionDataList.value));
      }
      ElMessage.success('新增成功');
    } else if (formMode.value === 'edit') {
      const idx = mockQuestionData.findIndex(d => d.id === form.id);
      if (idx !== -1) {
        mockQuestionData[idx] = {
          ...mockQuestionData[idx],
          title: form.title, summary: form.summary, category_id: form.category_id,
          stbh: form.stbh, stlx: form.stlx, nddj: form.nddj, sjfs: form.sjfs,
          sfqy: form.sfqy, stnr: form.stnr, da: form.da, jx: form.jx, attachment: form.attachment
        };
      }
      if (optionDataList.value.length > 0) {
        mockOptionsData[form.id] = JSON.parse(JSON.stringify(optionDataList.value));
      } else {
        delete mockOptionsData[form.id];
      }
      ElMessage.success('修改成功');
    }
    formDialogVisible.value = false;
    getList();
  }, 500);
};

const handleFormDialogClose = () => {
  getList();
};

// ==================== 导入导出 ====================
const importVisible = ref(false);
const importLoading = ref(false);
const importUploadRef = ref(null);

const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName.value}/importTemplate`, '_blank');
};

const handleImportSubmit = () => {
  if (!importUploadRef.value || importUploadRef.value.uploadFiles.length === 0) {
    ElMessage.warning('请先选择要上传的文件');
    return;
  }
  importLoading.value = true;
  setTimeout(() => {
    importLoading.value = false;
    importVisible.value = false;
    ElMessage.success('导入成功');
    getList();
  }, 800);
};

const handleImportDialogClose = () => {
  getList();
};

const handleExport = () => {
  const params = new URLSearchParams();
  const q = queryParams.value;
  if (q.title) params.append('title', q.title);
  if (q.category_id) params.append('category_id', q.category_id);
  if (q.stlx) params.append('stlx', q.stlx);
  if (q.nddj) params.append('nddj', q.nddj);
  if (q.sfqy !== null && q.sfqy !== undefined) params.append('sfqy', q.sfqy);
  if (q.stbh) params.append('stbh', q.stbh);
  window.open(`/lowCode/data/${tableName.value}/export?${params.toString()}`, '_blank');
  ElMessage.success('导出任务已发起');
};

// ==================== 启用/禁用 ====================
const handleBatchEnable = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选数据');
    return;
  }
  ElMessageBox.confirm(`确认启用选中的 ${selectedRows.value.length} 条试题？`, '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const idx = mockQuestionData.findIndex(d => d.id === row.id);
        if (idx !== -1) mockQuestionData[idx].sfqy = 1;
      });
      ElMessage.success('启用成功');
      getList();
    })
    .catch(() => {});
};

const handleBatchDisable = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选数据');
    return;
  }
  ElMessageBox.confirm(`确认禁用选中的 ${selectedRows.value.length} 条试题？`, '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const idx = mockQuestionData.findIndex(d => d.id === row.id);
        if (idx !== -1) mockQuestionData[idx].sfqy = 0;
      });
      ElMessage.success('禁用成功');
      getList();
    })
    .catch(() => {});
};

// ==================== 生命周期 ====================
onMounted(() => {
  getList();
});
</script>

<style scoped>
.stgl-container {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: #f5f7fa;
  min-height: calc(100vh - 80px);
}

/* 左侧树面板 */
.left-tree-panel {
  width: 260px;
  flex-shrink: 0;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  overflow: auto;
  max-height: calc(100vh - 120px);
}

.tree-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  font-weight: 600;
  font-size: 15px;
  color: #333;
  background: linear-gradient(135deg, #f0f4ff 0%, #e8ecf8 100%);
  border-bottom: 1px solid #e4e7ed;
  border-radius: 8px 8px 0 0;
}

.tree-card-header i {
  color: #409eff;
  font-size: 16px;
}

.category-tree {
  padding: 8px;
}

/* 修复节点卡片重叠问题 */
:deep(.el-tree-node__content) {
  height: auto;
  min-height: 44px;
  padding: 0;
  margin-bottom: 6px;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 10px 14px;
  margin: 4px 0;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  transition: all 0.2s;
  cursor: pointer;
  font-size: 14px;
  color: #555;
  box-sizing: border-box;
}

.tree-node-card:hover {
  border-color: #409eff;
  background: #f0f7ff;
  color: #409eff;
}

.tree-node-card.is-active {
  border-color: #409eff;
  background: #e8f1ff;
  color: #409eff;
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tree-node-card i {
  font-size: 14px;
  width: 18px;
  text-align: center;
}

.node-label {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 右侧主面板 */
.right-main-panel {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 16px;
  overflow: auto;
  max-height: calc(100vh - 120px);
}

/* 查询区 */
.query-section {
  margin-bottom: 16px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0 12px;
}

.query-input {
  width: 200px;
}

.query-select {
  width: 180px;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

/* 表格 */
.data-table {
  width: 100%;
  margin-top: 8px;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
  padding-top: 12px;
}

/* 抽屉按钮 */
.drawer-actions {
  display: flex;
  gap: 8px;
  margin-top: 24px;
  justify-content: flex-end;
}

/* 弹窗表单 */
.form-tabs {
  min-height: 400px;
}

.form-upload {
  width: 100%;
}

.option-section {
  padding: 8px 0;
}

.option-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.option-table {
  width: 100%;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 导入 */
.import-section {
  padding: 8px 0;
}

.import-template-download {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.import-tip {
  color: #909399;
  font-size: 13px;
}

.import-upload {
  width: 100%;
}

.import-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 20px;
}

/* 滚动条 */
.right-main-panel,
.left-tree-panel {
  scrollbar-width: thin;
}

.right-main-panel::-webkit-scrollbar,
.left-tree-panel::-webkit-scrollbar {
  width: 6px;
}

.right-main-panel::-webkit-scrollbar-thumb,
.left-tree-panel::-webkit-scrollbar-thumb {
  background: #c1c7d0;
  border-radius: 3px;
}

/* 表格内链接 */
:deep(.el-link) {
  font-weight: 500;
}
</style>


















































































































































































































































































































































































































































































































