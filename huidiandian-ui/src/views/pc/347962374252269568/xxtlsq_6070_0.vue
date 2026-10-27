<template>
  <title>学习讨论社区 - 在线学习考试系统</title>
  <meta name="keywords" content="学习讨论,在线学习,课程讨论,培训班讨论,社区">
  <meta name="description" content="学习讨论社区提供课程版块与培训班版块的在线讨论功能，支持热门讨论浏览、我的动态追踪及发布新讨论，助力学员互动交流。">

  <div class="community-page">
    <!-- 左栏：版块分类与筛选区 -->
    <div class="left-panel">
      <!-- LC_DYNAMIC_START: query_leftFilter -->
      <el-tabs v-model="leftActiveTab" class="panel-tabs" data-lc-type="query" data-lc-desc="左栏版块分类与筛选区">
        <!-- 页签一：课程版块 -->
        <el-tab-pane label="课程版块" name="course">
          <!-- LC_DYNAMIC_START: tree_lc_kc_category_id -->
          <div class="tree-container" data-lc-type="tree" data-lc-category-type="lc_kc_category_id" data-lc-desc="课程分类树筛选">
            <div class="tree-header">
              <span class="tree-title"><i class="fa-solid fa-book-open"></i> 课程分类</span>
            </div>
            <el-tree
              :data="courseCategoryTree"
              :props="{ label: 'name', value: 'id', children: 'children' }"
              node-key="id"
              :highlight-current="true"
              :default-expand-all="true"
              :expand-on-click-node="false"
              @node-click="handleCourseNodeClick"
              class="filter-tree"
            >
              <template #default="{ data }">
                <span class="tree-node">
                  <span class="node-name">{{ data.name }}</span>
                  <el-tag size="small" type="info" effect="plain" class="node-count">{{ data.courseCount }}</el-tag>
                </span>
              </template>
            </el-tree>
          </div>
          <!-- LC_DYNAMIC_END -->
        </el-tab-pane>

        <!-- 页签二：培训班版块 -->
        <el-tab-pane label="培训班版块" name="training">
          <!-- LC_DYNAMIC_START: query_trainingFilter -->
          <div class="training-filter" data-lc-type="query" data-lc-desc="培训班状态筛选与关键字搜索">
            <div class="filter-group">
              <div class="filter-title"><i class="fa-solid fa-graduation-cap"></i> 培训班状态</div>
              <div
                v-for="item in trainingStatusList"
                :key="item.value"
                class="filter-item"
                :class="{ active: selectedTrainingStatus === item.value }"
                @click="handleTrainingStatusClick(item.value)"
              >
                <span class="filter-name">{{ item.label }}</span>
                <el-tag size="small" type="info" effect="plain">{{ item.count }}</el-tag>
              </div>
            </div>
            <div class="filter-group search-group">
              <div class="filter-title"><i class="fa-solid fa-search"></i> 关键字搜索</div>
              <el-input
                v-model="trainingKeyword"
                placeholder="输入培训班名称"
                clearable
                @input="handleTrainingSearch"
                class="keyword-input"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
            </div>
          </div>
          <!-- LC_DYNAMIC_END -->
        </el-tab-pane>
      </el-tabs>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 中栏：版块列表区 -->
    <div class="center-panel">
      <!-- LC_DYNAMIC_START: list_forumBoards -->
      <el-tabs v-model="centerActiveTab" class="panel-tabs" data-lc-type="list" data-lc-desc="版块卡片列表区">
        <!-- 页签一：全部版块 -->
        <el-tab-pane label="全部版块" name="all">
          <div class="board-list-scroll">
            <div v-if="filteredBoards.length > 0" class="board-list">
              <div
                v-for="board in filteredBoards"
                :key="board.id"
                class="board-card"
                @click="handleBoardClick(board)"
              >
                <div class="board-card-header">
                  <span class="board-icon" :style="{ background: board.iconBg }">
                    <i :class="board.icon"></i>
                  </span>
                  <div class="board-info">
                    <div class="board-name">{{ board.title }}</div>
                    <div class="board-meta">
                      <span class="meta-item"><i class="fa-solid fa-comments"></i> {{ board.topicCount }} 主题</span>
                      <span class="meta-item"><i class="fa-solid fa-reply-all"></i> {{ board.replyTotal }} 回复</span>
                    </div>
                  </div>
                  <div class="board-tags">
                    <el-tag v-if="board.isTop" size="small" type="danger" effect="dark">置顶</el-tag>
                    <el-tag v-if="board.isElite" size="small" type="warning" effect="dark">精华</el-tag>
                    <el-tag
                      v-if="board.boardType === 'course'"
                      size="small"
                      :type="board.status === 0 ? 'success' : 'info'"
                      effect="plain"
                    >
                      {{ board.status === 0 ? '启用中' : '已停用' }}
                    </el-tag>
                    <el-tag
                      v-if="board.boardType === 'course'"
                      size="small"
                      :type="board.audit_state === 2 ? 'success' : board.audit_state === 1 ? 'warning' : 'danger'"
                      effect="plain"
                    >
                      {{ auditStateMap[board.audit_state] || '待审核' }}
                    </el-tag>
                    <el-tag
                      v-if="board.boardType === 'training'"
                      size="small"
                      :type="getTrainingStatusTag(board)"
                      effect="plain"
                    >
                      {{ getTrainingStatusLabel(board) }}
                    </el-tag>
                  </div>
                </div>
                <div class="board-card-footer">
                  <span class="latest-topic">
                    <i class="fa-solid fa-clock"></i> 最新：{{ board.latestTopic || '暂无讨论' }}
                  </span>
                  <span class="latest-time" v-if="board.latestTime">{{ board.latestTime }}</span>
                  <el-button
                    type="primary"
                    size="small"
                    icon="Edit"
                    @click.stop="handlePublishDiscuss(board)"
                    class="publish-btn"
                  >
                    发布讨论
                  </el-button>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无版块数据" :image-size="100" />
          </div>
        </el-tab-pane>

        <!-- 页签二：我参与的版块 -->
        <el-tab-pane label="我参与的版块" name="mine">
          <div class="board-list-scroll">
            <div v-if="myBoards.length > 0" class="board-list">
              <div
                v-for="board in myBoards"
                :key="board.id"
                class="board-card"
                @click="handleBoardClick(board)"
              >
                <div class="board-card-header">
                  <span class="board-icon" :style="{ background: board.iconBg }">
                    <i :class="board.icon"></i>
                  </span>
                  <div class="board-info">
                    <div class="board-name">{{ board.title }}</div>
                    <div class="board-meta">
                      <span class="meta-item"><i class="fa-solid fa-comments"></i> {{ board.topicCount }} 主题</span>
                      <span class="meta-item"><i class="fa-solid fa-reply-all"></i> {{ board.replyTotal }} 回复</span>
                      <el-tag v-if="board.assignType" size="small" type="info" effect="plain">{{ board.assignTypeLabel }}</el-tag>
                    </div>
                  </div>
                  <div class="board-tags">
                    <el-tag v-if="board.isTop" size="small" type="danger" effect="dark">置顶</el-tag>
                    <el-tag v-if="board.isElite" size="small" type="warning" effect="dark">精华</el-tag>
                  </div>
                </div>
                <div class="board-card-footer">
                  <span class="latest-topic">
                    <i class="fa-solid fa-clock"></i> 最新：{{ board.latestTopic || '暂无讨论' }}
                  </span>
                  <span class="latest-time" v-if="board.latestTime">{{ board.latestTime }}</span>
                  <el-button
                    type="primary"
                    size="small"
                    icon="Edit"
                    @click.stop="handlePublishDiscuss(board)"
                    class="publish-btn"
                  >
                    发布讨论
                  </el-button>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无参与版块" :image-size="100" />
          </div>
        </el-tab-pane>
      </el-tabs>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右栏：热门讨论与我的动态区 -->
    <div class="right-panel">
      <!-- LC_DYNAMIC_START: list_hotAndMine -->
      <el-tabs v-model="rightActiveTab" class="panel-tabs" data-lc-type="list" data-lc-desc="热门讨论与我的动态列表">
        <!-- 页签一：热门讨论 -->
        <el-tab-pane label="热门讨论" name="hot">
          <div class="discussion-header">
            <span class="discussion-title"><i class="fa-solid fa-fire"></i> 热门讨论 TOP10</span>
            <el-button size="small" type="primary" text icon="Refresh" @click="handleRefreshHot">刷新</el-button>
          </div>
          <div class="discussion-list-scroll">
            <div v-if="hotDiscussions.length > 0" class="discussion-list">
              <div
                v-for="item in hotDiscussions"
                :key="item.id"
                class="discussion-item"
                @click="handleDiscussionClick(item)"
              >
                <div class="disc-item-main">
                  <div class="disc-title">{{ item.title }}</div>
                  <div class="disc-meta">
                    <span class="board-link" @click.stop="handleBoardLinkClick(item.boardName)">{{ item.boardName }}</span>
                    <span class="meta-sep">·</span>
                    <span class="author"><i class="fa-solid fa-user"></i> {{ item.author }}</span>
                  </div>
                </div>
                <div class="disc-stats">
                  <span class="stat-item"><i class="fa-solid fa-reply"></i> {{ item.reply_count }}</span>
                  <span class="stat-item"><i class="fa-solid fa-thumbs-up"></i> {{ item.like_count }}</span>
                  <span class="stat-time">{{ item.publish_date }}</span>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无热门讨论" :image-size="80" />
          </div>
        </el-tab-pane>

        <!-- 页签二：我的讨论 -->
        <el-tab-pane label="我的讨论" name="myDiscuss">
          <div class="discussion-header">
            <span class="discussion-title"><i class="fa-solid fa-user-pen"></i> 我的讨论</span>
            <el-button size="small" type="primary" text icon="Refresh" @click="handleRefreshMy">刷新</el-button>
          </div>
          <div class="discussion-list-scroll">
            <div v-if="myDiscussions.length > 0" class="discussion-list">
              <div
                v-for="item in myDiscussions"
                :key="item.id"
                class="discussion-item"
                @click="handleDiscussionClick(item)"
              >
                <div class="disc-item-main">
                  <div class="disc-title">{{ item.title }}</div>
                  <div class="disc-meta">
                    <span class="board-link" @click.stop="handleBoardLinkClick(item.boardName)">{{ item.boardName }}</span>
                    <span class="meta-sep">·</span>
                    <el-tag size="small" :type="item.role === '楼主' ? 'primary' : 'info'" effect="plain">{{ item.role }}</el-tag>
                  </div>
                </div>
                <div class="disc-stats">
                  <span class="stat-item"><i class="fa-solid fa-reply"></i> {{ item.reply_count }}</span>
                  <span class="stat-time">{{ item.publish_date }}</span>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无我的讨论" :image-size="80" />
          </div>
        </el-tab-pane>
      </el-tabs>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 发布讨论弹窗 -->
    <!-- LC_DYNAMIC_START: form_lc_xxtl -->
    <el-dialog
      v-model="publishDialogVisible"
      :title="`发布讨论 - ${currentBoardTitle}`"
      width="680px"
      destroy-on-close
      @close="handleDialogClose"
      class="publish-dialog"
    >
      <el-form
        ref="publishFormRef"
        :model="publishForm"
        :rules="publishRules"
        label-width="90px"
        data-lc-type="form"
        data-lc-table="lc_xxtl"
        data-lc-desc="学习讨论发布表单"
        class="publish-form"
      >
        <!-- LC_DYNAMIC_START: form_lc_xxtl_title -->
        <el-form-item label="讨论主题" prop="title" data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="讨论主题输入">
          <el-input v-model="publishForm.title" placeholder="请输入讨论主题" maxlength="200" show-word-limit />
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: form_lc_xxtl_category -->
        <el-form-item label="讨论类型" prop="category_id" data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="讨论类型选择">
          <el-select v-model="publishForm.category_id" placeholder="请选择讨论类型" style="width: 100%">
            <el-option label="课程讨论" :value="1" />
            <el-option label="答疑解惑" :value="2" />
            <el-option label="经验分享" :value="3" />
            <el-option label="培训交流" :value="4" />
            <el-option label="其他" :value="5" />
          </el-select>
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: form_lc_xxtl_content -->
        <el-form-item label="讨论内容" prop="content" data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="讨论内容输入">
          <el-input
            v-model="publishForm.content"
            type="textarea"
            :rows="6"
            placeholder="请输入讨论内容详情..."
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <el-form-item label="选项设置">
          <div class="option-row">
            <el-switch v-model="publishForm.is_anonymous" active-text="匿名发布" />
            <el-switch v-model="publishForm.allow_reply" active-text="允许回复" style="margin-left: 24px" />
            <el-switch v-model="publishForm.is_top" active-text="置顶" style="margin-left: 24px" />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="publishDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="publishLoading" @click="handlePublishSubmit">发布</el-button>
      </template>
    </el-dialog>
    <!-- LC_DYNAMIC_END -->
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search, Refresh, Edit } from '@element-plus/icons-vue';

