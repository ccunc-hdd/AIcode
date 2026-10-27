<template>
  <div class="lc-form-wrapper">

    <template v-if="showViewTabs">
      <el-tabs v-model="viewActiveTab" class="lc-form-view-tabs">
        <el-tab-pane label="基础信息" name="base">
          <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
            <el-row :gutter="0">
          <el-col :span="12">
            <el-form-item label="公告标题" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入公告标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公告类别" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择公告类别" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件" prop="attachment">
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_tzgg')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公告文号" prop="notice_code">
              <span v-if="isReadOnly">{{ form.notice_code }}</span>
              <el-input v-else v-model="form.notice_code" placeholder="请输入公告文号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="紧急程度" prop="urgency">
              <span v-if="isReadOnly">{{ getLabel(urgencyOptions, form.urgency) }}</span>
              <el-select v-else v-model="form.urgency" placeholder="请选择紧急程度" style="width: 100%">
                <el-option v-for="item in urgencyOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布范围" prop="publish_scope">
              <span v-if="isReadOnly">{{ getLabel(publish_scopeOptions, form.publish_scope) }}</span>
              <el-select v-else v-model="form.publish_scope" placeholder="请选择发布范围" style="width: 100%">
                <el-option v-for="item in publish_scopeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="来源部门" prop="source_dept">
              <span v-if="isReadOnly">{{ getLabel(source_deptOptions, form.source_dept) }}</span>
              <el-cascader v-else v-model="form.source_dept" :options="source_deptOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择来源部门" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="发布人" prop="publisher">
              <RelatedField v-model="form.publisher" table-name="lc_tzgg" column-name="publisher" dialog-type="select" show-type="title" placeholder="请选择发布人" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="form.is_top" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否弹窗" prop="is_popup">
              <el-switch v-model="form.is_popup" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="有效期" prop="valid_period">
              <span v-if="isReadOnly">{{ form.valid_period }}</span>
              <el-input v-else v-model="form.valid_period" placeholder="请输入有效期" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图片" prop="cover_image">
              <image-upload v-model="form.cover_image" :action="getUploadAction('lc_tzgg')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="正文内容" prop="notice_content" class="is-vertical">
              <div v-if="isReadOnly" v-html="form.notice_content" class="editor-content-view"></div>
              <Editor v-else v-model="form.notice_content" :min-height="500" />
            </el-form-item>
          </el-col>
            </el-row>
          </el-form>
        </el-tab-pane>
        <el-tab-pane v-if="isWorkflowEnabled" label="审核记录" name="auditRecord" lazy>
          <div class="lc-form-flow-pane">
            <LcAuditRecord :instance-id="instanceId" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="isWorkflowEnabled" label="流程图" name="flowChart" lazy>
          <div class="lc-form-flow-pane">
            <LcFlowChart v-if="viewActiveTab === 'flowChart'" :instance-id="instanceId" :key="instanceId || 'no-flow'" />
          </div>
        </el-tab-pane>
      </el-tabs>
      <div v-if="canShowAuditActions" class="audit-panel-area">
        <el-divider content-position="left">工作流审批处理</el-divider>
        <el-form :model="auditForm" ref="auditFormRef" label-width="120px" style="margin-top: 15px;">
          <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
            <el-input type="textarea" :rows="3" v-model="auditForm.message" placeholder="请在此输入审核审批处理意见..." />
          </el-form-item>
          <el-form-item>
            <div class="audit-actions">
              <el-button type="success" icon="Check" @click="handleAuditApprove">审批通过</el-button>
              <el-button type="danger" icon="Close" @click="handleAuditReject">审批驳回</el-button>
            </div>
          </el-form-item>
        </el-form>
      </div>
      <div class="form-footer-actions" v-if="canShowSubmitReview || canShowEditInView">
        <el-button v-if="canShowSubmitReview" type="success" icon="Promotion" :loading="submitReviewLoading" @click="handleSubmitReview">提交审核</el-button>
        <el-button v-if="canShowEditInView" type="primary" icon="Edit" @click="handleEdit">修改</el-button>
      </div>
    </template>
    <template v-if="!showViewTabs">
    <el-card shadow="hover">

      <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
        <el-row :gutter="0">
          <el-col :span="12">
            <el-form-item label="公告标题" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入公告标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公告类别" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择公告类别" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件" prop="attachment">
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_tzgg')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公告文号" prop="notice_code">
              <span v-if="isReadOnly">{{ form.notice_code }}</span>
              <el-input v-else v-model="form.notice_code" placeholder="请输入公告文号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="紧急程度" prop="urgency">
              <span v-if="isReadOnly">{{ getLabel(urgencyOptions, form.urgency) }}</span>
              <el-select v-else v-model="form.urgency" placeholder="请选择紧急程度" style="width: 100%">
                <el-option v-for="item in urgencyOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布范围" prop="publish_scope">
              <span v-if="isReadOnly">{{ getLabel(publish_scopeOptions, form.publish_scope) }}</span>
              <el-select v-else v-model="form.publish_scope" placeholder="请选择发布范围" style="width: 100%">
                <el-option v-for="item in publish_scopeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="来源部门" prop="source_dept">
              <span v-if="isReadOnly">{{ getLabel(source_deptOptions, form.source_dept) }}</span>
              <el-cascader v-else v-model="form.source_dept" :options="source_deptOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择来源部门" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="发布人" prop="publisher">
              <RelatedField v-model="form.publisher" table-name="lc_tzgg" column-name="publisher" dialog-type="select" show-type="title" placeholder="请选择发布人" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="form.is_top" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否弹窗" prop="is_popup">
              <el-switch v-model="form.is_popup" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="有效期" prop="valid_period">
              <span v-if="isReadOnly">{{ form.valid_period }}</span>
              <el-input v-else v-model="form.valid_period" placeholder="请输入有效期" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图片" prop="cover_image">
              <image-upload v-model="form.cover_image" :action="getUploadAction('lc_tzgg')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="正文内容" prop="notice_content" class="is-vertical">
              <div v-if="isReadOnly" v-html="form.notice_content" class="editor-content-view"></div>
              <Editor v-else v-model="form.notice_content" :min-height="500" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div class="form-footer-actions" v-if="canSubmit">
        <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
        <el-button @click="onReset">重置</el-button>
      </div>
    </el-card>
    </template>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined } // add, edit, view, audit, copy
});

