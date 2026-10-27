<template>
  <div class="portal-home" :style="{ minHeight: '100vh', background: '#f0f5fa' }">
    <!-- 顶部导航条 + HERO区 -->
    <div class="hero-nav-wrapper">
      <!-- 导航条 -->
      <header class="top-navbar">
        <div class="navbar-inner">
          <div class="navbar-left">
            <span class="system-logo">
              <i class="fa-solid fa-graduation-cap"></i>
            </span>
            <span class="system-name">智学云平台</span>
          </div>
          <nav class="navbar-menu">
            <div class="nav-item" v-for="(menu, mi) in navMenus" :key="mi" @mouseenter="showDropdown(mi)" @mouseleave="hideDropdown">
              <span class="nav-label">
                <i :class="menu.icon"></i>
                {{ menu.label }}
                <i class="fa-solid fa-chevron-down nav-arrow"></i>
              </span>
              <div class="dropdown-panel" :class="{ 'dropdown-visible': dropdownIndex === mi }">
                <div class="dropdown-item" v-for="(sub, si) in menu.children" :key="si" @click="handleNavClick(menu, sub)">
                  <i :class="sub.icon"></i>
                  {{ sub.label }}
                </div>
              </div>
            </div>
          </nav>
          <div class="navbar-actions">
            <button class="btn-login" @click="showLoginDialog = true">
              <i class="fa-solid fa-sign-in-alt"></i> 登录
            </button>
            <button class="btn-register" @click="showRegisterDialog = true">
              <i class="fa-solid fa-user-plus"></i> 注册
            </button>
          </div>
        </div>
      </header>
      <!-- HERO区 -->
      <section class="hero-section" id="hero-section">
        <div class="hero-bg-grid"></div>
        <div class="hero-particles" v-for="i in 20" :key="'p' + i" :style="getParticleStyle(i)"></div>
        <div class="hero-left">
          <h1 class="hero-title">在线学习考试系统</h1>
          <p class="hero-subtitle">企业培训与考试一体化解决方案</p>
          <div class="hero-buttons">
            <button class="btn-hero-primary" @click="scrollToSection('course-section')">
              <i class="fa-solid fa-book-open"></i> 浏览课程
            </button>
            <button class="btn-hero-secondary" @click="goToExamEntry">
              <i class="fa-solid fa-pen-to-square"></i> 进入考场
            </button>
          </div>
        </div>
        <div class="hero-right">
          <div class="tech-animation">
            <div class="orbit orbit-1"></div>
            <div class="orbit orbit-2"></div>
            <div class="orbit orbit-3"></div>
            <div class="core-sphere">
              <i class="fa-solid fa-brain"></i>
            </div>
            <div class="data-ring ring-a"></div>
            <div class="data-ring ring-b"></div>
            <div class="floating-dot dot-1"></div>
            <div class="floating-dot dot-2"></div>
            <div class="floating-dot dot-3"></div>
            <div class="floating-dot dot-4"></div>
            <div class="neon-line line-1"></div>
            <div class="neon-line line-2"></div>
          </div>
        </div>
      </section>
    </div>

    <!-- 通知公告区 -->
    <section class="section-block notice-section" id="notice-section">
      <div class="section-body">
        <div class="notice-left">
          <el-carousel :interval="4500" height="100%" arrow="hover" indicator-position="none" class="notice-carousel">
            <el-carousel-item v-for="(notice, ni) in hotNotices" :key="ni">
              <div class="notice-slide" :style="{ background: notice.gradient }" @click="goToDetail('notice', notice)">
                <div class="slide-grid-overlay"></div>
                <div class="slide-icon">
                  <i :class="notice.icon"></i>
                </div>
                <div class="slide-content">
                  <h3 class="slide-title">{{ notice.title }}</h3>
                  <p class="slide-summary">{{ notice.summary }}</p>
                  <span class="slide-date">{{ notice.publish_date }}</span>
                </div>
              </div>
            </el-carousel-item>
          </el-carousel>
        </div>
        <div class="notice-right">
          <div class="notice-tabs-row">
            <div class="tabs-group">
              <span class="tab-item" :class="{ active: noticeTab === 'all' }" @click="noticeTab = 'all'">全部</span>
              <span class="tab-item" :class="{ active: noticeTab === 'notice' }" @click="noticeTab = 'notice'">通知</span>
              <span class="tab-item" :class="{ active: noticeTab === 'announce' }" @click="noticeTab = 'announce'">公告</span>
            </div>
            <span class="more-link" @click="goToChannel('notice')">
              更多 <i class="fa-solid fa-arrow-right"></i>
            </span>
          </div>
          <div class="notice-list-wrap">
            <div class="notice-first-card" @click="goToDetail('notice', filteredNotices[0])" v-if="filteredNotices.length > 0">
              <h4 class="notice-first-title">{{ filteredNotices[0].title }}</h4>
              <p class="notice-first-summary">{{ filteredNotices[0].summary }}</p>
            </div>
            <div class="notice-compact-list" v-for="(notice, idx) in filteredNotices.slice(1, 6)" :key="'n' + idx" @click="goToDetail('notice', notice)">
              <span class="compact-title">{{ notice.title }}</span>
              <span class="compact-date">{{ notice.publish_date }}</span>
              <span class="urgency-tag mini" :class="'urgency-' + (notice.urgency || 'normal')">{{ getUrgencyText(notice.urgency) }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 新闻资讯区 -->
    <section class="section-block news-section" id="news-section">
      <div class="section-title-row">
        <span class="title-icon"><i class="fa-solid fa-newspaper"></i></span>
        <span class="title-name">新闻资讯</span>
        <span class="more-link" @click="goToChannel('news')">更多 <i class="fa-solid fa-arrow-right"></i></span>
      </div>
      <div class="section-body news-body">
        <div class="news-left">
          <div class="news-cover cover-gradient-1" @click="goToDetail('news', newsData[0])" v-if="newsData.length > 0">
            <span v-if="newsData[0].is_top || newsData[0].is_recommend" class="highlight-badge">
              <i class="fa-solid fa-star"></i> {{ newsData[0].is_top ? '置顶' : '推荐' }}
            </span>
            <div class="cover-icon"><i class="fa-solid fa-images"></i></div>
          </div>
          <div class="news-info" @click="goToDetail('news', newsData[0])" v-if="newsData.length > 0">
            <h4 class="news-title-left">{{ newsData[0].title }}</h4>
            <p class="news-summary-left">{{ newsData[0].summary }}</p>
            <div class="news-meta">
              <span><i class="fa-solid fa-user"></i> {{ newsData[0].news_source }}</span>
              <span><i class="fa-solid fa-feather"></i> {{ newsData[0].news_author }}</span>
              <span><i class="fa-solid fa-calendar"></i> {{ newsData[0].publish_date }}</span>
            </div>
          </div>
        </div>
        <div class="news-right">
          <div class="news-mini-item" v-for="(news, idx) in newsData.slice(1, 3)" :key="'news' + idx" @click="goToDetail('news', news)">
            <div class="mini-text">
              <h4 class="mini-title">{{ news.title }}</h4>
              <p class="mini-summary">{{ news.summary }}</p>
              <div class="news-meta">
                <span><i class="fa-solid fa-user"></i> {{ news.news_source }}</span>
                <span><i class="fa-solid fa-feather"></i> {{ news.news_author }}</span>
                <span><i class="fa-solid fa-calendar"></i> {{ news.publish_date }}</span>
              </div>
            </div>
            <div class="mini-cover" :class="'cover-gradient-' + (idx + 2)">
              <span v-if="news.is_top || news.is_recommend" class="highlight-badge small">
                <i class="fa-solid fa-star"></i>
              </span>
              <div class="cover-icon"><i class="fa-solid fa-image"></i></div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 网络课程资源区 -->
    <section class="section-block course-section" id="course-section">
      <div class="section-title-row">
        <span class="title-icon"><i class="fa-solid fa-video"></i></span>
        <span class="title-name">网络课程资源</span>
        <span class="more-link" @click="goToChannel('course')">更多 <i class="fa-solid fa-arrow-right"></i></span>
      </div>
      <div class="section-body">
        <div class="course-grid">
          <div class="course-card" v-for="(course, ci) in courseData" :key="'c' + ci" @click="goToDetail('course', course)">
            <div class="course-cover" :class="'cover-gradient-' + ((ci % 5) + 1)">
              <div class="cover-icon"><i class="fa-solid fa-play-circle"></i></div>
              <span class="course-price">{{ course.price > 0 ? '¥' + course.price : '免费' }}</span>
            </div>
            <div class="course-info">
              <h4 class="course-name">{{ course.title }}</h4>
              <div class="course-meta">
                <span><i class="fa-solid fa-chalkboard-user"></i> {{ course.teacher }}</span>
                <span><i class="fa-solid fa-clock"></i> {{ course.duration }}分钟</span>
              </div>
              <div class="course-bottom">
                <span class="hot-score"><i class="fa-solid fa-fire"></i> {{ course.hot_score }}分</span>
                <button class="btn-learn" @click.stop="startLearning(course)">开始学习</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 网上培训班资源区 -->
    <section class="section-block train-section" id="train-section">
      <div class="section-title-row">
        <span class="title-icon"><i class="fa-solid fa-users"></i></span>
        <span class="title-name">网上培训班资源</span>
        <span class="more-link" @click="goToChannel('train')">更多 <i class="fa-solid fa-arrow-right"></i></span>
      </div>
      <div class="section-body">
        <div class="train-grid">
          <div class="train-card" v-for="(train, ti) in trainData" :key="'t' + ti" @click="goToDetail('train', train)">
            <div class="train-cover" :class="'cover-gradient-' + ((ti % 4) + 3)">
              <div class="cover-icon"><i class="fa-solid fa-building-columns"></i></div>
            </div>
            <div class="train-info">
              <h4 class="train-title">{{ train.title }}</h4>
              <div class="train-meta">
                <span><i class="fa-solid fa-gears"></i> {{ train.pxb_mode }}</span>
                <span><i class="fa-solid fa-calendar-range"></i> {{ train.pxb_start_date }} ~ {{ train.pxb_end_date }}</span>
                <span><i class="fa-solid fa-chart-line"></i> 进度 {{ train.pxb_pxjd }}%</span>
                <span><i class="fa-solid fa-user-group"></i> 上限 {{ train.pxb_max_students }}人</span>
              </div>
              <div class="train-progress">
                <div class="progress-bar-bg">
                  <div class="progress-bar-fill" :style="{ width: train.pxb_pxjd + '%' }"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 在线考场资源区 -->
    <section class="section-block exam-section" id="exam-section">
      <div class="section-title-row">
        <span class="title-icon"><i class="fa-solid fa-file-pen"></i></span>
        <span class="title-name">在线考场资源</span>
        <span class="more-link" @click="goToChannel('exam')">更多 <i class="fa-solid fa-arrow-right"></i></span>
      </div>
      <div class="section-body">
        <div class="exam-timeline">
          <div class="exam-timeline-item" v-for="(exam, ei) in examData" :key="'e' + ei" @click="goToDetail('exam', exam)">
            <div class="timeline-dot" :class="exam.status === '进行中' ? 'dot-active' : ''">
              <i class="fa-solid fa-circle"></i>
            </div>
            <div class="exam-card">
              <div class="exam-card-top">
                <h4 class="exam-title">{{ exam.title }}</h4>
                <span class="exam-status" :class="'status-' + exam.statusClass">{{ exam.status }}</span>
              </div>
              <div class="exam-meta">
                <span><i class="fa-solid fa-hourglass-half"></i> 时长：{{ exam.kssc }}分钟</span>
                <span><i class="fa-solid fa-check-circle"></i> 及格分：{{ exam.jgfz }}分</span>
                <span><i class="fa-solid fa-trophy"></i> 总分：{{ exam.zgfz }}分</span>
                <span><i class="fa-solid fa-clock"></i> 开始：{{ exam.kssj }}</span>
              </div>
              <button class="btn-enter-exam" @click.stop="enterExam(exam)">
                <i class="fa-solid fa-door-open"></i> 进入考场
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 页面操作演示动画区 -->
    <section class="section-block demo-section" id="demo-section">
      <div class="section-title-row">
        <span class="title-icon"><i class="fa-solid fa-wand-magic-sparkles"></i></span>
        <span class="title-name">页面操作演示</span>
        <span class="more-link"><i class="fa-solid fa-arrows-rotate"></i></span>
      </div>
      <div class="section-body">
        <div class="demo-animation-wrap">
          <div class="demo-step" v-for="(step, di) in demoSteps" :key="'d' + di" :style="{ animationDelay: (di * 0.5) + 's' }">
            <div class="demo-step-icon" :class="'gradient-' + ((di % 4) + 1)">
              <i :class="step.icon"></i>
            </div>
            <span class="demo-step-text">{{ step.text }}</span>
            <span class="demo-step-arrow" v-if="di < demoSteps.length - 1"><i class="fa-solid fa-arrow-right"></i></span>
          </div>
        </div>
      </div>
    </section>

    <!-- 公共底部区 -->
    <footer class="public-footer">
      <div class="footer-inner">
        <div class="footer-col footer-about">
          <h4 class="footer-title"><i class="fa-solid fa-graduation-cap"></i> 智学云平台</h4>
          <p>一站式在线学习与考试解决方案，为企业培训赋能。</p>
        </div>
        <div class="footer-col">
          <h4 class="footer-title">快速链接</h4>
          <ul>
            <li @click="goToChannel('course')">网络课程</li>
            <li @click="goToChannel('train')">网上培训班</li>
            <li @click="goToChannel('exam')">在线考试</li>
            <li @click="goToChannel('news')">新闻资讯</li>
          </ul>
        </div>
        <div class="footer-col">
          <h4 class="footer-title">联系方式</h4>
          <ul>
            <li><i class="fa-solid fa-phone"></i> 400-888-6666</li>
            <li><i class="fa-solid fa-envelope"></i> support@zhixue.com</li>
            <li><i class="fa-solid fa-location-dot"></i> 北京市海淀区科技园区</li>
          </ul>
        </div>
        <div class="footer-col">
          <h4 class="footer-title">关于我们</h4>
          <ul>
            <li>公司简介</li>
            <li>加入我们</li>
            <li>隐私政策</li>
            <li>服务条款</li>
          </ul>
        </div>
      </div>
      <div class="footer-copyright">
        <span>© 2026 智学云平台 - 在线学习考试系统 | 版权所有</span>
      </div>
    </footer>

    <!-- 登录弹窗 -->
    <el-dialog v-model="showLoginDialog" title="用户登录" width="420px" :close-on-click-modal="false" append-to-body>
      <div class="dialog-form">
        <div class="form-item">
          <label>账号</label>
          <el-input v-model="loginForm.username" placeholder="请输入用户账号" prefix-icon="User" />
        </div>
        <div class="form-item">
          <label>密码</label>
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" prefix-icon="Lock" show-password />
        </div>
        <div class="form-actions">
          <el-button type="primary" @click="handleLogin" :loading="loginLoading">
            <i class="fa-solid fa-sign-in-alt"></i> 登录
          </el-button>
          <el-button @click="showLoginDialog = false">取消</el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 注册弹窗 -->
    <el-dialog v-model="showRegisterDialog" title="用户注册" width="450px" :close-on-click-modal="false" append-to-body>
      <div class="dialog-form">
        <div class="form-item">
          <label>用户账号</label>
          <el-input v-model="registerForm.username" placeholder="请输入用户账号" prefix-icon="User" />
        </div>
        <div class="form-item">
          <label>用户昵称</label>
          <el-input v-model="registerForm.nickname" placeholder="请输入用户昵称" prefix-icon="Avatar" />
        </div>
        <div class="form-item">
          <label>邮箱</label>
          <el-input v-model="registerForm.email" placeholder="请输入邮箱" prefix-icon="Message" />
        </div>
        <div class="form-item">
          <label>手机号码</label>
          <el-input v-model="registerForm.phone" placeholder="请输入手机号码" prefix-icon="Phone" />
        </div>
        <div class="form-item">
          <label>密码</label>
          <el-input v-model="registerForm.password" type="password" placeholder="请输入密码" prefix-icon="Lock" show-password />
        </div>
        <div class="form-actions">
          <el-button type="primary" @click="handleRegister" :loading="registerLoading">
            <i class="fa-solid fa-user-plus"></i> 注册
          </el-button>
          <el-button @click="showRegisterDialog = false">取消</el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 耗时操作进度弹窗 -->
    <el-dialog v-model="showProgressDialog" title="操作进度" width="380px" :close-on-click-modal="false" append-to-body>
      <div class="progress-dialog-body">
        <el-progress :percentage="progressPercent" :stroke-width="18" :text-inside="true" :status="progressStatus" />
        <p class="progress-tip">{{ progressTip }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, onUnmounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox, ElNotification, ElLoading } from 'element-plus';

const route = useRoute();
const router = useRouter();

// 页面meta信息
const pageMeta = reactive({
  title: '门户网站首页_工作门户_门户网站_在线学习考试系统',
  description: '本页面是在线学习考试系统工作门户的门户网站首页，集中展示通知公告、新闻资讯、网络课程、网上培训班和在线考场资源，以蓝色科技风格提供课程浏览、培训查询、考试入口与互动交流的一体化访问服务，方便用户快速进入学习与考试相关功能。',
  keywords: '在线学习考试系统、工作门户、门户网站首页、通知公告、新闻资讯、网络课程、网上培训班、在线考试'
});

// 导航菜单
const navMenus = ref([
  { label: '首页', icon: 'fa-solid fa-house', children: [{ label: '平台首页', icon: 'fa-solid fa-house' }, { label: '工作台', icon: 'fa-solid fa-briefcase' }] },
  { label: '新闻资讯', icon: 'fa-solid fa-newspaper', children: [{ label: '全部新闻', icon: 'fa-solid fa-list' }, { label: '行业动态', icon: 'fa-solid fa-chart-line' }, { label: '平台公告', icon: 'fa-solid fa-bullhorn' }] },
  { label: '通知公告', icon: 'fa-solid fa-bell', children: [{ label: '全部通知', icon: 'fa-solid fa-bell' }, { label: '紧急通知', icon: 'fa-solid fa-triangle-exclamation' }, { label: '普通公告', icon: 'fa-solid fa-circle-info' }] },
  { label: '网络课程', icon: 'fa-solid fa-video', children: [{ label: '全部课程', icon: 'fa-solid fa-book' }, { label: '热门课程', icon: 'fa-solid fa-fire' }, { label: '最新课程', icon: 'fa-solid fa-clock' }, { label: '免费课程', icon: 'fa-solid fa-gift' }] },
  { label: '网上培训班', icon: 'fa-solid fa-users', children: [{ label: '全部培训班', icon: 'fa-solid fa-users' }, { label: '正在进行', icon: 'fa-solid fa-play' }, { label: '即将开始', icon: 'fa-solid fa-hourglass-start' }, { label: '已结束', icon: 'fa-solid fa-flag-checkered' }] },
  { label: '在线考试', icon: 'fa-solid fa-file-pen', children: [{ label: '全部考场', icon: 'fa-solid fa-building' }, { label: '进行中', icon: 'fa-solid fa-play-circle' }, { label: '即将开始', icon: 'fa-solid fa-clock' }, { label: '已结束', icon: 'fa-solid fa-check-double' }] },
  { label: '互动交流', icon: 'fa-solid fa-comments', children: [{ label: '学习讨论', icon: 'fa-solid fa-comment-dots' }, { label: '学习笔记', icon: 'fa-solid fa-note-sticky' }, { label: '课程申请', icon: 'fa-solid fa-paper-plane' }] }
]);

const dropdownIndex = ref(-1);
const showDropdown = (idx) => { dropdownIndex.value = idx; };
const hideDropdown = () => { dropdownIndex.value = -1; };

const handleNavClick = (menu, sub) => {
  dropdownIndex.value = -1;
  if (sub.label.includes('课程')) {
    scrollToSection('course-section');
  } else if (sub.label.includes('考场') || sub.label.includes('考试')) {
    scrollToSection('exam-section');
  } else if (sub.label.includes('培训班')) {
    scrollToSection('train-section');
  } else if (sub.label.includes('新闻')) {
    scrollToSection('news-section');
  } else if (sub.label.includes('通知') || sub.label.includes('公告')) {
    scrollToSection('notice-section');
  } else {
    ElMessage.info('正在跳转到' + sub.label + '页面...');
  }
};

// HERO区粒子样式
const getParticleStyle = (i) => {
  const size = Math.random() * 5 + 2;
  const left = Math.random() * 100;
  const top = Math.random() * 100;
  const delay = Math.random() * 5;
  const duration = Math.random() * 8 + 6;
  const opacity = Math.random() * 0.5 + 0.2;
  return {
    width: size + 'px',
    height: size + 'px',
    left: left + '%',
    top: top + '%',
    animationDelay: delay + 's',
    animationDuration: duration + 's',
    opacity: opacity,
    background: 'rgba(255,255,255,' + opacity + ')'
  };
};

// 通知公告数据
const hotNotices = ref([
  { id: 1, title: '关于2026年第四季度在线考试安排的通知', summary: '各单位请提前做好考试报名工作，确保考试顺利进行。', publish_date: '2026-09-01', urgency: 'urgent', icon: 'fa-solid fa-triangle-exclamation', gradient: 'linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 50%, #3a7bd5 100%)' },
  { id: 2, title: '平台系统升级维护公告', summary: '平台将于本周六凌晨进行系统升级维护，届时部分功能暂不可用。', publish_date: '2026-08-28', urgency: 'important', icon: 'fa-solid fa-circle-info', gradient: 'linear-gradient(135deg, #0f4d8a 0%, #1e6fc2 50%, #4a90d9 100%)' },
  { id: 3, title: '新课程上线：人工智能导论', summary: '全新AI系列课程已上线，欢迎各位学员报名学习。', publish_date: '2026-08-25', urgency: 'normal', icon: 'fa-solid fa-video', gradient: 'linear-gradient(135deg, #1e5799 0%, #2989d8 50%, #7db9e8 100%)' }
]);

const noticeList = ref([
  { id: 4, title: '2026年度在线学习学分统计工作开始', summary: '请各单位于9月30日前完成学分统计上报工作。', publish_date: '2026-09-02', urgency: 'important', type: 'notice' },
  { id: 5, title: '关于开展网络安全知识专项培训的通知', summary: '全体人员需参加网络安全知识培训并完成考核。', publish_date: '2026-09-01', urgency: 'urgent', type: 'notice' },
  { id: 6, title: '9月份在线考试报名通道开启', summary: '报名时间：9月1日至9月15日，请及时报名。', publish_date: '2026-08-30', urgency: 'normal', type: 'notice' },
  { id: 7, title: '平台新增智能推荐课程功能', summary: '根据学习记录智能推荐相关课程资源。', publish_date: '2026-08-26', urgency: 'normal', type: 'announce' },
  { id: 8, title: '关于优化在线考试防作弊机制的通知', summary: '引入AI监考技术，提升考试公平性和规范性。', publish_date: '2026-08-22', urgency: 'important', type: 'notice' },
  { id: 9, title: '国庆节期间平台服务安排公告', summary: '国庆期间平台正常运行，技术支持服务时间调整。', publish_date: '2026-08-20', urgency: 'normal', type: 'announce' }
]);

const noticeTab = ref('all');
const filteredNotices = computed(() => {
  if (noticeTab.value === 'all') return noticeList.value;
  return noticeList.value.filter(n => n.type === noticeTab.value);
});

const getUrgencyText = (urgency) => {
  const map = { 'urgent': '紧急', 'important': '重要', 'normal': '普通' };
  return map[urgency] || '普通';
};

// 新闻资讯数据
const newsData = ref([
  { id: 1, title: '智学云平台荣获2026年度最佳在线教育解决方案奖', summary: '在刚刚结束的2026年企业数字化转型峰会上，智学云平台凭借卓越的产品体验和领先的技术架构，荣获年度最佳在线教育解决方案奖。这标志着我们在企业在线学习与考试领域的技术实力获得了行业的高度认可。', news_source: '智学云科技', news_author: '张明', publish_date: '2026-09-03', is_top: true, is_recommend: true },
  { id: 2, title: 'AI赋能在线教育：智能出题与学情分析新突破', summary: '平台正式推出基于大语言模型的智能出题功能，可根据知识点自动生成高质量试题，同时提供多维度的学情分析报告。', news_source: '教育科技报', news_author: '李华', publish_date: '2026-09-02', is_top: false, is_recommend: true },
  { id: 3, title: '企业培训数字化转型趋势报告发布', summary: '报告显示，超过85%的企业正在加速推进培训体系的数字化升级，在线学习已成为主流方式。', news_source: '中国教育在线', news_author: '王芳', publish_date: '2026-09-01', is_top: false, is_recommend: false }
]);

// 课程数据
const courseData = ref([
  { id: 1, title: '前端开发工程师实战课程', teacher: '张明', duration: 480, hot_score: 4.8, price: 299, cover: '' },
  { id: 2, title: 'Python数据分析从入门到精通', teacher: '李华', duration: 360, hot_score: 4.7, price: 259, cover: '' },
  { id: 3, title: '人工智能与机器学习导论', teacher: '王强', duration: 520, hot_score: 4.9, price: 399, cover: '' },
  { id: 4, title: '企业项目管理实战训练营', teacher: '赵敏', duration: 300, hot_score: 4.6, price: 199, cover: '' },
  { id: 5, title: '网络安全基础与攻防技术', teacher: '陈杰', duration: 420, hot_score: 4.8, price: 349, cover: '' },
  { id: 6, title: 'Java后端开发全栈教程', teacher: '刘洋', duration: 600, hot_score: 4.5, price: 329, cover: '' },
  { id: 7, title: 'UI/UX设计思维与方法论', teacher: '孙丽', duration: 240, hot_score: 4.4, price: 159, cover: '' },
  { id: 8, title: '云计算与DevOps实践', teacher: '周涛', duration: 380, hot_score: 4.7, price: 289, cover: '' }
]);

// 培训班数据（扩充到6条）
const trainData = ref([
  { id: 1, title: '2026年秋季新员工入职培训班', pxb_mode: '线上直播', pxb_start_date: '2026-09-10', pxb_end_date: '2026-09-30', pxb_pxjd: 0, pxb_max_students: 100 },
  { id: 2, title: '中层管理者领导力提升研修班', pxb_mode: '混合式培训', pxb_start_date: '2026-09-05', pxb_end_date: '2026-10-20', pxb_pxjd: 35, pxb_max_students: 50 },
  { id: 3, title: '安全生产与应急管理专题培训', pxb_mode: '线下集中', pxb_start_date: '2026-09-15', pxb_end_date: '2026-09-20', pxb_pxjd: 0, pxb_max_students: 80 },
  { id: 4, title: '数字化转型与创新思维培训班', pxb_mode: '线上录播', pxb_start_date: '2026-10-01', pxb_end_date: '2026-11-30', pxb_pxjd: 0, pxb_max_students: 200 },
  { id: 5, title: '高潜人才加速培养计划', pxb_mode: '混合式培训', pxb_start_date: '2026-09-20', pxb_end_date: '2026-12-30', pxb_pxjd: 0, pxb_max_students: 40 },
  { id: 6, title: '企业文化与价值观共识营', pxb_mode: '线下集中', pxb_start_date: '2026-09-25', pxb_end_date: '2026-09-28', pxb_pxjd: 0, pxb_max_students: 60 }
]);

// 考场数据
const examData = ref([
  { id: 1, title: '2026年网络安全知识考核', kssc: 60, jgfz: 60, zgfz: 100, kssj: '2026-09-08 09:00', status: '即将开始', statusClass: 'upcoming' },
  { id: 2, title: 'Python编程能力认证考试', kssc: 120, jgfz: 70, zgfz: 100, kssj: '2026-09-12 14:00', status: '即将开始', statusClass: 'upcoming' },
  { id: 3, title: '项目管理师资格模拟考试', kssc: 90, jgfz: 60, zgfz: 120, kssj: '2026-09-05 10:00', status: '已结束', statusClass: 'ended' },
  { id: 4, title: '企业安全知识专项考试', kssc: 45, jgfz: 50, zgfz: 100, kssj: '2026-09-18 15:00', status: '即将开始', statusClass: 'upcoming' },
  { id: 5, title: '数据分析师技能测评考试', kssc: 150, jgfz: 72, zgfz: 120, kssj: '2026-09-20 09:30', status: '即将开始', statusClass: 'upcoming' }
]);

// 演示步骤
const demoSteps = ref([
  { icon: 'fa-solid fa-user-check', text: '用户登录' },
  { icon: 'fa-solid fa-book-open', text: '浏览课程' },
  { icon: 'fa-solid fa-video', text: '在线学习' },
  { icon: 'fa-solid fa-file-pen', text: '参加考试' },
  { icon: 'fa-solid fa-chart-bar', text: '查看成绩' }
]);

// 登录/注册弹窗
const showLoginDialog = ref(false);
const showRegisterDialog = ref(false);
const loginLoading = ref(false);
const registerLoading = ref(false);

const loginForm = reactive({ username: '', password: '' });
const registerForm = reactive({ username: '', nickname: '', email: '', phone: '', password: '' });

const handleLogin = () => {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请输入用户名和密码');
    return;
  }
  loginLoading.value = true;
  setTimeout(() => {
    loginLoading.value = false;
    showLoginDialog.value = false;
    ElMessage.success('登录成功！欢迎回来');
    loginForm.username = '';
    loginForm.password = '';
  }, 1500);
};

