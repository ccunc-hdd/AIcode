export const UPLOAD_COMPONENTS = ["upload", "image-upload"];
export const REMOTE_DATA_COMPONENTS = [
  "select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group"
];
export const DATE_FORMAT_COMPONENTS = ["date-picker", "time-picker", "time-select"];
export const FULL_ROW_COMPONENTS = [
  "textarea", "upload", "image-upload", "editor", "code-editor", "transfer", "map"
];

const isSelectType = (componentType) => REMOTE_DATA_COMPONENTS.includes(componentType);
const isFullRow = (componentType) => FULL_ROW_COMPONENTS.includes(componentType);

const mapToElementTag = (col, tableName, modelId) => {
  const component = col.componentType;
  const prop = `v-model="form.${col.columnName}"`;
  const value = `form.${col.columnName}`;

  if (!component) {
    return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input v-else ${prop} />`;
  }

  switch (component) {
    case "input":
      return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input v-else ${prop} placeholder="请输入${col.columnComment}" />`;
    case "textarea":
      return `<div v-if="isReadOnly" style="white-space: pre-wrap">{{ ${value} }}</div>
              <el-input v-else type="textarea" ${prop} :rows="3" placeholder="请输入${col.columnComment}" />`;
    case "input-number":
      return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input-number v-else ${prop} placeholder="请输入${col.columnComment}" />`;
    case "select":
      return `<span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-select v-else ${prop} placeholder="请选择${col.columnComment}" style="width: 100%">
                <el-option v-for="item in ${col.columnName}Options" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>`;
    case "cascader":
      return `<span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-cascader v-else ${prop} :options="${col.columnName}Options" :props="{ label: 'name', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${col.columnComment}" style="width: 100%" />`;
    case "tree-select":
      return `<span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-tree-select v-else ${prop} :data="${col.columnName}Options" :props="{ label: 'name', value: 'id', children: 'children' }" placeholder="请选择${col.columnComment}" style="width: 100%" />`;
    case "radio":
      return `<span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-radio-group v-else ${prop}>
                <el-radio v-for="item in ${col.columnName}Options" :key="item.id" :label="item.id">{{ item.name }}</el-radio>
              </el-radio-group>`;
    case "checkbox":
      return `<el-checkbox ${prop} label="${col.columnComment}" :disabled="isReadOnly" />`;
    case "checkbox-group":
      return `<span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-checkbox-group v-else ${prop}>
                <el-checkbox v-for="item in ${col.columnName}Options" :key="item.id" :label="item.id">{{ item.name }}</el-checkbox>
              </el-checkbox-group>`;
    case "switch":
      return `<el-switch ${prop} :disabled="isReadOnly" />`;
    case "date-picker":
      return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-date-picker v-else ${prop} type="date" placeholder="选择日期" style="width: 100%" />`;
    case "time-picker":
      return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-time-picker v-else ${prop} placeholder="选择时间" style="width: 100%" />`;
    case "time-select":
      return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-time-select v-else ${prop} placeholder="选择时间" style="width: 100%" />`;
    case "rate":
      return `<el-rate ${prop} :disabled="isReadOnly" />`;
    case "slider":
      return `<el-slider ${prop} :disabled="isReadOnly" />`;
    case "color-picker":
      return `<el-color-picker ${prop} :disabled="isReadOnly" />`;
    case "transfer":
      return `<div v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</div>
              <el-transfer v-else ${prop} :data="${col.columnName}Options" :props="{ label: 'name', key: 'id' }" />`;
    case "editor":
      return `<div v-if="isReadOnly" v-html="${value}" class="editor-content-view"></div>
              <Editor v-else ${prop} :min-height="500" />`;
    case "code-editor":
      return `<MonacoEditor ${prop} language="javascript" height="500px" :read-only="isReadOnly" />`;
    case "input-relate":
      {
        const dialogType = col.relateType || 'select';
        const showType = dialogType === 'select' ? 'title' : 'table';
        return `<RelatedField ${prop} table-name="${tableName}" column-name="${col.columnName}" dialog-type="${dialogType}" show-type="${showType}" placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`;
      }
    case "image-upload":
      return `<image-upload ${prop} :action="getUploadAction('${tableName}')" :disabled="isReadOnly" />`;
    case "upload":
      return `<file-upload ${prop} :action="getUploadAction('${tableName}')" :disabled="isReadOnly" />`;
    case "city-select":
      return `<city-select ${prop} placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`;
    case "map":
      return `<map-select ${prop} placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`;
    default:
      return `<span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input v-else ${prop} placeholder="请输入${col.columnComment}" />`;
  }
};

const mapToVantTag = (col, tableName, modelId) => {
  const component = col.componentType;
  const prop = `v-model="form.${col.columnName}"`;
  const value = `form.${col.columnName}`;
  const label = col.columnComment;

  if (!component || component === "input") {
    return `<van-field ${prop} label="${label}" placeholder="请输入${label}" :readonly="isReadOnly" />`;
  }

  switch (component) {
    case "textarea":
      return `<van-field ${prop} label="${label}" type="textarea" rows="3" autosize show-word-limit maxlength="200" placeholder="请输入${label}" :readonly="isReadOnly" />`;
    case "switch":
      return `<van-field label="${label}" :readonly="isReadOnly">
                <template #input>
                  <van-switch ${prop} size="20" :disabled="isReadOnly" />
                </template>
              </van-field>`;
    case "select":
    case "radio":
    case "checkbox-group":
      return `<van-field
                readonly
                is-link
                label="${label}"
                :model-value="getLabel(${col.columnName}Options, ${value})"
                placeholder="请选择${label}"
                @click="!isReadOnly && (show${col.columnName}Picker = true)"
              />
              <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
                <van-picker
                  :columns="${col.columnName}Options"
                  :columns-field-names="{ text: 'name', value: 'id' }"
                  @confirm="(val) => { ${value} = val.selectedValues[0]; show${col.columnName}Picker = false; }"
                  @cancel="show${col.columnName}Picker = false"
                />
              </van-popup>`;
    case "date-picker":
      return `<van-field
                readonly
                is-link
                label="${label}"
                :model-value="${value}"
                placeholder="请选择${label}"
                @click="!isReadOnly && (show${col.columnName}Picker = true)"
              />
              <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
                <van-date-picker
                  type="date"
                  title="选择日期"
                  @confirm="(val) => { ${value} = val.selectedValues.join('-'); show${col.columnName}Picker = false; }"
                  @cancel="show${col.columnName}Picker = false"
                />
              </van-popup>`;
    case "image-upload":
      return `<van-field label="${label}">
                <template #input>
                  <van-uploader 
                    ${prop} 
                    accept="image/*"
                    upload-icon="photograph"
                    :disabled="isReadOnly"
                    :deletable="!isReadOnly"
                    ${col.isMultiple !== 0 ? 'multiple' : ''} 
                    :max-count="${col.fileLimit || 9}" 
                    :after-read="(file) => onAfterRead(file, '${col.columnName}', true)"
                    @click-preview="(file) => onClickPreview(file, '${col.columnName}')"
                    :preview-full-image="false"
                  />
                </template>
              </van-field>`;
    case "upload":
      return `<van-field label="${label}">
                <template #input>
                  <div style="width: 100%">
                    <van-uploader 
                      ${prop} 
                      accept=".doc,.docx,.pdf,.xls,.xlsx,.txt,.zip"
                      :disabled="isReadOnly"
                      :deletable="!isReadOnly"
                      ${col.isMultiple !== 0 ? 'multiple' : ''} 
                      :max-count="${col.fileLimit || 9}" 
                      :after-read="(file) => onAfterRead(file, '${col.columnName}', false)"
                      :preview-image="false"
                    >
                      <van-button v-if="!isReadOnly" icon="plus" type="primary" size="small" plain>上传文档</van-button>
                    </van-uploader>
                    <div v-if="${value} && ${value}.length > 0" class="mobile-file-list">
                      <div v-for="(f, idx) in ${value}" :key="idx" class="mobile-file-item">
                        <van-icon name="description" class="file-icon" />
                        <span class="file-name">{{ f.name || '附件' + (idx+1) }}</span>
                        <van-icon v-if="!isReadOnly" name="clear" class="file-delete" @click="${value}.splice(idx, 1)" />
                      </div>
                    </div>
                  </div>
                </template>
              </van-field>`;
    default:
      return `<van-field ${prop} label="${label}" placeholder="请输入${label}" :readonly="isReadOnly" />`;
  }
};

