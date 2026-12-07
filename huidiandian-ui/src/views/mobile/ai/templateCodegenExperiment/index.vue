<template>
  <div class="template-codegen-page">
    <mobile-page-header title="模板出码实验" />

    <div class="page-body">
      <!-- 实验开关状态 -->
      <div class="status-card" :class="status.enabled ? 'is-on' : 'is-off'">
        <van-loading v-if="loading" size="16px" />
        <template v-else>
          <van-icon :name="status.enabled ? 'passed' : 'info-o'" size="16" class="status-icon" />
          <div class="status-text">{{ statusText }}</div>
        </template>
      </div>

      <div v-if="!loading && status.lineMultisetLimitation" class="hint-card">
        <van-icon name="warning-o" size="14" class="hint-icon" />
        <span class="hint-text">{{ status.lineMultisetLimitation }}</span>
      </div>

      <van-tabs v-model:active="activeTab" class="page-tabs" color="#3B82F6" title-active-color="#3B82F6"
        title-inactive-color="#64748B" line-width="24px">
        <van-tab title="资格校验" name="eligibility" />
        <van-tab title="门禁评估" name="gate" />
      </van-tabs>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="result-list">
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>

          <!-- 资格校验 / 骨架预览 -->
          <template v-if="!loading && activeTab === 'eligibility'">
            <div class="panel-card">
              <div class="card-head">
                <span class="card-title">1. 资格校验 / 骨架预览</span>
              </div>

              <div class="field-block">
                <div class="field-label">mappingJson</div>
                <van-field v-model="mappingText" type="textarea" rows="8" class="json-field"
                  placeholder="粘贴 W1 mapping_json（对象 JSON）" />
              </div>

              <div class="field-block">
                <div class="field-label">overlay</div>
                <van-field v-model="overlayText" type="textarea" rows="4" class="json-field"
                  placeholder="可选 overlay JSON（queryFields / valueLabels）" />
              </div>

              <div class="card-actions">
                <van-button class="action-btn" type="primary" round block :loading="busy"
                  @click="checkEligibility">校验资格</van-button>
                <van-button class="action-btn" type="success" plain round block :loading="busy"
                  @click="previewSkeleton">生成骨架</van-button>
              </div>
            </div>

            <div v-if="eligibility" class="panel-card">
              <div class="card-head">
                <span class="card-title">资格结果</span>
                <van-tag :type="eligibility.eligible ? 'success' : 'danger'">
                  {{ eligibility.eligible ? '合格' : '不合格' }}
                </van-tag>
              </div>
              <div v-if="eligibility.pageKind" class="detail-row">
                <span class="detail-label">页面类型</span>
                <span class="detail-value">{{ eligibility.pageKind }}</span>
              </div>
              <div v-if="eligibility.rejectionReason" class="detail-row">
                <span class="detail-label">原因</span>
                <span class="detail-value is-danger">{{ eligibility.rejectionReason }}</span>
              </div>
            </div>

            <div v-if="skeleton.vueSource" class="panel-card">
              <div class="card-head">
                <span class="card-title">骨架结果</span>
                <span class="card-action" @click="sourceVisible = true">查看全文</span>
              </div>
              <div class="metric-grid">
                <div class="metric-item">
                  <span class="metric-label">锚点数</span>
                  <span class="metric-value">{{ formatValue(skeleton.modelFillAnchorCount) }}</span>
                </div>
                <div class="metric-item">
                  <span class="metric-label">耗时ms</span>
                  <span class="metric-value">{{ formatValue(skeleton.generationDurationMs) }}</span>
                </div>
                <div class="metric-item">
                  <span class="metric-label">字符数</span>
                  <span class="metric-value">{{ formatValue(skeleton.outputLengthChars) }}</span>
                </div>
                <div v-if="skeleton.lineMultisetDistance >= 0" class="metric-item">
                  <span class="metric-label">行多重集距离</span>
                  <span class="metric-value">{{ formatValue(skeleton.lineMultisetDistance) }}</span>
                </div>
              </div>
              <div class="code-card">
                <pre class="code-text">{{ skeleton.vueSource }}</pre>
              </div>
            </div>

            <van-empty v-if="!eligibility && !skeleton.vueSource" description="尚未执行资格校验" />
          </template>

          <!-- 五项阈值门禁评估 -->
          <template v-if="!loading && activeTab === 'gate'">
            <div v-for="arm in armConfigs" :key="arm.key" class="panel-card">
              <div class="card-head">
                <span class="card-title">{{ arm.title }}</span>
                <span class="card-action" @click="openArmEditor(arm.key)">编辑</span>
              </div>
              <div v-for="row in armRows(arm.key)" :key="row.label" class="detail-row">
                <span class="detail-label">{{ row.label }}</span>
                <span class="detail-value">{{ row.value }}</span>
              </div>
            </div>

            <van-button class="gate-btn" type="warning" round block :loading="busy" @click="evaluateGate">
              评估门禁
            </van-button>

            <div v-if="gateResult" class="panel-card">
              <div class="card-head">
                <span class="card-title">门禁结论</span>
                <van-tag :type="gateResult.passed ? 'success' : 'danger'">
                  {{ gateResult.passed ? '通过' : '未通过' }}
                </van-tag>
              </div>
              <div class="gate-summary" :class="gateResult.passed ? 'is-on' : 'is-off'">{{ gateMessage }}</div>
            </div>

            <div v-if="gateResult" class="panel-card">
              <div class="card-head">
                <span class="card-title">检查项</span>
                <span class="card-count">{{ checks.length }} 项</span>
              </div>
              <div v-for="(check, index) in visibleChecks" :key="index" class="check-card">
                <div class="check-head">
                  <span class="check-name">{{ check.name || '-' }}</span>
                  <van-tag :type="check.passed ? 'success' : 'danger'">
                    {{ check.passed ? '通过' : '未通过' }}
                  </van-tag>
                </div>
                <div class="detail-row">
                  <span class="detail-label">实际</span>
                  <span class="detail-value">{{ check.actualDescription || '-' }}</span>
                </div>
                <div class="detail-row">
                  <span class="detail-label">阈值</span>
                  <span class="detail-value">{{ check.thresholdDescription || '-' }}</span>
                </div>
                <div class="detail-row">
                  <span class="detail-label">备注</span>
                  <span class="detail-value">{{ check.limitationNote || '-' }}</span>
                </div>
              </div>
              <div v-if="hasMoreChecks" class="load-more" @click="loadMoreChecks">加载更多</div>
              <div v-else-if="checks.length > 0" class="list-end">已显示全部 {{ checks.length }} 项</div>
            </div>

            <van-empty v-if="!gateResult" description="尚未评估门禁" />
          </template>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 聚合指标编辑 -->
    <van-popup v-model:show="armOpen" position="bottom" round :style="popupStyle('arm', '90%')" @closed="onArmClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'arm')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ armTitle }}</h3>
          <span class="panel-action" @click="armOpen = false"><van-icon name="cross" size="18" /></span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false">
            <van-field v-model="armForm.sampleCount" type="digit" label="样本数" placeholder="0" />
            <van-field v-model="armForm.firstRoundCompilePassCount" type="digit" label="首轮编译通过数"
              placeholder="0" />
            <van-field v-model="armForm.totalInputTokens" type="digit" label="输入Token合计" placeholder="0" />
            <van-field v-model="armForm.totalLineMultisetDistance" type="digit" label="行距离合计" placeholder="0" />
            <van-field v-model="armForm.lineMultisetSampleCount" type="digit" label="行距离样本数" placeholder="0" />
            <van-field v-model="armForm.elapsedText" type="textarea" rows="3" label="耗时样本ms"
              placeholder="逗号或换行分隔，如 1200,1500,1800" />
            <template v-if="armKey === 'template'">
              <van-field v-model="armForm.manualAcceptPassCount" type="digit" label="人工验收通过数"
                placeholder="请输入" />
              <van-field v-model="armForm.manualAcceptSampleCount" type="digit" label="人工验收样本数"
                placeholder="请输入" />
            </template>
          </van-cell-group>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round block plain @click="armOpen = false">取消</van-button>
          <van-button class="footer-btn" round block type="primary" @click="confirmArm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 骨架源码 -->
    <van-popup v-model:show="sourceVisible" position="bottom" round :style="popupStyle('source', '88%')"
      @closed="onSourceClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'source')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">骨架源码</h3>
          <span class="panel-action" @click="sourceVisible = false"><van-icon name="cross" size="18" /></span>
        </div>

        <div class="panel-body">
          <pre class="source-text">{{ skeleton.vueSource }}</pre>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round block plain @click="sourceVisible = false">关闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileTemplateCodegenExperiment">
