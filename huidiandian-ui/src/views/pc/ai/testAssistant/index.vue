<template>
  <div class="ai-assist-container">
    <!-- 顶部操作按钮区  -->
    <div class="header">
      <div class="header-buttons">
        <button class="header-btn"><el-icon><Settings /></el-icon> 配置选项卡</button>
        <button class="header-btn"><el-icon><List /></el-icon> 配置左树字段</button>
        <button class="header-btn"><el-icon><LayoutGrid /></el-icon> 配置字段分组</button>
        <button class="header-btn"><el-icon><List /></el-icon> 精简列表字段</button>
      </div>
    </div>

    <!-- 主体区域 -->
    <div class="test-assistant-container">
      <!-- 左侧步骤列表  -->
      <div class="steps-panel">
        <div v-for="(step, index) in steps" :key="index"
             :class="['step-item',
              {active: currentStep === step.id},
              {completed: step.progress === 100},
              {'in-progress': step.progress > 0 && step.progress < 100},
              {'not-started': step.progress === 0}]"
             @click="currentStep = step.id">
          <div class="step-title">
            <span class="step-index">{{ step.id }}</span>
            <span>{{ step.name }}</span>
          </div>
          <div class="progress-container">
            <div class="progress-bar" :style="{width: step.progress + '%'}"></div>
          </div>
        </div>
      </div>

      <!-- 分隔条 -->
      <div class="divider" @mousedown="startResize"></div>
      <!-- 右侧内容区  -->
      <div class="content-panel">
        <div class="content-header">
          <div class="content-title">
            <el-icon :component="currentStepIcon" />
            <span>{{ currentStepName }}</span>
          </div>
          <div class="header-actions">
            <button v-if="currentStep === 4" class="relate-btn" @click="configureRelateData">
              <el-icon><Link /></el-icon> 配置关联数据
            </button>
            <button v-if="currentStep === 4" class="clear-all-btn" @click="clearAllTestData">
              <el-icon><Trash /></el-icon> 清空全部测试数据
            </button>
          </div>
        </div>
        <!-- 添加测试数据 -->
        <div v-if="currentStep === 4" class="module-table-container">
          <el-table
            v-loading="loading"
            :data="step4Data"
            style="width: 100%"
            border
            stripe
          >
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="name" label="模块名称" min-width="150" />
            <el-table-column prop="typeName" label="模块分类" min-width="120" />
            <el-table-column prop="dataNums" label="测试数据数量" width="120" align="center" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <span :class="['status-badge', getStatusClass(row.status)]">{{ row.status }}</span>
              </template>
            </el-table-column>
            <el-table-column label="进度" width="150" align="center">
              <template #default="{ row }">
                <div class="table-progress">
                  <div class="table-progress-bar"
                       :style="{backgroundColor: getStatusColor(row.status), width: row.progress + '%'}"></div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="250" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="openGenerateDialog(row)">
                  <el-icon><Cog /></el-icon> 生成
                </el-button>
                <el-button type="success" size="small" @click="showModulePage(row)">
                  <el-icon><Eye /></el-icon> 查看
                </el-button>
                <el-button type="danger" size="small" @click="removeModuleTestData(row)">
                  <el-icon><Trash /></el-icon> 清空
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <!-- AI 推荐对话框 -->
    <AiRecommendDialog
      v-model="aiDialog.open"
      :title="aiDialog.title"
      :prompt-params="aiDialog.promptParams"
      :show-result="aiDialog.showResult"
      :alert-config="aiDialog.alertConfig"
      @confirm="handleAiConfirm"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, ElLoading, ElIcon } from 'element-plus'

const router = useRouter()
import {Setting, Grid, List, View, Delete, Link, Coin, Tools} from '@element-plus/icons-vue'
import request from '@/utils/request'
import AiRecommendDialog from '@/components/AiRecommendDialog/index.vue'
import { buildSfcTemplate, buildAgentListSfcFromModelColumns, buildSubListSfcTemplate, isSubTableModel } from "@/utils/sfcGenerator"
import { getModelTable, listModelColumnWithParam } from "@/api/lowCode/model"
import { listPageSource, publishPageVersion, getNextVersion } from "@/api/lowCode/dynamicPage"
import { listModelData, updateModelData } from "@/api/lowCode/data"
import { getAppPath } from '@/utils/huidiandian'

