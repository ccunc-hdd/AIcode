<template>
  <el-drawer v-model="showSettings" :withHeader="false" :lock-scroll="false" direction="rtl" size="380px">
    <div class="setting-drawer-title">
      <h3 class="drawer-title">系统布局与配色配置</h3>
    </div>
    
    <div style="padding: 0 16px;">
      <el-collapse v-model="activeCollapseName" accordion class="settings-collapse">
        <!-- 分组 1: 主题与配色 -->
        <el-collapse-item title="导航与主题配色" name="theme">
          <div class="setting-drawer-title" style="margin-top: 10px;">
            <h4 class="drawer-title-sub">菜单导航</h4>
          </div>
          <div class="nav-wrap">
            <el-tooltip content="左侧菜单" placement="bottom">
              <div class="item left" @click="handleNavType(1)" :class="{ activeItem: navType == 1 }">
                <b></b><b></b>
              </div>
            </el-tooltip>
            <el-tooltip content="混合菜单" placement="bottom">
              <div class="item mix" @click="handleNavType(2)" :class="{ activeItem: navType == 2 }">
                <b></b><b></b>
              </div>
            </el-tooltip>
            <el-tooltip content="顶部菜单" placement="bottom">
              <div class="item top" @click="handleNavType(3)" :class="{ activeItem: navType == 3 }">
                <b></b><b></b>
              </div>
            </el-tooltip>
          </div>

          <div class="setting-drawer-title">
            <h4 class="drawer-title-sub">主题风格</h4>
          </div>
          <div class="setting-drawer-block-checbox" style="margin-bottom: 20px;">
            <div class="setting-drawer-block-checbox-item" @click="handleTheme('theme-dark')">
              <img src="@/assets/images/dark.svg" alt="dark" />
              <div v-if="sideTheme === 'theme-dark'" class="setting-drawer-block-checbox-selectIcon" style="display: block;">
                <i aria-label="图标: check" class="anticon anticon-check">
                  <svg viewBox="64 64 896 896" width="1em" height="1em" :fill="theme">
                    <path d="M912 190h-69.9c-9.8 0-19.1 4.5-25.1 12.2L404.7 724.5 207 474a32 32 0 0 0-25.1-12.2H112c-6.7 0-10.4 7.7-6.3 12.9l273.9 347c12.8 16.2 37.4 16.2 50.3 0l488.4-618.9c4.1-5.1.4-12.8-6.3-12.8z" />
                  </svg>
                </i>
              </div>
            </div>
            <div class="setting-drawer-block-checbox-item" @click="handleTheme('theme-light')">
              <img src="@/assets/images/light.svg" alt="light" />
              <div v-if="sideTheme === 'theme-light'" class="setting-drawer-block-checbox-selectIcon" style="display: block;">
                <i aria-label="图标: check" class="anticon anticon-check">
                  <svg viewBox="64 64 896 896" width="1em" height="1em" :fill="theme">
                    <path d="M912 190h-69.9c-9.8 0-19.1 4.5-25.1 12.2L404.7 724.5 207 474a32 32 0 0 0-25.1-12.2H112c-6.7 0-10.4 7.7-6.3 12.9l273.9 347c12.8 16.2 37.4 16.2 50.3 0l488.4-618.9c4.1-5.1.4-12.8-6.3-12.8z" />
                  </svg>
                </i>
              </div>
            </div>
            <el-tooltip content="顶部主题色" placement="bottom">
              <div class="setting-drawer-block-checbox-item" @click="handleTheme('theme-top')">
                <div class="theme-top-preview">
                  <b class="preview-top"></b>
                  <b class="preview-side"></b>
                </div>
                <div v-if="sideTheme === 'theme-top'" class="setting-drawer-block-checbox-selectIcon" style="display: block;">
                  <i aria-label="图标: check" class="anticon anticon-check">
                    <svg viewBox="64 64 896 896" width="1em" height="1em" :fill="theme">
                      <path d="M912 190h-69.9c-9.8 0-19.1 4.5-25.1 12.2L404.7 724.5 207 474a32 32 0 0 0-25.1-12.2H112c-6.7 0-10.4 7.7-6.3 12.9l273.9 347c12.8 16.2 37.4 16.2 50.3 0l488.4-618.9c4.1-5.1.4-12.8-6.3-12.8z" />
                    </svg>
                  </i>
                </div>
              </div>
            </el-tooltip>
          </div>

          <div class="drawer-item">
            <span>主题颜色</span>
            <span class="comp-style">
              <el-color-picker v-model="theme" :predefine="predefineColors" @change="themeChange"/>
            </span>
          </div>

          <div class="drawer-item">
            <span>菜单文字颜色</span>
            <span class="comp-style">
              <el-color-picker v-model="menuTextColor" />
            </span>
          </div>



          <div class="drawer-item">
            <span>菜单选中背景</span>
            <span class="comp-style">
              <el-color-picker v-model="menuActiveBg" show-alpha placeholder="同主题色" />
            </span>
          </div>
        </el-collapse-item>

        <!-- 分组 2: 界面基础布局 -->
        <el-collapse-item title="基础功能设置" name="basic">
          <div class="drawer-item">
            <span>开启 Tags-Views</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.tagsView" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示页签图标</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.tagsIcon" :disabled="!settingsStore.tagsView" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>固定 Header</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.fixedHeader" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示 Logo</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.sidebarLogo" class="drawer-switch" />
            </span>
          </div>

          <div v-if="settingsStore.sidebarLogo" class="drawer-item drawer-item-block">
            <span>系统 Logo</span>
            <div class="logo-upload-wrap">
              <image-upload
                v-model="sidebarLogoUrl"
                :limit="1"
                :file-size="2"
                :file-type="['png', 'jpg', 'jpeg', 'svg', 'webp', 'gif']"
                :is-show-tip="true"
              />
              <el-button v-if="sidebarLogoUrl" link type="primary" @click="sidebarLogoUrl = ''">恢复默认</el-button>
            </div>
          </div>

          <div class="drawer-item">
            <span>动态标题</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.dynamicTitle" @change="dynamicTitleChange" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>默认收起菜单</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.sidebarCollapse" @change="sidebarCollapseChange" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>底部版权</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.footerVisible" class="drawer-switch" />
            </span>
          </div>

          <div v-if="settingsStore.footerVisible" class="drawer-item drawer-item-block">
            <span>版权文案</span>
            <el-input
              v-model="settingsStore.footerContent"
              type="textarea"
              :rows="2"
              maxlength="200"
              show-word-limit
              placeholder="请输入底部版权文案"
            />
          </div>

          <div class="drawer-item">
            <span>标签页最大数量</span>
            <span class="comp-style">
              <el-input-number v-model="settingsStore.maxTags" :min="1" :max="100" size="small" style="width: 100px" />
            </span>
          </div>
        </el-collapse-item>

        <!-- 分组 3: 顶栏控制图标 -->
        <el-collapse-item title="顶栏图标控制" name="icons">
          <div class="drawer-item">
            <span>显示搜索图标</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.showSearch" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示全屏图标</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.showScreenfull" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示主题模式</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.showTheme" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示布局大小</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.showSize" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示消息通知</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.showNotice" class="drawer-switch" />
            </span>
          </div>

          <div class="drawer-item">
            <span>显示工作模式</span>
            <span class="comp-style">
              <el-switch v-model="settingsStore.showMode" class="drawer-switch" />
            </span>
          </div>
        </el-collapse-item>
      </el-collapse>
    </div>

    <div style="padding: 20px 16px;">
      <el-button type="primary" plain icon="DocumentAdd" @click="saveSetting" style="width: 46%;">保存配置</el-button>
      <el-button plain icon="Refresh" @click="resetSetting" style="width: 46%; margin-left: 8%;">重置配置</el-button>
    </div>
  </el-drawer>

