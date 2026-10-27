<template>
  <div class="portal-home" :style="{ minHeight: '100vh', background: '#f0f5fa' }">
    <!-- 顶部导航条 + HERO区 -->
    <div class="hero-nav-wrapper">
      <header class="top-navbar">
        <div class="navbar-inner">
          <div class="navbar-left">
            <span class="system-logo">
              <i class="fa-solid fa-graduation-cap"></i>
            </span>
            <span class="system-name">智学云平台</span>
          </div>
          <nav class="navbar-menu">
            <div
              class="nav-item"
              v-for="(menu, mi) in navMenus"
              :key="mi"
              @mouseenter="menu.children && menu.children.length > 0 ? showDropdown(mi) : null"
              @mouseleave="hideDropdown"
              @click="menu.children && menu.children.length === 0 ? handleMenuClick(menu) : null"
            >
              <span class="nav-label">
                <i :class="menu.icon"></i>
                {{ menu.label }}
                <i v-if="menu.children && menu.children.length > 0" class="fa-solid fa-chevron-down nav-arrow"></i>
              </span>
              <div
                v-if="menu.children && menu.children.length > 0"
                class="dropdown-panel"
                :class="{ 'dropdown-visible': dropdownIndex === mi }"
              >
                <div class="dropdown-item" v-for="(sub, si) in menu.children" :key="si" @click.stop="handleNavClick(menu, sub)">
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
      <section class="hero-section" id="hero-section">
        <div class="hero-bg-grid"></div>
        <div class="hero-particles" v-for="i in 20" :key="'p' + i" :style="getParticleStyle(i)"></div>
        <div class="hero-left">
          <h1 class="hero-title">在线学习考试系统</h1>
          <p class="hero-subtitle">企业培训与考试一体化解决方案</p>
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

    <!-- 主体内容 -->
    <main class="news-channel-main" id="news-channel-main">
      <div class="news-channel-container">
        <!-- 左栏分类 -->
        <aside class="news-left-sidebar">
          <div class="sidebar-card all-news-card" :class="{ 'active-category': currentCategoryId === null }" @click="selectCategory(null)">
            <i class="fa-solid fa-list-ul card-icon"></i>
            <span>全部新闻资讯</span>
            <i class="fa-solid fa-arrow-right card-arrow"></i>
          </div>
          <div
            class="sidebar-card category-card"
            v-for="(cat, ci) in newsCategories"
            :key="ci"
            :class="{ 'active-category': cat.id === currentCategoryId }"
            @click="selectCategory(cat.id)"
          >
            <i class="fa-solid fa-folder-open card-icon"></i>
            <span>{{ cat.name }}</span>
            <span class="category-count">{{ cat.count }}</span>
          </div>
        </aside>

        <!-- 右栏内容 -->
        <div class="news-channel-content">
          <!-- 查询条件卡片（无标题，一行两条件+三按钮） -->
          <div class="query-card">
            <div class="query-form">
              <el-form :model="queryForm" label-width="80px" size="default" @submit.prevent>
                <div class="query-default-row">
                  <el-form-item label="新闻标题" class="query-form-item">
                    <el-input v-model="queryForm.keyword" placeholder="请输入新闻标题关键词" clearable />
                  </el-form-item>
                  <el-form-item label="新闻分类" class="query-form-item">
                    <el-select v-model="queryForm.categoryId" placeholder="请选择新闻分类" clearable>
                      <el-option v-for="cat in newsCategories" :key="cat.id" :label="cat.name" :value="cat.id" />
                    </el-select>
                  </el-form-item>
                  <div class="query-actions">
                    <el-button type="primary" class="btn-query" @click="handleQuery">
                      <i class="fa-solid fa-search"></i> 查询
                    </el-button>
                    <el-button class="btn-reset" @click="handleReset">
                      <i class="fa-solid fa-rotate-left"></i> 重置
                    </el-button>
                    <el-button type="text" class="btn-advanced" @click="toggleAdvanced">
                      <i class="fa-solid fa-chevron-down" :class="{ 'rotate-180': showAdvanced }"></i> 高级查询
                    </el-button>
                  </div>
                </div>

                <!-- 高级查询展开区域 -->
                <transition name="slide-fade">
                  <div v-show="showAdvanced" class="advanced-query-area">
                    <el-row :gutter="16">
                      <el-col :span="12">
                        <el-form-item label="发布日期起" :label-width="'100px'">
                          <el-date-picker v-model="queryForm.publishDateStart" type="date" placeholder="选择开始日期" style="width: 100%" value-format="YYYY-MM-DD" />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="发布日期止" :label-width="'100px'">
                          <el-date-picker v-model="queryForm.publishDateEnd" type="date" placeholder="选择结束日期" style="width: 100%" value-format="YYYY-MM-DD" />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="是否置顶" :label-width="'100px'">
                          <el-select v-model="queryForm.isTop" placeholder="请选择" clearable>
                            <el-option label="是" value="1" />
                            <el-option label="否" value="0" />
                          </el-select>
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="是否推荐" :label-width="'100px'">
                          <el-select v-model="queryForm.isRecommend" placeholder="请选择" clearable>
                            <el-option label="是" value="1" />
                            <el-option label="否" value="0" />
                          </el-select>
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="来源" :label-width="'100px'">
                          <el-input v-model="queryForm.source" placeholder="请输入来源" clearable />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="作者" :label-width="'100px'">
                          <el-input v-model="queryForm.author" placeholder="请输入作者" clearable />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="所在城市" :label-width="'100px'">
                          <el-input v-model="queryForm.city" placeholder="请输入城市" clearable />
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="审核状态" :label-width="'100px'">
                          <el-select v-model="queryForm.auditStatus" placeholder="请选择" clearable>
                            <el-option label="待审核" value="pending" />
                            <el-option label="已通过" value="approved" />
                            <el-option label="已驳回" value="rejected" />
                          </el-select>
                        </el-form-item>
                      </el-col>
                    </el-row>
                  </div>
                </transition>
              </el-form>
            </div>
          </div>

          <!-- 新闻列表区（无标题行，直接显示卡片列表） -->
          <div class="news-list-card">
            <div class="news-list-body">
              <div v-if="displayNewsList.length === 0" class="empty-tip">
                <i class="fa-solid fa-inbox"></i> 暂无符合条件的新闻
              </div>
              <div
                v-for="(news, ni) in displayNewsList"
                :key="ni"
                class="news-card-item"
              >
                <div class="news-card-inner">
                  <div class="news-card-left" :style="{ background: news.gradient }" @click="goToDetail(news)">
                    <div class="card-icon-wrap">
                      <i :class="news.icon" class="card-main-icon"></i>
                    </div>
                    <span class="card-category-label">{{ news.categoryName }}</span>
                    <div class="card-glow"></div>
                  </div>
                  <div class="news-card-right">
                    <div class="news-title-row">
                      <h3 class="news-card-title" @click="goToDetail(news)">{{ news.title }}</h3>
                      <div class="corner-badges">
                        <span v-if="news.is_top === '1'" class="badge-top">顶</span>
                        <span v-if="news.is_recommend === '1'" class="badge-recommend">荐</span>
                      </div>
                    </div>
                    <p class="news-card-summary">{{ news.summary }}</p>
                    <div class="news-card-meta">
                      <div class="meta-left">
                        <span><i class="fa-solid fa-user"></i> {{ news.source }}</span>
                        <span><i class="fa-solid fa-feather"></i> {{ news.author }}</span>
                        <span><i class="fa-solid fa-calendar"></i> {{ news.publish_date }}</span>
                      </div>
                      <div class="meta-right">
                        <span><i class="fa-solid fa-eye"></i> {{ news.view_count }}</span>
                        <span><i class="fa-solid fa-thumbs-up"></i> {{ news.like_count }}</span>
                        <span><i class="fa-solid fa-comment"></i> {{ news.comment_count }}</span>
                      </div>
                    </div>
                  </div>
                </div>
                <div class="news-card-divider"></div>
              </div>
            </div>

            <!-- 分页 -->
            <div class="pagination-wrap">
              <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :total="filteredTotal"
                :page-sizes="[10, 20, 50]"
                layout="prev, pager, next, sizes, jumper"
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
              />
            </div>
          </div>
        </div>
      </div>
    </main>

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
  title: '新闻资讯频道_门户网站_在线学习考试系统',
  description: '在线学习考试系统门户网站新闻资讯频道页，提供新闻列表、分类筛选、关键词搜索等功能。',
  keywords: '在线学习考试系统、新闻资讯频道、新闻列表、分类筛选、搜索'
});

