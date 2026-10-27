<template>
  <div class="learning-page">
    <title>学员在线课程学习页面 - 在线学习考试系统</title>
    <meta name="keywords" content="在线学习,课程章节,学习笔记,学习讨论,课件播放">
    <meta name="description" content="学员在线课程学习页面聚合课程章节浏览、学习笔记记录、讨论交流与课件播放，支持断点续学和进度跟踪，是网络课程与网上学习管理子系统面向学员的核心页面。">

    <div class="page-container">
      <!-- 左侧栏 -->
      <div class="left-panel">
        <el-tabs v-model="leftActiveTab" class="left-tabs" stretch>
          <!-- 课程章节页签 -->
          <el-tab-pane label="课程章节" name="chapters">
            <!-- LC_DYNAMIC_START: tree_course_chapters -->
            <div class="course-name" data-lc-type="tree" data-lc-category-type="lc_kc_title" data-lc-desc="当前课程名称">{{ courseTitle || '未指定课程' }}</div>
            <div class="chapter-tree-wrapper" data-lc-type="tree" data-lc-table="lc_zj" data-lc-desc="课程章节树">
              <el-tree
                ref="chapterTreeRef"
                :data="chapterTreeData"
                :props="{ label: 'title', children: 'children' }"
                node-key="id"
                :default-expanded-keys="defaultExpandedKeys"
                :indent="0"
                :expand-on-click-node="false"
                :highlight-current="true"
                :current-node-key="currentChapter?.id"
                @node-click="handleChapterClick"
              >
                <template #default="{ node, data }">
                  <div
                    class="chapter-node"
                    :class="{ 'is-current': currentChapter?.id === data.id }"
                    :style="{ paddingLeft: (node.level - 1) * 20 + 'px' }"
                  >
                    <span class="chapter-code">{{ data.code }}</span>
                    <span class="chapter-title">{{ data.title }}</span>
                    <div class="chapter-icon" :class="getChapterStatusClass(data.id)">
                      <i v-if="getChapterStatus(data.id) === 'completed'" class="el-icon-check"></i>
                      <i v-else-if="getChapterStatus(data.id) === 'in_progress'" class="el-icon-time"></i>
                      <i v-else class="el-icon-circle-outline"></i>
                    </div>
                  </div>
                </template>
              </el-tree>
            </div>
            <!-- LC_DYNAMIC_END -->
          </el-tab-pane>

          <!-- 学习笔记页签 -->
          <el-tab-pane label="学习笔记" name="notes">
            <!-- LC_DYNAMIC_START: query_note -->
            <div class="toolbar" data-lc-type="query" data-lc-desc="学习笔记查询过滤">
              <el-input v-model="noteQuery.title" placeholder="按笔记标题搜索" clearable prefix-icon="el-icon-search" size="small" />
              <el-button type="primary" size="small" icon="el-icon-plus" @click="openNoteDialog()">新增笔记</el-button>
            </div>
            <!-- LC_DYNAMIC_END -->
            <!-- LC_DYNAMIC_START: list_note -->
            <div class="note-list" data-lc-type="list" data-lc-table="lc_xxbj" data-lc-desc="学习笔记列表">
              <div v-for="note in paginatedNotes" :key="note.id" class="note-item" @click="toggleNoteExpand(note)">
                <div class="note-header">
                  <span class="note-date">{{ formatDate(note.create_time) }}</span>
                  <el-tag :type="note.is_public ? 'success' : 'info'" size="mini">{{ note.is_public ? '公开' : '私密' }}</el-tag>
                </div>
                <div class="note-title">{{ note.title }}</div>
                <div class="note-summary">{{ note.summary }}</div>
                <div v-if="expandedNotes.includes(note.id)" class="note-detail">
                  <div class="note-content">{{ note.note_content }}</div>
                  <div class="note-actions">
                    <el-button size="mini" @click.stop="openNoteDialog(note)">修改</el-button>
                    <el-button size="mini" type="danger" @click.stop="deleteNote(note)">删除</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-if="paginatedNotes.length === 0" description="暂无笔记"></el-empty>
            </div>
            <el-pagination
              v-if="noteList.length > notePage.size"
              class="pagination"
              layout="prev, pager, next"
              :total="noteList.length"
              :page-size="notePage.size"
              :current-page="notePage.page"
              @current-change="handleNotePageChange"
            />
            <!-- LC_DYNAMIC_END -->
          </el-tab-pane>

          <!-- 讨论交流页签 -->
          <el-tab-pane label="讨论交流" name="discussions">
            <!-- LC_DYNAMIC_START: query_discussion -->
            <div class="toolbar" data-lc-type="query" data-lc-desc="学习讨论查询过滤">
              <el-input v-model="discussionQuery.title" placeholder="按讨论主题搜索" clearable prefix-icon="el-icon-search" size="small" />
              <el-button type="primary" size="small" icon="el-icon-plus" @click="openDiscussionDialog()">发起讨论</el-button>
            </div>
            <!-- LC_DYNAMIC_END -->
            <!-- LC_DYNAMIC_START: list_discussion -->
            <div class="discussion-list" data-lc-type="list" data-lc-table="lc_xxtl" data-lc-desc="学习讨论列表">
              <div v-for="discussion in paginatedDiscussions" :key="discussion.id" class="discussion-item">
                <div class="discussion-header">
                  <span class="discussion-title" @click="toggleDiscussionDetail(discussion)">{{ discussion.title }}</span>
                  <div class="discussion-tags">
                    <el-tag v-if="isTrue(discussion.is_top)" type="danger" size="mini">置顶</el-tag>
                    <el-tag v-if="isTrue(discussion.is_elite)" type="warning" size="mini">精华</el-tag>
                  </div>
                </div>
                <div class="discussion-meta">
                  <span>发布人：{{ isTrue(discussion.is_anonymous) ? '匿名' : '学员' }}</span>
                  <span>发布时间：{{ discussion.publish_date }}</span>
                  <span>回复：{{ discussion.reply_count }}</span>
                  <span>最后回复：{{ getLastReplyTime(discussion) }}</span>
                </div>
                <div v-if="expandedDiscussions.includes(discussion.id)" class="discussion-detail">
                  <div class="discussion-content">{{ discussion.content }}</div>
                  <div class="reply-list">
                    <div v-for="reply in getReplies(discussion.id)" :key="reply.id" class="reply-item">
                      <div class="reply-content">{{ reply.content }}</div>
                      <div class="reply-actions">
                        <span class="reply-like" @click.stop="likeReply(discussion.id, reply)"><i class="el-icon-thumb"></i> {{ reply.like_count }}</span>
                        <el-button size="mini" @click.stop="quoteReply(discussion.id, reply)">引用</el-button>
                      </div>
                      <div v-if="reply.quote" class="reply-quote">引用：{{ reply.quote }}</div>
                    </div>
                  </div>
                  <div class="reply-input" @click.stop>
                    <el-input v-model="replyText" placeholder="回复讨论..." size="small" @keyup.enter.native="submitReply(discussion.id)" />
                    <el-button size="small" type="primary" @click="submitReply(discussion.id)">回复</el-button>
                  </div>
                  <div class="discussion-actions">
                    <el-button size="mini" @click.stop="openDiscussionDialog(discussion)">编辑</el-button>
                    <el-button size="mini" type="danger" @click.stop="deleteDiscussion(discussion)">删除</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-if="paginatedDiscussions.length === 0" description="暂无讨论"></el-empty>
            </div>
            <el-pagination
              v-if="discussionList.length > discussionPage.size"
              class="pagination"
              layout="prev, pager, next"
              :total="discussionList.length"
              :page-size="discussionPage.size"
              :current-page="discussionPage.page"
              @current-change="handleDiscussionPageChange"
            />
            <!-- LC_DYNAMIC_END -->
          </el-tab-pane>
        </el-tabs>
      </div>

      <!-- 右侧栏 -->
      <div class="right-panel">
        <!-- LC_DYNAMIC_START: form_learning_player -->
        <div class="player-header" data-lc-type="form" data-lc-table="lc_zjfp" data-lc-desc="学习进度与课件播放控制">
          <div class="progress-area">
            <el-progress :percentage="progressPercent" :stroke-width="12" :color="progressColor" />
            <span class="progress-text">已学{{ learnedDuration }}分钟/{{ chapterDuration }}分钟</span>
          </div>
          <div class="player-actions">
            <el-button size="small" icon="el-icon-arrow-left" @click="prevChapter">上一章节</el-button>
            <el-button size="small" icon="el-icon-full-screen" @click="toggleFullscreen">全屏</el-button>
            <el-button size="small" icon="el-icon-arrow-right" @click="nextChapter">下一章节</el-button>
          </div>
        </div>
        <div class="player-subtitle">
          <span class="chapter-current-title">{{ currentChapter?.title || '请选择章节' }}</span>
          <el-tag v-if="currentChapter?.category_name" size="small">{{ currentChapter.category_name }}</el-tag>
        </div>
        <div class="player-content" ref="playerContent">
          <video v-if="currentChapter?.video_upload" :src="currentChapter.video_upload" controls class="media-player"></video>
          <audio v-else-if="currentChapter?.audio_upload" :src="currentChapter.audio_upload" controls class="media-player"></audio>
          <iframe v-else-if="currentChapter?.attachment" :src="currentChapter.attachment" frameborder="0" class="doc-player"></iframe>
          <div v-else class="text-content">{{ currentChapter?.detail_content }}</div>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 笔记编辑弹窗 -->
    <el-dialog
      v-model="noteDialogVisible"
      :title="noteForm.id ? '修改笔记' : '新增笔记'"
      width="600px"
      destroy-on-close
      @close="handleNoteDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_note -->
      <el-form ref="noteFormRef" :model="noteForm" :rules="noteRules" label-width="100px" data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记编辑表单">
        <el-form-item label="笔记标题" prop="title">
          <el-input v-model="noteForm.title" placeholder="请输入笔记标题" />
        </el-form-item>
        <el-form-item label="笔记摘要" prop="summary">
          <el-input v-model="noteForm.summary" placeholder="请输入笔记摘要" />
        </el-form-item>
        <el-form-item label="详细内容" prop="note_content">
          <el-input type="textarea" v-model="noteForm.note_content" :rows="4" placeholder="请输入详细内容" />
        </el-form-item>
        <el-form-item label="是否公开" prop="is_public">
          <el-switch v-model="noteForm.is_public" active-text="公开" inactive-text="私密" />
        </el-form-item>
        <el-form-item label="笔记颜色" prop="note_color">
          <el-input v-model="noteForm.note_color" placeholder="请输入笔记颜色标签" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="noteDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveNote">保存</el-button>
      </template>
    </el-dialog>

    <!-- 讨论编辑弹窗 -->
    <el-dialog
      v-model="discussionDialogVisible"
      :title="discussionForm.id ? '编辑讨论' : '发起讨论'"
      width="600px"
      destroy-on-close
      @close="handleDiscussionDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_discussion -->
      <el-form ref="discussionFormRef" :model="discussionForm" :rules="discussionRules" label-width="100px" data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="学习讨论编辑表单">
        <el-form-item label="讨论主题" prop="title">
          <el-input v-model="discussionForm.title" placeholder="请输入讨论主题" />
        </el-form-item>
        <el-form-item label="内容摘要" prop="summary">
          <el-input v-model="discussionForm.summary" placeholder="请输入内容摘要" />
        </el-form-item>
        <el-form-item label="讨论内容" prop="content">
          <el-input type="textarea" v-model="discussionForm.content" :rows="4" placeholder="请输入讨论内容" />
        </el-form-item>
        <el-form-item label="是否置顶" prop="is_top">
          <el-switch v-model="discussionForm.is_top" />
        </el-form-item>
        <el-form-item label="是否精华" prop="is_elite">
          <el-switch v-model="discussionForm.is_elite" />
        </el-form-item>
        <el-form-item label="是否匿名" prop="is_anonymous">
          <el-switch v-model="discussionForm.is_anonymous" />
        </el-form-item>
        <el-form-item label="允许回复" prop="allow_reply">
          <el-switch v-model="discussionForm.allow_reply" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="discussionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveDiscussion">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

