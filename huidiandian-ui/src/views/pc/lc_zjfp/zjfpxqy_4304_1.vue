<template>
  <Teleport to="head">
    <title>章节分配详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="章节分配,网络课程,学习讨论,学习笔记,在线学习">
    <meta name="description" content="章节分配详情页面，维护章节与讲师、教师或授课任务等对象之间的分配关系，管理关联学习讨论和学习笔记，支持修改提交与数据维护。">
  </Teleport>
  <div class="app-container">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <!-- 主页签：章节分配基础信息 -->
      <el-tab-pane label="章节分配基础信息" name="base" lazy>
        <!-- LC_DYNAMIC_START: form_lc_zjfp -->
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
                 data-lc-type="form" data-lc-table="lc_zjfp" data-lc-desc="章节分配基础信息表单">
          <!-- 第一分组：分配基础信息 -->
          <el-divider content-position="left">分配基础信息</el-divider>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="用户ID" prop="title">
                <el-input v-model="form.title" placeholder="请输入用户ID" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_courseId -->
              <el-form-item label="课程ID" prop="course_id"
                            data-lc-type="relate" data-lc-table="lc_kc" data-lc-desc="课程ID关联课程管理">
                <el-input v-model="form.course_id" placeholder="请输入课程ID">
                  <template #append>
                    <el-link type="primary" @click="goCourseDetail">查看</el-link>
                  </template>
                </el-input>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_chapterId -->
              <el-form-item label="章节ID" prop="chapter_id"
                            data-lc-type="relate" data-lc-table="lc_zj" data-lc-desc="章节ID关联课程章节">
                <el-input v-model="form.chapter_id" placeholder="请输入章节ID">
                  <template #append>
                    <el-link type="primary" @click="goChapterDetail">查看</el-link>
                  </template>
                </el-input>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <el-form-item label="培训班ID" prop="class_id">
                <el-input-number v-model="form.class_id" :min="0" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="分配方式" prop="assign_type">
                <el-select v-model="form.assign_type" placeholder="请选择分配方式" style="width: 100%">
                  <el-option label="系统分配" value="system" />
                  <el-option label="手动分配" value="manual" />
                  <el-option label="自动分配" value="auto" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="是否必修" prop="required_flag">
                <el-switch v-model="form.required_flag" active-text="是" inactive-text="否" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第二分组：学习时间与进度信息 -->
          <el-divider content-position="left">学习时间与进度信息</el-divider>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="开始时间" prop="start_time">
                <el-date-picker v-model="form.start_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择开始时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="结束时间" prop="end_time">
                <el-date-picker v-model="form.end_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择结束时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="上次学习时间" prop="last_study_time">
                <el-date-picker v-model="form.last_study_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择上次学习时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="章节时长(分钟)" prop="chapter_duration">
                <el-input-number v-model="form.chapter_duration" :min="0" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="已学时长(分钟)" prop="learned_duration">
                <el-input-number v-model="form.learned_duration" :min="0" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="学习进度(%)" prop="learn_progress">
                <el-input-number v-model="form.learn_progress" :min="0" :max="100" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第三分组：其他信息 -->
          <el-divider content-position="left">其他信息</el-divider>
          <el-row :gutter="20">
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: tree_lc_zjfp_category_id -->
              <el-form-item label="完成状态" prop="category_id"
                            data-lc-type="tree" data-lc-category-type="lc_zjfp_category_id" data-lc-desc="完成状态分类树">
                <el-tree-select v-model="form.category_id" :data="categoryTreeData"
                                :props="{ label: 'name', value: 'id', children: 'children' }"
                                check-strictly clearable placeholder="请选择完成状态" style="width: 100%" />
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <el-form-item label="排序号" prop="sort_no">
                <el-input-number v-model="form.sort_no" :min="0" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="摘要" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入摘要" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="附件" prop="attachment">
                <FileUpload v-model="form.attachment" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 页签2：关联学习讨论 -->
      <el-tab-pane label="关联学习讨论" name="discuss" lazy>
        <!-- LC_DYNAMIC_START: table_lc_xxtl -->
        <div class="sub-list-toolbar" data-lc-type="query" data-lc-desc="学习讨论操作区">
          <el-button type="primary" @click="handleAddDiscuss">新增讨论</el-button>
          <el-button type="warning" @click="handleEditDiscuss">修改讨论</el-button>
          <el-button type="info" @click="handleViewDiscuss">查看讨论</el-button>
          <el-button type="danger" @click="handleDeleteDiscuss">删除讨论</el-button>
        </div>
        <el-table :data="discussList" border stripe v-loading="discussLoading"
                  data-lc-type="table" data-lc-table="lc_xxtl" data-lc-desc="关联学习讨论列表"
                  @selection-change="handleDiscussSelectionChange">
          <el-table-column type="selection" width="50" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="title" label="讨论主题" min-width="180">
            <template #default="{ row }">
              <el-link type="primary" @click="goDiscussDetail(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="category_id" label="讨论类型" width="120" />
          <el-table-column prop="publish_date" label="发布时间" width="160" />
          <el-table-column prop="like_count" label="点赞数" width="100" />
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 页签3：关联学习笔记 -->
      <el-tab-pane label="关联学习笔记" name="note" lazy>
        <!-- LC_DYNAMIC_START: table_lc_xxbj -->
        <div class="sub-list-toolbar" data-lc-type="query" data-lc-desc="学习笔记操作区">
          <el-button type="primary" @click="handleAddNote">新增笔记</el-button>
          <el-button type="warning" @click="handleEditNote">修改笔记</el-button>
          <el-button type="info" @click="handleViewNote">查看笔记</el-button>
          <el-button type="danger" @click="handleDeleteNote">删除笔记</el-button>
        </div>
        <el-table :data="noteList" border stripe v-loading="noteLoading"
                  data-lc-type="table" data-lc-table="lc_xxbj" data-lc-desc="关联学习笔记列表"
                  @selection-change="handleNoteSelectionChange">
          <el-table-column type="selection" width="50" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="title" label="笔记标题" min-width="180">
            <template #default="{ row }">
              <el-link type="primary" @click="goNoteDetail(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="category_id" label="复习状态" width="120" />
          <el-table-column prop="is_public" label="是否公开" width="100">
            <template #default="{ row }">
              <el-tag :type="row.is_public ? 'success' : 'info'">{{ row.is_public ? '公开' : '私有' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="note_color" label="笔记颜色" width="120">
            <template #default="{ row }">
              <div :style="{ width: '24px', height: '24px', background: row.note_color || '#ccc', border: '1px solid #ddd' }"></div>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>
    </el-tabs>

    <!-- 底部操作按钮 -->
    <div class="footer-buttons">
      <el-button type="primary" @click="submitForm">保存</el-button>
      <el-button @click="resetForm">重置</el-button>
    </div>

    <!-- 学习讨论弹窗 -->
    <el-dialog v-model="discussDialogVisible" :title="discussDialogTitle" width="800px"
               destroy-on-close @close="handleDiscussDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xxtl -->
      <el-form ref="discussFormRef" :model="discussForm" :rules="discussRules" label-width="110px"
               data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="学习讨论维护表单">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="讨论主题" prop="title">
              <el-input v-model="discussForm.title" placeholder="请输入讨论主题" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: tree_lc_xxtl_category_id -->
            <el-form-item label="讨论类型" prop="category_id"
                          data-lc-type="tree" data-lc-category-type="lc_xxtl_category_id" data-lc-desc="讨论类型分类树">
              <el-tree-select v-model="discussForm.category_id" :data="categoryTreeData"
                              :props="{ label: 'name', value: 'id', children: 'children' }"
                              check-strictly clearable placeholder="请选择讨论类型" :disabled="discussDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布时间" prop="publish_date">
              <el-date-picker v-model="discussForm.publish_date" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择发布时间" :disabled="discussDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="点赞数" prop="like_count">
              <el-input-number v-model="discussForm.like_count" :min="0" controls-position="right" :disabled="discussDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="回复数" prop="reply_count">
              <el-input-number v-model="discussForm.reply_count" :min="0" controls-position="right" :disabled="discussDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="浏览数" prop="view_count">
              <el-input-number v-model="discussForm.view_count" :min="0" controls-position="right" :disabled="discussDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="内容摘要" prop="summary">
              <el-input v-model="discussForm.summary" type="textarea" :rows="2" placeholder="请输入内容摘要" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件" prop="attachment">
              <FileUpload v-model="discussForm.attachment" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="讨论内容" prop="content">
              <Editor v-model="discussForm.content" :min-height="200" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="discussForm.is_top" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="是否精华" prop="is_elite">
              <el-switch v-model="discussForm.is_elite" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="是否匿名" prop="is_anonymous">
              <el-switch v-model="discussForm.is_anonymous" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="允许回复" prop="allow_reply">
              <el-switch v-model="discussForm.allow_reply" :disabled="discussDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_no">
              <el-input-number v-model="discussForm.sort_no" :min="0" controls-position="right" :disabled="discussDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="discussDialogVisible = false">取消</el-button>
        <el-button v-if="discussDialogMode !== 'view'" type="primary" @click="handleDiscussSubmit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 学习笔记弹窗 -->
    <el-dialog v-model="noteDialogVisible" :title="noteDialogTitle" width="800px"
               destroy-on-close @close="handleNoteDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xxbj -->
      <el-form ref="noteFormRef" :model="noteForm" :rules="noteRules" label-width="110px"
               data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记维护表单">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="笔记标题" prop="title">
              <el-input v-model="noteForm.title" placeholder="请输入笔记标题" :disabled="noteDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: tree_lc_xxbj_category_id -->
            <el-form-item label="复习状态" prop="category_id"
                          data-lc-type="tree" data-lc-category-type="lc_xxbj_category_id" data-lc-desc="复习状态分类树">
              <el-tree-select v-model="noteForm.category_id" :data="categoryTreeData"
                              :props="{ label: 'name', value: 'id', children: 'children' }"
                              check-strictly clearable placeholder="请选择复习状态" :disabled="noteDialogMode === 'view'" style="width: 100%" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否公开" prop="is_public">
              <el-switch v-model="noteForm.is_public" :disabled="noteDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="笔记颜色" prop="note_color">
              <el-color-picker v-model="noteForm.note_color" :disabled="noteDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="笔记摘要" prop="summary">
              <el-input v-model="noteForm.summary" type="textarea" :rows="2" placeholder="请输入笔记摘要" :disabled="noteDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件上传" prop="attachment">
              <FileUpload v-model="noteForm.attachment" :disabled="noteDialogMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="详细内容" prop="note_content">
              <Editor v-model="noteForm.note_content" :min-height="200" :disabled="noteDialogMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="noteDialogVisible = false">取消</el-button>
        <el-button v-if="noteDialogMode !== 'view'" type="primary" @click="handleNoteSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileUpload from '@/components/FileUpload';
import Editor from '@/components/Editor';
import request from '@/utils/request';

const route = useRoute();
const router = useRouter();
const id = ref(route.query.id || '');

const activeTab = ref('base');
const formRef = ref(null);
const discussFormRef = ref(null);
const noteFormRef = ref(null);

// 主表表单
const form = reactive({
  title: '',
  course_id: null,
  chapter_id: null,
  class_id: null,
  assign_type: '',
  required_flag: false,
  start_time: '',
  end_time: '',
  last_study_time: '',
  chapter_duration: 0,
  learned_duration: 0,
  learn_progress: 0,
  category_id: null,
  sort_no: 0,
  summary: '',
  attachment: ''
});
const originalForm = ref({ ...form });

const rules = {
  title: [{ required: true, message: '请输入用户ID', trigger: 'blur' }],
  course_id: [{ required: true, message: '请输入课程ID', trigger: 'blur' }],
  chapter_id: [{ required: true, message: '请输入章节ID', trigger: 'blur' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }],
  start_time: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  end_time: [{ required: true, message: '请选择结束时间', trigger: 'change' }]
};

// 分类树数据
const categoryTreeData = ref([]);

// 学习讨论相关
const discussList = ref([]);
const discussLoading = ref(false);
const discussDialogVisible = ref(false);
const discussDialogMode = ref('add'); // add / edit / view
const selectedDiscussRows = ref([]);
const discussForm = reactive({
  id: null,
  title: '',
  category_id: null,
  publish_date: '',
  like_count: 0,
  reply_count: 0,
  view_count: 0,
  summary: '',
  attachment: '',
  content: '',
  is_top: false,
  is_elite: false,
  is_anonymous: false,
  allow_reply: true,
  sort_no: 0,
  audit_state: '0'
});
const discussRules = {
  title: [{ required: true, message: '请输入讨论主题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择讨论类型', trigger: 'change' }]
};

// 学习笔记相关
const noteList = ref([]);
const noteLoading = ref(false);
const noteDialogVisible = ref(false);
const noteDialogMode = ref('add'); // add / edit / view
const selectedNoteRows = ref([]);
const noteForm = reactive({
  id: null,
  title: '',
  category_id: null,
  is_public: false,
  note_color: '#409EFF',
  summary: '',
  attachment: '',
  note_content: ''
});
const noteRules = {
  title: [{ required: true, message: '请输入笔记标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择复习状态', trigger: 'change' }]
};

// 模拟数据
const mockDetail = {
  title: '1001',
  course_id: 101,
  chapter_id: 1001,
  class_id: 0,
  assign_type: 'manual',
  required_flag: true,
  start_time: '2026-08-01 08:00:00',
  end_time: '2026-08-31 23:59:59',
  last_study_time: '2026-08-20 14:30:00',
  chapter_duration: 60,
  learned_duration: 45,
  learn_progress: 75,
  category_id: 11,
  sort_no: 1,
  summary: '本章节主要讲解网络课程基础知识。',
  attachment: 'https://example.com/files/chapter-assignment.pdf'
};

const mockDiscussList = [
  { id: 1, relationId: 'zjfp_001', title: '第一章学习疑问', category_id: 21, publish_date: '2026-08-15 10:00:00', like_count: 8, reply_count: 3, view_count: 120, summary: '关于第一章的疑问', attachment: '', content: '<p>请问第一章的重点是什么？</p>', is_top: false, is_elite: true, is_anonymous: false, allow_reply: true, sort_no: 1, audit_state: '0' },
  { id: 2, relationId: 'zjfp_001', title: '分享学习心得', category_id: 22, publish_date: '2026-08-18 15:20:00', like_count: 15, reply_count: 5, view_count: 200, summary: '分享学习心得', attachment: '', content: '<p>学习心得分享</p>', is_top: false, is_elite: false, is_anonymous: false, allow_reply: true, sort_no: 2, audit_state: '0' },
  { id: 3, relationId: 'zjfp_002', title: '其他章节讨论', category_id: 23, publish_date: '2026-08-19 09:00:00', like_count: 2, reply_count: 1, view_count: 30, summary: '其他讨论', attachment: '', content: '<p>其他内容</p>', is_top: false, is_elite: false, is_anonymous: false, allow_reply: true, sort_no: 3, audit_state: '0' }
];

const mockNoteList = [
  { id: 1, relationId: 'zjfp_001', title: '第一章笔记', category_id: 31, is_public: true, note_color: '#409EFF', summary: '第一章核心概念', attachment: '', note_content: '<p>重要知识点记录</p>' },
  { id: 2, relationId: 'zjfp_001', title: '复习要点', category_id: 32, is_public: false, note_color: '#F56C6C', summary: '复习要点', attachment: '', note_content: '<p>考试重点</p>' },
  { id: 3, relationId: 'zjfp_002', title: '其他笔记', category_id: 33, is_public: true, note_color: '#67C23A', summary: '其他', attachment: '', note_content: '<p>其他内容</p>' }
];

const mockCategoryTree = [
  { id: 1, name: '完成状态分类', children: [
    { id: 11, name: '未开始', children: [] },
    { id: 12, name: '进行中', children: [] },
    { id: 13, name: '已完成', children: [] }
  ]},
  { id: 2, name: '讨论类型', children: [
    { id: 21, name: '提问', children: [] },
    { id: 22, name: '分享', children: [] },
    { id: 23, name: '答疑', children: [] }
  ]},
  { id: 3, name: '复习状态', children: [
    { id: 31, name: '未复习', children: [] },
    { id: 32, name: '复习中', children: [] },
    { id: 33, name: '已掌握', children: [] }
  ]}
];

// 加载分类树
const loadCategoryTree = async () => {
  try {
    const res = await request.get('/system/categoryTree/tree');
    if (res.code === 200) {
      categoryTreeData.value = res.data || mockCategoryTree;
    } else {
      categoryTreeData.value = mockCategoryTree;
    }
  } catch (e) {
    categoryTreeData.value = mockCategoryTree;
  }
};

// 加载主表详情
const getDetail = async () => {
  if (!id.value) {
    Object.assign(form, mockDetail);
    originalForm.value = { ...form };
    await getDiscussList();
    await getNoteList();
    return;
  }
  try {
    const res = await request.get(`/lowCode/data/lc_zjfp/${id.value}`);
    if (res.code === 200 && res.data) {
      Object.assign(form, res.data);
    } else {
      Object.assign(form, mockDetail);
    }
    originalForm.value = { ...form };
  } catch (e) {
    Object.assign(form, mockDetail);
    originalForm.value = { ...form };
  }
  await getDiscussList();
  await getNoteList();
};

// 加载关联学习讨论
const getDiscussList = async () => {
  discussLoading.value = true;
  try {
    // 模拟接口：过滤关联当前章节分配主键id的记录
    // 实际项目中可调用 /lowCode/data/lc_xxtl/list?relationId=xxx&relationField=discuss_ids
    const res = await request.get('/lowCode/data/lc_xxtl/list', {
      params: { relationId: id.value || 'zjfp_001', relationField: 'discuss_ids' }
    });
    if (res.code === 200) {
      discussList.value = res.rows || res.data || [];
    } else {
      discussList.value = mockDiscussList.filter(item => item.relationId === (id.value || 'zjfp_001'));
    }
  } catch (e) {
    discussList.value = mockDiscussList.filter(item => item.relationId === (id.value || 'zjfp_001'));
  } finally {
    discussLoading.value = false;
  }
};

// 加载关联学习笔记
const getNoteList = async () => {
  noteLoading.value = true;
  try {
    const res = await request.get('/lowCode/data/lc_xxbj/list', {
      params: { relationId: id.value || 'zjfp_001', relationField: 'note_ids' }
    });
    if (res.code === 200) {
      noteList.value = res.rows || res.data || [];
    } else {
      noteList.value = mockNoteList.filter(item => item.relationId === (id.value || 'zjfp_001'));
    }
  } catch (e) {
    noteList.value = mockNoteList.filter(item => item.relationId === (id.value || 'zjfp_001'));
  } finally {
    noteLoading.value = false;
  }
};

// 主表保存
const submitForm = async () => {
  try {
    await formRef.value.validate();
  } catch (e) {
    return;
  }
  try {
    const res = await request.put(`/lowCode/data/lc_zjfp/${id.value || '1'}`, form);
    if (res.code === 200) {
      ElMessage.success('保存成功');
      originalForm.value = { ...form };
      await getDetail();
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (e) {
    // 模拟保存成功
    ElMessage.success('保存成功（模拟）');
    originalForm.value = { ...form };
    await getDetail();
  }
};

// 重置表单
const resetForm = () => {
  Object.assign(form, originalForm.value);
  ElMessage.info('已恢复原始数据');
};

// 学习讨论弹窗操作
const handleAddDiscuss = () => {
  discussDialogMode.value = 'add';
  Object.assign(discussForm, {
    id: null,
    title: '',
    category_id: null,
    publish_date: '',
    like_count: 0,
    reply_count: 0,
    view_count: 0,
    summary: '',
    attachment: '',
    content: '',
    is_top: false,
    is_elite: false,
    is_anonymous: false,
    allow_reply: true,
    sort_no: 0,
    audit_state: '0'
  });
  discussDialogVisible.value = true;
};

const handleEditDiscuss = () => {
  if (selectedDiscussRows.value.length !== 1) {
    ElMessage.warning('请选择一条讨论记录');
    return;
  }
  discussDialogMode.value = 'edit';
  Object.assign(discussForm, selectedDiscussRows.value[0]);
  discussDialogVisible.value = true;
};

const handleViewDiscuss = () => {
  if (selectedDiscussRows.value.length !== 1) {
    ElMessage.warning('请选择一条讨论记录');
    return;
  }
  discussDialogMode.value = 'view';
  Object.assign(discussForm, selectedDiscussRows.value[0]);
  discussDialogVisible.value = true;
};

const handleDeleteDiscuss = async () => {
  if (selectedDiscussRows.value.length === 0) {
    ElMessage.warning('请选择要删除的讨论记录');
    return;
  }
  await ElMessageBox.confirm('确认删除选中的讨论记录？', '提示', { type: 'warning' });
  try {
    const ids = selectedDiscussRows.value.map(row => row.id).join(',');
    const res = await request.delete(`/lowCode/data/lc_xxtl/${ids}`);
    if (res.code === 200) {
      ElMessage.success('删除成功');
      await getDiscussList();
    }
  } catch (e) {
    // 本地模拟删除
    const ids = selectedDiscussRows.value.map(row => row.id);
    discussList.value = discussList.value.filter(item => !ids.includes(item.id));
    ElMessage.success('删除成功（模拟）');
  }
};

const handleDiscussSubmit = async () => {
  try {
    await discussFormRef.value.validate();
  } catch (e) {
    return;
  }
  try {
    if (discussDialogMode.value === 'add') {
      const res = await request.post('/lowCode/data/lc_xxtl', discussForm);
      if (res.code === 200) {
        ElMessage.success('新增成功');
      }
    } else {
      const res = await request.put(`/lowCode/data/lc_xxtl/${discussForm.id}`, discussForm);
      if (res.code === 200) {
        ElMessage.success('修改成功');
      }
    }
  } catch (e) {
    // 本地模拟保存
    if (discussDialogMode.value === 'add') {
      discussForm.id = Date.now();
      discussList.value.push({ ...discussForm });
    } else {
      const index = discussList.value.findIndex(item => item.id === discussForm.id);
      if (index !== -1) discussList.value[index] = { ...discussForm };
    }
    ElMessage.success(discussDialogMode.value === 'add' ? '新增成功（模拟）' : '修改成功（模拟）');
  }
  discussDialogVisible.value = false;
  await getDiscussList();
};

const handleDiscussSelectionChange = (rows) => {
  selectedDiscussRows.value = rows;
};

const handleDiscussDialogClose = () => {
  getDiscussList();
};

// 学习笔记弹窗操作
const handleAddNote = () => {
  noteDialogMode.value = 'add';
  Object.assign(noteForm, {
    id: null,
    title: '',
    category_id: null,
    is_public: false,
    note_color: '#409EFF',
    summary: '',
    attachment: '',
    note_content: ''
  });
  noteDialogVisible.value = true;
};

const handleEditNote = () => {
  if (selectedNoteRows.value.length !== 1) {
    ElMessage.warning('请选择一条笔记记录');
    return;
  }
  noteDialogMode.value = 'edit';
  Object.assign(noteForm, selectedNoteRows.value[0]);
  noteDialogVisible.value = true;
};

const handleViewNote = () => {
  if (selectedNoteRows.value.length !== 1) {
    ElMessage.warning('请选择一条笔记记录');
    return;
  }
  noteDialogMode.value = 'view';
  Object.assign(noteForm, selectedNoteRows.value[0]);
  noteDialogVisible.value = true;
};

const handleDeleteNote = async () => {
  if (selectedNoteRows.value.length === 0) {
    ElMessage.warning('请选择要删除的笔记记录');
    return;
  }
  await ElMessageBox.confirm('确认删除选中的笔记记录？', '提示', { type: 'warning' });
  try {
    const ids = selectedNoteRows.value.map(row => row.id).join(',');
    const res = await request.delete(`/lowCode/data/lc_xxbj/${ids}`);
    if (res.code === 200) {
      ElMessage.success('删除成功');
      await getNoteList();
    }
  } catch (e) {
    const ids = selectedNoteRows.value.map(row => row.id);
    noteList.value = noteList.value.filter(item => !ids.includes(item.id));
    ElMessage.success('删除成功（模拟）');
  }
};

const handleNoteSubmit = async () => {
  try {
    await noteFormRef.value.validate();
  } catch (e) {
    return;
  }
  try {
    if (noteDialogMode.value === 'add') {
      const res = await request.post('/lowCode/data/lc_xxbj', noteForm);
      if (res.code === 200) {
        ElMessage.success('新增成功');
      }
    } else {
      const res = await request.put(`/lowCode/data/lc_xxbj/${noteForm.id}`, noteForm);
      if (res.code === 200) {
        ElMessage.success('修改成功');
      }
    }
  } catch (e) {
    if (noteDialogMode.value === 'add') {
      noteForm.id = Date.now();
      noteList.value.push({ ...noteForm });
    } else {
      const index = noteList.value.findIndex(item => item.id === noteForm.id);
      if (index !== -1) noteList.value[index] = { ...noteForm };
    }
    ElMessage.success(noteDialogMode.value === 'add' ? '新增成功（模拟）' : '修改成功（模拟）');
  }
  noteDialogVisible.value = false;
  await getNoteList();
};

const handleNoteSelectionChange = (rows) => {
  selectedNoteRows.value = rows;
};

const handleNoteDialogClose = () => {
  getNoteList();
};

// 链接跳转
const goCourseDetail = () => {
  if (!form.course_id) return;
  window.open(`/online-learning/course/detail?id=${form.course_id}&noLayout=1`, '_blank');
};
const goChapterDetail = () => {
  if (!form.chapter_id) return;
  window.open(`/online-learning/chapter/detail?id=${form.chapter_id}&noLayout=1`, '_blank');
};
const goDiscussDetail = (row) => {
  window.open(`/online-learning/discuss/detail?id=${row.id}&noLayout=1`, '_blank');
};
const goNoteDetail = (row) => {
  window.open(`/online-learning/note/detail?id=${row.id}&noLayout=1`, '_blank');
};

// 页签切换
const handleTabChange = (name) => {
  if (name === 'discuss') {
    getDiscussList();
  } else if (name === 'note') {
    getNoteList();
  }
};

// 弹窗标题计算
const discussDialogTitle = computed(() => {
  const map = { add: '新增讨论', edit: '修改讨论', view: '查看讨论' };
  return map[discussDialogMode.value] || '讨论';
});
const noteDialogTitle = computed(() => {
  const map = { add: '新增笔记', edit: '修改笔记', view: '查看笔记' };
  return map[noteDialogMode.value] || '笔记';
});

onMounted(async () => {
  await loadCategoryTree();
  await getDetail();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
}
.sub-list-toolbar {
  margin-bottom: 12px;
}
.footer-buttons {
  margin-top: 20px;
  text-align: center;
  padding: 12px 0;
  border-top: 1px solid #ebeef5;
}
:deep(.el-divider--horizontal) {
  margin: 16px 0;
}
:deep(.el-table) {
  width: 100%;
}
</style>