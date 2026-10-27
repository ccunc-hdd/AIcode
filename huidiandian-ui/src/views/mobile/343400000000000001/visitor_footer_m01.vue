<template>
  <!-- 游客端手机端底部模板：站点简介 + 联系方式 + 版权（网站名称读取 sys.visitor.siteName 基础配置） -->
  <footer class="m-footer">
    <div class="m-footer-main">
      <div class="m-footer-brand">
        <i class="fa-solid fa-graduation-cap"></i>
        <span>{{ siteConf.siteName || '在线学习' }}</span>
      </div>
      <p class="m-footer-slogan">{{ siteConf.bannerSubtitle || '一站式在线学习与考试解决方案' }}</p>
      <div class="m-footer-contact">
        <span><i class="fa-solid fa-phone"></i> 400-888-6666</span>
        <span><i class="fa-solid fa-envelope"></i> support@zhixue.com</span>
      </div>
      <div class="m-footer-links">
        <span @click="handleLink('隐私政策')">隐私政策</span>
        <span @click="handleLink('服务条款')">服务条款</span>
        <span @click="handleLink('联系我们')">联系我们</span>
      </div>
    </div>
    <div class="m-footer-copyright">© 2026 {{ siteConf.siteName || '智学云平台' }} · 版权所有</div>
  </footer>
</template>

<script setup>
import { reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'

const route = useRoute()

// 站点配置（sys.visitor.*，由管理端「基础配置」页维护）
const siteConf = reactive({ siteName: '', logo: '', bannerTitle: '', bannerSubtitle: '' })

const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

// 应用标识：优先读取登录态绑定的 App-Id，缺省从路由 /app/{appKey} 提取
const appId = (() => {
  const bound = sessionStorage.getItem('App-Id')
  if (bound) return bound
  const m = route.path.match(/^\/app\/([^/]+)/)
  return (m && m[1]) || null
})()

// 底部链接：无独立页面，点击统一提示
const handleLink = (name) => {
  ElMessage.info(name + '：功能建设中，敬请期待')
}

// 读 sys.visitor.* 配置（匿名 config 接口，须带 X-App-Id）
const loadSiteConfig = async () => {
  const keys = [
    ['sys.visitor.siteName', 'siteName'],
    ['sys.visitor.logo', 'logo'],
    ['sys.visitor.bannerTitle', 'bannerTitle'],
    ['sys.visitor.bannerSubtitle', 'bannerSubtitle']
  ]
  const tasks = keys.map(async ([key, field]) => {
    try {
      const resp = await fetch(apiUrl('/system/config/configKey/' + key), { headers: { 'X-App-Id': appId } })
      const json = await resp.json()
      if (json.code === 200 && json.msg && json.msg !== 'false') siteConf[field] = json.msg
    } catch (e) { /* 配置缺失时使用默认文案 */ }
  })
  await Promise.all(tasks)
}

onMounted(() => {
  loadSiteConfig()
})
</script>

<style scoped>
.m-footer {
  background: linear-gradient(135deg, #0a1e3c 0%, #0f2a52 50%, #1a3a6c 100%);
  color: rgba(255, 255, 255, 0.7);
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
}

.m-footer-main {
  padding: 24px 16px 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  text-align: center;
}

.m-footer-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.m-footer-brand i {
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.m-footer-slogan {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.6);
}

.m-footer-contact {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px 16px;
  font-size: 13px;
}

.m-footer-contact span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.m-footer-links {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px 18px;
  font-size: 13px;
  margin-top: 4px;
}

.m-footer-links span {
  cursor: pointer;
  transition: color 0.25s;
}

.m-footer-links span:hover {
  color: #00d2ff;
}

.m-footer-copyright {
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding: 12px 16px;
  text-align: center;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
}
</style>