// ==================== 左栏：课程分类树 ====================
const leftActiveTab = ref('course');
const courseCategoryTree = ref([
  {
    id: 0,
    name: '全部课程',
    courseCount: 46,
    children: []
  },
  {
    id: 1,
    name: '公共基础课程',
    courseCount: 8,
    children: []
  },
  {
    id: 2,
    name: '专业能力课程',
    courseCount: 12,
    children: []
  },
  {
    id: 3,
    name: '岗位晋升课程',
    courseCount: 6,
    children: []
  },
  {
    id: 4,
    name: '职业技能课程',
    courseCount: 9,
    children: []
  },
  {
    id: 5,
    name: '党建政工课程',
    courseCount: 4,
    children: []
  },
  {
    id: 6,
    name: '法律法规课程',
    courseCount: 3,
    children: []
  },
  {
    id: 7,
    name: '经营管理课程',
    courseCount: 2,
    children: []
  },
  {
    id: 8,
    name: '信息技术课程',
    courseCount: 2,
    children: []
  }
]);

const selectedCourseCategory = ref(0); // 默认选中"全部课程"

const handleCourseNodeClick = (data) => {
  selectedCourseCategory.value = data.id;
  loadCenterBoards();
  ElMessage.success(`已切换到分类：${data.name}`);
};

