<template>
  <div class="step-wrap">
    <div class="content-header">
      <div class="content-title">
        <el-icon><Link /></el-icon>
        <span>检查关联模块</span>
      </div>
      <div class="header-actions">
        <button class="relate-btn" :disabled="batchLoading" @click="openBatchAutoConfig">
          <el-icon><MagicStick /></el-icon> 检查关联模块批量操作
        </button>
        <button class="relate-btn" @click="openLeftTreeConfig">
          <el-icon><List /></el-icon> 配置左树字段
        </button>
        <button class="relate-btn" @click="openLeftImageConfig">
          <el-icon><Picture /></el-icon> 配置左图字段
        </button>
      </div>
    </div>

    <div class="module-table-container">
      <el-table
        v-loading="loading"
        :data="list"
        style="width: 100%"
        border
        stripe
      >
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="模块名称" min-width="180">
          <template #default="{ row }">
            <div class="module-name-cell">
              <span class="module-name-text">{{ row.moduleName }}</span>
              <el-tag v-if="row.autoConfig" type="warning" size="small" effect="light">待自动配置</el-tag>
              <div class="module-table-name">{{ row.tableName }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="subsystemName" label="模块分类" min-width="110" />
        <el-table-column label="列表类型" width="100" align="center">
          <template #default="{ row }">{{ listTypeLabel(row.listDisplayType) }}</template>
        </el-table-column>
        <el-table-column label="关联模块" min-width="200" align="center">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.relateFields && row.relateFields.length > 0"
              placement="top"
              effect="dark"
              popper-class="relate-tip-popper"
            >
              <template #content>
                <div v-for="(field, fIdx) in row.relateFields" :key="fIdx" class="tip-line">
                  <div>字段：{{ field.columnName }}（{{ field.columnComment }}）</div>
                  <div>关联模块：{{ field.relateTableName }}（{{ field.relateModuleName }}）
                    <span v-if="field.tabDisplay === '1'" class="tip-tab">[已设页签]</span>
                  </div>
                </div>
              </template>
              <span class="relate-text">
                <b class="count-num">{{ row.relateFieldCount }}</b> 个关联字段 /
                <b class="count-num">{{ row.relateModuleCount }}</b> 个模块
              </span>
            </el-tooltip>
            <span v-else class="empty-text">无关联</span>
          </template>
        </el-table-column>
        <el-table-column label="页签数量" width="150" align="center">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.tabFieldNames && row.tabFieldNames.length > 0"
              placement="top"
              effect="dark"
              popper-class="relate-tip-popper"
            >
              <template #content>
                <div class="tip-line">{{ row.tabFieldNames.join('、') }}</div>
              </template>
              <span class="tab-text">
                <b class="count-num">{{ row.tabFieldCount }}</b> 个
              </span>
            </el-tooltip>
            <span v-else class="empty-text">0 个</span>
          </template>
        </el-table-column>
        <el-table-column label="左树字段" width="100" align="center">
          <template #default="{ row }">
            <el-tooltip v-if="row.leftTreeField" :content="'左树字段：' + row.leftTreeField" placement="top" effect="dark">
              <el-tag type="success" size="small" effect="light">已配置</el-tag>
            </el-tooltip>
            <el-tag v-else type="info" size="small" effect="light">未配置</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="showVisualColumn(row)">
              <el-icon><Eye /></el-icon> 查看
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 配置左树字段确认弹窗 -->
    <el-dialog
      v-model="leftTreeOpen"
      title="配置左树字段"
      width="780px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="将为以下未设置【左树显示】字段的模块，把第一个选项数据源为分类树（远程选项）且选项数量超过两个的选择类字段设置为左树显示（同一模块仅一个字段可开启）"
        style="margin-bottom: 12px"
      />
      <el-table v-loading="leftTreeLoading" :data="leftTreeList" border stripe max-height="420">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="moduleName" label="模块名称" min-width="140" />
        <el-table-column prop="subsystemName" label="模块分类" min-width="110" />
        <el-table-column label="左树字段" min-width="160">
          <template #default="{ row }">
            <span>{{ row.columnComment }}</span>
            <span style="color: #909399; font-size: 12px; margin-left: 4px">{{ row.columnName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="组件" width="100" align="center">
          <template #default="{ row }">{{ componentLabel(row.componentType) }}</template>
        </el-table-column>
        <el-table-column prop="optionCount" label="选项数" width="80" align="center" />
        <el-table-column label="操作" width="80" align="center" fixed="right">
          <template #default="{ row, $index }">
            <el-button link type="danger" size="small" @click="removeLeftTreeRow($index, row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="leftTreeList.length === 0" style="text-align: center; color: #909399; font-size: 13px; margin-top: 10px">
        已移除全部模块，如需配置请重新打开弹窗
      </div>
      <template #footer>
        <el-button @click="leftTreeOpen = false">取 消</el-button>
        <el-button type="primary" :loading="leftTreeConfiguring" :disabled="leftTreeList.length === 0" @click="confirmLeftTreeConfig">确认配置</el-button>
      </template>
    </el-dialog>

    <!-- 配置左图字段确认弹窗 -->
    <el-dialog
      v-model="leftImageOpen"
      title="配置左图字段"
      width="820px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="将为以下列表展示形式需要图片（画廊/图文/卡片/折叠面板）且未配置图片字段的模块，把第一个图片上传字段（卡片/折叠面板可为视频字段）设置为图片字段"
        style="margin-bottom: 12px"
      />
      <el-table v-loading="leftImageLoading" :data="leftImageList" border stripe max-height="420">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="moduleName" label="模块名称" min-width="140" />
        <el-table-column prop="subsystemName" label="模块分类" min-width="110" />
        <el-table-column label="列表类型" width="100" align="center">
          <template #default="{ row }">{{ listTypeLabel(row.listDisplayType) }}</template>
        </el-table-column>
        <el-table-column label="左图字段" min-width="160">
          <template #default="{ row }">
            <span>{{ row.columnComment }}</span>
            <span style="color: #909399; font-size: 12px; margin-left: 4px">{{ row.columnName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="组件" width="100" align="center">
          <template #default="{ row }">{{ componentLabel(row.componentType) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center" fixed="right">
          <template #default="{ row, $index }">
            <el-button link type="danger" size="small" @click="removeLeftImageRow($index, row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="leftImageList.length === 0" style="text-align: center; color: #909399; font-size: 13px; margin-top: 10px">
        已移除全部模块，如需配置请重新打开弹窗
      </div>
      <template #footer>
        <el-button @click="leftImageOpen = false">取 消</el-button>
        <el-button type="primary" :loading="leftImageConfiguring" :disabled="leftImageList.length === 0" @click="confirmLeftImageConfig">确认配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Link, List, MagicStick, Picture, View } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getAppPath } from '@/utils/huidiandian'

const router = useRouter()
// 步骤完成事件：通知父级持久化进度
const emit = defineEmits(['finished'])
// 图标别名
const Eye = View

// 检查关联模块列表
const list = ref([])
const loading = ref(false)
const batchLoading = ref(false)

/** 加载检查关联模块列表 */
async function loadCheckList() {
  loading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/relate/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      list.value = res.data
    } else {
      list.value = []
      ElMessage.error(res.msg || '加载关联检查列表失败')
    }
  } catch (error) {
    console.error('加载关联检查列表失败:', error)
    list.value = []
    ElMessage.error('加载关联检查列表失败')
  } finally {
    loading.value = false
  }
}

/** 检查关联模块批量操作：自动配置选项卡 */
async function openBatchAutoConfig() {
  // 列表未加载时先加载
  if (list.value.length === 0 && !loading.value) {
    await loadCheckList()
  }
  // 找出满足自动配置条件的模块（2个及以上关联到业务模块字段且均未设置选项卡显示）
  const pending = list.value.filter(m => m.autoConfig)
  if (pending.length === 0) {
    ElMessage.info('没有满足自动配置条件的模块：需有2个及以上关联到业务模块的字段且均未设置选项卡显示')
    // 无待自动配置模块说明检查已完成，标记步骤完成
    emit('finished')
    return
  }
  const totalFields = pending.reduce((sum, m) => sum + (m.relateFieldCount || 0), 0)
  const moduleText = pending.slice(0, 6)
    .map(m => `「${m.moduleName}」(${m.relateFieldCount}个字段)`)
    .join('、')
  const confirmMsg = '确定执行检查关联模块批量操作？\n\n' +
    `将为 ${pending.length} 个模块的 ${totalFields} 个相关字段自动开启选项卡显示：\n` +
    moduleText + (pending.length > 6 ? ` 等 ${pending.length} 个模块` : '')
  try {
    await ElMessageBox.confirm(confirmMsg, '检查关联模块批量操作', {
      type: 'warning',
      confirmButtonText: '确定执行',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  batchLoading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/relate/autoConfigTab',
      method: 'post'
    })
    if (res.code === 200 && res.data) {
      const data = res.data
      ElMessage.success(`自动配置完成：${data.moduleCount || 0} 个模块共 ${data.fieldCount || 0} 个字段已设置为选项卡显示`)
      // 批量操作执行成功，标记步骤完成
      emit('finished')
    } else {
      ElMessage.error(res.msg || '自动配置失败')
    }
    // 刷新列表
    await loadCheckList()
  } catch (error) {
    console.error('自动配置选项卡失败:', error)
    ElMessage.error('自动配置选项卡失败: ' + (error.message || '未知错误'))
  } finally {
    batchLoading.value = false
  }
}

// ===================== 配置左树字段（批量规则配置） =====================

const leftTreeOpen = ref(false)
const leftTreeLoading = ref(false)
const leftTreeConfiguring = ref(false)
const leftTreeList = ref([])

// 组件类型中文名
const COMPONENT_TYPE_LABELS = {
  select: '下拉选择',
  radio: '单选',
  cascader: '级联选择',
  'tree-select': '树选择',
  'image-upload': '图片上传',
  video: '视频'
}
function componentLabel(type) {
  return COMPONENT_TYPE_LABELS[type] || type || '-'
}

// 列表展示形式中文名
const LIST_TYPE_LABELS = {
  table: '常规',
  timeline: '时间轴',
  calendar: '日历',
  gantt: '甘特图',
  gallery: '画廊',
  'image-text': '图文',
  'text-only': '题文',
  card: '卡片',
  collapse: '折叠面板'
}
function listTypeLabel(type) {
  return LIST_TYPE_LABELS[type] || type || '常规'
}

/** 打开左树字段配置弹窗：先查询待配置的模块与字段清单 */
async function openLeftTreeConfig() {
  leftTreeLoading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/tree/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data && res.data.length > 0) {
      leftTreeList.value = res.data
      leftTreeOpen.value = true
    } else {
      ElMessage.info(res.code === 200
        ? '所有业务模块均已设置左树显示字段，或没有可配置的选择类字段（数据源为分类树且选项超过两个）'
        : (res.msg || '获取左树字段检查列表失败'))
    }
  } catch (error) {
    console.error('获取左树字段检查列表失败:', error)
    ElMessage.error('获取左树字段检查列表失败')
  } finally {
    leftTreeLoading.value = false
  }
}

