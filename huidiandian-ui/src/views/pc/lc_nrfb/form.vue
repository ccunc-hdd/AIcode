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
            <el-form-item label="内容标题" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入内容标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="副标题" prop="subtitle">
              <span v-if="isReadOnly">{{ form.subtitle }}</span>
              <el-input v-else v-model="form.subtitle" placeholder="请输入副标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="内容摘要" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入内容摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属栏目" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-radio-group v-else v-model="form.category_id">
                <el-radio v-for="item in category_idOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="内容类型" prop="content_type">
              <span v-if="isReadOnly">{{ getLabel(content_typeOptions, form.content_type) }}</span>
              <el-select v-else v-model="form.content_type" placeholder="请选择内容类型" style="width: 100%">
                <el-option v-for="item in content_typeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源" prop="source">
              <span v-if="isReadOnly">{{ form.source }}</span>
              <el-input v-else v-model="form.source" placeholder="请输入来源" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="作者" prop="author">
              <span v-if="isReadOnly">{{ form.author }}</span>
              <el-input v-else v-model="form.author" placeholder="请输入作者" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="form.is_top" active-value="1" inactive-value="0" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否推荐" prop="is_recommend">
              <el-switch v-model="form.is_recommend" active-value="1" inactive-value="0" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布日期" prop="publish_date">
              <span v-if="isReadOnly">{{ form.publish_date }}</span>
              <el-date-picker v-else v-model="form.publish_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="浏览量" prop="view_count">
              <span v-if="isReadOnly">{{ form.view_count }}</span>
              <el-input-number v-else v-model="form.view_count" placeholder="请输入浏览量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审核状态" prop="audit_state">
              <span v-if="isReadOnly">{{ getLabel(audit_stateOptions, form.audit_state) }}</span>
              <el-select v-else v-model="form.audit_state" placeholder="请选择审核状态" style="width: 100%">
                <el-option v-for="item in audit_stateOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="外链地址" prop="link_url">
              <span v-if="isReadOnly">{{ form.link_url }}</span>
              <el-input v-else v-model="form.link_url" placeholder="请输入外链地址" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="资源链接" prop="resource_url">
              <span v-if="isReadOnly">{{ form.resource_url }}</span>
              <el-input v-else v-model="form.resource_url" placeholder="请输入资源链接" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件资料" prop="attachment">
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图片" prop="cover_image">
              <image-upload v-model="form.cover_image" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="视频文件" prop="video_file">
              <video-upload v-model="form.video_file" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="音频文件" prop="audio_file">
              <audio-upload v-model="form.audio_file" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="正文内容" prop="content" class="is-vertical">
              <div v-if="isReadOnly" v-html="form.content" class="editor-content-view"></div>
              <Editor v-else v-model="form.content" :min-height="500" />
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
const modelId = ref('349110370654359552');
const tableName = ref('lc_nrfb');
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
const content_typeOptions = ref([]);
const audit_stateOptions = ref([]);

