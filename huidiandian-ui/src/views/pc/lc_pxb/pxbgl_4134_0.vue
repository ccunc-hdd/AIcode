<template>
  <div class="app-container training-management">
    <title>培训班管理 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班,培训管理,网上培训,在线学习">
    <meta name="description" content="培训班管理页面，用于管理线上培训班信息，支持培训班数据的查询、添加、修改、查看、导入导出，以及按培训分类进行树节点筛选。">

    <div class="page-layout">
      <!-- 左侧分类树 -->
      <div class="left-tree-panel">
        <div class="tree-panel-title">
          <i class="el-icon-collection-tag"></i>
          <span>培训分类</span>
        </div>
        <!-- LC_DYNAMIC_START: tree_lc_pxb_category -->
        <el-tree
          ref="categoryTreeRef"
          :data="categoryTreeData"
          :props="treeProps"
          node-key="id"
          default-expand-all
          highlight-current
          :expand-on-click-node="false"
          class="category-tree"
          data-lc-type="tree"
          data-lc-category-type="lc_pxb_category_id"
          data-lc-desc="培训班分类节点树"
          @node-click="handleTreeNodeClick"
        >
          <template #default="{ node, data }">
            <div class="tree-node-card" :class="{ 'is-active': currentCategoryId === data.id }">
              <i :class="data.id === 0 ? 'el-icon-menu' : 'el-icon-folder-opened'"></i>
              <span class="tree-node-label">{{ data.name }}</span>
            </div>
          </template>
        </el-tree>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧主内容区 -->
      <div class="right-main-panel">
        <!-- 查询条件与操作按钮区域 -->
        <!-- LC_DYNAMIC_START: query_lc_pxb -->
        <div class="query-section" data-lc-type="query" data-lc-desc="培训班查询过滤区域">
          <el-form :inline="true" :model="queryParams" class="query-form" @submit.prevent>
            <el-form-item>
              <el-input
                v-model="queryParams.title"
                placeholder="请输入培训班名称"
                clearable
                style="width: 200px"
                @keyup.enter="handleQuery"
              />
            </el-form-item>
            <el-form-item>
              <el-select
                v-model="queryParams.category_id"
                placeholder="请选择培训分类"
                clearable
                style="width: 180px"
              >
                <el-option label="全部" :value="''" />
                <el-option
                  v-for="item in flatCategoryOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-select
                v-model="queryParams.pxb_mode"
                placeholder="请选择培训方式"
                clearable
                style="width: 180px"
              >
                <el-option label="全部" :value="''" />
                <el-option
                  v-for="item in pxbModeOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-select
                v-model="queryParams.pxb_audit_state"
                placeholder="请选择审核状态"
                clearable
                style="width: 180px"
              >
                <el-option label="全部" :value="''" />
                <el-option
                  v-for="item in auditStateOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="action-section">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button type="warning" icon="el-icon-more" @click="advancedDrawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="primary" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button type="warning" icon="el-icon-upload2" @click="importDialogVisible = true">导入</el-button>
          <el-button type="danger" icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>

        <!-- 数据表格 -->
        <!-- LC_DYNAMIC_START: table_lc_pxb -->
        <el-table
          ref="tableRef"
          v-loading="loading"
          :data="dataList"
          border
          stripe
          class="data-table"
          data-lc-type="table"
          data-lc-table="lc_pxb"
          data-lc-desc="培训班数据列表"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="title" label="培训班名称" min-width="200">
            <template #default="{ row }">
              <el-link type="primary" @click="handleOpenDetail(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="pxb_code" label="培训班编号" width="140" align="center" />
          <el-table-column prop="category_id" label="培训分类" width="120" align="center">
            <template #default="{ row }">
              {{ getCategoryName(row.category_id) }}
            </template>
          </el-table-column>
          <el-table-column prop="pxb_mode" label="培训方式" width="100" align="center">
            <template #default="{ row }">
              {{ getModeLabel(row.pxb_mode) }}
            </template>
          </el-table-column>
          <el-table-column prop="pxb_start_date" label="培训开始日期" width="140" align="center" />
          <el-table-column prop="pxb_audit_state" label="审核状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="getAuditTagType(row.pxb_audit_state)">
                {{ getAuditStateLabel(row.pxb_audit_state) }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页 -->
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          class="pagination"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      direction="rtl"
      size="480px"
      @close="handleAdvancedDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_lc_pxb_advanced -->
      <el-form :model="advancedParams" label-width="120px" class="advanced-form" data-lc-type="query" data-lc-desc="培训班高级查询过滤">
        <el-form-item label="培训班名称">
          <el-input v-model="advancedParams.title" placeholder="请输入培训班名称" clearable />
        </el-form-item>
        <el-form-item label="培训班编号">
          <el-input v-model="advancedParams.pxb_code" placeholder="请输入培训班编号" clearable />
        </el-form-item>
        <el-form-item label="培训分类">
          <el-select v-model="advancedParams.category_id" placeholder="请选择培训分类" clearable style="width: 100%">
            <el-option label="全部" :value="''" />
            <el-option v-for="item in flatCategoryOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="培训方式">
          <el-select v-model="advancedParams.pxb_mode" placeholder="请选择培训方式" clearable style="width: 100%">
            <el-option label="全部" :value="''" />
            <el-option v-for="item in pxbModeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="advancedParams.pxb_audit_state" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="全部" :value="''" />
            <el-option v-for="item in auditStateOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="培训开始日期">
          <el-date-picker
            v-model="advancedParams.pxb_start_date"
            type="date"
            placeholder="请选择培训开始日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="培训结束日期">
          <el-date-picker
            v-model="advancedParams.pxb_end_date"
            type="date"
            placeholder="请选择培训结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="报名方式">
          <el-select v-model="advancedParams.pxb_sign_mode" placeholder="请选择报名方式" clearable style="width: 100%">
            <el-option label="全部" :value="''" />
            <el-option v-for="item in signModeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否启用">
          <el-select v-model="advancedParams.pxb_enabled" placeholder="请选择是否启用" clearable style="width: 100%">
            <el-option label="全部" :value="''" />
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <div class="drawer-footer">
          <el-button type="primary" icon="el-icon-search" @click="handleAdvancedQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleAdvancedReset">重置</el-button>
        </div>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- 添加/修改弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formMode === 'add' ? '添加培训班' : formMode === 'edit' ? '修改培训班' : '查看培训班'"
      width="800px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_pxb -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        class="data-form"
        data-lc-type="form"
        data-lc-table="lc_pxb"
        data-lc-desc="培训班保存表单"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="培训班名称" prop="title">
              <el-input v-model="form.title" placeholder="请输入培训班名称" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训班编号" prop="pxb_code">
              <el-input v-model="form.pxb_code" placeholder="请输入培训班编号" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="培训分类" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择培训分类" style="width: 100%" :disabled="formMode === 'view'">
                <el-option v-for="item in flatCategoryOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训方式" prop="pxb_mode">
              <el-select v-model="form.pxb_mode" placeholder="请选择培训方式" style="width: 100%" :disabled="formMode === 'view'">
                <el-option v-for="item in pxbModeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="培训开始日期" prop="pxb_start_date">
              <el-date-picker
                v-model="form.pxb_start_date"
                type="date"
                placeholder="请选择培训开始日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训结束日期" prop="pxb_end_date">
              <el-date-picker
                v-model="form.pxb_end_date"
                type="date"
                placeholder="请选择培训结束日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="报名开始日期" prop="pxb_sign_start_date">
              <el-date-picker
                v-model="form.pxb_sign_start_date"
                type="date"
                placeholder="请选择报名开始日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名截止日期" prop="pxb_sign_end_date">
              <el-date-picker
                v-model="form.pxb_sign_end_date"
                type="date"
                placeholder="请选择报名截止日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="培训学时" prop="pxb_duration">
              <el-input-number v-model="form.pxb_duration" :min="0" :max="999" style="width: 100%" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="人数上限" prop="pxb_max_students">
              <el-input-number v-model="form.pxb_max_students" :min="0" :max="99999" style="width: 100%" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="培训地点" prop="pxb_location">
              <el-input v-model="form.pxb_location" placeholder="请输入培训地点" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训讲师" prop="pxb_teacher">
              <el-input v-model="form.pxb_teacher" placeholder="请输入培训讲师" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_pxb_owner_user -->
            <el-form-item label="负责人" prop="pxb_owner_user" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="培训班负责人">
              <el-select v-model="form.pxb_owner_user" placeholder="请选择负责人" style="width: 100%" :disabled="formMode === 'view'">
                <el-option v-for="user in userOptions" :key="user.id" :label="user.nick_name" :value="user.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属部门" prop="pxb_dept">
              <el-tree-select
                v-model="form.pxb_dept"
                :data="deptTreeData"
                :props="{ label: 'label', value: 'id', children: 'children' }"
                placeholder="请选择所属部门"
                check-strictly
                style="width: 100%"
                :disabled="formMode === 'view'"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="报名方式" prop="pxb_sign_mode">
              <el-select v-model="form.pxb_sign_mode" placeholder="请选择报名方式" style="width: 100%" :disabled="formMode === 'view'">
                <el-option v-for="item in signModeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审核状态" prop="pxb_audit_state">
              <el-select v-model="form.pxb_audit_state" placeholder="请选择审核状态" style="width: 100%" :disabled="formMode === 'view'">
                <el-option v-for="item in auditStateOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="是否启用" prop="pxb_enabled">
              <el-switch v-model="form.pxb_enabled" :active-value="1" :inactive-value="0" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否公开" prop="pxb_public">
              <el-switch v-model="form.pxb_public" :active-value="1" :inactive-value="0" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="排序号" prop="pxb_sort">
              <el-input-number v-model="form.pxb_sort" :min="0" :max="9999" style="width: 100%" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总学分" prop="pxb_zxf">
              <el-input-number v-model="form.pxb_zxf" :min="0" :max="999" style="width: 100%" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="培训简介" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入培训简介" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button v-if="formMode !== 'view'" type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入培训班数据"
      width="520px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="import-content">
        <div class="import-tip">
          <i class="el-icon-info"></i>
          <span>请先下载导入模板，填写数据后上传文件进行批量导入。</span>
        </div>
        <div class="import-actions">
          <el-button type="primary" icon="el-icon-download" @click="handleDownloadTemplate">下载模板</el-button>
        </div>
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          drag
          class="upload-area"
        >
          <i class="el-icon-upload"></i>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 xlsx/xls 格式文件，单次上传一个文件。</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!importFile" :loading="importing" @click="handleImportSubmit">确认导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()

// ============ 常量 ============
const TABLE_NAME = 'lc_pxb'
const DETAIL_PAGE_ROUTE = '{template_detail_page}' || '/training/detail'

// ============ 响应式数据 ============
const loading = ref(false)
const tableRef = ref(null)
const categoryTreeRef = ref(null)
const formRef = ref(null)
const uploadRef = ref(null)

const dataList = ref([])
const total = ref(0)
const selectedRows = ref([])
const currentCategoryId = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: '',
  category_id: '',
  pxb_mode: '',
  pxb_audit_state: ''
})

