<template>
  <div class="visitor-config-page">
    <mobile-page-header title="门户基础配置" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="page-body">
      <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>

      <van-empty v-else-if="loadFailed" description="配置读取失败，下拉刷新重试" />

      <template v-else>
        <!-- 基础配置 -->
        <div class="section-card">
          <div class="section-title">基础配置</div>
          <van-cell-group :border="false">
            <van-field v-model="baseForm.siteName" label="网站名称" placeholder="游客端导航栏展示的站点名称"
              maxlength="50" show-word-limit clearable class="field-block" />
            <van-field label="站点 Logo" class="field-block">
              <template #input>
                <div class="logo-input">
                  <van-uploader v-model="logoFiles" :after-read="handleLogoRead" :before-read="beforeLogoRead"
                    :max-count="1" :preview-image="false" :preview-full-image="false" :disabled="logoUploading"
                    accept="image/png,image/jpeg,image/gif">
                    <div class="logo-slot">
                      <img v-if="baseForm.logo" :src="baseForm.logo" class="logo-preview" alt="站点 Logo" />
                      <div v-else class="logo-placeholder">
                        <van-icon name="plus" size="16" />
                        <span>上传 Logo</span>
                      </div>
                    </div>
                  </van-uploader>
                  <span v-if="baseForm.logo" class="logo-remove" @click="removeLogo">移除</span>
                </div>
              </template>
            </van-field>
            <div class="field-tip">建议尺寸不超过 200x60，PNG/JPG/GIF 且小于 2MB；上传后点击「保存」游客端顶部导航即时生效</div>
            <van-field v-model="baseForm.bannerTitle" label="Banner 标题" placeholder="游客端首页大图主标题"
              maxlength="50" show-word-limit clearable class="field-block" />
            <van-field v-model="baseForm.bannerSubtitle" label="Banner 副标题" placeholder="游客端首页大图副标题"
              maxlength="100" show-word-limit clearable class="field-block" />
          </van-cell-group>
        </div>

        <!-- 模板配置 -->
        <div class="section-card">
          <div class="section-title">模板配置</div>
          <van-cell-group :border="false">
            <van-cell title="模板选择" :value="currentTemplate.label" is-link @click="openTemplatePicker" />
          </van-cell-group>
          <div class="field-tip">当前模板编号：{{ currentTemplate.pageId }}</div>
          <div class="field-tip">头部、底部、首页模板电脑端与手机端各一套；选择后打开工作台编辑并发布，发布后游客端生效。</div>
          <div class="section-actions">
            <van-button round block type="primary" icon="edit" @click="openTemplateEditor">
              打开工作台编辑
            </van-button>
          </div>
          <div class="section-actions publish-actions">
            <van-button round block plain icon="eye-o" @click="openPreview">预览当前模板</van-button>
            <van-button round block type="primary" plain icon="upgrade" :loading="publishTerminal === 'pc'"
              :disabled="contentPublishing || (!!publishTerminal && publishTerminal !== 'pc')" @click="handleOneClickPublish('pc')">
              一键发布电脑端
            </van-button>
            <van-button round block type="primary" plain icon="upgrade" :loading="publishTerminal === 'mobile'"
              :disabled="contentPublishing || (!!publishTerminal && publishTerminal !== 'mobile')" @click="handleOneClickPublish('mobile')">
              一键发布手机端
            </van-button>
            <van-button round block type="primary" plain icon="upgrade" :loading="contentPublishing"
              :disabled="!!publishTerminal" @click="handlePublishContentModule">
              一键发布内容管理模块
            </van-button>
            <van-button round block plain icon="eye-o" @click="handlePreviewPortal">预览</van-button>
          </div>
          <div class="field-tip">
            一键发布将依次编译发布该端的「头部、底部、首页」三个模板（读取工作台已保存的最新源码，每页约 10-30 秒），无需进入对应的工作台逐页发布。
          </div>
        </div>

        <div class="tip-card">
          以上配置供游客端门户使用（当前生效于「门户网站首页」），配置值保存在系统参数中；保存后刷新游客端页面即可看到效果。
        </div>
      </template>
    </van-pull-refresh>

    <!-- 底部保存操作条 -->
    <div class="bottom-bar">
      <van-button round block plain @click="handleReload">重新加载</van-button>
      <van-button round block type="primary" :loading="saving" :disabled="loadFailed" @click="handleSaveBase">
        保存
      </van-button>
    </div>

    <!-- 模板选择 -->
    <van-popup v-model:show="templatePickerVisible" position="bottom" round :style="popupStyle('62%')"
      @closed="handleTemplatePickerClosed">
      <div class="picker-panel">
        <div class="panel-header" @touchstart.passive="onDragStart" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择模板</h3>
          <span class="panel-action" @click="templatePickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-picker :columns="templateColumns" :model-value="pickerValue" :show-toolbar="false"
            @change="onTemplatePickerChange" />
        </div>

        <div class="panel-footer">
          <van-button round block plain @click="templatePickerVisible = false">取消</van-button>
          <van-button round block type="primary" @click="confirmTemplatePicker">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 模板效果预览：底部全屏弹层，内嵌真实渲染的已发布模板 -->
    <van-popup v-model:show="previewVisible" position="bottom" round :style="popupStyle('92%')">
      <div class="picker-panel preview-panel" :class="{ 'is-pc': currentTemplate.end === 'pc' }">
        <div class="panel-header">
          <h3 class="panel-title">{{ currentTemplate.label }}预览</h3>
          <span class="panel-action" @click="previewVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="preview-canvas">
            <DynamicRenderer v-if="previewVisible" :path="currentTemplate.previewPath" />
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block type="primary" @click="previewVisible = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 发布中全屏遮罩 -->
    <van-overlay :show="!!publishTerminal || contentPublishing" :z-index="3000">
      <div class="publish-mask">
        <van-loading size="24px" color="#fff" vertical>{{ publishText }}</van-loading>
      </div>
    </van-overlay>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { getConfigKey, updateConfigByKey } from '@/api/system/config'