// 导航菜单（调整：首页无下拉，通知公告删除，在线考试和互动交流无下拉）
const navMenus = ref([
  { label: '首页', icon: 'fa-solid fa-house', children: [] },
  { label: '新闻资讯', icon: 'fa-solid fa-newspaper', children: [
    { label: '全部新闻', icon: 'fa-solid fa-list' },
    { label: '行业动态', icon: 'fa-solid fa-chart-line' },
    { label: '平台公告', icon: 'fa-solid fa-bullhorn' }
  ]},
  { label: '网络课程', icon: 'fa-solid fa-video', children: [
    { label: '全部课程', icon: 'fa-solid fa-book' },
    { label: '热门课程', icon: 'fa-solid fa-fire' },
    { label: '最新课程', icon: 'fa-solid fa-clock' },
    { label: '免费课程', icon: 'fa-solid fa-gift' }
  ]},
  { label: '网上培训班', icon: 'fa-solid fa-users', children: [
    { label: '全部培训班', icon: 'fa-solid fa-users' },
    { label: '正在进行', icon: 'fa-solid fa-play' },
    { label: '即将开始', icon: 'fa-solid fa-hourglass-start' },
    { label: '已结束', icon: 'fa-solid fa-flag-checkered' }
  ]},
  { label: '在线考试', icon: 'fa-solid fa-file-pen', children: [] },
  { label: '互动交流', icon: 'fa-solid fa-comments', children: [] }
]);

