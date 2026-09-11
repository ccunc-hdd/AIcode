<template>
  <div class="app-container">
    <el-tabs v-model="activeTab">
      <!-- 页签1：基础配置 -->
      <el-tab-pane label="基础配置" name="base">
        <div class="pane-body">
          <el-form :model="baseForm" label-width="120px" class="base-form">
            <el-form-item label="网站名称">
              <el-input v-model="baseForm.siteName" placeholder="游客端导航栏展示的站点名称" maxlength="50" show-word-limit
                clearable />
            </el-form-item>
            <el-form-item label="站点 Logo">
              <div class="logo-uploader">
                <el-upload :action="uploadAction" :headers="uploadHeaders" :show-file-list="false"
                  :before-upload="beforeLogoUpload" :on-success="handleLogoSuccess" :on-error="handleLogoError"
                  accept="image/png,image/jpeg,image/gif">
                  <img v-if="baseForm.logo" :src="baseForm.logo" class="logo-preview" alt="站点 Logo" />
                  <div v-else class="logo-placeholder">
                    <el-icon><Plus /></el-icon>
                    <span>上传 Logo</span>
                  </div>
                </el-upload>
                <el-button v-if="baseForm.logo" link type="danger" class="logo-remove" @click="baseForm.logo = ''">移除</el-button>
              </div>
              <div class="cfg-tip">建议尺寸不超过 200x60，PNG/JPG/GIF 且小于 2MB；上传后点击「保存配置」游客端顶部导航即时生效</div>
            </el-form-item>
            <el-form-item label="Banner 标题">
              <el-input v-model="baseForm.bannerTitle" placeholder="游客端首页大图主标题" maxlength="50" show-word-limit
                clearable />
            </el-form-item>
            <el-form-item label="Banner 副标题">
              <el-input v-model="baseForm.bannerSubtitle" placeholder="游客端首页大图副标题" maxlength="100" show-word-limit
                clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="handleSaveBase">保存配置</el-button>
              <el-button @click="loadBaseConfig">重新加载</el-button>
            </el-form-item>
          </el-form>
          <el-alert type="info" :closable="false" show-icon class="cfg-alert"
            title="以上配置供游客端门户使用（当前生效于「门户网站首页」），配置值保存在系统参数中；保存后刷新游客端页面即可看到效果。" />
        </div>
      </el-tab-pane>

      <!-- 页签2：头部区域配置（电脑端） -->
      <el-tab-pane label="头部区域配置" name="header" lazy>
        <div class="pane-body">
          <div class="pane-toolbar">
            <el-alert type="info" :closable="false" show-icon class="cfg-alert">
              <template #title>
                下方为「游客端头部模板」已发布版本的真实效果预览，游客端首页与后续游客端页面共用此头部；如需修改，请点击右侧按钮打开工作台编辑后重新发布。
              </template>
            </el-alert>
            <el-button type="primary" icon="EditPen" @click="openEditor(HEADER_PAGE_ID)">打开工作台编辑</el-button>
          </div>
          <div class="tpl-preview-wrap">
            <DynamicRenderer :path="HEADER_PREVIEW_PATH" />
          </div>
        </div>
      </el-tab-pane>

      <!-- 页签3：手机端头部配置 -->
      <el-tab-pane label="手机端头部配置" name="mheader" lazy>
        <div class="pane-body">
          <div class="pane-toolbar">
            <el-alert type="info" :closable="false" show-icon class="cfg-alert">
              <template #title>
                下方为「游客端手机端头部模板」已发布版本的真实效果预览（手机视口），手机端访问门户时展示此头部；如需修改，请点击右侧按钮打开工作台编辑后重新发布。
              </template>
            </el-alert>
            <el-button type="primary" icon="EditPen" @click="openEditor(MOBILE_HEADER_PAGE_ID)">打开工作台编辑</el-button>
          </div>
          <div class="tpl-preview-wrap mobile-preview-wrap">
            <div class="mobile-frame">
              <DynamicRenderer :path="MOBILE_HEADER_PREVIEW_PATH" />
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 页签4：底部区域配置（电脑端） -->
      <el-tab-pane label="底部区域配置" name="footer">
        <div class="pane-body">
          <div class="pane-toolbar">
            <el-alert type="info" :closable="false" show-icon class="cfg-alert">
              <template #title>
                下方为「游客端底部模板」已发布版本的真实效果预览；如需调整，请点击右侧按钮打开工作台编辑后重新发布。
              </template>
            </el-alert>
            <el-button type="primary" icon="EditPen" @click="openEditor(FOOTER_PAGE_ID)">打开工作台编辑</el-button>
          </div>
          <div class="tpl-preview-wrap">
            <DynamicRenderer :path="FOOTER_PREVIEW_PATH" />
          </div>
        </div>
      </el-tab-pane>

      <!-- 页签5：手机端底部配置 -->
      <el-tab-pane label="手机端底部配置" name="mfooter" lazy>
        <div class="pane-body">
          <div class="pane-toolbar">
            <el-alert type="info" :closable="false" show-icon class="cfg-alert">
              <template #title>
                下方为「游客端手机端底部模板」已发布版本的真实效果预览（手机视口），手机端访问门户时展示此底部；如需调整，请点击右侧按钮打开工作台编辑后重新发布。
              </template>
            </el-alert>
            <el-button type="primary" icon="EditPen" @click="openEditor(MOBILE_FOOTER_PAGE_ID)">打开工作台编辑</el-button>
          </div>
          <div class="tpl-preview-wrap mobile-preview-wrap">
            <div class="mobile-frame">
              <DynamicRenderer :path="MOBILE_FOOTER_PREVIEW_PATH" />
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 页签6：首页配置（电脑端） -->
      <el-tab-pane label="首页配置" name="home" lazy>
        <div class="pane-body">
          <div class="pane-toolbar">
            <el-alert type="info" :closable="false" show-icon class="cfg-alert">
              <template #title>
                下方为「游客端首页模板」已发布版本的真实效果预览，游客端访问门户首页时展示此模板（栏目数据取自「内容发布」审核通过内容）；如需调整，请点击右侧按钮打开工作台编辑后重新发布。
              </template>
            </el-alert>
            <el-button type="primary" icon="EditPen" @click="openEditor(HOME_PAGE_ID)">打开工作台编辑</el-button>
          </div>
          <div class="tpl-preview-wrap">
            <DynamicRenderer :path="HOME_PREVIEW_PATH" />
          </div>
        </div>
      </el-tab-pane>

      <!-- 页签7：手机端首页配置 -->
      <el-tab-pane label="手机端首页配置" name="mhome" lazy>
        <div class="pane-body">
          <div class="pane-toolbar">
            <el-alert type="info" :closable="false" show-icon class="cfg-alert">
              <template #title>
                下方为「游客端手机端首页模板」已发布版本的真实效果预览（手机视口），手机端访问门户首页时展示此模板（栏目数据取自「内容发布」审核通过内容）；如需调整，请点击右侧按钮打开工作台编辑后重新发布。
              </template>
            </el-alert>
            <el-button type="primary" icon="EditPen" @click="openEditor(MOBILE_HOME_PAGE_ID)">打开工作台编辑</el-button>
          </div>
          <div class="tpl-preview-wrap mobile-preview-wrap">
            <div class="mobile-frame">
              <DynamicRenderer :path="MOBILE_HOME_PREVIEW_PATH" />
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getConfigKey, updateConfigByKey } from '@/api/system/config'
import { getAppPath } from '@/utils/huidiandian'
import { getToken } from '@/utils/auth'
import DynamicRenderer from '@/components/lowCode/DynamicRenderer'

