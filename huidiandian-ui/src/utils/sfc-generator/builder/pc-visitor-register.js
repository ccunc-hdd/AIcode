/**
 * 自定义注册页生成器（前端版）。
 * 页面模板由本文件生成，后端只接收 vueSource 落库发布。
 * 配置（表单字段、短信/图形验证码开关等）编译进页面，改配置后需重新生成。
 */

function safeJson(obj) {
  return JSON.stringify(obj == null ? {} : obj).replace(/</g, '\\u003c')
}

function genTemplate() {
  return `<template>
  <div class="visitor-register-page">
    <header class="vr-header">
      <div class="vr-brand">
        <img :src="logoUrl" class="vr-logo" alt="logo" />
        <span class="vr-brand-name">{{ systemTitle }}</span>
      </div>
    </header>

    <main class="vr-main">
      <div class="vr-card">
        <h1 class="vr-title">{{ pageConfig.configName || '用户注册' }}</h1>
        <p class="vr-subtitle">欢迎注册{{ systemTitle }}</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="vr-form" require-asterisk-position="left">
          <el-row :gutter="16">
            <!-- 用户名独占一行 -->
            <el-col v-if="usernameField" :span="24">
              <el-form-item :label="usernameField.label || '用户名'" :prop="usernameField.key">
                <el-input
                  v-model="form[usernameField.key]"
                  size="large"
                  :placeholder="'请输入' + (usernameField.label || '用户名')"
                  @keyup.enter="handleRegister"
                />
              </el-form-item>
            </el-col>

            <!-- 密码 + 确认密码同一行 -->
            <el-col v-for="field in passwordPairFields" :key="field.key" :span="12">
              <el-form-item :label="field.label || field.key" :prop="field.key">
                <el-input
                  v-model="form[field.key]"
                  size="large"
                  type="password"
                  show-password
                  :placeholder="'请输入' + (field.label || field.key)"
                  @keyup.enter="handleRegister"
                />
              </el-form-item>
            </el-col>

            <!-- 手机号 + 短信验证码同一行 -->
            <template v-if="smsOn">
              <el-col v-if="phoneField" :span="12">
                <el-form-item :label="phoneField.label || '手机号'" :prop="phoneField.key">
                  <div class="vr-phone-row">
                    <el-input
                      v-model="form[phoneField.key]"
                      size="large"
                      :placeholder="'请输入' + (phoneField.label || '手机号')"
                      maxlength="11"
                      @keyup.enter="handleRegister"
                    />
                    <el-button
                      class="vr-sms-btn"
                      size="large"
                      :disabled="smsCountdown > 0 || smsSending"
                      @click="handleSendSms"
                    >
                      {{ smsCountdown > 0 ? smsCountdown + 's' : '获取验证码' }}
                    </el-button>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="验证码" prop="smsCode">
                  <el-input
                    v-model="form.smsCode"
                    size="large"
                    placeholder="请输入验证码"
                    maxlength="6"
                    @keyup.enter="handleRegister"
                  />
                </el-form-item>
              </el-col>
            </template>

            <!-- 图形验证码半行（注册页固定展示，不读启用开关） -->
            <el-col :span="12">
              <el-form-item label="图形验证码" prop="code">
                <div class="vr-captcha-row">
                  <el-input
                    v-model="form.code"
                    size="large"
                    placeholder="请输入图形验证码"
                    @keyup.enter="handleRegister"
                  />
                  <img v-if="codeUrl" :src="codeUrl" class="vr-captcha-img" title="点击刷新" @click="getCode" />
                  <el-button v-else size="large" @click="getCode">获取验证码</el-button>
                </div>
              </el-form-item>
            </el-col>

            <!-- 其余业务字段：组件类型与标签对齐 pc-form（columnComment 文本） -->
            <el-col v-for="field in otherFields" :key="field.key" :span="fieldSpan(field)">
              <el-form-item v-if="field.componentType === 'remark'" label-width="0">
                <div class="vr-remark">{{ field.label || field.columnComment || field.key }}</div>
              </el-form-item>
              <el-form-item v-else :label="fieldDisplayLabel(field)" :prop="field.key">
                <el-input
                  v-if="isPasswordField(field)"
                  v-model="form[field.key]"
                  size="large"
                  type="password"
                  show-password
                  :placeholder="'请输入' + fieldDisplayLabel(field)"
                  @keyup.enter="handleRegister"
                />
                <el-input
                  v-else-if="isTextareaField(field)"
                  v-model="form[field.key]"
                  type="textarea"
                  :rows="3"
                  :placeholder="'请输入' + fieldDisplayLabel(field)"
                />
                <el-input-number
                  v-else-if="isNumberField(field)"
                  v-model="form[field.key]"
                  style="width: 100%"
                  :placeholder="'请输入' + fieldDisplayLabel(field)"
                />
                <el-switch
                  v-else-if="isSwitchField(field)"
                  v-model="form[field.key]"
                  active-value="1"
                  inactive-value="0"
                />
                <el-date-picker
                  v-else-if="isDateTimeField(field)"
                  v-model="form[field.key]"
                  type="datetime"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  placeholder="选择日期时间"
                  style="width: 100%"
                />
                <el-date-picker
                  v-else-if="isDateField(field)"
                  v-model="form[field.key]"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="选择日期"
                  style="width: 100%"
                />
                <el-select
                  v-else-if="isSelectField(field)"
                  v-model="form[field.key]"
                  :placeholder="'请选择' + fieldDisplayLabel(field)"
                  style="width: 100%"
                  clearable
                >
                  <el-option
                    v-for="opt in fieldSelectOptions(field)"
                    :key="opt.id"
                    :label="opt.label"
                    :value="opt.id"
                  />
                </el-select>
                <el-radio-group v-else-if="isRadioField(field)" v-model="form[field.key]">
                  <el-radio v-for="opt in fieldSelectOptions(field)" :key="opt.id" :label="opt.id">{{ opt.label }}</el-radio>
                </el-radio-group>
                <Editor
                  v-else-if="field.componentType === 'editor'"
                  v-model="form[field.key]"
                  :min-height="220"
                />
                <image-upload
                  v-else-if="field.componentType === 'image-upload' || field.componentType === 'image' || field.componentType === 'upload-image'"
                  v-model="form[field.key]"
                />
                <file-upload
                  v-else-if="field.componentType === 'upload' || field.componentType === 'upload-file' || field.componentType === 'file'"
                  v-model="form[field.key]"
                />
                <audio-upload
                  v-else-if="field.componentType === 'audio'"
                  v-model="form[field.key]"
                />
                <video-upload
                  v-else-if="field.componentType === 'video'"
                  v-model="form[field.key]"
                />
                <el-input
                  v-else
                  v-model="form[field.key]"
                  size="large"
                  :placeholder="'请输入' + fieldDisplayLabel(field)"
                  @keyup.enter="handleRegister"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item v-if="hasAgreement" prop="agree" class="vr-agree">
            <el-checkbox v-model="form.agree">
              我已阅读并同意
              <el-button link type="primary" @click.stop="showAgreement = true">《用户协议》</el-button>
            </el-checkbox>
          </el-form-item>

          <div class="vr-actions">
            <el-button type="primary" size="large" :loading="loading" class="vr-btn-primary" @click.prevent="handleRegister">
              立即注册
            </el-button>
            <el-button size="large" class="vr-btn-reset" @click="handleReset">重置</el-button>
          </div>

          <div class="vr-login-link">
            <router-link class="link-type" :to="loginPath">使用已有账户登录</router-link>
          </div>
        </el-form>
      </div>
    </main>

    <footer class="vr-footer">
      <span>{{ footerContent }}</span>
    </footer>

    <el-dialog v-model="showAgreement" title="用户注册协议" width="640px" append-to-body>
      <div class="agreement-body editor-content-view" v-html="pageConfig.agreementText"></div>
    </el-dialog>

    <div id="tac-captcha-box"></div>
  </div>
</template>`
}

