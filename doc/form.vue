<template>
  <div class="portal-container">
    <!-- 左侧导航树区域 -->
    <div class="left-panel">
      <div class="panel-title">
        <i class="fa-solid fa-sitemap"></i>
        <span class="title-text">报送导航</span>
<!--        <span class="title-more">更多</span>-->
      </div>
      <div class="tree-wrapper" style="scrollbar-width:thin;">
        <el-tree
          ref="treeRef"
          :data="treeData"
          :props="treeProps"
          node-key="id"
          :current-node-key="currentNodeKey"
          :expand-icon="() => null"
          :indent="0"
          highlight-current
        >
          <template #default="{ node, data }">
            <div
              v-if="data.type === 'year'"
              class="tree-year-card"
              :class="{ 'is-expanded': node.expanded }"
              @click.stop="onCardClick(data, node)"
            >
              <span class="year-content">
                <i class="fa-solid fa-calendar-alt"></i>
                <span class="year-label">{{ data.label }}</span>
              </span>
              <i
                :class="node.expanded ? 'fa-solid fa-chevron-down' : 'fa-solid fa-chevron-right'"
                class="expand-icon"
              ></i>
            </div>
<!--            <div-->
<!--              v-else-->
<!--              class="tree-type-card"-->
<!--              :class="{-->
<!--                'is-current': data.id === currentNodeKey,-->
<!--                'is-disabled': !canClickType(data.reportType, data.status, data.year)-->
<!--              }"-->
<!--              @click.stop="canClickType(data.reportType, data.status, data.year) && onCardClick(data, node)"-->
<!--            >-->
<!--              <span class="type-name">{{ data.label }}</span>-->
<!--              <el-tag-->
<!--                :type="getStatusTagType(data.status)"-->
<!--                size="small"-->
<!--                effect="light"-->
<!--                class="status-tag"-->
<!--              >-->
<!--                {{ getStatusText(data.status) }}-->
<!--              </el-tag>-->
<!--            </div>-->
            <div
              v-else-if="data.type === 'quarter-group'"
              class="tree-type-card"
              :class="{ 'is-expanded': node.expanded }"
              @click.stop="onCardClick(data, node)"
            >
              <span class="type-name">{{ data.label }}</span>
              <el-tag
                :type="getStatusTagType(data.status)"
                size="small"
                effect="light"
                class="status-tag"
              >
                {{ getStatusText(data.status) }}
              </el-tag>
              <i
                :class="node.expanded ? 'fa-solid fa-chevron-down' : 'fa-solid fa-chevron-right'"
                class="expand-icon"
              ></i>
            </div>
            <div
              v-else
              class="tree-type-card"
              :class="{
                'is-current': data.id === currentNodeKey,
                'tree-quarter-card': data.quarter
              }"
              @click.stop="onCardClick(data, node)"
            >
              <span class="type-name">{{ data.label }}</span>
              <el-tag
                :type="getStatusTagType(data.status)"
                size="small"
                effect="light"
                class="status-tag"
              >
                {{ getStatusText(data.status) }}
              </el-tag>
            </div>
          </template>
        </el-tree>
      </div>
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-panel" style="scrollbar-width:thin;">
      <!-- 查询条件与操作按钮区 -->
      <div class="search-area">
        <div class="search-row">
          <el-form :model="queryParams" :inline="true" class="search-form">
            <el-form-item label="报送年度" prop="reportyear" :rules="[{ required: true, message: '请选择报送年度', trigger: 'change' }]">
              <el-select v-model="queryParams.reportyear" placeholder="请选择" @change="handleYearChange">
                <el-option
                  v-for="y in yearOptions"
                  :key="y"
                  :label="y + '年'"
                  :value="y"
                ></el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="报送类型">
              <el-select v-model="queryParams.infotype" placeholder="请选择" clearable>
                <el-option label="基础信息报送" value="基础信息报送"></el-option>
                <el-option label="年度改造计划报送" value="年度改造计划报送"></el-option>
                <el-option label="一季度信息报送" value="一季度信息报送"></el-option>
                <el-option label="二季度信息报送" value="二季度信息报送"></el-option>
                <el-option label="三季度信息报送" value="三季度信息报送"></el-option>
                <el-option label="四季度信息报送" value="四季度信息报送"></el-option>
                <el-option label="年度验收信息报送" value="年度验收信息报送"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="报送状态">
              <el-select v-model="queryParams.status" placeholder="请选择" clearable>
                <el-option label="全部" value=""></el-option>
                <el-option label="未开始" value="未开始"></el-option>
                <el-option label="进行中" value="进行中"></el-option>
                <el-option label="已完成" value="已完成"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="报送名称">
              <el-input v-model="queryParams.title" placeholder="模糊搜索" clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="getList">查询</el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 数据列表区 -->
      <div class="list-area">
        <div class="panel-title">
          <i class="fa-solid fa-list"></i>
          <span class="title-text">报送记录</span>
          <span class="title-more">共 {{ filteredData.length }} 条</span>
        </div>
        <div class="card-list" style="scrollbar-width:thin;">
          <div
            v-for="item in filteredData"
            :key="item.id"
            class="report-card"
          >
            <div class="card-main">
              <div class="card-header">
                <div class="report-title" @click="openWorkbench(item)">
                  <i class="fa-solid fa-file-alt"></i>
                  <span>{{ item.title }}</span>
                </div>
                <div class="header-actions">
                    <!-- :disabled="!canEditItem(item)"-->
                  <el-button type="primary" size="small" @click="openWorkbench(item)">开始报送</el-button>
                </div>
              </div>
              <div class="card-fields">
                <div class="field-item">
                  <span class="field-label">报送年度：</span>
                  <span class="field-value">{{ item.reportyear }}年</span>
                </div>
                <div class="field-item">
                  <span class="field-label">报送类型：</span>
                  <el-tag size="small" effect="plain">{{ item.infotype }}</el-tag>
                </div>
                <div class="field-item">
                  <span class="field-label">机构名称：</span>
                  <span class="field-value">{{ item.jgmc }}</span>
                </div>
                <div class="field-item">
                  <span class="field-label">机构代码：</span>
                  <span class="field-value">{{ item.orgcode }}</span>
                </div>
