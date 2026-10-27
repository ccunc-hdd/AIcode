<template>
  <title>试题管理详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="试题管理,试题选项,在线考试,题库管理">
  <meta name="description" content="试题管理详情页用于维护试题基本信息、试题内容与答案、附件资料及试题选项，支持新增、编辑、删除、导入导出试题选项，实现在线考试题库的精细化管理。">

  <div class="app-container">
    <!-- 顶部操作按钮区 -->
    <!-- LC_DYNAMIC_START: query_stgl_actions -->
    <div class="action-bar" data-lc-type="query" data-lc-desc="试题管理详情页操作按钮">
      <el-button v-if="modelPerm.canEdit === 1" type="primary" icon="el-icon-check" @click="handleSave">保存</el-button>
      <el-button v-if="modelPerm.canEdit === 1" type="success" icon="el-icon-s-promotion" @click="handleSubmit">提交</el-button>
      <el-button icon="el-icon-back" @click="handleBack">返回</el-button>
      <el-button icon="el-icon-refresh" @click="handleRefresh">刷新</el-button>
    </div>
    <!-- LC_DYNAMIC_END -->

    <el-tabs v-model="activeTab" class="detail-tabs" @tab-change="handleTabChange">
      <!-- 页签一：试题信息 -->
      <el-tab-pane label="试题信息" name="base">
        <!-- LC_DYNAMIC_START: form_lc_stgl -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="120px"
          class="detail-form"
          data-lc-type="form"
          data-lc-table="lc_stgl"
          data-lc-desc="试题管理试题信息保存表单"
        >
          <!-- 基本信息分组 -->
          <div class="form-group" :class="{ 'group-collapsed': !groupState.base }">
            <div class="group-header" @click="toggleGroup('base')">
              <span class="group-title">
                <i class="el-icon-document"></i>
                基本信息
              </span>
              <i :class="groupState.base ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="group-toggle-icon"></i>
            </div>
            <div v-show="groupState.base" class="group-body">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="试题名称" prop="title">
                    <el-input v-model="form.title" placeholder="请输入试题名称" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="试题编号" prop="stbh">
                    <el-input v-model="form.stbh" placeholder="请输入试题编号" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: tree_lc_stgl_category_id -->
                  <el-form-item label="试题分类" prop="category_id"
                    data-lc-type="tree"
                    data-lc-category-type="lc_stgl_category_id"
                    data-lc-desc="试题分类树选择">
                    <el-cascader
                      v-model="form.category_id"
                      :options="categoryOptions"
                      :props="{ label: 'label', value: 'label', children: 'children', checkStrictly: true, emitPath: false }"
                      placeholder="请选择试题分类"
                      clearable
                      style="width: 100%"
                    />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <el-form-item label="试题类型" prop="stlx">
                    <el-select v-model="form.stlx" placeholder="请选择试题类型" clearable style="width: 100%">
                      <el-option v-for="item in stlxOptions" :key="item.id" :label="item.label" :value="item.label" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="难度等级" prop="nddj">
                    <el-select v-model="form.nddj" placeholder="请选择难度等级" clearable style="width: 100%">
                      <el-option v-for="item in nddjOptions" :key="item.id" :label="item.label" :value="item.label" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="建议分数" prop="sjfs">
                    <el-input-number v-model="form.sjfs" :min="0" :max="100" :step="0.5" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="是否启用" prop="sfqy">
                    <el-switch v-model="form.sfqy" active-text="启用" inactive-text="停用" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="数据审核状态">
                    <el-input :model-value="form.audit_status" disabled />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="摘要" prop="summary">
                    <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入摘要" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 试题内容与答案分组 -->
          <div class="form-group" :class="{ 'group-collapsed': !groupState.content }">
            <div class="group-header" @click="toggleGroup('content')">
              <span class="group-title">
                <i class="el-icon-edit-outline"></i>
                试题内容与答案
              </span>
              <i :class="groupState.content ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="group-toggle-icon"></i>
            </div>
            <div v-show="groupState.content" class="group-body">
              <el-form-item label="试题内容" prop="stnr">
                <Editor v-model="form.stnr" :height="600" placeholder="请输入试题内容" />
              </el-form-item>
              <el-form-item label="参考答案" prop="da">
                <Editor v-model="form.da" :height="600" placeholder="请输入参考答案" />
              </el-form-item>
              <el-form-item label="解析" prop="jx">
                <Editor v-model="form.jx" :height="600" placeholder="请输入解析" />
              </el-form-item>
            </div>
          </div>

          <!-- 附件资料分组 -->
          <div class="form-group" :class="{ 'group-collapsed': !groupState.attachment }">
            <div class="group-header" @click="toggleGroup('attachment')">
              <span class="group-title">
                <i class="el-icon-paperclip"></i>
                附件资料
              </span>
              <i :class="groupState.attachment ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="group-toggle-icon"></i>
            </div>
            <div v-show="groupState.attachment" class="group-body">
              <el-form-item label="附件" prop="attachment">
                <file-upload v-model="form.attachment" :action="getUploadAction('lc_stgl')" />
              </el-form-item>
            </div>
          </div>

          <!-- 审计信息分组 -->
          <div class="form-group" :class="{ 'group-collapsed': !groupState.audit }">
            <div class="group-header" @click="toggleGroup('audit')">
              <span class="group-title">
                <i class="el-icon-time"></i>
                审计信息
              </span>
              <i :class="groupState.audit ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="group-toggle-icon"></i>
            </div>
            <div v-show="groupState.audit" class="group-body">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="创建者">
                    <el-input :model-value="auditInfo.creatorName" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="创建者所在部门">
                    <el-input :model-value="auditInfo.creatorDept" disabled />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="创建者所在单位">
                    <el-input :model-value="auditInfo.creatorOrg" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="创建时间">
                    <el-input :model-value="auditInfo.createTime" disabled />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="修改时间">
                    <el-input :model-value="auditInfo.updateTime" disabled />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 页签二：试题选项 -->
      <el-tab-pane label="试题选项" name="options" lazy>
        <!-- 操作按钮区 -->
        <!-- LC_DYNAMIC_START: query_lc_stxx_actions -->
        <div class="option-actions" data-lc-type="query" data-lc-desc="试题选项操作按钮区">
          <el-button v-if="modelPerm.canAdd === 1" type="primary" icon="el-icon-plus" @click="handleAddOption">添加选项</el-button>
          <el-button v-if="modelPerm.canEdit === 1" type="warning" icon="el-icon-edit" :disabled="!selectedOptionRows.length" @click="handleEditOption">修改选项</el-button>
          <el-button v-if="modelPerm.canDelete === 1" type="danger" icon="el-icon-delete" :disabled="!selectedOptionRows.length" @click="handleDeleteOptions">删除选项</el-button>
          <el-button v-if="modelPerm.canView === 1" icon="el-icon-view" :disabled="!selectedOptionRows.length" @click="handleViewOption">查看选项</el-button>
          <el-button v-if="modelPerm.canEdit === 1" icon="el-icon-top" :disabled="!selectedOptionRows.length || selectedOptionRows.length > 1" @click="handleMoveUp">上移</el-button>
          <el-button v-if="modelPerm.canEdit === 1" icon="el-icon-bottom" :disabled="!selectedOptionRows.length || selectedOptionRows.length > 1" @click="handleMoveDown">下移</el-button>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: table_lc_stxx -->
        <el-table
          :data="optionList"
          style="width: 100%"
          data-lc-type="table"
          data-lc-table="lc_stxx"
          data-lc-desc="试题选项列表"
          @selection-change="handleOptionSelectionChange"
        >
          <el-table-column type="selection" width="50" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column label="选项编号" width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewOption(row)">{{ row.xxbh }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="xxnr" label="选项内容" min-width="200" show-overflow-tooltip />
          <el-table-column label="是否正确" width="90">
            <template #default="{ row }">
              <el-tag v-if="row.sfzq" type="success" size="small">正确</el-tag>
              <el-tag v-else type="info" size="small">错误</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="xxpx" label="选项排序" width="90" />
          <el-table-column prop="summary" label="备注说明" min-width="150" show-overflow-tooltip />
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>
    </el-tabs>

    <!-- 选项维护弹窗 -->
    <el-dialog
      v-model="optionDialogVisible"
      :title="optionDialogTitle"
      width="560px"
      destroy-on-close
      @close="handleOptionDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_stxx -->
      <el-form
        ref="optionFormRef"
        :model="optionForm"
        :rules="optionRules"
        label-width="100px"
        data-lc-type="form"
        data-lc-table="lc_stxx"
        data-lc-desc="试题选项维护弹窗表单"
      >
        <el-form-item label="所属试题ID" prop="title">
          <el-input v-model="optionForm.title" disabled />
        </el-form-item>
        <el-form-item label="选项编号" prop="xxbh">
          <el-input v-model="optionForm.xxbh" placeholder="请输入选项编号" :disabled="optionDialogMode === 'view'" />
        </el-form-item>
        <el-form-item label="选项内容" prop="xxnr">
          <el-input v-model="optionForm.xxnr" placeholder="请输入选项内容" :disabled="optionDialogMode === 'view'" />
        </el-form-item>
        <el-form-item label="是否正确" prop="sfzq">
          <el-switch v-model="optionForm.sfzq" :disabled="optionDialogMode === 'view'" active-text="是" inactive-text="否" />
        </el-form-item>
        <el-form-item label="选项排序" prop="xxpx">
          <el-input-number v-model="optionForm.xxpx" :min="1" :max="999" :disabled="optionDialogMode === 'view'" />
        </el-form-item>
        <el-form-item label="备注说明" prop="summary">
          <el-input v-model="optionForm.summary" type="textarea" :rows="3" placeholder="请输入备注说明" :disabled="optionDialogMode === 'view'" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="optionDialogVisible = false">取消</el-button>
        <el-button v-if="optionDialogMode !== 'view'" type="primary" @click="handleOptionSave">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const route = useRoute();