// 字典常量（完成状态）
const DICT_ZJFP_DONE = '347964853891239936';
const DICT_ZJFP_UNDONE = '347964853882851328';
const DICT_KCFP_DONE = '347964853580861440';
const DICT_KCFP_UNDONE = '347964853572472832';
const DICT_XXBJ_UNREVIEWED = '347975087221248000';
const DICT_XXTL_COURSE_DISCUSS = '347975086931841024';

// 页面上下文
const route = useRoute();
const courseId = ref(route.query.courseId || route.query.course_id || route.query.id || null);
const userId = ref(null);

// 左侧页签
const leftActiveTab = ref('chapters');

// 课程信息
const courseTitle = ref('');
const courseDuration = ref(0);

// 章节树数据（lc_zj 扁平列表）
const chapterTreeData = ref([]);
const chapterTreeRef = ref(null);
const defaultExpandedKeys = ref([]);
const currentChapter = ref(null);

// 章节分配数据（lc_zjfp）
const chapterAllocations = ref([]);
// 课程分配数据（lc_kcfp）
const courseAllocation = reactive({
  id: null,
  course_id: null,
  category_id: null,
  course_duration: 0,
  learned_duration: 0,
  learn_progress: 0,
  last_study_time: ''
});

// 笔记数据
const noteList = ref([]);
const noteQuery = reactive({ title: '' });
const notePage = reactive({ page: 1, size: 5 });
const noteDialogVisible = ref(false);
const noteFormRef = ref(null);
const noteForm = reactive({
  id: null,
  title: '',
  summary: '',
  note_content: '',
  is_public: false,
  note_color: '',
  category_id: DICT_XXBJ_UNREVIEWED
});
const noteRules = {
  title: [{ required: true, message: '请输入笔记标题', trigger: 'blur' }],
  summary: [{ required: true, message: '请输入笔记摘要', trigger: 'blur' }],
  note_content: [{ required: true, message: '请输入详细内容', trigger: 'blur' }]
};
const expandedNotes = ref([]);