const dropdownIndex = ref(-1);
const showDropdown = (idx) => { dropdownIndex.value = idx; };
const hideDropdown = () => { dropdownIndex.value = -1; };

// 处理无下拉菜单项的点击
const handleMenuClick = (menu) => {
  if (menu.label === '首页') {
    router.push('/main/portal');
  } else if (menu.label === '在线考试') {
    router.push('/main/portal/channel/exam');
  } else if (menu.label === '互动交流') {
    router.push('/main/portal/channel/interaction');
  }
};

// 处理有下拉菜单项的子项点击
const handleNavClick = (menu, sub) => {
  dropdownIndex.value = -1;
  if (sub.label.includes('新闻')) {
    scrollToSection('news-channel-main');
  } else if (sub.label.includes('课程')) {
    router.push('/main/portal/channel/course');
  } else if (sub.label.includes('培训班')) {
    router.push('/main/portal/channel/train');
  } else {
    ElMessage.info('正在跳转到' + sub.label + '页面...');
  }
};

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

const scrollToSection = (sectionId) => {
  const el = document.getElementById(sectionId);
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
};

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

const goToExamEntry = () => {
  ElMessage.info('正在跳转在线考试入口...');
  router.push('/main/portal/exam/entry?noLayout=1');
};

// 跳转到新闻详情页
const goToDetail = (news) => {
  router.push(`/main/portal/news/detail?id=${news.id}&noLayout=1`);
};

// 登录/注册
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

// 新闻分类模拟数据（来自sys_category_tree，category_type='news_category'）
const newsCategories = ref([
  { id: 1, name: '行业动态', count: 12, gradient: 'linear-gradient(135deg, #1a6b6b, #00b4a0)', icon: 'fa-solid fa-chart-line' },
  { id: 2, name: '考试资讯', count: 18, gradient: 'linear-gradient(135deg, #c0392b, #e67e22)', icon: 'fa-solid fa-file-pen' },
  { id: 3, name: '平台公告', count: 8, gradient: 'linear-gradient(135deg, #2c3e50, #3498db)', icon: 'fa-solid fa-bullhorn' },
  { id: 4, name: '技术前沿', count: 15, gradient: 'linear-gradient(135deg, #8e44ad, #2980b9)', icon: 'fa-solid fa-microchip' },
  { id: 5, name: '最佳实践', count: 10, gradient: 'linear-gradient(135deg, #27ae60, #16a085)', icon: 'fa-solid fa-lightbulb' },
  { id: 6, name: '企业文化', count: 6, gradient: 'linear-gradient(135deg, #d35400, #e67e22)', icon: 'fa-solid fa-users' }
]);

