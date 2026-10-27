<template>
  <div class="news-detail-container">
    <!-- 顶部操作栏 -->
    <div class="action-bar">
      <div class="action-bar-left">
        <el-button type="primary" icon="el-icon-check" @click="submitSave('save')">保存</el-button>
        <el-button type="success" icon="el-icon-upload" @click="submitSave('submit')">提交审核</el-button>
        <el-button v-if="detailForm.audit_state !== passAuditId" type="warning" icon="el-icon-circle-check" @click="submitSave('approve')">审核通过</el-button>
        <el-button v-if="detailForm.audit_state !== rejectAuditId" type="danger" icon="el-icon-circle-close" @click="submitSave('reject')">审核驳回</el-button>
        <el-button v-if="!isTrue(detailForm.is_publish)" type="info" icon="el-icon-position" @click="submitSave('publish')">发布</el-button>
        <el-button v-else type="warning" icon="el-icon-remove" @click="submitSave('unpublish')">取消发布</el-button>
      </div>
      <div class="action-bar-right">
        <el-button icon="el-icon-view" @click="openPreview">预览</el-button>
        <el-button icon="el-icon-back" @click="goBack">返回</el-button>
      </div>
    </div>

    <!-- 详情表单 -->
    <el-form ref="formRef" :model="detailForm" :rules="rules" v-loading="loading" class="detail-form" label-width="120px">
      <!-- LC_DYNAMIC_START: form_lc_xwzx -->
      <div data-lc-type="form" data-lc-table="lc_xwzx" data-lc-desc="新闻资讯详情表单">
        <!-- ================= 基本信息分组 ================= -->
        <div class="section-block">
          <div class="section-header">
            <i class="fa fa-info-circle"></i>
            <span>基本信息</span>
          </div>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="新闻标题" prop="title">
                <el-input v-model="detailForm.title" placeholder="请输入新闻标题" maxlength="200" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="新闻编号" prop="news_code">
                <el-input v-model="detailForm.news_code" placeholder="请输入新闻编号" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="新闻分类" prop="category_id">
                <!-- LC_DYNAMIC_START: options_category -->
                <el-select v-model="detailForm.category_id" filterable clearable placeholder="请选择新闻分类"
                           data-lc-type="options" data-lc-desc="新闻分类选项" style="width:100%">
                  <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="来源" prop="news_source">
                <el-input v-model="detailForm.news_source" placeholder="请输入来源" @click="goToNewsList('news_source', detailForm.news_source)" class="link-input" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="作者" prop="news_author">
                <el-input v-model="detailForm.news_author" placeholder="请输入作者" @click="goToNewsList('news_author', detailForm.news_author)" class="link-input" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="所在城市" prop="news_city">
                <!-- LC_DYNAMIC_START: options_city -->
                <el-select v-model="detailForm.news_city" filterable clearable placeholder="请选择城市"
                           data-lc-type="options" data-lc-desc="所在城市选项" style="width:100%">
                  <el-option v-for="city in cityOptions" :key="city" :label="city" :value="city" />
                </el-select>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="标签" prop="news_label">
                <!-- LC_DYNAMIC_START: options_label -->
                <el-select v-model="detailForm.news_label" multiple filterable allow-create clearable placeholder="请选择标签"
                           data-lc-type="options" data-lc-desc="标签选项" style="width:100%">
                  <el-option v-for="label in labelOptions" :key="label" :label="label" :value="label" />
                </el-select>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="排序号" prop="sort_no">
                <el-input-number v-model="detailForm.sort_no" :min="0" :max="9999" controls-position="right" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- ================= 发布与审核属性分组 ================= -->
        <div class="section-block">
          <div class="section-header">
            <i class="fa fa-check-circle"></i>
            <span>发布与审核属性</span>
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="发布日期" prop="publish_date">
                <el-date-picker v-model="detailForm.publish_date" type="date" value-format="yyyy-MM-dd" placeholder="选择发布日期" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="审核状态" prop="audit_state">
                <!-- LC_DYNAMIC_START: options_audit_state -->
                <el-select v-model="detailForm.audit_state" clearable placeholder="请选择审核状态"
                           data-lc-type="options" data-lc-desc="审核状态选项" style="width:100%">
                  <el-option v-for="state in auditStateOptions" :key="state.id" :label="state.name" :value="state.id" />
                </el-select>
                <!-- LC_DYNAMIC_END -->
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否置顶" prop="is_top">
                <el-switch v-model="detailForm.is_top" active-value="1" inactive-value="0" active-text="是" inactive-text="否" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否推荐" prop="is_recommend">
                <el-switch v-model="detailForm.is_recommend" active-value="1" inactive-value="0" active-text="是" inactive-text="否" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否轮播" prop="is_carousel">
                <el-switch v-model="detailForm.is_carousel" active-value="1" inactive-value="0" active-text="是" inactive-text="否" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否发布" prop="is_publish">
                <el-switch v-model="detailForm.is_publish" active-value="1" inactive-value="0" active-text="是" inactive-text="否" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="数据审核状态" prop="audit_status">
                <el-input v-model="detailForm.audit_statusName" disabled placeholder="系统自动维护" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="创建时间" prop="create_time">
                <el-date-picker v-model="detailForm.create_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="创建时间" disabled style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="修改时间" prop="update_time">
                <el-date-picker v-model="detailForm.update_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="修改时间" disabled style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="浏览数">
                <el-input v-model="detailForm.view_count" disabled>
                  <template #append>次</template>
                </el-input>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="点赞数">
                <el-input v-model="detailForm.like_count" disabled>
                  <template #append>个</template>
                </el-input>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="评论数">
                <el-input v-model="detailForm.comment_count" disabled>
                  <template #append>条</template>
                </el-input>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- ================= 多媒体与附件分组 ================= -->
        <div class="section-block">
          <div class="section-header">
            <i class="fa fa-photo-video"></i>
            <span>多媒体与附件</span>
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="封面图" prop="cover_image">
                <ImageUpload v-model="detailForm.cover_image" :limit="1" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="轮播图" prop="carousel_image">
                <ImageUpload v-model="detailForm.carousel_image" :limit="1" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="视频" prop="news_video">
                <VideoUpload v-model="detailForm.news_video" :limit="1" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="附件" prop="attachment">
                <FileUpload v-model="detailForm.attachment" :limit="5" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- ================= 正文内容分组 ================= -->
        <div class="section-block">
          <div class="section-header">
            <i class="fa fa-file-alt"></i>
            <span>正文内容</span>
            <el-button type="text" icon="el-icon-view" class="more-btn" @click="openPreview">预览</el-button>
          </div>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="摘要" prop="summary">
                <el-input v-model="detailForm.summary" type="textarea" :rows="3" placeholder="请输入摘要" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="内容" prop="news_content">
                <Editor v-model="detailForm.news_content" :height="600" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-form>

    <!-- 预览弹窗 -->
    <el-dialog v-model="previewVisible" title="新闻资讯预览" width="80%" top="5vh" destroy-on-close @close="getDetail">
      <div class="preview-content">
        <h1>{{ detailForm.title }}</h1>
        <div class="preview-meta">
          <span>来源：{{ detailForm.news_source }}</span>
          <span>作者：{{ detailForm.news_author }}</span>
          <span>发布日期：{{ detailForm.publish_date }}</span>
          <span>分类：{{ detailForm.category_idName }}</span>
        </div>
        <div class="preview-body" v-html="detailForm.news_content"></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';
