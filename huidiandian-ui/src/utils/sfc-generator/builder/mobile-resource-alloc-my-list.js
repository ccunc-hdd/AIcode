/**
 * 我的资源列表页（手机版）SFC 生成器
 *
 * 形态遵循平台手机版规范（Vant 4）：顶部标题栏 + 资源卡片列表（左图右文）+ 详情/资源使用按钮。
 * 数据接口与电脑版共用（sys_lc_data_service）。
 *
 * @param {Object} config 后端 /lowcode/resourceAlloc/pageConfigJson/{id} 返回的上下文
 * @returns {String} Vue SFC 源码
 */
export function buildMobileResourceAllocMyListSfc(config) {
    const ctx = config || {}
    const prefix = ctx.servicePrefix || ''
    const infoFields = ctx.infoFields || []
    const businessFields = ctx.businessFields || []
    const mainModelName = escapeJs(ctx.mainModelName || '资源')
    const detailButtonName = escapeJs(ctx.detailButtonName || '详情')
    const usageButtonName = escapeJs(ctx.usageButtonName || '资源使用')
    const imageField = escapeJs(ctx.imageField || '')
    const detailPageRoute = escapeJs(ctx.detailPageRoute || '')
    const usagePageRoute = escapeJs(ctx.usagePageRoute || '')

    const myListCode = prefix + '_my_list'

    return `<template>
  <div class="ra-mym">
    <div class="ra-mym-header">
      <span class="ra-mym-title">我的${mainModelName}</span>
      <span class="ra-mym-count">{{ list.length }} 条</span>
    </div>

    <div v-loading="loading" class="ra-mym-body">
      <van-empty v-if="!loading && list.length === 0" description="暂无已分配的资源" />
      <div v-for="item in list" :key="item.allocId" class="ra-mym-card">
        <div v-if="imageField" class="ra-mym-img">
          <img v-if="item[imageField]" :src="resolveImage(item[imageField])" alt="" />
          <van-icon v-else name="photo-o" size="28" color="#c8c9cc" />
        </div>
        <div class="ra-mym-main">
          <div class="ra-mym-name">{{ item[titleField] || item.title || '—' }}</div>
          <div v-for="f in infoFields" :key="f.name" class="ra-mym-row">
            <span class="ra-mym-label">{{ f.label }}：</span>
            <span class="ra-mym-value">{{ formatValue(item[f.name]) }}</span>
          </div>
          <div v-for="f in businessFields" :key="f.name" class="ra-mym-row ra-mym-biz">
            <span class="ra-mym-label">{{ f.label }}：</span>
            <span class="ra-mym-value">{{ formatValue(item[f.name]) }}</span>
          </div>
        </div>
        <div class="ra-mym-actions">
          <van-button size="small" type="primary" plain @click="goPage(detailPageRoute, item)">${detailButtonName}</van-button>
          <van-button size="small" type="success" @click="goPage(usagePageRoute, item)">${usageButtonName}</van-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const MY_LIST_CODE = '${myListCode}'

const infoFields = ${JSON.stringify(infoFields)}
const businessFields = ${JSON.stringify(businessFields)}
const imageField = '${imageField}'
const detailPageRoute = '${detailPageRoute}'
const usagePageRoute = '${usagePageRoute}'

const route = useRoute()
const router = useRouter()
const list = ref([])
const loading = ref(false)
const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'

function unwrap(res) {
  if (!res || res.code !== 200) return []
  if (Array.isArray(res.data)) return res.data
  if (res.data && Array.isArray(res.data.rows)) return res.data.rows
  if (Array.isArray(res.rows)) return res.rows
  return []
}

function formatValue(v) {
  return (v === null || v === undefined || v === '') ? '—' : v
}

function resolveImage(value) {
  if (!value) return ''
  const text = String(value)
  if (text.indexOf('http') === 0) return text
  const first = text.split(',')[0]
  return first.indexOf('/') === 0 ? first : '/profile/' + first
}

async function loadList() {
  loading.value = true
  try {
    const info = await request({ url: '/getInfo', method: 'get' })
    const userId = info && info.user ? (info.user.id ?? info.user.userId) : null
    if (!userId) {
      showToast('未获取到当前登录用户信息')
      return
    }
    const res = await request({ url: '/api/lc/data-service/' + MY_LIST_CODE, method: 'post', data: { userId } })
    list.value = unwrap(res)
  } finally {
    loading.value = false
  }
}

function goPage(path, item) {
  if (!path) {
    showToast('尚未配置对应页面，请先在资源分配工作台配置中选择')
    return
  }
  const appId = sessionStorage.getItem('App-Id')
  const target = appId ? '/app/' + appId + path : path
  router.push({ path: target, query: { id: item.resourceId } })
}

onMounted(() => {
  loadList()
})
</script>

<style scoped>
.ra-mym {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 12px;
  box-sizing: border-box;
}
.ra-mym-header {
  display: flex;
  align-items: baseline;
  gap: 10px;
  background: #fff;
  padding: 14px 16px;
  border-bottom: 1px solid #ebedf0;
}
.ra-mym-title {
  font-size: 17px;
  font-weight: 600;
  color: #323233;
}
.ra-mym-count {
  font-size: 12px;
  color: #969799;
}
.ra-mym-body {
  padding: 10px 12px;
}
.ra-mym-card {
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 10px;
}
.ra-mym-img {
  width: 100%;
  height: 150px;
  border-radius: 6px;
  overflow: hidden;
  background: #f2f3f5;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
}
.ra-mym-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ra-mym-name {
  font-size: 15px;
  font-weight: 600;
  color: #323233;
  margin-bottom: 6px;
}
.ra-mym-row {
  display: flex;
  font-size: 12px;
  color: #646566;
  line-height: 1.8;
}
.ra-mym-biz {
  color: #ee0a24;
}
.ra-mym-label {
  flex-shrink: 0;
  color: #969799;
}
.ra-mym-value {
  word-break: break-all;
}
.ra-mym-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid #f2f3f5;
}
</style>`
}

/**
 * 转义字符串，避免生成的 SFC 源码出现语法错误
 */
function escapeJs(value) {
    return String(value == null ? '' : value)
        .replace(/\\/g, '\\\\')
        .replace(/'/g, "\\'")
        .replace(/\r?\n/g, ' ')
}