const handleRegister = () => {
  if (!registerForm.username || !registerForm.password || !registerForm.nickname) {
    ElMessage.warning('请填写完整注册信息');
    return;
  }
  registerLoading.value = true;
  setTimeout(() => {
    registerLoading.value = false;
    showRegisterDialog.value = false;
    ElMessage.success('注册成功！请使用新账号登录');
    Object.assign(registerForm, { username: '', nickname: '', email: '', phone: '', password: '' });
  }, 1500);
};

// 进度弹窗
const showProgressDialog = ref(false);
const progressPercent = ref(0);
const progressStatus = ref('success');
const progressTip = ref('正在处理...');

// 耗时操作模拟
const simulateProgress = (tip, callback) => {
  showProgressDialog.value = true;
  progressPercent.value = 0;
  progressStatus.value = 'success';
  progressTip.value = tip;
  const timer = setInterval(() => {
    progressPercent.value += Math.floor(Math.random() * 12) + 3;
    if (progressPercent.value >= 100) {
      progressPercent.value = 100;
      clearInterval(timer);
      progressTip.value = '操作完成！';
      setTimeout(() => {
        showProgressDialog.value = false;
        if (callback) callback();
      }, 800);
    }
  }, 300);
};

// 跳转详情页
const goToDetail = (type, item) => {
  simulateProgress('正在加载' + (item.title || '') + '详情...', () => {
    const detailUrl = `/main/portal/dynamic/detail?type=${type}&id=${item.id}&noLayout=1`;
    router.push(detailUrl);
  });
};