// 图标别名
const Settings = Setting
const LayoutGrid = Grid
const Eye = View
const Trash = Delete
const Database = Coin
const Cog = Tools

// 左侧步骤
const STEP_CONFIG = {
  1: { name: '检查关联模块', icon: Link },
  2: { name: '设置字段分组', icon: LayoutGrid },
  3: { name: '配置工作流', icon: Link },
  4: { name: '添加测试数据', icon: Database }
}

// 步骤
const currentStep = ref(4) // 默认打开【添加测试数据】
const steps = ref([
  { id: 1, name: '检查关联模块', progress: 0 },
  { id: 2, name: '设置字段分组', progress: 0 },
  { id: 3, name: '配置工作流', progress: 0 },
  { id: 4, name: '添加测试数据', progress: 0 }
])

// 仅保留测试数据列表
const step4Data = ref([])
const loading = ref(false)

// AI 推荐对话框
const testDataRow = ref(null)
const testDataCount = ref(10) // 生成数据条数，默认10条
const generating = ref(false) // 生成状态
const aiDialog = ref({
  open: false,
  title: '',
  promptParams: {},
  showResult: true,
  alertConfig: null
})

// 计算属性
const currentStepName = computed(() => {
  const step = steps.value.find(s => s.id === currentStep.value)
  return step ? step.name : ''
})

const currentStepIcon = computed(() => {
  return STEP_CONFIG[currentStep.value]?.icon || Cog
})

// 状态样式
const getStatusClass = (status) => {
  if (status === '已完成') return 'status-completed'
  if (status === '进行中') return 'status-in-progress'
  return 'status-not-started'
}
const getStatusColor = (status) => {
  if (status === '已完成') return '#52c41a'
  if (status === '进行中') return '#faad14'
  return '#d9d9d9'
}

// 拖拽宽度
function startResize(e) {
  e.preventDefault()
  const panel = document.querySelector('.steps-panel')
  const startX = e.clientX
  const w = parseInt(getComputedStyle(panel).width)
  function move(e) {
    const nw = w + e.clientX - startX
    if (nw > 200 && nw < 500) panel.style.width = nw + 'px'
  }
  function stop() {
    removeEventListener('mousemove', move)
    removeEventListener('mouseup', stop)
  }
  addEventListener('mousemove', move)
  addEventListener('mouseup', stop)
}

// ===================== 只保留【添加测试数据】相关方法 =====================
/** 加载模块列表 */
async function loadModuleList() {
  loading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/list',
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      step4Data.value = res.data.map(item => ({
        id: item.moduleId,
        name: item.moduleName,
        typeName: item.subsystemName,
        tableName: item.tableName,
        dataNums: item.dataCount || 0,
        status: item.dataCount > 0 ? '已完成' : '未开始',
        progress: item.dataCount > 0 ? 100 : 0
      }))
    }
  } catch (error) {
    console.error('加载模块列表失败:', error)
    ElMessage.error('加载模块列表失败')
  } finally {
    loading.value = false
  }
}

// 清空全部测试数据
async function clearAllTestData() {
  try {
    await ElMessageBox.confirm('确定清空所有测试数据？', '提示')
    await request({ url: '/sysintro/module/test/date/deleteBatch', method: 'delete' })
    ElMessage.success('操作成功')
    // 重新加载模块列表
    await loadModuleList()
  } catch { }
}