const advancedParams = reactive({
  title: '',
  pxb_code: '',
  category_id: '',
  pxb_mode: '',
  pxb_audit_state: '',
  pxb_start_date: '',
  pxb_end_date: '',
  pxb_sign_mode: '',
  pxb_enabled: ''
})

const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  pxb_zxf: 0,
  pxb_yhxf: 0,
  pxb_pxjd: 0,
  attachment: '',
  pxb_code: '',
  pxb_mode: 1,
  pxb_start_date: '',
  pxb_end_date: '',
  pxb_sign_start_date: '',
  pxb_sign_end_date: '',
  pxb_duration: 0,
  pxb_max_students: 0,
  pxb_location: '',
  pxb_teacher: '',
  pxb_owner_user: null,
  pxb_dept: null,
  pxb_cover: '',
  pxb_tags: [],
  pxb_audit_state: 0,
  pxb_enabled: 1,
  pxb_public: 1,
  pxb_sign_mode: 1,
  pxb_exam_mode: 1,
  pxb_certificate: 1,
  pxb_allow_replay: 1,
  pxb_sort: 0,
  pxb_content: '',
  kcgl_ids: [],
  required_course_ids: [],
  elective_course_ids: []
})

const rules = {
  title: [{ required: true, message: '请输入培训班名称', trigger: 'blur' }],
  pxb_code: [{ required: true, message: '请输入培训班编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择培训分类', trigger: 'change' }],
  pxb_mode: [{ required: true, message: '请选择培训方式', trigger: 'change' }]
}

