<template>
  <div class="site-list-page"
    :style="{ '--site-primary': THEME_COLOR, '--site-primary-rgb': primaryRgb, '--el-color-primary': THEME_COLOR }">
    <!-- 搜索行：模块名 + 关键词检索 -->
    <div class="list-search">
      <h2 class="search-title">@@MODULE_NAME@@</h2>
      <el-input v-model="keyword" class="search-input" placeholder="请输入关键词搜索" clearable
        @keyup.enter="doSearch">
        <template #append>
          <el-button @click="doSearch">开始检索</el-button>
        </template>
      </el-input>
    </div>

    <!-- 卡片列表 -->
    <div v-if="rows.length" class="card-grid">
      <div v-for="row in rows" :key="row.id" class="card" @click="goDetail(row)">
        <div class="card-cover" :style="{ background: coverGradient(row) }">
          <img v-if="imageUrl(row)" :src="imageUrl(row)" alt="" loading="lazy" @error="onImgError(row)" />
          <span v-else class="card-cover-text">{{ coverText(row) }}</span>
        </div>
        <div class="card-body">
          <h3 class="card-title">{{ titleText(row) }}</h3>
          <p v-if="summaryText(row)" class="card-summary">{{ summaryText(row) }}</p>
          <span v-if="dateText(row)" class="card-date">{{ dateText(row) }}</span>
        </div>
      </div>
    </div>
    <el-empty v-if="!loading && !rows.length" description="暂无数据"></el-empty>

    <!-- 分页 -->
    <div v-show="total > 0" class="list-pager">
      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total"
        :page-sizes="[12, 24, 48]" layout="prev, pager, next, sizes, jumper" background
        @size-change="handleQuery" @current-change="fetchList" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

// 模块与数据服务（由「站点管理-一键生成」固化）
const MODULE_NAME = '@@MODULE_NAME@@'
const SITE_CODE = '@@SITE_CODE@@'
const SITE_DISPLAY_NAME = @@SITE_DISPLAY_NAME_JSON@@
const THEME_COLOR = @@THEME_COLOR_JSON@@
const LIST_SERVICE = '@@LIST_SERVICE@@'
const TABLE_NAME = '@@TABLE_NAME@@'
const VIEW_PAGE_CODE = '@@VIEW_PAGE_CODE@@'
const TITLE_FIELD = '@@TITLE_FIELD@@'
const DATE_FIELD = '@@DATE_FIELD@@'
const SUMMARY_FIELD = '@@SUMMARY_FIELD@@'
const IMAGE_FIELD = '@@IMAGE_FIELD@@'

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

// 主题色：注入 CSS 变量（卡片悬浮阴影用 RGB 分量叠加）
function hexToRgbText(hex) {
  let s = String(hex || '#1677ff').replace('#', '')
  if (s.length === 3) s = s.split('').map(c => c + c).join('')
  const n = parseInt(s, 16)
  if (isNaN(n)) return '22, 119, 255'
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255].join(', ')
}
const primaryRgb = hexToRgbText(THEME_COLOR)

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(12)

/* ---------- 数据加载 ---------- */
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

const fetchList = async () => {
  loading.value = true
  try {
    const body = { pageNum: pageNum.value, pageSize: pageSize.value }
    if (keyword.value) body.keyword = keyword.value
    const data = await requestService(LIST_SERVICE, body)
    const list = (data && (data.rows || data.records)) || (Array.isArray(data) ? data : [])
    rows.value = Array.isArray(list) ? list : []
    total.value = data && data.total != null ? Number(data.total) : rows.value.length
  } catch (e) {
    console.error('站点列表数据加载失败:', e)
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const doSearch = () => {
  pageNum.value = 1
  fetchList()
}
const handleQuery = () => {
  pageNum.value = 1
  fetchList()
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
const imageUrl = (row) => (IMAGE_FIELD ? parseMediaUrls(row[IMAGE_FIELD])[0] || '' : '')
const onImgError = (row) => { row.__imgBroken = true }
const titleText = (row) => (row[TITLE_FIELD] != null && row[TITLE_FIELD] !== '' ? String(row[TITLE_FIELD]) : '未命名')
const coverText = (row) => titleText(row).slice(0, 1)
const coverGradient = (row) => {
  const s = String(row.id == null ? titleText(row) : row.id)
  let h = 0
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0
  return GRADIENTS[h % GRADIENTS.length]
}
const summaryText = (row) => {
  if (!SUMMARY_FIELD || row[SUMMARY_FIELD] == null) return ''
  const s = String(row[SUMMARY_FIELD]).replace(/<[^>]+>/g, '').trim()
  return s.length > 60 ? s.slice(0, 60) + '...' : s
}
const dateText = (row) => {
  if (!DATE_FIELD || row[DATE_FIELD] == null) return ''
  const s = String(row[DATE_FIELD])
  return s.length > 10 ? s.slice(0, 10) : s
}

/* ---------- 跳转 ---------- */
const goDetail = (row) => {
  if (row == null || row.id == null) return
  router.push({ path: pageRoot.value + '/dynamic/' + TABLE_NAME + '/' + VIEW_PAGE_CODE, query: { id: row.id } })
}

onMounted(() => {
  document.title = MODULE_NAME + ' - ' + SITE_DISPLAY_NAME
  fetchList()
})
</script>

<style scoped>
.site-list-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 20px 40px;
  min-height: 60vh;
}

.list-search {
  display: flex;
  align-items: center;
  gap: 24px;
  background: #fff;
  border-radius: 8px;
  padding: 16px 20px;
  margin-bottom: 20px;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.06);
}

.search-title {
  margin: 0;
  font-size: 22px;
  color: #1f2d3d;
  white-space: nowrap;
  border-left: 4px solid var(--site-primary, #1677ff);
  padding-left: 12px;
}

.search-input {
  max-width: 480px;
}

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

.list-pager {
  display: flex;
  justify-content: center;
  padding: 28px 0 0;
}

@media (max-width: 960px) {
  .card-grid { grid-template-columns: repeat(2, 1fr); }
  .list-search { flex-direction: column; align-items: stretch; gap: 12px; }
}
</style>
