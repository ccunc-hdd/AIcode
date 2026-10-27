<template>
  <div class="mobile-form-container">
    <van-nav-bar :title="modeText" left-arrow @click-left="onBack" />
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" style="min-height: calc(100vh - 46px);">
      <van-form @submit="onSubmit" class="custom-form">
      <van-cell-group inset class="form-group">
        <van-field v-model="form.title" label="内容标题" placeholder="请输入内容标题" :readonly="isReadOnly" />
        <van-field v-model="form.subtitle" label="副标题" placeholder="请输入副标题" :readonly="isReadOnly" />
        <van-field v-model="form.summary" label="内容摘要" type="textarea" rows="3" autosize show-word-limit maxlength="200" placeholder="请输入内容摘要" :readonly="isReadOnly" />
        <van-field
          readonly
          is-link
          label="所属栏目"
          :model-value="getLabel(category_idOptions, form.category_id)"
          placeholder="请选择所属栏目"
          @click="!isReadOnly && (showcategory_idPicker = true)"
        />
        <van-popup v-model:show="showcategory_idPicker" position="bottom" teleport="body">
          <van-picker
            :columns="category_idOptions"
            :columns-field-names="{ text: 'name', value: 'id' }"
            @confirm="(val) => { form.category_id = val.selectedValues[0]; showcategory_idPicker = false; }"
            @cancel="showcategory_idPicker = false"
          />
        </van-popup>
        <van-field
          readonly
          is-link
          label="内容类型"
          :model-value="getLabel(content_typeOptions, form.content_type)"
          placeholder="请选择内容类型"
          @click="!isReadOnly && (showcontent_typePicker = true)"
        />
        <van-popup v-model:show="showcontent_typePicker" position="bottom" teleport="body">
          <van-picker
            :columns="content_typeOptions"
            :columns-field-names="{ text: 'name', value: 'id' }"
            @confirm="(val) => { form.content_type = val.selectedValues[0]; showcontent_typePicker = false; }"
            @cancel="showcontent_typePicker = false"
          />
        </van-popup>
        <van-field v-model="form.source" label="来源" placeholder="请输入来源" :readonly="isReadOnly" />
        <van-field v-model="form.author" label="作者" placeholder="请输入作者" :readonly="isReadOnly" />
        <van-field label="是否置顶" :readonly="isReadOnly">
          <template #input>
            <van-switch v-model="form.is_top" size="20" :disabled="isReadOnly" />
          </template>
        </van-field>
        <van-field label="是否推荐" :readonly="isReadOnly">
          <template #input>
            <van-switch v-model="form.is_recommend" size="20" :disabled="isReadOnly" />
          </template>
        </van-field>
        <van-field
          readonly
          is-link
          label="发布日期"
          :model-value="form.publish_date"
          placeholder="请选择发布日期"
          @click="!isReadOnly && (showpublish_datePicker = true)"
        />
        <van-popup v-model:show="showpublish_datePicker" position="bottom" teleport="body">
          <van-date-picker
            type="date"
            title="选择日期"
            @confirm="(val) => { form.publish_date = val.selectedValues.join('-'); showpublish_datePicker = false; }"
            @cancel="showpublish_datePicker = false"
          />
        </van-popup>
        <van-field v-model="form.view_count" label="浏览量" placeholder="请输入浏览量" :readonly="isReadOnly" />
        <van-field
          readonly
          is-link
          label="审核状态"
          :model-value="getLabel(audit_stateOptions, form.audit_state)"
          placeholder="请选择审核状态"
          @click="!isReadOnly && (showaudit_statePicker = true)"
        />
        <van-popup v-model:show="showaudit_statePicker" position="bottom" teleport="body">
          <van-picker
            :columns="audit_stateOptions"
            :columns-field-names="{ text: 'name', value: 'id' }"
            @confirm="(val) => { form.audit_state = val.selectedValues[0]; showaudit_statePicker = false; }"
            @cancel="showaudit_statePicker = false"
          />
        </van-popup>
        <van-field v-model="form.link_url" label="外链地址" placeholder="请输入外链地址" :readonly="isReadOnly" />
        <van-field v-model="form.resource_url" label="资源链接" placeholder="请输入资源链接" :readonly="isReadOnly" />
        <van-field label="附件资料">
          <template #input>
            <div style="width: 100%">
              <van-uploader 
                v-model="form.attachment" 
                accept=".doc,.docx,.pdf,.xls,.xlsx,.txt,.zip"
                :disabled="isReadOnly"
                :deletable="!isReadOnly"
                multiple 
                :max-count="9" 
                :after-read="(file) => onAfterRead(file, 'attachment', false)"
                :preview-image="false"
              >
                <van-button v-if="!isReadOnly" icon="plus" type="primary" size="small" plain>上传文档</van-button>
              </van-uploader>
              <div v-if="form.attachment && form.attachment.length > 0" class="mobile-file-list">
                <div v-for="(f, idx) in form.attachment" :key="idx" class="mobile-file-item">
                  <van-icon name="description" class="file-icon" />
                  <span class="file-name">{{ f.name || '附件' + (idx+1) }}</span>
                  <van-icon v-if="!isReadOnly" name="clear" class="file-delete" @click="form.attachment.splice(idx, 1)" />
                </div>
              </div>
            </div>
          </template>
        </van-field>
        <van-field label="封面图片">
           <template #input>
             <van-uploader 
               v-model="form.cover_image" 
               accept="image/*"
               upload-icon="photograph"
               :disabled="isReadOnly"
               :deletable="!isReadOnly"
               multiple 
               :max-count="9" 
               :after-read="(file) => onAfterRead(file, 'cover_image', true)"
               @click-preview="(file) => onClickPreview(file, 'cover_image')"
               :preview-full-image="false"
             />
           </template>
         </van-field>
        <van-field label="视频文件">
           <template #input>
             <div style="width: 100%">
               <van-uploader 
                 v-model="form.video_file" 
                 accept="video/*"
                 :disabled="isReadOnly"
                 :deletable="!isReadOnly"
                 multiple 
                 :max-count="9" 
                 :after-read="(file) => onAfterRead(file, 'video_file', false)"
                 :preview-image="false"
               >
                 <van-button v-if="!isReadOnly" icon="video-o" type="primary" size="small" plain>上传视频</van-button>
               </van-uploader>
               <div v-if="form.video_file && form.video_file.length > 0" class="mobile-file-list" style="margin-top: 8px;">
                 <div v-for="(f, idx) in form.video_file" :key="idx" class="mobile-file-item" style="display: flex; flex-direction: column; gap: 8px; padding: 10px 0; border-bottom: 1px solid #f2f3f5;">
                   <div style="display: flex; align-items: center; justify-content: space-between;">
                     <div style="display: flex; align-items: center; overflow: hidden; flex: 1; margin-right: 8px;">
                       <van-icon name="video-o" style="font-size: 16px; color: #1989fa; margin-right: 6px;" />
                       <span style="font-size: 13px; color: #323233; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">{{ f.name || '视频附件' }}</span>
                     </div>
                     <van-icon v-if="!isReadOnly" name="clear" style="font-size: 16px; color: #969799;" @click="form.video_file.splice(idx, 1)" />
                   </div>
                   <video v-if="f.url" :src="f.url" controls style="width: 100%; max-height: 140px; border-radius: 4px; background: #000;" />
                 </div>
               </div>
             </div>
           </template>
         </van-field>
        <van-field label="音频文件">
           <template #input>
             <div style="width: 100%">
               <van-uploader 
                 v-model="form.audio_file" 
                 accept="audio/*"
                 :disabled="isReadOnly"
                 :deletable="!isReadOnly"
                 multiple 
                 :max-count="9" 
                 :after-read="(file) => onAfterRead(file, 'audio_file', false)"
                 :preview-image="false"
               >
                 <van-button v-if="!isReadOnly" icon="music-o" type="primary" size="small" plain>上传音频</van-button>
               </van-uploader>
               <div v-if="form.audio_file && form.audio_file.length > 0" class="mobile-file-list" style="margin-top: 8px;">
                 <div v-for="(f, idx) in form.audio_file" :key="idx" class="mobile-file-item" style="display: flex; align-items: center; justify-content: space-between; padding: 6px 0; border-bottom: 1px solid #f2f3f5;">
                   <div style="display: flex; align-items: center; flex: 1; overflow: hidden; margin-right: 8px;">
                     <van-icon name="music-o" style="font-size: 16px; color: #1989fa; margin-right: 6px;" />
                     <span style="font-size: 13px; color: #323233; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">{{ f.name || '音频附件' }}</span>
                   </div>
                   <div style="display: flex; align-items: center; gap: 6px;">
                     <audio v-if="f.url" :src="f.url" controls style="height: 30px; width: 140px;" />
                     <van-icon v-if="!isReadOnly" name="clear" style="font-size: 16px; color: #969799;" @click="form.audio_file.splice(idx, 1)" />
                   </div>
                 </div>
               </div>
             </div>
           </template>
         </van-field>
      </van-cell-group>
      <div class="form-editor-field">
          <div class="form-editor-label">正文内容</div>
          <div v-if="isReadOnly" class="editor-content-view" v-html="form.content"></div>
          <Editor v-else v-model="form.content" :min-height="200" />
        </div>
      <div style="margin: 16px;" v-if="canSubmit">
        <van-button round block type="primary" native-type="submit" :loading="submitLoading">提交</van-button>
      </div>
      </van-form>
    </van-pull-refresh>
    <van-image-preview v-model:show="showPreview" :images="previewImages" teleport="body" />
    <van-dialog v-model:show="errorVisible" title="提示" :message="errorMsg" theme="round-button" />
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as vant from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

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
const modelId = '349110370654359552';
const tableName = 'lc_nrfb';
const appId = sessionStorage.getItem('App-Id');
// 默认无权，权限加载完成后再显示提交按钮
const modelPerm = reactive({
  loaded: false,
  canView: 0,
  canAdd: 0,
  canEdit: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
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
const canSubmit = computed(() => {
  if (!modelPerm.loaded || isReadOnly.value) return false;
  if (currentMode.value === 'edit') return modelPerm.canEdit === 1;
  return modelPerm.canAdd === 1;
});
const refreshing = ref(false);
const showPreview = ref(false);
const previewImages = ref([]);
const errorVisible = ref(false);
const errorMsg = ref('');

const category_idOptions = ref([]);
const showcategory_idPicker = ref(false);
const content_typeOptions = ref([]);
const showcontent_typePicker = ref(false);
const showpublish_datePicker = ref(false);
const audit_stateOptions = ref([]);
const showaudit_statePicker = ref(false);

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
  attachment: [],
  cover_image: [],
  video_file: [],
  audio_file: [],
  content: undefined,
});

