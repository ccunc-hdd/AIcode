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
            <el-form-item label="子表单" prop="zbd">
              <RelatedField v-model="form.zbd" table-name="lc_cs" column-name="zbd" dialog-type="insert" show-type="table" placeholder="请选择子表单" :disabled="isReadOnly" />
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
          <el-col :span="12">
            <el-form-item label="单行文本" prop="test_input">
              <span v-if="isReadOnly">{{ form.test_input }}</span>
              <el-input v-else v-model="form.test_input" placeholder="请输入单行文本" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="多行文本" prop="test_textarea">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.test_textarea }}</div>
              <el-input v-else type="textarea" v-model="form.test_textarea" :rows="3" placeholder="请输入多行文本" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="数字框" prop="test_number">
              <span v-if="isReadOnly">{{ form.test_number }}</span>
              <el-input-number v-else v-model="form.test_number" placeholder="请输入数字框" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="密码框" prop="test_password">
              <span v-if="isReadOnly">{{ form.test_password }}</span>
              <el-input v-else v-model="form.test_password" placeholder="请输入密码框" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="下拉选择" prop="test_select">
              <span v-if="isReadOnly">{{ getLabel(test_selectOptions, form.test_select) }}</span>
              <el-select v-else v-model="form.test_select" placeholder="请选择下拉选择" style="width: 100%">
                <el-option v-for="item in test_selectOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单选框" prop="test_radio">
              <span v-if="isReadOnly">{{ getLabel(test_radioOptions, form.test_radio) }}</span>
              <el-radio-group v-else v-model="form.test_radio">
                <el-radio v-for="item in test_radioOptions" :key="item.id" :label="item.id">{{ item.name }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单个勾选" prop="test_checkbox_single">
              <el-checkbox v-model="form.test_checkbox_single" label="单个勾选" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="复选框组" prop="test_checkbox_group">
              <span v-if="isReadOnly">{{ getLabel(test_checkbox_groupOptions, form.test_checkbox_group) }}</span>
              <el-checkbox-group v-else v-model="form.test_checkbox_group">
                <el-checkbox v-for="item in test_checkbox_groupOptions" :key="item.id" :label="item.id">{{ item.name }}</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开关" prop="test_switch">
              <el-switch v-model="form.test_switch" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="级联选择" prop="test_cascader">
              <span v-if="isReadOnly">{{ getLabel(test_cascaderOptions, form.test_cascader) }}</span>
              <el-cascader v-else v-model="form.test_cascader" :options="test_cascaderOptions" :props="{ label: 'name', value: 'id', children: 'children' }" placeholder="请选择级联选择" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="树选择" prop="test_tree_select">
              <span v-if="isReadOnly">{{ getLabel(test_tree_selectOptions, form.test_tree_select) }}</span>
              <el-tree-select v-else v-model="form.test_tree_select" :data="test_tree_selectOptions" :props="{ label: 'name', value: 'id', children: 'children' }" placeholder="请选择树选择" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="穿梭框" prop="test_transfer">
              <div v-if="isReadOnly">{{ getLabel(test_transferOptions, form.test_transfer) }}</div>
              <el-transfer v-else v-model="form.test_transfer" :data="test_transferOptions" :props="{ label: 'name', key: 'id' }" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="日期选择" prop="test_date">
              <span v-if="isReadOnly">{{ form.test_date }}</span>
              <el-date-picker v-else v-model="form.test_date" type="date" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时间选择" prop="test_time_picker">
              <span v-if="isReadOnly">{{ form.test_time_picker }}</span>
              <el-time-picker v-else v-model="form.test_time_picker" placeholder="选择时间" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时间点选择" prop="test_time_select">
              <span v-if="isReadOnly">{{ form.test_time_select }}</span>
              <el-time-select v-else v-model="form.test_time_select" placeholder="选择时间" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="评分" prop="test_rate">
              <el-rate v-model="form.test_rate" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="滑块" prop="test_slider">
              <el-slider v-model="form.test_slider" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="颜色选择" prop="test_color">
              <el-color-picker v-model="form.test_color" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="富文本编辑器" prop="test_editor">
              <div v-if="isReadOnly" v-html="form.test_editor" class="editor-content-view"></div>
              <Editor v-else v-model="form.test_editor" :min-height="500" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="代码编辑器" prop="test_code">
              <MonacoEditor v-model="form.test_code" language="javascript" height="500px" :read-only="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="图片上传" prop="test_image">
              <image-upload v-model="form.test_image" :action="`/lowCode/file/upload/${tableName}`" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="文件上传" prop="test_file">
              <file-upload v-model="form.test_file" :action="`/lowCode/file/upload/${tableName}`" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="城市选择" prop="test_city">
              <city-select v-model="form.test_city" placeholder="请选择城市选择" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="坐标拾取" prop="test_map">
              <map-select v-model="form.test_map" placeholder="请选择坐标拾取" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="相关字段(选人)" prop="test_relate">
              <RelatedField v-model="form.test_relate" table-name="lc_cs" column-name="test_relate" dialog-type="select" show-type="title" placeholder="请选择相关字段(选人)" :disabled="isReadOnly" />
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
const modelId = ref(11);
const tableName = ref('lc_cs');

const category_idOptions = ref([]);
const test_selectOptions = ref([]);
const test_radioOptions = ref([]);
const test_checkbox_singleOptions = ref([]);
const test_checkbox_groupOptions = ref([]);
const test_cascaderOptions = ref([]);
const test_tree_selectOptions = ref([]);
const test_transferOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  zbd: undefined,
  category_id: undefined,
  attachment: undefined,
  test_input: undefined,
  test_textarea: undefined,
  test_number: undefined,
  test_password: undefined,
  test_select: undefined,
  test_radio: undefined,
  test_checkbox_single: undefined,
  test_checkbox_group: undefined,
  test_switch: undefined,
  test_cascader: undefined,
  test_tree_select: undefined,
  test_transfer: undefined,
  test_date: undefined,
  test_time_picker: undefined,
  test_time_select: undefined,
  test_rate: undefined,
  test_slider: undefined,
  test_color: undefined,
  test_editor: undefined,
  test_code: undefined,
  test_image: undefined,
  test_file: undefined,
  test_city: undefined,
  test_map: undefined,
  test_relate: undefined,
});

const rules = reactive({
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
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

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_select` }
  }).then(res => {
    if (res.code === 200) {
      test_selectOptions.value = res.data || [];
    }
  });

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_radio` }
  }).then(res => {
    if (res.code === 200) {
      test_radioOptions.value = res.data || [];
    }
  });

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_checkbox_single` }
  }).then(res => {
    if (res.code === 200) {
      test_checkbox_singleOptions.value = res.data || [];
    }
  });

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_checkbox_group` }
  }).then(res => {
    if (res.code === 200) {
      test_checkbox_groupOptions.value = res.data || [];
    }
  });

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_cascader` }
  }).then(res => {
    if (res.code === 200) {
      test_cascaderOptions.value = res.data || [];
    }
  });

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_tree_select` }
  }).then(res => {
    if (res.code === 200) {
      test_tree_selectOptions.value = res.data || [];
    }
  });

  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName.value}_test_transfer` }
  }).then(res => {
    if (res.code === 200) {
      test_transferOptions.value = res.data || [];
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