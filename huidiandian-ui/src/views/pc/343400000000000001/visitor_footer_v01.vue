<template>
  <!-- 游客端底部模板：系统内置静态底部文件（智学云平台） -->
  <footer class="public-footer">
    <div class="footer-inner">
      <div class="footer-col footer-about">
        <h4 class="footer-title"><i class="fa-solid fa-graduation-cap"></i> 智学云平台</h4>
        <p>一站式在线学习与考试解决方案，为企业培训赋能。</p>
      </div>
      <div class="footer-col">
        <h4 class="footer-title">快速链接</h4>
        <ul>
          <li v-for="lk in quickLinks" :key="lk.section" @click="scrollToSection(lk.section)">
            <i :class="lk.icon"></i> {{ lk.label }}
          </li>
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
</template>

<script setup>
import { ElMessage } from 'element-plus'

// 静态快速链接（对应宿主页面内容区块）
const quickLinks = [
  { label: '网络课程', icon: 'fa-solid fa-video', section: 'course-section' },
  { label: '网上培训班', icon: 'fa-solid fa-users', section: 'train-section' },
  { label: '在线考试', icon: 'fa-solid fa-file-pen', section: 'exam-section' },
  { label: '新闻资讯', icon: 'fa-solid fa-newspaper', section: 'news-section' }
]

// 快速链接点击：宿主页面存在对应区块则平滑滚动，否则提示
const scrollToSection = (id) => {
  const el = document.getElementById(id)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth' })
  } else {
    ElMessage.info('功能建设中，敬请期待')
  }
}
</script>

<style scoped>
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

/* 响应式 */
@media (max-width: 900px) {
  .footer-inner {
    grid-template-columns: 1fr 1fr;
    gap: 20px;
  }
}

@media (max-width: 600px) {
  .footer-inner {
    grid-template-columns: 1fr;
  }
}
</style>