onMounted(async () => {
  await loadModelPermission();
  loadOptions();
  if (currentId.value && currentMode.value !== 'add') {
    loadDetail();
  }
});

const loadOptions = async () => {
  const promises = [];
  category_idOptions.value = [{"id":"通知公告","label":"通知公告","name":"通知公告"},{"id":"行业资讯","label":"行业资讯","name":"行业资讯"},{"id":"解决方案","label":"解决方案","name":"解决方案"},{"id":"产品发布","label":"产品发布","name":"产品发布"},{"id":"政策文件","label":"政策文件","name":"政策文件"},{"id":"资料下载","label":"资料下载","name":"资料下载"},{"id":"学习交流","label":"学习交流","name":"学习交流"},{"id":"使用帮助","label":"使用帮助","name":"使用帮助"},{"id":"关于我们","label":"关于我们","name":"关于我们"}];
  content_typeOptions.value = [{"id":"网络课程","label":"网络课程","name":"网络课程"},{"id":"网络培训班","label":"网络培训班","name":"网络培训班"},{"id":"在线试卷","label":"在线试卷","name":"在线试卷"},{"id":"在线考场","label":"在线考场","name":"在线考场"},{"id":"图文资讯","label":"图文资讯","name":"图文资讯"},{"id":"通知公告","label":"通知公告","name":"通知公告"}];
  audit_stateOptions.value = [{"id":"待审核","label":"待审核","name":"待审核"},{"id":"审核通过","label":"审核通过","name":"审核通过"},{"id":"审核不通过","label":"审核不通过","name":"审核不通过"}];
  await Promise.all(promises);
};

