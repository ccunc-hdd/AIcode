import { UPLOAD_COMPONENTS, isSelectType, DATE_FORMAT_COMPONENTS } from '../config';
import { mapToVantTag } from '../mapping/mobile-vant';

function genTemplate(table, columns) {
  const formItems = columns
    .filter(col => col.columnCategory === "business")
    .map(col => `        ${mapToVantTag(col, table.tableName, table.id)}`)
    .join('\n');

  return `<template>
  <div class="mobile-form-container">
    <van-nav-bar :title="modeText" left-arrow @click-left="onBack" />
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" style="min-height: calc(100vh - 46px);">
      <van-form @submit="onSubmit" class="custom-form">
      <van-cell-group inset class="form-group">
${formItems}
      </van-cell-group>
      <div style="margin: 16px;" v-if="!isReadOnly">
        <van-button round block type="primary" native-type="submit" :loading="submitLoading">提交</van-button>
      </div>
      </van-form>
    </van-pull-refresh>
    <van-image-preview v-model:show="showPreview" :images="previewImages" />
    <van-dialog v-model:show="errorVisible" title="提示" :message="errorMsg" theme="round-button" />
  </div>
</template>`;
}

function genScript(table, columns) {
  const businessCols = columns.filter(col => col.columnCategory === "business");

  const optionsInit = businessCols
    .filter(col => isSelectType(col.componentType) || DATE_FORMAT_COMPONENTS.includes(col.componentType) || col.componentType === 'city-select')
    .map(col => {
      let code = '';
      if (isSelectType(col.componentType)) {
        code += `const ${col.columnName}Options = ref([]);\n`;
      }
      code += `const show${col.columnName}Picker = ref(false);`;
      return code;
    })
    .join('\n');

  const formFields = businessCols
    .map(col => {
      const defaultValue = ['upload', 'image-upload'].includes(col.componentType) ? '[]' : 'undefined';
      return `  ${col.columnName}: ${defaultValue},`;
    })
    .join('\n');

  const loadOptionsLogic = businessCols
    .filter(col => isSelectType(col.componentType))
    .map(col => `  promises.push(metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId).then(data => {
    ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
  }));`)
    .join('\n');

  const parseFilesLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `    const ${col.columnName}Files = parseFiles(row.${col.columnName});
    for (const f of ${col.columnName}Files) {
      if (f.id) {
        const ticketRes = await getLcFileTicket(f.id);
        if (ticketRes.code === 200) {
          f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + ticketRes.data;
          ticketMap[f.id] = f.url;
        }
      }
${['image-upload'].includes(col.componentType) ? `      f.isImage = true;\n` : ''}      f.status = 'done';
    }
    row.${col.columnName} = ${col.columnName}Files;`)
    .join('\n');

  const submitLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `    if (Array.isArray(postData.${col.columnName})) {
      postData.${col.columnName} = postData.${col.columnName}.map(f => f.id || f).filter(Boolean).join(',');
    }`)
    .join('\n');

  const watchLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `  if (Array.isArray(form.${col.columnName})) {
    form.${col.columnName}.forEach(f => {
      const id = f.id || (typeof f === 'string' ? f : null);
      if (id && newMap[id] && newMap[id].includes('ticket=') && f.url !== newMap[id]) {
        f.url = newMap[id];
      }
    });
  }`)
    .join('\n');

  return `<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as vant from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { areaList } from '@vant/area-data';

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined }
});

const router = useRouter();
const route = useRoute();
const emit = defineEmits(['success', 'cancel']);

const currentMode = computed(() => props.mode || route.query?.mode || 'add');
const currentId = computed(() => props.id || route.query?.id);
const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));
const modeText = computed(() => {
  const map = { add: '新增', edit: '修改', view: '详情', audit: '审核' };
  return map[currentMode.value] || '表单';
});

const metadataStore = useMetadataStore();
const submitLoading = ref(false);
const tableName = '${table.tableName}';
const appId = sessionStorage.getItem('App-Id');
const refreshing = ref(false);
const showPreview = ref(false);
const previewImages = ref([]);
const errorVisible = ref(false);
const errorMsg = ref('');

${optionsInit}

const form = reactive({
${formFields}
});

onMounted(() => {
  loadOptions();
  if (currentId.value && currentMode.value !== 'add') {
    loadDetail();
  }
});

const loadOptions = async () => {
  const promises = [];
${loadOptionsLogic}
  await Promise.all(promises);
};

const onRefresh = async () => {
  Object.keys(ticketMap).forEach(key => delete ticketMap[key]);
  await loadOptions();
  if (currentId.value && currentMode.value !== 'add') {
    await loadDetail();
  }
  refreshing.value = false;
  // \`showToast\` handled correctly internally by project framework
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\\s*(-?\\d{15,})(?=\\s*[,}\\]])/g, ': "$1"')
        .replace(/([\\[,]\\s*)(-?\\d{15,})(?=\\s*[,}\\]])/g, '$1"$2"');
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

const parseFiles = (val) => {
  if (!val) return [];
  let list = [];
  if (typeof val === 'string') {
    if (val.startsWith('[')) {
      try { list = safeJsonParse(val); } catch (e) { list = []; }
    } else {
      list = val.split(',').filter(Boolean).map(i => ({ id: i }));
    }
  } else {
    list = Array.isArray(val) ? val : [val];
  }
  return list.map(i => {
    const obj = typeof i === 'object' ? { ...i } : { id: i };
    if (obj.url && obj.url.includes('ticket=')) delete obj.url;
    return obj;
  });
};

const loadDetail = async () => {
  const res = await request({ url: \`/lowCode/data/\${tableName}/\${currentId.value}\`, method: 'get' });
  if (res.code === 200 && res.data) {
    const row = res.data;
${parseFilesLogic}
    Object.assign(form, row);
  }
};

const onSubmit = async () => {
  submitLoading.value = true;
  try {
    const isEdit = currentMode.value === 'edit';
    const postData = reactive({ ...form });
${submitLogic}
    const res = await request({
      url: isEdit ? \`/lowCode/data/\${tableName}/\${currentId.value}\` : \`/lowCode/data/\${tableName}\`,
      method: isEdit ? 'put' : 'post',
      data: postData
    });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('保存成功');
      emit('success');
      if (!props.mode) router.back();
    }
  } catch (error) {
    console.error(error);
    errorMsg.value = error.message || '保存失败';
    errorVisible.value = true;
  } finally {
    submitLoading.value = false;
  }
};

const onBack = () => {
  if (props.mode) emit('cancel');
  else router.back();
};

const onSelectLocation = (columnName) => {
  // 这里可以接入具体的地图选择逻辑
  vant.showToast('地图选择功能开发中...');
};

const getLabel = (options, value) => {
  if (!options || !Array.isArray(options) || value === undefined || value === null) return value;
  const findItem = (list, val) => {
    for (const item of list) {
      if (String(item.id) === String(val)) return item;
      if (item.children && item.children.length > 0) {
        const found = findItem(item.children, val);
        if (found) return found;
      }
    }
    return null;
  };
  const item = findItem(options, value);
  return item ? item.name : value;
};

const ticketMap = reactive({});
const getLcFileTicket = (id) => request({ url: '/lowCode/file/ticket/' + id, method: 'get' });

watch(ticketMap, (newMap) => {
${watchLogic}
}, { deep: true });

const onClickPreview = async (file) => {
  let url = file.url || getPreviewUrl(file);
  if (file.id) {
    const res = await getLcFileTicket(file.id);
    if (res.code === 200) {
      url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + res.data;
      file.url = url;
      ticketMap[file.id] = url;
    }
  }
  previewImages.value = [url];
  showPreview.value = true;
};

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || (typeof file === 'string' ? file : null);
  if (id && ticketMap[id] && ticketMap[id].includes('ticket=')) return ticketMap[id];

  if (file.url && file.url.startsWith('http')) return file.url;
  let url = file.url || (id ? \`/lowCode/file/preview/\${id}\` : '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }

  if (id && !ticketMap[id]) {
    ticketMap[id] = url;
    getLcFileTicket(id).then(res => {
      if (res.code === 200 && res.data) {
        ticketMap[id] = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + res.data;
      }
    }).catch(() => {});
  }
  return url;
};

const onAfterRead = async (file, columnName, isImageField) => {
  const files = Array.isArray(file) ? file : [file];
  for (const f of files) {
    f.status = 'uploading';
    f.message = '上传中...';
    const formData = new FormData();
    formData.append('file', f.file);
    try {
      const res = await request({
        url: \`/lowCode/file/upload/\${tableName}\`,
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
      });
      if (res.code === 200) {
        const serverFile = res.data;
        if (serverFile.id) {
          const ticketRes = await getLcFileTicket(serverFile.id);
          if (ticketRes.code === 200) {
            serverFile.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + ticketRes.data;
            ticketMap[serverFile.id] = serverFile.url;
          }
        }
        Object.assign(f, serverFile);
        if (isImageField) {
          f.isImage = true;
        }
        f.status = 'done';
      } else {
        f.status = 'failed';
        f.message = res.msg || '上传失败';
      }
    } catch (error) {
      f.status = 'failed';
      f.message = '上传出错';
    }
  }
};
</script>`;
}

function genStyle() {
  return `<style scoped>
.mobile-form-container {
  min-height: 100vh;
  background: #f7f8fa;
}
.form-group {
  margin-top: 12px !important;
}
.mobile-file-list {
  margin-top: 10px;
}
.mobile-file-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: #f7f8fa;
  border-radius: 4px;
  margin-bottom: 6px;
}
.file-icon {
  font-size: 18px;
  color: #1989fa;
  margin-right: 8px;
}
.file-name {
  flex: 1;
  font-size: 14px;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.file-delete {
  font-size: 16px;
  color: #969799;
  margin-left: 8px;
}
</style>`;
}

export function buildMobileSfcTemplate(table, columns) {
  return [
    genTemplate(table, columns),
    genScript(table, columns),
    genStyle()
  ].join('\n\n');
}