const formMode = ref('add')
const formDialogVisible = ref(false)
const advancedDrawerVisible = ref(false)
const importDialogVisible = ref(false)
const importFile = ref(null)
const importing = ref(false)

// ============ Mock 数据 ============
const treeProps = { label: 'name', value: 'id', children: 'children' }

const categoryTreeData = [
  {
    id: 0,
    name: '全部培训分类',
    children: [
      { id: 1, name: '分类1' },
      { id: 2, name: '分类2' },
      { id: 3, name: '思想政治' },
      { id: 4, name: '业务知识' },
      { id: 5, name: '技能提升' },
      { id: 6, name: '安全培训' },
      { id: 7, name: '入职培训' },
      { id: 8, name: '继续教育' }
    ]
  }
]

const flatCategoryOptions = [
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' },
  { id: 3, name: '思想政治' },
  { id: 4, name: '业务知识' },
  { id: 5, name: '技能提升' },
  { id: 6, name: '安全培训' },
  { id: 7, name: '入职培训' },
  { id: 8, name: '继续教育' }
]

const pxbModeOptions = [
  { value: 1, label: '线上' },
  { value: 2, label: '线下' },
  { value: 3, label: '混合' }
]

const auditStateOptions = [
  { value: 0, label: '待审核' },
  { value: 1, label: '审核通过' },
  { value: 2, label: '审核驳回' }
]