const onRefresh = async () => {
  await loadOptions();
  if (currentId.value && currentMode.value !== 'add') {
    await loadDetail();
  }
  refreshing.value = false;
  // `showToast` handled correctly internally by project framework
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
    return obj;
  });
};

const loadDetail = async () => {
  const res = await request({ url: `/lowCode/data/${tableName}/${currentId.value}`, method: 'get' });
  if (res.code === 200 && res.data) {
    const row = res.data;
    const attachmentFiles = parseFiles(row.attachment);
    for (const f of attachmentFiles) {
      if (f.id) {
        f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + f.id;
      }
      f.status = 'done';
    }
    row.attachment = attachmentFiles;
    const cover_imageFiles = parseFiles(row.cover_image);
    for (const f of cover_imageFiles) {
      if (f.id) {
        f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + f.id;
      }
      f.isImage = true;
      f.status = 'done';
    }
    row.cover_image = cover_imageFiles;
    const video_fileFiles = parseFiles(row.video_file);
    for (const f of video_fileFiles) {
      if (f.id && /^\d+$/.test(String(f.id))) {
        f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + f.id;
      } else if (f.id) {
        f.name = f.name || String(f.id);
      }
      f.status = 'done';
    }
    row.video_file = video_fileFiles;
    const audio_fileFiles = parseFiles(row.audio_file);
    for (const f of audio_fileFiles) {
      if (f.id && /^\d+$/.test(String(f.id))) {
        f.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + f.id;
      } else if (f.id) {
        f.name = f.name || String(f.id);
      }
      f.status = 'done';
    }
    row.audio_file = audio_fileFiles;
    Object.assign(form, row);
  }
};