// 模拟新闻数据（20条）
const allNewsData = ref([
  { id: 1, title: '智学云平台荣获2026年度最佳在线教育解决方案奖', summary: '在刚刚结束的2026年企业数字化转型峰会上，智学云平台凭借卓越的产品体验和领先的技术架构，从众多参选产品中脱颖而出，荣获年度最佳在线教育解决方案奖。', source: '智学云科技', author: '张明', publish_date: '2026-09-03', view_count: 2586, like_count: 156, comment_count: 32, is_top: '1', is_recommend: '1', categoryId: 2, categoryName: '考试资讯', gradient: 'linear-gradient(135deg, #c0392b, #e67e22)', icon: 'fa-solid fa-trophy' },
  { id: 2, title: 'AI赋能在线教育：智能出题与学情分析新突破', summary: '平台正式推出基于大语言模型的智能出题功能，可根据知识点自动生成高质量试题，同时提供多维度的学情分析报告。', source: '教育科技报', author: '李华', publish_date: '2026-09-02', view_count: 1890, like_count: 98, comment_count: 21, is_top: '0', is_recommend: '1', categoryId: 4, categoryName: '技术前沿', gradient: 'linear-gradient(135deg, #8e44ad, #2980b9)', icon: 'fa-solid fa-robot' },
  { id: 3, title: '企业培训数字化转型趋势报告发布', summary: '报告显示，超过85%的企业正在加速推进培训体系的数字化升级，在线学习已成为主流方式。', source: '中国教育在线', author: '王芳', publish_date: '2026-09-01', view_count: 1450, like_count: 75, comment_count: 18, is_top: '0', is_recommend: '0', categoryId: 1, categoryName: '行业动态', gradient: 'linear-gradient(135deg, #1a6b6b, #00b4a0)', icon: 'fa-solid fa-chart-bar' },
  { id: 4, title: '平台系统升级维护公告', summary: '平台将于本周六凌晨进行系统升级维护，届时部分功能暂不可用，请提前做好工作安排。', source: '智学云科技', author: '管理员', publish_date: '2026-08-28', view_count: 980, like_count: 32, comment_count: 5, is_top: '1', is_recommend: '0', categoryId: 3, categoryName: '平台公告', gradient: 'linear-gradient(135deg, #2c3e50, #3498db)', icon: 'fa-solid fa-wrench' },
  { id: 5, title: '在线考试防作弊机制升级：AI监考全面上线', summary: '为保障考试公平性，平台引入AI监考技术，通过人脸识别、行为分析、切屏检测等多重手段，有效防范作弊行为。', source: '智学云科技', author: '赵强', publish_date: '2026-08-25', view_count: 2150, like_count: 120, comment_count: 45, is_top: '0', is_recommend: '1', categoryId: 2, categoryName: '考试资讯', gradient: 'linear-gradient(135deg, #c0392b, #e67e22)', icon: 'fa-solid fa-shield-alt' },
  { id: 6, title: '新课程上线：Python数据分析实战', summary: '全新Python数据分析实战课程已上线，涵盖Pandas、NumPy、Matplotlib等核心库，配合真实案例教学。', source: '课程研发中心', author: '刘洋', publish_date: '2026-08-22', view_count: 1320, like_count: 88, comment_count: 27, is_top: '0', is_recommend: '0', categoryId: 1, categoryName: '行业动态', gradient: 'linear-gradient(135deg, #1a6b6b, #00b4a0)', icon: 'fa-solid fa-code' },
  { id: 7, title: '智学云平台与多家知名企业达成战略合作', summary: '近日，智学云平台与多家世界500强企业签署战略合作协议，共同推进企业数字化学习平台建设。', source: '企业服务报', author: '陈静', publish_date: '2026-08-20', view_count: 1680, like_count: 95, comment_count: 22, is_top: '0', is_recommend: '0', categoryId: 5, categoryName: '最佳实践', gradient: 'linear-gradient(135deg, #27ae60, #16a085)', icon: 'fa-solid fa-handshake' },
  { id: 8, title: '关于举办2026年网络安全知识竞赛的通知', summary: '为提升全员网络安全意识，平台将举办网络安全知识竞赛，优胜者可获得精美礼品和证书。', source: '培训管理部', author: '周华', publish_date: '2026-08-18', view_count: 1120, like_count: 65, comment_count: 14, is_top: '1', is_recommend: '0', categoryId: 3, categoryName: '平台公告', gradient: 'linear-gradient(135deg, #2c3e50, #3498db)', icon: 'fa-solid fa-shield' },
  { id: 9, title: '用户体验优化：全新学习路径推荐算法', summary: '平台推出基于岗位能力模型的学习路径推荐算法，为每位学员量身定制学习计划，提升学习效果。', source: '产品创新部', author: '李明', publish_date: '2026-08-15', view_count: 980, like_count: 54, comment_count: 12, is_top: '0', is_recommend: '1', categoryId: 4, categoryName: '技术前沿', gradient: 'linear-gradient(135deg, #8e44ad, #2980b9)', icon: 'fa-solid fa-route' },
  { id: 10, title: '智学云平台荣获“企业培训杰出贡献奖”', summary: '在2026年中国企业培训大会上，智学云平台荣获“企业培训杰出贡献奖”，表彰其在企业培训领域的突出贡献。', source: '培训杂志', author: '王强', publish_date: '2026-08-12', view_count: 2150, like_count: 145, comment_count: 35, is_top: '0', is_recommend: '1', categoryId: 5, categoryName: '最佳实践', gradient: 'linear-gradient(135deg, #27ae60, #16a085)', icon: 'fa-solid fa-award' },
  { id: 11, title: '平台安全体系通过ISO27001认证', summary: '智学云平台信息安全管理体系顺利通过ISO27001国际标准认证，标志着平台在信息安全方面达到国际水平。', source: '安全部门', author: '孙丽', publish_date: '2026-08-10', view_count: 760, like_count: 42, comment_count: 8, is_top: '0', is_recommend: '0', categoryId: 3, categoryName: '平台公告', gradient: 'linear-gradient(135deg, #2c3e50, #3498db)', icon: 'fa-solid fa-certificate' },
  { id: 12, title: '如何制定有效的企业培训计划？专家分享五大策略', summary: '企业培训计划制定是提升员工能力的关键。本文分享了目标设定、内容设计、方式选择等五大核心策略。', source: '人力资源报', author: '赵敏', publish_date: '2026-08-08', view_count: 1350, like_count: 78, comment_count: 19, is_top: '0', is_recommend: '0', categoryId: 5, categoryName: '最佳实践', gradient: 'linear-gradient(135deg, #27ae60, #16a085)', icon: 'fa-solid fa-tasks' },
  { id: 13, title: '智学云平台移动端App全新升级', summary: '移动端App迎来重大版本升级，新增离线学习、消息推送、学习打卡等功能，提升移动学习体验。', source: '产品创新部', author: '钱枫', publish_date: '2026-08-05', view_count: 1890, like_count: 102, comment_count: 28, is_top: '0', is_recommend: '1', categoryId: 4, categoryName: '技术前沿', gradient: 'linear-gradient(135deg, #8e44ad, #2980b9)', icon: 'fa-solid fa-mobile-alt' },
  { id: 14, title: '网络安全培训课程上线：守护企业信息安全', summary: '为提升员工网络安全意识，平台推出系列网络安全培训课程，涵盖密码安全、钓鱼邮件识别等实用内容。', source: '课程研发中心', author: '吴刚', publish_date: '2026-08-03', view_count: 980, like_count: 55, comment_count: 16, is_top: '0', is_recommend: '0', categoryId: 1, categoryName: '行业动态', gradient: 'linear-gradient(135deg, #1a6b6b, #00b4a0)', icon: 'fa-solid fa-lock' },
  { id: 15, title: '关于2026年度在线学习学分统计的通知', summary: '请各单位于9月30日前完成学分统计上报工作，逾期将影响年度考核。', source: '培训管理部', author: '郑洁', publish_date: '2026-07-30', view_count: 640, like_count: 28, comment_count: 6, is_top: '1', is_recommend: '0', categoryId: 3, categoryName: '平台公告', gradient: 'linear-gradient(135deg, #2c3e50, #3498db)', icon: 'fa-solid fa-calendar-check' },
  { id: 16, title: '人工智能在在线考试中的应用与挑战', summary: '本文深入探讨了AI在在线考试中的应用场景，如智能组卷、自动阅卷、防作弊等，并分析了面临的挑战。', source: '教育技术学报', author: '冯涛', publish_date: '2026-07-28', view_count: 1120, like_count: 67, comment_count: 14, is_top: '0', is_recommend: '0', categoryId: 4, categoryName: '技术前沿', gradient: 'linear-gradient(135deg, #8e44ad, #2980b9)', icon: 'fa-solid fa-brain' },
  { id: 17, title: '企业在线学习平台选型指南：五大核心要素', summary: '选择适合企业的在线学习平台需要考虑功能、易用性、安全性、扩展性和成本五大要素。', source: '企业信息化', author: '何静', publish_date: '2026-07-25', view_count: 870, like_count: 48, comment_count: 11, is_top: '0', is_recommend: '0', categoryId: 5, categoryName: '最佳实践', gradient: 'linear-gradient(135deg, #27ae60, #16a085)', icon: 'fa-solid fa-list-check' },
  { id: 18, title: '平台新增课程评价与反馈功能', summary: '学员可以对所学课程进行评分和文字评价，帮助其他学员选择课程，也为课程改进提供参考。', source: '产品创新部', author: '罗丹', publish_date: '2026-07-22', view_count: 650, like_count: 38, comment_count: 9, is_top: '0', is_recommend: '0', categoryId: 4, categoryName: '技术前沿', gradient: 'linear-gradient(135deg, #8e44ad, #2980b9)', icon: 'fa-solid fa-star' },
  { id: 19, title: '智学云平台助力制造业企业培训数字化转型', summary: '某大型制造企业通过智学云平台构建了覆盖全员的在线培训体系，培训覆盖率提升至95%。', source: '智能制造', author: '高远', publish_date: '2026-07-20', view_count: 920, like_count: 55, comment_count: 13, is_top: '0', is_recommend: '1', categoryId: 5, categoryName: '最佳实践', gradient: 'linear-gradient(135deg, #27ae60, #16a085)', icon: 'fa-solid fa-industry' },
  { id: 20, title: '平台举办“学习之星”评选活动', summary: '为鼓励学员积极参与在线学习，平台举办“学习之星”评选活动，学习时长排名前列者将获得奖励。', source: '运营中心', author: '董芳', publish_date: '2026-07-18', view_count: 780, like_count: 45, comment_count: 10, is_top: '0', is_recommend: '0', categoryId: 6, categoryName: '企业文化', gradient: 'linear-gradient(135deg, #d35400, #e67e22)', icon: 'fa-solid fa-medal' }
]);