import ImageUpload from "@/components/ImageUpload";
import VideoUpload from "@/components/VideoUpload";
import FileUpload from "@/components/FileUpload";
import Editor from "@/components/Editor";

const route = useRoute();
const router = useRouter();

const formRef = ref(null);
const loading = ref(false);
const submitting = ref(false);
const previewVisible = ref(false);

// 路由携带的新闻资讯 ID（从新闻资讯管理页标题链接进入）
const newsId = route.query.id || route.params.id || '';

// ==================== 字典选项（动态加载） ====================
const categoryOptions = ref([]);
const auditStateOptions = ref([]);
const pendingAuditId = ref('');
const passAuditId = ref('');
const rejectAuditId = ref('');
const cityOptions = ref([]);
const labelOptions = ref([]);

// 新闻分类选项：来自数据字典 lc_xwzx_category_id（value=节点ID）
async function loadCategoryOptions() {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_xwzx_category_id' }
  });
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data];
    const root = data.find(item => !item.parentId || item.parentId === 0);
    const children = (root && Array.isArray(root.children) ? root.children : data) || [];
    categoryOptions.value = children.map(c => ({ id: String(c.id), name: c.name }));
  }
}

// 审核状态选项：来自数据字典 lc_xwzx_audit_state（value=节点ID）
async function loadAuditStateOptions() {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_xwzx_audit_state' }
  });
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data];
    const root = data.find(item => !item.parentId || item.parentId === 0);
    const children = (root && Array.isArray(root.children) ? root.children : data) || [];
    auditStateOptions.value = children.map(c => ({ id: String(c.id), name: c.name }));
    pendingAuditId.value = auditStateOptions.value.find(o => o.name === '待审核')?.id || '';
    passAuditId.value = auditStateOptions.value.find(o => o.name === '审核通过')?.id || '';
    rejectAuditId.value = auditStateOptions.value.find(o => o.name === '审核驳回')?.id || '';
  }
}