export function buildSfcTemplate(table, columns) {
  let sb = "";
  sb += `<template>\n`;
  sb += `  <div>\n`;
  sb += `    <el-card shadow="hover">\n`;
  sb += `      <template #header>\n`;
  sb += `        <div class="card-header">\n`;
  sb += `          <span>{{ modeText }}</span>\n`;
  sb += `          <div class="header-ops" v-if="currentMode === 'view' && !['1', '2', 1, 2].includes(form?.audit_status)">\n`;
  sb += `            <el-button type="primary" @click="handleEdit">编辑</el-button>\n`;
  sb += `          </div>\n`;
  sb += `        </div>\n`;
  sb += `      </template>\n`;
  sb += `      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" :disabled="isReadOnly">\n`;
  sb += `        <el-row :gutter="20">\n`;

  for (const col of columns) {
    if (col.columnCategory !== "business") continue;
    const span = isFullRow(col.componentType) ? 24 : 12;
    sb += `          <el-col :span="${span}">\n`;
    sb += `            <el-form-item label="${col.columnComment}" prop="${col.columnName}">\n`;
    sb += `              ${mapToElementTag(col, table.tableName, table.id)}\n`;
    sb += `            </el-form-item>\n`;
    sb += `          </el-col>\n`;
  }

  sb += `        </el-row>\n`;
  sb += `        <el-form-item v-if="!isHideButtons">\n`;
  sb += `          <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>\n`;
  sb += `          <el-button @click="onReset">重置</el-button>\n`;
  sb += `        </el-form-item>\n`;
  sb += `      </el-form>\n`;
  sb += `    </el-card>\n`;
  sb += `  </div>\n`;
  sb += `</template>\n\n`;

  sb += `<script setup>\n`;
  sb += `import { reactive, ref, onMounted, computed, watch } from 'vue';\n`;
  sb += `import { useRoute, useRouter } from 'vue-router';\n`;
  sb += `import { ElMessage } from 'element-plus';\n`;
  sb += `import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();\n\n`;

  sb += `const props = defineProps({\n`;
  sb += `  id: { type: [String, Number], default: undefined },\n`;
  sb += `  mode: { type: String, default: undefined } // add, edit, view, audit\n`;
  sb += `});\n\n`;

  sb += `const route = useRoute();\n`;
  sb += `const router = useRouter();\n`;
  sb += `const rawRoute = route; // Cache for closure if needed\n`;
  sb += `const emit = defineEmits(['success', 'cancel', 'switch-mode']);\n\n`;

  sb += `const currentMode = computed(() => props.mode || (route && route.path && route.path.includes('/dynamic/') ? route.query?.mode : undefined) || 'add');\n`;
  sb += `const currentId = computed(() => {\n`;
  sb += `  // 如果通过 Props 传入了模式，说明它是作为子表单操作，ID 必须来自 Props 或后续提交产生，绝不能读取全局路由\n`;
  sb += `  if (props.mode) return props.id;\n`;
  sb += `  return props.id || (route && route.path && route.path.includes('/dynamic/') ? route.query?.id : undefined);\n`;
  sb += `});\n\n`;

  sb += `const formRef = ref();\n`;
  sb += `const submitLoading = ref(false);\n`;
  sb += `const modelId = ref(${table.id});\n`;
  sb += `const tableName = ref('${table.tableName}');\n`;
  sb += `const appId = ref(sessionStorage.getItem('App-Id'));\n\n`;

  for (const col of columns) {
    if (col.columnCategory === "business" && isSelectType(col.componentType)) {
      sb += `const ${col.columnName}Options = ref([]);\n`;
    }
  }
  sb += `\n`;

  sb += `const form = reactive({\n`;
  for (const col of columns) {
    if (col.columnCategory === "business") {
      sb += `  ${col.columnName}: undefined,\n`;
    }
  }
  sb += `});\n\n`;

  sb += `const rules = reactive({\n`;
  for (const col of columns) {
    if (col.columnCategory === "business" && col.isRequired === 1) {
      sb += `  ${col.columnName}: [{ required: true, message: '请输入${col.columnComment}', trigger: 'blur' }],\n`;
    }
  }
  sb += `});\n\n`;

  sb += `const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));\n`;
  sb += `const isHideButtons = computed(() => ['view', 'audit'].includes(currentMode.value));\n`;
  sb += `const modeText = computed(() => {\n`;
  sb += `  const map = { add: '新增', edit: '修改', view: '查看', audit: '审核', relate: '快速新增' };\n`;
  sb += `  return map[currentMode.value] || '未知';\n`;
  sb += `});\n\n`;

  sb += `const loadOptions = async () => {\n`;
  for (const col of columns) {
    if (col.columnCategory === "business" && isSelectType(col.componentType)) {
      sb += `  metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId.value).then(data => {\n`;
      sb += `    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${col.componentType}')) {\n`;
      sb += `      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);\n`;
      sb += `    } else {\n`;
      sb += `      ${col.columnName}Options.value = data || [];\n`;
      sb += `    }\n`;
      sb += `  });\n`;
    }
  }
  sb += `};\n\n`;

  sb += `const loadDetail = async () => {\n`;
  sb += `  try {\n`;
  sb += `    const res = await request({\n`;
  sb += `      url: \`/lowCode/data/\${tableName.value}/\${currentId.value}\`,\n`;
  sb += `      method: 'get'\n`;
  sb += `    });\n`;
  sb += `    if (res.code === 200 && res.data) {\n`;
  sb += `      const row = res.data;\n`;
  for (const col of columns) {
    if (UPLOAD_COMPONENTS.includes(col.componentType)) {
      sb += `      if (row.${col.columnName} && typeof row.${col.columnName} === 'string') {\n`;
      sb += `        try { row.${col.columnName} = JSON.parse(row.${col.columnName}); } catch (e) { row.${col.columnName} = []; }\n`;
      sb += `      } else if (!row.${col.columnName}) {\n`;
      sb += `        row.${col.columnName} = [];\n`;
      sb += `      }\n`;
    }
  }
  sb += `      Object.assign(form, row);\n`;
  sb += `    }\n`;
  sb += `  } catch (error) {\n`;
  sb += `    // console.error('加载详情失败', error);\n`;
  sb += `  }\n`;
  sb += `};\n\n`;

  sb += `onMounted(() => {\n`;
  sb += `  loadOptions();\n`;
  sb += `  if (currentId.value && !['add', 'relate'].includes(currentMode.value)) {\n`;
  sb += `    loadDetail();\n`;
  sb += `  }\n`;
  sb += `});\n\n`;

  sb += `watch(() => [currentId.value, currentMode.value], ([newId, newMode]) => {\n`;
  sb += `  if (newId && !['add', 'relate'].includes(newMode)) {\n`;
  sb += `    loadDetail();\n`;
  sb += `  }\n`;
  sb += `}, { immediate: false });\n\n`;



  sb += `const onSubmit = async () => {\n`;
  sb += `  if (!formRef.value) return;\n`;
  sb += `  await formRef.value.validate(async (valid) => {\n`;
  sb += `    if (valid) {\n`;
  sb += `      submitLoading.value = true;\n`;
  sb += `      try {\n`;
  sb += `        const postData = reactive({ ...form });\n`;
  for (const col of columns) {
    if (UPLOAD_COMPONENTS.includes(col.componentType)) {
      sb += `        if (Array.isArray(postData.${col.columnName})) {\n`;
      sb += `          postData.${col.columnName} = JSON.stringify(postData.${col.columnName});\n`;
      sb += `        }\n`;
    }
  }
  sb += `        const isEdit = currentMode.value === 'edit';\n`;
  sb += `        const url = isEdit ? \`/lowCode/data/\${tableName.value}/\${currentId.value}\` : \`/lowCode/data/\${tableName.value}\`;\n`;
  sb += `        const method = isEdit ? 'put' : 'post';\n`;
  sb += `        const res = await request({\n`;
  sb += `          url,\n`;
  sb += `          method,\n`;
  sb += `          data: postData\n`;
  sb += `        });\n\n`;
  sb += `        if (res.code === 200) {\n`;
  sb += `          ElMessage.success(\`\${isEdit ? '修改' : '提交'}成功\`);\n`;
  sb += `          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);\n`;
  sb += `          emit('success', entryId);\n`;
  sb += `          // 如果是作为组件子项（有 props.mode）或者是关联新增，则在此终止，防止对主路由产生副作用\n`;
  sb += `          if (props.mode || currentMode.value === 'relate') return;\n`;
  sb += `          \n`;
  sb += `          emit('switch-mode', 'view', entryId);\n`;
  sb += `          \n`;
  sb += `          if (router && route && route.path && route.path.includes('/dynamic/')) {\n`;
  sb += `            router.push({ path: route.path, query: { ...route.query, mode: 'view', id: entryId } });\n`;
  sb += `          }\n`;
  sb += `        } else {\n`;
  sb += `          ElMessage.error(res.msg || '提交失败');\n`;
  sb += `        }\n`;
  sb += `      } catch (error) {\n`;
  sb += `        // console.error('提交失败', error);\n`;
  sb += `      } finally {\n`;
  sb += `        submitLoading.value = false;\n`;
  sb += `      }\n`;
  sb += `    }\n`;
  sb += `  });\n`;
  sb += `};\n\n`;

  sb += `const onReset = () => {\n`;
  sb += `  formRef.value.resetFields();\n`;
  sb += `};\n\n`;

  sb += `const handleEdit = () => {\n`;
  sb += `  emit('switch-mode', 'edit');\n`;
  sb += `  // 只有非组件形式（无 props.mode）且路由匹配时，才允许修改全局 url\n`;
  sb += `  if (!props.mode && router && route && route.path && route.path.includes('/dynamic/')) {\n`;
  sb += `    router.push({ path: route.path, query: { ...route.query, mode: 'edit', id: currentId.value } });\n`;
  sb += `  }\n`;
  sb += `};\n\n`;

  sb += `const getLabel = (options, value) => {\n`;
  sb += `  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;\n`;
  sb += `  let valArr = value;\n`;
  sb += `  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {\n`;
  sb += `    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }\n`;
  sb += `  }\n`;
  sb += `  const getValueLabel = (val) => {\n`;
  sb += `    const stack = [...options];\n`;
  sb += `    while (stack.length > 0) {\n`;
  sb += `      const node = stack.pop();\n`;
  sb += `      if (String(node.id || node.value) === String(val)) return node.name || node.label;\n`;
  sb += `      if (node.children && node.children.length > 0) stack.push(...node.children);\n`;
  sb += `    }\n`;
  sb += `    return val;\n`;
  sb += `  };\n`;
  sb += `  if (Array.isArray(valArr)) {\n`;
  sb += `    return valArr.map(v => getValueLabel(v)).join(', ');\n`;
  sb += `  }\n`;
  sb += `  return getValueLabel(valArr);\n`;
  sb += `};\n\n`;
  sb += `const getUploadAction = (tName) => {\n`;
  sb += `  return \`/lowCode/file/upload/\${tName}\`;\n`;
  sb += `};\n\n`;

  sb += `</script>\n\n`;

  sb += `<style scoped>\n`;
  sb += `.card-header {\n`;
  sb += `  display: flex;\n`;
  sb += `  justify-content: space-between;\n`;
  sb += `  align-items: center;\n`;
  sb += `}\n`;
  sb += `.editor-content-view {\n`;
  // sb += `  border: 1px solid #dcdfe6;\n`;
  sb += `  padding: 10px 15px;\n`;
  // sb += `  border-radius: 4px;\n`;
  sb += `  min-height: 100px;\n`;
  // sb += `  background-color: #f8f9fa;\n`;
  sb += `}\n`;
  sb += `</style>`;

  return sb;
}