// 当前选中的分类ID（null表示全部）
const currentCategoryId = ref(null);

// 查询表单
const queryForm = reactive({
  keyword: '',
  categoryId: null,
  publishDateStart: '',
  publishDateEnd: '',
  isTop: '',
  isRecommend: '',
  source: '',
  author: '',
  city: '',
  auditStatus: ''
});

// 高级查询展开状态
const showAdvanced = ref(false);

// 分页
const currentPage = ref(1);
const pageSize = ref(10);

// 筛选后的总数据
const filteredNews = computed(() => {
  let result = allNewsData.value;
  if (currentCategoryId.value !== null) {
    result = result.filter(item => item.categoryId === currentCategoryId.value);
  }
  if (queryForm.keyword) {
    const kw = queryForm.keyword.toLowerCase();
    result = result.filter(item => item.title.toLowerCase().includes(kw) || item.summary.toLowerCase().includes(kw));
  }
  if (queryForm.categoryId) {
    result = result.filter(item => item.categoryId === queryForm.categoryId);
  }
  if (queryForm.publishDateStart) {
    result = result.filter(item => item.publish_date >= queryForm.publishDateStart);
  }
  if (queryForm.publishDateEnd) {
    result = result.filter(item => item.publish_date <= queryForm.publishDateEnd);
  }
  if (queryForm.isTop === '1') {
    result = result.filter(item => item.is_top === '1');
  } else if (queryForm.isTop === '0') {
    result = result.filter(item => item.is_top === '0');
  }
  if (queryForm.isRecommend === '1') {
    result = result.filter(item => item.is_recommend === '1');
  } else if (queryForm.isRecommend === '0') {
    result = result.filter(item => item.is_recommend === '0');
  }
  if (queryForm.source) {
    result = result.filter(item => item.source.includes(queryForm.source));
  }
  if (queryForm.author) {
    result = result.filter(item => item.author.includes(queryForm.author));
  }
  // 城市、审核状态模拟，暂不实际过滤
  return result;
});

