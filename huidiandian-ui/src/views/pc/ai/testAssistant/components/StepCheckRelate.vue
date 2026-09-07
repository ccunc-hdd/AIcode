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
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="showVisualColumn(row)">
              <el-icon><Eye /></el-icon> 查看
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Link, MagicStick, View } from '@element-plus/icons-vue'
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