// 讨论数据
const discussionList = ref([]);
const discussionQuery = reactive({ title: '' });
const discussionPage = reactive({ page: 1, size: 5 });
const discussionDialogVisible = ref(false);
const discussionFormRef = ref(null);
const discussionForm = reactive({
  id: null,
  title: '',
  summary: '',
  content: '',
  is_top: false,
  is_elite: false,
  is_anonymous: false,
  allow_reply: true
});
const discussionRules = {
  title: [{ required: true, message: '请输入讨论主题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入讨论内容', trigger: 'blur' }]
};
const expandedDiscussions = ref([]);
const repliesMap = reactive({});
const replyText = ref('');

// 学习进度定时器
let progressTimer = null;
const learnedDuration = ref(0);
const chapterDuration = ref(0);
const progressPercent = ref(0);
const progressColor = computed(() => {
  if (progressPercent.value >= 100) return '#67C23A';
  if (progressPercent.value >= 50) return '#E6A23C';
  return '#409EFF';
});

// 工具函数
const isTrue = (val) => String(val) === '1' || val === true || val === 1;

const formatDate = (val) => {
  if (!val) return '';
  const s = String(val);
  return s.length >= 10 ? s.substring(0, 10) : s;
};

// 数据服务调用
const callDataService = async (code, params = {}) => {
  const res = await request({ url: `/api/lc/data-service/${code}`, method: 'post', data: params });
  if (res && res.code === 200 && Array.isArray(res.data)) {
    return res.data;
  }
  return [];
};