const filteredTotal = computed(() => filteredNews.value.length);

const displayNewsList = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredNews.value.slice(start, end);
});

const selectCategory = (catId) => {
  currentCategoryId.value = catId;
  currentPage.value = 1;
};

const handleQuery = () => {
  currentPage.value = 1;
  ElMessage.success('查询完成，共' + filteredTotal.value + '条结果');
};

const handleReset = () => {
  Object.assign(queryForm, {
    keyword: '',
    categoryId: null,
    publishDateStart: '',
    publishDateEnd: '',
    isTop: '',
    isRecommend: '',
    source: '',
    author: '',
    city: '',
    auditStatus: ''
  });
  currentCategoryId.value = null;
  currentPage.value = 1;
  ElMessage.info('已重置查询条件');
};

const toggleAdvanced = () => {
  showAdvanced.value = !showAdvanced.value;
};

const handleSizeChange = (val) => {
  pageSize.value = val;
  currentPage.value = 1;
};

const handleCurrentChange = (val) => {
  currentPage.value = val;
};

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
  background: linear-gradient(135deg, rgb(8 88 208 / 85%) 0%, #094eb6 30%, #134fac 60%, #2d5fa8 100%);
  overflow: hidden;
}

.top-navbar {
  position: relative;
  z-index: 20;
  height: 60px;
  background: rgb(8 73 169 / 85%);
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
  margin: 0;
  letter-spacing: 1px;
}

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

