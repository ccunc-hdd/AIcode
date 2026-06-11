<template>
<div class="standalone-form-page">
    <!-- 基本信息表单 -->
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="120px">
      <!-- LC_DYNAMIC_START: group_base_info -->
      <div class="form-group" data-lc-type="group" data-lc-group="base_info">
        <h4>基础信息</h4>
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_nrfb_type -->
            <el-form-item label="纳税人身份类型" prop="nrfb_type" data-lc-type="field" data-lc-table="lc_nrfb" data-lc-category="lc_nrfb_type">
              <span v-if="isReadOnly">{{ form.nrfb_type }}</span>
              <el-input v-else v-model="form.nrfb_type" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_old_nsr_sbph -->
            <el-form-item label="原纳税人识别号" prop="old_nsr_sbph" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.old_nsr_sbph }}</span>
              <el-input v-else v-model="form.old_nsr_sbph" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_new_nsr_sbph -->
            <el-form-item label="新纳税人识别号" prop="new_nsr_sbph" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.new_nsr_sbph }}</span>
              <el-input v-else v-model="form.new_nsr_sbph" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_nsr_mc -->
            <el-form-item label="纳税人名称" prop="nsr_mc" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.nsr_mc }}</span>
              <el-input v-else v-model="form.nsr_mc" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- LC_DYNAMIC_START: group_apply_info -->
      <div class="form-group" data-lc-type="group" data-lc-group="apply_info">
        <h4>申请信息</h4>
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_sqrq -->
            <el-form-item label="申请日期" prop="sqrq" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.sqrq }}</span>
              <el-input v-else v-model="form.sqrq" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_sqr -->
            <el-form-item label="申请人" prop="sqr" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.sqr }}</span>
              <el-input v-else v-model="form.sqr" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_status -->
            <el-form-item label="状态" prop="status" data-lc-type="field" data-lc-table="lc_nrfb" data-lc-category="lc_nrfb_status">
              <span v-if="isReadOnly">{{ form.status }}</span>
              <el-input v-else v-model="form.status" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: field_change_reason -->
            <el-form-item label="变更原因" prop="change_reason" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.change_reason }}</span>
              <el-input v-else v-model="form.change_reason" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <!-- LC_DYNAMIC_START: field_remark -->
            <el-form-item label="备注" prop="remark" data-lc-type="field" data-lc-table="lc_nrfb">
              <span v-if="isReadOnly">{{ form.remark }}</span>
              <el-input v-else v-model="form.remark" placeholder="请输入" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
      </div>
      <!-- LC_DYNAMIC_END -->

      <div class="form-actions">
        <el-button type="primary" @click="submitForm">提交</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router';
const route = useRoute();
const router = useRouter();
const props = defineProps({ id: [String, Number], mode: { type: String } });
const recordId = computed(() => props.id || route.query.id || route.params.id || '');
const emit = defineEmits(['success']);
const tableName = ref('lc_nrfb');
const resolveTreeNodeLabel = (node) => node?.name || node?.label || node?.deptName || node?.nodeName || '';
const flattenTreeToOptions = (nodes) => {
  const flat = [];
  const traverse = (list) => {
    (list || []).forEach(node => {
      flat.push({ id: node.id, name: resolveTreeNodeLabel(node) });
      if (node.children && node.children.length) traverse(node.children);
    });
  };
  traverse(nodes);
  return flat;
};

/* __LC_PLATFORM_CRUD_START__ */
const formRef = ref(null);
const form = reactive({
  id: '',
  title: '',
  fbt: '',
  category_id: '',
  nrfb_zuozhe: '',
  nrfb_lanmu: '',
  nrfb_fabu_riqi: '',
  summary: '',
  nrfb_guanjianci: '',
  nrfb_liulanliang: '',
  nrfb_shifou_zhiding: '',
  nrfb_shifou_tuijian: '',
  nrfb_shenhe_zhuangtai: '',
  nrfb_suoetu: '',
  attachment: '',
  nrfb_shipin: '',
  nrfb_yinpin: '',
  nrfb_neirong: '',
  related_nrmx: ''
});
const rules = reactive({
});
const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'update';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['copy', 'clone'].includes(m)) return 'copy';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  return recordId.value ? 'view' : 'add';
});
const isReadOnly = computed(() => formMode.value === 'view');
const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
  }
  const resolve = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
  return resolve(valArr);
};

const getUploadAction = (tName) => (window.__HC_BASE_API__ || '') + `/lowCode/file/upload/${tName}`;