import { getPageSource, getNextVersion, publishPageVersion } from '@/api/lowCode/dynamicPage'
import { buildDynamicPageRoutePath } from '@/utils/dynamicPageRoute'
import { publishContentModule } from '@/utils/contentModulePublisher'
import { getAppPath } from '@/utils/huidiandian'
import request from '@/utils/request'
import DynamicRenderer from '@/components/lowCode/DynamicRenderer'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

// 游客端头部/底部/首页模板 page_source id（与电脑端页面保持一致）
const HEADER_PAGE_ID = '178877203194845124'
const FOOTER_PAGE_ID = '178877203196458178'
const HOME_PAGE_ID = '355639936298258443'

// 游客端手机端头部/底部/首页模板 page_source id
const MOBILE_HEADER_PAGE_ID = '178909288664099779'
const MOBILE_FOOTER_PAGE_ID = '178909288688639323'
const MOBILE_HOME_PAGE_ID = '178909288709223288'

// 模板选择器数据：区域 × 展示端 对应上方 6 个模板 page_source id
const templateColumns = [
  {
    values: [
      { text: '头部', value: 'header' },
      { text: '底部', value: 'footer' },
      { text: '首页', value: 'home' }
    ]
  },
  {
    values: [
      { text: '电脑端', value: 'pc' },
      { text: '手机端', value: 'mobile' }
    ]
  }
]

const TEMPLATE_LIST = [
  { region: 'header', end: 'pc', label: '电脑端头部模板', pageId: HEADER_PAGE_ID, previewPath: '/dynamic/343400000000000001/visitor_header_v01' },
  { region: 'header', end: 'mobile', label: '手机端头部模板', pageId: MOBILE_HEADER_PAGE_ID, previewPath: '/mobile/dynamic/343400000000000001/visitor_header_m01' },
  { region: 'footer', end: 'pc', label: '电脑端底部模板', pageId: FOOTER_PAGE_ID, previewPath: '/dynamic/343400000000000001/visitor_footer_v01' },
  { region: 'footer', end: 'mobile', label: '手机端底部模板', pageId: MOBILE_FOOTER_PAGE_ID, previewPath: '/mobile/dynamic/343400000000000001/visitor_footer_m01' },
  { region: 'home', end: 'pc', label: '电脑端首页模板', pageId: HOME_PAGE_ID, previewPath: '/dynamic/343400000000000001/visitor_home_v01' },
  { region: 'home', end: 'mobile', label: '手机端首页模板', pageId: MOBILE_HOME_PAGE_ID, previewPath: '/mobile/dynamic/343400000000000001/visitor_home_m01' }
]

