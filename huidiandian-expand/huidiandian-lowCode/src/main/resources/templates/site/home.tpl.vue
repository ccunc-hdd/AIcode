<template>
  <div class="site-home" :style="{ '--site-primary': THEME_COLOR, '--site-primary-rgb': primaryRgb }">
    <!-- 首页横幅：显示名称 + 标语 + 所属单位，主题色/横幅图由站点配置决定 -->
    <section class="home-hero" :style="heroStyle">
      <div class="hero-inner">
        <div class="hero-brand">
          <img v-if="iconUrl" :src="iconUrl" class="hero-icon" alt="" />
          <span v-else class="hero-icon-text">{{ displayInitial }}</span>
          <div class="hero-text">
            <h1 class="hero-title">{{ SITE_DISPLAY_NAME }}</h1>
            <p class="hero-subtitle">{{ SLOGAN || UNIT_NAME }}</p>
          </div>
        </div>
        <div class="hero-tags">
          <span class="hero-tag">{{ UNIT_NAME }}</span>
          <span v-if="NRFB.enabled" class="hero-tag">{{ nrfbRows.length }} 条资讯</span>
          <span class="hero-tag">{{ MODULES.length }} 个栏目</span>
        </div>
      </div>
    </section>

    <main class="home-main">
      <!-- 要闻资讯：取站点单位在 lc_nrfb（内容发布）中的最新内容 -->
      <section v-if="nrfbRows.length" class="site-section">
        <div class="section-head">
          <h2 class="section-title">要闻资讯</h2>
          <a v-if="NRFB.listPageCode" class="section-more" @click="goNrfbList">查看更多 &gt;</a>
        </div>
        <div class="news-layout">
          <div class="news-focus" :class="{ 'news-clickable': !!NRFB.viewPageCode }"
            @click="goNrfbDetail(nrfbRows[0])">
            <div class="news-focus-cover" :style="{ background: nrfbGradient(nrfbRows[0]) }">
              <img v-if="nrfbImage(nrfbRows[0])" :src="nrfbImage(nrfbRows[0])" alt="" loading="lazy" />
              <span v-else class="news-focus-letter">{{ nrfbTitle(nrfbRows[0]).slice(0, 1) }}</span>
              <span v-if="isTop(nrfbRows[0])" class="news-top-flag">置顶</span>
            </div>
            <div class="news-focus-body">
              <span v-if="nrfbCategory(nrfbRows[0])" class="news-category">{{ nrfbCategory(nrfbRows[0]) }}</span>
              <h3 class="news-focus-title">{{ nrfbTitle(nrfbRows[0]) }}</h3>
              <p v-if="nrfbSummary(nrfbRows[0])" class="news-focus-summary">{{ nrfbSummary(nrfbRows[0]) }}</p>
              <span class="news-focus-date">{{ nrfbDate(nrfbRows[0]) }}</span>
            </div>
          </div>
          <ul class="news-list">
            <li v-for="row in nrfbRows.slice(1, 8)" :key="row.id" class="news-item"
              :class="{ 'news-clickable': !!NRFB.viewPageCode }" @click="goNrfbDetail(row)">
              <span class="news-item-dot"></span>
              <span class="news-item-title">{{ nrfbTitle(row) }}</span>
              <span v-if="isTop(row)" class="news-item-top">置顶</span>
              <span class="news-item-date">{{ nrfbDate(row) }}</span>
            </li>
          </ul>
        </div>
      </section>

      <!-- 各模块栏目：最新内容卡片（数据取自所选单位） -->
      <section v-for="mod in MODULES" :key="mod.tableName" class="site-section"
        v-show="(moduleRows[mod.tableName] || []).length">
        <div class="section-head">
          <h2 class="section-title">{{ mod.moduleName }}</h2>
          <a class="section-more" @click="goList(mod)">查看更多 &gt;</a>
        </div>
        <div class="card-grid">
          <div v-for="row in moduleRows[mod.tableName]" :key="row.id" class="card" @click="goDetail(mod, row)">
            <div class="card-cover" :style="{ background: coverGradient(mod, row) }">
              <img v-if="imageUrl(mod, row)" :src="imageUrl(mod, row)" alt="" loading="lazy"
                @error="onImgError(mod, row)" />
              <span v-else class="card-cover-text">{{ coverText(mod, row) }}</span>
            </div>
            <div class="card-body">
              <h3 class="card-title">{{ titleText(mod, row) }}</h3>
              <p v-if="summaryText(mod, row)" class="card-summary">{{ summaryText(mod, row) }}</p>
              <span v-if="dateText(mod, row)" class="card-date">{{ dateText(mod, row) }}</span>
            </div>
          </div>
        </div>
      </section>
      <el-empty v-if="loaded && isEmpty" description="暂无内容"></el-empty>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