// 跳转频道页
const goToChannel = (type) => {
  const channelMap = {
    notice: '/main/portal/channel/notice',
    news: '/main/portal/channel/news',
    course: '/main/portal/channel/course',
    train: '/main/portal/channel/train',
    exam: '/main/portal/channel/exam'
  };
  router.push(channelMap[type] || '/main/portal');
};

// 滚动到指定区域
const scrollToSection = (sectionId) => {
  const el = document.getElementById(sectionId);
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
};

// 开始学习
const startLearning = (course) => {
  simulateProgress('正在进入课程：' + course.title + '...', () => {
    router.push(`/main/portal/course/learn?id=${course.id}&noLayout=1`);
  });
};

// 进入考场
const enterExam = (exam) => {
  simulateProgress('正在进入考场：' + exam.title + '...', () => {
    router.push(`/main/portal/exam/entry?id=${exam.id}&noLayout=1`);
  });
};

// 跳转在线考试入口
const goToExamEntry = () => {
  simulateProgress('正在跳转在线考试入口...', () => {
    router.push('/main/portal/exam/entry?noLayout=1');
  });
};

// 获取表单路径标准函数
const getFormPath = () => {
  const path = `/dynamic/lc_tzgg/form`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main';
    return `/${routePrefix}/${appId}${path}`;
  }
  return `/main${path}`;
};

