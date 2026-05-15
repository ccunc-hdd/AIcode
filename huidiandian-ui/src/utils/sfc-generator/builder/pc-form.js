import { isSelectType, isFullRow, UPLOAD_COMPONENTS } from '../config';
import { mapToElementTag } from '../mapping/pc-element';

function genTemplate(table, columns) {
  const formItems = columns
    .filter(col => col.columnCategory === "business")
    .map(col => {
      const span = isFullRow(col.componentType) ? 24 : 12;
      return `          <el-col :span="${span}">
            <el-form-item label="${col.columnComment}" prop="${col.columnName}">
              ${mapToElementTag(col, table.tableName, table.id)}
            </el-form-item>
          </el-col>`;
    }).join('\n');

  return `<template>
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
${formItems}
        </el-row>
        <el-form-item v-if="!isHideButtons">
          <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
          <el-button @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>`;
}

function genScript(table, columns) {
  const businessCols = columns.filter(col => col.columnCategory === "business");
  
  const optionsInit = businessCols
    .filter(col => isSelectType(col.componentType))
    .map(col => `const ${col.columnName}Options = ref([]);`)
    .join('\n');

  const formFields = businessCols
    .map(col => `  ${col.columnName}: undefined,`)
    .join('\n');

  const rulesFields = businessCols
    .filter(col => col.isRequired === 1)
    .map(col => `  ${col.columnName}: [{ required: true, message: '请输入${col.columnComment}', trigger: 'blur' }],`)
    .join('\n');

  const loadOptionsLogic = businessCols
    .filter(col => isSelectType(col.componentType))
    .map(col => {
      if (col.componentType === 'relate-dept') {
        return `  request({ url: '/system/user/deptTree', method: 'get' }).then(res => {
    ${col.columnName}Options.value = res.data;
  });`;
      }
      return `  metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${col.componentType}')) {
      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${col.columnName}Options.value = data || [];
    }
  });`;
    })
    .join('\n');

  const uploadDetailLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `      if (row.${col.columnName} && typeof row.${col.columnName} === 'string') {
        try { row.${col.columnName} = JSON.parse(row.${col.columnName}); } catch (e) { row.${col.columnName} = []; }
      } else if (!row.${col.columnName}) {
        row.${col.columnName} = [];
      }`)
    .join('\n');

  const uploadSubmitLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `        if (Array.isArray(postData.${col.columnName})) {
          postData.${col.columnName} = JSON.stringify(postData.${col.columnName});
        }`)
    .join('\n');

  return `<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined } // add, edit, view, audit
});

const route = useRoute();
const router = useRouter();
const rawRoute = route; // Cache for closure if needed
const emit = defineEmits(['success', 'cancel', 'switch-mode']);

const currentMode = computed(() => props.mode || (route && route.path && route.path.includes('/dynamic/') ? route.query?.mode : undefined) || 'add');
const currentId = computed(() => {
  // 如果通过 Props 传入了模式，说明它是作为子表单操作，ID 必须来自 Props 或后续提交产生，绝不能读取全局路由
  if (props.mode) return props.id;
  return props.id || (route && route.path && route.path.includes('/dynamic/') ? route.query?.id : undefined);
});

const formRef = ref();
const submitLoading = ref(false);
const modelId = ref(${table.id});
const tableName = ref('${table.tableName}');
const appId = ref(sessionStorage.getItem('App-Id'));

${optionsInit}

const form = reactive({
${formFields}
});

const rules = reactive({
${rulesFields}
});

const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));
const isHideButtons = computed(() => ['view', 'audit'].includes(currentMode.value));
const modeText = computed(() => {
  const map = { add: '新增', edit: '修改', view: '查看', audit: '审核', relate: '快速新增' };
  return map[currentMode.value] || '未知';
});

const loadOptions = async () => {
${loadOptionsLogic}
};

const loadDetail = async () => {
  try {
    const res = await request({
      url: \`/lowCode/data/\${tableName.value}/\${currentId.value}\`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;
${uploadDetailLogic}
      Object.assign(form, row);
    }
  } catch (error) {
    // console.error('加载详情失败', error);
  }
};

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

const onSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        const postData = reactive({ ...form });
${uploadSubmitLogic}
        const isEdit = currentMode.value === 'edit';
        const url = isEdit ? \`/lowCode/data/\${tableName.value}/\${currentId.value}\` : \`/lowCode/data/\${tableName.value}\`;
        const method = isEdit ? 'put' : 'post';
        const res = await request({
          url,
          method,
          data: postData
        });

        if (res.code === 200) {
          ElMessage.success(\`\${isEdit ? '修改' : '提交'}成功\`);
          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);
          emit('success', entryId);
          // 如果是作为组件子项（有 props.mode）或者是关联新增，则在此终止，防止对主路由产生副作用
          if (props.mode || currentMode.value === 'relate') return;
          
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
  emit('switch-mode', 'edit');
  // 只有非组件形式（无 props.mode）且路由匹配时，才允许修改全局 url
  if (!props.mode && router && route && route.path && route.path.includes('/dynamic/')) {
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
  return \`/lowCode/file/upload/\${tName}\`;
};
</script>`;
}

function genStyle() {
  return `<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.editor-content-view {
  padding: 10px 15px;
  min-height: 100px;
}
</style>`;
}

export function buildSfcTemplate(table, columns) {
  return [
    genTemplate(table, columns),
    genScript(table, columns),
    genStyle()
  ].join('\n\n');
}
