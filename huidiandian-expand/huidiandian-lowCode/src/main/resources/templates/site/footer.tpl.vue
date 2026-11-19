<template>
  <footer class="site-footer" :style="{ '--site-primary': THEME_COLOR }">
    <div class="footer-accent"></div>
    <div class="footer-inner">
      <div class="footer-brand">{{ SITE_DISPLAY_NAME }}</div>
      <p class="footer-unit">{{ UNIT_NAME }}</p>
      <p class="footer-copy">© {{ year }} {{ SITE_DISPLAY_NAME }} 版权所有</p>
    </div>
  </footer>
</template>

<script setup>
// 站点显示名称、所属单位与主题色（由「站点管理-一键生成」固化）
const SITE_DISPLAY_NAME = @@SITE_DISPLAY_NAME_JSON@@
const UNIT_NAME = @@UNIT_NAME_JSON@@
const THEME_COLOR = @@THEME_COLOR_JSON@@

const year = new Date().getFullYear()
</script>

<style scoped>
.site-footer {
  margin-top: 48px;
  background: #12233d;
  color: #a8b6cc;
}

.footer-accent {
  height: 4px;
  background: var(--site-primary, #1677ff);
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 20px 28px;
  text-align: center;
}

.footer-brand {
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
}

.footer-unit {
  margin: 10px 0 0;
  font-size: 13px;
}

.footer-copy {
  margin: 8px 0 0;
  font-size: 12px;
  color: #7d8ca5;
}
</style>