// ==================== 左栏：培训班筛选 ====================
const selectedTrainingStatus = ref('all');
const trainingKeyword = ref('');
const trainingStatusList = ref([
  { label: '全部培训班', value: 'all', count: 15 },
  { label: '进行中', value: 'ongoing', count: 5 },
  { label: '未开始', value: 'notStarted', count: 4 },
  { label: '已结束', value: 'finished', count: 6 }
]);

const handleTrainingStatusClick = (value) => {
  selectedTrainingStatus.value = value;
  loadCenterBoards();
  const label = trainingStatusList.value.find(i => i.value === value)?.label || value;
  ElMessage.success(`已筛选：${label}`);
};

const handleTrainingSearch = () => {
  loadCenterBoards();
};

// ==================== 中栏：版块列表 ====================
const centerActiveTab = ref('all');
const auditStateMap = { 0: '待审核', 1: '审核中', 2: '审核通过', 3: '已驳回' };

const allBoards = ref([
  {
    id: 1001,
    title: '公共基础课程 - 高等数学',
    boardType: 'course',
    icon: 'fa-solid fa-square-root-variable',
    iconBg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    topicCount: 23,
    replyTotal: 156,
    latestTopic: '求极限的几种常用方法讨论',
    latestTime: '2026-08-24 20:15',
    isTop: true,
    isElite: true,
    status: 0,
    audit_state: 2,
    category_id: 1,
    course_no: 'KC-GGJC-001',
    teacher: '王教授',
    duration: 32,
    is_pub: true
  },
  {
    id: 1002,
    title: '专业能力课程 - 机械制图基础',
    boardType: 'course',
    icon: 'fa-solid fa-drafting-compass',
    iconBg: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
    topicCount: 18,
    replyTotal: 89,
    latestTopic: '三视图投影关系辨析',
    latestTime: '2026-08-24 18:30',
    isTop: false,
    isElite: true,
    status: 0,
    audit_state: 2,
    category_id: 2,
    course_no: 'KC-ZYNL-003',
    teacher: '李工',
    duration: 45,
    is_pub: true
  },
  {
    id: 1003,
    title: '岗位晋升课程 - 管理沟通技巧',
    boardType: 'course',
    icon: 'fa-solid fa-comments',
    iconBg: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
    topicCount: 12,
    replyTotal: 47,
    latestTopic: '跨部门沟通中的常见误区',
    latestTime: '2026-08-24 15:45',
    isTop: false,
    isElite: false,
    status: 0,
    audit_state: 2,
    category_id: 3,
    course_no: 'KC-GWJS-002',
    teacher: '张经理',
    duration: 28,
    is_pub: true
  },
  {
    id: 1004,
    title: '职业技能课程 - Python数据分析',
    boardType: 'course',
    icon: 'fa-solid fa-python',
    iconBg: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
    topicCount: 35,
    replyTotal: 201,
    latestTopic: 'pandas合并数据集效率对比',
    latestTime: '2026-08-24 22:10',
    isTop: true,
    isElite: true,
    status: 0,
    audit_state: 2,
    category_id: 4,
    course_no: 'KC-ZYJN-007',
    teacher: '陈老师',
    duration: 60,
    is_pub: true
  },
  {
    id: 1005,
    title: '党建政工课程 - 党史专题学习',
    boardType: 'course',
    icon: 'fa-solid fa-flag',
    iconBg: 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
    topicCount: 8,
    replyTotal: 32,
    latestTopic: '长征精神对当代青年的启示',
    latestTime: '2026-08-23 09:20',
    isTop: false,
    isElite: false,
    status: 0,
    audit_state: 2,
    category_id: 5,
    course_no: 'KC-DJZG-001',
    teacher: '赵书记',
    duration: 16,
    is_pub: true
  },
  {
    id: 1006,
    title: '法律法规课程 - 合同法律实务',
    boardType: 'course',
    icon: 'fa-solid fa-scale-balanced',
    iconBg: 'linear-gradient(135deg, #30cfd0 0%, #330867 100%)',
    topicCount: 10,
    replyTotal: 41,
    latestTopic: '合同解除权的行使条件',
    latestTime: '2026-08-23 14:00',
    isTop: false,
    isElite: false,
    status: 0,
    audit_state: 1,
    category_id: 6,
    course_no: 'KC-FLFG-004',
    teacher: '钱律师',
    duration: 20,
    is_pub: true
  },
  {
    id: 2001,
    title: '培训班 - 2026年度新员工入职培训',
    boardType: 'training',
    icon: 'fa-solid fa-graduation-cap',
    iconBg: 'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
    topicCount: 20,
    replyTotal: 115,
    latestTopic: '入职后导师分配机制讨论',
    latestTime: '2026-08-24 19:30',
    isTop: true,
    isElite: true,
    pxb_start_date: '2026-08-01',
    pxb_end_date: '2026-09-30',
    pxb_audit_state: 2,
    pxb_enabled: true,
    pxb_public: true,
    pxb_code: 'PX-2026-001'
  },
  {
    id: 2002,
    title: '培训班 - 中层管理者领导力提升班',
    boardType: 'training',
    icon: 'fa-solid fa-people-roof',
    iconBg: 'linear-gradient(135deg, #ffecd2 0%, #fcb69f 100%)',
    topicCount: 15,
    replyTotal: 78,
    latestTopic: '情境领导理论应用案例',
    latestTime: '2026-08-23 16:20',
    isTop: false,
    isElite: true,
    pxb_start_date: '2026-10-15',
    pxb_end_date: '2026-12-30',
    pxb_audit_state: 2,
    pxb_enabled: true,
    pxb_public: true,
    pxb_code: 'PX-2026-012'
  },
  {
    id: 2003,
    title: '培训班 - 安全生产管理专题培训',
    boardType: 'training',
    icon: 'fa-solid fa-helmet-safety',
    iconBg: 'linear-gradient(135deg, #fddb92 0%, #d1fdff 100%)',
    topicCount: 7,
    replyTotal: 23,
    latestTopic: '特种作业安全操作规程',
    latestTime: '2026-08-22 11:45',
    isTop: false,
    isElite: false,
    pxb_start_date: '2026-07-01',
    pxb_end_date: '2026-08-15',
    pxb_audit_state: 2,
    pxb_enabled: true,
    pxb_public: true,
    pxb_code: 'PX-2026-007'
  },
  {
    id: 2004,
    title: '培训班 - 高级技术职称评审辅导班',
    boardType: 'training',
    icon: 'fa-solid fa-certificate',
    iconBg: 'linear-gradient(135deg, #c1dfc4 0%, #deecdd 100%)',
    topicCount: 5,
    replyTotal: 17,
    latestTopic: '职称申报材料准备清单',
    latestTime: '2026-08-20 10:00',
    isTop: false,
    isElite: false,
    pxb_start_date: '2026-11-01',
    pxb_end_date: '2026-12-20',
    pxb_audit_state: 1,
    pxb_enabled: true,
    pxb_public: true,
    pxb_code: 'PX-2026-015'
  }
]);