export function buildListSfcTemplate(table, columns) {
  let sb = "";
  sb += `<template>\n`;
  sb += `  <div class="app-container" style="padding:20px">\n`;

  const treeCol = columns.find(c => c.isQuery === 1 && c.componentType === 'cascader');
  const queryCols = columns.filter(c => c.isQuery === 1 && c !== treeCol);
  const isFlow = table.isWorkflowEnabled === '1';
  const listCols = columns.filter(c => c.isList === 1);
  const remoteCols = columns.filter(c => (c.isQuery === 1 || c.isList === 1) && REMOTE_DATA_COMPONENTS.includes(c.componentType));
  const uniqueRemoteCols = Array.from(new Map(remoteCols.map(c => [c.columnName, c])).values());

  if (treeCol) {
    sb += `    <el-row :gutter="20">\n`;
    sb += `      <!-- 左侧树 -->\n`;
    sb += `      <el-col :span="showTree ? 4 : 0" :xs="24" v-if="showTree" class="tree-column">\n`;
    sb += `        <div class="head-container">\n`;
    sb += `          <el-input v-model="filterText" placeholder="搜索内容" clearable prefix-icon="Search" style="margin-bottom: 20px" />\n`;
    sb += `        </div>\n`;
    sb += `        <div class="head-container">\n`;
    sb += `          <el-tree :data="${treeCol.columnName}Options" :props="{ label: 'name', children: 'children' }" expand-on-click-node :filter-node-method="filterNode" ref="treeRef" node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />\n`;
    sb += `        </div>\n`;
    sb += `      </el-col>\n`;
    sb += `      <el-col :span="showTree ? 20 : 24" :xs="24" style="position: relative">\n`;
    sb += `        <div class="toggle-tree" @click="showTree = !showTree" :style="{ left: showTree ? '-7px' : '0' }">\n`;
    sb += `           <el-icon><component :is="showTree ? 'ArrowLeft' : 'ArrowRight'" /></el-icon>\n`;
    sb += `        </div>\n`;
  }

  // 查询表单
  sb += `        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">\n`;

  // Combine all visible query items (columns + workflow status)
  const allQueryParams = [...queryCols.map(c => ({
    type: 'column',
    label: c.columnComment,
    prop: c.columnName,
    comp: c.componentType
  }))];

  if (isFlow) {
    allQueryParams.push({ type: 'flow', label: '审核状态', prop: 'audit_status' });
  }

  const overflow = allQueryParams.length > 4;

  for (let i = 0; i < allQueryParams.length; i++) {
    const item = allQueryParams[i];
    const isHidden = overflow && i >= 4;

    if (isHidden) {
      if (i === 4) sb += `          <template v-if="searchExpanded">\n`;
    }

    sb += `          <el-form-item prop="${item.prop}">\n`;
    if (item.type === 'flow') {
      sb += `            <el-select v-model="queryParams.audit_status" placeholder="审核状态" clearable>\n`;
      sb += `              <el-option label="待提交" value="0" />\n`;
      sb += `              <el-option label="审核中" value="1" />\n`;
      sb += `              <el-option label="已通过" value="2" />\n`;
      sb += `              <el-option label="已驳回" value="3" />\n`;
      sb += `            </el-select>\n`;
    } else if (REMOTE_DATA_COMPONENTS.includes(item.comp)) {
      sb += `            <el-select v-model="queryParams.${item.prop}" placeholder="${item.label}" clearable>\n`;
      sb += `              <el-option v-for="opt in ${item.prop}Options" :key="opt.id" :label="opt.name" :value="opt.id" />\n`;
      sb += `            </el-select>\n`;
    } else {
      sb += `            <el-input v-model="queryParams.${item.prop}" placeholder="${item.label}" clearable @keyup.enter="handleQuery" />\n`;
    }
    sb += `          </el-form-item>\n`;

    if (isHidden && i === allQueryParams.length - 1) {
      sb += `          </template>\n`;
    }
  }

  sb += `          <el-form-item>\n`;
  sb += `            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>\n`;
  sb += `            <el-button icon="Refresh" @click="resetQuery">重置</el-button>\n`;
  if (overflow) {
    sb += `            <el-button link type="primary" @click="searchExpanded = !searchExpanded">\n`;
    sb += `              {{ searchExpanded ? '收起' : '展开' }}\n`;
    sb += `              <el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon>\n`;
    sb += `            </el-button>\n`;
  }
  sb += `          </el-form-item>\n`;
  sb += `        </el-form>\n\n`;

  // 操作按钮
  sb += `        <el-row :gutter="10" class="mb8">\n`;
  sb += `          <el-col :span="1.5">\n`;
  sb += `            <el-button type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>\n`;
  sb += `          </el-col>\n`;
  sb += `          <el-col :span="1.5">\n`;
  sb += `            <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>\n`;
  sb += `          </el-col>\n`;
  sb += `          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>\n`;
  sb += `        </el-row>\n\n`;

  // 数据表格
  sb += `        <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">\n`;
  sb += `          <el-table-column type="selection" width="55" align="center" />\n`;

  if (listCols.length > 0) {
    const firstCol = listCols[0];
    sb += `          <el-table-column label="${firstCol.columnComment}" align="center" prop="${firstCol.columnName}">\n`;
    sb += `            <template #default="scope">\n`;
    if (firstCol.componentType === 'input-relate') {
      const dialogType = firstCol.relateType || 'select';
      sb += `              <div @click="handleView(scope.row)" style="cursor: pointer;">\n`;
      sb += `                <RelatedField v-model="scope.row.${firstCol.columnName}" table-name="${table.tableName}" column-name="${firstCol.columnName}" dialog-type="${dialogType}" show-type="title" :disabled="true" />\n`;
      sb += `              </div>\n`;
    } else {
      sb += `              <el-button link type="primary" @click="handleView(scope.row)">{{ scope.row.${firstCol.columnName} }}</el-button>\n`;
    }
    sb += `            </template>\n`;
    sb += `          </el-table-column>\n`;

    for (let i = 1; i < listCols.length; i++) {
      const col = listCols[i];
      if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
        sb += `          <el-table-column label="${col.columnComment}" align="center">\n`;
        sb += `            <template #default="scope">\n`;
        sb += `              <span>{{ getLabel(${col.columnName}Options, scope.row.${col.columnName}) }}</span>\n`;
        sb += `            </template>\n`;
        sb += `          </el-table-column>\n`;
      } else if (col.componentType === 'city-select') {
        sb += `          <el-table-column label="${col.columnComment}" align="center" width="180">\n`;
        sb += `            <template #default="scope">\n`;
        sb += `              <city-select v-model="scope.row.${col.columnName}" :disabled="true" />\n`;
        sb += `            </template>\n`;
        sb += `          </el-table-column>\n`;
      } else if (col.componentType === 'image-upload') {
        sb += `          <el-table-column label="${col.columnComment}" align="center" width="120">\n`;
        sb += `            <template #default="scope">\n`;
        sb += `              <image-upload v-model="scope.row.${col.columnName}" :disabled="true" />\n`;
        sb += `            </template>\n`;
        sb += `          </el-table-column>\n`;
      } else if (col.componentType === 'upload') {
        sb += `          <el-table-column label="${col.columnComment}" align="center" width="150">\n`;
        sb += `            <template #default="scope">\n`;
        sb += `              <div v-if="scope.row.${col.columnName}">\n`;
        sb += `                <template v-if="Array.isArray(scope.row.${col.columnName})">\n`;
        sb += `                  <div v-for="(file, idx) in scope.row.${col.columnName}" :key="idx" style="margin-bottom: 5px;">\n`;
        sb += `                    <template v-if="file.url && (file.url.includes('type=image') || /\\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">\n`;
        sb += `                      <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />\n`;
        sb += `                    </template>\n`;
        sb += `                    <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>\n`;
        sb += `                  </div>\n`;
        sb += `                </template>\n`;
        sb += `                <span v-else>{{ scope.row.${col.columnName} }}</span>\n`;
        sb += `              </div>\n`;
        sb += `            </template>\n`;
        sb += `          </el-table-column>\n`;
      } else if (col.componentType === 'input-relate') {
        const dialogType = col.relateType || 'select';
        sb += `          <el-table-column label="${col.columnComment}" align="center" min-width="150">\n`;
        sb += `            <template #default="scope">\n`;
        sb += `              <RelatedField v-model="scope.row.${col.columnName}" table-name="${table.tableName}" column-name="${col.columnName}" dialog-type="${dialogType}" show-type="title" :disabled="true" />\n`;
        sb += `            </template>\n`;
        sb += `          </el-table-column>\n`;
      } else {
        sb += `          <el-table-column label="${col.columnComment}" align="center" prop="${col.columnName}" :show-overflow-tooltip="true" />\n`;
      }
    }
  }

  if (isFlow) {
    sb += `          <el-table-column label="审核状态" align="center" prop="audit_status">\n`;
    sb += `            <template #default="scope">\n`;
    sb += `              <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>\n`;
    sb += `              <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>\n`;
    sb += `              <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>\n`;
    sb += `              <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>\n`;
    sb += `            </template>\n`;
    sb += `          </el-table-column>\n`;
  }

  sb += `          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="200">\n`;
  sb += `            <template #default="scope">\n`;
  sb += `              <el-button link type="primary" icon="View" @click="handleView(scope.row)">查看</el-button>\n`;
  if (isFlow) {
    sb += `              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">修改</el-button>\n`;
    sb += `              <template v-if="true">\n`;
    sb += `                <el-button link type="success" icon="Promotion" @click="handleSubmit(scope.row)" v-if="scope.row.audit_status == '0' || !scope.row.audit_status">提交审核</el-button>\n`;
    // sb += `                <el-button link type="warning" icon="Check" @click="handleAudit(scope.row)" v-if="scope.row.audit_status == '1'">审核</el-button>\n`;
    sb += `              </template>\n`;
    sb += `              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">删除</el-button>\n`;
  } else {
    sb += `              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>\n`;
    sb += `              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>\n`;
  }
  sb += `            </template>\n`;
  sb += `          </el-table-column>\n`;
  sb += `        </el-table>\n\n`;

  sb += `        <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />\n`;

  if (treeCol) {
    sb += `      </el-col>\n`;
    sb += `    </el-row>\n`;
  }

  // 动态表单组件对话框
  sb += `    <el-dialog v-model="formOpen" width="1120px" append-to-body destroy-on-close class="form-dialog" :show-close="false">\n`;
  sb += `       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />\n`;
  sb += `    </el-dialog>\n`;

  sb += `    <!-- 预览对话框 -->\n`;
  sb += `    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>\n`;
  sb += `      <div class="preview-container" style="height: 85vh">\n`;
  sb += `        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>\n`;
  sb += `      </div>\n`;
  sb += `    </el-dialog>\n`;
  sb += `  </div>\n`;
  sb += `</template>\n\n`;

  sb += `<script setup>\n`;
  sb += `import { ref, reactive, toRefs, onMounted, watch } from 'vue';\n`;
  sb += `import { ElMessage, ElMessageBox } from 'element-plus';\n`;
  sb += `import { useRouter } from 'vue-router';\n`;
  sb += `import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();\n\n`;

  sb += `const router = useRouter();\n`;
  sb += `const loading = ref(true);\n`;
  sb += `const showSearch = ref(true);\n`;
  sb += `const searchExpanded = ref(false);\n`;
  sb += `const showTree = ref(true);\n`;
  sb += `const ids = ref([]);\n`;
  sb += `const single = ref(true);\n`;
  sb += `const multiple = ref(true);\n`;
  sb += `const total = ref(0);\n`;
  sb += `const dataList = ref([]);\n`;
  sb += `const filterText = ref('');\n`;
  sb += `const treeRef = ref(null);\n\n`;

  sb += `// 表单对话框状态\n`;
  sb += `const formOpen = ref(false);\n`;
  sb += `const formId = ref(null);\n`;
  sb += `const formMode = ref('add');\n`;
  sb += `const formTitle = ref('');\n\n`;
  sb += `// 预览状态\n`;
  sb += `const previewOpen = ref(false);\n`;
  sb += `const previewSrc = ref("");\n`;
  sb += `const previewTitle = ref("");\n\n`;

  sb += `const modelId = ref(${table.id});\n`;
  sb += `const tableName = ref('${table.tableName}');\n`;
  sb += `const appId = ref(sessionStorage.getItem('App-Id'));\n\n`;

  sb += `const data = reactive({\n`;
  sb += `  queryParams: {\n`;
  sb += `    pageNum: 1,\n`;
  sb += `    pageSize: 10,\n`;
  for (const col of queryCols) {
    sb += `    ${col.columnName}: undefined,\n`;
  }
  if (treeCol) {
    sb += `    ${treeCol.columnName}: undefined,\n`;
  }
  if (isFlow) {
    sb += `    audit_status: undefined\n`;
  }
  sb += `  }\n`;
  sb += `});\n`;
  sb += `const { queryParams } = toRefs(data);\n\n`;

  for (const col of uniqueRemoteCols) {
    sb += `const ${col.columnName}Options = ref([]);\n`;
  }
  sb += `\n`;

  sb += `onMounted(() => {\n`;
  sb += `  loadOptions();\n`;
  sb += `  getList();\n`;
  sb += `});\n\n`;

  if (treeCol) {
    sb += `watch(filterText, (val) => {\n`;
    sb += `  treeRef.value?.filter(val);\n`;
    sb += `});\n\n`;

    sb += `function filterNode(value, data) {\n`;
    sb += `  if (!value) return true;\n`;
    sb += `  return data.name.indexOf(value) !== -1;\n`;
    sb += `}\n\n`;

    sb += `function handleNodeClick(data) {\n`;
    sb += `  queryParams.value.${treeCol.columnName} = data.id;\n`;
    sb += `  handleQuery();\n`;
    sb += `}\n\n`;
  }

  sb += `const loadOptions = async () => {\n`;
  for (const col of uniqueRemoteCols) {
    sb += `  metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId.value).then(data => {\n`;
    sb += `    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${col.componentType}')) {\n`;
    sb += `      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);\n`;
    sb += `    } else {\n`;
    sb += `      ${col.columnName}Options.value = data || [];\n`;
    sb += `    }\n`;
    sb += `  });\n`;
  }
  sb += `};\n\n`;

  sb += `const getList = () => {\n`;
  sb += `  loading.value = true;\n`;
  sb += `  request({\n`;
  sb += `    url: \`/lowCode/data/\${tableName.value}/list\`,\n`;
  sb += `    method: 'get',\n`;
  sb += `    params: queryParams.value\n`;
  sb += `  }).then(res => {\n`;
  sb += `    dataList.value = res.rows;\n`;
  sb += `    total.value = res.total;\n`;
  sb += `    loading.value = false;\n`;
  sb += `  });\n`;
  sb += `};\n\n`;

  sb += `const handleQuery = () => {\n`;
  sb += `  queryParams.value.pageNum = 1;\n`;
  sb += `  getList();\n`;
  sb += `};\n\n`;

  sb += `const resetQuery = () => {\n`;
  sb += `  queryParams.value = { pageNum: 1, pageSize: 10 };\n`;
  sb += `  handleQuery();\n`;
  sb += `};\n\n`;

  sb += `const handleSelectionChange = (selection) => {\n`;
  sb += `  ids.value = selection.map(item => item.id);\n`;
  sb += `  single.value = selection.length !== 1;\n`;
  sb += `  multiple.value = !selection.length;\n`;
  sb += `};\n\n`;

  sb += `const openForm = (mode, id, title) => {\n`;
  sb += `  formMode.value = mode;\n`;
  sb += `  formId.value = id;\n`;
  sb += `  formTitle.value = title;\n`;
  sb += `  formOpen.value = true;\n`;
  sb += `};\n\n`;

  sb += `const handleFormSuccess = () => {\n`;
  sb += `  formOpen.value = false;\n`;
  sb += `  getList();\n`;
  sb += `};\n\n`;

  sb += `const handleSwitchMode = (mode, id) => {\n`;
  sb += `  formMode.value = mode;\n`;
  sb += `  if (id) formId.value = id;\n`;
  sb += `};\n\n`;
  sb += `const getFormPath = () => {\n`;
  sb += `  const path = \`/dynamic/\${tableName.value}/form\`;\n`;
  sb += `  const appId = sessionStorage.getItem('App-Id');\n`;
  sb += `  if (appId) return \`/app/\${appId}\${path}\`;\n`;
  sb += `  return \`/main\${path}\`;\n`;
  sb += `};\n\n`;

  sb += `const getLabel = (options, value) => {\n`;
  sb += `  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;\n`;
  sb += `  let valArr = value;\n`;
  sb += `  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {\n`;
  sb += `    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }\n`;
  sb += `  }\n`;
  sb += `  const getValueLabel = (val) => {\n`;
  sb += `    const stack = [...options];\n`;
  sb += `    while (stack.length > 0) {\n`;
  sb += `      const node = stack.pop();\n`;
  sb += `      if (String(node.id || node.value) === String(val)) return node.name || node.label;\n`;
  sb += `      if (node.children && node.children.length > 0) stack.push(...node.children);\n`;
  sb += `    }\n`;
  sb += `    return val;\n`;
  sb += `  };\n`;
  sb += `  if (Array.isArray(valArr)) {\n`;
  sb += `    return valArr.map(v => getValueLabel(v)).join(', ');\n`;
  sb += `  }\n`;
  sb += `  return getValueLabel(valArr);\n`;
  sb += `};\n\n`;
  sb += `const handleFilePreview = (file) => {\n`;
  sb += `  let url = file.url || '';\n`;
  sb += `  if (url && url.startsWith('/lowCode/file/preview') && !url.includes(import.meta.env.VITE_APP_BASE_API)) {\n`;
  sb += `    url = (import.meta.env.VITE_APP_BASE_API || '') + url;\n`;
  sb += `  }\n`;
  sb += `  const name = file.name || '';\n`;
  sb += `  const ext = name.split('.').pop().toLowerCase();\n`;
  sb += `  let type = 'file';\n`;
  sb += `  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = 'image';\n`;
  sb += `  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = 'video';\n`;
  sb += `  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = 'doc';\n`;
  sb += `  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = 'zip';\n`;
  sb += `  if (url.includes('/lowCode/preview/viewer')) {\n`;
  sb += `    if (!url.includes('type=')) url += (url.includes('?') ? '&' : '?') + 'type=' + type;\n`;
  sb += `    if (!url.includes('appId=') && appId.value) url += (url.includes('?') ? '&' : '?') + 'appId=' + appId.value;\n`;
  sb += `  }\n`;
  sb += `  previewTitle.value = name;\n`;
  sb += `  previewSrc.value = url;\n`;
  sb += `  previewOpen.value = true;\n`;
  sb += `};\n\n`;

  sb += `const handleAdd = () => {\n`;
  sb += `  openForm('add', null, '新增');\n`;
  sb += `};\n\n`;

  sb += `const handleUpdate = (row) => {\n`;
  sb += `  openForm('edit', row?.id, '修改');\n`;
  sb += `};\n\n`;

  sb += `const handleView = (row) => {\n`;
  sb += `  openForm('view', row?.id, '查看');\n`;
  sb += `};\n\n`;

  if (isFlow) {
    sb += `const handleSubmit = (row) => {\n`;
    sb += `  ElMessageBox.confirm('确认提交审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {\n`;
    sb += `    return request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: modelId.value, recordId: row.id } });\n`;
    sb += `  }).then(() => {\n`;
    sb += `    ElMessage.success('提交成功');\n`;
    sb += `    getList();\n`;
    sb += `  }).catch(() => {});\n`;
    sb += `};\n\n`;
    sb += `const handleAudit = (row) => {\n`;
    sb += `  openForm('audit', row.id, '流程审核');\n`;
    sb += `};\n\n`;
  }


  sb += `const handleDelete = (row) => {\n`;
  sb += `  const delIds = row?.id || ids.value.join(',');\n`;
  sb += `  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {\n`;
  sb += `    return request({ url: \`/lowCode/data/\${tableName.value}/\${delIds}\`, method: 'delete' });\n`;
  sb += `  }).then(() => {\n`;
  sb += `    getList();\n`;
  sb += `    ElMessage.success('删除成功');\n`;
  sb += `  }).catch(() => {});\n`;
  sb += `};\n\n`;

  sb += `</script>\n\n`;
  sb += `<style scoped>\n`;
  sb += `.tree-column {\n`;
  sb += `  border-right: 1px solid #ebeef5;\n`;
  sb += `  transition: width 0.3s;\n`;
  sb += `}\n`;
  sb += `.head-container {\n`;
  sb += `  margin-bottom: 20px;\n`;
  sb += `}\n`;
  sb += `.toggle-tree {\n`;
  sb += `  position: absolute;\n`;
  sb += `  top: 50%;\n`;
  sb += `  transform: translateY(-50%);\n`;
  sb += `  width: 14px;\n`;
  sb += `  height: 60px;\n`;
  sb += `  background: #fff;\n`;
  sb += `  display: flex;\n`;
  sb += `  align-items: center;\n`;
  sb += `  justify-content: center;\n`;
  sb += `  cursor: pointer;\n`;
  sb += `  border-radius: 15px;\n`;
  sb += `  border: 1px solid #409eff;\n`;
  sb += `  z-index: 100;\n`;
  sb += `  box-shadow: 0 0 4px rgba(0,0,0,0.1);\n`;
  sb += `  color: #409eff;\n`;
  sb += `  opacity: 0.6;\n`;
  sb += `  transition: all 0.3s;\n`;
  sb += `}\n`;
  sb += `.toggle-tree:hover {\n`;
  sb += `  opacity: 1;\n`;
  sb += `  width: 18px;\n`;
  sb += `  background: #f0f7ff;\n`;
  sb += `}\n`;
  sb += `.query-form {\n`;
  sb += `  margin-bottom: 15px;\n`;
  sb += `  background: #fff;\n`;
  sb += `  padding: 15px 15px 0 15px;\n`;
  sb += `  border-radius: 4px;\n`;
  sb += `}\n`;
  sb += `.form-dialog :deep(.el-dialog__header) {\n`;
  sb += `  padding: 0 !important;\n`;
  sb += `  margin: 0 !important;\n`;
  sb += `  display: none;\n`;
  sb += `}\n`;
  sb += `.form-dialog :deep(.el-dialog__body) {\n`;
  sb += `  padding: 0 !important;\n`;
  sb += `}\n`;
  sb += `.form-dialog :deep(.app-container) {\n`;
  sb += `  padding: 0 !important;\n`;
  sb += `}\n`;
  sb += `.form-dialog :deep(.el-card) {\n`;
  sb += `  border: none;\n`;
  sb += `}\n`;
  sb += `.preview-dialog :deep(.el-dialog__body) {\n`;
  sb += `  padding: 0 !important;\n`;
  sb += `  overflow: hidden;\n`;
  sb += `}\n`;
  sb += `.preview-dialog :deep(.el-dialog__header) {\n`;
  sb += `  margin: 0;\n`;
  sb += `  padding: 15px 20px;\n`;
  sb += `  border-bottom: 1px solid #f2f2f2;\n`;
  sb += `}\n`;
  sb += `</style>`;

  return sb;
}