const route = useRoute();
const router = useRouter();
const rawRoute = route; // Cache for closure if needed
const emit = defineEmits(['success', 'cancel', 'switch-mode']);

const normalizePageMode = (mode) => {
  const m = (mode ?? '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'edit';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['copy', 'clone'].includes(m)) return 'copy';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  if (m === 'audit') return 'audit';
  return m || 'add';
};
const currentId = computed(() => {
  // 如果通过 Props 传入了模式，说明它是作为子表单操作，ID 必须来自 Props 或后续提交产生，绝不能读取全局路由
  if (props.mode) return props.id;
  return props.id || (route && route.path && route.path.includes('/dynamic/') ? route.query?.id : undefined);
});
const currentMode = computed(() => {
  const raw = props.mode || (route && route.path && route.path.includes('/dynamic/') ? route.query?.mode : undefined);
  if (raw != null && raw !== '') return normalizePageMode(raw);
  return currentId.value ? 'view' : 'add';
});

const formRef = ref();
const submitLoading = ref(false);
const modelId = ref('349147784772980736');
const tableName = ref('lc_tzgg');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限接口返回后再显示保存和编辑按钮
const modelPerm = reactive({
  loaded: false,
  canView: 0,
  canAdd: 0,
  canEdit: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      modelPerm.canView = Number(res.data.canView) === 1 ? 1 : 0;
      modelPerm.canAdd = Number(res.data.canAdd) === 1 ? 1 : 0;
      modelPerm.canEdit = Number(res.data.canEdit) === 1 ? 1 : 0;
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};



const category_idOptions = ref([]);
const urgencyOptions = ref([]);
const publish_scopeOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  category_id: undefined,
  attachment: undefined,
  notice_code: undefined,
  urgency: undefined,
  publish_scope: undefined,
  source_dept: undefined,
  publisher: undefined,
  is_top: undefined,
  is_popup: undefined,
  valid_period: undefined,
  cover_image: undefined,
  notice_content: undefined,
});

const rules = reactive({

});

const isReadOnly = computed(() => ['view', 'detail', 'audit'].includes(currentMode.value));
const isHideButtons = computed(() => ['view', 'detail', 'audit'].includes(currentMode.value));
const canSubmit = computed(() => {
  if (!modelPerm.loaded || isHideButtons.value) return false;
  if (currentMode.value === 'edit') return modelPerm.canEdit === 1;
  return modelPerm.canAdd === 1;
});