// 游客端头部/底部/首页模板 page_source id（模板设计工作台路由参数）
const HEADER_PAGE_ID = '178877203194845124'
const FOOTER_PAGE_ID = '178877203196458178'
const HOME_PAGE_ID = '355639936298258443'

// 游客端手机端头部/底部/首页模板 page_source id（手机端模板与电脑端分开维护）
const MOBILE_HEADER_PAGE_ID = '178909288664099779'
const MOBILE_FOOTER_PAGE_ID = '178909288688639323'
const MOBILE_HOME_PAGE_ID = '178909288709223288'

// 模板低代码页面路由（DynamicRenderer 按 registry 实时渲染已发布产物）
const HEADER_PREVIEW_PATH = '/dynamic/343400000000000001/visitor_header_v01'
const FOOTER_PREVIEW_PATH = '/dynamic/343400000000000001/visitor_footer_v01'
const HOME_PREVIEW_PATH = '/dynamic/343400000000000001/visitor_home_v01'

// 手机端模板低代码页面路由（/mobile/dynamic/ 前缀，与手机端门户壳加载路径一致）
const MOBILE_HEADER_PREVIEW_PATH = '/mobile/dynamic/343400000000000001/visitor_header_m01'
const MOBILE_FOOTER_PREVIEW_PATH = '/mobile/dynamic/343400000000000001/visitor_footer_m01'
const MOBILE_HOME_PREVIEW_PATH = '/mobile/dynamic/343400000000000001/visitor_home_m01'

const activeTab = ref('base')
const saving = ref(false)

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

// 加载基础配置（configKey 接口返回 msg 字段为配置值）
const loadBaseConfig = () => {
  Promise.all(CONFIG_KEY_MAP.map(item => getConfigKey(item.key)))
    .then(responses => {
      responses.forEach((res, index) => {
        const field = CONFIG_KEY_MAP[index].field
        baseForm.value[field] = (res && res.msg) ? res.msg : ''
      })
    })
    .catch(() => ElMessage.error('配置加载失败'))
}