// 加载函数
const loadUser = async () => {
  try {
    const res = await request({ url: '/getInfo', method: 'get' });
    userId.value = res && res.user ? res.user.id : null;
  } catch (e) {
    console.error(e);
  }
};

const loadCourseInfo = async () => {
  if (!courseId.value) return;
  try {
    const rows = await callDataService('xyzxxxym_course_info', { course_id: courseId.value });
    if (rows.length) {
      courseTitle.value = rows[0].title || '';
      courseDuration.value = Number(rows[0].duration) || 0;
    }
  } catch (e) {
    console.error(e);
  }
};

const loadChapterList = async () => {
  try {
    const rows = await callDataService('xyzxxxym_chapter_list');
    chapterTreeData.value = rows.map((r) => ({
      id: r.id,
      title: r.title,
      code: r.code,
      sort_num: r.sort_num,
      category_id: r.category_id,
      category_name: r.category_name,
      attachment: r.attachment,
      video_upload: r.video_upload,
      audio_upload: r.audio_upload,
      detail_content: r.detail_content,
      external_link: r.external_link,
      preview_duration: r.preview_duration,
      is_free: r.is_free
    }));
  } catch (e) {
    console.error(e);
  }
};

const loadChapterAllocations = async () => {
  if (!userId.value || !courseId.value) return;
  try {
    const rows = await callDataService('xyzxxxym_chapter_alloc_list', {
      user_id: String(userId.value),
      course_id: courseId.value
    });
    chapterAllocations.value = rows;
  } catch (e) {
    console.error(e);
  }
};

const loadCourseAllocation = async () => {
  if (!userId.value || !courseId.value) return;
  try {
    const rows = await callDataService('xyzxxxym_course_alloc_info', {
      user_id: String(userId.value),
      course_id: courseId.value
    });
    if (rows.length) {
      Object.assign(courseAllocation, rows[0]);
    }
  } catch (e) {
    console.error(e);
  }
};

const loadNotes = async () => {
  if (!userId.value) return;
  try {
    const rows = await callDataService('xyzxxxym_note_list', { user_id: userId.value });
    noteList.value = rows.map((n) => ({ ...n, is_public: isTrue(n.is_public) }));
  } catch (e) {
    console.error(e);
  }
};

const loadDiscussions = async () => {
  try {
    const rows = await callDataService('xyzxxxym_discussion_list');
    discussionList.value = rows;
  } catch (e) {
    console.error(e);
  }
};

// 学习进度
const updateProgressFromAllocation = () => {
  if (!currentChapter.value) return;
  const alloc = chapterAllocations.value.find((a) => String(a.chapter_id) === String(currentChapter.value.id));
  if (alloc) {
    learnedDuration.value = Number(alloc.learned_duration) || 0;
    chapterDuration.value = Number(alloc.chapter_duration) || 0;
    progressPercent.value = chapterDuration.value > 0 ? Math.min(100, Math.round((learnedDuration.value / chapterDuration.value) * 100)) : 0;
  } else {
    learnedDuration.value = 0;
    chapterDuration.value = 0;
    progressPercent.value = 0;
  }
};