// 页面初始化
onMounted(() => {
  document.title = pageMeta.title;
  const metaDescription = document.querySelector('meta[name="description"]');
  if (metaDescription) {
    metaDescription.setAttribute('content', pageMeta.description);
  } else {
    const meta = document.createElement('meta');
    meta.name = 'description';
    meta.content = pageMeta.description;
    document.head.appendChild(meta);
  }
  const metaKeywords = document.querySelector('meta[name="keywords"]');
  if (metaKeywords) {
    metaKeywords.setAttribute('content', pageMeta.keywords);
  } else {
    const meta = document.createElement('meta');
    meta.name = 'keywords';
    meta.content = pageMeta.keywords;
    document.head.appendChild(meta);
  }
});

onUnmounted(() => {
  dropdownIndex.value = -1;
});
</script>

<style scoped>
.portal-home {
  font-family: 'Microsoft YaHei', 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
  background: #f0f5fa;
  overflow-x: hidden;
  font-size: 14px;
}

/* 顶部导航+Hero区域 */
.hero-nav-wrapper {
  height: 350px;
  position: relative;
  background: linear-gradient(135deg, #0a1e3c 0%, #0f2a52 30%, #1a3a6c 60%, #2d5fa8 100%);
  overflow: hidden;
}

.top-navbar {
  position: relative;
  z-index: 20;
  height: 60px;
  background: rgba(10, 30, 60, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.navbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  height: 100%;
  padding: 0 20px;
  gap: 20px;
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.system-logo {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  box-shadow: 0 0 15px rgba(0, 210, 255, 0.5);
}

.system-name {
  font-size: 20px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 1px;
}

.navbar-menu {
  display: flex;
  gap: 4px;
  flex: 1;
  justify-content: center;
}

.nav-item {
  position: relative;
  cursor: pointer;
}

.nav-label {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 8px 12px;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
  border-radius: 6px;
  transition: all 0.3s;
  white-space: nowrap;
}

.nav-label:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #00d2ff;
}

.nav-arrow {
  font-size: 10px;
  opacity: 0.7;
}

.dropdown-panel {
  position: absolute;
  top: 100%;
  left: 0;
  min-width: 180px;
  background: rgba(15, 40, 80, 0.95);
  backdrop-filter: blur(10px);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.3);
  padding: 6px 0;
  opacity: 0;
  visibility: hidden;
  transform: translateY(8px);
  transition: all 0.25s;
  z-index: 100;
}

.dropdown-visible {
  opacity: 1;
  visibility: visible;
  transform: translateY(0);
}

.dropdown-item {
  padding: 9px 16px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 14px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s;
}

.dropdown-item:hover {
  background: rgba(0, 210, 255, 0.15);
  color: #00d2ff;
}

.navbar-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.btn-login,
.btn-register {
  padding: 7px 16px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  border: none;
  display: flex;
  align-items: center;
  gap: 5px;
}

.btn-login {
  background: transparent;
  color: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.btn-login:hover {
  background: rgba(255, 255, 255, 0.1);
  border-color: #00d2ff;
  color: #00d2ff;
}

.btn-register {
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  color: #fff;
}

.btn-register:hover {
  box-shadow: 0 0 20px rgba(0, 210, 255, 0.5);
  transform: translateY(-1px);
}

/* HERO区域 */
.hero-section {
  height: 290px;
  position: relative;
  z-index: 10;
  display: flex;
  align-items: center;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  gap: 40px;
}

.hero-bg-grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(0, 210, 255, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 210, 255, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  pointer-events: none;
}

.hero-particles {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
  animation: floatParticle 8s ease-in-out infinite;
}

@keyframes floatParticle {
  0%, 100% { transform: translateY(0) scale(1); }
  25% { transform: translateY(-25px) scale(1.2); }
  50% { transform: translateY(-10px) scale(0.9); }
  75% { transform: translateY(-30px) scale(1.1); }
}

.hero-left {
  flex: 1;
  z-index: 5;
  padding-right: 20px;
}

.hero-title {
  font-size: 38px;
  font-weight: 800;
  color: #fff;
  margin: 0 0 10px;
  text-shadow: 0 0 30px rgba(0, 210, 255, 0.6);
  letter-spacing: 2px;
  background: linear-gradient(90deg, #ffffff, #00d2ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-subtitle {
  font-size: 17px;
  color: rgba(255, 255, 255, 0.7);
  margin: 0 0 24px;
  letter-spacing: 1px;
}

.hero-buttons {
  display: flex;
  gap: 14px;
}

.btn-hero-primary,
.btn-hero-secondary {
  padding: 11px 26px;
  border-radius: 25px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  border: none;
  transition: all 0.35s;
  display: flex;
  align-items: center;
  gap: 7px;
  letter-spacing: 0.5px;
}

.btn-hero-primary {
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  color: #fff;
  box-shadow: 0 4px 20px rgba(0, 210, 255, 0.4);
}

.btn-hero-primary:hover {
  box-shadow: 0 6px 30px rgba(0, 210, 255, 0.6);
  transform: translateY(-2px);
}

.btn-hero-secondary {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(5px);
}

.btn-hero-secondary:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: #00d2ff;
  color: #00d2ff;
}

/* 右侧科技动画 */
.hero-right {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 5;
  height: 100%;
}

.tech-animation {
  position: relative;
  width: 240px;
  height: 240px;
  display: flex;
  justify-content: center;
  align-items: center;
}

.core-sphere {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 30%, #00d2ff, #1a3a6c);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 26px;
  box-shadow: 0 0 30px rgba(0, 210, 255, 0.6), inset 0 0 20px rgba(255, 255, 255, 0.2);
  animation: corePulse 3s ease-in-out infinite;
  z-index: 5;
}

@keyframes corePulse {
  0%, 100% { box-shadow: 0 0 25px rgba(0, 210, 255, 0.5), inset 0 0 15px rgba(255, 255, 255, 0.15); }
  50% { box-shadow: 0 0 50px rgba(0, 210, 255, 0.8), inset 0 0 25px rgba(255, 255, 255, 0.25); }
}

.orbit {
  position: absolute;
  border-radius: 50%;
  border: 1.5px solid rgba(0, 210, 255, 0.35);
  animation: orbitSpin 8s linear infinite;
}

.orbit-1 { width: 100px; height: 100px; animation-duration: 6s; }
.orbit-2 { width: 160px; height: 160px; animation-duration: 10s; border-color: rgba(58, 123, 213, 0.4); }
.orbit-3 { width: 220px; height: 220px; animation-duration: 14s; border-color: rgba(255, 255, 255, 0.2); }

@keyframes orbitSpin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.data-ring {
  position: absolute;
  border-radius: 50%;
  border: 2px dashed rgba(0, 210, 255, 0.25);
  animation: ringSpin 20s linear infinite;
}

.ring-a { width: 130px; height: 130px; animation-duration: 12s; }
.ring-b { width: 190px; height: 190px; animation-duration: 18s; border-color: rgba(255, 255, 255, 0.15); }

@keyframes ringSpin {
  from { transform: rotate(0deg) scale(1); }
  50% { transform: rotate(180deg) scale(1.05); }
  to { transform: rotate(360deg) scale(1); }
}

.floating-dot {
  position: absolute;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00d2ff;
  box-shadow: 0 0 10px rgba(0, 210, 255, 0.7);
  animation: dotFloat 4s ease-in-out infinite;
}

.dot-1 { top: 15%; left: 30%; animation-delay: 0s; }
.dot-2 { bottom: 20%; right: 28%; animation-delay: 1.2s; }
.dot-3 { top: 45%; right: 10%; animation-delay: 2.1s; background: #3a7bd5; }
.dot-4 { bottom: 35%; left: 15%; animation-delay: 3s; background: #fff; }

@keyframes dotFloat {
  0%, 100% { transform: translateY(0) scale(1); opacity: 0.7; }
  50% { transform: translateY(-15px) scale(1.4); opacity: 1; }
}

.neon-line {
  position: absolute;
  height: 2px;
  background: linear-gradient(90deg, transparent, #00d2ff, transparent);
  animation: neonFlow 3s ease-in-out infinite;
}

.line-1 { width: 80%; top: 40%; animation-delay: 0s; }
.line-2 { width: 60%; bottom: 30%; animation-delay: 1.5s; }

@keyframes neonFlow {
  0%, 100% { opacity: 0.3; transform: scaleX(0.8); }
  50% { opacity: 1; transform: scaleX(1); }
}

/* 通用section */
.section-block {
  max-width: 1200px;
  margin: 0 auto;
  padding: 28px 20px;
  position: relative;
}

.section-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-radius: 8px;
  background: linear-gradient(135deg, #e8f0f8 0%, #d6e4f0 50%, #c5d8e8 100%);
  margin-bottom: 18px;
}

.title-icon {
  font-size: 16px;
  color: #2d5fa8;
  flex-shrink: 0;
}

.title-name {
  font-size: 16px;
  font-weight: 700;
  color: #3a4a5a;
  letter-spacing: 1px;
}

.more-link {
  margin-left: auto;
  font-size: 14px;
  color: #4a6a8a;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: all 0.3s;
  white-space: nowrap;
}

.more-link:hover {
  color: #1a3a6c;
}

.section-body {
  position: relative;
}

/* 通知公告区 */
.notice-section .section-body {
  display: flex;
  gap: 20px;
  align-items: stretch;
}

.notice-left {
  flex: 1;
  min-width: 0;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.1);
}

.notice-carousel {
  height: 100%;
  min-height: 320px;
}

.notice-slide {
  height: 100%;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px;
  cursor: pointer;
  position: relative;
  transition: all 0.3s;
}

.notice-slide:hover {
  filter: brightness(1.1);
}

.slide-grid-overlay {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255,255,255,0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255,255,255,0.08) 1px, transparent 1px);
  background-size: 30px 30px;
  pointer-events: none;
}

.slide-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 22px;
  flex-shrink: 0;
  z-index: 2;
}

.slide-content {
  z-index: 2;
}

.slide-title {
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 8px;
  line-height: 1.3;
}

.slide-summary {
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
  margin: 0 0 10px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.slide-date {
  color: rgba(255, 255, 255, 0.6);
  font-size: 13px;
}

.notice-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 14px 16px;
  min-height: 320px;
}

.notice-tabs-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  border-bottom: 1px solid #e8eef5;
}