const loading = ref(true)
const refreshing = ref(false)
const loadFailed = ref(false)
const saving = ref(false)
const currentTemplate = ref(TEMPLATE_LIST[0])
// 模板效果预览弹层
const previewVisible = ref(false)
// 一键发布中的终端（''=空闲，pc/mobile=发布中）
const publishTerminal = ref('')
const publishText = ref('')
// 内容管理模块发布中
const contentPublishing = ref(false)

// 基础配置表单（键名与 sys_config.config_key 对应）
const baseForm = ref({
  siteName: '',
  logo: '',
  bannerTitle: '',
  bannerSubtitle: ''
})
const CONFIG_KEY_MAP = [
  { key: 'sys.visitor.siteName', field: 'siteName' },
  { key: 'sys.visitor.logo', field: 'logo' },
  { key: 'sys.visitor.bannerTitle', field: 'bannerTitle' },
  { key: 'sys.visitor.bannerSubtitle', field: 'bannerSubtitle' }
]

// ===== 站点 Logo 上传（平台文件库 /system/file/upload，返回 fileName 为 /profile/... 相对路径） =====
const logoFiles = ref([])
const logoUploading = ref(false)

// 上传前校验：仅图片且不超过 2MB
function beforeLogoRead(file) {
  const target = Array.isArray(file) ? file[0] : file
  if (!target) return false
  if (!['image/png', 'image/jpeg', 'image/gif'].includes(target.type)) {
    showToast('只能上传 PNG/JPG/GIF 图片')
    return false
  }
  if (target.size / 1024 / 1024 > 2) {
    showToast('图片大小不能超过 2MB')
    return false
  }
  return true
}

// 上传成功：取 fileName 存入表单（旧值兼容完整 URL，img 直接展示）
function handleLogoRead(item) {
  const target = Array.isArray(item) ? item[0] : item
  if (!target || !target.file) return
  const formData = new FormData()
  formData.append('file', target.file)
  logoUploading.value = true
  request({
    url: '/system/file/upload',
    method: 'post',
    data: formData
  }).then(res => {
    const fileName = (res && res.data && res.data.fileName) || ''
    if (fileName) {
      baseForm.value.logo = fileName
      showSuccessToast('Logo 上传成功，点击「保存」后游客端生效')
    } else {
      showToast((res && res.msg) || 'Logo 上传失败')
    }
  }).catch(() => {
    showToast('Logo 上传失败，请重试')
  }).finally(() => {
    logoUploading.value = false
    logoFiles.value = []
  })
}

function removeLogo() {
  baseForm.value.logo = ''
}

// 加载基础配置（configKey 接口返回 msg 字段为配置值）
function loadBaseConfig(silent = false) {
  if (!silent) {
    loading.value = true
  }
  return Promise.all(CONFIG_KEY_MAP.map(item => getConfigKey(item.key)))
    .then(responses => {
      responses.forEach((res, index) => {
        const field = CONFIG_KEY_MAP[index].field
        baseForm.value[field] = (res && res.msg) ? res.msg : ''
      })
      loadFailed.value = false
    })
    .catch(() => {
      loadFailed.value = true
      showToast('配置加载失败')
    })
    .finally(() => {
      loading.value = false
      refreshing.value = false
    })
}

function onRefresh() {
  refreshing.value = true
  loadBaseConfig(true)
}

function handleReload() {
  loadBaseConfig().then(() => {
    if (!loadFailed.value) {
      showToast('已重新加载')
    }
  })
}

// 保存基础配置（逐个按键更新，与电脑端一致）
function handleSaveBase() {
  saving.value = true
  const tasks = CONFIG_KEY_MAP.map(item => {
    const value = (baseForm.value[item.field] || '').trim()
    return updateConfigByKey({ configKey: item.key, configValue: value }).then(() => value)
  })
  Promise.all(tasks)
    .then(() => {
      showSuccessToast('保存成功，刷新游客端页面即可生效')
      loadBaseConfig(true)
    })
    .catch(() => {
      showToast('保存失败，请检查系统参数编辑权限')
    })
    .finally(() => {
      saving.value = false
    })
}

