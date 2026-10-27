<template>
  <div class="lc-form-wrapper">

    <el-card shadow="hover">
      <template #header v-if="modelPerm.canEdit === 1 && currentMode === 'view' && !['1', '2', 1, 2].includes(form?.audit_status)">
        <div class="card-header">
          <div class="header-ops">
            <el-button type="primary" @click="handleEdit">编辑</el-button>
          </div>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
        <el-row :gutter="0">
          <el-col :span="12">
            <el-form-item label="培训班名称" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入培训班名称" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="培训简介" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入培训简介" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训分类" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择培训分类" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总学分" prop="pxb_zxf">
              <span v-if="isReadOnly">{{ form.pxb_zxf }}</span>
              <el-input-number v-else v-model="form.pxb_zxf" placeholder="请输入总学分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="已获学分" prop="pxb_yhxf">
              <span v-if="isReadOnly">{{ form.pxb_yhxf }}</span>
              <el-input-number v-else v-model="form.pxb_yhxf" placeholder="请输入已获学分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训进度" prop="pxb_pxjd">
              <span v-if="isReadOnly">{{ form.pxb_pxjd }}</span>
              <el-input-number v-else v-model="form.pxb_pxjd" placeholder="请输入培训进度" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="培训资料" prop="attachment">
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_pxb')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训班编号" prop="pxb_code">
              <span v-if="isReadOnly">{{ form.pxb_code }}</span>
              <el-input v-else v-model="form.pxb_code" placeholder="请输入培训班编号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训方式" prop="pxb_mode">
              <span v-if="isReadOnly">{{ getLabel(pxb_modeOptions, form.pxb_mode) }}</span>
              <el-select v-else v-model="form.pxb_mode" placeholder="请选择培训方式" style="width: 100%">
                <el-option v-for="item in pxb_modeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训开始日期" prop="pxb_start_date">
              <span v-if="isReadOnly">{{ form.pxb_start_date }}</span>
              <el-date-picker v-else v-model="form.pxb_start_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训结束日期" prop="pxb_end_date">
              <span v-if="isReadOnly">{{ form.pxb_end_date }}</span>
              <el-date-picker v-else v-model="form.pxb_end_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名开始日期" prop="pxb_sign_start_date">
              <span v-if="isReadOnly">{{ form.pxb_sign_start_date }}</span>
              <el-date-picker v-else v-model="form.pxb_sign_start_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名截止日期" prop="pxb_sign_end_date">
              <span v-if="isReadOnly">{{ form.pxb_sign_end_date }}</span>
              <el-date-picker v-else v-model="form.pxb_sign_end_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训学时" prop="pxb_duration">
              <span v-if="isReadOnly">{{ form.pxb_duration }}</span>
              <el-input-number v-else v-model="form.pxb_duration" placeholder="请输入培训学时" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="人数上限" prop="pxb_max_students">
              <span v-if="isReadOnly">{{ form.pxb_max_students }}</span>
              <el-input-number v-else v-model="form.pxb_max_students" placeholder="请输入人数上限" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训地点" prop="pxb_location">
              <span v-if="isReadOnly">{{ form.pxb_location }}</span>
              <el-input v-else v-model="form.pxb_location" placeholder="请输入培训地点" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训讲师" prop="pxb_teacher">
              <span v-if="isReadOnly">{{ form.pxb_teacher }}</span>
              <el-input v-else v-model="form.pxb_teacher" placeholder="请输入培训讲师" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="负责人" prop="pxb_owner_user">
              <RelatedField v-model="form.pxb_owner_user" table-name="lc_pxb" column-name="pxb_owner_user" dialog-type="select" show-type="title" placeholder="请选择负责人" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="所属部门" prop="pxb_dept">
              <span v-if="isReadOnly">{{ getLabel(pxb_deptOptions, form.pxb_dept) }}</span>
              <el-cascader v-else v-model="form.pxb_dept" :options="pxb_deptOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择所属部门" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图片" prop="pxb_cover">
              <image-upload v-model="form.pxb_cover" :action="getUploadAction('lc_pxb')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="培训标签" prop="pxb_tags">
              <el-checkbox v-model="form.pxb_tags" label="培训标签" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审核状态" prop="pxb_audit_state">
              <span v-if="isReadOnly">{{ getLabel(pxb_audit_stateOptions, form.pxb_audit_state) }}</span>
              <el-radio-group v-else v-model="form.pxb_audit_state">
                <el-radio v-for="item in pxb_audit_stateOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否启用" prop="pxb_enabled">
              <el-switch v-model="form.pxb_enabled" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否公开" prop="pxb_public">
              <el-switch v-model="form.pxb_public" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名方式" prop="pxb_sign_mode">
              <span v-if="isReadOnly">{{ getLabel(pxb_sign_modeOptions, form.pxb_sign_mode) }}</span>
              <el-select v-else v-model="form.pxb_sign_mode" placeholder="请选择报名方式" style="width: 100%">
                <el-option v-for="item in pxb_sign_modeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考核方式" prop="pxb_exam_mode">
              <span v-if="isReadOnly">{{ getLabel(pxb_exam_modeOptions, form.pxb_exam_mode) }}</span>
              <el-select v-else v-model="form.pxb_exam_mode" placeholder="请选择考核方式" style="width: 100%">
                <el-option v-for="item in pxb_exam_modeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发放证书" prop="pxb_certificate">
              <el-switch v-model="form.pxb_certificate" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="允许回看" prop="pxb_allow_replay">
              <el-switch v-model="form.pxb_allow_replay" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="pxb_sort">
              <span v-if="isReadOnly">{{ form.pxb_sort }}</span>
              <el-input-number v-else v-model="form.pxb_sort" placeholder="请输入排序号" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="培训内容" prop="pxb_content" class="is-vertical">
              <div v-if="isReadOnly" v-html="form.pxb_content" class="editor-content-view"></div>
              <Editor v-else v-model="form.pxb_content" :min-height="500" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="结业考试" prop="kcgl_ids">
              <RelatedField v-model="form.kcgl_ids" table-name="lc_pxb" column-name="kcgl_ids" dialog-type="select" show-type="title" placeholder="请选择结业考试" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="必修课" prop="required_course_ids">
              <RelatedField v-model="form.required_course_ids" table-name="lc_pxb" column-name="required_course_ids" dialog-type="select" show-type="title" placeholder="请选择必修课" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="选修课" prop="elective_course_ids">
              <RelatedField v-model="form.elective_course_ids" table-name="lc_pxb" column-name="elective_course_ids" dialog-type="select" show-type="title" placeholder="请选择选修课" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div class="form-footer-actions" v-if="canSubmit">
        <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
        <el-button @click="onReset">重置</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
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
const modelId = ref('347968786353229824');
const tableName = ref('lc_pxb');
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
const pxb_modeOptions = ref([]);
const pxb_tagsOptions = ref([]);
const pxb_audit_stateOptions = ref([]);
const pxb_sign_modeOptions = ref([]);
const pxb_exam_modeOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  category_id: undefined,
  pxb_zxf: undefined,
  pxb_yhxf: undefined,
  pxb_pxjd: undefined,
  attachment: undefined,
  pxb_code: undefined,
  pxb_mode: undefined,
  pxb_start_date: undefined,
  pxb_end_date: undefined,
  pxb_sign_start_date: undefined,
  pxb_sign_end_date: undefined,
  pxb_duration: undefined,
  pxb_max_students: undefined,
  pxb_location: undefined,
  pxb_teacher: undefined,
  pxb_owner_user: undefined,
  pxb_dept: undefined,
  pxb_cover: undefined,
  pxb_tags: undefined,
  pxb_audit_state: undefined,
  pxb_enabled: undefined,
  pxb_public: undefined,
  pxb_sign_mode: undefined,
  pxb_exam_mode: undefined,
  pxb_certificate: undefined,
  pxb_allow_replay: undefined,
  pxb_sort: undefined,
  pxb_content: undefined,
  kcgl_ids: undefined,
  required_course_ids: undefined,
  elective_course_ids: undefined,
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


const loadOptions = async () => {
  metadataStore.getCategoryTree('lc_pxb_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('cascader')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_pxb_pxb_mode', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      pxb_modeOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      pxb_modeOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_pxb_pxb_tags', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('checkbox')) {
      pxb_tagsOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      pxb_tagsOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_pxb_pxb_audit_state', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      pxb_audit_stateOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      pxb_audit_stateOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_pxb_pxb_sign_mode', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      pxb_sign_modeOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      pxb_sign_modeOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_pxb_pxb_exam_mode', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      pxb_exam_modeOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      pxb_exam_modeOptions.value = data || [];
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
      if (row.pxb_cover && typeof row.pxb_cover === 'string') {
        try { row.pxb_cover = safeJsonParse(row.pxb_cover); } catch (e) { row.pxb_cover = []; }
      } else if (!row.pxb_cover) {
        row.pxb_cover = [];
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
  }
});

watch(() => [currentId.value, currentMode.value], async ([newId, newMode]) => {
  if (newId && !['add', 'relate'].includes(newMode)) {
    await loadDetail();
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
        if (Array.isArray(postData.pxb_cover)) {
          postData.pxb_cover = JSON.stringify(postData.pxb_cover);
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