// 站点配置与栏目清单（由「站点管理-一键生成」固化）
const SITE_CODE = '@@SITE_CODE@@'
const SITE_DISPLAY_NAME = @@SITE_DISPLAY_NAME_JSON@@
const SITE_ICON = @@SITE_ICON_JSON@@
const THEME_COLOR = @@THEME_COLOR_JSON@@
const SLOGAN = @@SLOGAN_JSON@@
const BANNER_IMAGE = @@BANNER_IMAGE_JSON@@
const UNIT_NAME = @@UNIT_NAME_JSON@@
const NRFB = @@NRFB_JSON@@
// lc_nrfb 已作为上方「要闻资讯」区块展示，栏目区不再重复
const MODULES = (@@MODULES_JSON@@).filter(m => !(NRFB.enabled && m.tableName === 'lc_nrfb'))

const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)',
  'linear-gradient(135deg, #9a3412, #ea580c)', 'linear-gradient(135deg, #6b21a8, #9333ea)',
  'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)'
]

const appId = (() => {
  const m = route.path.match(/^\/app\/([^/]+)/)
  return m ? decodeURIComponent(m[1]) : ''
})()
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)
const pageRoot = computed(() => (appId ? '/app/' + appId : '') + '/portal/site/' + SITE_CODE)

const displayInitial = String(SITE_DISPLAY_NAME || '').slice(0, 1)

/* ---------- 主题色 ---------- */
function hexToRgbText(hex) {
  let s = String(hex || '#1677ff').replace('#', '')
  if (s.length === 3) s = s.split('').map(c => c + c).join('')
  const n = parseInt(s, 16)
  if (isNaN(n)) return '22, 119, 255'
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255].join(', ')
}
const primaryRgb = hexToRgbText(THEME_COLOR)

// 站点图标/横幅：支持图片地址或系统文件ID（系统文件预览接口匿名可访问）
function toImageUrl(val) {
  if (!val) return ''
  const s = String(val).trim()
  if (/^(https?:)?\/\//.test(s) || /^data:/.test(s) || s.startsWith('/')) return s
  if (/^\d+$/.test(s)) return apiUrl('/system/file/preview?id=' + s)
  return ''
}
const iconUrl = toImageUrl(SITE_ICON)
const bannerUrl = toImageUrl(BANNER_IMAGE)
const heroStyle = computed(() => {
  const base = { '--site-primary': THEME_COLOR, '--site-primary-rgb': primaryRgb }
  if (!bannerUrl) return base
  return {
    ...base,
    backgroundImage: 'linear-gradient(rgba(15, 23, 42, 0.55), rgba(15, 23, 42, 0.55)), url(' + bannerUrl + ')',
    backgroundSize: 'cover',
    backgroundPosition: 'center'
  }
})

/* ---------- 数据加载 ---------- */
const moduleRows = reactive({})
const nrfbRows = ref([])
const loaded = ref(false)
const isEmpty = computed(() => !nrfbRows.value.length
  && MODULES.every(m => !(moduleRows[m.tableName] || []).length))

async function requestService(code, body) {
  const resp = await fetch(apiUrl('/api/lc/data-service/' + code), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-App-Id': appId },
    body: JSON.stringify(body || {})
  })
  const json = await resp.json()
  if (json && json.code !== 200) throw new Error((json && json.msg) || '接口异常')
  return json && (json.data !== undefined ? json.data : json)
}
function pickRows(data) {
  const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : [])
  return Array.isArray(list) ? list : []
}

const loadNrfb = async () => {
  if (!NRFB.enabled || !NRFB.service) return
  try {
    const data = await requestService(NRFB.service, { pageNum: 1, pageSize: 9 })
    nrfbRows.value = pickRows(data)
  } catch (e) {
    console.warn('站点首页资讯数据加载失败', e)
    nrfbRows.value = []
  }
}

const loadAll = async () => {
  await Promise.all([loadNrfb(), ...MODULES.map(async (mod) => {
    try {
      const data = await requestService(mod.listService, { pageNum: 1, pageSize: 6 })
      moduleRows[mod.tableName] = pickRows(data)
    } catch (e) {
      console.warn('站点首页栏目数据加载失败：' + mod.moduleName, e)
      moduleRows[mod.tableName] = []
    }
  })])
  loaded.value = true
}