export function buildMobileSfcTemplate(table, columns) {
  let sb = "";
  sb += `<template>\n`;
  sb += `  <div class="mobile-form-container">\n`;
  sb += `    <van-nav-bar :title="modeText" left-arrow @click-left="onBack" />\n`;
  sb += `    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" style="min-height: calc(100vh - 46px);">\n`;
  sb += `      <van-form @submit="onSubmit" class="custom-form">\n`;
  sb += `      <van-cell-group inset class="form-group">\n`;

  for (const col of columns) {
    if (col.columnCategory !== "business") continue;
    sb += `        ${mapToVantTag(col, table.tableName, table.id)}\n`;
  }

  sb += `      </van-cell-group>\n`;
  sb += `      <div style="margin: 16px;" v-if="!isReadOnly">\n`;
  sb += `        <van-button round block type="primary" native-type="submit" :loading="submitLoading">提交</van-button>\n`;
  sb += `      </div>\n`;
  sb += `      </van-form>\n`;
  sb += `    </van-pull-refresh>\n`;
  sb += `    <van-image-preview v-model:show="showPreview" :images="previewImages" />\n`;
  sb += `    <van-dialog v-model:show="errorVisible" title="提示" :message="errorMsg" theme="round-button" />\n`;
  sb += `  </div>\n`;
  sb += `</template>\n\n`;


  sb += `<script setup>\n`;
  sb += `import { reactive, ref, onMounted, computed, watch } from 'vue';\n`;
  sb += `import { useRoute, useRouter } from 'vue-router';\n`;
  sb += `import * as vant from 'vant';\n`;
  sb += `import request from '@/utils/request';\n`;
  sb += `import useMetadataStore from '@/store/modules/metadata';\n\n`;

  sb += `const props = defineProps({\n`;
  sb += `  id: { type: [String, Number], default: undefined },\n`;
  sb += `  mode: { type: String, default: undefined }\n`;
  sb += `});\n\n`;

  sb += `const router = useRouter();\n`;
  sb += `const route = useRoute();\n`;
  sb += `const emit = defineEmits(['success', 'cancel']);\n\n`;

  sb += `const currentMode = computed(() => props.mode || route.query?.mode || 'add');\n`;
  sb += `const currentId = computed(() => props.id || route.query?.id);\n`;
  sb += `const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));\n`;
  sb += `const modeText = computed(() => {\n`;
  sb += `  const map = { add: '新增', edit: '修改', view: '详情', audit: '审核' };\n`;
  sb += `  return map[currentMode.value] || '表单';\n`;
  sb += `});\n\n`;

  sb += `const metadataStore = useMetadataStore();\n`;
  sb += `const submitLoading = ref(false);\n`;
  sb += `const tableName = '${table.tableName}';\n`;
  sb += `const appId = sessionStorage.getItem('App-Id');\n`;
  sb += `const refreshing = ref(false);\n`;
  sb += `const showPreview = ref(false);\n`;
  sb += `const previewImages = ref([]);\n`;
  sb += `const errorVisible = ref(false);\n`;
  sb += `const errorMsg = ref('');\n\n`;



  for (const col of columns) {
    if (col.columnCategory === "business") {
      if (isSelectType(col.componentType)) {
        sb += `const ${col.columnName}Options = ref([]);\n`;
        sb += `const show${col.columnName}Picker = ref(false);\n`;
      }
    }
  }

  sb += `\nconst form = reactive({\n`;
  for (const col of columns) {
    if (col.columnCategory === "business") {
      const defaultValue = ['upload', 'image-upload'].includes(col.componentType) ? '[]' : 'undefined';
      sb += `  ${col.columnName}: ${defaultValue},\n`;
    }
  }
  sb += `});\n\n`;

  sb += `onMounted(() => {\n`;
  sb += `  loadOptions();\n`;
  sb += `  if (currentId.value && currentMode.value !== 'add') {\n`;
  sb += `    loadDetail();\n`;
  sb += `  }\n`;
  sb += `});\n\n`;

  sb += `const loadOptions = async () => {\n`;
  sb += `  const promises = [];\n`;
  for (const col of columns) {
    if (col.columnCategory === "business" && isSelectType(col.componentType)) {
      sb += `  promises.push(metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId).then(data => {\n`;
      sb += `    ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);\n`;
      sb += `  }));\n`;
    }
  }
  sb += `  await Promise.all(promises);\n`;
  sb += `};\n\n`;

  sb += `const onRefresh = async () => {\n`;
  sb += `  Object.keys(ticketMap).forEach(key => delete ticketMap[key]);\n`;
  sb += `  await loadOptions();\n`;
  sb += `  if (currentId.value && currentMode.value !== 'add') {\n`;
  sb += `    await loadDetail();\n`;
  sb += `  }\n`;
  sb += `  refreshing.value = false;\n`;
  sb += `  showToast('刷新成功');\n`;
  sb += `};\n\n`;



  sb += `const parseFiles = (val) => {\n`;
  sb += `  if (!val) return [];\n`;
  sb += `  let list = [];\n`;
  sb += `  if (typeof val === 'string') {\n`;
  sb += `    if (val.startsWith('[')) {\n`;
  sb += `      try { list = JSON.parse(val); } catch (e) { list = []; }\n`;
  sb += `    } else {\n`;
  sb += `      list = val.split(',').filter(Boolean).map(i => ({ id: i }));\n`;
  sb += `    }\n`;
  sb += `  } else {\n`;
  sb += `    list = Array.isArray(val) ? val : [val];\n`;
  sb += `  }\n`;
  sb += `  return list.map(i => {\n`;
  sb += `    const obj = typeof i === 'object' ? { ...i } : { id: i };\n`;
  sb += `    if (obj.url && obj.url.includes('ticket=')) delete obj.url;\n`;
  sb += `    return obj;\n`;
  sb += `  });\n`;

  sb += `};\n\n`;

  sb += `const loadDetail = async () => {\n`;
  sb += `  const res = await request({ url: \`/lowCode/data/\${tableName}/\${currentId.value}\`, method: 'get' });\n`;
  sb += `  if (res.code === 200 && res.data) {\n`;
  sb += `    const row = res.data;\n`;
  
  for (const col of columns) {
    if (UPLOAD_COMPONENTS.includes(col.componentType)) {
      sb += `    const ${col.columnName}Files = parseFiles(row.${col.columnName});\n`;
      sb += `    for (const f of ${col.columnName}Files) {\n`;
      sb += `      if (f.id) {\n`;
      sb += `        const ticketRes = await getLcFileTicket(f.id);\n`;
      sb += `        if (ticketRes.code === 200) {\n`;
      sb += `          f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + ticketRes.data;\n`;
      sb += `          ticketMap[f.id] = f.url;\n`;
      sb += `        }\n`;
      sb += `      }\n`;
      if (['image-upload'].includes(col.componentType)) {
        sb += `      f.isImage = true;\n`;
      }
      sb += `      f.status = 'done';\n`;
      sb += `    }\n`;
      sb += `    row.${col.columnName} = ${col.columnName}Files;\n`;

    }
  }

  sb += `    Object.assign(form, row);\n`;
  sb += `  }\n`;
  sb += `};\n\n`;





  sb += `const onSubmit = async () => {\n`;
  sb += `  submitLoading.value = true;\n`;
  sb += `  try {\n`;
  sb += `    const isEdit = currentMode.value === 'edit';\n`;
  sb += `    const postData = reactive({ ...form });\n`;

  for (const col of columns) {
    if (UPLOAD_COMPONENTS.includes(col.componentType)) {
      sb += `    if (Array.isArray(postData.${col.columnName})) {\n`;
      sb += `      postData.${col.columnName} = postData.${col.columnName}.map(f => f.id || f).filter(Boolean).join(',');\n`;
      sb += `    }\n`;
    }
  }


  sb += `    const res = await request({\n`;
  sb += `      url: isEdit ? \`/lowCode/data/\${tableName}/\${currentId.value}\` : \`/lowCode/data/\${tableName}\`,\n`;
  sb += `      method: isEdit ? 'put' : 'post',\n`;
  sb += `      data: postData\n`;
  sb += `    });\n`;
  sb += `    if (res.code === 200) {\n`;
  sb += `      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);\n`;
  sb += `      if (success) success('保存成功');\n`;
  sb += `      emit('success');\n`;

  sb += `      if (!props.mode) router.back();\n`;
  sb += `    }\n`;
  sb += `  } catch (error) {\n`;
  sb += `    console.error(error);\n`;
  sb += `    errorMsg.value = error.message || '保存失败';\n`;
  sb += `    errorVisible.value = true;\n`;
  sb += `  } finally {\n`;




  sb += `    submitLoading.value = false;\n`;
  sb += `  }\n`;
  sb += `};\n\n`;




  sb += `const onBack = () => {\n`;
  sb += `  if (props.mode) emit('cancel');\n`;
  sb += `  else router.back();\n`;
  sb += `};\n\n`;

  sb += `const getLabel = (options, value) => {\n`;
  sb += `  if (!options || !Array.isArray(options)) return value;\n`;
  sb += `  const item = options.find(o => String(o.id) === String(value));\n`;
  sb += `  return item ? item.name : value;\n`;
  sb += `};\n\n`;

  sb += `const ticketMap = reactive({});\n`;
  sb += `const getLcFileTicket = (id) => request({ url: '/lowCode/file/ticket/' + id, method: 'get' });\n\n`;

  sb += `watch(ticketMap, (newMap) => {\n`;
  for (const col of columns) {
    if (['upload', 'image-upload'].includes(col.componentType)) {
      sb += `  if (Array.isArray(form.${col.columnName})) {\n`;
      sb += `    form.${col.columnName}.forEach(f => {\n`;
      sb += `      const id = f.id || (typeof f === 'string' ? f : null);\n`;
      sb += `      if (id && newMap[id] && newMap[id].includes('ticket=') && f.url !== newMap[id]) {\n`;
      sb += `        f.url = newMap[id];\n`;
      sb += `      }\n`;
      sb += `    });\n`;
      sb += `  }\n`;
    }
  }
  sb += `}, { deep: true });\n\n`;

  sb += `const onClickPreview = async (file) => {\n`;
  sb += `  let url = file.url || getPreviewUrl(file);\n`;
  sb += `  if (file.id) {\n`;
  sb += `    const res = await getLcFileTicket(file.id);\n`;
  sb += `    if (res.code === 200) {\n`;
  sb += `      url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + res.data;\n`;
  sb += `      file.url = url;\n`;
  sb += `      ticketMap[file.id] = url;\n`;
  sb += `    }\n`;
  sb += `  }\n`;
  sb += `  previewImages.value = [url];\n`;
  sb += `  showPreview.value = true;\n`;
  sb += `};\n\n`;


  sb += `const getPreviewUrl = (file) => {\n`;


  sb += `  if (!file) return '';\n`;
  sb += `  const id = file.id || (typeof file === 'string' ? file : null);\n`;
  sb += `  if (id && ticketMap[id] && ticketMap[id].includes('ticket=')) return ticketMap[id];\n\n`;
  sb += `  if (file.url && file.url.startsWith('http')) return file.url;\n`;
  sb += `  let url = file.url || (id ? \`/lowCode/file/preview/\${id}\` : '');\n`;
  sb += `  if (url.startsWith('/')) {\n`;
  sb += `    url = (import.meta.env.VITE_APP_BASE_API || '') + url;\n`;
  sb += `  }\n\n`;
  sb += `  if (id && !ticketMap[id]) {\n`;
  sb += `    ticketMap[id] = url;\n`;
  sb += `    getLcFileTicket(id).then(res => {\n`;
  sb += `      if (res.code === 200 && res.data) {\n`;
  sb += `        ticketMap[id] = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + res.data;\n`;
  sb += `      }\n`;
  sb += `    }).catch(() => {});\n`;
  sb += `  }\n`;
  sb += `  return url;\n`;
  sb += `};\n\n`;

  sb += `const onAfterRead = async (file, columnName, isImageField) => {\n`;
  sb += `  const files = Array.isArray(file) ? file : [file];\n`;
  sb += `  for (const f of files) {\n`;
  sb += `    f.status = 'uploading';\n`;
  sb += `    f.message = '上传中...';\n`;
  sb += `    const formData = new FormData();\n`;
  sb += `    formData.append('file', f.file);\n`;
  sb += `    try {\n`;
  sb += `      const res = await request({\n`;
  sb += `        url: \`/lowCode/file/upload/\${tableName}\`,\n`;
  sb += `        method: 'post',\n`;
  sb += `        data: formData,\n`;
  sb += `        headers: { 'Content-Type': 'multipart/form-data' }\n`;
  sb += `      });\n`;
  sb += `      if (res.code === 200) {\n`;
  sb += `        const serverFile = res.data;\n`;
  sb += `        if (serverFile.id) {\n`;
  sb += `          const ticketRes = await getLcFileTicket(serverFile.id);\n`;
  sb += `          if (ticketRes.code === 200) {\n`;
  sb += `            serverFile.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + ticketRes.data;\n`;
  sb += `            ticketMap[serverFile.id] = serverFile.url;\n`;
  sb += `          }\n`;
  sb += `        }\n`;
  sb += `        Object.assign(f, serverFile);\n`;
  sb += `        if (isImageField) {\n`;
  sb += `          f.isImage = true;\n`;
  sb += `        }\n`;


  sb += `        f.status = 'done';\n`;

  sb += `      } else {\n`;

  sb += `        f.status = 'failed';\n`;
  sb += `        f.message = res.msg || '上传失败';\n`;
  sb += `      }\n`;
  sb += `    } catch (error) {\n`;
  sb += `      f.status = 'failed';\n`;
  sb += `      f.message = '上传出错';\n`;
  sb += `    }\n`;
  sb += `  }\n`;
  sb += `};\n\n`;


  sb += `</script>\n\n`;
  sb += `<style scoped>\n`;
  sb += `.mobile-form-container {\n`;
  sb += `  min-height: 100vh;\n`;
  sb += `  background: #f7f8fa;\n`;
  sb += `}\n`;
  sb += `.form-group {\n`;
  sb += `  margin-top: 12px !important;\n`;
  sb += `}\n`;
  sb += `.mobile-file-list {\n`;
  sb += `  margin-top: 10px;\n`;
  sb += `}\n`;
  sb += `.mobile-file-item {\n`;
  sb += `  display: flex;\n`;
  sb += `  align-items: center;\n`;
  sb += `  padding: 8px 12px;\n`;
  sb += `  background: #f7f8fa;\n`;
  sb += `  border-radius: 4px;\n`;
  sb += `  margin-bottom: 6px;\n`;
  sb += `}\n`;
  sb += `.file-icon {\n`;
  sb += `  font-size: 18px;\n`;
  sb += `  color: #1989fa;\n`;
  sb += `  margin-right: 8px;\n`;
  sb += `}\n`;
  sb += `.file-name {\n`;
  sb += `  flex: 1;\n`;
  sb += `  font-size: 14px;\n`;
  sb += `  color: #323233;\n`;
  sb += `  overflow: hidden;\n`;
  sb += `  text-overflow: ellipsis;\n`;
  sb += `  white-space: nowrap;\n`;
  sb += `}\n`;
  sb += `.file-delete {\n`;
  sb += `  font-size: 16px;\n`;
  sb += `  color: #969799;\n`;
  sb += `  margin-left: 8px;\n`;
  sb += `}\n`;
  sb += `</style>`;


  return sb;
}

