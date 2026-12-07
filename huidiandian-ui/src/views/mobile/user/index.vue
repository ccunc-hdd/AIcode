<template>
  <!-- 手机端学习中心（/user-mode）：对齐电脑端 visitor_center_v01，复用同一组数据服务 -->
  <div class="mu-page">
    <mobile-page-header title="学习中心" :show-back="false" />

    <!-- 用户横幅：头像/昵称/角色 + 四项统计 -->
    <div class="mu-hero">
      <div class="mu-hero__user">
        <img v-if="avatarUrl && !avatarErr" class="mu-hero__avatar" :src="avatarUrl" alt="" @error="avatarErr = true" />
        <div v-else class="mu-hero__avatar mu-hero__avatar--ph"><i class="fa-solid fa-user"></i></div>
        <div class="mu-hero__info">
          <p class="mu-hero__name">{{ nickName || '用户' }}</p>
          <p class="mu-hero__role">当前角色 : {{ roleName || '学员' }}</p>
        </div>
      </div>
      <div class="mu-hero__stats">
        <div class="mu-stat" v-for="s in heroStats" :key="s.label">
          <span class="mu-stat__num">{{ s.value }}</span>
          <span class="mu-stat__label">{{ s.label }}</span>
        </div>
      </div>
    </div>

    <!-- 四个分组：我的课程 / 我的培训班 / 我的考试 / 学习档案 -->
    <van-tabs v-model:active="tab" sticky offset-top="52" class="mu-tabs" color="#3B82F6">
      <!-- 我的课程 -->
      <van-tab name="course" title="我的课程">
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
          <div class="mu-list">
            <div v-for="c in courses" :key="c.id" class="mu-card" @click="goCourse(c)">
              <div class="mu-card__cover">
                <img v-if="c._thumbUrl" :src="c._thumbUrl" alt="" @error="c._thumbUrl = ''" />
                <div v-else class="mu-card__ph"><i class="fa-solid fa-book-open"></i></div>
                <span class="mu-card__badge" :class="{ done: isDone(c) }">{{ isDone(c) ? '已完成' : (c.status || '学习中') }}</span>
              </div>
              <div class="mu-card__body">
                <div class="mu-card__name">{{ c.course_name }}</div>
                <div class="mu-card__meta">
                  <span v-if="c.course_category"><i class="fa-solid fa-tag"></i>{{ c.course_category }}</span>
                  <span v-if="c.start_date || c.end_date"><i class="fa-regular fa-clock"></i>{{ c.start_date || '-' }} 至 {{ c.end_date || '-' }}</span>
                </div>
                <van-progress :percentage="num(c.progress)" :stroke-width="6" color="#43bc60" :show-pivot="false" />
                <div class="mu-card__foot">
                  <span class="mu-card__sub">{{ c.complete_standard || '' }}</span>
                  <span class="mu-card__go">继续学习 <van-icon name="arrow" /></span>
                </div>
              </div>
            </div>
            <van-loading v-if="loading.course" class="mu-loading" size="20px">加载中...</van-loading>
            <van-empty v-else-if="!courses.length" description="暂无课程，去课程中心逛逛吧">
              <van-button size="small" round plain type="primary" @click="goList('lc_xxkc')">浏览课程</van-button>
            </van-empty>
          </div>
        </van-pull-refresh>
      </van-tab>

      <!-- 我的培训班 -->
      <van-tab name="project" title="我的培训班">
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
          <div class="mu-list">
            <div v-for="p in projects" :key="p.id" class="mu-card" @click="goProject(p)">
              <div class="mu-card__cover">
                <div class="mu-card__ph mu-card__ph--train"><i class="fa-solid fa-users"></i></div>
                <span class="mu-card__badge" :class="{ done: isDone(p) }">{{ isDone(p) ? '已结业' : (p.status || '学习中') }}</span>
              </div>
              <div class="mu-card__body">
                <div class="mu-card__name">{{ p.project_name }}</div>
                <div class="mu-card__meta">
                  <span v-if="p.category"><i class="fa-solid fa-tag"></i>{{ p.category }}</span>
                  <span v-if="p.start_date || p.end_date"><i class="fa-regular fa-clock"></i>{{ p.start_date || '-' }} 至 {{ p.end_date || '-' }}</span>
                </div>
                <van-progress :percentage="num(p.progress)" :stroke-width="6" color="#43bc60" :show-pivot="false" />
                <div class="mu-card__foot">
                  <span class="mu-card__sub">{{ p.certificate_name ? '证书：' + p.certificate_name : '' }}</span>
                  <span class="mu-card__go">进入学习 <van-icon name="arrow" /></span>
                </div>
              </div>
            </div>
            <van-loading v-if="loading.project" class="mu-loading" size="20px">加载中...</van-loading>
            <van-empty v-else-if="!projects.length" description="暂无培训班，去培训项目中心看看">
              <van-button size="small" round plain type="primary" @click="goList('lc_xxpxb')">浏览培训项目</van-button>
            </van-empty>
          </div>
        </van-pull-refresh>
      </van-tab>

      <!-- 我的考试 -->
      <van-tab name="exam" title="我的考试">
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
          <div class="mu-list">
            <div v-for="e in exams" :key="e.id" class="mu-exam" @click="goExam(e)">
              <div class="mu-exam__head">
                <span class="mu-exam__name">{{ e.exam_room_name }}</span>
                <van-tag :type="examTagType(e.exam_status)">{{ e.exam_status || '待考试' }}</van-tag>
              </div>
              <div class="mu-exam__meta">
                <span><i class="fa-regular fa-clock"></i> {{ e.start_time || '-' }} 至 {{ e.end_time || '-' }}</span>
              </div>
              <div class="mu-exam__foot">
                <span>成绩：<b>{{ examScore(e) }}</b></span>
                <span>是否通过：<b>{{ passText(e.is_pass) }}</b></span>
                <span class="mu-exam__go">进入考场 <van-icon name="arrow" /></span>
              </div>
            </div>
            <van-loading v-if="loading.exam" class="mu-loading" size="20px">加载中...</van-loading>
            <van-empty v-else-if="!exams.length" description="暂无考试安排">
              <van-button size="small" round plain type="primary" @click="goList('lc_kc')">浏览考场</van-button>
            </van-empty>
          </div>
        </van-pull-refresh>
      </van-tab>

      <!-- 学习档案 -->
      <van-tab name="archive" title="学习档案">
        <div class="mu-list">
          <div class="mu-archive">
            <div class="mu-archive__item">
              <span class="mu-archive__num">{{ archive.course_total ? archive.course_finish + '/' + archive.course_total : '0/0' }}</span>
              <span class="mu-archive__label">课程</span>
            </div>
            <div class="mu-archive__item">
              <span class="mu-archive__num">{{ archive.train_total }}</span>
              <span class="mu-archive__label">参与项目</span>
            </div>
            <div class="mu-archive__item">
              <span class="mu-archive__num">{{ archive.train_finish }}</span>
              <span class="mu-archive__label">获得证书</span>
            </div>
            <div class="mu-archive__item">
              <span class="mu-archive__num">{{ fmtNum(archive.train_credit) }}</span>
              <span class="mu-archive__label">获得学分</span>
            </div>
          </div>

          <div class="mu-block">
            <div class="mu-block__title">线上学时（小时） <b>{{ fmtNum(archive.online_hours) }}</b></div>
            <div class="mu-block__row">
              <span class="mu-block__pct">{{ courseRate }}%</span>
              <div class="mu-block__items">
                <div class="mu-mini"><span>{{ archive.section_num }}</span>课程章节</div>
                <div class="mu-mini"><span>{{ archive.comment_num }}</span>课程评价</div>
                <div class="mu-mini"><span>{{ archive.discuss_num }}</span>学习讨论</div>
              </div>
            </div>
            <div class="mu-block__bar"><i :style="{ width: courseRate + '%' }"></i></div>
          </div>

          <div class="mu-block">
            <div class="mu-block__title">完成学分 <b>{{ fmtNum(archive.train_credit) }}</b></div>
            <div class="mu-block__row">
              <span class="mu-block__pct">{{ trainRate }}%</span>
              <div class="mu-block__items">
                <div class="mu-mini"><span>{{ fmtNum(archive.required_credit) }}</span>必修学分</div>
                <div class="mu-mini"><span>{{ fmtNum(archive.elective_credit) }}</span>选修学分</div>
                <div class="mu-mini"><span>{{ archive.train_finish }}</span>结业数量</div>
              </div>
            </div>
            <div class="mu-block__bar"><i :style="{ width: trainRate + '%' }"></i></div>
          </div>

          <div class="mu-block">
            <div class="mu-block__title">考试次数 <b>{{ archive.exam_times }}</b></div>
            <div class="mu-block__row">
              <span class="mu-block__pct">{{ examRate }}%</span>
              <div class="mu-block__items">
                <div class="mu-mini"><span>{{ archive.exam_passed }}</span>已通过</div>
                <div class="mu-mini"><span>{{ archive.exam_fail }}</span>未通过</div>
                <div class="mu-mini"><span>{{ fmtNum(archive.exam_max_score) }}</span>最高分</div>
              </div>
            </div>
            <div class="mu-block__bar"><i :style="{ width: examRate + '%' }"></i></div>
          </div>
        </div>
      </van-tab>
    </van-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import useAppStore from '@/store/modules/app'