const signModeOptions = [
  { value: 1, label: '自主报名' },
  { value: 2, label: '组织推荐' },
  { value: 3, label: '邀请报名' }
]

const userOptions = [
  { id: 1, nick_name: '张老师' },
  { id: 2, nick_name: '李老师' },
  { id: 3, nick_name: '王老师' },
  { id: 4, nick_name: '赵老师' }
]

const deptTreeData = [
  { id: 1, label: '教务处', children: [] },
  { id: 2, label: '培训部', children: [] },
  { id: 3, label: '人力资源部', children: [] },
  { id: 4, label: '继续教育学院', children: [] }
]

// Mock 培训班列表数据
const mockTrainingList = [
  { id: 1, title: '2026年度新员工入职培训班', summary: '面向新入职员工的岗前培训', category_id: 7, pxb_zxf: 20, pxb_yhxf: 12, pxb_pxjd: 60, attachment: '', pxb_code: 'PX-2026-001', pxb_mode: 1, pxb_start_date: '2026-03-01', pxb_end_date: '2026-03-15', pxb_sign_start_date: '2026-02-01', pxb_sign_end_date: '2026-02-28', pxb_duration: 40, pxb_max_students: 50, pxb_location: '线上平台', pxb_teacher: '张老师', pxb_owner_user: 1, pxb_dept: 4, pxb_cover: '', pxb_tags: [1, 2], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 1, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 1, pxb_content: '新员工入职培训内容', kcgl_ids: [], required_course_ids: [1, 2], elective_course_ids: [3] },
  { id: 2, title: '思想政治理论学习专题班', summary: '加强思想政治理论学习', category_id: 3, pxb_zxf: 15, pxb_yhxf: 10, pxb_pxjd: 67, attachment: '', pxb_code: 'PX-2026-002', pxb_mode: 1, pxb_start_date: '2026-04-01', pxb_end_date: '2026-04-20', pxb_sign_start_date: '2026-03-01', pxb_sign_end_date: '2026-03-31', pxb_duration: 30, pxb_max_students: 100, pxb_location: '线上直播', pxb_teacher: '李老师', pxb_owner_user: 2, pxb_dept: 2, pxb_cover: '', pxb_tags: [3], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 2, pxb_exam_mode: 2, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 2, pxb_content: '思想政治理论课程', kcgl_ids: [], required_course_ids: [4], elective_course_ids: [] },
  { id: 3, title: '业务知识提升训练营', summary: '提升业务知识水平', category_id: 4, pxb_zxf: 25, pxb_yhxf: 8, pxb_pxjd: 32, attachment: '', pxb_code: 'PX-2026-003', pxb_mode: 2, pxb_start_date: '2026-05-10', pxb_end_date: '2026-05-25', pxb_sign_start_date: '2026-04-10', pxb_sign_end_date: '2026-05-05', pxb_duration: 50, pxb_max_students: 80, pxb_location: '培训中心A栋301', pxb_teacher: '王老师', pxb_owner_user: 3, pxb_dept: 2, pxb_cover: '', pxb_tags: [4], pxb_audit_state: 0, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 1, pxb_certificate: 0, pxb_allow_replay: 1, pxb_sort: 3, pxb_content: '业务知识系统培训', kcgl_ids: [], required_course_ids: [5, 6], elective_course_ids: [7] },
  { id: 4, title: '技能提升实操培训班', summary: '强化实践技能操作', category_id: 5, pxb_zxf: 30, pxb_yhxf: 18, pxb_pxjd: 60, attachment: '', pxb_code: 'PX-2026-004', pxb_mode: 2, pxb_start_date: '2026-06-01', pxb_end_date: '2026-06-30', pxb_sign_start_date: '2026-05-01', pxb_sign_end_date: '2026-05-31', pxb_duration: 60, pxb_max_students: 40, pxb_location: '实训基地', pxb_teacher: '赵老师', pxb_owner_user: 1, pxb_dept: 1, pxb_cover: '', pxb_tags: [5], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 0, pxb_sign_mode: 3, pxb_exam_mode: 2, pxb_certificate: 1, pxb_allow_replay: 0, pxb_sort: 4, pxb_content: '实操技能强化训练', kcgl_ids: [], required_course_ids: [8], elective_course_ids: [9, 10] },
  { id: 5, title: '安全生产培训专题班', summary: '安全生产知识培训', category_id: 6, pxb_zxf: 18, pxb_yhxf: 15, pxb_pxjd: 83, attachment: '', pxb_code: 'PX-2026-005', pxb_mode: 1, pxb_start_date: '2026-07-01', pxb_end_date: '2026-07-10', pxb_sign_start_date: '2026-06-01', pxb_sign_end_date: '2026-06-30', pxb_duration: 20, pxb_max_students: 200, pxb_location: '线上平台', pxb_teacher: '张老师', pxb_owner_user: 2, pxb_dept: 3, pxb_cover: '', pxb_tags: [6], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 1, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 5, pxb_content: '安全生产规范培训', kcgl_ids: [], required_course_ids: [11], elective_course_ids: [] },
  { id: 6, title: '继续教育学分补修班', summary: '继续教育学分补修', category_id: 8, pxb_zxf: 12, pxb_yhxf: 6, pxb_pxjd: 50, attachment: '', pxb_code: 'PX-2026-006', pxb_mode: 1, pxb_start_date: '2026-08-01', pxb_end_date: '2026-08-20', pxb_sign_start_date: '2026-07-01', pxb_sign_end_date: '2026-07-31', pxb_duration: 24, pxb_max_students: 150, pxb_location: '线上录播', pxb_teacher: '李老师', pxb_owner_user: 3, pxb_dept: 4, pxb_cover: '', pxb_tags: [8], pxb_audit_state: 2, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 2, pxb_exam_mode: 1, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 6, pxb_content: '继续教育学分课程', kcgl_ids: [], required_course_ids: [12], elective_course_ids: [13] },
  { id: 7, title: '分类1专项培训班', summary: '分类1专项培训', category_id: 1, pxb_zxf: 10, pxb_yhxf: 5, pxb_pxjd: 50, attachment: '', pxb_code: 'PX-2026-007', pxb_mode: 3, pxb_start_date: '2026-09-01', pxb_end_date: '2026-09-15', pxb_sign_start_date: '2026-08-01', pxb_sign_end_date: '2026-08-31', pxb_duration: 20, pxb_max_students: 60, pxb_location: '混合模式', pxb_teacher: '王老师', pxb_owner_user: 1, pxb_dept: 2, pxb_cover: '', pxb_tags: [1], pxb_audit_state: 0, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 1, pxb_certificate: 0, pxb_allow_replay: 1, pxb_sort: 7, pxb_content: '分类1专项培训内容', kcgl_ids: [], required_course_ids: [], elective_course_ids: [] },
  { id: 8, title: '分类2综合能力提升班', summary: '分类2综合能力培养', category_id: 2, pxb_zxf: 22, pxb_yhxf: 11, pxb_pxjd: 50, attachment: '', pxb_code: 'PX-2026-008', pxb_mode: 1, pxb_start_date: '2026-10-10', pxb_end_date: '2026-10-30', pxb_sign_start_date: '2026-09-10', pxb_sign_end_date: '2026-10-05', pxb_duration: 44, pxb_max_students: 70, pxb_location: '线上平台', pxb_teacher: '赵老师', pxb_owner_user: 2, pxb_dept: 1, pxb_cover: '', pxb_tags: [2], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 2, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 8, pxb_content: '综合能力提升课程', kcgl_ids: [], required_course_ids: [14], elective_course_ids: [15] },
  { id: 9, title: '思想政治专题研讨班', summary: '思想政治专题研讨', category_id: 3, pxb_zxf: 16, pxb_yhxf: 14, pxb_pxjd: 88, attachment: '', pxb_code: 'PX-2026-009', pxb_mode: 2, pxb_start_date: '2026-11-01', pxb_end_date: '2026-11-10', pxb_sign_start_date: '2026-10-01', pxb_sign_end_date: '2026-10-31', pxb_duration: 32, pxb_max_students: 120, pxb_location: '培训中心B栋201', pxb_teacher: '张老师', pxb_owner_user: 3, pxb_dept: 2, pxb_cover: '', pxb_tags: [3], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 2, pxb_exam_mode: 1, pxb_certificate: 1, pxb_allow_replay: 0, pxb_sort: 9, pxb_content: '思想政治专题研讨内容', kcgl_ids: [], required_course_ids: [], elective_course_ids: [] },
  { id: 10, title: '业务知识竞赛培训营', summary: '业务知识竞赛培训', category_id: 4, pxb_zxf: 20, pxb_yhxf: 4, pxb_pxjd: 20, attachment: '', pxb_code: 'PX-2026-010', pxb_mode: 1, pxb_start_date: '2026-12-01', pxb_end_date: '2026-12-20', pxb_sign_start_date: '2026-11-01', pxb_sign_end_date: '2026-11-30', pxb_duration: 40, pxb_max_students: 90, pxb_location: '线上直播', pxb_teacher: '李老师', pxb_owner_user: 1, pxb_dept: 3, pxb_cover: '', pxb_tags: [4], pxb_audit_state: 0, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 1, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 10, pxb_content: '业务知识竞赛培训内容', kcgl_ids: [], required_course_ids: [16], elective_course_ids: [] },
  { id: 11, title: '技能提升进阶培训班', summary: '技能提升进阶训练', category_id: 5, pxb_zxf: 28, pxb_yhxf: 21, pxb_pxjd: 75, attachment: '', pxb_code: 'PX-2026-011', pxb_mode: 3, pxb_start_date: '2027-01-05', pxb_end_date: '2027-01-25', pxb_sign_start_date: '2026-12-05', pxb_sign_end_date: '2026-12-31', pxb_duration: 56, pxb_max_students: 45, pxb_location: '混合模式', pxb_teacher: '王老师', pxb_owner_user: 2, pxb_dept: 1, pxb_cover: '', pxb_tags: [5], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 0, pxb_sign_mode: 3, pxb_exam_mode: 2, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 11, pxb_content: '技能提升进阶课程', kcgl_ids: [], required_course_ids: [17], elective_course_ids: [18] },
  { id: 12, title: '安全培训复训班', summary: '安全培训年度复训', category_id: 6, pxb_zxf: 10, pxb_yhxf: 9, pxb_pxjd: 90, attachment: '', pxb_code: 'PX-2026-012', pxb_mode: 1, pxb_start_date: '2027-02-01', pxb_end_date: '2027-02-05', pxb_sign_start_date: '2027-01-01', pxb_sign_end_date: '2027-01-31', pxb_duration: 10, pxb_max_students: 300, pxb_location: '线上平台', pxb_teacher: '赵老师', pxb_owner_user: 3, pxb_dept: 3, pxb_cover: '', pxb_tags: [6], pxb_audit_state: 1, pxb_enabled: 1, pxb_public: 1, pxb_sign_mode: 1, pxb_exam_mode: 1, pxb_certificate: 1, pxb_allow_replay: 1, pxb_sort: 12, pxb_content: '安全培训复训内容', kcgl_ids: [], required_course_ids: [19], elective_course_ids: [] }
]