// 所在城市选项：来自数据服务（城市基础数据动态获取）
async function loadCityOptions() {
  try {
    const res = await request({
      url: '/api/lc/data-service/xwzxxqy_city_query',
      method: 'post',
      data: {}
    });
    if (res.code === 200 && Array.isArray(res.data)) {
      cityOptions.value = res.data.map(item => item.city_name).filter(Boolean);
    }
  } catch (e) {
    cityOptions.value = [];
  }
}

// 标签选项：来自数据服务（从既有新闻资讯标签去重提取），支持新建
async function loadLabelOptions() {
  try {
    const res = await request({
      url: '/api/lc/data-service/xwzxxqy_label_query',
      method: 'post',
      data: {}
    });
    if (res.code === 200 && Array.isArray(res.data)) {
      labelOptions.value = res.data.map(item => item.label_name).filter(Boolean);
    }
  } catch (e) {
    labelOptions.value = [];
  }
}

// ==================== 表单对象 ====================
const detailForm = reactive({
  id: '',
  title: '',
  news_code: '',
  category_id: '',
  category_idName: '',
  news_source: '',
  news_author: '',
  news_city: '',
  news_label: [],
  sort_no: 1,
  publish_date: '',
  is_top: '0',
  is_recommend: '0',
  is_carousel: '0',
  is_publish: '0',
  audit_state: '',
  audit_stateName: '',
  audit_status: '',
  audit_statusName: '',
  create_time: '',
  update_time: '',
  view_count: 0,
  like_count: 0,
  comment_count: 0,
  cover_image: '',
  carousel_image: '',
  news_video: '',
  attachment: '',
  summary: '',
  news_content: ''
});

// ==================== 校验规则 ====================
const rules = {
  title: [
    { required: true, message: '请输入新闻标题', trigger: 'blur' },
    { min: 2, max: 200, message: '长度在 2 到 200 个字符', trigger: 'blur' }
  ],
  news_code: [
    { required: true, message: '请输入新闻编号', trigger: 'blur' }
  ],
  category_id: [
    { required: true, message: '请选择新闻分类', trigger: 'change' }
  ],
  publish_date: [
    { required: true, message: '请选择发布日期', trigger: 'change' }
  ]
};

// ==================== 布尔兼容判断 ====================
function isTrue(val) {
  return val === true || val === 1 || val === '1';
}

// ==================== 详情加载 ====================
const getDetail = async () => {
  if (!newsId) {
    ElMessage.warning('未获取到新闻资讯ID');
    return;
  }
  loading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/xwzxxqy_detail_query',
      method: 'post',
      data: { id: newsId }
    });
    if (res.code === 200) {
      const row = Array.isArray(res.data) ? (res.data[0] || {}) : (res.data || {});
      // 标签多选：逗号分隔字符串 <-> 数组
      let labelArr = [];
      if (row.news_label) {
        if (Array.isArray(row.news_label)) {
          labelArr = row.news_label.slice();
        } else {
          labelArr = String(row.news_label).split(',').filter(Boolean);
        }
      }
      Object.assign(detailForm, row, {
        news_label: labelArr,
        category_id: row.category_id != null ? String(row.category_id) : '',
        audit_state: row.audit_state != null ? String(row.audit_state) : '',
        audit_status: row.audit_status != null ? String(row.audit_status) : '',
        is_top: row.is_top != null ? String(row.is_top) : '0',
        is_recommend: row.is_recommend != null ? String(row.is_recommend) : '0',
        is_carousel: row.is_carousel != null ? String(row.is_carousel) : '0',
        is_publish: row.is_publish != null ? String(row.is_publish) : '0'
      });
    } else {
      ElMessage.error(res.msg || '加载详情失败');
    }
  } catch (e) {
    ElMessage.error('加载详情失败');
  } finally {
    loading.value = false;
  }
};