// 章节状态
const getChapterStatus = (chapterId) => {
  const alloc = chapterAllocations.value.find((a) => String(a.chapter_id) === String(chapterId));
  if (!alloc) return 'not_started';
  if (String(alloc.category_id) === DICT_ZJFP_DONE) return 'completed';
  return 'in_progress';
};

const getChapterStatusClass = (chapterId) => {
  const status = getChapterStatus(chapterId);
  return {
    'status-not-started': status === 'not_started',
    'status-in-progress': status === 'in_progress',
    'status-completed': status === 'completed'
  };
};

// 首次进入确保课程分配记录存在
const ensureCourseAllocation = async () => {
  if (!userId.value || !courseId.value) return;
  try {
    const rows = await callDataService('xyzxxxym_course_alloc_info', {
      user_id: String(userId.value),
      course_id: courseId.value
    });
    if (!rows.length) {
      await callDataService('xyzxxxym_course_alloc_init', {
        user_id: String(userId.value),
        course_id: courseId.value,
        course_duration: courseDuration.value || 0
      });
      await loadCourseAllocation();
    }
  } catch (e) {
    console.error(e);
  }
};

// 章节点击
const handleChapterClick = async (data) => {
  if (!data) return;
  currentChapter.value = data;
  const hasAlloc = chapterAllocations.value.some((a) => String(a.chapter_id) === String(data.id));
  if (!hasAlloc && userId.value && courseId.value) {
    try {
      await callDataService('xyzxxxym_chapter_start', {
        user_id: String(userId.value),
        course_id: courseId.value,
        chapter_id: data.id
      });
      await loadChapterAllocations();
      await ensureCourseAllocation();
    } catch (e) {
      console.error(e);
    }
  }
  updateProgressFromAllocation();
  nextTick(() => {
    chapterTreeRef.value?.setCurrentKey(data.id);
  });
};

// 上一章/下一章
const getAllChapterNodes = () => {
  const nodes = [];
  const flatten = (list) => {
    list.forEach((item) => {
      nodes.push(item);
      if (item.children && item.children.length) flatten(item.children);
    });
  };
  flatten(chapterTreeData.value);
  return nodes;
};

const prevChapter = () => {
  const nodes = getAllChapterNodes();
  const currentIndex = nodes.findIndex((n) => String(n.id) === String(currentChapter.value?.id));
  if (currentIndex > 0) {
    handleChapterClick(nodes[currentIndex - 1]);
  } else {
    ElMessage.info('已经是第一个章节');
  }
};

const nextChapter = () => {
  const nodes = getAllChapterNodes();
  const currentIndex = nodes.findIndex((n) => String(n.id) === String(currentChapter.value?.id));
  if (currentIndex < nodes.length - 1) {
    handleChapterClick(nodes[currentIndex + 1]);
  } else {
    ElMessage.info('已经是最后一个章节');
  }
};

// 全屏
const playerContent = ref(null);
const toggleFullscreen = () => {
  if (!playerContent.value) return;
  if (!document.fullscreenElement) {
    playerContent.value.requestFullscreen?.();
  } else {
    document.exitFullscreen?.();
  }
};

// 学习进度定时器（定时同步后端）
const startProgressTimer = () => {
  progressTimer = setInterval(async () => {
    if (!currentChapter.value || !userId.value || !courseId.value) return;
    const alloc = chapterAllocations.value.find((a) => String(a.chapter_id) === String(currentChapter.value.id));
    if (!alloc) return;
    if (String(alloc.category_id) === DICT_ZJFP_DONE) return;
    let learned = (Number(alloc.learned_duration) || 0) + 1;
    const total = Number(alloc.chapter_duration) || 0;
    let progress = total > 0 ? Math.round((learned / total) * 100) : 0;
    let cat = DICT_ZJFP_UNDONE;
    if (total > 0 && learned >= total) {
      learned = total;
      progress = 100;
      cat = DICT_ZJFP_DONE;
      ElMessage.success('本章节已完成！');
    }
    alloc.learned_duration = learned;
    alloc.learn_progress = progress;
    alloc.category_id = cat;
    updateProgressFromAllocation();
    try {
      const nowStr = new Date().toISOString().slice(0, 19).replace('T', ' ');
      if (alloc.id) {
        await request({ url: `/lowCode/data/lc_zjfp/${alloc.id}`, method: 'put', data: { learned_duration: learned, learn_progress: progress, category_id: cat, last_study_time: nowStr } });
      }
      let cLearned = (Number(courseAllocation.learned_duration) || 0) + 1;
      const cTotal = Number(courseAllocation.course_duration) || 0;
      let cProgress = cTotal > 0 ? Math.round((cLearned / cTotal) * 100) : 0;
      let cCat = DICT_KCFP_UNDONE;
      if (cTotal > 0 && cLearned >= cTotal) {
        cLearned = cTotal;
        cProgress = 100;
        cCat = DICT_KCFP_DONE;
      }
      courseAllocation.learned_duration = cLearned;
      courseAllocation.learn_progress = cProgress;
      courseAllocation.category_id = cCat;
      if (courseAllocation.id) {
        await request({ url: `/lowCode/data/lc_kcfp/${courseAllocation.id}`, method: 'put', data: { learned_duration: cLearned, learn_progress: cProgress, category_id: cCat, last_study_time: nowStr } });
      }
    } catch (e) {
      console.error(e);
    }
  }, 10000);
};