const viewActiveTab = ref('base');
const isViewMode = computed(() => ['view', 'detail', 'audit'].includes(currentMode.value));
const isWorkflowEnabled = ref(true);
const instanceId = ref(null);
const resolvedTaskId = ref(null);
const submitReviewLoading = ref(false);
const auditForm = reactive({ message: '' });
const auditFormRef = ref(null);
const showViewTabs = computed(() => {
  if (!isViewMode.value || !currentId.value) return false;
  if (isWorkflowEnabled.value || instanceId.value) return true;
  return false;
});

const canShowEditInView = computed(() => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) return false;
  const status = form.audit_status;
  return !['1', '2', 1, 2].includes(status);
});
const canShowSubmitReview = computed(() => {
  if (!isViewMode.value || !isWorkflowEnabled.value) return false;
  const status = form.audit_status;
  return status == '0' || status === 0 || status == null || status === '';
});

const canShowAuditActions = computed(() => {
  if (!isWorkflowEnabled.value || !resolvedTaskId.value) return false;
  return isViewMode.value || currentMode.value === 'audit';
});

const loadInstanceId = async () => {
  if (!currentId.value || !isWorkflowEnabled.value || currentMode.value === 'add') {
    instanceId.value = null;
    return;
  }
  if (currentMode.value === 'audit' && route.query?.instanceId) {
    instanceId.value = route.query.instanceId;
    return;
  }
  try {
    const res = await request({
      url: '/api/lc/flow/instanceId',
      method: 'get',
      params: { tableName: tableName.value, recordId: currentId.value }
    });
    instanceId.value = (res.code === 200 && res.data) ? res.data : null;
  } catch (e) {
    console.error('获取工作流实例 ID 失败:', e);
    instanceId.value = null;
  }
};

const loadTodoTask = async () => {
  resolvedTaskId.value = null;
  if (!currentId.value || !modelId.value || !isWorkflowEnabled.value) return;
  if (['add', 'copy'].includes(currentMode.value)) return;
  try {
    const todoRes = await request({
      url: '/flow/execute/toDoPage',
      method: 'get',
      params: { pageNum: 1, pageSize: 999 }
    });
    const businessId = `${modelId.value}:${currentId.value}`;
    const hit = (todoRes.rows || []).find(task => String(task.businessId) === businessId);
    if (hit) resolvedTaskId.value = hit.id;
  } catch (e) {
    console.error('匹配待办任务失败:', e);
  }
};

const refreshFlowState = async () => {
  await loadInstanceId();
  await loadTodoTask();
};

const handleSubmitReview = async () => {
  if (!modelId.value || !currentId.value) {
    ElMessage.error('无法获取模型或记录信息，无法提审');
    return;
  }
  try {
    await ElMessageBox.confirm('确认提交审核吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    submitReviewLoading.value = true;
    const res = await request({
      url: '/api/lc/flow/submit',
      method: 'post',
      data: { modelId: modelId.value, recordId: currentId.value }
    });
    if (res.code === 200) {
      ElMessage.success('提交审核成功');
      await loadDetail();
      await refreshFlowState();
    } else {
      ElMessage.error(res.msg || '提交审核失败');
    }
  } catch (e) {
    if (e !== 'cancel') console.error('提交审核失败:', e);
  } finally {
    submitReviewLoading.value = false;
  }
};

const handleAuditApprove = async () => {
  if (!auditFormRef.value || !resolvedTaskId.value) return;
  await auditFormRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      const res = await request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: {
          taskId: resolvedTaskId.value,
          modelId: modelId.value,
          recordId: currentId.value,
          message: auditForm.message,
          data: {}
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批通过成功');
        await loadDetail();
        await refreshFlowState();
      }
    } catch (e) {
      console.error('审批通过失败:', e);
    }
  });
};

const handleAuditReject = async () => {
  if (!auditFormRef.value || !resolvedTaskId.value) return;
  await auditFormRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      const res = await request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: {
          taskId: resolvedTaskId.value,
          modelId: modelId.value,
          recordId: currentId.value,
          message: auditForm.message
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批驳回成功');
        await loadDetail();
        await refreshFlowState();
      }
    } catch (e) {
      console.error('审批驳回失败:', e);
    }
  });
};

const loadOptions = async () => {
  metadataStore.getCategoryTree('lc_tzgg_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('cascader')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_tzgg_urgency', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      urgencyOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      urgencyOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_tzgg_publish_scope', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      publish_scopeOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      publish_scopeOptions.value = data || [];
    }
  });
};