// ==================== 保存/审核/发布 ====================
const submitSave = async (actionType) => {
  if (!newsId) {
    ElMessage.warning('未获取到新闻资讯ID');
    return;
  }
  if (!detailForm.title) {
    ElMessage.warning('请先填写新闻标题');
    return;
  }
  if (actionType === 'save') {
    await formRef.value.validate();
  }

  submitting.value = true;
  try {
    if (actionType === 'save') {
      // 保存：通用 CRUD 更新主表
      const postData = reactive({ ...detailForm });
      postData.news_label = Array.isArray(postData.news_label) ? postData.news_label.join(',') : postData.news_label;
      delete postData.category_idName;
      delete postData.audit_stateName;
      delete postData.audit_statusName;
      delete postData.create_time;
      delete postData.update_time;
      delete postData.id;
      const res = await request({
        url: `/lowCode/data/lc_xwzx/${newsId}`,
        method: 'put',
        data: postData
      });
      if (res.code === 200) {
        ElMessage.success('保存成功');
      } else {
        ElMessage.error(res.msg || '保存失败');
      }
    } else {
      // 提交审核/审核通过/审核驳回/发布/取消发布：数据处理类数据服务
      const params = { id: newsId };
      switch (actionType) {
        case 'submit':
          params.audit_state = pendingAuditId.value;
          params.audit_status = pendingAuditId.value;
          break;
        case 'approve':
          params.audit_state = passAuditId.value;
          params.audit_status = passAuditId.value;
          break;
        case 'reject':
          params.audit_state = rejectAuditId.value;
          params.audit_status = rejectAuditId.value;
          break;
        case 'publish':
          params.is_publish = '1';
          break;
        case 'unpublish':
          params.is_publish = '0';
          break;
        default:
          break;
      }
      const res = await request({
        url: '/api/lc/data-service/xwzxxqy_audit_publish',
        method: 'post',
        data: params
      });
      if (res.code === 200) {
        const msgMap = {
          submit: '提交审核成功',
          approve: '审核通过',
          reject: '审核驳回',
          publish: '发布成功',
          unpublish: '取消发布成功'
        };
        ElMessage.success(msgMap[actionType] || '操作成功');
      } else {
        ElMessage.error(res.msg || '操作失败');
      }
    }
  } catch (e) {
    ElMessage.error('操作失败，请检查表单必填项');
  } finally {
    submitting.value = false;
    await getDetail(); // 刷新详情
  }
};

// ==================== 返回/跳转 ====================
const goBack = () => {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push('/dynamic/lc_xwzx/xwzxgl_1676_0');
  }
};

const goToNewsList = (field, value) => {
  if (!value) return;
  // 跳转到新闻资讯管理页并按来源/作者条件查询
  router.push({
    path: '/dynamic/lc_xwzx/xwzxgl_1676_0',
    query: { [field]: value }
  });
};

const openPreview = () => {
  previewVisible.value = true;
};

// ==================== SEO 动态设置 ====================
const setSeoMeta = () => {
  document.title = '新闻资讯详情页 - 在线学习考试系统';
  let keywordsMeta = document.querySelector('meta[name="keywords"]');
  if (!keywordsMeta) {
    keywordsMeta = document.createElement('meta');
    keywordsMeta.setAttribute('name', 'keywords');
    document.head.appendChild(keywordsMeta);
  }
  keywordsMeta.setAttribute('content', '新闻资讯,内容发布,在线学习考试系统');
  let descMeta = document.querySelector('meta[name="description"]');
  if (!descMeta) {
    descMeta = document.createElement('meta');
    descMeta.setAttribute('name', 'description');
    document.head.appendChild(descMeta);
  }
  descMeta.setAttribute('content', '新闻资讯详情页，用于编辑新闻资讯的完整字段信息，包括基本信息、发布与审核属性、多媒体与附件、正文内容等，实现在线学习考试系统门户网站新闻内容集中维护。');
};

onMounted(() => {
  setSeoMeta();
  loadCategoryOptions();
  loadAuditStateOptions();
  loadCityOptions();
  loadLabelOptions();
  getDetail();
});
</script>

<style scoped>
.news-detail-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
}

.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 12px 16px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.action-bar-left,
.action-bar-right {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.detail-form {
  background: #fff;
  border-radius: 6px;
  padding: 0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.section-block {
  margin-bottom: 0;
  border-bottom: 1px solid #f0f0f0;
  padding: 16px 20px;
}

.section-block:last-child {
  border-bottom: none;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  padding: 8px 12px;
  background: linear-gradient(90deg, #e8f4fd 0%, #f9fbfd 100%);
  border-left: 4px solid #409eff;
  border-radius: 4px;
  font-weight: 600;
  color: #303133;
  font-size: 15px;
}

.section-header i {
  color: #409eff;
  font-size: 16px;
}

.section-header .more-btn {
  margin-left: auto;
  font-weight: 400;
}

.link-input :deep(.el-input__inner) {
  cursor: pointer;
  color: #409eff;
}

.link-input :deep(.el-input__inner):hover {
  text-decoration: underline;
}

.preview-content {
  padding: 20px;
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

.preview-content h1 {
  font-size: 28px;
  margin-bottom: 16px;
  color: #303133;
  text-align: center;
}

.preview-meta {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-bottom: 20px;
  color: #909399;
  font-size: 14px;
  border-bottom: 1px solid #e4e7ed;
  padding-bottom: 12px;
}

.preview-body {
  line-height: 1.8;
  color: #303133;
  font-size: 15px;
}

.preview-body :deep(img) {
  max-width: 100%;
  height: auto;
}

/* 内部滚动条细化 */
.preview-content::-webkit-scrollbar {
  width: 6px;
}

.preview-content::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}
</style>