const myBoards = ref([
  {
    id: 1001,
    title: '公共基础课程 - 高等数学',
    boardType: 'course',
    icon: 'fa-solid fa-square-root-variable',
    iconBg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    topicCount: 23,
    replyTotal: 156,
    latestTopic: '求极限的几种常用方法讨论',
    latestTime: '2026-08-24 20:15',
    isTop: true,
    isElite: true,
    assignTypeLabel: '已分配'
  },
  {
    id: 1004,
    title: '职业技能课程 - Python数据分析',
    boardType: 'course',
    icon: 'fa-solid fa-python',
    iconBg: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
    topicCount: 35,
    replyTotal: 201,
    latestTopic: 'pandas合并数据集效率对比',
    latestTime: '2026-08-24 22:10',
    isTop: true,
    isElite: true,
    assignTypeLabel: '已分配'
  },
  {
    id: 2001,
    title: '培训班 - 2026年度新员工入职培训',
    boardType: 'training',
    icon: 'fa-solid fa-graduation-cap',
    iconBg: 'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
    topicCount: 20,
    replyTotal: 115,
    latestTopic: '入职后导师分配机制讨论',
    latestTime: '2026-08-24 19:30',
    isTop: true,
    isElite: true,
    assignTypeLabel: '自主报名'
  }
]);

