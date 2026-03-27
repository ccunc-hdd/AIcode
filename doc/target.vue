<template>
  <div>
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span>{{ modeText }}</span>
          <div class="header-ops" v-if="currentMode === 'view' && !['1', '2', 1, 2].includes(form?.audit_status)">
            <el-button type="primary" @click="handleEdit">编辑</el-button>
          </div>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" :disabled="isReadOnly">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="标题" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="类别" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'name', value: 'id', children: 'children' }" placeholder="请选择类别" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件" prop="attachment">
              <file-upload v-model="form.attachment" :action="`/lowCode/file/upload/${tableName}`" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="!isHideButtons">
          <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
          <el-button @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined } // add, edit, view, audit
});

const route = useRoute();
const router = useRouter();
const rawRoute = route; // Cache for closure if needed
const emit = defineEmits(['success', 'cancel', 'switch-mode']);

const currentMode = computed(() => props.mode || (route && route.path && route.path.startsWith('/dynamic/') ? route.query?.mode : undefined) || 'add');
const currentId = computed(() => {
  if (props.mode) return props.id;
  return props.id || (route && route.path && route.path.startsWith('/dynamic/') ? route.query?.id : undefined);
});

const formRef = ref();
const submitLoading = ref(false);
const modelId = ref(180);
const tableName = ref('lc_xsbb');

const category_idOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  category_id: undefined,
  attachment: undefined,
});

const rules = reactive({
});

const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));
const isHideButtons = computed(() => ['view', 'audit'].includes(currentMode.value));
const modeText = computed(() => {
  const map = { add: '新增', edit: '修改', view: '查看', audit: '审核', relate: '快速新增' };
  return map[currentMode.value] || '未知';
});

onMounted(() => {
  loadOptions();
  if (currentId.value && !['add', 'relate'].includes(currentMode.value)) {
    loadDetail();
  }
});

watch(() => [currentId.value, currentMode.value], ([newId, newMode]) => {
  if (newId && !['add', 'relate'].includes(newMode)) {
    loadDetail();
  }
}, { immediate: false });

const loadOptions = async () => {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_category_id` }
  }).then(res => {
    if (res.code === 200) {
      category_idOptions.value = res.data || [];
    }
  });

};

const loadDetail = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/${currentId.value}`,
      method: 'get'
    });
    if ((res.code === 200) && res.data) {
      Object.assign(form, res.data);
    }
  } catch (error) {
    console.error('加载详情失败', error);
  }
};

const onSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        const isEdit = currentMode.value === 'edit';
        const url = isEdit ? `/lowCode/data/${tableName.value}/${currentId.value}` : `/lowCode/data/${tableName.value}`;
        const method = isEdit ? 'put' : 'post';

        const res = await request({
          url,
          method,
          data: form
        });

        if (res.code === 200) {
          ElMessage.success(`${isEdit ? '修改' : '提交'}成功`);
          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);
          emit('success', entryId);
          if (props.mode || currentMode.value === 'relate') return;
          
          emit('switch-mode', 'view', entryId);
          
          if (router && route && route.path && route.path.startsWith('/dynamic/')) {
            router.push({ path: route.path, query: { ...route.query, mode: 'view', id: entryId } });
          }
        } else {
          ElMessage.error(res.msg || '提交失败');
        }
      } catch (error) {
        console.error('提交失败', error);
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
  emit('switch-mode', 'edit');
  if (!props.mode && router && route && route.path && route.path.startsWith('/dynamic/')) {
    router.push({ path: route.path, query: { ...route.query, mode: 'edit', id: currentId.value } });
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id) === String(val)) return node.name;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.editor-content-view {
  padding: 10px 15px;
  min-height: 100px;
}
</style>