const loadDetail = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/${currentId.value}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;
      if (row.attachment && typeof row.attachment === 'string') {
        try { row.attachment = safeJsonParse(row.attachment); } catch (e) { row.attachment = []; }
      } else if (!row.attachment) {
        row.attachment = [];
      }
      if (row.cover_image && typeof row.cover_image === 'string') {
        try { row.cover_image = safeJsonParse(row.cover_image); } catch (e) { row.cover_image = []; }
      } else if (!row.cover_image) {
        row.cover_image = [];
      }
      Object.assign(form, row);
    }
  } catch (error) {
    // console.error('加载详情失败', error);
  }
};

onMounted(async () => {
  await loadModelPermission();
  loadOptions();
  if (currentId.value && !['add', 'relate'].includes(currentMode.value)) {
    await loadDetail();
    await refreshFlowState();
  }
});

watch(() => [currentId.value, currentMode.value], async ([newId, newMode]) => {
  if (newId && !['add', 'relate'].includes(newMode)) {
    await loadDetail();
    await refreshFlowState();
  }
}, { immediate: false });

const onSubmit = async () => {
  if (!formRef.value) return;
  const requiredPerm = currentMode.value === 'edit' ? modelPerm.canEdit : modelPerm.canAdd;
  if (!modelPerm.loaded || requiredPerm !== 1) {
    ElMessage.warning(currentMode.value === 'edit' ? '没有修改权限' : '没有新增权限');
    return;
  }
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        const postData = reactive({ ...form });
        if (Array.isArray(postData.attachment)) {
          postData.attachment = JSON.stringify(postData.attachment);
        }
        if (Array.isArray(postData.cover_image)) {
          postData.cover_image = JSON.stringify(postData.cover_image);
        }
        const isEdit = currentMode.value === 'edit';
        if (currentMode.value === 'copy') {
          delete postData.id;
        }
        const url = isEdit ? `/lowCode/data/${tableName.value}/${currentId.value}` : `/lowCode/data/${tableName.value}`;
        const method = isEdit ? 'put' : 'post';
        const res = await request({
          url,
          method,
          data: postData
        });

        if (res.code === 200) {
          const successText = isEdit ? '修改' : (currentMode.value === 'copy' ? '复制' : '提交');
          ElMessage.success(`${successText}成功`);
          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);
          emit('success', entryId);
          // 如果是作为组件子项（有 props.mode）或者是关联新增/复制，则在此终止，防止对主路由产生副作用
          if (props.mode || ['relate', 'copy'].includes(currentMode.value)) return;

          emit('switch-mode', 'view', entryId);

          if (router && route && route.path && route.path.includes('/dynamic/')) {
            router.push({ path: route.path, query: { ...route.query, mode: 'view', id: entryId } });
          }
        } else {
          ElMessage.error(res.msg || '提交失败');
        }
      } catch (error) {
        // console.error('提交失败', error);
      } finally {
        submitLoading.value = false;
      }
    }
  });
};

const onReset = () => {
  formRef.value.resetFields();
};

const handleEdit = () => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  emit('switch-mode', 'edit');
  // 只有非组件形式（无 props.mode）且路由匹配时，才允许修改全局 url
  if (!props.mode && router && route && route.path && route.path.includes('/dynamic/')) {
    router.push({ path: route.path, query: { ...route.query, mode: 'edit', id: currentId.value } });
  }
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
        .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = safeJsonParse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};

const getUploadAction = (tName) => {
  return `/lowCode/file/upload/${tName}`;
};
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: flex-end;
  align-items: center;
}

.lc-form-wrapper {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}
.lc-form-view-tabs {
  width: 100%;
}
.lc-form-view-tabs :deep(.el-tabs__content) {
  overflow: visible;
}
.lc-form-view-tabs :deep(.el-tab-pane) {
  outline: none;
}
.lc-form-flow-pane {
  min-height: 480px;
  height: calc(100vh - 320px);
  max-height: 720px;
}
.audit-panel-area {
  margin-top: 30px;
  background: var(--el-fill-color-light);
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed var(--el-border-color);
}
.audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 15px;
}
.lc-form-wrapper .form-footer-actions {
  margin-top: 30px;
  gap: 15px;
  border-top: 1px solid var(--el-border-color-light);
  padding-top: 20px;
}
.text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}


/* 表格边框表单：灰底标签格 + 白底控件格（对齐 LcForm） */
.lc-table-form {
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-right: none;
  background: #fff;
}
.lc-table-form :deep(.el-row) {
  margin: 0 !important;
}
.lc-table-form :deep(.el-row > .el-col) {
  padding: 0 !important;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}