/* ---------- 展示工具 ---------- */
function looksUrl(u) {
  return /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/(profile|common|lowCode)\//.test(u)
}
function parseMediaUrls(val) {
  if (val == null || val === '') return []
  const s = String(val).trim()
  if (looksUrl(s)) return [s]
  if (/^\d+$/.test(s)) return ['/lowCode/file/preview?id=' + s + '&appId=' + appId]
  if (s.startsWith('[')) {
    try {
      const arr = JSON.parse(s)
      if (Array.isArray(arr)) return arr.map(it => {
        if (it == null) return ''
        if (typeof it === 'string') {
          const t = it.trim()
          return looksUrl(t) ? t : (/^\d+$/.test(t) ? '/lowCode/file/preview?id=' + t + '&appId=' + appId : '')
        }
        if (typeof it === 'number') return '/lowCode/file/preview?id=' + it + '&appId=' + appId
        return it.url || it.src || it.fileUrl || ''
      }).filter(Boolean)
      return []
    } catch (e) { return [] }
  }
  return []
}
function gradientOf(seed) {
  const s = String(seed == null ? '' : seed)
  let h = 0
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0
  return GRADIENTS[h % GRADIENTS.length]
}
const imageUrl = (mod, row) => (mod.imageField ? parseMediaUrls(row[mod.imageField])[0] || '' : '')
const onImgError = (mod, row) => { row['__imgBroken_' + mod.tableName] = true }
const titleText = (mod, row) => (mod.titleField && row[mod.titleField] != null ? String(row[mod.titleField]) : '未命名')
const coverText = (mod, row) => titleText(mod, row).slice(0, 1)
const coverGradient = (mod, row) => gradientOf(row.id == null ? mod.tableName : row.id)
function clipText(val, max) {
  if (val == null || val === '') return ''
  const s = String(val).replace(/<[^>]+>/g, '').trim()
  return s.length > max ? s.slice(0, max) + '...' : s
}
function dateClip(val) {
  if (val == null || val === '') return ''
  const s = String(val)
  return s.length > 10 ? s.slice(0, 10) : s
}
const summaryText = (mod, row) => (mod.summaryField ? clipText(row[mod.summaryField], 60) : '')
const dateText = (mod, row) => (mod.dateField ? dateClip(row[mod.dateField]) : '')

/* ---------- 资讯字段（lc_nrfb） ---------- */
const nrfbTitle = (row) => (row && row.title != null && row.title !== '' ? String(row.title) : '未命名')
const nrfbSummary = (row) => clipText(row && row.summary, 110)
const nrfbDate = (row) => dateClip(row && row.publish_date)
const nrfbCategory = (row) => (row && row.category_id != null ? String(row.category_id) : '')
const isTop = (row) => !!row && String(row.is_top) === '1'
const nrfbImage = (row) => (row && row.cover_image ? parseMediaUrls(row.cover_image)[0] || '' : '')
const nrfbGradient = (row) => gradientOf(row ? row.id : '')

/* ---------- 跳转 ---------- */
const goList = (mod) => {
  router.push(pageRoot.value + '/dynamic/' + mod.tableName + '/' + mod.listPageCode)
}
const goDetail = (mod, row) => {
  if (row == null || row.id == null) return
  router.push({ path: pageRoot.value + '/dynamic/' + mod.tableName + '/' + mod.viewPageCode, query: { id: row.id } })
}
// 资讯详情：仅当站点选择了 lc_nrfb 模块（存在查看页）时可跳转
const goNrfbDetail = (row) => {
  if (!NRFB.viewPageCode || row == null || row.id == null) return
  router.push({ path: pageRoot.value + '/dynamic/lc_nrfb/' + NRFB.viewPageCode, query: { id: row.id } })
}
const goNrfbList = () => {
  if (!NRFB.listPageCode) return
  router.push(pageRoot.value + '/dynamic/lc_nrfb/' + NRFB.listPageCode)
}

onMounted(() => {
  document.title = SITE_DISPLAY_NAME
  loadAll()
})
</script>

<style scoped>
.site-home {
  min-height: 60vh;
  background: #f5f7fa;
}