import useUserStore from '@/store/modules/user'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

/* ===== 应用上下文与跳转前缀 ===== */
const normalizeAppKey = (v) => (v && v !== 'null' && v !== 'undefined' ? v : null)
const appKey = computed(() => normalizeAppKey(appStore.appKey) || normalizeAppKey((route.path.match(/^\/app\/([^/]+)/) || [])[1]))
// 内容页统一回到门户壳（与电脑端学习中心一致），手机端自动映射为 /portal/mobile/dynamic/...
const portalRoot = computed(() => (appKey.value ? '/app/' + appKey.value + '/portal' : '/portal'))

/* ===== 用户信息 ===== */
const nickName = computed(() => userStore.nickName || '')
const avatarUrl = computed(() => userStore.avatar || '')
const avatarErr = ref(false)
const roleName = ref('')

/* ===== tab 与 URL query 同步 ===== */
const TAB_KEYS = ['course', 'project', 'exam', 'archive']
const tab = ref(TAB_KEYS.includes(String(route.query.tab)) ? String(route.query.tab) : 'course')
// 点击 tab：懒加载对应分组并同步 URL，便于从首页直达（?tab=exam）
watch(tab, (k) => {
  ensureData(k)
  if (String(route.query.tab || 'course') !== k) {
    router.replace({ query: Object.assign({}, route.query, { tab: k }) })
  }
})
watch(() => route.query.tab, (v) => {
  const k = TAB_KEYS.includes(String(v)) ? String(v) : 'course'
  if (k !== tab.value) {
    tab.value = k
    ensureData(k)
  }
})