// 笔记相关
const filteredNotes = computed(() => {
  let list = [...noteList.value];
  if (noteQuery.title) {
    list = list.filter((n) => (n.title || '').includes(noteQuery.title));
  }
  return list;
});

const paginatedNotes = computed(() => {
  const start = (notePage.page - 1) * notePage.size;
  return filteredNotes.value.slice(start, start + notePage.size);
});

const handleNotePageChange = (page) => {
  notePage.page = page;
};

const toggleNoteExpand = (note) => {
  const index = expandedNotes.value.indexOf(note.id);
  if (index > -1) {
    expandedNotes.value.splice(index, 1);
  } else {
    expandedNotes.value.push(note.id);
  }
};

const openNoteDialog = (note = null) => {
  if (note) {
    Object.assign(noteForm, {
      id: note.id,
      title: note.title,
      summary: note.summary,
      note_content: note.note_content,
      is_public: note.is_public,
      note_color: note.note_color,
      category_id: note.category_id || DICT_XXBJ_UNREVIEWED
    });
  } else {
    Object.assign(noteForm, {
      id: null,
      title: '',
      summary: '',
      note_content: '',
      is_public: false,
      note_color: '',
      category_id: DICT_XXBJ_UNREVIEWED
    });
  }
  noteDialogVisible.value = true;
};

const saveNote = async () => {
  try {
    await noteFormRef.value.validate();
    const payload = {
      title: noteForm.title,
      summary: noteForm.summary,
      note_content: noteForm.note_content,
      is_public: noteForm.is_public ? '1' : '0',
      note_color: noteForm.note_color,
      category_id: noteForm.category_id
    };
    if (noteForm.id) {
      await request({ url: `/lowCode/data/lc_xxbj/${noteForm.id}`, method: 'put', data: payload });
      ElMessage.success('笔记修改成功');
    } else {
      await request({ url: '/lowCode/data/lc_xxbj', method: 'post', data: payload });
      ElMessage.success('笔记新增成功');
    }
    noteDialogVisible.value = false;
    await loadNotes();
  } catch (e) {
    console.error(e);
  }
};

const deleteNote = async (note) => {
  try {
    await ElMessageBox.confirm(`确认删除笔记 "${note.title}" 吗？`, '提示', { type: 'warning' });
    await request({ url: `/lowCode/data/lc_xxbj/${note.id}`, method: 'delete' });
    ElMessage.success('删除成功');
    await loadNotes();
  } catch (e) {
    // 取消
  }
};

const handleNoteDialogClose = () => {
  loadNotes();
};

// 讨论相关
const filteredDiscussions = computed(() => {
  let list = [...discussionList.value];
  if (discussionQuery.title) {
    list = list.filter((d) => (d.title || '').includes(discussionQuery.title));
  }
  list.sort((a, b) => {
    const aTop = isTrue(a.is_top) ? 1 : 0;
    const bTop = isTrue(b.is_top) ? 1 : 0;
    if (aTop !== bTop) return bTop - aTop;
    return String(b.id).localeCompare(String(a.id));
  });
  return list;
});

const paginatedDiscussions = computed(() => {
  const start = (discussionPage.page - 1) * discussionPage.size;
  return filteredDiscussions.value.slice(start, start + discussionPage.size);
});

const handleDiscussionPageChange = (page) => {
  discussionPage.page = page;
};

const getLastReplyTime = (discussion) => {
  const replies = repliesMap[discussion.id] || [];
  if (replies.length > 0) return '刚刚';
  return discussion.publish_date;
};

const toggleDiscussionDetail = (discussion) => {
  const index = expandedDiscussions.value.indexOf(discussion.id);
  if (index > -1) {
    expandedDiscussions.value.splice(index, 1);
  } else {
    expandedDiscussions.value.push(discussion.id);
  }
};