// 配置关联数据
async function configureRelateData() {
  // 1. 检查哪些模块没有数据
  const emptyModules = step4Data.value.filter(m => m.dataNums == 0)
  if (emptyModules.length > 0) {
    const names = emptyModules.map(m => m.name).join('、')
    ElMessage.warning(names + '还没有数据，请添加后再执行此操作')
    return
  }
  try {
    // 2. 遍历所有模块，配置关联字段
    for (const module of step4Data.value) {
      // 获取字段列表
      const colRes = await listModelColumnWithParam({ tableId: module.id })
      const columns = colRes.data?.records || colRes.data || colRes.rows || []

      // 2.1 找出所有 input-relate 字段
      const relateFields = columns.filter(c => c.componentType === 'input-relate' && c.relate)
      if (relateFields.length === 0) continue

      // 2.2 获取该模块的现有数据
      const dataRes = await listModelData(module.tableName, { pageNum: 1, pageSize: 1000000 })
      const moduleData = dataRes.rows || dataRes.data?.records || dataRes.data || []
      if (moduleData.length === 0) continue
      // 2.3 为每个关联字段分配关联数据
      for (const field of relateFields) {
        const relateTable = field.relate
        // 确定选择数量：如果 selectLimit === 1 则选1条，否则选3条
        const selectCount = field.selectLimit === 1 ? 1 : 3
        // 获取关联表全部数据（确保每个数据行都能分配到不同的关联记录）
        const relateRes = await listModelData(relateTable, { pageNum: 1, pageSize: 1000000 })
        const allRelateData = relateRes.rows || relateRes.data?.records || relateRes.data || []

        if (allRelateData.length === 0) continue

        // 初始化可用 ID 池（每次随机排列），每行从中取出不重复的 selectCount 个
        const idPool = [...allRelateData]
        let poolIndex = 0

        // 更新每个数据行的关联字段
        for (let i = 0; i < moduleData.length; i++) {
          const row = moduleData[i]
          // 如果已有值则不覆盖
          if (row[field.columnName]) continue

          // 从 ID 池中获取 selectCount 个不重复的关联记录
          const selected = []
          for (let j = 0; j < selectCount; j++) {
            if (poolIndex >= idPool.length) {
              // ID 池不够用则重新打乱循环使用
              idPool.sort(() => Math.random() - 0.5)
              poolIndex = 0
            }
            selected.push(idPool[poolIndex])
            poolIndex++
          }

          // 取关联记录的ID，逗号分隔
          const relateIds = selected.map(r => r.id).join(',')

          // 更新当前数据行的关联字段
          await updateModelData(module.tableName, row.id, {
            [field.columnName]: relateIds
          })
        }
      }
    }

    ElMessage.success('关联数据配置完成')
    // 重新加载模块列表
    await loadModuleList()
  } catch (error) {
    console.error('配置关联数据失败:', error)
    ElMessage.error('配置关联数据失败: ' + (error.message || '未知错误'))
  }
}

// 打开测试数据生成对话框（直接打开 AI 推荐对话框）
async function openGenerateDialog(row) {
  testDataRow.value = row
  testDataCount.value = 10 // 重置为默认值

  try {
    // 获取提示词信息
    const res = await request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: "317189421122326528",
        moduleId: row.id
      }
    })

    if (res.code === 200 && res.content) {
      // 配置 AI 对话框
      aiDialog.value = {
        open: true,
        title: `为「${row.name}」生成测试数据`,
        promptParams: {
          id: "317189421122326528",
          moduleId: row.id,
          count: testDataCount.value
        },
        showResult: true,
        alertConfig: {
          title: 'AI 智能生成说明',
          description: `将为模块「${row.name}」生成 ${testDataCount.value} 条测试数据，请确认提示词后点击“开始编写”`,
          type: 'info'
        }
      }
    } else {
      ElMessage.warning('未找到对应的提示词配置')
    }
  } catch (error) {
    console.error('获取提示词失败:', error)
    ElMessage.error('获取提示词失败')
  }
}

// AI 推荐确认后执行生成
async function handleAiConfirm(result) {
  if (!result) {
    ElMessage.warning('暂无推荐结果')
    return
  }

  generating.value = true
  try {
    const res = await request({
      url: '/sysintro/module/generateTestData',
      method: 'post',
      data: {
        moduleId: testDataRow.value.id,
        count: testDataCount.value,
        aiPrompt: result // 将 AI 生成的提示词传递给后端
      }
    })

    if (res.code === 200) {
      ElMessage.success(res.msg || '生成测试数据成功')
      aiDialog.value.open = false

      // 重新加载模块列表以更新数据数量
      await loadModuleList()

      // 自动生成页面、菜单并打开列表页
      await generatePagesAndMenu(testDataRow.value)
    } else {
      ElMessage.error(res.msg || '生成测试数据失败')
    }
  } catch (error) {
    console.error('生成测试数据失败:', error)
    ElMessage.error('生成测试数据失败')
  } finally {
    generating.value = false
  }
}

/**
 * 发布自动生成的页面
 */