/** 弹窗内移除模块：确认配置时仅对剩余模块生效 */
function removeLeftTreeRow(index, row) {
  leftTreeList.value.splice(index, 1)
  ElMessage.info(`已移除「${row.moduleName}」，确认配置时将跳过该模块`)
}

/** 确认批量配置左树字段 */
async function confirmLeftTreeConfig() {
  leftTreeConfiguring.value = true
  try {
    const res = await request({
      url: '/sysintro/module/tree/config',
      method: 'post',
      data: leftTreeList.value.map(r => r.columnId)
    })
    if (res.code === 200) {
      const count = res.data && res.data.moduleCount != null ? res.data.moduleCount : leftTreeList.value.length
      ElMessage.success(`已为 ${count} 个模块配置左树显示`)
      leftTreeOpen.value = false
      leftTreeList.value = []
    } else {
      ElMessage.error(res.msg || '配置左树字段失败')
    }
  } catch (error) {
    console.error('配置左树字段失败:', error)
    ElMessage.error('配置左树字段失败')
  } finally {
    leftTreeConfiguring.value = false
  }
}

// ===================== 配置左图字段（批量规则配置） =====================

const leftImageOpen = ref(false)
const leftImageLoading = ref(false)
const leftImageConfiguring = ref(false)
const leftImageList = ref([])