const form = reactive({
  title: undefined,
  subtitle: undefined,
  summary: undefined,
  category_id: undefined,
  content_type: undefined,
  source: undefined,
  author: undefined,
  is_top: undefined,
  is_recommend: undefined,
  publish_date: undefined,
  view_count: undefined,
  audit_state: undefined,
  link_url: undefined,
  resource_url: undefined,
  attachment: undefined,
  cover_image: undefined,
  video_file: undefined,
  audio_file: undefined,
  content: undefined,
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
  category_idOptions.value = [{"id":"通知公告","label":"通知公告","name":"通知公告"},{"id":"行业资讯","label":"行业资讯","name":"行业资讯"},{"id":"解决方案","label":"解决方案","name":"解决方案"},{"id":"产品发布","label":"产品发布","name":"产品发布"},{"id":"政策文件","label":"政策文件","name":"政策文件"},{"id":"资料下载","label":"资料下载","name":"资料下载"},{"id":"学习交流","label":"学习交流","name":"学习交流"},{"id":"使用帮助","label":"使用帮助","name":"使用帮助"},{"id":"关于我们","label":"关于我们","name":"关于我们"}];
  content_typeOptions.value = [{"id":"网络课程","label":"网络课程","name":"网络课程"},{"id":"网络培训班","label":"网络培训班","name":"网络培训班"},{"id":"在线试卷","label":"在线试卷","name":"在线试卷"},{"id":"在线考场","label":"在线考场","name":"在线考场"},{"id":"图文资讯","label":"图文资讯","name":"图文资讯"},{"id":"通知公告","label":"通知公告","name":"通知公告"}];
  audit_stateOptions.value = [{"id":"待审核","label":"待审核","name":"待审核"},{"id":"审核通过","label":"审核通过","name":"审核通过"},{"id":"审核不通过","label":"审核不通过","name":"审核不通过"}];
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
/* ===== 正文富文本增强（Quill 编辑器产物）：补齐编辑器内容类样式，使字号/对齐/缩进/字体/颜色/列表/代码块等格式在只读模式下正常呈现 ===== */
.editor-content-view :deep(a) {
  color: #2d5fa8;
  text-decoration: underline;
}
.editor-content-view :deep(blockquote) {
  border-left: 4px solid #ccc;
  margin: 5px 0;
  padding-left: 16px;
}
.editor-content-view :deep(pre) {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  font-size: 13px;
  white-space: pre-wrap;
  overflow-x: auto;
}
.editor-content-view :deep(.ql-size-small) { font-size: 0.75em; }
.editor-content-view :deep(.ql-size-large) { font-size: 1.5em; }
.editor-content-view :deep(.ql-size-huge) { font-size: 2.5em; }
.editor-content-view :deep(.ql-font-serif) { font-family: Georgia, Times New Roman, serif; }
.editor-content-view :deep(.ql-font-monospace) { font-family: Monaco, Courier New, monospace; }
.editor-content-view :deep(.ql-font-songti) { font-family: "SimSun", "宋体", "Songti SC", serif; }
.editor-content-view :deep(.ql-font-fangsong) { font-family: "FangSong", "仿宋", "STFangsong", serif; }
.editor-content-view :deep(.ql-font-kaiti) { font-family: "KaiTi", "楷体", "STKaiti", serif; }
.editor-content-view :deep(.ql-font-heiti) { font-family: "SimHei", "黑体", "Heiti SC", sans-serif; }
.editor-content-view :deep(.ql-font-yahei) { font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif; }
.editor-content-view :deep(.ql-align-center) { text-align: center; }
.editor-content-view :deep(.ql-align-right) { text-align: right; }
.editor-content-view :deep(.ql-align-justify) { text-align: justify; }
/* 列表（Quill 2：ol + li[data-list]，符号由 li 内 span.ql-ui 伪元素承载） */
.editor-content-view :deep(ol),
.editor-content-view :deep(ul) {
  padding-left: 1.5em;
}
.editor-content-view :deep(li[data-list]) {
  list-style-type: none;
  padding-left: 1.5em;
  position: relative;
  counter-reset: list-1 list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9;
}
.editor-content-view :deep(li[data-list] > .ql-ui)::before {
  display: inline-block;
  margin-left: -1.5em;
  margin-right: 0.3em;
  text-align: right;
  white-space: nowrap;
  width: 1.2em;
}
.editor-content-view :deep(li[data-list="bullet"] > .ql-ui)::before { content: '\2022'; }
.editor-content-view :deep(li[data-list="checked"] > .ql-ui)::before { content: '\2611'; }
.editor-content-view :deep(li[data-list="unchecked"] > .ql-ui)::before { content: '\2610'; }
.editor-content-view :deep(li[data-list="ordered"]) { counter-increment: list-0; }
.editor-content-view :deep(li[data-list="ordered"] > .ql-ui)::before { content: counter(list-0, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1) { counter-increment: list-1; counter-reset: list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1 > .ql-ui)::before { content: counter(list-1, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2) { counter-increment: list-2; counter-reset: list-3 list-4 list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2 > .ql-ui)::before { content: counter(list-2, lower-roman) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3) { counter-increment: list-3; counter-reset: list-4 list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3 > .ql-ui)::before { content: counter(list-3, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-4) { counter-increment: list-4; counter-reset: list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-4 > .ql-ui)::before { content: counter(list-4, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-5) { counter-increment: list-5; counter-reset: list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-5 > .ql-ui)::before { content: counter(list-5, lower-roman) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-6) { counter-increment: list-6; counter-reset: list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-6 > .ql-ui)::before { content: counter(list-6, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-7) { counter-increment: list-7; counter-reset: list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-7 > .ql-ui)::before { content: counter(list-7, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-8) { counter-increment: list-8; counter-reset: list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-8 > .ql-ui)::before { content: counter(list-8, lower-roman) '. '; }
/* 缩进（li 的 padding 规则须保持在 li[data-list] 基础规则之后，避免被基础 padding 覆盖） */
.editor-content-view :deep(.ql-indent-1) { padding-left: 3em; }
.editor-content-view :deep(.ql-indent-2) { padding-left: 6em; }
.editor-content-view :deep(.ql-indent-3) { padding-left: 9em; }
.editor-content-view :deep(.ql-indent-4) { padding-left: 12em; }
.editor-content-view :deep(.ql-indent-5) { padding-left: 15em; }
.editor-content-view :deep(.ql-indent-6) { padding-left: 18em; }
.editor-content-view :deep(.ql-indent-7) { padding-left: 21em; }
.editor-content-view :deep(.ql-indent-8) { padding-left: 24em; }
.editor-content-view :deep(li.ql-indent-1) { padding-left: 4.5em; }
.editor-content-view :deep(li.ql-indent-2) { padding-left: 7.5em; }
.editor-content-view :deep(li.ql-indent-3) { padding-left: 10.5em; }
.editor-content-view :deep(li.ql-indent-4) { padding-left: 13.5em; }
.editor-content-view :deep(li.ql-indent-5) { padding-left: 16.5em; }
.editor-content-view :deep(li.ql-indent-6) { padding-left: 19.5em; }
.editor-content-view :deep(li.ql-indent-7) { padding-left: 22.5em; }
.editor-content-view :deep(li.ql-indent-8) { padding-left: 25.5em; }
.editor-content-view :deep(.ql-color-white) { color: #fff; }
.editor-content-view :deep(.ql-color-red) { color: #e60000; }
.editor-content-view :deep(.ql-color-orange) { color: #f90; }
.editor-content-view :deep(.ql-color-yellow) { color: #ff0; }
.editor-content-view :deep(.ql-color-green) { color: #008a00; }
.editor-content-view :deep(.ql-color-blue) { color: #06c; }
.editor-content-view :deep(.ql-color-purple) { color: #93f; }
.editor-content-view :deep(.ql-bg-black) { background-color: #000; }
.editor-content-view :deep(.ql-bg-red) { background-color: #e60000; }
.editor-content-view :deep(.ql-bg-orange) { background-color: #f90; }
.editor-content-view :deep(.ql-bg-yellow) { background-color: #ff0; }
.editor-content-view :deep(.ql-bg-green) { background-color: #008a00; }
.editor-content-view :deep(.ql-bg-blue) { background-color: #06c; }
.editor-content-view :deep(.ql-bg-purple) { background-color: #93f; }
.editor-content-view :deep(.ql-video) { display: block; max-width: 100%; }
.editor-content-view :deep(.ql-video.ql-align-center) { margin: 0 auto; }
.editor-content-view :deep(.ql-video.ql-align-right) { margin: 0 0 0 auto; }
/* 代码块（Quill 2：div.ql-code-block-container 深色底） */
.editor-content-view :deep(.ql-code-block-container) {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  white-space: pre-wrap;
  overflow-x: auto;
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