.home-hero {
  min-height: 220px;
  background-color: var(--site-primary, #1677ff);
  background-image: linear-gradient(120deg, rgba(0, 0, 0, 0.35), rgba(255, 255, 255, 0.12));
  display: flex;
  align-items: center;
  color: #fff;
}

.hero-inner {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 36px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.hero-brand {
  display: flex;
  align-items: center;
  gap: 18px;
}

.hero-icon {
  width: 64px;
  height: 64px;
  border-radius: 12px;
  object-fit: cover;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.18);
}

.hero-icon-text {
  width: 64px;
  height: 64px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.2);
  font-size: 32px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.hero-title {
  margin: 0;
  font-size: 32px;
  font-weight: 700;
  letter-spacing: 2px;
}

.hero-subtitle {
  margin: 10px 0 0;
  font-size: 15px;
  opacity: 0.92;
  letter-spacing: 1px;
}

.hero-tags {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.hero-tag {
  padding: 6px 14px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  font-size: 13px;
  white-space: nowrap;
}

.home-main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 28px 20px 8px;
}

.site-section {
  margin-bottom: 36px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
  border-left: 4px solid var(--site-primary, #1677ff);
  padding-left: 12px;
}

.section-title {
  margin: 0;
  font-size: 20px;
  color: #1f2d3d;
}

.section-more {
  color: #8a94a6;
  font-size: 13px;
  cursor: pointer;
}

.section-more:hover {
  color: var(--site-primary, #1677ff);
}

/* 要闻资讯：左焦点卡 + 右最新列表 */
.news-layout {
  display: grid;
  grid-template-columns: 5fr 4fr;
  gap: 16px;
  align-items: stretch;
}

.news-focus {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.06);
  display: flex;
  flex-direction: column;
  transition: box-shadow 0.2s;
}

.news-clickable {
  cursor: pointer;
}

.news-focus:hover {
  box-shadow: 0 8px 20px rgba(var(--site-primary-rgb, 22, 119, 255), 0.16);
}

.news-focus-cover {
  position: relative;
  height: 230px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.news-focus-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.news-focus-letter {
  color: rgba(255, 255, 255, 0.9);
  font-size: 64px;
  font-weight: 700;
}

.news-top-flag {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 2px 10px;
  border-radius: 4px;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;
  font-size: 12px;
}

.news-focus-body {
  padding: 16px 20px 20px;
}

.news-category {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 4px;
  background: rgba(var(--site-primary-rgb, 22, 119, 255), 0.1);
  color: var(--site-primary, #1677ff);
  font-size: 12px;
  margin-bottom: 10px;
}

.news-focus-title {
  margin: 0;
  font-size: 20px;
  color: #1f2d3d;
  line-height: 1.45;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.news-focus-summary {
  margin: 10px 0 0;
  color: #8a94a6;
  font-size: 13px;
  line-height: 20px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.news-focus-date {
  display: block;
  margin-top: 12px;
  color: #b0b8c4;
  font-size: 12px;
}

.news-list {
  margin: 0;
  padding: 6px 20px;
  list-style: none;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.06);
}

.news-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 0;
  border-bottom: 1px dashed #f0f2f5;
}

.news-item:last-child {
  border-bottom: none;
}

.news-item:hover .news-item-title {
  color: var(--site-primary, #1677ff);
}

.news-item-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--site-primary, #1677ff);
  flex-shrink: 0;
  opacity: 0.7;
}

.news-item-title {
  flex: 1;
  min-width: 0;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 20px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  transition: color 0.2s;
}

.news-item-top {
  padding: 0 6px;
  border-radius: 3px;
  background: rgba(var(--site-primary-rgb, 22, 119, 255), 0.1);
  color: var(--site-primary, #1677ff);
  font-size: 11px;
  line-height: 18px;
  flex-shrink: 0;
}

.news-item-date {
  color: #b0b8c4;
  font-size: 12px;
  flex-shrink: 0;
}

/* 模块栏目卡片 */
.card-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.card {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.06);
  transition: transform 0.2s, box-shadow 0.2s;
}

.card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 20px rgba(var(--site-primary-rgb, 22, 119, 255), 0.16);
}

.card-cover {
  height: 130px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.card-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.card-cover-text {
  color: rgba(255, 255, 255, 0.9);
  font-size: 42px;
  font-weight: 700;
}

.card-body {
  padding: 12px 14px 16px;
}

.card-title {
  margin: 0;
  font-size: 15px;
  color: #1f2d3d;
  line-height: 22px;
  height: 44px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.card-summary {
  margin: 8px 0 0;
  color: #8a94a6;
  font-size: 12px;
  line-height: 18px;
  height: 36px;
  overflow: hidden;
}

.card-date {
  display: block;
  margin-top: 10px;
  color: #b0b8c4;
  font-size: 12px;
}

@media (max-width: 960px) {
  .news-layout { grid-template-columns: 1fr; }
  .card-grid { grid-template-columns: repeat(2, 1fr); }
  .hero-title { font-size: 26px; }
  .hero-inner { flex-direction: column; align-items: flex-start; }
}
</style>
