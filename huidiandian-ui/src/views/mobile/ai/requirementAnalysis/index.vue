<template>
  <div class="requirement-page">
    <mobile-page-header title="需求分析" />

    <div class="page-body">
      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="record-list">
          <div v-for="item in recordList" :key="item.id" class="record-card" @click="openDetail(item)">
            <div class="record-head">
              <span class="record-name">{{ item.projectName }}</span>
              <van-icon name="arrow" class="record-arrow" />
            </div>

            <div class="record-summary">{{ item.summary || '暂未填写系统功能简介' }}</div>

            <div class="record-info">
              <div class="info-row">
                <span class="info-label">需求内容</span>
                <span class="info-value">{{ item.requirementContent || '暂未填写' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">系统需求分析</span>
                <span class="info-value">{{ item.responseContent || '暂未填写' }}</span>
              </div>
            </div>

            <div class="record-foot">
              <span class="meta-item">
                <van-icon name="clock-o" /> {{ proxy.parseTime(item.updateTime || item.createTime) || '-' }}
              </span>
              <span class="foot-edit" @click.stop="openEdit(item)">
                <van-icon name="edit" /> 编辑
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && recordList.length === 0" description="暂无需求分析数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && recordList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 需求分析详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '85%' }" @closed="handleDetailClosed">
      <div class="detail-panel">
        <div class="detail-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove($event, 'detail')"
          @touchend.passive="onTouchEnd">
          <h3 class="detail-title">{{ detailData.projectName }}</h3>
          <span class="close-btn" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="detail-body">
          <div class="detail-row">
            <span class="detail-label">项目名称</span>
            <span class="detail-value">{{ detailData.projectName || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">系统功能简介</span>
            <span class="detail-value">{{ detailData.summary || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">需求内容</span>
            <span class="detail-value">{{ detailData.requirementContent || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">系统需求分析</span>
            <span class="detail-value">{{ detailData.responseContent || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">更新时间</span>
            <span class="detail-value">{{ proxy.parseTime(detailData.updateTime || detailData.createTime) || '-' }}</span>
          </div>
        </div>

        <div class="popup-actions">
          <van-button block round plain class="action-btn" @click="detailVisible = false">取消</van-button>
          <van-button block round type="primary" class="action-btn" @click="openEdit(detailData)">编辑</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 修改需求分析 -->
    <van-popup v-model:show="editVisible" position="bottom" round :style="{ height: '90%' }" @closed="handleEditClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove($event, 'edit')"
          @touchend.passive="onTouchEnd">
          <h3>修改需求分析</h3>
          <div class="header-actions">
            <span class="header-action" @click="handleAutoWrite">自动编写</span>
            <span class="close-btn" @click="editVisible = false">
              <van-icon name="cross" size="18" />
            </span>
          </div>
        </div>

        <div class="panel-body">
          <van-form ref="formRef" class="requirement-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.projectName" label="项目名称" placeholder="请输入项目名称" maxlength="200" required
                :rules="[{ required: true, message: '项目名称不能为空' }]" />
              <van-field v-model="form.summary" label="系统功能简介" type="textarea" rows="4" maxlength="2000"
                placeholder="作为 {web_summary} 占位符的内容来源" />
              <van-field v-model="form.requirementContent" label="需求内容" type="textarea" rows="8" maxlength="20000"
                placeholder="请输入详细的需求描述" />
              <van-field v-model="form.responseContent" label="系统需求分析" type="textarea" rows="8" maxlength="20000"
                placeholder="请输入系统需求分析" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="editVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 自动生成需求分析 -->
    <van-popup v-model:show="aiVisible" position="bottom" round :style="{ height: '90%' }" @closed="handleAiClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove($event, 'ai')"
          @touchend.passive="onTouchEnd">
          <h3>自动生成需求分析</h3>
          <span class="close-btn" @click="aiVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="ai-body">
          <div class="ai-block">
            <div class="ai-block-head">
              <span class="ai-block-title">提问内容</span>
              <span class="ai-link" @click="copyQuestion">复制</span>
            </div>
            <van-field v-model="aiQuestion" type="textarea" rows="5" class="ai-field"
              placeholder="正在加载提问内容..." />
          </div>

          <div class="ai-block">
            <div class="ai-block-head">
              <span class="ai-block-title">返回结果</span>
              <span v-if="aiResult && !aiLoading" class="ai-link" @click="handleContinueGenerate">继续编写</span>
              <van-loading v-else-if="aiLoading" size="14px">生成中...</van-loading>
            </div>
            <van-field v-model="aiResult" type="textarea" rows="10" class="ai-field" placeholder="等待推荐结果..." />
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="handleAiCancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="aiLoading" :disabled="aiLoading"
            @click="handleAiExecute">开始编写</van-button>
          <van-button round block type="success" class="footer-btn" :disabled="aiLoading || !aiResult"
            @click="handleAiConfirm">应用结果</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileRequirementAnalysis">
import { ref, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import { getDetail, updateRecord } from '@/api/ai/requirementAnalysis'
import { listRole } from '@/api/system/role'
import { listCategoryTree } from '@/api/system/categoryTree'
import request from '@/utils/request'
import { getToken } from '@/utils/auth'
import { copyText } from '@/utils/huidiandian'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

/** 与电脑版一致的自动编写提示词 ID */
const PROMPT_ID = '313256934906138624'

const { proxy } = getCurrentInstance()

const loading = ref(true)
const refreshing = ref(false)
const recordList = ref([])
const total = ref(0)

const detailVisible = ref(false)
const detailData = ref({})

const editVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = ref({
  id: undefined,
  projectName: '',
  summary: '',
  requirementContent: '',
  responseContent: ''
})

const aiVisible = ref(false)
const aiQuestion = ref('')
const aiResult = ref('')
const aiLoading = ref(false)
const aiTaskId = ref('')
let aiAbortController = null

const hasMore = computed(() => recordList.value.length < total.value)

/** 查询需求分析记录（该接口按应用维度返回单条记录，无分页参数） */
function getData(isRefresh = false) {
  if (isRefresh) {
    refreshing.value = true
  }
  loading.value = true
  getDetail().then(res => {
    const data = res.data
    recordList.value = data && data.id ? [data] : []
    total.value = res.total || recordList.value.length
    if (recordList.value.length > 0 && !recordList.value[0].summary) {
      fillDefaultSummary()
    }
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 系统功能简介为空时，用角色与子系统名称生成默认内容 */
function fillDefaultSummary() {
  Promise.all([
    listRole({ pageNum: 1, pageSize: 100 }),
    listCategoryTree({ categoryType: 'module_type', status: '0' })
  ]).then(([roleRes, categoryRes]) => {
    const roleNames = (roleRes.rows || []).map(r => r.roleName).filter(Boolean).join('、')

    const nodes = categoryRes.data || []
    const rootNode = nodes.find(n => n.value === 'module_type_root')
    const rootId = rootNode ? rootNode.id : 1
    const subsystemNames = nodes
      .filter(n => n.parentId === rootId)
      .map(n => n.label)
      .filter(Boolean)
      .join('、')

    const lines = []
    if (roleNames) {
      lines.push(`系统有以下几个主要业务角色：${roleNames}`)
    }
    if (subsystemNames) {
      lines.push(`系统有以下几个主要子系统：${subsystemNames}`)
    }
    if (lines.length && recordList.value.length > 0) {
      recordList.value[0].summary = lines.join('\n')
    }
  }).catch(() => {})
}

function loadMore() {
  getData()
}

function onRefresh() {
  getData(true)
}

/** 查看详情 */
function openDetail(item) {
  detailData.value = { ...item }
  detailVisible.value = true
}

/** 详情弹层关闭后刷新背后数据 */
function handleDetailClosed() {
  getData()
}

/** 打开修改弹层 */
function openEdit(item) {
  form.value = {
    id: item.id,
    projectName: item.projectName || '',
    summary: item.summary || '',
    requirementContent: item.requirementContent || '',
    responseContent: item.responseContent || ''
  }
  detailVisible.value = false
  editVisible.value = true
}

/** 弹层关闭后刷新背后数据 */
function handleEditClosed() {
  saving.value = false
  getData()
}

/** 保存修改 */
function submitForm() {
  formRef.value.validate().then(() => {
    saving.value = true
    updateRecord(form.value).then(() => {
      showSuccessToast('保存成功')
      editVisible.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 自动编写：先保存当前内容，再打开生成弹层 */
function handleAutoWrite() {
  formRef.value.validate().then(() => {
    saving.value = true
    updateRecord(form.value).then(() => {
      saving.value = false
      openAiDialog()
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 打开生成弹层并加载提示词 */
function openAiDialog() {
  aiQuestion.value = ''
  aiResult.value = ''
  aiLoading.value = false
  aiTaskId.value = ''
  aiVisible.value = true
  request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: {
      id: PROMPT_ID,
      nodeId: '',
      moduleId: '',
      templateId: '',
      columnId: '',
      dataServiceId: '',
      selectedModelIds: '',
      dataId: ''
    }
  }).then(res => {
    aiQuestion.value = res.content || ''
  }).catch(() => {
    showToast('获取提示词失败')
  })
}

/** 过滤生成结果中的无效编号 */
function sanitizeAiText(text) {
  if (!text || typeof text !== 'string') return text
  return text.replace(/\bundefined\.\s*/g, '')
}

/** 开始编写 */
function handleAiExecute() {
  if (!aiQuestion.value) {
    showToast('提问内容不能为空')
    return
  }
  if (!aiTaskId.value) {
    aiTaskId.value = 'task_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)
    aiResult.value = ''
  }
  performStreamRequest(aiQuestion.value, aiTaskId.value)
}

/** 继续编写 */
function handleContinueGenerate() {
  if (!aiResult.value) return
  const newTaskId = 'task_cont_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)
  const lastPart = aiResult.value.slice(-500)
  const continuationPrompt = `请接着下面的内容继续写，不要重复已有的内容：\n\n[...省略前面内容...]\n${lastPart}`
  performStreamRequest(continuationPrompt, newTaskId, true)
}

/** 从流式分片中取出文本 */
function extractStreamChunkText(rawContent) {
  const text = rawContent.trim()
  if (!text || text === '[DONE]') {
    return ''
  }
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object') {
      if (parsed.content != null) {
        return String(parsed.content)
      }
      if (parsed.choices?.[0]?.delta?.content != null) {
        return String(parsed.choices[0].delta.content)
      }
      return ''
    }
  } catch (e) {
    // 非 JSON 对象时按原样追加
  }
  return text
}

/** 流式生成请求 */
async function performStreamRequest(content, taskId, isAppend = false) {
  aiLoading.value = true
  const originalResult = isAppend ? aiResult.value : ''

  if (aiAbortController) aiAbortController.abort()
  aiAbortController = new AbortController()

  try {
    const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream'
      },
      signal: aiAbortController.signal,
      body: JSON.stringify({
        content: content,
        taskId: taskId
      })
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }

    const contentType = response.headers.get('content-type') || ''
    if (contentType.includes('application/json')) {
      const errJson = await response.json().catch(() => ({}))
      aiLoading.value = false
      showToast(errJson.msg || '生成失败')
      return
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let fullText = ''

    try {
      while (true) {
        const { value, done } = await reader.read()
        if (value) {
          buffer += decoder.decode(value, { stream: true })
        }

        let lineBreakIdx
        while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
          const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '')
          buffer = buffer.slice(lineBreakIdx + 1)

          if (line.startsWith('data:')) {
            const chunk = line.slice(5)
            if (chunk === '[DONE]') {
              aiLoading.value = false
              showSuccessToast(isAppend ? '已继续生成完成' : '生成完成')
              return
            }
            const chunkText = extractStreamChunkText(chunk)
            if (chunkText) {
              fullText += chunkText
              aiResult.value = originalResult + fullText
            }
          }
        }

        if (done) break
      }
    } finally {
      reader.releaseLock()
    }

    aiLoading.value = false
    showSuccessToast(isAppend ? '已继续生成完成' : '生成完成')
  } catch (err) {
    if (err.name === 'AbortError') {
      return
    }
    aiLoading.value = false
    showToast('生成中断，请重试')
  }
}

/** 取消生成 */
function handleAiCancel() {
  if (aiAbortController) {
    aiAbortController.abort()
    aiAbortController = null
  }
  aiLoading.value = false
  aiVisible.value = false
}

/** 生成弹层关闭后终止请求并刷新背后数据 */
function handleAiClosed() {
  if (aiAbortController) {
    aiAbortController.abort()
    aiAbortController = null
  }
  aiLoading.value = false
  getData()
}

/** 应用生成结果 */
function handleAiConfirm() {
  if (!aiResult.value) {
    showToast('暂无生成结果可应用')
    return
  }
  const content = aiResult.value.replace(/```json/g, '').replace(/```/g, '').trim()
  try {
    const data = JSON.parse(content)
    if (data.summary) form.value.requirementContent = sanitizeAiText(data.summary)
    if (data.responseContent) form.value.responseContent = sanitizeAiText(data.responseContent)
  } catch (e) {
    form.value.responseContent = sanitizeAiText(aiResult.value)
  }
  showSuccessToast('需求分析已生成并填入')
  aiVisible.value = false
}

/** 复制提问内容 */
function copyQuestion() {
  if (!aiQuestion.value) {
    showToast('暂无内容可复制')
    return
  }
  copyText(aiQuestion.value).then(() => {
    showSuccessToast('复制成功')
  }).catch(() => {
    showToast('复制失败，请手动选中内容')
  })
}

/** 下滑关闭手势 */
const dragStartY = ref(0)
function onTouchStart(event) {
  dragStartY.value = event.touches[0].clientY
}
function onTouchMove(event, target) {
  if (event.touches[0].clientY - dragStartY.value <= 80) return
  if (target === 'detail') {
    detailVisible.value = false
  } else if (target === 'edit') {
    editVisible.value = false
  } else if (target === 'ai') {
    aiVisible.value = false
  }
}
function onTouchEnd() {
  dragStartY.value = 0
}

onMounted(() => {
  getData()
})
</script>

<style lang="scss" scoped>
.requirement-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.record-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.record-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .record-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .record-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .record-arrow {
      flex-shrink: 0;
      color: #CBD5E1;
    }
  }

  .record-summary {
    margin-top: 8px;
    font-size: 13px;
    line-height: 20px;
    color: #475569;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
    word-break: break-all;
  }

  .record-info {
    margin-top: 10px;

    .info-row {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;
      font-size: 12px;
      line-height: 18px;

      .info-label {
        flex-shrink: 0;
        width: 76px;
        color: #94A3B8;
      }

      .info-value {
        flex: 1;
        min-width: 0;
        color: #475569;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }

  .record-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }

    .foot-edit {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      min-height: 44px;
      padding-left: 12px;
      color: #3B82F6;
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

.close-btn {
  flex-shrink: 0;
  min-width: 44px;
  min-height: 44px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  color: #64748B;
}

/* 详情弹层 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));
  box-sizing: border-box;

  .detail-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;

    .detail-title {
      flex: 1;
      min-width: 0;
      margin: 0;
      font-size: 17px;
      font-weight: 800;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .detail-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    margin-top: 8px;

    .detail-row {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 12px;
      margin-bottom: 8px;
      background: #F8FAFC;
      border-radius: 12px;

      .detail-label {
        width: 76px;
        flex-shrink: 0;
        font-size: 12px;
        color: #94A3B8;
        line-height: 20px;
      }

      .detail-value {
        flex: 1;
        min-width: 0;
        font-size: 13px;
        color: #475569;
        line-height: 20px;
        white-space: pre-wrap;
        word-break: break-all;
      }
    }
  }

  .popup-actions {
    display: flex;
    align-items: center;
    gap: 12px;
    padding-top: 12px;
    border-top: 1px solid #F1F5F9;
    flex-shrink: 0;

    .action-btn {
      flex: 1;
      min-height: 44px;
      font-size: 15px;
    }
  }
}

/* 弹层通用骨架 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;
  box-sizing: border-box;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .header-actions {
    display: flex;
    align-items: center;
    gap: 4px;
    flex-shrink: 0;
  }

  .header-action {
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    padding: 0 8px;
    font-size: 14px;
    color: #3B82F6;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  .requirement-form {
    :deep(.van-field__label) {
      width: 84px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 14px;
  }
}

/* 生成弹层 */
.ai-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  .ai-block {
    margin-bottom: 12px;

    .ai-block-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      padding: 0 16px 6px;

      .ai-block-title {
        font-size: 13px;
        font-weight: 600;
        color: #334155;
      }

      .ai-link {
        display: inline-flex;
        align-items: center;
        min-height: 44px;
        padding: 0 6px;
        font-size: 13px;
        color: #3B82F6;
      }
    }

    .ai-field {
      :deep(.van-field__control) {
        font-size: 13px;
        line-height: 20px;
      }
    }
  }
}
</style>