/* 主体内容 */
.news-channel-main {
  max-width: 1200px;
  margin: 30px auto;
  padding: 0 20px;
}

.news-channel-container {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

/* 左栏 */
.news-left-sidebar {
  width: 280px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sidebar-card {
  background: #fff;
  border-radius: 10px;
  padding: 14px 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 10px;
  box-shadow: 0 2px 10px rgba(10, 30, 60, 0.06);
  transition: all 0.3s;
  position: relative;
  overflow: hidden;
  font-size: 14px;
  color: #4a5a6a;
}

.sidebar-card:hover {
  box-shadow: 0 6px 20px rgba(10, 30, 60, 0.12);
  transform: translateY(-2px);
}

.sidebar-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: #2d5fa8;
  transform: scaleY(0);
  transition: transform 0.3s;
  border-radius: 0 3px 3px 0;
}

.sidebar-card:hover::before,
.sidebar-card.active-category::before {
  transform: scaleY(1);
}

.sidebar-card.active-category {
  background: #f0f7ff;
  color: #2d5fa8;
  font-weight: 600;
  box-shadow: 0 4px 15px rgba(45, 95, 168, 0.15);
}

.card-icon {
  font-size: 16px;
  color: #2d5fa8;
  flex-shrink: 0;
}

.card-arrow {
  margin-left: auto;
  font-size: 13px;
  color: #a0aab4;
}

.category-count {
  margin-left: auto;
  font-size: 12px;
  background: #f0f5fa;
  padding: 2px 8px;
  border-radius: 10px;
  color: #6a7a8a;
}

/* 右栏内容 */
.news-channel-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 查询条件卡片 */
.query-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 16px 20px;
}

.query-form {
  width: 100%;
}

.query-default-row {
  display: flex;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: nowrap;
}

.query-form-item {
  flex: 1;
  min-width: 0;
  margin-bottom: 0;
}

.query-form-item :deep(.el-form-item__label) {
  white-space: nowrap;
}

.query-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding-bottom: 4px;
}

.btn-query {
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  border: none;
  padding: 8px 20px;
  border-radius: 6px;
  font-size: 14px;
}