</template>

<script setup>
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'
import { handleThemeStyle } from '@/utils/theme'
import { updateConfigByKey } from "@/api/system/config";
import { checkRole } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()
const showSettings = ref(false)
const isSuperAdmin = computed(() => checkRole(['admin']))
const navType = ref(settingsStore.navType)
const theme = ref(settingsStore.theme)
const sideTheme = ref(settingsStore.sideTheme)
const previewThemeColor = computed(() => settingsStore.theme || '#409EFF')
const storeSettings = computed(() => settingsStore)
const predefineColors = ref(["#409EFF", "#ff4500", "#ff8c00", "#ffd700", "#90ee90", "#00ced1", "#1e90ff", "#c71585"])
const activeCollapseName = ref('theme')
const menuTextColor = computed({
  get() {
    return settingsStore.menuTextColor
  },
  set(val) {
    settingsStore.changeSetting({ key: "menuTextColor", value: val })
  }
})


const menuActiveBg = computed({
  get() {
    return (settingsStore.menuActiveBg || '').replace(/\s+/g, '')
  },
  set(val) {
    settingsStore.changeSetting({ key: "menuActiveBg", value: val })
  }
})

const sidebarLogoUrl = computed({
  get() {
    return settingsStore.sidebarLogoUrl || ''
  },
  set(val) {
    settingsStore.changeSetting({ key: "sidebarLogoUrl", value: val || '' })
  }
})