const filteredBoards = computed(() => {
  let list = [...allBoards.value];
  // 课程分类筛选（仅影响课程类型版块）
  if (leftActiveTab.value === 'course' && selectedCourseCategory.value !== 0) {
    list = list.filter(b => {
      if (b.boardType !== 'course') return true;
      return b.category_id === selectedCourseCategory.value;
    });
  }
  // 培训班状态筛选（仅影响培训班类型版块）
  if (leftActiveTab.value === 'training') {
    list = list.filter(b => {
      if (b.boardType !== 'training') return false;
      const now = new Date('2026-08-25');
      const start = new Date(b.pxb_start_date);
      const end = new Date(b.pxb_end_date);
      if (selectedTrainingStatus.value === 'ongoing') return now >= start && now <= end;
      if (selectedTrainingStatus.value === 'notStarted') return now < start;
      if (selectedTrainingStatus.value === 'finished') return now > end;
      return true;
    });
    if (trainingKeyword.value.trim()) {
      list = list.filter(b => b.title.includes(trainingKeyword.value.trim()));
    }
  }
  // 默认：展示全部（课程+培训班）
  if (leftActiveTab.value === 'course' && selectedCourseCategory.value === 0) {
    return list;
  }
  if (leftActiveTab.value === 'training') {
    return list;
  }
  return list;
});

const loadCenterBoards = () => {
  // 模拟异步刷新 - 实际为computed自动响应
  // 此处保证交互响应即可
};

const getTrainingStatusLabel = (board) => {
  const now = new Date('2026-08-25');
  const start = new Date(board.pxb_start_date);
  const end = new Date(board.pxb_end_date);
  if (now < start) return '未开始';
  if (now > end) return '已结束';
  return '进行中';
};

const getTrainingStatusTag = (board) => {
  const label = getTrainingStatusLabel(board);
  if (label === '进行中') return 'success';
  if (label === '未开始') return 'warning';
  return 'info';
};