import { ref, reactive, computed, onMounted } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import {
  getTemplateCodegenExperimentStatus,
  checkTemplateCodegenEligibility,
  previewTemplateCodegenSkeleton,
  evaluateTemplateCodegenGate
} from '@/api/ai/templateCodegenExperiment'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const loading = ref(true)
const refreshing = ref(false)
const busy = ref(false)
const activeTab = ref('eligibility')

const status = reactive({
  enabled: false,
  lineMultisetLimitation: ''
})

const mappingText = ref('')
const overlayText = ref('')
const eligibility = ref(null)
const skeleton = reactive({})
const gateResult = ref(null)

const armConfigs = [
  { key: 'pure', title: '纯模型组' },
  { key: 'template', title: '模板组' }
]

const pureArm = reactive(emptyArm())
const templateArm = reactive(emptyArm())

const armOpen = ref(false)
const armKey = ref('pure')
const armDirty = ref(false)
const armForm = reactive(emptyArmForm())
const armTitle = computed(() => (armKey.value === 'template' ? '模板组聚合指标' : '纯模型组聚合指标'))

const sourceVisible = ref(false)

const checkPageSize = ref(4)

const statusText = computed(() =>
  status.enabled
    ? '实验开关已开启（仍不会自动接入生产 W3 / finalCommit）'
    : '实验开关默认关闭；资格校验与骨架预览仍可用，完整对照需 enabled=true 并由外部编排 LLM'
)