export function buildMobileListSfcTemplate(table, columns) {
  let sb = "";
  const bizListCols = columns.filter(c => c.isList === 1 && c.columnCategory === 'business');
  const mainCol = bizListCols[0] || columns[0];
  const labelCols = bizListCols.slice(1, 4);
  const queryCol = columns.find(c => c.isQuery === 1 && c.columnCategory === 'business') || mainCol;

  sb += `<template>\n`;
  sb += `  <div class="mobile-list-container">\n`;
  sb += `    <van-search v-model="queryParams.${queryCol.columnName}" placeholder="请输入${queryCol.columnComment}" @search="onSearch" />\n`;
  sb += `    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">\n`;
  sb += `      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多了" @load="onLoad">\n`;
  sb += `        <van-cell v-for="item in dataList" :key="item.id" class="list-item" @click="handleView(item)">\n`;
  sb += `          <template #title>\n`;
  sb += `            <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>\n`;
  sb += `          </template>\n`;
  sb += `          <template #label>\n`;
  for (const col of labelCols) {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      sb += `            <div class="custom-label">${col.columnComment}: {{ getLabel(${col.columnName}Options, item.${col.columnName}) || '无' }}</div>\n`;
    } else if (col.componentType === 'image-upload') {
      sb += `            <div class="custom-label">\n`;
      sb += `              <div style="display:flex; align-items:center;">\n`;
      sb += `                <span style="margin-right:8px">${col.columnComment}:</span>\n`;
      sb += `                <div v-if="item.${col.columnName}">\n`;
      sb += `                  <van-image v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" :src="getPreviewUrl(file)" width="35" height="35" radius="4" style="margin-right: 5px;" />\n`;
      sb += `                </div>\n`;
      sb += `                <span v-else>无</span>\n`;
      sb += `              </div>\n`;
      sb += `            </div>\n`;
    } else if (col.componentType === 'upload') {
      sb += `            <div class="custom-label">\n`;
      sb += `              ${col.columnComment}: \n`;
      sb += `              <template v-if="item.${col.columnName}">\n`;
      sb += `                <span v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" style="margin-right:8px; font-size:12px; color:#1989fa;">{{ file.name || '附件' }}</span>\n`;
      sb += `              </template>\n`;
      sb += `              <span v-else>无</span>\n`;
      sb += `            </div>\n`;
    } else if (col.componentType === 'city-select' || col.componentType === 'input-relate') {
      sb += `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>\n`;
    } else if (col.componentType === 'switch') {
      sb += `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} ? '是' : '否' }}</div>\n`;
    } else {
      sb += `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>\n`;
    }
  }
  if (labelCols.length === 0) {
    sb += `            <div class="custom-label">ID: {{ item.id }}</div>\n`;
  }
  sb += `          </template>\n`;
  sb += `          <template #value>\n`;
  sb += `            <div class="item-ops" @click.stop>\n`;
  sb += `              <van-button size="mini" type="primary" plain @click="handleUpdate(item)">修改</van-button>\n`;
  sb += `              <van-button size="mini" type="danger" plain @click="handleDelete(item)">删除</van-button>\n`;
  if (table.isWorkflowEnabled === '1') {
    sb += `              <van-button v-if="item.audit_status == '0' || !item.audit_status" size="mini" type="success" plain @click="handleSubmit(item)">提交审核</van-button>\n`;
  }
  sb += `            </div>\n`;
  sb += `          </template>\n`;
  sb += `        </van-cell>\n`;
  sb += `      </van-list>\n`;
  sb += `    </van-pull-refresh>\n`;
  sb += `    \n`;
  sb += `    <van-button icon="plus" type="primary" round class="add-btn" @click="handleAdd" />\n`;
  sb += `\n`;
  sb += `    <!-- 侧边栏表单 -->\n`;
  sb += `    <van-popup v-model:show="showDetail" position="right" closeable :style="{ width: '100%', height: '100%' }">\n`;
  sb += `      <dynamic-renderer v-if="showDetail" :path="getFormPath()" :id="currentId" :mode="formMode" @success="handleSuccess" @cancel="showDetail = false" />\n`;
  sb += `    </van-popup>\n`;
  sb += `    <!-- 确认弹窗 -->\n`;
  sb += `    <van-dialog \n`;
  sb += `      v-model:show="confirmVisible" \n`;
  sb += `      title="提示" \n`;
  sb += `      :message="confirmMsg" \n`;
  sb += `      show-cancel-button \n`;
  sb += `      @confirm="onConfirmAction" \n`;
  sb += `    />\n`;
  sb += `  </div>\n`;
  sb += `</template>\n\n`;

  sb += `<script setup>\n`;
  sb += `import { ref, reactive, onMounted, watch } from 'vue';\n`;
  sb += `import * as vant from 'vant';\n`;
  sb += `import request from '@/utils/request';\n`;
  sb += `import useMetadataStore from '@/store/modules/metadata';\n`;
  sb += `import { getToken } from '@/utils/auth';\n`;
  sb += `import DynamicRenderer from '@/components/DynamicRenderer';\n\n`;

  sb += `const metadataStore = useMetadataStore();\n`;
  sb += `const dataList = ref([]);\n`;
  sb += `const loading = ref(false);\n`;
  sb += `const finished = ref(false);\n`;
  sb += `const refreshing = ref(false);\n`;
  sb += `const queryParams = reactive({ ${queryCol.columnName}: '', pageNum: 1, pageSize: 20 });\n\n`;

  for (const col of columns) {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      sb += `const ${col.columnName}Options = ref([]);\n`;
    }
  }
  sb += `\n`;

  sb += `const showDetail = ref(false);\n`;
  sb += `const currentId = ref(null);\n`;
  sb += `const formMode = ref('view');\n\n`;

  sb += `const tableName = '${table.tableName}';\n\n`;
  sb += `const confirmVisible = ref(false);\n`;
  sb += `const confirmMsg = ref('');\n`;
  sb += `const confirmAction = ref(null);\n\n`;


  sb += `onMounted(() => {\n`;
  sb += `  const appId = sessionStorage.getItem('App-Id');\n`;
  for (const col of columns) {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      sb += `  metadataStore.getCategoryTree(tableName + '_${col.columnName}', appId).then(data => {\n`;
      sb += `    if (['select', 'radio', 'checkbox', 'checkbox-group'].includes('${col.componentType}')) {\n`;
      sb += `      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);\n`;
      sb += `    } else {\n`;
      sb += `      ${col.columnName}Options.value = data || [];\n`;
      sb += `    }\n`;
      sb += `  });\n`;
    }
  }
  sb += `  onRefresh();\n`;
  sb += `});\n\n`;

  sb += `const onLoad = async () => {\n`;
  sb += `  if (loading.value && queryParams.pageNum !== 1) return;\n`;
  sb += `  loading.value = true;\n`;
  sb += `  if (queryParams.pageNum === 1) {\n`;
  sb += `    dataList.value = [];\n`;
  sb += `    refreshing.value = false;\n`;
  sb += `  }\n`;
  sb += `  try {\n`;
  sb += `    const res = await request({ url: \`/lowCode/data/\${tableName}/list\`, method: 'get', params: queryParams });\n`;


  sb += `    if (res.code === 200) {\n`;
  sb += `      dataList.value.push(...res.rows);\n`;
  if (table.isWorkflowEnabled === '1') {
    sb += `      if (dataList.value.length >= res.total) finished.value = true;\n`;
  } else {
    sb += `      if (dataList.value.length >= (res.total || 0)) finished.value = true;\n`;
  }
  sb += `      queryParams.pageNum++;\n`;
  sb += `    }\n`;

  sb += `  } finally {\n`;
  sb += `    loading.value = false;\n`;
  sb += `  }\n`;
  sb += `};\n\n`;


  sb += `const onSearch = () => {\n`;
  sb += `  onRefresh();\n`;
  sb += `};\n\n`;

  sb += `const onRefresh = () => {\n`;
  sb += `  Object.keys(ticketMap).forEach(key => delete ticketMap[key]);\n`;
  sb += `  queryParams.pageNum = 1;\n`;
  sb += `  finished.value = false;\n`;
  sb += `  loading.value = true;\n`;
  sb += `  onLoad();\n`;
  sb += `};\n\n`;





  sb += `const handleAdd = () => {\n`;
  sb += `  currentId.value = null;\n`;
  sb += `  formMode.value = 'add';\n`;
  sb += `  showDetail.value = true;\n`;
  sb += `};\n\n`;

  sb += `const handleView = (item) => {\n`;
  sb += `  currentId.value = item.id;\n`;
  sb += `  formMode.value = 'view';\n`;
  sb += `  showDetail.value = true;\n`;
  sb += `};\n\n`;

  sb += `const handleUpdate = (item) => {\n`;
  sb += `  currentId.value = item.id;\n`;
  sb += `  formMode.value = 'edit';\n`;
  sb += `  showDetail.value = true;\n`;
  sb += `};\n\n`;

  sb += `const handleDelete = (item) => {\n`;
  sb += `  confirmMsg.value = '确定要删除该数据吗？';\n`;
  sb += `  confirmAction.value = async () => {\n`;
  sb += `    const res = await request({ url: \`/lowCode/data/\${tableName}/\${item.id}\`, method: 'delete' });\n`;
  sb += `    if (res.code === 200) {\n`;
  sb += `      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);\n`;
  sb += `      if (success) success('删除成功');\n`;
  sb += `      onRefresh();\n`;
  sb += `    }\n`;
  sb += `  };\n`;
  sb += `  confirmVisible.value = true;\n`;
  sb += `};\n\n`;



  if (table.isWorkflowEnabled === '1') {
    sb += `const handleSubmit = (item) => {\n`;
    sb += `  confirmMsg.value = '确认提交审核吗？';\n`;
    sb += `  confirmAction.value = async () => {\n`;
    sb += `    const res = await request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: ${table.id}, recordId: item.id } });\n`;
    sb += `    if (res.code === 200) {\n`;
    sb += `      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);\n`;
    sb += `      if (success) success('提交成功');\n`;
    sb += `      onRefresh();\n`;
    sb += `    }\n`;
    sb += `  };\n`;
    sb += `  confirmVisible.value = true;\n`;
    sb += `};\n\n`;
  }

  sb += `const onConfirmAction = () => {\n`;
  sb += `  if (confirmAction.value) confirmAction.value();\n`;
  sb += `};\n\n`;



  sb += `const handleSuccess = () => {\n`;
  sb += `  showDetail.value = false;\n`;
  sb += `  onRefresh();\n`;
  sb += `};\n\n`;

  sb += `const getFormPath = () => {\n`;
  sb += `  const path = \`/dynamic/\${tableName}/form\`;\n`;
  sb += `  const appId = sessionStorage.getItem('App-Id');\n`;
  sb += `  const base = appId ? \`/app/\${appId}\` : '/main';\n`;
  sb += `  return \`\${base}/mobile\${path}\`;\n`;
  sb += `};\n\n`;
  sb += `const getLabel = (options, value) => {\n`;
  sb += `  if (!options || !Array.isArray(options)) return value;\n`;
  sb += `  const item = options.find(o => String(o.id) === String(value));\n`;
  sb += `  return item ? item.name : value;\n`;
  sb += `};\n\n`;

  sb += `const ticketMap = reactive({});\n`;
  sb += `const getLcFileTicket = (id) => request({ url: '/lowCode/file/ticket/' + id, method: 'get' });\n\n`;

  sb += `const getPreviewUrl = (file) => {\n`;
  sb += `  if (!file) return '';\n`;
  sb += `  const id = file.id || (typeof file === 'string' ? file : null);\n`;
  sb += `  if (id && ticketMap[id] && ticketMap[id].includes('ticket=')) return ticketMap[id];\n\n`;
  sb += `  if (file.url && file.url.startsWith('http')) return file.url;\n`;
  sb += `  let url = file.url || (id ? \`/lowCode/file/preview/\${id}\` : '');\n`;
  sb += `  if (url.startsWith('/')) {\n`;
  sb += `    url = (import.meta.env.VITE_APP_BASE_API || '') + url;\n`;
  sb += `  }\n\n`;
  sb += `  if (id && !ticketMap[id]) {\n`;
  sb += `    ticketMap[id] = url;\n`;
  sb += `    getLcFileTicket(id).then(res => {\n`;
  sb += `      if (res.code === 200 && res.data) {\n`;
  sb += `        ticketMap[id] = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + res.data;\n`;
  sb += `      }\n`;
  sb += `    }).catch(() => {});\n`;
  sb += `  }\n`;
  sb += `  return url;\n`;
  sb += `};\n\n`;

  sb += `const parseFiles = (val) => {\n`;
  sb += `  if (!val) return [];\n`;
  sb += `  let list = [];\n`;
  sb += `  if (typeof val === 'string') {\n`;
  sb += `    if (val.startsWith('[')) {\n`;
  sb += `      try { list = JSON.parse(val); } catch (e) { list = []; }\n`;
  sb += `    } else {\n`;
  sb += `      list = val.split(',').filter(Boolean).map(i => ({ id: i }));\n`;
  sb += `    }\n`;
  sb += `  } else {\n`;
  sb += `    list = Array.isArray(val) ? val : [val];\n`;
  sb += `  }\n`;
  sb += `  return list.map(i => (typeof i === 'object' ? i : { id: i }));\n`;
  sb += `};\n\n`;

  sb += `</script>\n\n`;
  sb += `<style scoped>\n`;
  sb += `.mobile-list-container {\n`;
  sb += `  min-height: 100vh;\n`;
  sb += `  background: #f7f8fa;\n`;
  sb += `  padding-bottom: 80px;\n`;
  sb += `}\n`;
  sb += `.list-item {\n`;
  sb += `  margin-bottom: 8px;\n`;
  sb += `}\n`;
  sb += `.custom-title {\n`;
  sb += `  font-weight: 500;\n`;
  sb += `  font-size: 16px;\n`;
  sb += `}\n`;
  sb += `.custom-label {\n`;
  sb += `  color: #969799;\n`;
  sb += `  font-size: 13px;\n`;
  sb += `  margin-top: 4px;\n`;
  sb += `}\n`;
  sb += `.list-item :deep(.van-cell__value) {\n`;
  sb += `  display: flex;\n`;
  sb += `  flex-direction: column;\n`;
  sb += `  justify-content: flex-end;\n`;
  sb += `  min-width: 140px;\n`;
  sb += `}\n`;
  sb += `.item-ops {\n`;
  sb += `  display: flex;\n`;
  sb += `  justify-content: flex-end;\n`;
  sb += `  gap: 8px;\n`;
  sb += `}\n`;
  sb += `.add-btn {\n`;
  sb += `  position: fixed !important;\n`;
  sb += `  right: 20px !important;\n`;
  sb += `  left: auto !important;\n`;
  sb += `  bottom: 100px !important;\n`;
  sb += `  width: 56px !important;\n`;
  sb += `  height: 56px !important;\n`;
  sb += `  border-radius: 50% !important;\n`;
  sb += `  padding: 0 !important;\n`;
  sb += `  background: linear-gradient(135deg, #1989fa, #0570e1) !important;\n`;
  sb += `  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.4) !important;\n`;
  sb += `  border: none !important;\n`;
  sb += `  display: flex !important;\n`;
  sb += `  align-items: center !important;\n`;
  sb += `  justify-content: center !important;\n`;
  sb += `  z-index: 2000 !important;\n`;
  sb += `  cursor: pointer;\n`;
  sb += `  transition: transform 0.2s cubic-bezier(0.18, 0.89, 0.32, 1.28);\n`;
  sb += `}\n`;
  sb += `.add-btn:active {\n`;
  sb += `  transform: scale(0.9);\n`;
  sb += `  opacity: 0.9;\n`;
  sb += `}\n`;
  sb += `.add-btn :deep(.van-icon), \n`;
  sb += `.add-btn :deep(.van-button__icon) {\n`;
  sb += `  font-size: 28px !important;\n`;
  sb += `  color: #ffffff !important;\n`;
  sb += `  font-weight: bold !important;\n`;
  sb += `}\n`;
  sb += `</style>`;

  return sb;
}