.lc-table-form :deep(.el-form-item) {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
}
.lc-table-form :deep(.el-form-item__label) {
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  color: #606266;
  font-weight: 400;
  padding: 12px 12px;
  line-height: 1.5;
  height: auto !important;
  min-height: 48px;
  white-space: normal;
  text-align: right;
  justify-content: flex-end;
  align-items: center;
  box-sizing: border-box;
}
.lc-table-form :deep(.el-form-item__content) {
  background: #fff;
  padding: 8px 12px;
  line-height: normal;
  align-items: center;
  min-height: 48px;
  box-sizing: border-box;
}
.lc-table-form :deep(.el-input),
.lc-table-form :deep(.el-select),
.lc-table-form :deep(.el-cascader),
.lc-table-form :deep(.el-date-editor),
.lc-table-form :deep(.el-textarea) {
  width: 100%;
}

.el-form-item.is-vertical {
  display: flex;
  flex-direction: column;
  align-items: stretch;
}
.el-form-item.is-vertical .el-form-item__label {
  text-align: left;
  justify-content: flex-start;
  border-right: none;
  border-bottom: 1px solid #e4e7ed;
  width: 100% !important;
  max-width: 100% !important;
}
.el-form-item.is-vertical .el-form-item__content {
  width: 100%;
  max-width: 100%;
  margin-left: 0 !important;
}
.el-form-item.is-vertical :deep(.editor),
.el-form-item.is-vertical :deep(.ql-toolbar),
.el-form-item.is-vertical :deep(.ql-container),
.el-form-item.is-vertical :deep(.w-e-text-container),
.el-form-item.is-vertical :deep(.w-e-toolbar) {
  width: 100% !important;
  max-width: 100%;
  box-sizing: border-box;
}
.editor-content-view {
  padding: 10px 15px;
  min-height: 100px;
  width: 100%;
  box-sizing: border-box;
}
.form-footer-actions {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 字段分组标题（说明字段） */
.lc-table-form :deep(.form-group-col) {
  padding: 0 !important;
}
.form-group-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px 12px 16px;
  background: linear-gradient(90deg, #eef3fb 0%, #f5f8fc 100%);
  position: relative;
  min-height: 48px;
  box-sizing: border-box;
}
.form-group-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: #409eff;
}
.form-group-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #409eff;
  flex-shrink: 0;
  margin-left: 4px;
}
.form-group-icon i {
  color: #fff;
  font-size: 14px;
}
.form-group-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  line-height: 1.5;
}
.lc-table-form > .form-group-header {
  border-bottom: 1px solid #e4e7ed;
}

/* 左右分组布局 */
.lc-form-layout {
  display: flex;
  min-height: 300px;
}
.lc-form-sidebar {
  width: 280px;
  min-width: 280px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}
.stage-nav {
  padding: 16px;
}
.stage-card {
  background: #f0f2f5;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 8px;
  cursor: pointer;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: all 0.3s;
}
.stage-card:hover {
  background: #e6f0ff;
}
.stage-card.active {
  background: linear-gradient(135deg, #d9534f, #c9302c);
  color: #fff;
}
.stage-card .card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.stage-name {
  font-size: 14px;
  font-weight: 500;
}
.stage-card .badge {
  background: #e6a23c;
  color: #fff;
  border-radius: 10px;
  padding: 2px 8px;
  font-size: 12px;
}
.lc-form-content {
  flex: 1;
  padding: 16px 20px;
}

/* 左侧导航树面板 */
.left-nav-panel {
  padding: 16px;
}
.nav-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.nav-title i {
  font-size: 16px;
  color: #409eff;
}

/* 阶段节点 */
.phase-node {
  margin-bottom: 8px;
}
.phase-node.active .phase-header {
  background: linear-gradient(135deg, #d9534f, #c9302c);
  color: #fff;
}
.phase-node.active .phase-name {
  color: #fff;
}
.phase-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: #f0f2f5;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}
.phase-header:hover {
  background: #e6f0ff;
}
.phase-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}
.phase-icon {
  font-size: 16px;
}
.phase-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
.phase-tag {
  margin-left: 4px;
}
.expand-icon {
  font-size: 12px;
  color: #909399;
  transition: transform 0.3s;
}
.expand-icon.expanded {
  transform: rotate(90deg);
}

/* 步骤列表 */
.step-list {
  padding: 8px 0 8px 24px;
}
.step-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  margin-bottom: 4px;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}
.step-node:hover {
  background: #f5f7fa;
}
.step-node.active {
  background: #ecf5ff;
  border-left: 3px solid #409eff;
}
.step-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}
.step-icon {
  font-size: 14px;
  color: #606266;
}
.step-name {
  font-size: 13px;
  color: #606266;
}
</style>