function genScript(registerConfig) {
  const configJson = safeJson(registerConfig)
  return `<script setup>
import { ref, computed, getCurrentInstance, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()

const pageConfig = ${configJson}
const rawFormFields = (pageConfig.formFields || []).filter(f => f && f.showOnForm !== false)
const formFields = ensureRequiredFields(rawFormFields)
const pageCode = pageConfig.pageCode
const smsOn = pageConfig.smsEnabled === '1' || pageConfig.smsEnabled === true || pageConfig.smsEnabled === 1
const FULL_ROW_TYPES = [
  'textarea', 'upload', 'upload-file', 'file', 'image-upload', 'image', 'upload-image', 'audio', 'video',
  'editor', 'code-editor', 'transfer', 'map', 'remark',
  'input-relate', 'relate-dept', 'relate-user', 'related'
]

const usernameField = formFields.find(f => f.userField === 'userName' || f.key === 'username') || null
const passwordPairFields = formFields.filter(f =>
  f.key === 'password' || f.key === 'confirmPassword' || f.userField === 'password'
)
const phoneField = formFields.find(f => f.userField === 'phonenumber' || f.key === 'phonenumber' || f.key === 'phone') || null
const reservedKeys = new Set([
  ...(usernameField ? [usernameField.key] : []),
  ...passwordPairFields.map(f => f.key),
  ...(phoneField ? [phoneField.key] : [])
])
const otherFields = formFields.filter(f => !reservedKeys.has(f.key))

const footerContent = computed(() => '© ' + new Date().getFullYear() + ' ' + systemTitle.value + ' 版权所有')
const loginPath = computed(() => {
  let appKey = route.params.appKey
  if (!appKey) {
    const m = route.path && route.path.match(/^\\/app\\/([^/]+)/)
    if (m) appKey = m[1]
  }
  if (!appKey && typeof sessionStorage !== 'undefined') {
    appKey = sessionStorage.getItem('App-Id')
  }
  if (appKey && appKey !== '_MAIN_') {
    return '/app/' + appKey + '/login'
  }
  return '/login'
})
const hasAgreement = computed(() => {
  const html = pageConfig.agreementText
  if (!html) return false
  return String(html).replace(/<[^>]+>/g, '').replace(/&nbsp;/g, ' ').trim().length > 0
})

const loading = ref(false)
const codeUrl = ref('')
const showAgreement = ref(false)
const systemTitle = ref('系统')
const logoUrl = ref('/logo.svg')
const smsCountdown = ref(0)
const smsSending = ref(false)
let smsTimer = null
let tacInstance = null
/** 滑块 gen 返回的 id，二次校验 token 即该 id */
let lastSliderCaptchaId = ''
const baseApi = (typeof window !== 'undefined' && (window.__HC_BASE_API__ || '')) || ''

const form = ref(buildInitialForm())
const rules = ref(buildRules())

function getCodeImg() {
  return request({ url: '/captchaImage', headers: { isToken: false }, method: 'get', timeout: 20000 })
}

function getConfigKey(configKey) {
  return request({ url: '/system/config/configKey/' + configKey, method: 'get' })
}

function submitPublicRegister(code, data) {
  return request({ url: '/visitor/register/' + code, method: 'post', headers: { isToken: false }, data })
}

function sendPublicRegisterSms(code, data) {
  return request({ url: '/visitor/register/' + code + '/sms', method: 'post', headers: { isToken: false }, data })
}

function fieldLabel(key, userField) {
  const map = {
    username: '用户名', userName: '用户名',
    password: '密码', confirmPassword: '确认密码',
    nickname: '昵称', nickName: '昵称',
    phonenumber: '手机号', phone: '手机号',
    email: '邮箱', sex: '性别', avatar: '头像'
  }
  return map[key] || map[userField] || ''
}

function fieldDisplayLabel(field) {
  if (!field) return ''
  const named = fieldLabel(field.key, field.userField)
  if (named) return named
  const text = field.label || field.columnComment
  if (text && text !== field.key) return text
  return field.columnComment || field.label || field.key
}

function ensureRequiredFields(fields) {
  const list = Array.isArray(fields) ? fields.map(f => ({ ...f })) : []
  const hasUser = (uf) => list.some(f => f.userField === uf || f.key === uf
    || (uf === 'userName' && (f.key === 'username' || f.userField === 'userName'))
    || (uf === 'password' && f.key === 'password')
    || (uf === 'confirmPassword' && f.key === 'confirmPassword')
    || (uf === 'phonenumber' && (f.userField === 'phonenumber' || f.key === 'phonenumber' || f.key === 'phone')))
  const pushField = (key, userField, component) => {
    list.push({
      key,
      label: fieldLabel(key, userField),
      userField: userField || null,
      component: component || 'input',
      required: true,
      showOnForm: true
    })
  }
  if (!hasUser('userName')) pushField('username', 'userName', 'input')
  if (!hasUser('password')) pushField('password', 'password', 'password')
  if (!hasUser('confirmPassword')) pushField('confirmPassword', null, 'password')
  if (smsOn && !hasUser('phonenumber')) {
    pushField('phonenumber', 'phonenumber', 'input')
  }
  list.forEach(f => {
    if (!f.label || f.label === f.key) {
      const named = fieldLabel(f.key, f.userField)
      if (named) f.label = named
      else if (f.columnComment) f.label = f.columnComment
    }
    if ((f.key === 'password' || f.key === 'confirmPassword' || f.userField === 'password') && !f.component) {
      f.component = 'password'
    }
  })
  return list
}

function isPasswordField(field) {
  return field.component === 'password' || field.userField === 'password' || field.key === 'confirmPassword'
}

function fieldCompType(field) {
  return (field && (field.componentType || field.component)) || ''
}

function isTextareaField(field) {
  return fieldCompType(field) === 'textarea'
}

function isNumberField(field) {
  const t = fieldCompType(field)
  return t === 'input-number' || t === 'number'
}

function isSwitchField(field) {
  return fieldCompType(field) === 'switch'
}

function isDateTimeField(field) {
  const t = fieldCompType(field)
  return t === 'datetime' || t === 'datetime-picker'
}

function isDateField(field) {
  const t = fieldCompType(field)
  return t === 'date' || t === 'date-picker'
}

function isSelectField(field) {
  const t = fieldCompType(field)
  return t === 'select' || t === 'tree-select' || t === 'cascader'
}

function isRadioField(field) {
  return fieldCompType(field) === 'radio'
}

function parseFieldOptions(raw) {
  if (raw == null) return []
  if (Array.isArray(raw)) {
    return raw.map(item => {
      if (item == null || typeof item !== 'object') {
        const s = String(item)
        return { id: s, label: s }
      }
      const id = item.id ?? item.value ?? ''
      const label = item.label || item.name || String(id)
      return { id, label }
    }).filter(o => o.id !== '' || o.label !== '')
  }
  const text = String(raw).trim()
  if (!text || text === '[]') return []
  try {
    const parsed = JSON.parse(text)
    if (Array.isArray(parsed)) return parseFieldOptions(parsed)
  } catch (e) { /* fallthrough */ }
  return text.split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label }
  }).filter(o => o.id !== '' || o.label !== '')
}

function fieldSelectOptions(field) {
  return parseFieldOptions(field && field.options)
}

function passwordFieldKey() {
  const field = formFields.find(f => f.userField === 'password' || f.key === 'password')
  return field?.key || 'password'
}

function buildInitialForm() {
  const model = { code: '', uuid: '', smsCode: '', agree: false }
  formFields.forEach(f => { model[f.key] = '' })
  return model
}

/** 与 pc-form resolveFormItemSpan 一致：相关/整行组件 → 24，再读 span，默认 12 */
function fieldSpan(field) {
  if (!field) return 12
  const t = field.componentType || field.component || ''
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return 24
  if (field.relate && String(field.relate).trim()) return 24
  if (field.fullWidth || FULL_ROW_TYPES.includes(t)) return 24
  if (field.span != null && field.span !== '') {
    const n = Number(field.span)
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n))
  }
  return 12
}

function phoneFieldKey() {
  return phoneField?.key || 'phonenumber'
}

function isFieldRequired(field) {
  if (!field || field.componentType === 'remark') return false
  if (field.userField === 'userName' || field.userField === 'password' || field.userField === 'phonenumber') {
    return true
  }
  if (field.key === 'username' || field.key === 'password' || field.key === 'confirmPassword'
    || field.key === 'phonenumber' || field.key === 'phone') {
    return true
  }
  return field.required === true || field.required === 1 || field.required === '1'
}

function buildRules() {
  const r = {}
  const pwdKey = passwordFieldKey()
  formFields.forEach(f => {
    const list = []
    if (f.componentType === 'remark') {
      r[f.key] = []
      return
    }
    if (isFieldRequired(f)) {
      list.push({ required: true, message: '请输入' + fieldDisplayLabel(f), trigger: 'blur' })
    }
    if (isPasswordField(f) && f.key !== 'confirmPassword') {
      list.push({ min: 5, max: 20, message: '密码长度须在 5 到 20 之间', trigger: 'blur' })
    }
    if (f.key === 'confirmPassword') {
      list.push({
        validator: (_rule, value, callback) => {
          if (value !== form.value[pwdKey]) callback(new Error('两次输入的密码不一致'))
          else callback()
        },
        trigger: 'blur'
      })
    }
    if (f.userField === 'phonenumber') {
      list.push({ pattern: /^1\\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' })
    }
    r[f.key] = list
  })
  if (smsOn) {
    r.smsCode = [{ required: true, message: '请输入手机验证码', trigger: 'blur' }]
  }
  r.code = [{ required: true, message: '请输入图形验证码', trigger: 'change' }]
  if (hasAgreement.value) {
    r.agree = [{
      validator: (_rule, value, callback) => {
        if (!value) callback(new Error('请先阅读并同意用户协议'))
        else callback()
      },
      trigger: 'change'
    }]
  }
  return r
}

function resolveLogoUrl(url) {
  if (!url) return '/logo.svg'
  if (/^https?:\\/\\//i.test(url) || url.startsWith('data:') || url.startsWith('blob:')) return url
  if (/^\\d+$/.test(url)) return baseApi + '/system/file/preview?id=' + url
  return baseApi + (url.startsWith('/') ? url : '/' + url)
}

function loadLogoFromCache() {
  try {
    const appId = sessionStorage.getItem('App-Id')
    const storageKey = appId ? 'layout-setting_' + appId : 'layout-setting'
    const raw = localStorage.getItem(storageKey)
    if (raw) {
      const layout = JSON.parse(raw)
      if (layout && layout.sidebarLogoUrl) {
        logoUrl.value = resolveLogoUrl(layout.sidebarLogoUrl)
        return true
      }
    }
  } catch (e) { /* ignore */ }
  return false
}

function loadSystemMeta() {
  if (!loadLogoFromCache()) {
    const appId = sessionStorage.getItem('App-Id')
    const configKey = appId ? 'sys.index.layoutSet_' + appId : 'sys.index.layoutSet'
    getConfigKey(configKey).then(res => {
      const msg = res?.msg || res?.data
      if (!msg) return
      try {
        const layout = typeof msg === 'string' ? JSON.parse(msg) : msg
        if (layout && layout.sidebarLogoUrl) {
          logoUrl.value = resolveLogoUrl(layout.sidebarLogoUrl)
          return
        }
      } catch (e) { /* ignore */ }
      if (appId) {
        return getConfigKey('sys.index.layoutSet').then(fallback => {
          const fb = fallback?.msg || fallback?.data
          if (!fb) return
          try {
            const layout = typeof fb === 'string' ? JSON.parse(fb) : fb
            if (layout && layout.sidebarLogoUrl) {
              logoUrl.value = resolveLogoUrl(layout.sidebarLogoUrl)
            }
          } catch (e2) { /* ignore */ }
        })
      }
    }).catch(() => {})
  }
  getConfigKey('sys.index.title').then(res => {
    if (res?.msg || res?.data) {
      systemTitle.value = res.msg || res.data || systemTitle.value
    }
  }).catch(() => {})
}

function getCode() {
  getCodeImg().then(res => {
    if (res.img) {
      codeUrl.value = 'data:image/gif;base64,' + res.img
      form.value.uuid = res.uuid
    } else {
      ElMessage.warning('未获取到图形验证码，请点击重试')
    }
  }).catch(e => {
    console.error(e)
    ElMessage.error('图形验证码加载失败，请点击重试')
  })
}

function startSmsCountdown(seconds = 60) {
  smsCountdown.value = seconds
  if (smsTimer) clearInterval(smsTimer)
  smsTimer = setInterval(() => {
    smsCountdown.value -= 1
    if (smsCountdown.value <= 0) {
      clearInterval(smsTimer)
      smsTimer = null
      smsCountdown.value = 0
    }
  }, 1000)
}

function ensureTacBox() {
  let el = document.getElementById('tac-captcha-box')
  if (!el) {
    el = document.createElement('div')
    el.id = 'tac-captcha-box'
    document.body.appendChild(el)
  } else if (el.parentElement !== document.body) {
    document.body.appendChild(el)
  }
  el.classList.add('is-open')
  el.innerHTML = ''
  return el
}

function hideTacBox() {
  const el = document.getElementById('tac-captcha-box')
  if (!el) return
  el.classList.remove('is-open')
  el.innerHTML = ''
}

function destroyTac() {
  try {
    if (tacInstance && typeof tacInstance.destroyWindow === 'function') {
      tacInstance.destroyWindow()
    }
  } catch (e) { /* ignore */ }
  tacInstance = null
  hideTacBox()
}

/** 将 1.5.x ApiResponse.data(ImageCaptchaVO) 适配为旧版 TAC 所需的 { id, captcha } 结构 */
function adaptTianaiCaptchaPayload(res) {
  if (!res) return
  const d = res.data
  if (d && typeof d === 'object' && d.type && !res.captcha) {
    res.id = d.id || res.id
    res.captcha = {
      type: d.type,
      backgroundImage: d.backgroundImage,
      templateImage: d.templateImage,
      backgroundImageWidth: d.backgroundImageWidth,
      backgroundImageHeight: d.backgroundImageHeight,
      templateImageWidth: d.templateImageWidth,
      templateImageHeight: d.templateImageHeight,
      data: d.data
    }
  }
  if (res.id) {
    lastSliderCaptchaId = String(res.id)
  } else if (d && d.id) {
    lastSliderCaptchaId = String(d.id)
  }
}

function resolveSliderCaptchaToken(res, captchaWidget) {
  if (lastSliderCaptchaId) return lastSliderCaptchaId
  const fromWidget = captchaWidget?.currentCaptchaData?.currentCaptchaId
    || captchaWidget?.id
  if (fromWidget) return String(fromWidget)
  if (typeof res?.data === 'string' && res.data) return res.data
  if (res?.data?.token) return String(res.data.token)
  if (res?.id) return String(res.id)
  return ''
}

function doSendSms(captchaToken) {
  const key = phoneFieldKey()
  const phone = (form.value[key] || '').trim()
  smsSending.value = true
  sendPublicRegisterSms(pageCode, { phone, captchaToken }).then(() => {
    ElMessage.success('验证码已发送')
    startSmsCountdown(60)
  }).finally(() => {
    smsSending.value = false
  })
}

function openSliderCaptcha() {
  if (typeof window.initTAC !== 'function') {
    ElMessage.error('滑块验证码组件未加载，请刷新页面重试')
    return
  }
  destroyTac()
  ensureTacBox()
  const configTac = {
    requestCaptchaDataUrl: baseApi + '/captcha/gen?type=SLIDER',
    validCaptchaUrl: baseApi + '/captcha/check',
    bindEl: '#tac-captcha-box',
    validSuccess: (res, c, tac) => {
      tac.destroyWindow()
      tacInstance = null
      hideTacBox()
      // secondary 缓存 key 为 gen 返回的验证码 id（check 成功 data 常为 null）
      const token = resolveSliderCaptchaToken(res, c)
      if (!token) {
        ElMessage.error('滑块验证失败，请重试')
        return
      }
      doSendSms(String(token))
    },
    validFail: (_res, _c, tac) => {
      tac.reloadCaptcha()
    },
    btnCloseFun: (_el, tac) => {
      tac.destroyWindow()
      tacInstance = null
      hideTacBox()
    }
  }
  const style = {
    moveTrackMaskBgColor: '#409eff',
    moveTrackMaskBorderColor: '#337ecc'
  }
  window.initTAC('/tac', configTac, style).then(tac => {
    tacInstance = tac
    if (tac.config && typeof tac.config.addRequestChain === 'function') {
      tac.config.addRequestChain({
        postRequest(type, _req, res) {
          if (type === 'requestCaptchaData') adaptTianaiCaptchaPayload(res)
          return true
        }
      })
    }
    tac.init()
  }).catch(e => {
    console.error(e)
    hideTacBox()
    ElMessage.error('滑块验证码初始化失败')
  })
}

function handleSendSms() {
  const key = phoneFieldKey()
  const phone = (form.value[key] || '').trim()
  if (!/^1\\d{10}$/.test(phone)) {
    ElMessage.warning('请先填写正确的手机号')
    return
  }
  openSliderCaptcha()
}

function handleReset() {
  formFields.forEach(f => { form.value[f.key] = '' })
  form.value.code = ''
  form.value.smsCode = ''
  form.value.agree = false
  getCode()
}

function handleRegister() {
  proxy.$refs.formRef.validate(valid => {
    if (!valid) return
    loading.value = true
    const payload = {
      form: {},
      code: form.value.code,
      uuid: form.value.uuid,
      smsCode: form.value.smsCode
    }
    formFields.forEach(f => {
      if (f.key === 'confirmPassword') return
      payload.form[f.key] = form.value[f.key]
    })
    submitPublicRegister(pageCode, payload).then(() => {
      loading.value = false
      const tip = pageConfig.needAudit === '1'
        ? '注册成功，请等待管理员审核后再登录'
        : '注册成功'
      ElMessageBox.confirm(tip, '系统提示', {
        confirmButtonText: '去登录',
        cancelButtonText: '取消',
        type: 'success',
        distinguishCancelAndClose: true
      }).then(() => {
        router.push(loginPath.value)
      }).catch(() => {})
    }).catch(() => {
      loading.value = false
      getCode()
    })
  })
}

onBeforeUnmount(() => {
  if (smsTimer) clearInterval(smsTimer)
  destroyTac()
})

onMounted(() => {
  loadSystemMeta()
  getCode()
})
</script>`
}