const getReplies = (discussionId) => {
  return repliesMap[discussionId] || [];
};

const openDiscussionDialog = (discussion = null) => {
  if (discussion) {
    Object.assign(discussionForm, {
      id: discussion.id,
      title: discussion.title,
      summary: discussion.summary,
      content: discussion.content,
      is_top: isTrue(discussion.is_top),
      is_elite: isTrue(discussion.is_elite),
      is_anonymous: isTrue(discussion.is_anonymous),
      allow_reply: isTrue(discussion.allow_reply)
    });
  } else {
    Object.assign(discussionForm, {
      id: null,
      title: '',
      summary: '',
      content: '',
      is_top: false,
      is_elite: false,
      is_anonymous: false,
      allow_reply: true
    });
  }
  discussionDialogVisible.value = true;
};

const saveDiscussion = async () => {
  try {
    await discussionFormRef.value.validate();
    const payload = {
      title: discussionForm.title,
      summary: discussionForm.summary,
      content: discussionForm.content,
      is_top: discussionForm.is_top ? '1' : '0',
      is_elite: discussionForm.is_elite ? '1' : '0',
      is_anonymous: discussionForm.is_anonymous ? '1' : '0',
      allow_reply: discussionForm.allow_reply ? '1' : '0',
      category_id: DICT_XXTL_COURSE_DISCUSS,
      publish_date: new Date().toISOString().slice(0, 16).replace('T', ' ')
    };
    if (discussionForm.id) {
      await request({ url: `/lowCode/data/lc_xxtl/${discussionForm.id}`, method: 'put', data: payload });
      ElMessage.success('讨论修改成功');
    } else {
      await request({ url: '/lowCode/data/lc_xxtl', method: 'post', data: payload });
      ElMessage.success('讨论发布成功');
    }
    discussionDialogVisible.value = false;
    await loadDiscussions();
  } catch (e) {
    console.error(e);
  }
};

const deleteDiscussion = async (discussion) => {
  try {
    await ElMessageBox.confirm(`确认删除讨论 "${discussion.title}" 吗？`, '提示', { type: 'warning' });
    await request({ url: `/lowCode/data/lc_xxtl/${discussion.id}`, method: 'delete' });
    ElMessage.success('删除成功');
    await loadDiscussions();
  } catch (e) {
    // 取消
  }
};

const handleDiscussionDialogClose = () => {
  loadDiscussions();
};

const submitReply = (discussionId) => {
  if (!replyText.value.trim()) {
    ElMessage.warning('回复内容不能为空');
    return;
  }
  if (!repliesMap[discussionId]) {
    repliesMap[discussionId] = [];
  }
  repliesMap[discussionId].push({
    id: Date.now(),
    content: replyText.value.trim(),
    like_count: 0,
    quote: ''
  });
  const discussion = discussionList.value.find((d) => String(d.id) === String(discussionId));
  if (discussion) {
    discussion.reply_count = (Number(discussion.reply_count) || 0) + 1;
  }
  replyText.value = '';
  ElMessage.success('回复成功');
};

const likeReply = (discussionId, reply) => {
  reply.like_count = (Number(reply.like_count) || 0) + 1;
  ElMessage.success('点赞成功');
};

const quoteReply = (discussionId, reply) => {
  replyText.value = `引用 ${reply.content}：`;
};

// 初始化
onMounted(async () => {
  await loadUser();
  await Promise.all([
    loadCourseInfo(),
    loadChapterList(),
    loadChapterAllocations(),
    loadCourseAllocation(),
    loadNotes(),
    loadDiscussions()
  ]);
  if (chapterTreeData.value.length) {
    currentChapter.value = chapterTreeData.value[0];
    updateProgressFromAllocation();
  }
  startProgressTimer();
  nextTick(() => {
    if (chapterTreeRef.value && currentChapter.value) {
      chapterTreeRef.value.setCurrentKey(currentChapter.value.id);
    }
  });
});

onUnmounted(() => {
  if (progressTimer) {
    clearInterval(progressTimer);
    progressTimer = null;
  }
});
</script>

<style scoped>
.learning-page {
  width: 100%;
  height: 100vh;
  overflow: hidden;
  background: #f0f2f5;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
}

.page-container {
  display: flex;
  height: 100%;
  gap: 16px;
  padding: 16px;
  box-sizing: border-box;
}