const onSubmit = async () => {
  const requiredPerm = currentMode.value === 'edit' ? modelPerm.canEdit : modelPerm.canAdd;
  if (!modelPerm.loaded || requiredPerm !== 1) {
    vant.showToast(currentMode.value === 'edit' ? '没有修改权限' : '没有新增权限');
    return;
  }
  submitLoading.value = true;
  try {
    const isEdit = currentMode.value === 'edit';
    const postData = reactive({ ...form });
    if (Array.isArray(postData.attachment)) {
      postData.attachment = postData.attachment.map(f => f.id || f).filter(Boolean).join(',');
    }
    if (Array.isArray(postData.cover_image)) {
      postData.cover_image = postData.cover_image.map(f => f.id || f).filter(Boolean).join(',');
    }
    if (Array.isArray(postData.video_file)) {
      postData.video_file = postData.video_file.map(f => f.id || f).filter(Boolean).join(',');
    }
    if (Array.isArray(postData.audio_file)) {
      postData.audio_file = postData.audio_file.map(f => f.id || f).filter(Boolean).join(',');
    }
    const res = await request({
      url: isEdit ? `/lowCode/data/${tableName}/${currentId.value}` : `/lowCode/data/${tableName}`,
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

const onClickPreview = async (file) => {
  let url = file.url || getPreviewUrl(file);
  previewImages.value = [url];
  showPreview.value = true;
};

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || (typeof file === 'string' ? file : null);
  if (file.url && file.url.startsWith('http')) return file.url;
  let url = file.url || (id ? `/lowCode/file/preview?id=${id}` : '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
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
        url: `/lowCode/file/upload/${tableName}`,
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
      });
      if (res.code === 200) {
        const serverFile = res.data;
        if (serverFile.id) {
          serverFile.url = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?id=' + serverFile.id;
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
</script>

<style scoped>
.mobile-form-container {
  min-height: 100vh;
  background: #f7f8fa;
}
.form-group {
  margin-top: 12px !important;
}
/* 说明字段：分组标题（对齐电脑端分组头：左侧竖条 + 圆形图标 + 标题） */
.form-remark-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 16px 16px 0;
  padding: 10px 12px;
  background: linear-gradient(90deg, #eef3fb 0%, #f5f8fc 100%);
  border-radius: 8px;
  position: relative;
  overflow: hidden;
}
.form-remark-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: #1989fa;
}
.form-remark-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #1989fa;
  color: #fff;
  font-size: 13px;
  flex-shrink: 0;
  margin-left: 4px;
}
.form-remark-title {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}
/* 富文本字段：整行独立块（对齐电脑端：只读渲染富文本，编辑使用 Editor） */
.form-editor-field {
  margin: 12px 16px 0;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
}
.form-editor-label {
  font-size: 14px;
  color: #646566;
  margin-bottom: 8px;
  line-height: 20px;
}
.editor-content-view {
  width: 100%;
  box-sizing: border-box;
  min-height: 60px;
  font-size: 14px;
  color: #323233;
  line-height: 1.75;
  word-break: break-word;
}
.editor-content-view :deep(img) {
  max-width: 100%;
  height: auto;
}
.editor-content-view :deep(a) {
  color: #1989fa;
  text-decoration: underline;
}
.editor-content-view :deep(blockquote) {
  border-left: 4px solid #ccc;
  margin: 5px 0;
  padding-left: 16px;
}
.editor-content-view :deep(pre),
.editor-content-view :deep(.ql-code-block-container) {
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
  counter-reset: list-1 list-2 list-3;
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
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1) { counter-increment: list-1; counter-reset: list-2 list-3; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1 > .ql-ui)::before { content: counter(list-1, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2) { counter-increment: list-2; counter-reset: list-3; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2 > .ql-ui)::before { content: counter(list-2, lower-roman) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3) { counter-increment: list-3; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3 > .ql-ui)::before { content: counter(list-3, decimal) '. '; }
/* 缩进（li 的 padding 规则须保持在 li[data-list] 基础规则之后，避免被基础 padding 覆盖） */
.editor-content-view :deep(.ql-indent-1) { padding-left: 3em; }
.editor-content-view :deep(.ql-indent-2) { padding-left: 6em; }
.editor-content-view :deep(.ql-indent-3) { padding-left: 9em; }
.editor-content-view :deep(li.ql-indent-1) { padding-left: 4.5em; }
.editor-content-view :deep(li.ql-indent-2) { padding-left: 7.5em; }
.editor-content-view :deep(li.ql-indent-3) { padding-left: 10.5em; }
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
</style>