/** 打开左图字段配置弹窗：先查询待配置的模块与字段清单 */
async function openLeftImageConfig() {
  leftImageLoading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/image/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data && res.data.length > 0) {
      leftImageList.value = res.data
      leftImageOpen.value = true
    } else {
      ElMessage.info(res.code === 200
        ? '列表展示形式需要图片的模块均已配置图片字段，或当前没有可配置的图片/视频字段'
        : (res.msg || '获取左图字段检查列表失败'))
    }
  } catch (error) {
    console.error('获取左图字段检查列表失败:', error)
    ElMessage.error('获取左图字段检查列表失败')
  } finally {
    leftImageLoading.value = false
  }
}

/** 弹窗内移除模块：确认配置时仅对剩余模块生效 */
function removeLeftImageRow(index, row) {
  leftImageList.value.splice(index, 1)
  ElMessage.info(`已移除「${row.moduleName}」，确认配置时将跳过该模块`)
}

/** 确认批量配置左图字段 */
async function confirmLeftImageConfig() {
  leftImageConfiguring.value = true
  try {
    const res = await request({
      url: '/sysintro/module/image/config',
      method: 'post',
      data: leftImageList.value.map(r => r.moduleId)
    })
    if (res.code === 200) {
      const count = res.data && res.data.moduleCount != null ? res.data.moduleCount : leftImageList.value.length
      ElMessage.success(`已为 ${count} 个模块配置图片字段`)
      leftImageOpen.value = false
      leftImageList.value = []
    } else {
      ElMessage.error(res.msg || '配置左图字段失败')
    }
  } catch (error) {
    console.error('配置左图字段失败:', error)
    ElMessage.error('配置左图字段失败')
  } finally {
    leftImageConfiguring.value = false
  }
}

