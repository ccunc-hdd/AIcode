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

    <!-- 主体内容 -->
    <main class="news-detail-main" id="news-detail-main">
      <div class="news-detail-container">
        <!-- 左栏分类 -->
        <aside class="news-left-sidebar">
          <div class="sidebar-card all-news-card" @click="goBackToAll">
            <i class="fa-solid fa-list-ul card-icon"></i>
            <span>全部新闻资讯</span>
            <i class="fa-solid fa-arrow-right card-arrow"></i>
          </div>
          <div
            class="sidebar-card category-card"
            v-for="(cat, ci) in newsCategories"
            :key="ci"
            :class="{ 'active-category': cat.id === currentCategoryId }"
            @click="switchCategory(cat)"
          >
            <i class="fa-solid fa-folder-open card-icon"></i>
            <span>{{ cat.name }}</span>
            <span class="category-count">{{ cat.count }}</span>
          </div>
        </aside>

        <!-- 右栏新闻详情 -->
        <article class="news-detail-content">
          <div class="news-detail-header" ref="detailHeaderRef">
            <h2 class="news-detail-title">{{ currentNews.title }}</h2>
            <p class="news-detail-subtitle">{{ currentNews.subtitle }}</p>
            <div class="news-detail-meta">
              <span><i class="fa-solid fa-user"></i> {{ currentNews.source }}</span>
              <span><i class="fa-solid fa-feather"></i> {{ currentNews.author }}</span>
              <span><i class="fa-solid fa-calendar"></i> {{ currentNews.publish_date }}</span>
              <span><i class="fa-solid fa-eye"></i> {{ currentNews.view_count }} 次浏览</span>
              <span v-for="(tag, ti) in currentNews.tags" :key="ti" class="tag-item">
                <i class="fa-solid fa-tag"></i> {{ tag }}
              </span>
            </div>
            <div class="glow-divider"></div>
          </div>

          <div class="news-detail-body" ref="detailBodyRef">
            <!-- 视频播放器 -->
            <div v-if="currentNews.video_file" class="media-section">
              <video
                :src="currentNews.video_file"
                controls
                class="news-video-player"
                preload="metadata"
              ></video>
            </div>

            <!-- 音频播放条 -->
            <div v-if="currentNews.audio_file" class="media-section">
              <audio :src="currentNews.audio_file" controls class="news-audio-player"></audio>
            </div>

            <!-- 轮播图或封面图区域 -->
            <div class="news-cover-gallery">
              <el-carousel v-if="currentNews.images && currentNews.images.length > 0" :interval="4000" arrow="hover" indicator-position="outside" height="280px">
                <el-carousel-item v-for="(img, ii) in currentNews.images" :key="ii">
                  <div class="gallery-placeholder" :style="{ background: img.gradient }">
                    <i class="fa-solid fa-image gallery-icon"></i>
                  </div>
                </el-carousel-item>
              </el-carousel>
              <div v-else class="single-cover-placeholder" :style="{ background: currentNews.cover_gradient || 'linear-gradient(135deg, #1a3a6c, #00d2ff)' }">
                <i class="fa-solid fa-newspaper single-cover-icon"></i>
              </div>
            </div>

            <!-- 正文富文本内容 -->
            <div class="news-rich-content">
              <div v-for="(para, pi) in currentNews.paragraphs" :key="pi" class="content-paragraph">
                <p v-html="para.text"></p>
              </div>
            </div>

            <!-- 附件下载区域 -->
            <div class="attachment-section">
              <h4 class="attachment-title">
                <i class="fa-solid fa-paperclip"></i> 附件下载
              </h4>
              <div class="attachment-list">
                <div class="attachment-item" v-for="(attach, ai) in currentNews.attachments" :key="ai" @click="downloadAttachment(attach)">
                  <div class="attachment-icon">
                    <i :class="attach.icon"></i>
                  </div>
                  <div class="attachment-info">
                    <span class="attachment-name">{{ attach.name }}</span>
                    <span class="attachment-size">{{ attach.size }}</span>
                  </div>
                  <button class="btn-download" @click.stop="downloadAttachment(attach)">
                    <i class="fa-solid fa-download"></i> 下载
                  </button>
                </div>
              </div>
            </div>
          </div>
        </article>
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
  title: '新闻资讯详情_门户网站_在线学习考试系统',
  description: '在线学习考试系统门户网站新闻资讯详情页，展示新闻全文、视频、音频和图片等多媒体内容。',
  keywords: '在线学习考试系统、新闻资讯详情、企业培训、新闻动态'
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
  if (sub.label.includes('新闻')) {
    scrollToSection('news-detail-main');
  } else if (sub.label.includes('课程')) {
    router.push('/main/portal/channel/course');
  } else if (sub.label.includes('培训班')) {
    router.push('/main/portal/channel/train');
  } else if (sub.label.includes('考试') || sub.label.includes('考场')) {
    router.push('/main/portal/channel/exam');
  } else if (sub.label.includes('通知') || sub.label.includes('公告')) {
    router.push('/main/portal/channel/notice');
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

// 新闻分类模拟数据
const newsCategories = ref([
  { id: 1, name: '行业动态', count: 12 },
  { id: 2, name: '平台公告', count: 8 },
  { id: 3, name: '产品更新', count: 6 },
  { id: 4, name: '技术前沿', count: 10 },
  { id: 5, name: '最佳实践', count: 9 },
  { id: 6, name: '企业文化', count: 5 }
]);

const currentCategoryId = ref(2); // 当前选中分类，模拟为平台公告

// 新闻详情数据（模拟当前新闻）- 增强多媒体模拟数据
const currentNews = reactive({
  id: 1001,
  title: '智学云平台荣获2026年度最佳在线教育解决方案奖',
  subtitle: '以技术创新驱动企业培训数字化转型，打造一体化学习考试平台',
  source: '智学云科技',
  author: '张明',
  publish_date: '2026-09-03',
  view_count: 2586,
  tags: ['获奖', '在线教育', '企业培训', '数字化'],
  video_file: 'https://media.w3.org/2010/05/sintel/trailer.mp4',
  audio_file: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3',
  images: [
    { gradient: 'linear-gradient(135deg, #1a3a6c, #2d5fa8)' },
    { gradient: 'linear-gradient(135deg, #0f4d8a, #3a7bd5)' },
    { gradient: 'linear-gradient(135deg, #1e5799, #00b4d8)' },
    { gradient: 'linear-gradient(135deg, #0a3d62, #1a5fa0)' }
  ],
  cover_gradient: 'linear-gradient(135deg, #1a3a6c, #2d5fa8)',
  paragraphs: [
    { text: '在刚刚结束的2026年企业数字化转型峰会上，智学云平台凭借卓越的产品体验和领先的技术架构，从众多参选产品中脱颖而出，荣获<strong>年度最佳在线教育解决方案奖</strong>。这一荣誉是对我们团队持续深耕企业学习与考试领域的高度认可。' },
    { text: '本次峰会汇聚了全国500余家企业的数字化负责人和行业专家，共同探讨企业培训的智能化、个性化发展趋势。智学云平台展示了包括<strong>AI智能组卷、学情大数据分析、沉浸式互动学习</strong>等多项核心功能，吸引了众多参会者的关注。' },
    { text: '平台通过构建“学-练-考-评”一体化闭环，帮助企业实现培训全流程数字化管理。其中，<span class="highlight">在线考试模块支持百万级并发</span>，已为多家大型集团企业提供稳定可靠的考试服务，累计完成考试人次超过<strong>500万</strong>。' },
    { text: '在课程学习方面，平台内置了超过<span class="highlight">3000门精品课程</span>，覆盖IT技术、管理技能、职业素养等多个领域。智能推荐算法能够根据学员的学习行为和岗位需求，<strong>精准推送个性化学习路径</strong>，大幅提升学习效率和培训效果。' },
    { text: '此外，平台还引入了<span class="highlight">AI智能监考</span>技术，通过人脸识别、行为分析、切屏检测等多重手段，有效保障在线考试的公平性和严肃性。目前该技术已在数十家大型企业的招聘考试和资格认证中成功应用。' },
    { text: '未来，智学云将继续加大研发投入，深化人工智能和大数据技术的应用，推出更多符合企业实际需求的创新功能。我们相信，<span class="highlight">技术赋能教育</span>，将帮助更多企业实现人才发展的数字化转型。' },
    { text: '感谢所有客户和合作伙伴一直以来的信任与支持。智学云将不忘初心，砥砺前行，持续打造值得信赖的企业在线学习考试平台。' }
  ],
  attachments: [
    { name: '2026年度最佳在线教育解决方案奖-获奖证书.pdf', size: '2.4 MB', icon: 'fa-solid fa-file-pdf' },
    { name: '智学云平台产品白皮书2026版.docx', size: '1.8 MB', icon: 'fa-solid fa-file-word' },
    { name: '企业数字化转型峰会演讲PPT.pptx', size: '5.6 MB', icon: 'fa-solid fa-file-powerpoint' }
  ]
});

// 下载附件模拟
const downloadAttachment = (attach) => {
  ElMessage.success('开始下载：' + attach.name);
  const loading = ElLoading.service({
    lock: true,
    text: '正在下载，请稍候...',
    background: 'rgba(0, 0, 0, 0.7)'
  });
  setTimeout(() => {
    loading.close();
    ElMessage.success('下载完成！');
  }, 2000);
};

// 返回全部新闻资讯
const goBackToAll = () => {
  router.push('/main/portal/channel/news');
};

// 切换分类
const switchCategory = (cat) => {
  currentCategoryId.value = cat.id;
  ElMessage.info('切换到分类：' + cat.name);
};

// 滚动渐显动画
const detailHeaderRef = ref(null);
const detailBodyRef = ref(null);
const animateContent = () => {
  if (detailHeaderRef.value) {
    detailHeaderRef.value.style.opacity = '1';
    detailHeaderRef.value.style.transform = 'translateY(0)';
  }
  if (detailBodyRef.value) {
    detailBodyRef.value.style.opacity = '1';
    detailBodyRef.value.style.transform = 'translateY(0)';
    const paragraphs = detailBodyRef.value.querySelectorAll('.content-paragraph');
    paragraphs.forEach((p, index) => {
      p.style.opacity = '0';
      p.style.transform = 'translateY(20px)';
      p.style.transition = `opacity 0.6s ease ${index * 0.1}s, transform 0.6s ease ${index * 0.1}s`;
      requestAnimationFrame(() => {
        p.style.opacity = '1';
        p.style.transform = 'translateY(0)';
      });
    });
  }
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
  animateContent();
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
.news-detail-main {
  max-width: 1200px;
  margin: 30px auto;
  padding: 0 20px;
}

.news-detail-container {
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

/* 右栏 */
.news-detail-content {
  flex: 1;
  min-width: 0;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(10, 30, 60, 0.08);
  padding: 30px 32px;
  overflow: hidden;
}

.news-detail-header {
  opacity: 0;
  transform: translateY(30px);
  transition: all 0.8s ease-out;
}

.news-detail-title {
  font-size: 28px;
  font-weight: 800;
  margin: 0 0 10px;
  background: linear-gradient(135deg, #1a3a6c 0%, #2d5fa8 50%, #00b4d8 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  line-height: 1.3;
}

.news-detail-subtitle {
  font-size: 15px;
  color: #8a9aa8;
  margin: 0 0 16px;
  line-height: 1.5;
}

.news-detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: #6a7a8a;
  margin-bottom: 18px;
}

.news-detail-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.tag-item {
  background: #f0f7ff;
  padding: 3px 10px;
  border-radius: 12px;
  color: #2d5fa8;
}

.glow-divider {
  height: 2px;
  background: linear-gradient(90deg, transparent, #2d5fa8, #00d2ff, transparent);
  margin-bottom: 24px;
  box-shadow: 0 0 10px rgba(0, 210, 255, 0.3);
}

/* 正文主体 */
.news-detail-body {
  opacity: 0;
  transform: translateY(30px);
  transition: all 0.8s ease-out;
}

.media-section {
  margin-bottom: 20px;
}

.news-video-player {
  width: 100%;
  border-radius: 10px;
  background: #000;
  max-height: 400px;
}

.news-audio-player {
  width: 100%;
  border-radius: 8px;
}

.news-cover-gallery {
  margin-bottom: 24px;
  border-radius: 10px;
  overflow: hidden;
  position: relative;
}

.gallery-placeholder {
  height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.gallery-icon {
  font-size: 80px;
  color: rgba(255, 255, 255, 0.7);
}

.single-cover-placeholder {
  height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.single-cover-icon {
  font-size: 80px;
  color: rgba(255, 255, 255, 0.7);
}

.news-rich-content {
  line-height: 1.8;
}

.content-paragraph {
  margin-bottom: 20px;
  opacity: 0;
  transform: translateY(20px);
  transition: all 0.6s ease-out;
}

.content-paragraph p {
  font-size: 14px;
  color: #4a5a6a;
  margin: 0;
}

.content-paragraph :deep(strong) {
  color: #1a3a6c;
  font-weight: 700;
}

.content-paragraph :deep(.highlight) {
  background: linear-gradient(transparent 60%, #ffe58f 60%);
  font-weight: 600;
  color: #1a3a6c;
}

/* 附件下载区域 */
.attachment-section {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 2px dashed #e0e6ee;
}

.attachment-title {
  font-size: 16px;
  font-weight: 700;
  color: #2d5fa8;
  margin: 0 0 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.attachment-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #f8fafd;
  border-radius: 8px;
  padding: 12px 16px;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid #e8eef5;
}

.attachment-item:hover {
  background: #eef4fa;
  box-shadow: 0 2px 8px rgba(10, 30, 60, 0.08);
  transform: translateY(-1px);
}

.attachment-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  background: #e8f0f8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #2d5fa8;
  flex-shrink: 0;
}

.attachment-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.attachment-name {
  font-size: 14px;
  color: #2d3a4a;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.attachment-size {
  font-size: 12px;
  color: #909399;
}

.btn-download {
  padding: 6px 14px;
  border-radius: 14px;
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  color: #fff;
  font-size: 12px;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
}

.btn-download:hover {
  box-shadow: 0 2px 10px rgba(45, 95, 168, 0.4);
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
  .news-detail-container {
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
}
</style>


















































































































































































































































































































































































































































































