<!--                <div class="field-item">-->
<!--                  <span class="field-label">提交时间：</span>-->
<!--                  <span class="field-value">{{ item.submit_time || '&#45;&#45;' }}</span>-->
<!--                </div>-->
                <div class="field-item">
                  <span class="field-label">完成状态：</span>
                  <el-tag :type="getStatusTagType(getStatusName(item.category_id))" size="small" effect="light">
                    {{ getStatusText(getStatusName(item.category_id)) }}
                  </el-tag>
                  <span v-if="getStatusHint(item)" class="status-hint">{{ getStatusHint(item) }}</span>
                </div>
<!--                <div class="field-item">-->
<!--                  <span class="field-label">联系人：</span>-->
<!--                  <span class="field-value">{{ item.contactperson }}</span>-->
<!--                </div>-->
<!--                <div class="field-item">-->
<!--                  <span class="field-label">联系电话：</span>-->
<!--                  <span class="field-value">{{ item.contactphone }}</span>-->
<!--                </div>-->
              </div>
            </div>
          </div>
          <div v-if="filteredData.length === 0" class="empty-tip">暂无数据</div>
        </div>

      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch, nextTick, getCurrentInstance } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'


const { proxy } = getCurrentInstance()
const router = useRouter()
const route = useRoute()

const props = defineProps({
  id: {
    type: [String, Number],
    default: ''
  },
  mode: {
    type: String,
    default: 'view'
  }
})

const tableName = ref('lc_jcxxtbjd')
const allData = ref([])
const loading = ref(false)

// 分类状态名称 → ID 映射（由分类树接口获取）
const statusNameToId = ref({})

const queryParams = reactive({
  reportyear: '',
  infotype: '',
  status: '',
  title: ''
})

const treeRef = ref(null)
const treeProps = { children: 'children', label: 'label' }
const currentNodeKey = ref(null)

const TYPES = [
  '基础信息报送', '年度改造计划报送', '季度信息报送',
  '年度验收信息报送'
]

// 季度报送具体子类型（树中作为“季度信息报送”的3级子节点展示）
const QUARTER_TYPES = ['一季度信息报送', '二季度信息报送', '三季度信息报送', '四季度信息报送']

const allYears = ref([])

// 各类报送的初始状态
const INITIAL_STATUS = {
  '基础信息报送': '323254914098794496',
  '年度改造计划报送': '323254914090405888',
  '一季度信息报送': '323254914090405888',
  '二季度信息报送': '323254914090405888',
  '三季度信息报送': '323254914090405888',
  '四季度信息报送': '323254914090405888',
  '年度验收信息报送': '323254914090405888'
}