const handleBoardClick = (board) => {
  ElMessage.info(`跳转到「${board.title}」讨论主题列表页`);
  // 实际项目中：router.push({ path: '{template_detail_page}', query: { boardId: board.id, noLayout: 1 } })
};

// ==================== 右栏：热门讨论与我的讨论 ====================
const rightActiveTab = ref('hot');
const hotDiscussions = ref([
  {
    id: 1,
    title: '求极限的几种常用方法讨论——等价无穷小替换的边界条件',
    boardName: '公共基础课程 - 高等数学',
    author: '张同学',
    reply_count: 28,
    like_count: 56,
    view_count: 320,
    publish_date: '2026-08-24 20:15',
    is_top: true,
    is_elite: true,
    audit_state: 2
  },
  {
    id: 2,
    title: 'pandas合并数据集效率对比：merge vs concat vs join',
    boardName: '职业技能课程 - Python数据分析',
    author: '李工',
    reply_count: 35,
    like_count: 47,
    view_count: 280,
    publish_date: '2026-08-24 22:10',
    is_top: true,
    is_elite: true,
    audit_state: 2
  },
  {
    id: 3,
    title: '机械制图三视图投影关系辨析——第一角投影法详解',
    boardName: '专业能力课程 - 机械制图基础',
    author: '王同学',
    reply_count: 18,
    like_count: 29,
    view_count: 150,
    publish_date: '2026-08-24 18:30',
    is_top: false,
    is_elite: true,
    audit_state: 2
  },
  {
    id: 4,
    title: '新员工入职导师分配机制讨论——双导师制可行性分析',
    boardName: '培训班 - 2026年度新员工入职培训',
    author: '赵同学',
    reply_count: 22,
    like_count: 35,
    view_count: 210,
    publish_date: '2026-08-24 19:30',
    is_top: true,
    is_elite: true,
    audit_state: 2
  },
  {
    id: 5,
    title: '跨部门沟通中的常见误区与改进建议',
    boardName: '岗位晋升课程 - 管理沟通技巧',
    author: '钱经理',
    reply_count: 14,
    like_count: 20,
    view_count: 98,
    publish_date: '2026-08-24 15:45',
    is_top: false,
    is_elite: false,
    audit_state: 2
  },
  {
    id: 6,
    title: '长征精神对当代青年的启示——党史学习心得交流',
    boardName: '党建政工课程 - 党史专题学习',
    author: '孙同学',
    reply_count: 10,
    like_count: 32,
    view_count: 120,
    publish_date: '2026-08-23 09:20',
    is_top: false,
    is_elite: false,
    audit_state: 2
  },
  {
    id: 7,
    title: '合同解除权的行使条件与法律后果分析',
    boardName: '法律法规课程 - 合同法律实务',
    author: '周律师',
    reply_count: 9,
    like_count: 14,
    view_count: 76,
    publish_date: '2026-08-23 14:00',
    is_top: false,
    is_elite: false,
    audit_state: 2
  },
  {
    id: 8,
    title: '情境领导理论在班组管理中的实际应用',
    boardName: '培训班 - 中层管理者领导力提升班',
    author: '吴经理',
    reply_count: 16,
    like_count: 25,
    view_count: 145,
    publish_date: '2026-08-23 16:20',
    is_top: false,
    is_elite: true,
    audit_state: 2
  },
  {
    id: 9,
    title: '特种作业安全操作规程——高空作业注意事项',
    boardName: '培训班 - 安全生产管理专题培训',
    author: '郑同学',
    reply_count: 6,
    like_count: 9,
    view_count: 45,
    publish_date: '2026-08-22 11:45',
    is_top: false,
    is_elite: false,
    audit_state: 2
  },
  {
    id: 10,
    title: '职称申报材料准备清单与常见问题解答',
    boardName: '培训班 - 高级技术职称评审辅导班',
    author: '冯同学',
    reply_count: 4,
    like_count: 7,
    view_count: 38,
    publish_date: '2026-08-20 10:00',
    is_top: false,
    is_elite: false,
    audit_state: 2
  }
]);

const myDiscussions = ref([
  {
    id: 101,
    title: '关于拉格朗日中值定理的几何意义理解',
    boardName: '公共基础课程 - 高等数学',
    role: '楼主',
    reply_count: 12,
    publish_date: '2026-08-23 20:30'
  },
  {
    id: 102,
    title: 'pandas中apply和applymap的使用场景对比',
    boardName: '职业技能课程 - Python数据分析',
    role: '楼主',
    reply_count: 8,
    publish_date: '2026-08-22 14:10'
  },
  {
    id: 103,
    title: '三视图补画第三视图的简便方法分享',
    boardName: '专业能力课程 - 机械制图基础',
    role: '回复',
    reply_count: 15,
    publish_date: '2026-08-21 09:45'
  },
  {
    id: 104,
    title: '新员工入职培训心得交流——企业文化感悟',
    boardName: '培训班 - 2026年度新员工入职培训',
    role: '回复',
    reply_count: 20,
    publish_date: '2026-08-20 16:00'
  }
]);