const checks = computed(() => (gateResult.value && gateResult.value.checks) || [])
const visibleChecks = computed(() => checks.value.slice(0, checkPageSize.value))
const hasMoreChecks = computed(() => visibleChecks.value.length < checks.value.length)
const gateMessage = computed(() =>
  gateResult.value && gateResult.value.passed
    ? '五项全部通过，可评审是否扩大模板化范围'
    : '存在未通过项，不得接入生产 W3'
)

function emptyArm() {
  return {
    sampleCount: 0,
    firstRoundCompilePassCount: 0,
    totalInputTokens: 0,
    totalLineMultisetDistance: 0,
    lineMultisetSampleCount: 0,
    elapsedText: '',
    manualAcceptPassCount: undefined,
    manualAcceptSampleCount: undefined
  }
}

function emptyArmForm() {
  return {
    sampleCount: '0',
    firstRoundCompilePassCount: '0',
    totalInputTokens: '0',
    totalLineMultisetDistance: '0',
    lineMultisetSampleCount: '0',
    elapsedText: '',
    manualAcceptPassCount: '',
    manualAcceptSampleCount: ''
  }
}

/** 实验开关状态；silent 为真时保留当前结果区内容（下拉刷新 / 弹层关闭后刷新） */
function loadStatus(silent = false) {
  if (!silent) {
    loading.value = true
  }
  getTemplateCodegenExperimentStatus().then(res => {
    Object.assign(status, res.data || {})
  }).catch(() => {}).finally(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** JSON 入参解析 */
function parseJsonField(text, label) {
  if (!text || !text.trim()) {
    return null
  }
  try {
    return JSON.parse(text)
  } catch (e) {
    showToast(label + ' 不是合法 JSON')
    throw e
  }
}

/** 耗时样本解析 */
function parseElapsed(text) {
  if (!text || !String(text).trim()) {
    return []
  }
  return String(text)
    .split(/[\s,;]+/)
    .map(x => x.trim())
    .filter(Boolean)
    .map(x => Number(x))
    .filter(n => !Number.isNaN(n))
}

/** 聚合指标组装 */
function toArmPayload(arm) {
  return {
    sampleCount: arm.sampleCount,
    firstRoundCompilePassCount: arm.firstRoundCompilePassCount,
    totalInputTokens: arm.totalInputTokens,
    totalLineMultisetDistance: arm.totalLineMultisetDistance,
    lineMultisetSampleCount: arm.lineMultisetSampleCount,
    elapsedMsSamples: parseElapsed(arm.elapsedText),
    manualAcceptPassCount: arm.manualAcceptPassCount,
    manualAcceptSampleCount: arm.manualAcceptSampleCount
  }
}

/** 校验资格 */
function checkEligibility() {
  busy.value = true
  try {
    const mappingJson = parseJsonField(mappingText.value, 'mappingJson')
    if (!mappingJson) {
      showToast('请填写 mappingJson')
      busy.value = false
      return
    }
    const overlay = parseJsonField(overlayText.value, 'overlay')
    checkTemplateCodegenEligibility({ mappingJson, overlay }).then(res => {
      eligibility.value = res.data
    }).catch(() => {}).finally(() => {
      busy.value = false
    })
  } catch (e) {
    busy.value = false
  }
}

/** 生成骨架 */
function previewSkeleton() {
  busy.value = true
  try {
    const mappingJson = parseJsonField(mappingText.value, 'mappingJson')
    if (!mappingJson) {
      showToast('请填写 mappingJson')
      busy.value = false
      return
    }
    const overlay = parseJsonField(overlayText.value, 'overlay')
    previewTemplateCodegenSkeleton({ mappingJson, overlay }).then(res => {
      Object.assign(skeleton, res.data || {})
      showSuccessToast('骨架已生成（未调用 LLM，未提交）')
    }).catch(() => {}).finally(() => {
      busy.value = false
    })
  } catch (e) {
    busy.value = false
  }
}

/** 评估门禁 */
function evaluateGate() {
  busy.value = true
  checkPageSize.value = 4
  evaluateTemplateCodegenGate({
    pure: toArmPayload(pureArm),
    template: toArmPayload(templateArm)
  }).then(res => {
    gateResult.value = res.data
  }).catch(() => {}).finally(() => {
    busy.value = false
  })
}

/** 聚合指标展示行 */
function armRows(key) {
  const arm = key === 'template' ? templateArm : pureArm
  const rows = [
    { label: '样本数', value: formatValue(arm.sampleCount) },
    { label: '首轮编译通过数', value: formatValue(arm.firstRoundCompilePassCount) },
    { label: '输入Token合计', value: formatValue(arm.totalInputTokens) },
    { label: '行距离合计', value: formatValue(arm.totalLineMultisetDistance) },
    { label: '行距离样本数', value: formatValue(arm.lineMultisetSampleCount) },
    { label: '耗时样本ms', value: arm.elapsedText ? arm.elapsedText : '-' }
  ]
  if (key === 'template') {
    rows.push({ label: '人工验收通过数', value: formatValue(arm.manualAcceptPassCount) })
    rows.push({ label: '人工验收样本数', value: formatValue(arm.manualAcceptSampleCount) })
  }
  return rows
}

function formatValue(value) {
  return value === undefined || value === null || value === '' ? '-' : value
}

/** 打开聚合指标编辑 */
function openArmEditor(key) {
  armKey.value = key
  const arm = key === 'template' ? templateArm : pureArm
  armForm.sampleCount = String(arm.sampleCount)
  armForm.firstRoundCompilePassCount = String(arm.firstRoundCompilePassCount)
  armForm.totalInputTokens = String(arm.totalInputTokens)
  armForm.totalLineMultisetDistance = String(arm.totalLineMultisetDistance)
  armForm.lineMultisetSampleCount = String(arm.lineMultisetSampleCount)
  armForm.elapsedText = arm.elapsedText || ''
  armForm.manualAcceptPassCount = arm.manualAcceptPassCount == null ? '' : String(arm.manualAcceptPassCount)
  armForm.manualAcceptSampleCount = arm.manualAcceptSampleCount == null ? '' : String(arm.manualAcceptSampleCount)
  armOpen.value = true
}

/** 保存聚合指标 */
function confirmArm() {
  const arm = armKey.value === 'template' ? templateArm : pureArm
  arm.sampleCount = toNumber(armForm.sampleCount)
  arm.firstRoundCompilePassCount = toNumber(armForm.firstRoundCompilePassCount)
  arm.totalInputTokens = toNumber(armForm.totalInputTokens)
  arm.totalLineMultisetDistance = toNumber(armForm.totalLineMultisetDistance)
  arm.lineMultisetSampleCount = toNumber(armForm.lineMultisetSampleCount)
  arm.elapsedText = armForm.elapsedText
  if (armKey.value === 'template') {
    arm.manualAcceptPassCount = toNullableNumber(armForm.manualAcceptPassCount)
    arm.manualAcceptSampleCount = toNullableNumber(armForm.manualAcceptSampleCount)
  }
  armDirty.value = true
  armOpen.value = false
  showSuccessToast('聚合指标已更新')
}

function toNumber(text) {
  const num = Number(text)
  return Number.isNaN(num) ? 0 : num
}

function toNullableNumber(text) {
  if (text === '' || text === null || text === undefined) {
    return undefined
  }
  const num = Number(text)
  return Number.isNaN(num) ? undefined : num
}

/** 弹层关闭后按最新指标刷新门禁结论 */
function onArmClosed() {
  if (armDirty.value) {
    armDirty.value = false
    if (gateResult.value) {
      evaluateGate()
    }
  }
}

/** 源码弹层关闭后刷新实验状态 */
function onSourceClosed() {
  loadStatus(true)
}

function loadMoreChecks() {
  checkPageSize.value += 4
}

function onRefresh() {
  refreshing.value = true
  loadStatus(true)
}

/** 手势下拉关闭：拖动距离记录 */
const dragTarget = ref('')
const dragOffset = ref(0)
const dragStartY = ref(0)

function popupStyle(target, height) {
  const style = { height }
  if (dragTarget.value === target && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event, target) {
  dragStartY.value = event.touches[0].clientY
  dragTarget.value = target
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragTarget.value) return
  const delta = event.touches[0].clientY - dragStartY.value
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (dragOffset.value > 80) {
    if (dragTarget.value === 'arm') {
      armOpen.value = false
    } else if (dragTarget.value === 'source') {
      sourceVisible.value = false
    }
  }
  dragTarget.value = ''
  dragOffset.value = 0
}

onMounted(() => {
  loadStatus()
})
</script>

<style lang="scss" scoped>
.template-codegen-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.status-card {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 16px;
  font-size: 13px;
  line-height: 1.6;

  &.is-on {
    background: #ECFDF5;
    color: #047857;
  }

  &.is-off {
    background: #FFF7ED;
    color: #B45309;
  }

  .status-icon {
    flex-shrink: 0;
    margin-top: 2px;
  }

  .status-text {
    flex: 1;
    min-width: 0;
    word-break: break-all;
  }
}

.hint-card {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-top: 10px;
  padding: 10px 14px;
  border-radius: 16px;
  background: #EFF6FF;
  color: #1D4ED8;
  font-size: 12px;
  line-height: 1.6;

  .hint-icon {
    flex-shrink: 0;
    margin-top: 2px;
  }

  .hint-text {
    flex: 1;
    min-width: 0;
    word-break: break-all;
  }
}

.page-tabs {
  margin-top: 10px;
  border-radius: 16px;
  overflow: hidden;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.panel-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-height: 24px;

    .card-title {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .card-action {
      flex-shrink: 0;
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding-left: 8px;
      color: #3B82F6;
      font-size: 13px;
      font-weight: 600;
    }

    .card-count {
      flex-shrink: 0;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .field-block {
    margin-top: 10px;

    .field-label {
      font-size: 13px;
      font-weight: 600;
      color: #334155;
      margin-bottom: 6px;
      word-break: break-all;
    }

    .json-field {
      padding: 8px 10px;
      background: #F8FAFC;
      border-radius: 10px;

      :deep(.van-field__control) {
        font-size: 12px;
        line-height: 1.6;
        color: #0F172A;
      }
    }
  }

  .card-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 14px;

    .action-btn {
      flex: 1;
      min-height: 44px;
      font-size: 14px;
    }
  }

  .metric-grid {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;

    .metric-item {
      flex: 1 1 calc(50% - 4px);
      min-width: 0;
      padding: 8px 10px;
      border-radius: 10px;
      background: #F8FAFC;

      .metric-label {
        display: block;
        font-size: 12px;
        color: #94A3B8;
      }

      .metric-value {
        display: block;
        margin-top: 2px;
        font-size: 15px;
        font-weight: 700;
        color: #0F172A;
        word-break: break-all;
      }
    }
  }

  .code-card {
    max-height: 240px;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    margin-top: 10px;
    padding: 10px 12px;
    border-radius: 10px;
    background: #0F172A;
  }

  .code-text {
    margin: 0;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    line-height: 1.6;
    color: #E2E8F0;
    white-space: pre-wrap;
    word-break: break-all;
  }

  .gate-summary {
    margin-top: 10px;
    padding: 10px 12px;
    border-radius: 10px;
    font-size: 13px;
    line-height: 1.6;

    &.is-on {
      background: #ECFDF5;
      color: #047857;
    }

    &.is-off {
      background: #FEF2F2;
      color: #B91C1C;
    }
  }

  .check-card {
    margin-top: 10px;
    padding: 10px 12px;
    border-radius: 12px;
    background: #F8FAFC;

    .check-head {
      display: flex;
      align-items: flex-start;
      gap: 8px;

      .check-name {
        flex: 1;
        min-width: 0;
        font-size: 14px;
        font-weight: 700;
        color: #0F172A;
        line-height: 1.5;
        word-break: break-all;
      }
    }
  }
}

.detail-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
  line-height: 18px;

  .detail-label {
    flex-shrink: 0;
    width: 88px;
    color: #94A3B8;
  }

  .detail-value {
    flex: 1;
    min-width: 0;
    color: #475569;
    word-break: break-all;

    &.is-danger {
      color: #EF4444;
    }
  }
}

.gate-btn {
  min-height: 44px;
  font-size: 15px;
}

.load-more {
  text-align: center;
  min-height: 44px;
  line-height: 44px;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 弹层 */
.panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  .panel-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  :deep(.van-field__label) {
    width: 104px;
    font-size: 13px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  .source-text {
    margin: 0 16px;
    padding: 12px;
    border-radius: 10px;
    background: #0F172A;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    line-height: 1.6;
    color: #E2E8F0;
    white-space: pre-wrap;
    word-break: break-all;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}
</style>