// ===== 模板选择弹层 =====
const templatePickerVisible = ref(false)
const pickerValue = ref([currentTemplate.value.region, currentTemplate.value.end])

function openTemplatePicker() {
  pickerValue.value = [currentTemplate.value.region, currentTemplate.value.end]
  templatePickerVisible.value = true
}

function onTemplatePickerChange({ selectedValues }) {
  pickerValue.value = selectedValues
}

function confirmTemplatePicker() {
  const [region, end] = pickerValue.value
  const matched = TEMPLATE_LIST.find(item => item.region === region && item.end === end)
  if (matched) {
    currentTemplate.value = matched
    showSuccessToast('已选择' + matched.label)
  }
  templatePickerVisible.value = false
}

/** 关闭后刷新背后数据并回显当前模板 */
function handleTemplatePickerClosed() {
  pickerValue.value = [currentTemplate.value.region, currentTemplate.value.end]
  loadBaseConfig(true)
}

// 打开模板设计工作台（新标签页，独立编辑与发布）
function openTemplateEditor() {
  const opened = window.open(getAppPath(`/ai/write/${currentTemplate.value.pageId}`), '_blank')
  if (!opened) {
    showToast('请在浏览器设置中允许弹出窗口后重试')
  }
}

// 打开当前模板的效果预览（底部全屏弹层，内嵌真实渲染的已发布模板）
function openPreview() {
  previewVisible.value = true
}

// 发布单个模板：读取页面元数据 → 取下一正式版本号 → 编译发布
// （与电脑端「一键发布」、工作台「正式编译发布」同一链路）
async function publishSingleTemplate(tpl) {
  const page = ((await getPageSource(tpl.pageId, true)) || {}).data
  if (!page || !page.pageCode) {
    throw new Error(`未找到模板「${tpl.label}」的页面信息（id: ${tpl.pageId}）`)
  }
  const versionRes = await getNextVersion({
    pageCode: page.pageCode,
    terminalType: page.terminalType,
    modelId: page.modelId
  })
  await publishPageVersion({
    pageCode: page.pageCode,
    versionNum: versionRes.data,
    modelId: page.modelId,
    routePath: buildDynamicPageRoutePath(page),
    pageCategory: page.pageCategory,
    terminalType: page.terminalType
  })
}

// 一键发布：按端依次发布「头部 → 底部 → 首页」，无需进入工作台逐页操作
async function handleOneClickPublish(end) {
  if (publishTerminal.value) return
  const templates = TEMPLATE_LIST.filter(item => item.end === end)
  const endLabel = end === 'pc' ? '电脑端' : '手机端'
  publishTerminal.value = end
  publishText.value = `正在发布${endLabel}模板（1/${templates.length}）：${templates[0].label}，每页约 10-30 秒...`
  let currentLabel = ''
  try {
    for (let i = 0; i < templates.length; i++) {
      currentLabel = templates[i].label
      publishText.value = `正在发布${endLabel}模板（${i + 1}/${templates.length}）：${currentLabel}，每页约 10-30 秒...`
      await publishSingleTemplate(templates[i])
    }
    showSuccessToast(`${endLabel}模板（头部/底部/首页）已全部发布成功`)
  } catch (e) {
    // 具体错误原因由 request 拦截器统一弹出，这里补充中断进度上下文
    showToast(`${endLabel}模板「${currentLabel}」发布失败，后续模板未发布`)
  } finally {
    publishTerminal.value = ''
    publishText.value = ''
  }
}

// 一键发布内容管理模块：生成并编译发布内容发布模块的管理端/游客端电脑端与手机端页面
async function handlePublishContentModule() {
  if (contentPublishing.value || publishTerminal.value) return
  try {
    await showConfirmDialog({
      title: '一键发布内容管理模块',
      message: '将生成并编译发布当前应用的「内容发布」模块页面（电脑端/手机端的管理端与游客端，共 8 页），是否继续？'
    })
  } catch (e) {
    return
  }
  contentPublishing.value = true
  publishText.value = '正在生成内容发布模块页面...'
  let currentLabel = ''
  try {
    await publishContentModule((index, total, label) => {
      currentLabel = label
      publishText.value = `正在编译发布（${index + 1}/${total}）：${label}，每页约 10-30 秒...`
    })
    showSuccessToast('内容发布模块页面已全部生成并发布成功')
  } catch (e) {
    const reason = e?.message ? `：${e.message}` : ''
    showToast(`内容发布模块发布失败${currentLabel ? `（${currentLabel}）` : ''}，后续页面未发布${reason}`)
  } finally {
    contentPublishing.value = false
    publishText.value = ''
  }
}