async function publishAutoPage(pageCode, modelId, row) {
  const moduleName = row.tableName || 'module'
  const routePath = `/dynamic/${moduleName}/${pageCode}`

  // 获取下一个版本号
  const versionRes = await getNextVersion({ pageCode, terminalType: 'pc', modelId })
  const versionNum = versionRes.data || 'v1.0.0'

  return publishPageVersion({
    pageCode,
    versionNum,
    routePath,
    terminalType: 'pc',
    modelId
  })
}

/**
 * 自动生成页面、菜单并打开列表页
 * @param {Object} moduleRow - 模块信息行
 */
async function generatePagesAndMenu(moduleRow) {
  try {
    // 1. 获取模型和字段信息
    const [tableRes, colRes] = await Promise.all([
      getModelTable(moduleRow.id),
      listModelColumnWithParam({ tableId: moduleRow.id })
    ])

    const table = tableRes.data
    const columns = colRes.data?.records || colRes.data || colRes.rows || []

    // 2. 查询该模型下是否已存在页面
    const pageRes = await listPageSource({ modelId: table.id, terminalType: 'pc' })
    const existingPages = pageRes.rows || pageRes.data?.records || pageRes.data || []
    const existingList = existingPages.find(p => p.pageType === 'list')
    const existingForm = existingPages.find(p => p.pageType === 'form')

    // 3. 如果页面已存在，直接访问
    if (existingList && existingForm) {
      ElMessage.success('页面已存在，正在打开...')
      setTimeout(() => {
        showModulePage(moduleRow)
      }, 300)
      return
    }

    // 4. 页面不存在，开始生成
    ElMessage.info('正在生成页面和发布...')

    // 5. 生成电脑版的列表页源码
    const vueListSource = isSubTableModel(columns, table.tableName)
      ? buildSubListSfcTemplate(table, columns)
      : buildAgentListSfcFromModelColumns(table, columns)
    const pageName = (table.tableComment || table.moduleName || moduleRow.name) + '管理'

    const listPageData = {
      pageName: pageName,
      pageCode: 'list',
      modelId: table.id,
      pageCategory: table.categoryId,
      pageType: 'list',
      terminalType: 'pc',
      status: '0',
      vueSource: vueListSource
    }

    if (existingList) {
      listPageData.id = existingList.id
    }

    const saveListRes = await request({
      url: '/api/lowcode/page/source/save',
      method: 'post',
      data: listPageData
    })

    if (saveListRes.code !== 200) {
      throw new Error('生成列表页失败')
    }

    // 6. 生成电脑版的表单页源码
    const vueFormSource = buildSfcTemplate(table, columns)
    const formPageName = (table.tableComment || table.moduleName || moduleRow.name) + ' - 表单页面'

    const formPageData = {
      pageName: formPageName,
      pageCode: 'form',
      modelId: table.id,
      pageCategory: table.categoryId,
      pageType: 'form',
      terminalType: 'pc',
      status: '0',
      vueSource: vueFormSource
    }

    if (existingForm) {
      formPageData.id = existingForm.id
    }

    const saveFormRes = await request({
      url: '/api/lowcode/page/source/save',
      method: 'post',
      data: formPageData
    })

    if (saveFormRes.code !== 200) {
      throw new Error('生成表单页失败')
    }

    ElMessage.success('页面保存成功')

    // 7. 编译发布页面
    ElMessage.info('正在编译发布页面...')
    try {
      const publishRes = await publishAutoPage('list', table.id, moduleRow)
      if (publishRes.code === 200) {
        ElMessage.success('列表页发布成功')
      } else {
        console.warn('列表页发布失败:', publishRes.msg)
      }
    } catch (pubErr) {
      console.warn('列表页发布异常:', pubErr)
    }

    try {
      const publishFormRes = await publishAutoPage('form', table.id, moduleRow)
      if (publishFormRes.code === 200) {
        ElMessage.success('表单页发布成功')
      } else {
        console.warn('表单页发布失败:', publishFormRes.msg)
      }
    } catch (pubErr) {
      console.warn('表单页发布异常:', pubErr)
    }

    // 8. 生成隐藏菜单（如已存在则跳过）
    const menuName = moduleRow.name
    const menuPath = moduleRow.tableName ? moduleRow.tableName.substring(3) : 'module'
    const menuComponent = 'custom/' + menuPath + '/list'

    // 先查询是否已存在同名菜单
    const menuListRes = await request({
      url: '/system/menu/list',
      method: 'get',
      params: { menuName }
    })

    const existingMenu = menuListRes.data?.find(m => m.menuName === menuName)

    if (existingMenu) {
      ElMessage.success('菜单已存在，跳过创建')
    } else {
      try {
        const menuRes = await request({
          url: '/system/menu',
          method: 'post',
          data: {
            menuName,
            parentId: moduleRow.subsystemId || 0,
            orderNum: 0,
            path: menuPath,
            component: menuComponent,
            query: '',
            isFrame: '1',
            isCache: '0',
            menuType: 'C',
            visible: '1',
            status: '0'
          }
        })

        if (menuRes.code === 200) {
          ElMessage.success('菜单生成成功')
        } else {
          console.warn('菜单生成失败:', menuRes.msg)
        }
      } catch (menuError) {
        console.warn('生成菜单时出错:', menuError)
      }
    }

    // 9. 打开列表页
    setTimeout(() => {
      showModulePage(moduleRow)
      ElMessage.success('已打开列表页')
    }, 1000)

  } catch (error) {
    console.error('生成页面或菜单失败:', error)
    ElMessage.error('生成页面或菜单失败: ' + (error.message || '未知错误'))
  }
}