/** 是否需要dynamicTitle */
function dynamicTitleChange() {
  useSettingsStore().setTitle(useSettingsStore().title)
}

function sidebarCollapseChange(val) {
  if (val) {
    appStore.closeSideBar({ withoutAnimation: false })
  } else {
    appStore.sidebar.opened = true
    appStore.sidebar.withoutAnimation = false
    document.cookie = "sidebarStatus=1;path=/"
  }
}

function themeChange(val) {
  settingsStore.theme = val
  handleThemeStyle(val)
}

function handleTheme(val) {
  settingsStore.sideTheme = val
  sideTheme.value = val
}

function handleNavType(val) {
  settingsStore.navType = val
  navType.value = val
}

/** 菜单导航设置 */
watch(() => navType, val => {
  if (val.value == 1) {
    appStore.sidebar.opened = !settingsStore.sidebarCollapse
    appStore.toggleSideBarHide(false)
  }
  if (val.value == 2) {
    appStore.sidebar.opened = !settingsStore.sidebarCollapse
  }
  if (val.value == 3) {
    appStore.sidebar.opened = false
    appStore.toggleSideBarHide(true)
  }
  if ([1, 3].includes(val.value)) {
      permissionStore.setSidebarRouters(permissionStore.defaultRoutes)
  }
  }, { immediate: true, deep: true }
)

function saveSetting() {
  if (!isSuperAdmin.value) {
    proxy.$modal.msgError("仅超级管理员可保存布局配置")
    return
  }
  proxy.$modal.loading("正在保存配置到系统缓存，请稍候...")
  let layoutSetting = {
    "navType": storeSettings.value.navType,
    "tagsView": storeSettings.value.tagsView,
    "tagsIcon": storeSettings.value.tagsIcon,
    "fixedHeader": storeSettings.value.fixedHeader,
    "sidebarLogo": storeSettings.value.sidebarLogo,
    "sidebarLogoUrl": storeSettings.value.sidebarLogoUrl,
    "dynamicTitle": storeSettings.value.dynamicTitle,
    "footerVisible": storeSettings.value.footerVisible,
    "footerContent": storeSettings.value.footerContent,
    "sideTheme": storeSettings.value.sideTheme,
    "theme": storeSettings.value.theme,
    "sidebarCollapse": storeSettings.value.sidebarCollapse,
    "showSearch": storeSettings.value.showSearch,
    "showScreenfull": storeSettings.value.showScreenfull,
    "showTheme": storeSettings.value.showTheme,
    "showSize": storeSettings.value.showSize,
    "showNotice": storeSettings.value.showNotice,
    "showMode": storeSettings.value.showMode,
    "maxTags": storeSettings.value.maxTags,
    "menuTextColor": storeSettings.value.menuTextColor,
    "menuActiveBg": storeSettings.value.menuActiveBg
  }
  const currentAppId = sessionStorage.getItem('App-Id')
  const storageKey = currentAppId ? `layout-setting_${currentAppId}` : `layout-setting`
  const configKey = currentAppId ? `sys.index.layoutSet_${currentAppId}` : `sys.index.layoutSet`

  // 同时保存到本地和数据库
  localStorage.setItem(storageKey, JSON.stringify(layoutSetting))

  updateConfigByKey({
    configKey: configKey,
    configValue: JSON.stringify(layoutSetting)
  }).then(res => {
    proxy.$modal.msgSuccess("保存成功并同步至当前系统专属配置");
  }).catch(() => {
    proxy.$modal.msgError("同步至后台失败，配置仅在本地缓存生效");
  }).finally(() => {
    proxy.$modal.closeLoading();
  })
}

function resetSetting() {
  if (!isSuperAdmin.value) {
    proxy.$modal.msgError("仅超级管理员可重置布局配置")
    return
  }
  proxy.$modal.loading("正在清除设置缓存并刷新，请稍候...")
  const currentAppId = sessionStorage.getItem('App-Id')
  const storageKey = currentAppId ? `layout-setting_${currentAppId}` : `layout-setting`
  localStorage.removeItem(storageKey)
  setTimeout("window.location.reload()", 1000)
}