// ============ 计算属性 ============
const filteredDataList = computed(() => {
  let result = [...mockTrainingList]
  if (queryParams.title) {
    result = result.filter(item => item.title.includes(queryParams.title))
  }
  if (queryParams.category_id) {
    result = result.filter(item => item.category_id === queryParams.category_id)
  }
  if (queryParams.pxb_mode) {
    result = result.filter(item => item.pxb_mode === queryParams.pxb_mode)
  }
  if (queryParams.pxb_audit_state !== '' && queryParams.pxb_audit_state !== null) {
    result = result.filter(item => item.pxb_audit_state === queryParams.pxb_audit_state)
  }
  if (advancedParams.pxb_code) {
    result = result.filter(item => item.pxb_code && item.pxb_code.includes(advancedParams.pxb_code))
  }
  if (advancedParams.pxb_start_date) {
    result = result.filter(item => item.pxb_start_date >= advancedParams.pxb_start_date)
  }
  if (advancedParams.pxb_end_date) {
    result = result.filter(item => item.pxb_end_date <= advancedParams.pxb_end_date)
  }
  if (advancedParams.pxb_sign_mode) {
    result = result.filter(item => item.pxb_sign_mode === advancedParams.pxb_sign_mode)
  }
  if (advancedParams.pxb_enabled !== '' && advancedParams.pxb_enabled !== null) {
    result = result.filter(item => item.pxb_enabled === advancedParams.pxb_enabled)
  }
  return result
})