.left-panel {
  width: 35%;
  min-width: 320px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.left-tabs {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.left-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.left-tabs :deep(.el-tab-pane) {
  height: 100%;
  overflow-y: auto;
  scrollbar-width: thin;
}

.right-panel {
  width: 65%;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 章节树 */
.course-name {
  padding: 16px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  background: linear-gradient(135deg, #f5f7fa 0%, #eef1f6 100%);
  border-bottom: 1px solid #ebeef5;
}

.chapter-tree-wrapper {
  padding: 12px;
}

.chapter-tree-wrapper :deep(.el-tree-node) {
  margin-bottom: 8px;
}

.chapter-tree-wrapper :deep(.el-tree-node__content) {
  height: auto;
  padding: 0;
}

.chapter-node {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 6px;
  background: #fafafa;
  box-shadow: 0 1px 4px rgba(0,0,0,0.05);
  transition: all 0.3s;
  cursor: pointer;
  box-sizing: border-box;
  width: 100%;
  min-height: 40px;
}

.chapter-node:hover {
  background: #ecf5ff;
  box-shadow: 0 2px 8px rgba(64,158,255,0.2);
}

.chapter-node.is-current {
  background: #ecf5ff;
  border-left: 3px solid #409EFF;
  box-shadow: 0 2px 8px rgba(64,158,255,0.2);
}

.chapter-code {
  font-size: 12px;
  color: #909399;
  flex-shrink: 0;
  min-width: 30px;
}

.chapter-title {
  flex: 1;
  font-size: 14px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chapter-icon {
  font-size: 16px;
  width: 20px;
  text-align: center;
  flex-shrink: 0;
  margin-left: auto;
}

.status-not-started .el-icon-circle-outline {
  color: #C0C4CC;
}

.status-in-progress .el-icon-time {
  color: #E6A23C;
}

.status-completed .el-icon-check {
  color: #67C23A;
}

/* 工具栏 */
.toolbar {
  display: flex;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
}

.toolbar .el-input {
  flex: 1;
}

/* 笔记列表 */
.note-list,
.discussion-list {
  padding: 12px 16px;
}

.note-item,
.discussion-item {
  padding: 12px;
  margin-bottom: 12px;
  border-radius: 6px;
  background: #fafafa;
  border: 1px solid #ebeef5;
  cursor: pointer;
  transition: all 0.3s;
}

.note-item:hover,
.discussion-item:hover {
  background: #f5f7fa;
  border-color: #d9ecff;
}

.note-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.note-date {
  font-size: 12px;
  color: #909399;
}

.note-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.note-summary {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.note-detail {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #dcdfe6;
}

.note-content {
  font-size: 13px;
  color: #303133;
  line-height: 1.6;
  white-space: pre-wrap;
  margin-bottom: 10px;
}

.note-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

/* 讨论列表 */
.discussion-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.discussion-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  flex: 1;
  cursor: pointer;
  user-select: none;
}

.discussion-title:hover {
  color: #409EFF;
}

.discussion-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
  flex-wrap: wrap;
}

.discussion-detail {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #dcdfe6;
}

.discussion-content {
  font-size: 13px;
  color: #303133;
  line-height: 1.6;
  margin-bottom: 10px;
}

.reply-list {
  max-height: 200px;
  overflow-y: auto;
  scrollbar-width: thin;
  margin-bottom: 10px;
}

.reply-item {
  padding: 8px;
  margin-bottom: 6px;
  background: #f5f7fa;
  border-radius: 4px;
}

.reply-content {
  font-size: 13px;
  color: #606266;
  margin-bottom: 4px;
}

.reply-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
}

.reply-like {
  cursor: pointer;
  color: #909399;
}

.reply-like:hover {
  color: #409EFF;
}

.reply-quote {
  margin-top: 4px;
  padding: 4px 8px;
  background: #f0f2f5;
  border-left: 3px solid #409EFF;
  font-size: 12px;
  color: #606266;
}

.reply-input {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.discussion-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 右侧播放器 */
.player-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #ebeef5;
  background: linear-gradient(135deg, #f5f7fa 0%, #eef1f6 100%);
}

.progress-area {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.progress-area .el-progress {
  flex: 1;
}

.progress-text {
  font-size: 13px;
  color: #606266;
  white-space: nowrap;
}

.player-actions {
  display: flex;
  gap: 8px;
  margin-left: 16px;
}

.player-subtitle {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
  background: #fff;
}

.chapter-current-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.player-content {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafafa;
}

.media-player {
  width: 100%;
  max-height: 100%;
  border-radius: 4px;
}

.doc-player {
  width: 100%;
  height: 100%;
  min-height: 400px;
  border: none;
  border-radius: 4px;
}

.text-content {
  width: 100%;
  height: 100%;
  padding: 20px;
  font-size: 14px;
  color: #303133;
  line-height: 1.8;
  overflow-y: auto;
  background: #fff;
  border-radius: 4px;
}

.pagination {
  margin: 12px 0;
  text-align: center;
}
</style>