const getDetail = async () => {
  if (!recordId.value) return;
  const res = await request.get(`/lowCode/data/lc_nrfb/${recordId.value}`);
  if (res.code === 200 && res.data) {
    if (res.data.nrfb_suoetu && typeof res.data.nrfb_suoetu === 'string') {
      try { form.nrfb_suoetu = JSON.parse(res.data.nrfb_suoetu); } catch (e) { form.nrfb_suoetu = []; }
    } else if (!res.data.nrfb_suoetu) { form.nrfb_suoetu = []; }
    if (res.data.attachment && typeof res.data.attachment === 'string') {
      try { form.attachment = JSON.parse(res.data.attachment); } catch (e) { form.attachment = []; }
    } else if (!res.data.attachment) { form.attachment = []; }
    Object.assign(form, res.data);
      // __LC_GETDETAIL_ENRICH_PATCHED__
      await (typeof enrichSystemDisplayFields === 'function' ? enrichSystemDisplayFields() : __lcEnrichSystemDisplayFields());
  }
};
const handleReset = () => {
  formRef.value?.resetFields?.();
  if (typeof getDetail === 'function') getDetail();
};
const submitForm = async () => {
  if (formMode.value === 'view') return;
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    const postData = { ...form };
    if (Array.isArray(postData.nrfb_suoetu)) postData.nrfb_suoetu = JSON.stringify(postData.nrfb_suoetu);
    if (Array.isArray(postData.attachment)) postData.attachment = JSON.stringify(postData.attachment);
    const isEdit = formMode.value === 'update' || formMode.value === 'edit';
    if (formMode.value === 'copy') delete postData.id;
    const res = await request({ url: `/lowCode/data/lc_nrfb`, method: isEdit ? 'put' : 'post', data: postData });
    if (res.code === 200) {
      ElMessage.success(isEdit ? '修改成功' : '保存成功');
    const newId = res.data?.id || res.data || res.id;
    if (newId) form.id = newId;
    getDetail();
    emit('success', newId);
    }
  });
};
const nrmxList = ref([]);
const nrmxTotal = ref(0);
const nrmxLoading = ref(false);
const selectedNrmxList = ref([]);
const nrmxQueryParams = reactive({ pageNum: 1, pageSize: 10, nrfb_id: '' });
const getNrmxList = async () => {
  nrmxLoading.value = true;
  try {
    const fk = form.id || (typeof recordId !== 'undefined' ? recordId?.value : null) || selectedRow?.value?.id;
    nrmxQueryParams.nrfb_id = fk || '';
    const res = await request.get(`/lowCode/data/lc_nrmx/list`, { params: nrmxQueryParams });
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.rows || []);
      nrmxList.value = rows;
      nrmxTotal.value = res.total || rows.length;
    }
  } finally {
    nrmxLoading.value = false;
  }
};
const handleNrmxSelectionChange = (rows) => { selectedNrmxList.value = rows; };
const handleAddNrmx = () => { /* 子表新增由平台列表工具栏触发 */ };
const handleEditNrmx = (row) => { /* 子表修改 */ };
const handleDeleteNrmx = async (row) => {
  if (!row?.id) return;
  const res = await request.delete(`/lowCode/data/lc_nrmx/${row.id}`);
  if (res.code === 200) { ElMessage.success('删除成功'); getNrmxList(); }
};
const handleBatchDeleteNrmx = async () => {
  for (const row of selectedNrmxList.value) {
    await request.delete(`/lowCode/data/lc_nrmx/${row.id}`);
  }
  selectedNrmxList.value = [];
  getNrmxList();
};
/* __LC_PLATFORM_CRUD_END__ */

