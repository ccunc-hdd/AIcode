<template>
  <Teleport to="head">
    <title>课程章节详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="课程章节,在线学习,课程管理,章节内容">
    <meta name="description" content="课程章节详情页，用于维护课程章节的章节大纲结构，包括基本信息、学习内容、章节内容编辑和发布设置。">
  </Teleport>
  <div class="chapter-detail-container">
    <div class="toolbar">
      <el-button type="primary" icon="el-icon-back" @click="handleBack" :loading="loading">返回</el-button>
      <div class="spacer"></div>
      <el-button type="success" icon="el-icon-check" @click="handleSave(false)" :loading="loading">保存</el-button>
      <el-button type="warning" icon="el-icon-edit" @click="handleSave(false)" :loading="loading">提交</el-button>
      <el-button type="danger" icon="el-icon-upload" @click="handlePublish" :loading="loading">发布</el-button>
    </div>

    <!-- LC_DYNAMIC_START: form_lc_zj -->
    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
             data-lc-type="form" data-lc-table="lc_zj" data-lc-desc="课程章节详情表单" class="chapter-form">
      <el-card class="section-card" shadow="never">
        <template #header>
          <div class="section-header">
            <i class="fa fa-info-circle"></i>
            <span>章节基本信息</span>
          </div>
        </template>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="章节标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入章节标题" />
            </el-form-item>
            <el-form-item label="章节编码" prop="code">
              <el-input v-model="form.code" placeholder="请输入章节编码" />
            </el-form-item>
            <el-form-item label="章节类型" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择章节类型" style="width:100%">
                <el-option v-for="item in categoryIdOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="排序号" prop="sort_num">
              <el-input-number v-model="form.sort_num" :min="0" :max="9999" />
            </el-form-item>
            <el-form-item label="是否免费" prop="is_free">
              <el-switch v-model="form.is_free" />
            </el-form-item>
            <el-form-item label="试看时长(分钟)" prop="preview_duration">
              <el-input-number v-model="form.preview_duration" :min="0" :max="1000" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="视频文件" prop="video_upload">
              <VideoUpload v-model="form.video_upload" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card class="section-card" shadow="never">
        <template #header>
          <div class="section-header">
            <i class="fa fa-book"></i>
            <span>学习内容</span>
          </div>
        </template>
        <el-form-item label="学习目标" prop="summary">
          <el-input type="textarea" :rows="4" v-model="form.summary" placeholder="请输入学习目标" />
        </el-form-item>
        <el-form-item label="学习文件" prop="attachment">
          <FileUpload v-model="form.attachment" />
        </el-form-item>
        <el-form-item label="音频文件" prop="audio_upload">
          <AudioUpload v-model="form.audio_upload" />
        </el-form-item>
        <el-form-item label="外部链接" prop="external_link">
          <el-input v-model="form.external_link" placeholder="请输入外部链接" />
        </el-form-item>
        <el-form-item label="参考资料" prop="reference">
          <FileUpload v-model="form.reference" multiple />
        </el-form-item>
      </el-card>

      <el-card class="section-card" shadow="never">
        <template #header>
          <div class="section-header">
            <i class="fa fa-file-text"></i>
            <span>章节内容</span>
          </div>
        </template>
        <el-form-item label="章节内容" prop="detail_content">
          <Editor v-model="form.detail_content" :min-height="600" style="width:100%" />
        </el-form-item>
      </el-card>

      <el-card class="section-card" shadow="never">
        <template #header>
          <div class="section-header">
            <i class="fa fa-send"></i>
            <span>发布与审核</span>
          </div>
        </template>
        <el-form-item label="发布状态" prop="publish_state">
          <el-select v-model="form.publish_state" placeholder="请选择发布状态" style="width:200px">
            <el-option v-for="item in publishStateOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-card>
    </el-form>
    <!-- LC_DYNAMIC_END -->
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import FileUpload from '@/components/FileUpload';
import AudioUpload from '@/components/AudioUpload';
import VideoUpload from '@/components/VideoUpload';
import Editor from '@/components/Editor';

const route = useRoute();
const router = useRouter();
const formRef = ref(null);
const loading = ref(false);

const categoryIdOptions = ref([
  { id: 1, name: '视频' },
  { id: 2, name: '音频' },
  { id: 3, name: '文档' },
  { id: 4, name: '图文' },
  { id: 5, name: '直播' },
  { id: 6, name: '考试' },
  { id: 7, name: '作业' },
  { id: 8, name: '讨论' }
]);

const publishStateOptions = ref([
  { id: 0, name: '草稿' },
  { id: 1, name: '已发布' },
  { id: 2, name: '已下架' }
]);

const form = reactive({
  title: '',
  code: '',
  category_id: null,
  sort_num: 0,
  is_free: false,
  preview_duration: 0,
  video_upload: '',
  summary: '',
  attachment: [],
  audio_upload: '',
  external_link: '',
  reference: [],
  publish_state: 0,
  detail_content: ''
});

const rules = {
  title: [{ required: true, message: '请输入章节标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择章节类型', trigger: 'change' }],
  publish_state: [{ required: true, message: '请选择发布状态', trigger: 'change' }]
};

const loadDetail = () => {
  form.title = '第一章：课程介绍';
  form.code = 'CH001';
  form.category_id = 1;
  form.sort_num = 1;
  form.is_free = true;
  form.preview_duration = 5;
  form.video_upload = 'https://www.w3schools.com/html/mov_bbb.mp4';
  form.summary = '通过本章节的学习，你将了解课程的基本概念和整体框架，掌握核心知识点，为后续学习打下坚实基础。';
  form.attachment = [
    { name: '课程大纲.pdf', url: 'https://example.com/files/course_outline.pdf' },
    { name: '学习指南.docx', url: 'https://example.com/files/study_guide.docx' }
  ];
  form.audio_upload = 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3';
  form.external_link = 'https://example.com/learn/chapter1';
  form.reference = [
    { name: '参考书1', url: 'https://example.com/files/ref1.pdf' },
    { name: '参考书2', url: 'https://example.com/files/ref2.pdf' }
  ];
  form.publish_state = 0;
  form.detail_content = '<h3>本章节内容</h3><p>这里是章节的详细内容，包括图文、视频讲解等。</p><ul><li>知识点1</li><li>知识点2</li></ul>';
};

const handleBack = () => {
  router.push('/course/chapter');
};

const handleSave = async (publish = false) => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch (error) {
    return;
  }
  loading.value = true;
  try {
    await new Promise(resolve => setTimeout(resolve, 500));
    if (publish) {
      form.publish_state = 1;
      ElMessage.success('发布成功');
    } else {
      ElMessage.success('保存成功');
    }
    loadDetail();
    handleBack();
  } catch (error) {
    ElMessage.error('操作失败');
  } finally {
    loading.value = false;
  }
};

const handlePublish = () => {
  handleSave(true);
};

onMounted(() => {
  document.title = '课程章节详情页 - 在线学习考试系统';
  loadDetail();
});
</script>

<style scoped>
.chapter-detail-container {
  padding: 20px;
  background: #fff;
  min-height: calc(100vh - 84px);
}

.toolbar {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}

.spacer {
  flex: 1;
}

.section-card {
  margin-bottom: 20px;
}

.section-header {
  display: flex;
  align-items: center;
  font-weight: 600;
}

.section-header i {
  margin-right: 8px;
  color: #409eff;
}

.chapter-form {
  max-width: 1200px;
  margin: 0 auto;
}

.el-input-number {
  width: 100%;
}
</style>