// 预览当前应用门户端首页（新窗口打开）
function handlePreviewPortal() {
  window.open(getAppPath('/portal'), '_blank')
}

// ===== 手势下拉关闭弹层 =====
const dragging = ref(false)
const dragOffset = ref(0)
const DRAG_CLOSE_DISTANCE = 80
let dragStartY = 0

/** 弹层样式：拖动时跟随手指下移 */
function popupStyle(height) {
  const style = { height }
  if (dragging.value && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event) {
  dragStartY = event.touches[0].clientY
  dragging.value = true
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragging.value) return
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (!dragging.value) return
  const closedByDrag = dragOffset.value > DRAG_CLOSE_DISTANCE
  dragging.value = false
  dragOffset.value = 0
  if (closedByDrag) {
    templatePickerVisible.value = false
  }
}

onMounted(() => {
  loadBaseConfig()
})
</script>

<style lang="scss" scoped>
.visitor-config-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
  padding-bottom: 84px;
  min-height: 70vh;
}

.list-loading {
  display: flex;
  justify-content: center;
  padding: 40px 0;
}

.section-card {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  margin-bottom: 12px;
}

.section-title {
  padding: 14px 16px 0;
  font-size: 15px;
  font-weight: 700;
  color: #0F172A;
}

.field-block {
  :deep(.van-field__label) {
    width: 96px;
    color: #0F172A;
    font-size: 14px;
  }
}

.field-tip {
  padding: 4px 16px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
  word-break: break-all;
}

.logo-input {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  min-width: 0;

  :deep(.van-uploader__input-wrapper) {
    display: block;
  }
}

.logo-slot {
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  min-width: 120px;
  min-height: 44px;
  padding: 0 10px;
  border: 1px dashed #CBD5E1;
  border-radius: 8px;
  background: #F8FAFC;
}

.logo-preview {
  display: block;
  height: 36px;
  width: auto;
  max-width: 100%;
  object-fit: contain;
}

.logo-placeholder {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #94A3B8;
  font-size: 13px;
  white-space: nowrap;
}

.logo-remove {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0 4px;
  flex-shrink: 0;
  color: #EF4444;
  font-size: 13px;
}

.section-actions {
  padding: 0 16px 16px;
}

.tip-card {
  background: #EFF6FF;
  border-radius: 16px;
  padding: 12px 14px;
  font-size: 12px;
  line-height: 1.7;
  color: #475569;
}

.bottom-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: calc(70px + env(safe-area-inset-bottom));
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  background: #fff;
  border-top: 1px solid #F1F5F9;

  > * {
    flex: 1;
    min-width: 0;
  }
}

.picker-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #fff;

  .panel-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    min-height: 52px;
    padding: 0 16px;

    .panel-title {
      flex: 1;
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #0F172A;
    }

    .panel-action {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 44px;
      min-height: 44px;
      color: #94A3B8;
    }
  }

  .panel-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
  }

  .panel-footer {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-shrink: 0;
    padding: 10px 16px;
    background: #fff;
    border-top: 1px solid #F1F5F9;

    > * {
      flex: 1;
      min-width: 0;
    }
  }
}
/* 一键发布：预览与发布按钮纵向排列 */
.publish-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

/* 模板效果预览：复用 picker-panel 的弹层结构，仅补充画布样式 */
.preview-panel {
  .panel-body {
    /* 电脑端模板在窄屏下以横向滚动画布承载；transform 使 fixed 后代以此为包含块（同电脑版预览做法） */
    overflow: auto;
    transform: translateZ(0);
    background: #eef2f7;
  }

  .preview-canvas {
    min-height: 100%;
  }

  &.is-pc .preview-canvas {
    min-width: 1024px;
  }
}

/* 发布中遮罩 */
.publish-mask {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 0 24px;
  text-align: center;
}
</style>