// ===== 站点 Logo 上传（平台文件库 /system/file/upload，返回 fileName 为 /profile/... 相对路径） =====
// /profile 路径：dev 由 Vite 代理到后端、生产由 nginx 静态映射，游客端头部模板 img 可直接访问
const uploadAction = import.meta.env.VITE_APP_BASE_API + '/system/file/upload'
const uploadHeaders = computed(() => {
  const h = { Authorization: 'Bearer ' + getToken() }
  const appId = sessionStorage.getItem('App-Id')
  if (appId) h['X-App-Id'] = appId
  return h
})

// 上传前校验：仅图片且不超过 2MB
const beforeLogoUpload = (file) => {
  const isImg = ['image/png', 'image/jpeg', 'image/gif'].includes(file.type)
  if (!isImg) {
    ElMessage.error('只能上传 PNG/JPG/GIF 图片')
    return false
  }
  if (file.size / 1024 / 1024 > 2) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

// 上传成功：取 fileName 存入表单（旧值兼容完整 URL，img 直接展示）
const handleLogoSuccess = (res) => {
  if (res && res.code === 200 && res.data && res.data.fileName) {
    baseForm.value.logo = res.data.fileName
    ElMessage.success('Logo 上传成功，点击「保存配置」后游客端生效')
  } else {
    ElMessage.error((res && res.msg) || 'Logo 上传失败')
  }
}

const handleLogoError = () => {
  ElMessage.error('Logo 上传失败，请重试')
}

// 保存基础配置（逐个按键更新）
const handleSaveBase = () => {
  saving.value = true
  const tasks = CONFIG_KEY_MAP.map(item => {
    const value = (baseForm.value[item.field] || '').trim()
    return updateConfigByKey({ configKey: item.key, configValue: value }).then(() => value)
  })
  Promise.all(tasks)
    .then(() => {
      ElMessage.success('保存成功，刷新游客端页面即可生效')
    })
    .catch(() => {
      ElMessage.error('保存失败，请检查系统参数编辑权限')
    })
    .finally(() => {
      saving.value = false
    })
}

// 打开模板设计工作台（新标签页，独立编辑与发布）
const openEditor = (pageId) => {
  window.open(getAppPath(`/ai/write/${pageId}`), '_blank')
}

loadBaseConfig()
</script>

<style scoped lang="scss">
.pane-body {
  padding: 8px 4px 24px;
}

.base-form {
  max-width: 760px;
  margin-top: 12px;
}

.cfg-tip {
  width: 100%;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}

.logo-uploader {
  display: flex;
  align-items: center;
  gap: 12px;

  :deep(.el-upload) {
    border: 1px dashed #d9d9d9;
    border-radius: 6px;
    cursor: pointer;
    overflow: hidden;
    background: #fafafa;
    transition: border-color 0.2s;

    &:hover {
      border-color: #409eff;
    }
  }

  .logo-preview {
    display: block;
    width: 200px;
    height: 60px;
    object-fit: contain;
    padding: 4px;
  }

  .logo-placeholder {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    width: 200px;
    height: 60px;
    color: #909399;
    font-size: 13px;
  }

  .logo-remove {
    flex-shrink: 0;
  }
}

.cfg-alert {
  margin-top: 16px;
}

.pane-toolbar {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.pane-toolbar .cfg-alert {
  flex: 1;
  margin-top: 0;
}

.pane-toolbar .el-button {
  flex-shrink: 0;
  margin-top: 2px;
}

.tpl-preview-wrap {
  margin-top: 16px;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  overflow: auto;
  background: #fff;
  min-height: 480px;
  max-height: calc(100vh - 300px);
  /* 头部模板含 fixed 顶栏（visitor_header_v01 .top-navbar）：transform 使容器成为 fixed 后代的包含块，
     顶栏仅在预览框内固定（迷你视口），避免内联预览时覆盖后台页面自身头部 */
  transform: translateZ(0);
}

/* 手机端模板预览：375px 手机视口框（框内滚动，模板 sticky 顶栏吸附在框内顶部） */
.mobile-preview-wrap {
  display: flex;
  justify-content: center;
  background: #eef2f7;
  padding: 20px 0;
}

.mobile-frame {
  box-sizing: border-box;
  width: 375px;
  height: 640px;
  overflow-y: auto;
  overflow-x: hidden;
  background: #f0f5fa;
  border: 8px solid #1f2937;
  border-radius: 26px;
  box-shadow: 0 12px 40px rgba(10, 30, 60, 0.25);
}
</style>