// ============ 方法 ============
const getList = () => {
  loading.value = true
  setTimeout(() => {
    const filtered = filteredDataList.value
    total.value = filtered.length
    const start = (queryParams.pageNum - 1) * queryParams.pageSize
    const end = start + queryParams.pageSize
    dataList.value = filtered.slice(start, end)
    loading.value = false
  }, 300)
}

const getCategoryName = (id) => {
  const item = flatCategoryOptions.find(c => c.id === id)
  return item ? item.name : '未知分类'
}

const getModeLabel = (val) => {
  const item = pxbModeOptions.find(m => m.value === val)
  return item ? item.label : '未知'
}

const getAuditStateLabel = (val) => {
  const item = auditStateOptions.find(a => a.value === val)
  return item ? item.label : '未知'
}

const getAuditTagType = (val) => {
  if (val === 1) return 'success'
  if (val === 2) return 'danger'
  return 'warning'
}

const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const handleReset = () => {
  queryParams.title = ''
  queryParams.category_id = ''
  queryParams.pxb_mode = ''
  queryParams.pxb_audit_state = ''
  queryParams.pageNum = 1
  currentCategoryId.value = 0
  if (categoryTreeRef.value) {
    categoryTreeRef.value.setCurrentKey(0)
  }
  getList()
}