const handleRefreshHot = () => {
  ElMessage.success('热门讨论已刷新');
  // 实际项目中重新请求接口
};

const handleRefreshMy = () => {
  ElMessage.success('我的讨论已刷新');
};

const handleDiscussionClick = (item) => {
  ElMessage.info(`打开讨论详情：${item.title}`);
  // 实际项目中：router.push({ path: '{template_detail_page}', query: { discussId: item.id, noLayout: 1 } })
};

const handleBoardLinkClick = (boardName) => {
  ElMessage.info(`跳转到版块：${boardName}`);
};

// ==================== 发布讨论弹窗 ====================
const publishDialogVisible = ref(false);
const publishLoading = ref(false);
const currentBoardTitle = ref('');
const publishFormRef = ref(null);
const publishForm = reactive({
  title: '',
  category_id: null,
  content: '',
  is_anonymous: false,
  allow_reply: true,
  is_top: false,
  is_elite: false,
  like_count: 0,
  reply_count: 0,
  view_count: 0,
  publish_date: '',
  audit_state: 2
});

const publishRules = {
  title: [{ required: true, message: '请输入讨论主题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择讨论类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入讨论内容', trigger: 'blur' }]
};

const handlePublishDiscuss = (board) => {
  currentBoardTitle.value = board.title;
  publishDialogVisible.value = true;
  // 重置表单
  publishForm.title = '';
  publishForm.category_id = null;
  publishForm.content = '';
  publishForm.is_anonymous = false;
  publishForm.allow_reply = true;
  publishForm.is_top = false;
  publishForm.is_elite = false;
  publishForm.like_count = 0;
  publishForm.reply_count = 0;
  publishForm.view_count = 0;
  publishForm.publish_date = '';
  publishForm.audit_state = 2;
  nextTick(() => {
    if (publishFormRef.value) {
      publishFormRef.value.clearValidate();
    }
  });
};

const handlePublishSubmit = async () => {
  if (!publishFormRef.value) return;
  await publishFormRef.value.validate(async (valid) => {
    if (!valid) return;
    publishLoading.value = true;
    try {
      // 模拟提交：新增学习讨论(lc_xxtl)记录
      publishForm.publish_date = new Date().toISOString().slice(0, 16).replace('T', ' ');
      const newTopic = {
        id: Date.now(),
        title: publishForm.title,
        boardName: currentBoardTitle.value,
        author: '当前用户',
        reply_count: 0,
        like_count: 0,
        view_count: 0,
        publish_date: publishForm.publish_date,
        is_top: publishForm.is_top,
        is_elite: publishForm.is_elite,
        audit_state: publishForm.audit_state
      };
      hotDiscussions.value.unshift(newTopic);
      myDiscussions.value.unshift({
        id: newTopic.id,
        title: newTopic.title,
        boardName: newTopic.boardName,
        role: '楼主',
        reply_count: 0,
        publish_date: newTopic.publish_date
      });
      ElMessage.success('发布成功！');
      publishDialogVisible.value = false;
      // 刷新版块统计数据
      loadCenterBoards();
    } catch (error) {
      ElMessage.error('发布失败，请重试');
    } finally {
      publishLoading.value = false;
    }
  });
};

const handleDialogClose = () => {
  // 弹窗关闭统一刷新（无论保存成功、取消、点X、遮罩关闭）
  loadCenterBoards();
  if (publishFormRef.value) {
    publishFormRef.value.clearValidate();
  }
};

// ==================== 自动刷新定时器 ====================
let autoRefreshTimer = null;

const startAutoRefresh = () => {
  autoRefreshTimer = setInterval(() => {
    handleRefreshHot();
    handleRefreshMy();
  }, 60000); // 每分钟自动刷新
};

// ==================== 生命周期 ====================
onMounted(() => {
  // 默认选中"全部课程"，中栏显示全部有效课程版块
  selectedCourseCategory.value = 0;
  loadCenterBoards();
  startAutoRefresh();
});

onUnmounted(() => {
  if (autoRefreshTimer) {
    clearInterval(autoRefreshTimer);
    autoRefreshTimer = null;
  }
});
</script>

<style scoped>
.community-page {
  display: flex;
  gap: 12px;
  height: 100%;
  width: 100%;
  padding: 8px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}

/* ========== 三栏布局 ========== */
.left-panel,
.center-panel,
.right-panel {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
}

.left-panel {
  width: 22%;
  min-width: 220px;
}

.center-panel {
  flex: 1;
  min-width: 0;
}

.right-panel {
  width: 28%;
  min-width: 280px;
}

/* ========== 页签样式 ========== */
.panel-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 0 8px;
}

.panel-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 8px 0;
  flex-shrink: 0;
}

.panel-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.panel-tabs :deep(.el-tab-pane) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