.tabs-group {
  display: flex;
  gap: 6px;
}

.tab-item {
  padding: 5px 14px;
  font-size: 14px;
  cursor: pointer;
  border-radius: 16px;
  transition: all 0.3s;
  color: #5a6a7a;
}

.tab-item:hover {
  background: #e8f0f8;
}

.tab-item.active {
  background: #2d5fa8;
  color: #fff;
}

.notice-list-wrap {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  padding-top: 10px;
}

.notice-first-card {
  background: #f7fafd;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.3s;
  border-left: 3px solid #2d5fa8;
}

.notice-first-card:hover {
  background: #edf3f9;
  box-shadow: 0 2px 10px rgba(10, 30, 60, 0.08);
}

.notice-first-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  line-height: 1.4;
}

.notice-first-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.notice-compact-list {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border-bottom: 1px dashed #e8eef5;
  cursor: pointer;
  transition: all 0.2s;
}

.notice-compact-list:hover {
  background: #f7fafd;
}

.compact-title {
  flex: 1;
  font-size: 14px;
  color: #4a5a6a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.compact-date {
  font-size: 13px;
  color: #a0aab4;
  flex-shrink: 0;
}

.urgency-tag {
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 600;
}

.urgency-urgent {
  background: #fef0f0;
  color: #f56c6c;
}