const handleAdvancedQuery = () => {
  queryParams.pageNum = 1
  Object.assign(queryParams, {
    title: advancedParams.title,
    category_id: advancedParams.category_id,
    pxb_mode: advancedParams.pxb_mode,
    pxb_audit_state: advancedParams.pxb_audit_state
  })
  advancedDrawerVisible.value = false
  getList()
}

const handleAdvancedReset = () => {
  Object.keys(advancedParams).forEach(key => {
    if (key === 'pxb_enabled') {
      advancedParams[key] = ''
    } else {
      advancedParams[key] = ''
    }
  })
}

const handleAdvancedDrawerClose = () => {
  getList()
}

const handleTreeNodeClick = (data) => {
  currentCategoryId.value = data.id
  queryParams.category_id = data.id === 0 ? '' : data.id
  queryParams.pageNum = 1
  getList()
}

const handleSelectionChange = (selection) => {
  selectedRows.value = selection
}

const handleAdd = () => {
  formMode.value = 'add'
  resetForm()
  formDialogVisible.value = true
}

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改')
    return
  }
  formMode.value = 'edit'
  resetForm()
  Object.assign(form, selectedRows.value[0])
  formDialogVisible.value = true
}

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看')
    return
  }
  formMode.value = 'view'
  resetForm()
  Object.assign(form, selectedRows.value[0])
  formDialogVisible.value = true
}

const resetForm = () => {
  Object.keys(form).forEach(key => {
    if (key === 'id') {
      form[key] = null
    } else if (key === 'pxb_tags') {
      form[key] = []
    } else if (Array.isArray(form[key])) {
      form[key] = []
    } else if (typeof form[key] === 'number') {
      form[key] = 0
    } else {
      form[key] = ''
    }
  })
  form.pxb_mode = 1
  form.pxb_audit_state = 0
  form.pxb_enabled = 1
  form.pxb_public = 1
  form.pxb_sign_mode = 1
}

const submitForm = async () => {
  if (formMode.value === 'view') return
  try {
    await formRef.value.validate()
    if (formMode.value === 'add') {
      form.id = Date.now()
      mockTrainingList.unshift({ ...form })
      ElMessage.success('添加成功')
    } else {
      const index = mockTrainingList.findIndex(item => item.id === form.id)
      if (index !== -1) {
        mockTrainingList[index] = { ...form }
      }
      ElMessage.success('修改成功')
    }
    formDialogVisible.value = false
    getList()
  } catch (err) {
    // 校验失败不处理
  }
}

const handleDialogClose = () => {
  getList()
}

const handleOpenDetail = (row) => {
  router.push({
    path: DETAIL_PAGE_ROUTE,
    query: {
      id: row.id,
      mode: 'view',
      noLayout: '1'
    }
  })
}