/* ===== 横幅统计 ===== */
const stats = reactive({ course_num: 0, train_num: 0, train_end_num: 0, exam_num: 0 })
const heroStats = computed(() => [
  { label: '我的课程', value: stats.course_num },
  { label: '项目学习', value: stats.train_num },
  { label: '我的考试', value: stats.exam_num },
  { label: '我的证书', value: stats.train_end_num }
])

/* ===== 各分组数据 ===== */
const courses = ref([])
const projects = ref([])
const exams = ref([])
const archive = reactive({
  course_total: 0, course_finish: 0, train_total: 0, train_finish: 0,
  online_hours: 0, section_num: 0, comment_num: 0, discuss_num: 0,
  train_credit: 0, required_credit: 0, elective_credit: 0,
  exam_times: 0, exam_enroll: 0, exam_passed: 0, exam_fail: 0, exam_max_score: 0
})
const loading = reactive({ course: false, project: false, exam: false, archive: false })
const loaded = reactive({ course: false, project: false, exam: false, archive: false })
const refreshing = ref(false)

/* ===== 通用工具（与电脑端学习中心同口径） ===== */
function mediaUrl(u) {
  let s = String(u == null ? '' : u).trim()
  if (!s) return ''
  if (s.indexOf('/lowCode/preview/viewer') > -1) s = s.replace('/lowCode/preview/viewer', '/lowCode/file/preview')
  const base = import.meta.env.VITE_APP_BASE_API || ''
  if (/^\/lowCode\//.test(s) && base && !s.startsWith(base + '/')) s = base + s
  return s
}
function toMediaUrl(id) {
  const app = appKey.value ? '&appId=' + encodeURIComponent(appKey.value) : ''
  return mediaUrl('/lowCode/file/preview?id=' + encodeURIComponent(id) + app)
}
function firstMedia(val) {
  if (val == null || val === '') return ''
  const s = String(val).trim()
  const looksUrl = (u) => /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/profile\//.test(u) || /^\/common\//.test(u) || /^\/lowCode\//.test(u)
  const first = s.split(',')[0].trim()
  if (!first) return ''
  if (looksUrl(first)) return mediaUrl(first)
  if (/^\d+$/.test(first)) return toMediaUrl(first)
  return ''
}
const num = (v) => { const n = parseFloat(v); return isNaN(n) ? 0 : Math.round(n) }
const fmtNum = (v) => { const n = parseFloat(v); return isNaN(n) ? 0 : n }
const isDone = (r) => r && (num(r.progress) >= 100 || r.status === '已完成')
const passText = (v) => (v === '1' || v === '是') ? '是' : ((v === '0' || v === '否') ? '否' : '—')
const examScore = (r) => {
  if (!r) return '—'
  const s = parseFloat(r.score)
  if (!isNaN(s) && s > 0) return s
  const b = parseFloat(r.best_score)
  return (!isNaN(b) && b > 0) ? b : '—'
}
const examTagType = (s) => {
  if (s === '待考试') return 'warning'
  if (s === '考试中') return 'primary'
  return s ? 'success' : 'default'
}
const rate = (a, b) => (b > 0 ? Math.round(a * 100 / b) : 0)
const courseRate = computed(() => rate(archive.course_finish, archive.course_total))
const trainRate = computed(() => rate(archive.train_finish, archive.train_total))
const examRate = computed(() => rate(archive.exam_passed, archive.exam_enroll))

/* ===== 数据服务（POST + X-App-Id；与电脑端学习中心同接口） ===== */
async function requestService(code, body) {
  const headers = { 'Content-Type': 'application/json' }
  if (appKey.value) headers['X-App-Id'] = appKey.value
  const resp = await fetch(apiUrl('/api/lc/data-service/' + code), {
    method: 'POST',
    headers,
    body: JSON.stringify(body || {})
  })
  const json = await resp.json()
  if (json && json.code !== 200) throw new Error((json && json.msg) || '接口异常')
  return json && (json.data !== undefined ? json.data : json)
}
function pickRows(data) {
  if (Array.isArray(data)) return data
  if (data && Array.isArray(data.rows)) return data.rows
  if (data && Array.isArray(data.records)) return data.records
  return []
}
function pickRow(data) {
  const rows = pickRows(data)
  if (rows.length) return rows[0]
  return (data && !Array.isArray(data) && typeof data === 'object' && !data.rows) ? data : {}
}

async function loadStats() {
  if (!userStore.id) return
  try {
    const row = pickRow(await requestService('visitor_lc_center_stats', { user_id: String(userStore.id) }))
    stats.course_num = row.course_num != null ? row.course_num : 0
    stats.train_num = row.train_num != null ? row.train_num : 0
    stats.train_end_num = row.train_end_num != null ? row.train_end_num : 0
    stats.exam_num = row.exam_num != null ? row.exam_num : 0
  } catch (e) { console.error('学习中心统计加载失败:', e) }
}
async function loadCourses() {
  loading.course = true
  try {
    const rows = pickRows(await requestService('visitor_lc_center_courses', { user_id: String(userStore.id) }))
    courses.value = rows.map(r => { r._thumbUrl = firstMedia(r.cover_image); return r })
  } catch (e) { console.error('我的课程加载失败:', e); courses.value = [] }
  finally { loading.course = false; loaded.course = true }
}
async function loadProjects() {
  loading.project = true
  try {
    projects.value = pickRows(await requestService('visitor_lc_center_projects', { user_id: String(userStore.id) }))
  } catch (e) { console.error('我的培训班加载失败:', e); projects.value = [] }
  finally { loading.project = false; loaded.project = true }
}
async function loadExams() {
  loading.exam = true
  try {
    exams.value = pickRows(await requestService('visitor_lc_center_exams', { user_id: String(userStore.id) }))
  } catch (e) { console.error('我的考试加载失败:', e); exams.value = [] }
  finally { loading.exam = false; loaded.exam = true }
}
async function loadArchive() {
  loading.archive = true
  try {
    const row = pickRow(await requestService('visitor_lc_center_archive', { user_id: String(userStore.id) }))
    Object.keys(archive).forEach(k => { archive[k] = row[k] != null ? row[k] : 0 })
  } catch (e) { console.error('学习档案加载失败:', e) }
  finally { loading.archive = false; loaded.archive = true }
}

function ensureData(key) {
  if (key === 'course' && !loaded.course) loadCourses()
  else if (key === 'project' && !loaded.project) loadProjects()
  else if (key === 'exam' && !loaded.exam) loadExams()
  else if (key === 'archive' && !loaded.archive) loadArchive()
}

function onRefresh() {
  refreshing.value = true
  loaded[tab.value] = false
  ensureData(tab.value)
  loadStats()
  setTimeout(() => { refreshing.value = false }, 600)
}

/* ===== 跳转 ===== */
function goCourse(row) {
  if (row == null || row.course_id == null) return
  router.push({ path: portalRoot.value + '/mobile/dynamic/lc_xxkc/visitor-form', query: { id: String(row.course_id) } })
}
function goProject(row) {
  if (row == null || row.project_id == null) return
  router.push({ path: portalRoot.value + '/mobile/dynamic/lc_xxpxb/visitor-form', query: { id: String(row.project_id) } })
}
function goExam(row) {
  if (row == null || row.exam_room_id == null) return
  router.push({ path: portalRoot.value + '/mobile/dynamic/lc_kc/visitor-exam', query: { id: String(row.exam_room_id) } })
}
function goList(module) {
  router.push({ path: portalRoot.value + '/mobile/dynamic/' + module + '/visitor-list' })
}

/* ===== 初始化 ===== */
onMounted(async () => {
  try {
    const resp = await fetch(apiUrl('/system/user/profile'), {
      headers: Object.assign(
        { 'Authorization': 'Bearer ' + (userStore.token || '') },
        appKey.value ? { 'X-App-Id': appKey.value } : {}
      )
    })
    const json = await resp.json()
    if (json.code === 200 && json.data) {
      roleName.value = json.roleGroup || ''
      if (!userStore.nickName && json.data.nickName) userStore.nickName = json.data.nickName
      if (!userStore.avatar && json.data.avatar) {
        userStore.avatar = /^https?:/.test(json.data.avatar) ? json.data.avatar : import.meta.env.VITE_APP_BASE_API + json.data.avatar
      }
    }
  } catch (e) { /* 角色信息取不到时展示默认文案 */ }

  loadStats()
  ensureData(tab.value)
})
</script>

<style lang="scss" scoped>
.mu-page {
  min-height: 100vh;
  background: #F8FAFC;
}

/* 用户横幅 */
.mu-hero {
  margin: 12px 16px 0;
  padding: 18px 16px;
  border-radius: 20px;
  background: linear-gradient(135deg, #0F172A 0%, #1E293B 100%);
  color: #fff;
  box-shadow: 0 12px 24px -12px rgba(15, 23, 42, 0.6);
}

.mu-hero__user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.mu-hero__avatar {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid rgba(255, 255, 255, 0.25);

  &--ph {
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(255, 255, 255, 0.12);
    color: rgba(255, 255, 255, 0.65);
    font-size: 20px;
  }
}

.mu-hero__info {
  min-width: 0;
}

.mu-hero__name {
  margin: 0;
  font-size: 18px;
  font-weight: 800;
}

.mu-hero__role {
  margin: 4px 0 0;
  font-size: 12px;
  color: #94A3B8;
}

.mu-hero__stats {
  display: flex;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.mu-stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;

  &__num {
    font-size: 20px;
    font-weight: 800;
    line-height: 1;
  }

  &__label {
    font-size: 11px;
    color: #94A3B8;
  }
}

/* 分组 */
.mu-tabs {
  margin-top: 12px;

  :deep(.van-tabs__nav) {
    background: #F8FAFC;
    padding-bottom: 2px;
  }

  :deep(.van-tab) {
    font-size: 14px;
    font-weight: 600;
    color: #64748B;
  }

  :deep(.van-tab--active) {
    color: #1E293B;
    font-weight: 800;
  }
}

.mu-list {
  padding: 12px 16px 24px;
}

/* 课程/培训班卡片 */
.mu-card {
  display: flex;
  gap: 12px;
  padding: 12px;
  margin-bottom: 12px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.04);

  &:active {
    opacity: 0.85;
  }
}

.mu-card__cover {
  position: relative;
  width: 104px;
  height: 78px;
  flex-shrink: 0;
  border-radius: 12px;
  overflow: hidden;
  background: linear-gradient(135deg, #3B82F6, #2563EB);

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.mu-card__ph {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: rgba(255, 255, 255, 0.85);
  font-size: 22px;

  &--train {
    background: linear-gradient(135deg, #8B5CF6, #6D28D9);
  }
}

.mu-card__badge {
  position: absolute;
  left: 6px;
  bottom: 6px;
  padding: 1px 6px;
  border-radius: 6px;
  font-size: 10px;
  color: #fff;
  background: rgba(37, 99, 235, 0.9);

  &.done {
    background: rgba(16, 185, 129, 0.92);
  }
}

.mu-card__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.mu-card__name {
  font-size: 14px;
  font-weight: 700;
  color: #1E293B;
  line-height: 1.35;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.mu-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 11px;
  color: #94A3B8;

  i {
    margin-right: 3px;
  }
}

.mu-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: #94A3B8;
}

.mu-card__go {
  color: #3B82F6;
  font-weight: 600;
}

/* 考试卡片 */
.mu-exam {
  padding: 14px;
  margin-bottom: 12px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.04);

  &:active {
    opacity: 0.85;
  }
}

.mu-exam__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.mu-exam__name {
  flex: 1;
  font-size: 14px;
  font-weight: 700;
  color: #1E293B;
  line-height: 1.35;
}

.mu-exam__meta {
  margin-top: 8px;
  font-size: 11px;
  color: #94A3B8;

  i {
    margin-right: 3px;
  }
}

.mu-exam__foot {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #E2E8F0;
  font-size: 12px;
  color: #64748B;

  b {
    color: #1E293B;
  }
}

.mu-exam__go {
  margin-left: auto;
  color: #3B82F6;
  font-weight: 600;
}

/* 学习档案 */
.mu-archive {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 12px;
}

.mu-archive__item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 16px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.04);
}

.mu-archive__num {
  font-size: 22px;
  font-weight: 800;
  color: #1E293B;
  line-height: 1;
}

.mu-archive__label {
  font-size: 12px;
  color: #94A3B8;
}

.mu-block {
  padding: 16px;
  margin-bottom: 12px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.04);
}

.mu-block__title {
  font-size: 13px;
  color: #64748B;

  b {
    float: right;
    font-size: 18px;
    color: #1E293B;
  }
}

.mu-block__row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 12px;
}

.mu-block__pct {
  font-size: 24px;
  font-weight: 800;
  color: #43bc60;
}

.mu-block__items {
  flex: 1;
  display: flex;
  justify-content: space-between;
  gap: 8px;
}

.mu-mini {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-size: 11px;
  color: #94A3B8;

  span {
    font-size: 15px;
    font-weight: 700;
    color: #1E293B;
  }
}

.mu-block__bar {
  height: 6px;
  margin-top: 12px;
  border-radius: 3px;
  background: #F1F5F9;
  overflow: hidden;

  i {
    display: block;
    height: 100%;
    border-radius: 3px;
    background: linear-gradient(90deg, #43bc60, #6ee7a0);
  }
}

.mu-loading {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}
</style>
