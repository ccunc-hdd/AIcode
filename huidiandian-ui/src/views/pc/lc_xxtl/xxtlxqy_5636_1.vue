<template>
  <Teleport to="head">
    <title>学习讨论详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="学习讨论,在线学习,课程讨论">
    <meta name="description" content="学习讨论详情页用于查看和维护学习讨论的完整信息，包括基本信息、讨论内容、互动与状态等。">
  </Teleport>

  <div class="app-container">
    <!-- LC_DYNAMIC_START: form_lc_xxtl -->
    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
             data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="学习讨论详情表单">
      <el-collapse v-model="activeNames">
        <!-- 基本信息分组 -->
        <el-collapse-item name="1">
          <template #title>
            <div class="group-title">
              <el-icon><User /></el-icon>
              <span>基本信息</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="讨论主题" prop="title">
                <el-input v-model="form.title" placeholder="请输入讨论主题" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: tree_lc_xxtl_category_id -->
              <el-form-item label="讨论类型" prop="category_id"
                data-lc-type="tree" data-lc-category-type="lc_xxtl_category_id" data-lc-desc="讨论类型分类树">
                <el-tree-select
                  v-model="form.category_id"
                  :data="categoryTreeData"
                  :props="categoryTreeProps"
                  check-strictly
                  :render-after-expand="false"
                  placeholder="请选择讨论类型"
                  style="width: 100%"
                />
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="24">
              <el-form-item label="内容摘要" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入内容摘要" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="发布时间" prop="publish_date">
                <el-date-picker v-model="form.publish_date" type="datetime" placeholder="选择发布时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="排序号" prop="sort_no">
                <el-input-number v-model="form.sort_no" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否匿名" prop="is_anonymous">
                <el-switch v-model="form.is_anonymous" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="允许回复" prop="allow_reply">
                <el-switch v-model="form.allow_reply" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-collapse-item>

        <!-- 讨论内容分组 -->
        <el-collapse-item name="2">
          <template #title>
            <div class="group-title">
              <el-icon><ChatDotRound /></el-icon>
              <span>讨论内容</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="讨论内容" prop="content">
                <Editor v-model="form.content" :height="600" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="附件" prop="attachment">
                <FileUpload v-model="form.attachment" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-collapse-item>

        <!-- 互动与状态分组 -->
        <el-collapse-item name="3">
          <template #title>
            <div class="group-title">
              <el-icon><Star /></el-icon>
              <span>互动与状态</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="点赞数" prop="like_count">
                <el-input-number v-model="form.like_count" :disabled="true" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="回复数" prop="reply_count">
                <el-input-number v-model="form.reply_count" :disabled="true" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="浏览数" prop="view_count">
                <el-input-number v-model="form.view_count" :disabled="true" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否置顶" prop="is_top">
                <el-switch v-model="form.is_top" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否精华" prop="is_elite">
                <el-switch v-model="form.is_elite" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="审核状态" prop="audit_state">
                <el-select v-model="form.audit_state" placeholder="请选择审核状态" style="width: 100%">
                  <el-option v-for="item in auditStateOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </el-collapse-item>
      </el-collapse>

      <!-- 底部按钮 -->
      <div class="footer-buttons">
        <el-button type="primary" @click="submitForm">提交</el-button>
        <el-button type="success" @click="approve">审核通过</el-button>
        <el-button type="danger" @click="reject">审核不通过</el-button>
        <el-button type="warning" @click="toggleTop">{{ form.is_top === 1 ? '取消置顶' : '置顶' }}</el-button>
        <el-button type="warning" @click="toggleElite">{{ form.is_elite === 1 ? '取消精华' : '设为精华' }}</el-button>
        <el-button @click="goBack">返回</el-button>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { User, ChatDotRound, Star } from '@element-plus/icons-vue';
import request from '@/utils/request';
import Editor from '@/components/Editor';
import FileUpload from '@/components/FileUpload';

const route = useRoute();
const router = useRouter();
const formRef = ref(null);
const activeNames = ref(['1', '2', '3']);
const categoryTreeData = ref([]);
const categoryTreeProps = { label: 'name', value: 'id', children: 'children' };
const auditStateOptions = [
  { label: '待审核', value: 0 },
  { label: '审核通过', value: 1 },
  { label: '审核不通过', value: 2 },
];

const form = ref({
  id: null,
  title: '如何高效学习Vue3组合式API？',
  summary: '分享一些Vue3组合式API的学习心得和实用技巧。',
  category_id: 101,
  attachment: [],
  sort_no: 1,
  content: '<p>这是一段<strong>富文本</strong>讨论内容，包含图片、表格等。</p>',
  publish_date: '2026-08-20 10:00:00',
  is_top: 1,
  is_elite: 1,
  is_anonymous: 0,
  allow_reply: 1,
  like_count: 128,
  reply_count: 32,
  view_count: 1024,
  audit_state: 1
});

const rules = {
  title: [{ required: true, message: '请输入讨论主题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择讨论类型', trigger: 'change' }],
};

const getDetail = async () => {
  const id = route.query.id;
  if (!id) return;
  try {
    const res = await request({ url: `/lowCode/data/lc_xxtl/${id}`, method: 'get' });
    if (res.code === 200) {
      form.value = res.data;
    }
  } catch (error) {
    console.error('加载详情失败', error);
  }
};

const loadCategoryTree = async () => {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get' });
    if (res.code === 200) {
      categoryTreeData.value = res.data;
    }
  } catch (error) {
    console.error('加载分类树失败', error);
  }
};

const submitForm = async () => {
  try {
    await formRef.value.validate();
    const res = await request({ url: '/lowCode/data/lc_xxtl', method: 'put', data: form.value });
    if (res.code === 200) {
      ElMessage.success('保存成功');
      getDetail();
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (error) {
    console.error('提交失败', error);
  }
};

const approve = async () => {
  form.value.audit_state = 1;
  await submitForm();
};

const reject = async () => {
  form.value.audit_state = 2;
  await submitForm();
};

const toggleTop = async () => {
  form.value.is_top = form.value.is_top === 1 ? 0 : 1;
  await submitForm();
};

const toggleElite = async () => {
  form.value.is_elite = form.value.is_elite === 1 ? 0 : 1;
  await submitForm();
};

const goBack = () => {
  router.back();
};

onMounted(() => {
  loadCategoryTree();
  getDetail();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  background-color: #f5f7fa;
  padding: 8px 12px;
  border-radius: 4px;
  font-weight: 600;
}

.footer-buttons {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}
</style>