.urgency-important {
  background: #fdf6ec;
  color: #e6a23c;
}

.urgency-normal {
  background: #f0f5fa;
  color: #909399;
}

.urgency-tag.mini {
  padding: 1px 6px;
  font-size: 11px;
  flex-shrink: 0;
}

/* 新闻资讯区 */
.news-body {
  display: flex;
  gap: 20px;
  align-items: stretch;
}

.news-left {
  flex: 1.3;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  cursor: pointer;
  transition: all 0.3s;
}

.news-left:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.14);
  transform: translateY(-2px);
}

.news-cover {
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  cursor: pointer;
}

.news-cover .cover-icon {
  font-size: 48px;
  color: rgba(255, 255, 255, 0.7);
}

.highlight-badge {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 4px 10px;
  border-radius: 12px;
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  z-index: 2;
}

.highlight-badge.small {
  top: 6px;
  left: 6px;
  padding: 2px 6px;
  font-size: 10px;
}

.news-info {
  padding: 14px 18px;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.news-title-left {
  font-size: 18px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  line-height: 1.4;
}

.news-summary-left {
  font-size: 14px;
  color: #6a7a8a;
  margin: 0 0 12px;
  line-height: 1.7;
}

.news-meta {
  display: flex;
  gap: 14px;
  font-size: 13px;
  color: #909399;
  flex-wrap: wrap;
}

.news-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.news-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.news-mini-item {
  flex: 1;
  background: #fff;
  border-radius: 10px;
  padding: 14px 16px;
  display: flex;
  align-items: center;
  gap: 14px;
  cursor: pointer;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
  min-height: 0;
}

.news-mini-item:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.14);
  transform: translateY(-2px);
}