/* ========== 左栏 - 课程分类树 ========== */
.tree-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #c0c4cc transparent;
}

.tree-header {
  padding: 12px 8px 6px;
  flex-shrink: 0;
}

.tree-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.tree-title i {
  margin-right: 6px;
  color: #667eea;
}

.filter-tree {
  flex: 1;
  overflow-y: auto;
  background: transparent;
}

.tree-node {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding-right: 8px;
  gap: 8px;
}

.node-name {
  font-size: 13px;
  color: #303133;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.node-count {
  flex-shrink: 0;
  font-size: 11px;
}

/* ========== 左栏 - 培训班筛选 ========== */
.training-filter {
  height: 100%;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #c0c4cc transparent;
  padding: 4px 0;
}

.filter-group {
  margin-bottom: 16px;
}

.filter-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 8px 4px 6px;
}

.filter-title i {
  margin-right: 6px;
  color: #4facfe;
}

.filter-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 2px;
}

.filter-item:hover {
  background: #f0f2f5;
}

.filter-item.active {
  background: #e8f4ff;
  border-left: 3px solid #409eff;
}

.filter-name {
  font-size: 13px;
  color: #303133;
}

.search-group {
  padding: 0 4px;
}

.keyword-input {
  margin-top: 8px;
}

/* ========== 中栏 - 版块列表 ========== */
.board-list-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #c0c4cc transparent;
  padding: 4px 2px;
}

.board-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-bottom: 8px;
}

.board-card {
  border: 1px solid #e8ecf0;
  border-radius: 10px;
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.25s;
  background: #fafbfc;
  position: relative;
}

.board-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.15);
  transform: translateY(-1px);
}

.board-card-header {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.board-icon {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #fff;
  font-size: 18px;
}

.board-info {
  flex: 1;
  min-width: 0;
}

.board-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.board-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #909399;
  flex-wrap: wrap;
  align-items: center;
}

.meta-item i {
  margin-right: 3px;
  font-size: 11px;
}

.board-tags {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
  flex-shrink: 0;
  max-width: 40%;
  justify-content: flex-end;
}

.board-card-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e0e0e0;
}

.latest-topic {
  flex: 1;
  font-size: 12px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.latest-topic i {
  margin-right: 4px;
  color: #409eff;
}

.latest-time {
  font-size: 12px;
  color: #909399;
  flex-shrink: 0;
}

.publish-btn {
  flex-shrink: 0;
  font-size: 12px;
}

/* ========== 右栏 - 讨论列表 ========== */
.discussion-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 4px;
  flex-shrink: 0;
  border-bottom: 1px solid #f0f2f5;
  margin-bottom: 4px;
}

.discussion-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.discussion-title i {
  margin-right: 6px;
  color: #f56c6c;
}

.discussion-list-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #c0c4cc transparent;
}

.discussion-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.discussion-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  border-bottom: 1px solid #f5f5f5;
}

.discussion-item:hover {
  background: #f5f7fa;
}

.disc-item-main {
  flex: 1;
  min-width: 0;
}

.disc-title {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 3px;
}

.disc-meta {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.board-link {
  color: #409eff;
  cursor: pointer;
  font-size: 12px;
}

.board-link:hover {
  text-decoration: underline;
}

.meta-sep {
  color: #c0c4cc;
}

.author i {
  font-size: 10px;
  margin-right: 2px;
}

.disc-stats {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 3px;
  flex-shrink: 0;
}

.stat-item {
  font-size: 11px;
  color: #909399;
}

.stat-item i {
  margin-right: 2px;
}

.stat-time {
  font-size: 11px;
  color: #c0c4cc;
}

/* ========== 发布讨论弹窗 ========== */
.publish-form {
  padding: 8px 4px;
}

.option-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

/* ========== 滚动条美化 ========== */
.board-list-scroll::-webkit-scrollbar,
.discussion-list-scroll::-webkit-scrollbar,
.tree-container::-webkit-scrollbar,
.training-filter::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.board-list-scroll::-webkit-scrollbar-thumb,
.discussion-list-scroll::-webkit-scrollbar-thumb,
.tree-container::-webkit-scrollbar-thumb,
.training-filter::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}

.board-list-scroll::-webkit-scrollbar-track,
.discussion-list-scroll::-webkit-scrollbar-track,
.tree-container::-webkit-scrollbar-track,
.training-filter::-webkit-scrollbar-track {
  background: transparent;
}

/* ========== 响应式 ========== */
@media (max-width: 1200px) {
  .left-panel {
    width: 20%;
    min-width: 180px;
  }
  .right-panel {
    width: 24%;
    min-width: 220px;
  }
  .board-tags {
    max-width: 35%;
  }
}

@media (max-width: 900px) {
  .community-page {
    flex-direction: column;
    overflow-y: auto;
  }
  .left-panel,
  .center-panel,
  .right-panel {
    width: 100%;
    min-width: unset;
    height: auto;
    min-height: 300px;
  }
}
</style>