import { watch,  ref, reactive, onMounted, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_END__ */
/* __LC_CUSTOM_END__ */

const formData = form;
const detailDialogVisible = ref(false);
const detailDialogTitle = ref('');
const handleDetailFormSuccess = () => {
  detailDialogVisible.value = false;
  if (typeof loadDetailList === 'function') loadDetailList();
  ElMessage.success('操作成功');
};
const handleDetailDialogClose = () => {
  detailFormId.value = '';
};

const handleFormSubmitSuccess = (savedId) => {
  const targetId = savedId || recordId.value;
  emit('success', targetId);
  if (!props.id) {
    router.replace({ path: route.path, query: { ...route.query, mode: 'view', id: targetId } });
  }
};


// __LC_SYSTEM_INFO_FILL__
let __lcDeptTreeCache = null;
function __lcResolveDeptTreeLabel(tree, id) {
  if (id === undefined || id === null || id === '' || !tree?.length) return '';
  const stack = [...tree];
  while (stack.length) {
    const node = stack.pop();
    if (String(node.id) === String(id)) return node.label || node.deptName || node.name || '';
    if (node.children?.length) stack.push(...node.children);
  }
  return '';
}
async function __lcLoadDeptTreeCache() {
  if (__lcDeptTreeCache) return __lcDeptTreeCache;
  try {
    const res = await request.get('/system/user/deptTree');
    if (res.code === 200) __lcDeptTreeCache = res.data || [];
  } catch (e) { /* ignore */ }
  return __lcDeptTreeCache || [];
}
function __lcFirstExistingKey(obj, keys) {
  for (const k of keys) {
    if (k && Object.prototype.hasOwnProperty.call(obj, k)) return k;
  }
  return '';
}
function __lcIsEmpty(v) { return v === undefined || v === null || v === ''; }
function __lcTryFillDisplayFromId(tree, idKey, idVal) {
  const m = String(idKey).match(/^(.*?)(?:_id|Id)$/);
  if (!m) return;
  const prefix = m[1];
  if (!prefix) return;
  const candidates = [
    prefix + '_name',
    prefix + 'Name',
    prefix + '_label',
    prefix + 'Label',
  ];
  const nameKey = __lcFirstExistingKey(form, candidates);
  if (!nameKey) return;
  if (!__lcIsEmpty(form[nameKey])) return;
  const label = __lcResolveDeptTreeLabel(tree, idVal);
  if (!__lcIsEmpty(label)) form[nameKey] = label;
}
async function __lcEnrichSystemDisplayFields() {
  const tree = await __lcLoadDeptTreeCache();
  Object.keys(form || {}).forEach((key) => {
    if (!key || !/(?:_id|Id)$/.test(key)) return;
    const idVal = form[key];
    if (__lcIsEmpty(idVal)) return;
    __lcTryFillDisplayFromId(tree, key, idVal);
  });
}
async function __lcFillSystemDisplayFieldsForAdd() {
  try {
    const res = await request.get('/getInfo');
    if (res.code !== 200 || !res.user) return;
    const user = res.user;
    const tree = await __lcLoadDeptTreeCache();
    const creatorKey = __lcFirstExistingKey(form, ['create_by', 'createBy', 'creator', 'creatorName']);
    if (creatorKey && __lcIsEmpty(form[creatorKey])) form[creatorKey] = user.userName || user.nickName || '';
    // 常见 id 字段回填（如果表单存在对应字段再赋值，避免写死强依赖）
    const deptIdKey = __lcFirstExistingKey(form, ['dept_id', 'deptId']);
    if (deptIdKey && user.deptId && __lcIsEmpty(form[deptIdKey])) form[deptIdKey] = user.deptId;
    const unitIdKey = __lcFirstExistingKey(form, ['unit_id', 'unitId', 'org_id', 'orgId']);
    if (unitIdKey && user.unitId && __lcIsEmpty(form[unitIdKey])) form[unitIdKey] = user.unitId;
    const userIdKey = __lcFirstExistingKey(form, ['user_id', 'userId', 'create_user_id', 'createUserId']);
    if (userIdKey && user.id && __lcIsEmpty(form[userIdKey])) form[userIdKey] = user.id;
    // 将新增模式补齐的 id 再统一回填显示字段
    Object.keys(form || {}).forEach((key) => {
      if (!key || !/(?:_id|Id)$/.test(key)) return;
      const idVal = form[key];
      if (__lcIsEmpty(idVal)) return;
      __lcTryFillDisplayFromId(tree, key, idVal);
    });
  } catch (e) { /* ignore */ }
}
watch(() => formMode.value, (mode) => {
  if (mode === 'add' || mode === 'copy') {
    if (typeof fillSystemDisplayFieldsForAdd === 'function') fillSystemDisplayFieldsForAdd();
    else __lcFillSystemDisplayFieldsForAdd();
  }
}, { immediate: true });
watch(() => [recordId.value, formMode.value], ([newId, newMode]) => {
  if (typeof isReadonly !== 'undefined') isReadonly.value = newMode === 'view';
  if (newId && !['add', 'relate'].includes(newMode)) {
    form.id = newId;
    if (typeof isNew !== 'undefined') isNew.value = false;
    if (typeof getDetail === 'function') getDetail();
    else if (typeof loadDetail === 'function') loadDetail();
  }
}, { immediate: true });
</script>

<style scoped>
.standalone-form-page {
  padding: 20px;
}
.form-group {
  margin-bottom: 30px;
}
.form-group h4 {
  margin-bottom: 15px;
  font-weight: bold;
  border-bottom: 1px solid #eee;
  padding-bottom: 5px;
}
.left-panel, .right-panel {
  display: flex;
  flex-direction: column;
}
.form-actions {
  margin-top: 30px;
  text-align: right;
}
.related-list-section {
  margin-top: 40px;
}
.list-toolbar {
  margin-bottom: 15px;
  display: flex;
  gap: 10px;
}
</style>

<style scoped>
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>