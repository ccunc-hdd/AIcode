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
            <el-form-item label="新闻标题" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入新闻标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="新闻分类" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择新闻分类" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件" prop="attachment">
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_xwzx')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="新闻编号" prop="news_code">
              <span v-if="isReadOnly">{{ form.news_code }}</span>
              <el-input v-else v-model="form.news_code" placeholder="请输入新闻编号" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图" prop="cover_image">
              <image-upload v-model="form.cover_image" :action="getUploadAction('lc_xwzx')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源" prop="news_source">
              <span v-if="isReadOnly">{{ form.news_source }}</span>
              <el-input v-else v-model="form.news_source" placeholder="请输入来源" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="作者" prop="news_author">
              <span v-if="isReadOnly">{{ form.news_author }}</span>
              <el-input v-else v-model="form.news_author" placeholder="请输入作者" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布日期" prop="publish_date">
              <span v-if="isReadOnly">{{ form.publish_date }}</span>
              <el-date-picker v-else v-model="form.publish_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="form.is_top" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否推荐" prop="is_recommend">
              <el-switch v-model="form.is_recommend" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否轮播" prop="is_carousel">
              <el-switch v-model="form.is_carousel" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="轮播图" prop="carousel_image">
              <image-upload v-model="form.carousel_image" :action="getUploadAction('lc_xwzx')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否发布" prop="is_publish">
              <el-switch v-model="form.is_publish" :disabled="isReadOnly" />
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
          <el-col :span="24">
            <el-form-item label="视频" prop="news_video">
              <audio-upload v-model="form.news_video" :action="getUploadAction('lc_xwzx')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签" prop="news_label">
              <span v-if="isReadOnly">{{ form.news_label }}</span>
              <el-input v-else v-model="form.news_label" placeholder="请输入标签" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所在城市" prop="news_city">
              <city-select v-model="form.news_city" placeholder="请选择所在城市" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_no">
              <span v-if="isReadOnly">{{ form.sort_no }}</span>
              <el-input-number v-else v-model="form.sort_no" placeholder="请输入排序号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="浏览数" prop="view_count">
              <span v-if="isReadOnly">{{ form.view_count }}</span>
              <el-input-number v-else v-model="form.view_count" placeholder="请输入浏览数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="点赞数" prop="like_count">
              <span v-if="isReadOnly">{{ form.like_count }}</span>
              <el-input-number v-else v-model="form.like_count" placeholder="请输入点赞数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="评论数" prop="comment_count">
              <span v-if="isReadOnly">{{ form.comment_count }}</span>
              <el-input-number v-else v-model="form.comment_count" placeholder="请输入评论数" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="内容" prop="news_content" class="is-vertical">
              <div v-if="isReadOnly" v-html="form.news_content" class="editor-content-view"></div>
              <Editor v-else v-model="form.news_content" :min-height="500" />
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
const modelId = ref('349147784437436416');
const tableName = ref('lc_xwzx');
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
const audit_stateOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  category_id: undefined,
  attachment: undefined,
  news_code: undefined,
  cover_image: undefined,
  news_source: undefined,
  news_author: undefined,
  publish_date: undefined,
  is_top: undefined,
  is_recommend: undefined,
  is_carousel: undefined,
  carousel_image: undefined,
  is_publish: undefined,
  audit_state: undefined,
  news_video: undefined,
  news_label: undefined,
  news_city: undefined,
  sort_no: undefined,
  view_count: undefined,
  like_count: undefined,
  comment_count: undefined,
  news_content: undefined,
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
  metadataStore.getCategoryTree('lc_xwzx_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('cascader')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xwzx_audit_state', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      audit_stateOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      audit_stateOptions.value = data || [];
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
      if (row.carousel_image && typeof row.carousel_image === 'string') {
        try { row.carousel_image = safeJsonParse(row.carousel_image); } catch (e) { row.carousel_image = []; }
      } else if (!row.carousel_image) {
        row.carousel_image = [];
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
        if (Array.isArray(postData.carousel_image)) {
          postData.carousel_image = JSON.stringify(postData.carousel_image);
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