.mini-text {
  flex: 1;
  min-width: 0;
}

.mini-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 6px;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mini-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 0 0 8px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.mini-cover {
  width: 120px;
  height: 80px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  flex-shrink: 0;
}

.mini-cover .cover-icon {
  font-size: 24px;
  color: rgba(255, 255, 255, 0.7);
}

/* 封面渐变 */
.cover-gradient-1 {
  background: linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 40%, #3a7bd5 70%, #00d2ff 100%);
}

.cover-gradient-2 {
  background: linear-gradient(135deg, #0f4d8a 0%, #1e6fc2 40%, #4a90d9 70%, #7db9e8 100%);
}

.cover-gradient-3 {
  background: linear-gradient(135deg, #1e5799 0%, #2989d8 40%, #7db9e8 70%, #b3d4f0 100%);
}

.cover-gradient-4 {
  background: linear-gradient(135deg, #0a3d62 0%, #1a5fa0 40%, #3a7bd5 70%, #5fa8e8 100%);
}

.cover-gradient-5 {
  background: linear-gradient(135deg, #123b6d 0%, #1e6fc2 40%, #2d8fd5 70%, #00b4d8 100%);
}

/* 网络课程区 */
.course-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.course-card {
  background: #fff;
  border-radius: 10px;
  overflow: hidden;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
}

.course-card:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.15);
  transform: translateY(-3px);
}

.course-cover {
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.course-cover .cover-icon {
  font-size: 36px;
  color: rgba(255, 255, 255, 0.7);
}

.course-price {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 3px 8px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  backdrop-filter: blur(4px);
}

.course-info {
  padding: 12px 14px;
}

.course-name {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.course-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
  color: #909399;
  margin-bottom: 10px;
}

.course-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.course-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hot-score {
  font-size: 13px;
  color: #e6a23c;
  font-weight: 600;
}

.btn-learn {
  padding: 5px 12px;
  border-radius: 14px;
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  color: #fff;
  font-size: 13px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-learn:hover {
  box-shadow: 0 2px 12px rgba(45, 95, 168, 0.4);
}

/* 培训班区 */
.train-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.train-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  display: flex;
  gap: 18px;
  align-items: center;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
}

.train-card:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.15);
  transform: translateY(-2px);
}

.train-cover {
  width: 130px;
  height: 90px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.train-cover .cover-icon {
  font-size: 30px;
  color: rgba(255, 255, 255, 0.7);
}

.train-info {
  flex: 1;
  min-width: 0;
}

.train-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0 0 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.train-meta {
  display: flex;
  gap: 12px;
  font-size: 13px;
  color: #6a7a8a;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.train-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.train-progress {
  max-width: 280px;
}

.progress-bar-bg {
  height: 6px;
  background: #e8eef5;
  border-radius: 3px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #2d5fa8, #3a7bd5, #00d2ff);
  border-radius: 3px;
  transition: width 0.6s ease;
}

/* 考场区 */
.exam-timeline {
  position: relative;
  padding-left: 28px;
}

.exam-timeline::before {
  content: '';
  position: absolute;
  left: 6px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: linear-gradient(180deg, #2d5fa8, #3a7bd5, #00d2ff, #d6e4f0);
  border-radius: 1px;
}

.exam-timeline-item {
  position: relative;
  margin-bottom: 14px;
  cursor: pointer;
}

.timeline-dot {
  position: absolute;
  left: -28px;
  top: 20px;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #fff;
  border: 2.5px solid #2d5fa8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 6px;
  color: #2d5fa8;
  z-index: 2;
}

.timeline-dot.dot-active {
  border-color: #00d2ff;
  color: #00d2ff;
  box-shadow: 0 0 8px rgba(0, 210, 255, 0.6);
}

.exam-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  transition: all 0.3s;
}

.exam-card:hover {
  box-shadow: 0 6px 28px rgba(10, 30, 60, 0.15);
  transform: translateY(-2px);
}

.exam-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.exam-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0;
}

.exam-status {
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.status-upcoming {
  background: #f0f7ff;
  color: #2d5fa8;
}

.status-ended {
  background: #f0f0f0;
  color: #909399;
}

.status-active {
  background: #f0fdf4;
  color: #67c23a;
}

.exam-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #6a7a8a;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.exam-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.btn-enter-exam {
  padding: 6px 16px;
  border-radius: 16px;
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  color: #fff;
  font-size: 13px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 5px;
}

.btn-enter-exam:hover {
  box-shadow: 0 3px 14px rgba(45, 95, 168, 0.4);
}

/* 演示动画区 */
.demo-animation-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  padding: 20px;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 4px 16px rgba(10, 30, 60, 0.08);
  flex-wrap: wrap;
}