onMounted(async () => {
  //分类状态树
  await fetchStatusCategory()
  //获取已创建年份
  await fetchReportYear()
  //检查当前年度数据是否存在，不存在则自动创建
  await ensureCurrentYearData()
  document.title = '机构报送工作门户'
})

// 获取已创建年份
const fetchReportYear = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jcxxtbjd_year',
      method: 'post',
      data: {}
    })
    allYears.value = res.data || []
    console.log('已存在年份列表', allYears.value)
  } catch (error) {
    console.error('获取年份列表失败:', error)
  }
}

// 检查当前年度数据是否存在，不存在则自动创建
const ensureCurrentYearData = async () => {
  const curYear = new Date().getFullYear()
  const hasCurrentYear = allYears.value.some(item => item.reportyear == curYear)
  //直接获取数据列表
  if (hasCurrentYear) {
    return
  }
  // 季度信息报送创建时展开为具体的季度子类型
  const batchPayload = TYPES.flatMap(type =>
    type === '季度信息报送' ? QUARTER_TYPES : [type]
  ).map(type => ({
    title: `${curYear}年度${type}`,
    reportyear: String(curYear),
    infotype: type,
    category_id: INITIAL_STATUS[type] || ''
  }))
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/batch`,
      method: 'post',
      data: batchPayload
    })
    if (res.code === 200) {
      ElMessage.success(`已自动创建${curYear}年度报送任务`)
      //获取已创建年份
      await fetchReportYear()
    }
  } catch (error) {
    console.error('自动创建年度数据失败:', error)
  }
}

// 查询分类状态树，建立名称→ID映射
const fetchStatusCategory = async () => {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType: 'lc_jcxxtbjd_category_id' }
    })
    const nodes =  res.data || [];
    const map = {}
    nodes.forEach(n => {
      map[n.id] = n.label
    })
    console.log('状态分类映射(ID->名称):', map)
    statusNameToId.value = map
  } catch (error) {
    console.error('获取状态分类树失败:', error)
  }
}

// 监听年份列表变化，设置默认年份并执行查询
watch(
  () => allYears.value,
  async (newYears) => {
    if (newYears.length > 0 && !queryParams.reportyear) {
      const curYear = new Date().getFullYear()
      const hasCurrentYear = newYears.some(item => item.reportyear == curYear)
      queryParams.reportyear = hasCurrentYear ? curYear : (newYears[0]?.reportyear || '')
      // 设置默认年后执行查询
      await getList()
      // 数据加载完成后，等待 DOM 更新，再通过 treeRef 展开年份
      await nextTick()
      const targetNode = treeRef.value?.store?.getNode(`year_${queryParams.reportyear}`)
      if (targetNode) {
        targetNode.expand()
      }
    }
  },
  { deep: true }
)

// 获取全部报送数据（数据服务方式，绕过 isList 限制）
const getList = async () => {
  loading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/jcxxtbjd_list_year',
      method: 'post',
      data: {reportyear: queryParams.reportyear}
    })
    allData.value = res.data || []
    if (allData.value.length > 0) {
      console.log('【数据服务】返回样例数据:', JSON.stringify(allData.value[0]))
    }
  } catch (error) {
    console.error('获取报送数据失败:', error)
  } finally {
    loading.value = false
  }
}

//已创建年份选项
const yearOptions = computed(() => {
  const years = allYears.value.map(item => item.reportyear)
  return years.filter(y => y != null && y !== '').sort((a, b) => b - a)
})

//年份选择器变更事件处理函数
const handleYearChange = async () => {
  await getList()
  await nextTick()
  const targetNode = treeRef.value?.store?.getNode(`year_${queryParams.reportyear}`)
  if (targetNode) {
    targetNode.expand()
  }
}

// 右侧列表：根据查询条件过滤，默认排除"未开始"
const filteredData = computed(() => {
  // let list = allData.value.filter(item => {
  //   const statusName = statusNameToId.value[item.category_id] || '未开始'
  //   return statusName !== '未开始'
  // })
  let list = allData.value
  if (queryParams.infotype) list = list.filter(item => item.infotype === queryParams.infotype)
  if (queryParams.status) {
    list = list.filter(item => {
      const statusName = statusNameToId.value[item.category_id] || '未开始'
      return statusName === queryParams.status
    })
  }
  if (queryParams.title) list = list.filter(item => item.title && item.title.includes(queryParams.title))
  return list
})

// 左侧导航树：直接使用记录本身的 status 展示
const treeData = computed(() => {
  const yearMap = new Map()
  allData.value.forEach(item => {
    const y = item.reportyear
    if (y == null || y === '') return
    if (!yearMap.has(y)) yearMap.set(y, [])
    yearMap.get(y).push(item)
  })
  const nodes = []
  yearOptions.value.forEach(year => {
    if (year == null || year === '') return
    const yearData = yearMap.get(year) || []
    const children = TYPES.map(type => {
      // 季度信息报送：展示为2级组节点，具体季度为3级子节点（默认不展开）
      if (type === '季度信息报送') {
        const quarterChildren = QUARTER_TYPES.map(qType => {
          const record = yearData.find(r => r.infotype === qType)
          // 通过 category_id 映射获取状态名称
          const statusName = record ? (statusNameToId.value[record.category_id] || '未开始') : '未开始'
          return {
            id: `type_${year}_${qType}`,
            label: qType,
            type: 'type',
            quarter: true,
            status: statusName,
            year: year,
            reportType: qType,
            recordId: record ? record.id : null
          }
        })
        // 聚合状态：全部已完成→已完成；部分已开始→进行中；否则未开始
        const statusList = quarterChildren.map(c => c.status)
        const groupStatus = statusList.every(s => s === '已完成') ? '已完成'
          : statusList.some(s => s !== '未开始') ? '进行中'
          : '未开始'
        return {
          id: `type_${year}_季度信息报送`,
          label: '季度信息报送',
          type: 'quarter-group',
          status: groupStatus,
          year: year,
          reportType: '季度信息报送',
          recordId: null,
          children: quarterChildren
        }
      }
      const record = yearData.find(r => r.infotype === type)
      // 通过 category_id 映射获取状态名称
      const statusName = record ? (statusNameToId.value[record.category_id] || '未开始') : '未开始'
      return {
        id: `type_${year}_${type}`,
        label: type,
        type: 'type',
        status: statusName,
        year: year,
        reportType: type,
        recordId: record ? record.id : null
      }
    })
    nodes.push({
      id: 'year_' + year,
      label: year + '年',
      type: 'year',
      year: year,
      children: children
    })
  })
  return nodes
})

// 判断某类型在某年度是否可点击
const canClickType = (type, statusName, year) => {
  if (statusName === '未开始') return false

  const getRecordStatus = (t) => {
    const r = allData.value.find(item => item.reportyear == year && item.infotype === t)
    return r ? (statusNameToId.value[r.category_id] || '') : ''
  }

  switch (type) {
    case '基础信息报送':
      return true
    case '年度改造计划报送':
      return getRecordStatus('基础信息报送') === '已完成'
    case '一季度信息报送':
      return getRecordStatus('年度改造计划报送') === '已完成'
    case '二季度信息报送':
      return new Date().getMonth() > 2 // 3月31日之后
    case '三季度信息报送':
      return new Date().getMonth() > 5 // 6月30日之后
    case '四季度信息报送':
      return new Date().getMonth() > 8 // 9月30日之后
    case '年度验收信息报送':
      return getRecordStatus('四季度信息报送') === '已完成'
    default:
      return true
  }
}

const getStatusTagType = (status) => {
  switch (status) {
    case '已完成': return 'success'
    case '进行中': return 'warning'
    default: return 'info'
  }
}

// 判断卡片列表中某条记录是否可编辑（根据当前日期）
const canEditItem = (item) => {
  const month = new Date().getMonth() + 1
  if (item.infotype === '二季度信息报送') return month > 3  // 当前日期大于3月31日
  if (item.infotype === '三季度信息报送') return month > 6  // 当前日期大于6月30日
  if (item.infotype === '四季度信息报送') return month > 9  // 当前日期大于9月30日
  return true
}

// 季度类型时间条件不满足时返回提示文本
const getStatusHint = (item) => {
  const month = new Date().getMonth() + 1
  if (item.infotype === '二季度信息报送' && month <= 3) return '（4月1日起可报送）'
  if (item.infotype === '三季度信息报送' && month <= 6) return '（7月1日起可报送）'
  if (item.infotype === '四季度信息报送' && month <= 9) return '（10月1日起可报送）'
  return ''
}
const getStatusText = (status) => status

// 通过 category_id 获取状态名称
const getStatusName = (categoryId) => {
  return statusNameToId.value[categoryId] || '未开始'
}

const getFormPath = () => {
  const path = `/dynamic/${tableName.value}/form`
  const appId = sessionStorage.getItem('App-Id')
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main'
    return `/${routePrefix}/${appId}${path}`
  }
  return `/main${path}`
}

const getAppPath = (path) => {
  if (!path || typeof path !== 'string') return path

  // 排除外链、门户、已包含前缀的路径
  if (path.startsWith('http') || path.startsWith('//')) {
    return path
  }

  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) {
    // 确保路径以 / 开头
    const normalizedPath = path.startsWith('/') ? path : '/' + path
    return `/app/${appId}${normalizedPath}`
  }

  return path
}

const openWorkbench = (item, tab = '') => {
  // 基础信息报送跳转到工作台页面
  if (item.infotype === '基础信息报送') {
    router.push(getAppPath(`/dynamic/323310373891608576/bxjgjcsjbsgzt_419_0?id=${item.id}`))
    return
  }
  // 年度计划报送工作台
  if (item.infotype === '年度改造计划报送') {
    router.push(getAppPath(`/dynamic/323310373891608576/bxjgndgzjhbsgzt_3432_0?id=${item.id}`))
    return
  }
  // 季度报送工作台
  const quarterlyTypes = ['一季度信息报送', '二季度信息报送', '三季度信息报送', '四季度信息报送']
  if (quarterlyTypes.includes(item.infotype)) {
    router.push(getAppPath(`/dynamic/323310373891608576/bxjgxcxxjdbsgzt_4855_0?id=${item.id}`))
    return
  }
  console.log(item)
  // 年度验收信息报送
  if (item.infotype === '年度验收信息报送') {
    router.push(getAppPath(`/dynamic/323310373891608576/bxjgxcxxndysbsgzt_4182_0?id=${item.id}`))
    return
  }
  // 其他类型走通用表单页面
  const formPath = getFormPath()
  router.push({
    path: formPath,
    query: {
      id: item.id,
      noLayout: 1,
      tab: tab || undefined
    }
  })
}

// 左侧树卡片点击
const onCardClick = async (data, node) => {
  if (data.type === 'year') {
    if (node.expanded) {
      node.collapse()
    } else {
      const yearChanged = data.year != queryParams.reportyear
      queryParams.reportyear = data.year
      // 年份不同才重新加载数据
      if (yearChanged) {
        await getList()
      }
      // 等待 DOM 更新后，从新树中获取节点并展开
      await nextTick()
      const targetNode = treeRef.value?.store?.getNode(data.id)
      if (targetNode) {
        targetNode.expand()
      }
      // 收起其他年份
      const rootChildren = treeRef.value?.store?.root?.children
      if (rootChildren) {
        rootChildren.forEach(child => {
          if (child.key !== data.id && child.expanded) {
            child.collapse()
          }
        })
      }
    }
  } else if (data.type === 'quarter-group') {
    // 季度组节点：点击切换展开/收起（默认不展开），不改变右侧筛选条件
    if (node.expanded) {
      node.collapse()
    } else {
      node.expand()
    }
  } else {
    currentNodeKey.value = data.id
    const yearChanged = data.year != queryParams.reportyear
    queryParams.reportyear = data.year
    queryParams.infotype = data.reportType
    // 年份不同才刷新右侧列表数据
    if (yearChanged) {
      await getList()
    }
  }
}

const handleSearch = () => {
  // 不需要分页，直接触发过滤
}

const handleReset = () => {
  queryParams.infotype = ''
  queryParams.status = ''
  queryParams.title = ''
  currentNodeKey.value = null
}


</script>

<style scoped>
.portal-container {
  display: flex;
  height: 100%;
  overflow: hidden;
  background: #f0f2f5;
}
.left-panel {
  width: 260px;
  background: #fff;
  border-right: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.panel-title {
  display: flex;
  align-items: center;
  padding: 10px 16px;
  background: linear-gradient(135deg, #e6f7ff 0%, #f0f5ff 100%);
  border-bottom: 1px solid #e8e8e8;
  font-size: 14px;
  color: #666;
}
.panel-title i {
  font-size: 14px;
  color: #409eff;
  margin-right: 6px;
}
.panel-title .title-text {
  flex: 1;
  font-weight: 600;
}
.panel-title .title-more {
  color: #999;
  font-size: 12px;
  cursor: pointer;
}
.tree-wrapper {
  flex: 1;
  overflow-y: auto;
  padding: 8px 10px;
}

::v-deep .el-tree-node {
  margin-bottom: 0 !important;
  padding-bottom: 0 !important;
}
::v-deep .el-tree-node__content {
  height: auto !important;
  line-height: normal !important;
  padding-left: 0 !important;
  background: none !important;
  margin-bottom: 0;
}
::v-deep .el-tree-node__children {
  padding-left: 0 !important;
  margin-left: 0 !important;
}
::v-deep .el-tree-node__expand-icon {
  display: none !important;
}

.tree-year-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f0f5ff;
  border-radius: 8px;
  padding: 0 16px;
  height: 60px;
  margin-bottom: 8px;
  box-shadow: 0 2px 6px rgba(0,0,0,0.06);
  cursor: pointer;
  transition: all 0.25s;
  width: 100%;
  box-sizing: border-box;
  border: 1px solid transparent;
}
.tree-year-card:hover {
  background: #dbeafe;
  box-shadow: 0 4px 12px rgba(64,158,255,0.15);
  border-color: #409eff;
  transform: translateY(-1px);
}
.tree-year-card.is-expanded {
  background: #d4e4ff;
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64,158,255,0.12);
}
.year-content {
  display: flex;
  align-items: center;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.year-content i {
  margin-right: 10px;
  color: #409eff;
  font-size: 16px;
}
.expand-icon {
  color: #606266;
  font-size: 14px;
  transition: transform 0.3s;
}

.tree-type-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-radius: 8px;
  padding: 0 16px;
  height: 50px;
  margin-bottom: 8px;
  margin-left: 0 !important;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 6px rgba(0,0,0,0.04);
  cursor: pointer;
  transition: all 0.25s;
  width: 100%;
  box-sizing: border-box;
}
.tree-type-card:hover {
  background: #eef4ff;
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(64,158,255,0.12);
  transform: translateY(-1px);
}
.tree-type-card.is-current {
  background: #dbeafe;
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64,158,255,0.25);
}
.tree-type-card.is-expanded {
  background: #eef4ff;
  border-color: #409eff;
}
.tree-quarter-card {
  margin-left: 20px !important;
  width: auto !important;
}
.tree-type-card.is-disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.tree-type-card.is-disabled:hover {
  background: #ffffff;
  border-color: #e4e7ed;
  box-shadow: 0 2px 6px rgba(0,0,0,0.04);
  opacity: 0.5;
  transform: none;
}
.type-name {
  font-weight: 600;
  font-size: 13px;
  color: #303133;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.status-tag {
  margin-left: 8px;
  flex-shrink: 0;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 16px;
  background: #f0f2f5;
}
.search-area {
  background: #fff;
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 12px;
}
.search-form {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
}
.search-form .el-form-item {
  margin-right: 16px;
  margin-bottom: 0;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
}
.search-form .el-form-item:last-child {
  margin-right: 0;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 8px;
}
.list-area {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.list-area .panel-title {
  border-radius: 8px 8px 0 0;
}
.card-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px 16px;
}
.report-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 12px;
  transition: box-shadow 0.2s;
}
.report-card:hover {
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.report-title {
  display: flex;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  cursor: pointer;
}
.report-title:hover {
  color: #409eff;
}
.report-title i {
  margin-right: 6px;
  color: #409eff;
}
.header-actions {
  display: flex;
  gap: 6px;
}
.card-fields {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 20px;
  margin-bottom: 10px;
}
.field-item {
  display: flex;
  align-items: center;
  font-size: 13px;
}
.field-label {
  color: #909399;
  white-space: nowrap;
  margin-right: 4px;
}
.field-value {
  color: #303133;
}
.pagination-wrapper {
  padding: 8px 16px;
  border-top: 1px solid #ebeef5;
  display: flex;
  justify-content: flex-end;
}
.empty-tip {
  text-align: center;
  color: #999;
  padding: 40px 0;
}
.status-hint {
  font-size: 12px;
  color: #909399;
  margin-left: 4px;
}
</style>
<style>
.app-main {
  padding-bottom: 0 !important;
}
</style>