function openSetting() {
  if (!isSuperAdmin.value) {
    proxy.$modal.msgError("仅超级管理员可打开布局设置")
    return
  }
  showSettings.value = true
}

defineExpose({
  openSetting
})
</script>

<style lang='scss' scoped>
.setting-drawer-title {
  margin-bottom: 12px;
  color: var(--el-text-color-primary, rgba(0, 0, 0, 0.85));
  line-height: 22px;
  font-weight: bold;

  .drawer-title {
    font-size: 14px;
  }
}

.setting-drawer-block-checbox {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  margin-top: 10px;
  margin-bottom: 20px;

  .setting-drawer-block-checbox-item {
    position: relative;
    margin-right: 16px;
    border-radius: 2px;
    cursor: pointer;

    img {
      width: 48px;
      height: 48px;
    }

    .theme-top-preview {
      position: relative;
      width: 48px;
      height: 48px;
      border-radius: 2px;
      overflow: hidden;
      background: #fff;
      box-shadow: inset 0 0 0 1px #e5e7eb;
      box-sizing: border-box;

      .preview-top {
        display: block;
        height: 16px;
        background: v-bind(previewThemeColor);
      }

      .preview-side {
        display: block;
        width: 16px;
        height: 32px;
        background: #f8fafc;
        border-right: 1px solid #e5e7eb;
      }
    }

    .setting-drawer-block-checbox-selectIcon {
      position: absolute;
      top: 0;
      right: 0;
      width: 100%;
      height: 100%;
      padding-top: 15px;
      padding-left: 24px;
      color: #1890ff;
      font-weight: 700;
      font-size: 14px;
    }
  }
}

.drawer-item {
  color: var(--el-text-color-regular, rgba(0, 0, 0, 0.65));
  padding: 12px 0;
  font-size: 14px;

  .comp-style {
    float: right;
    margin: -3px 8px 0px 0px;
  }

  &.drawer-item-block {
    .el-textarea {
      display: block;
      margin-top: 8px;
    }
  }
}

.logo-upload-wrap {
  margin-top: 8px;

  :deep(.component-upload-image) {
    .el-upload--picture-card,
    .el-upload-list--picture-card .el-upload-list__item {
      width: 80px;
      height: 80px;
    }
  }
}

// 导航模式
.nav-wrap {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  margin-top: 10px;
  margin-bottom: 20px;

  .activeItem {
    border: 2px solid var(--el-color-primary) !important;
  }

  .item {
    position: relative;
    margin-right: 16px;
    cursor: pointer;
    width: 56px;
    height: 48px;
    border-radius: 4px;
    background: #f0f2f5;
    border: 2px solid transparent;
  }

  .left {
    b:first-child {
      display: block;
      height: 30%;
      background: #fff;
    }
    b:last-child {
      width: 30%;
      background: #1b2a47;
      position: absolute;
      height: 100%;
      top: 0;
      border-radius: 4px 0 0 4px;
    }
  }
  .mix {
    b:first-child {
      border-radius: 4px 4px 0 0;
      display: block;
      height: 30%;
      background: #1b2a47;
    }
    b:last-child {
      width: 30%;
      background: #1b2a47;
      position: absolute;
      height: 70%;
      border-radius: 0 0 0 4px;
    }
  }
  .top {
    b:first-child {
      display: block;
      height: 30%;
      background: #1b2a47;
      border-radius: 4px 4px 0 0;
    }
  }
}

:deep(.settings-collapse) {
  border: none !important;
  background: transparent !important;
  
  .el-collapse-item__header {
    font-weight: 700;
    font-size: 13.5px;
    color: #1E293B;
    background: transparent !important;
    border-bottom: 1px solid #F1F5F9 !important;
    padding: 10px 0;
    height: auto;
    line-height: 1.5;
  }
  .el-collapse-item__wrap {
    border-bottom: none !important;
    background: transparent !important;
  }
  .el-collapse-item__content {
    padding-bottom: 12px;
    padding-top: 12px;
    color: #475569;
  }
}

.drawer-title-sub {
  margin: 12px 0 8px 0;
  font-size: 12.5px;
  font-weight: 600;
  color: #64748B;
}
</style>