.demo-step {
  display: flex;
  align-items: center;
  gap: 8px;
  animation: demoStepIn 0.6s ease-out both;
}

@keyframes demoStepIn {
  from { opacity: 0; transform: translateY(15px); }
  to { opacity: 1; transform: translateY(0); }
}

.demo-step-icon {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  flex-shrink: 0;
}

.demo-step-icon.gradient-1 { background: linear-gradient(135deg, #1a3a6c, #2d5fa8); }
.demo-step-icon.gradient-2 { background: linear-gradient(135deg, #0f4d8a, #3a7bd5); }
.demo-step-icon.gradient-3 { background: linear-gradient(135deg, #1e5799, #00b4d8); }
.demo-step-icon.gradient-4 { background: linear-gradient(135deg, #123b6d, #2d8fd5); }

.demo-step-text {
  font-size: 14px;
  color: #4a5a6a;
  font-weight: 600;
}

.demo-step-arrow {
  color: #b0bec5;
  font-size: 14px;
  margin-left: 4px;
}

/* 公共底部 */
.public-footer {
  background: linear-gradient(135deg, #0a1e3c 0%, #0f2a52 50%, #1a3a6c 100%);
  color: rgba(255, 255, 255, 0.7);
  margin-top: 20px;
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px 20px 20px;
  display: grid;
  grid-template-columns: 1.2fr 0.8fr 0.9fr 0.8fr;
  gap: 30px;
}

.footer-title {
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  margin: 0 0 14px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.footer-col p {
  font-size: 14px;
  line-height: 1.7;
  margin: 0;
}

.footer-col ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.footer-col ul li {
  font-size: 14px;
  padding: 4px 0;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 5px;
}

.footer-col ul li:hover {
  color: #00d2ff;
}

.footer-copyright {
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding: 14px 20px;
  text-align: center;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.5);
}

/* 弹窗 */
.dialog-form {
  padding: 8px 4px;
}

.form-item {
  margin-bottom: 14px;
}

.form-item label {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #4a5a6a;
  margin-bottom: 5px;
}

.form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 18px;
}

.progress-dialog-body {
  padding: 20px 10px;
  text-align: center;
}

.progress-tip {
  font-size: 14px;
  color: #6a7a8a;
  margin-top: 14px;
}

/* 滚动条 */
.notice-list-wrap {
  scrollbar-width: thin;
  scrollbar-color: #c5d8e8 transparent;
}

/* 响应式 */
@media (max-width: 900px) {
  .course-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .notice-section .section-body {
    flex-direction: column;
  }
  .news-body {
    flex-direction: column;
  }
  .footer-inner {
    grid-template-columns: 1fr 1fr;
    gap: 20px;
  }
  .hero-title {
    font-size: 28px;
  }
  .hero-right {
    display: none;
  }
  .navbar-menu {
    display: none;
  }
  .train-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 600px) {
  .course-grid {
    grid-template-columns: 1fr;
  }
  .footer-inner {
    grid-template-columns: 1fr;
  }
  .train-grid {
    grid-template-columns: 1fr;
  }
  .train-card {
    flex-direction: column;
    align-items: flex-start;
  }
  .train-cover {
    width: 100%;
    height: 120px;
  }
  .news-mini-item {
    flex-direction: column;
  }
  .mini-cover {
    width: 100%;
    height: 100px;
  }
}
</style>


















































































































































































































































































































































































































































































