const router = useRouter();

// 子应用路由前缀
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`;
  return path;
};

// 模块权限（model_id 来自 metadata）
const modelId = 347970444416126976;
const modelPerm = ref({});

// 布尔字段兼容（'0'/'1'/0/1/true）
const isTrue = (val) => val === true || val === 1 || val === '1';

// 附件上传 action（file-upload 组件内部拼 base API，只传相对路径）
const getUploadAction = (tName) => `/lowCode/file/upload/${tName}`;

// ==================== 基础状态 ====================
const activeTab = ref('base');
const formRef = ref(null);
const optionFormRef = ref(null);
const optionDialogVisible = ref(false);
const optionDialogMode = ref('add'); // add | edit | view
const optionDialogTitle = computed(() => {
  if (optionDialogMode.value === 'add') return '添加选项';
  if (optionDialogMode.value === 'edit') return '修改选项';
  return '查看选项';
});
const selectedOptionRows = ref([]);
const loading = ref(false);

// 分组展开状态
const groupState = reactive({
  base: true,
  content: true,
  attachment: true,
  audit: true
});

// ==================== 表单数据（lc_stgl） ====================
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  stbh: '',
  stlx: '',
  nddj: '',
  sjfs: 0,
  sfqy: false,
  stnr: '',
  da: '',
  jx: '',
  stxx_ids: '',
  audit_status: ''
});

// 审计信息（只读展示，来自详情数据服务翻译列）
const auditInfo = reactive({
  creatorName: '',
  creatorDept: '',
  creatorOrg: '',
  createTime: '',
  updateTime: ''
});

// ==================== 字典选项（动态加载，lc_stgl 字典字段存中文 node_name） ====================
const categoryOptions = ref([]);
const stlxOptions = ref([]);
const nddjOptions = ref([]);

// ==================== 试题选项数据（lc_stxx） ====================
const optionList = ref([]);

// ==================== 选项弹窗表单 ====================
const optionForm = reactive({
  id: null,
  title: '',
  xxbh: '',
  xxnr: '',
  sfzq: false,
  xxpx: 1,
  summary: ''
});

// ==================== 表单校验规则 ====================
const rules = {
  title: [{ required: true, message: '请输入试题名称', trigger: 'blur' }],
  stbh: [{ required: true, message: '请输入试题编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试题分类', trigger: 'change' }],
  stlx: [{ required: true, message: '请选择试题类型', trigger: 'change' }],
  nddj: [{ required: true, message: '请选择难度等级', trigger: 'change' }],
  sjfs: [{ required: true, message: '请输入建议分数', trigger: 'blur' }],
  stnr: [{ required: true, message: '请输入试题内容', trigger: 'blur' }],
  da: [{ required: true, message: '请输入参考答案', trigger: 'blur' }],
  jx: [{ required: true, message: '请输入解析', trigger: 'blur' }]
};

const optionRules = {
  title: [{ required: true, message: '所属试题ID不能为空', trigger: 'blur' }],
  xxbh: [{ required: true, message: '请输入选项编号', trigger: 'blur' }],
  xxnr: [{ required: true, message: '请输入选项内容', trigger: 'blur' }],
  xxpx: [{ required: true, message: '请输入选项排序', trigger: 'blur' }]
};

// ==================== 分组展开收起 ====================
const toggleGroup = (key) => {
  groupState[key] = !groupState[key];
};

// ==================== 页签切换 ====================
const handleTabChange = (name) => {
  if (name === 'options') {
    loadOptionList();
  }
};

// ==================== 字典选项加载 ====================
const buildTree = (list) => {
  const map = {};
  const roots = [];
  (list || []).forEach((item) => {
    map[item.id] = { id: item.id, label: item.label, children: [] };
  });
  (list || []).forEach((item) => {
    const node = map[item.id];
    if (item.parentId && map[item.parentId]) {
      map[item.parentId].children.push(node);
    } else {
      roots.push(node);
    }
  });
  return roots;
};

const loadCategoryOptions = async () => {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_stgl_category_id' } });
    if (res.code === 200 && res.data) {
      categoryOptions.value = buildTree(res.data);
    }
  } catch (e) {
    // 分类树加载失败静默，避免阻塞页面
  }
};

const loadStlxOptions = async () => {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_stgl_stlx' } });
    if (res.code === 200 && res.data) {
      stlxOptions.value = res.data;
    }
  } catch (e) {
    // 试题类型加载失败静默
  }
};

const loadNddjOptions = async () => {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_stgl_nddj' } });
    if (res.code === 200 && res.data) {
      nddjOptions.value = res.data;
    }
  } catch (e) {
    // 难度等级加载失败静默
  }
};

// ==================== 加载数据 ====================
const getDetail = async () => {
  const id = route.query.id || route.params.id;
  if (!id) {
    ElMessage.warning('缺少试题ID');
    return;
  }
  loading.value = true;
  try {
    const res = await request({ url: '/api/lc/data-service/api_stglxqy_detail', method: 'post', data: { id: Number(id) } });
    const row = (Array.isArray(res.data) ? res.data[0] : res.data) || {};
    Object.assign(form, {
      id: row.id,
      title: row.title || '',
      summary: row.summary || '',
      category_id: row.category_id || '',
      attachment: row.attachment || '',
      stbh: row.stbh || '',
      stlx: row.stlx || '',
      nddj: row.nddj || '',
      sjfs: row.sjfs ?? 0,
      sfqy: isTrue(row.sfqy),
      stnr: row.stnr || '',
      da: row.da || '',
      jx: row.jx || '',
      stxx_ids: row.stxx_ids || '',
      audit_status: row.audit_status || ''
    });
    Object.assign(auditInfo, {
      creatorName: row.creatorName || '',
      creatorDept: row.creatorDept || '',
      creatorOrg: row.creatorOrg || '',
      createTime: row.create_time || '',
      updateTime: row.update_time || ''
    });
  } catch (error) {
    ElMessage.error('数据加载失败');
  } finally {
    loading.value = false;
  }
};

const loadOptionList = async () => {
  const stglId = form.id;
  if (!stglId) {
    optionList.value = [];
    return;
  }
  try {
    const res = await request({ url: '/api/lc/data-service/api_stglxqy_option_list', method: 'post', data: { stglId: Number(stglId) } });
    optionList.value = Array.isArray(res.data) ? res.data : [];
  } catch (error) {
    ElMessage.error('试题选项加载失败');
  }
};

// ==================== 保存与提交 ====================
const buildStglPayload = () => {
  return {
    title: form.title,
    summary: form.summary,
    category_id: form.category_id,
    attachment: form.attachment,
    stbh: form.stbh,
    stlx: form.stlx,
    nddj: form.nddj,
    sjfs: form.sjfs,
    sfqy: form.sfqy ? '1' : '0',
    stnr: form.stnr,
    da: form.da,
    jx: form.jx
  };
};

const handleSave = async () => {
  try {
    await formRef.value.validate();
    loading.value = true;
    await request({ url: '/lowCode/data/lc_stgl/' + form.id, method: 'put', data: buildStglPayload() });
    ElMessage.success('保存成功');
    getDetail();
  } catch (error) {
    if (error !== 'validation failed') {
      ElMessage.error('保存失败');
    }
  } finally {
    loading.value = false;
  }
};

const handleSubmit = async () => {
  try {
    await formRef.value.validate();
    loading.value = true;
    await request({ url: '/lowCode/data/lc_stgl/' + form.id, method: 'put', data: buildStglPayload() });
    try {
      await request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId, recordId: form.id } });
      ElMessage.success('提交成功，数据已提交审核');
    } catch (e) {
      ElMessage.success('已保存，提交审核失败');
    }
    getDetail();
  } catch (error) {
    if (error !== 'validation failed') {
      ElMessage.error('提交失败');
    }
  } finally {
    loading.value = false;
  }
};

// ==================== 返回与刷新 ====================
const handleBack = () => {
  router.push(getRoutePath('/dynamic/lc_stgl/stglgl_6371_0'));
};

const handleRefresh = () => {
  getDetail();
  if (activeTab.value === 'options') {
    loadOptionList();
  }
};

// ==================== 选项列表操作 ====================
const handleOptionSelectionChange = (selection) => {
  selectedOptionRows.value = selection;
};

const resetOptionForm = () => {
  optionForm.id = null;
  optionForm.title = form.id ? String(form.id) : '';
  optionForm.xxbh = '';
  optionForm.xxnr = '';
  optionForm.sfzq = false;
  optionForm.xxpx = optionList.value.length + 1;
  optionForm.summary = '';
};

const handleAddOption = () => {
  optionDialogMode.value = 'add';
  resetOptionForm();
  optionDialogVisible.value = true;
};

const handleEditOption = () => {
  if (!selectedOptionRows.value.length) {
    ElMessage.warning('请先勾选一条选项记录');
    return;
  }
  const row = selectedOptionRows.value[0];
  optionDialogMode.value = 'edit';
  Object.assign(optionForm, {
    id: row.id,
    title: row.title,
    xxbh: row.xxbh,
    xxnr: row.xxnr,
    sfzq: isTrue(row.sfzq),
    xxpx: row.xxpx,
    summary: row.summary
  });
  optionDialogVisible.value = true;
};

const handleViewOption = (row) => {
  optionDialogMode.value = 'view';
  const targetRow = row || selectedOptionRows.value[0];
  if (!targetRow) {
    ElMessage.warning('请先勾选一条选项记录');
    return;
  }
  Object.assign(optionForm, {
    id: targetRow.id,
    title: targetRow.title,
    xxbh: targetRow.xxbh,
    xxnr: targetRow.xxnr,
    sfzq: isTrue(targetRow.sfzq),
    xxpx: targetRow.xxpx,
    summary: targetRow.summary
  });
  optionDialogVisible.value = true;
};

const handleDeleteOptions = async () => {
  if (!selectedOptionRows.value.length) {
    ElMessage.warning('请先勾选要删除的选项');
    return;
  }
  try {
    await ElMessageBox.confirm('确认删除选中的选项记录？', '提示', { type: 'warning' });
    const ids = selectedOptionRows.value.map((r) => r.id);
    await request({ url: '/lowCode/data/lc_stxx/' + ids.join(','), method: 'delete' });
    selectedOptionRows.value = [];
    ElMessage.success('删除成功');
    loadOptionList();
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

const handleMoveUp = async () => {
  if (selectedOptionRows.value.length !== 1) {
    ElMessage.warning('请勾选一条选项进行上移');
    return;
  }
  const row = selectedOptionRows.value[0];
  const index = optionList.value.findIndex((item) => item.id === row.id);
  if (index <= 0) {
    ElMessage.warning('已是第一条选项');
    return;
  }
  const prev = optionList.value[index - 1];
  await request({ url: '/lowCode/data/lc_stxx/' + row.id, method: 'put', data: { xxpx: prev.xxpx } });
  await request({ url: '/lowCode/data/lc_stxx/' + prev.id, method: 'put', data: { xxpx: row.xxpx } });
  ElMessage.success('上移成功');
  loadOptionList();
};

const handleMoveDown = async () => {
  if (selectedOptionRows.value.length !== 1) {
    ElMessage.warning('请勾选一条选项进行下移');
    return;
  }
  const row = selectedOptionRows.value[0];
  const index = optionList.value.findIndex((item) => item.id === row.id);
  if (index >= optionList.value.length - 1) {
    ElMessage.warning('已是最后一条选项');
    return;
  }
  const next = optionList.value[index + 1];
  await request({ url: '/lowCode/data/lc_stxx/' + row.id, method: 'put', data: { xxpx: next.xxpx } });
  await request({ url: '/lowCode/data/lc_stxx/' + next.id, method: 'put', data: { xxpx: row.xxpx } });
  ElMessage.success('下移成功');
  loadOptionList();
};

// ==================== 选项弹窗保存与关闭 ====================
const handleOptionSave = async () => {
  try {
    await optionFormRef.value.validate();
    const payload = {
      title: optionForm.title,
      xxbh: optionForm.xxbh,
      xxnr: optionForm.xxnr,
      sfzq: optionForm.sfzq ? '1' : '0',
      xxpx: optionForm.xxpx,
      summary: optionForm.summary
    };
    if (optionDialogMode.value === 'add') {
      await request({ url: '/lowCode/data/lc_stxx', method: 'post', data: payload });
      ElMessage.success('选项添加成功');
    } else {
      await request({ url: '/lowCode/data/lc_stxx/' + optionForm.id, method: 'put', data: payload });
      ElMessage.success('选项修改成功');
    }
    optionDialogVisible.value = false;
    selectedOptionRows.value = [];
    loadOptionList();
  } catch (error) {
    if (error !== 'validation failed') {
      ElMessage.error('操作失败');
    }
  }
};

const handleOptionDialogClose = () => {
  // 弹窗关闭后刷新选项列表（包括取消、点X、遮罩关闭）
  loadOptionList();
};

// ==================== 初始化 ====================
onMounted(async () => {
  loadCategoryOptions();
  loadStlxOptions();
  loadNddjOptions();
  try {
    const res = await request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' });
    modelPerm.value = res.data || res || {};
  } catch (e) {
    // 权限获取失败时不阻塞页面加载
  }
  getDetail();
  if (activeTab.value === 'options') {
    loadOptionList();
  }
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

/* 顶部操作按钮区 */
.action-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

/* 页签样式 */
.detail-tabs {
  background: #fff;
  border-radius: 8px;
  padding: 0 16px 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

/* 表单分组样式 */
.form-group {
  margin-bottom: 20px;
  border: 1px solid #e8ecf1;
  border-radius: 8px;
  overflow: hidden;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  cursor: pointer;
  background: linear-gradient(135deg, #f0f4ff 0%, #e8f0fe 100%);
  user-select: none;
  transition: background 0.2s;
}

.group-header:hover {
  background: linear-gradient(135deg, #e3ecff 0%, #d8e6fd 100%);
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #2c3e50;
}

.group-title i {
  font-size: 16px;
  color: #409eff;
}

.group-toggle-icon {
  font-size: 14px;
  color: #909399;
  transition: transform 0.2s;
}

.group-body {
  padding: 20px 16px 8px;
  background: #fff;
}

.group-collapsed .group-body {
  display: none;
}

/* 选项操作按钮区 */
.option-actions {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

/* 弹窗内表单样式 */
:deep(.el-dialog__body) {
  padding: 20px 24px;
}

/* 滚动条美化 */
.el-table {
  scrollbar-width: thin;
}

.el-table::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.el-table::-webkit-scrollbar-thumb {
  background: #c1c7cd;
  border-radius: 3px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .action-bar {
    flex-wrap: wrap;
  }
}
</style>


















































































































































































































































































































































































































































































