// 打开模块页面（在当前tab页中打开）
function showModulePage(row) {
  router.push(getAppPath('/dynamic/' + row.tableName + '/list'))
}

// 清空单个模块测试数据
async function removeModuleTestData(row) {
  try {
    await ElMessageBox.confirm('确定清空该模块数据？')
    await request({ url: '/sysintro/module/test/date/delete/' + row.id, method: 'delete' })
    ElMessage.success('操作成功')
    await loadModuleList()
  } catch { }
}

// 生命周期
onMounted(() => {
  loadModuleList()
})

onBeforeUnmount(() => {})
</script>

<style scoped lang="scss">
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  font-family: 'Microsoft YaHei', sans-serif;
}

.ai-assist-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  overflow: hidden;
}

.header {
  height: 60px;
  background: #e6f7ff;
  display: flex;
  align-items: center;
  padding: 0 20px;
  box-shadow: 0 2px 4px #0001;
}

.header-buttons {
  display: flex;
  gap: 12px;
}

.header-btn {
  padding: 8px 14px;
  background: #fff;
  border: 1px solid #ddd;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  transition: .2s;

  &:hover {
    background: #f0f0f0;
    border-color: #1890ff66;
  }
}

.test-assistant-container {
  display: flex;
  flex: 1;
  overflow: hidden;
  padding: 0 10px;
}

.steps-panel {
  width: 280px;
  background: #fff;
  border-right: 1px solid #eee;
  overflow-y: auto;
}

.step-item {
  padding: 16px 20px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;

  &.active {
    background: #e6f7ff;
    border-left: 4px solid #1890ff;
  }
}

.step-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  font-size: 14px;
}

.step-index {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
}

.progress-container {
  height: 6px;
  background: #f5f5f5;
  border-radius: 3px;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background: #52c41a;
  transition: width .3s;
}

.divider {
  width: 2px;
  background: #e8e8e8;
  cursor: col-resize;

  &:hover {
    background: #1890ff;
  }
}

.content-panel {
  flex: 1;
  padding: 20px;
  background: #fff;
  overflow: auto;
}

.content-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid #eee;
}

.module-table-container {
  width: 100%;
}

.status-badge {
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 12px;
}

.status-completed {
  background: #f6ffed;
  color: #52c41a;
}

.status-in-progress {
  background: #fffbe6;
  color: #faad14;
}

.status-not-started {
  background: #f0f0f0;
  color: #666;
}

.table-progress {
  width: 100px;
  height: 6px;
  background: #f5f5f5;
  border-radius: 3px;
  overflow: hidden;
}

.table-progress-bar {
  height: 100%;
}

.action-btn {
  background: none;
  border: none;
  color: #1890ff;
  cursor: pointer;
  margin-right: 8px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.header-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.clear-all-btn {
  padding: 6px 12px;
  border: 1px solid #ff4d4f;
  color: #ff4d4f;
  background: #fff;
  border-radius: 4px;
  cursor: pointer;
}

.relate-btn {
  padding: 6px 12px;
  border: 1px solid #1890ff;
  color: #1890ff;
  background: #fff;
  border-radius: 4px;
  cursor: pointer;

  &:hover {
    background: #e6f7ff;
  }
}
</style>