function genStyle() {
  return `<style lang="scss" scoped>
.visitor-register-page {
  --vr-primary: #3b82f6;
  --vr-primary-dark: #2563eb;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #5b4cc4 0%, #3b6fd8 45%, #2f8fd6 100%);
  position: relative;
}
.vr-header {
  padding: 20px 32px;
  .vr-brand {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    color: #fff;
  }
  .vr-logo {
    width: 28px;
    height: 28px;
    object-fit: contain;
  }
  .vr-brand-name {
    font-size: 18px;
    font-weight: 600;
    letter-spacing: 0.5px;
  }
}
.vr-main {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 24px 16px 80px;
}
.vr-card {
  width: 100%;
  max-width: 720px;
  background: #fff;
  border-radius: 12px;
  padding: 36px 40px 28px;
  box-shadow: 0 16px 48px rgba(15, 23, 42, 0.18);
}
.vr-title {
  margin: 0;
  text-align: center;
  font-size: 28px;
  font-weight: 700;
  color: #1f2937;
}
.vr-subtitle {
  margin: 8px 0 28px;
  text-align: center;
  font-size: 14px;
  color: #6b7280;
}
.vr-form {
  :deep(.el-form-item__label) {
    font-weight: 500;
    color: #374151;
    padding-bottom: 4px;
  }
  :deep(.el-input__wrapper) {
    border-radius: 6px;
  }
}
.vr-phone-row,
.vr-captcha-row {
  display: flex;
  width: 100%;
  gap: 10px;
  align-items: center;
  .el-input { flex: 1; }
}
.vr-sms-btn {
  flex-shrink: 0;
  min-width: 120px;
  background: #eef2f7 !important;
  border-color: #dbe3ee !important;
  color: #4b5563 !important;
}
.vr-captcha-img {
  height: 40px;
  width: auto;
  min-width: 100px;
  border-radius: 4px;
  cursor: pointer;
  flex-shrink: 0;
  background: #f3f4f6;
}
.vr-agree {
  margin-top: 4px;
  :deep(.el-form-item__content) { justify-content: flex-start; }
}
.vr-remark {
  width: 100%;
  padding: 8px 0 4px;
  color: #374151;
  font-size: 14px;
  font-weight: 600;
  border-left: 3px solid var(--vr-primary);
  padding-left: 12px;
}
.vr-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 8px;
}
.vr-btn-primary {
  min-width: 140px;
  background: var(--vr-primary);
  border-color: var(--vr-primary);
  &:hover {
    background: var(--vr-primary-dark);
    border-color: var(--vr-primary-dark);
  }
}
.vr-btn-reset { min-width: 140px; }
.vr-login-link {
  margin-top: 16px;
  text-align: center;
}
.vr-footer {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 16px;
  text-align: center;
  color: rgba(255, 255, 255, 0.85);
  font-size: 12px;
}
</style>
<style lang="scss">
/* TAC 挂载点需全局样式：固定居中遮罩，避免跑到页面左下角 */
#tac-captcha-box {
  display: none;
  position: fixed;
  inset: 0;
  z-index: 10000;
  align-items: center;
  justify-content: center;
  background: rgba(15, 23, 42, 0.45);
}
#tac-captcha-box.is-open {
  display: flex;
}
</style>
<style lang="scss" scoped>
.agreement-body {
  line-height: 1.6;
  max-height: 50vh;
  overflow: auto;
  text-align: left;
}
.link-type {
  color: var(--vr-primary);
  font-size: 13px;
}
@media (max-width: 768px) {
  .vr-card { padding: 28px 20px 20px; }
  .vr-title { font-size: 22px; }
  .vr-form :deep(.el-col) {
    max-width: 100%;
    flex: 0 0 100%;
  }
}
</style>`
}

/**
 * @param {object} registerConfig 后端 configJson
 */
export function buildVisitorRegisterSfcTemplate(registerConfig) {
  return [
    genTemplate(),
    genScript(registerConfig),
    genStyle()
  ].join('\n\n')
}