const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${TABLE_NAME}/importTemplate`, '_blank')
  ElMessage.success('模板下载已开始')
}

const handleFileChange = (file) => {
  importFile.value = file.raw
}

const handleFileRemove = () => {
  importFile.value = null
}

const handleImportSubmit = async () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件')
    return
  }
  importing.value = true
  try {
    const formData = new FormData()
    formData.append('file', importFile.value)
    // 模拟导入
    await new Promise(resolve => setTimeout(resolve, 1000))
    // 模拟新增2条导入数据
    const newImport1 = {
      ...mockTrainingList[0],
      id: Date.now() + 1,
      title: '导入培训班A',
      pxb_code: 'PX-IMP-001'
    }
    const newImport2 = {
      ...mockTrainingList[1],
      id: Date.now() + 2,
      title: '导入培训班B',
      pxb_code: 'PX-IMP-002'
    }
    mockTrainingList.unshift(newImport1, newImport2)
    ElMessage.success('导入成功')
    importDialogVisible.value = false
    importFile.value = null
    if (uploadRef.value) {
      uploadRef.value.clearFiles()
    }
    getList()
  } catch (err) {
    ElMessage.error('导入失败，请检查文件格式')
  } finally {
    importing.value = false
  }
}

const handleExport = () => {
  const ids = selectedRows.value.map(row => row.id)
  let exportUrl = `/lowCode/data/${TABLE_NAME}/export`
  if (ids.length > 0) {
    exportUrl += `?ids=${ids.join(',')}`
  } else {
    exportUrl += `?pageNum=${queryParams.pageNum}&pageSize=${queryParams.pageSize}`
    if (queryParams.title) exportUrl += `&title=${encodeURIComponent(queryParams.title)}`
    if (queryParams.category_id) exportUrl += `&category_id=${queryParams.category_id}`
    if (queryParams.pxb_mode) exportUrl += `&pxb_mode=${queryParams.pxb_mode}`
    if (queryParams.pxb_audit_state !== '' && queryParams.pxb_audit_state !== null) exportUrl += `&pxb_audit_state=${queryParams.pxb_audit_state}`
  }
  window.open(exportUrl, '_blank')
  ElMessage.success('导出已开始')
}

// ============ 生命周期 ============
onMounted(() => {
  getList()
})
</script>

<style scoped>
.training-management {
  min-height: 100vh;
  background: #f5f7fa;
  padding: 16px;
}

.page-layout {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

/* 左侧分类树 */
.left-tree-panel {
  width: 260px;
  min-width: 260px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  overflow: hidden;
  flex-shrink: 0;
}

.tree-panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  font-weight: 600;
  font-size: 15px;
  color: #303133;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border-bottom: 1px solid #e4e7ed;
}

.tree-panel-title i {
  color: #409eff;
  font-size: 18px;
}

.category-tree {
  padding: 12px 8px;
  max-height: calc(100vh - 180px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.category-tree :deep(.el-tree-node__content) {
  height: auto;
  padding: 0;
  margin: 4px 8px;
  border-radius: 8px;
  transition: all 0.25s ease;
}

.category-tree :deep(.el-tree-node__content:hover) {
  background: #f5f7fa;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  width: 100%;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
  cursor: pointer;
  transition: all 0.25s ease;
  font-size: 14px;
  color: #606266;
  background: #fff;
}

.tree-node-card:hover {
  border-color: #409eff;
  color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

.tree-node-card.is-active {
  border-color: #409eff;
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
  color: #409eff;
  font-weight: 600;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.2);
}

.tree-node-card i {
  font-size: 16px;
  flex-shrink: 0;
}

.tree-node-label {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 右侧主内容 */
.right-main-panel {
  flex: 1;
  min-width: 0;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 16px;
}

/* 查询区 */
.query-section {
  margin-bottom: 8px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin: 0;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
  margin-right: 0;
}

/* 操作按钮区 */
.action-section {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 0 16px 0;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 16px;
}

/* 表格 */
.data-table {
  width: 100%;
  margin-bottom: 16px;
}

.data-table :deep(.el-table__header th) {
  background: #fafafa;
  font-weight: 600;
  color: #303133;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
}

/* 高级查询抽屉 */
.advanced-form {
  padding: 8px 0;
}

.drawer-footer {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
  margin-top: 16px;
}

/* 表单 */
.data-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

/* 导入弹窗 */
.import-content {
  padding: 4px 0;
}

.import-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: #f0f9ff;
  border-radius: 6px;
  color: #409eff;
  font-size: 13px;
  margin-bottom: 16px;
}

.import-tip i {
  font-size: 16px;
}

.import-actions {
  margin-bottom: 16px;
  display: flex;
  justify-content: center;
}

.upload-area {
  width: 100%;
}

.upload-area :deep(.el-upload-dragger) {
  padding: 32px 16px;
}
</style>


















































































































































































































































































































































































































































































