/** 打开模块可视化字段维护 */
function showVisualColumn(row) {
  router.push(getAppPath('/columns/model/visualColumn/' + row.moduleId))
}

// 生命周期：进入本步骤时加载
onMounted(() => {
  loadCheckList()
})
</script>

<style scoped lang="scss">
.step-wrap {
  width: 100%;
}

.content-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid #eee;
}

.content-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.header-actions {
  display: flex;
  gap: 8px;
  align-items: center;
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

  &:disabled {
    opacity: .5;
    cursor: not-allowed;
    background: #fff;
  }
}

.module-table-container {
  width: 100%;
}

.module-name-cell {
  text-align: left;
}

.module-name-text {
  font-weight: 500;
  color: #303133;
  margin-right: 6px;
}

.module-table-name {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.relate-text,
.tab-text {
  cursor: pointer;
  color: #606266;
}

.count-num {
  color: #1890ff;
  font-size: 14px;
}

.empty-text {
  color: #bfbfbf;
}
</style>

<style>
/* 悬浮提示内容（teleport 到 body，需全局样式） */
.relate-tip-popper .tip-line {
  line-height: 1.8;
  max-width: 320px;
  white-space: normal;
}

/* 多个关联字段之间用分隔线区分 */
.relate-tip-popper .tip-line + .tip-line {
  margin-top: 4px;
  padding-top: 4px;
  border-top: 1px dashed rgba(255, 255, 255, .25);
}

.relate-tip-popper .tip-tab {
  color: #67c23a;
  margin-left: 6px;
}
</style>