.btn-query:hover {
  background: linear-gradient(135deg, #1a3a6c, #2d5fa8);
  box-shadow: 0 4px 12px rgba(45, 95, 168, 0.4);
}

.btn-reset {
  background: transparent;
  border: 1px solid #d0d8e0;
  color: #5a6a7a;
  padding: 8px 20px;
  border-radius: 6px;
  font-size: 14px;
}

.btn-reset:hover {
  border-color: #2d5fa8;
  color: #2d5fa8;
}

.btn-advanced {
  color: #4a6a8a;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0;
}

.btn-advanced i {
  transition: transform 0.3s;
}

.btn-advanced i.rotate-180 {
  transform: rotate(180deg);
}

.advanced-query-area {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed #e0e6ee;
}

/* 过渡动画 */
.slide-fade-enter-active,
.slide-fade-leave-active {
  transition: all 0.3s ease;
  max-height: 500px;
  overflow: hidden;
}

.slide-fade-enter-from,
.slide-fade-leave-to {
  max-height: 0;
  opacity: 0;
}

/* 列表卡片 */
.news-list-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 20px 24px;
}

.news-list-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-tip {
  text-align: center;
  padding: 40px 0;
  color: #a0aab4;
  font-size: 14px;
}

.empty-tip i {
  font-size: 40px;
  display: block;
  margin-bottom: 12px;
}

.news-card-item {
  position: relative;
}

.news-card-inner {
  display: flex;
  gap: 16px;
  padding: 12px;
  border-radius: 10px;
  transition: all 0.3s;
  cursor: pointer;
}

.news-card-inner:hover {
  background: #f8fafd;
}

.news-card-left {
  width: 220px;
  height: 130px;
  border-radius: 8px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
  cursor: pointer;
}

.news-card-left:hover .card-main-icon {
  transform: rotate(5deg) scale(1.05);
}

.card-icon-wrap {
  font-size: 40px;
  color: rgba(255, 255, 255, 0.9);
  z-index: 2;
}

.card-main-icon {
  transition: transform 0.3s ease;
}

.card-category-label {
  position: absolute;
  bottom: 8px;
  left: 8px;
  background: rgba(0, 0, 0, 0.4);
  color: #fff;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  z-index: 2;
}

.card-glow {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255,255,255,0.2) 0%, transparent 70%);
  transform: translate(-50%, -50%);
  pointer-events: none;
  z-index: 1;
}

.news-card-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.news-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.news-card-title {
  font-size: 18px;
  font-weight: 700;
  color: #2d3a4a;
  margin: 0;
  line-height: 1.4;
  cursor: pointer;
  transition: all 0.3s;
}

.news-card-title:hover {
  color: #2d5fa8;
  text-decoration: underline;
}

.corner-badges {
  display: flex;
  gap: 4px;
  flex-shrink: 0;
}

.badge-top,
.badge-recommend {
  display: inline-block;
  width: 22px;
  height: 22px;
  line-height: 22px;
  text-align: center;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
}

.badge-top {
  background: #f56c6c;
}

.badge-recommend {
  background: #e6a23c;
}

.news-card-summary {
  font-size: 14px;
  color: #6a7a8a;
  margin: 8px 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.news-card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
  gap: 10px;
  flex-wrap: wrap;
}

.meta-left,
.meta-right {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.meta-left span,
.meta-right span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.news-card-divider {
  height: 1px;
  background: #f0f0f0;
  margin-top: 8px;
}

/* 分页 */
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

/* 底部样式 */
.public-footer {
  background: linear-gradient(135deg, #074299 0%, #0f2a52 50%, #245eb8 100%);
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

/* 弹窗样式 */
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

/* 响应式 */
@media (max-width: 900px) {
  .news-channel-container {
    flex-direction: column;
  }
  .news-left-sidebar {
    width: 100%;
    position: static;
    flex-direction: row;
    flex-wrap: wrap;
  }
  .sidebar-card {
    flex: 1;
    min-width: 150px;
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
  .query-default-row {
    flex-wrap: wrap;
  }
  .query-form-item {
    flex: 1 1 200px;
  }
  .query-actions {
    flex-wrap: wrap;
  }
  .news-card-inner {
    flex-direction: column;
  }
  .news-card-left {
    width: 100%;
    height: 150px;
  }
}
</style>


















































































































































































































































































































































































































































































































