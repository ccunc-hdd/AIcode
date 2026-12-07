<template>
  <div class="visitor-register-page">
    <header class="vr-header">
      <div class="vr-brand">
        <img :src="logoUrl" class="vr-logo" alt="logo" />
        <span class="vr-brand-name">{{ systemTitle }}</span>
      </div>
    </header>

    <main class="vr-main">
      <div v-if="ready" class="vr-card">
        <h1 class="vr-title">{{ config.configName || '用户注册' }}</h1>
        <p class="vr-subtitle">欢迎注册{{ systemTitle }}</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="vr-form" require-asterisk-position="left">
          <el-row :gutter="16">
            <el-col v-for="field in formFields" :key="field.key" :span="fieldSpan(field)">
              <el-form-item :label="field.label || field.key" :prop="field.key">
                <template v-if="field.userField === 'phonenumber' && config.smsEnabled === '1'">
                  <div class="vr-phone-row">
                    <el-input
                      v-model="form[field.key]"
                      size="large"
                      :placeholder="'请输入' + (field.label || '手机号')"
                      maxlength="11"
                      @keyup.enter="handleRegister"
                    />
                    <el-button
                      class="vr-sms-btn"
                      size="large"
                      :disabled="smsCountdown > 0 || smsSending"
                      @click="handleSendSms"
                    >
                      {{ smsCountdown > 0 ? `${smsCountdown}s` : '获取验证码' }}
                    </el-button>
                  </div>
                </template>
                <el-input
                  v-else
                  v-model="form[field.key]"
                  size="large"
                  :type="field.component === 'password' ? 'password' : 'text'"
                  :placeholder="'请输入' + (field.label || field.key)"
                  :show-password="field.component === 'password'"
                  @keyup.enter="handleRegister"
                />
              </el-form-item>
            </el-col>

            <el-col v-if="config.smsEnabled === '1'" :span="12">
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

            <el-col v-if="config.captchaEnabled === '1'" :span="12">
              <el-form-item label="图形验证码" prop="code">
                <div class="vr-captcha-row">
                  <el-input
                    v-model="form.code"
                    size="large"
                    placeholder="请输入图形验证码"
                    @keyup.enter="handleRegister"
                  />
                  <img :src="codeUrl" class="vr-captcha-img" title="点击刷新" @click="getCode" />
                </div>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item v-if="hasAgreement(config.agreementText)" prop="agree" class="vr-agree">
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

      <div v-else-if="errorMsg" class="vr-card error-box">
        <el-empty :description="errorMsg" />
        <div style="text-align:center;margin-top:12px;">
          <router-link class="link-type" :to="loginPath">返回登录</router-link>
        </div>
      </div>
    </main>

    <footer class="vr-footer">
      <span>{{ footerContent }}</span>
    </footer>

    <el-dialog v-model="showAgreement" title="用户注册协议" width="640px" append-to-body>
      <div class="agreement-body editor-content-view" v-html="config.agreementText"></div>
    </el-dialog>

    <!-- 天爱滑块挂载点 -->
    <div id="tac-captcha-box"></div>
  </div>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCodeImg } from '@/api/login'
import { getConfigKey } from '@/api/system/config'
import { getPublicRegisterConfig, submitPublicRegister, sendPublicRegisterSms } from '@/api/system/visitorRegister'
import defaultSettings from '@/settings'

const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()
const footerContent = computed(() => `© ${new Date().getFullYear()} ${systemTitle.value} 版权所有`)

const pageCode = computed(() => route.params.pageCode)
const loginPath = computed(() => {
  let appKey = route.params.appKey
  if (!appKey) {
    const m = route.path && route.path.match(/^\/app\/([^/]+)/)
    if (m) appKey = m[1]
  }
  if (!appKey) {
    appKey = sessionStorage.getItem('App-Id')
  }
  if (appKey && appKey !== '_MAIN_') {
    return `/app/${appKey}/login`
  }
  return '/login'
})

const ready = ref(false)
const loading = ref(false)
const errorMsg = ref('')
const codeUrl = ref('')
const showAgreement = ref(false)
const config = ref({})
const formFields = ref([])
const form = ref({ code: '', uuid: '', smsCode: '', agree: false })
const rules = ref({})
const smsCountdown = ref(0)
const smsSending = ref(false)
const systemTitle = ref(defaultSettings.title || '系统')
const logoUrl = ref('/logo.svg')
let smsTimer = null
let tacInstance = null
/** 滑块 gen 返回的 id，二次校验 token 即该 id */
let lastSliderCaptchaId = ''

const baseApi = import.meta.env.VITE_APP_BASE_API || ''

function fieldSpan(field) {
  if (!field) return 12
  const t = field.componentType || field.component || ''
  if (field.userField === 'userName' || field.key === 'username') return 24
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return 24
  if (field.relate && String(field.relate).trim()) return 24
  const FULL_ROW = [
    'textarea', 'upload', 'upload-file', 'file', 'image-upload', 'image', 'upload-image', 'audio', 'video',
    'editor', 'code-editor', 'transfer', 'map', 'remark',
    'input-relate', 'relate-dept', 'relate-user', 'related'
  ]
  if (field.fullWidth || FULL_ROW.includes(t)) return 24
  if (field.span != null && field.span !== '') {
    const n = Number(field.span)
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n))
  }
  return 12
}

function hasAgreement(html) {
  if (!html) return false
  return String(html).replace(/<[^>]+>/g, '').replace(/&nbsp;/g, ' ').trim().length > 0
}

function phoneFieldKey() {
  const field = formFields.value.find(f => f.userField === 'phonenumber')
  return field?.key || 'phonenumber'
}

function isFieldRequired(f) {
  if (!f || f.componentType === 'remark') return false
  if (f.userField === 'userName' || f.userField === 'password' || f.userField === 'phonenumber') {
    return true
  }
  if (f.key === 'username' || f.key === 'password' || f.key === 'confirmPassword'
    || f.key === 'phonenumber' || f.key === 'phone') {
    return true
  }
  return f.required === true || f.required === 1 || f.required === '1'
}

function buildRules(fields, cfg) {
  const r = {}
  fields.forEach(f => {
    const list = []
    if (isFieldRequired(f)) {
      list.push({ required: true, message: `请输入${f.label || f.key}`, trigger: 'blur' })
    }
    if (f.userField === 'password' || f.component === 'password') {
      list.push({ min: 5, max: 20, message: '密码长度须在 5 到 20 之间', trigger: 'blur' })
    }
    if (f.userField === 'phonenumber') {
      list.push({ pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' })
    }
    r[f.key] = list
  })
  if (cfg.smsEnabled === '1') {
    r.smsCode = [{ required: true, message: '请输入手机验证码', trigger: 'blur' }]
  }
  if (cfg.captchaEnabled === '1') {
    r.code = [{ required: true, message: '请输入图形验证码', trigger: 'change' }]
  }
  if (hasAgreement(cfg.agreementText)) {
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

function loadSystemMeta() {
  getConfigKey('sys.index.title').then(res => {
    if (res?.msg || res?.data) {
      systemTitle.value = res.msg || res.data || systemTitle.value
    }
  }).catch(() => {})
}

function loadConfig() {
  ready.value = false
  errorMsg.value = ''
  getPublicRegisterConfig(pageCode.value).then(res => {
    config.value = res.data || {}
    const mapping = typeof config.value.fieldMapping === 'string'
      ? JSON.parse(config.value.fieldMapping || '{}')
      : (config.value.fieldMapping || {})
    const fields = (mapping.formFields || []).filter(f => f.showOnForm !== false)
    let finalFields = fields
    if (!finalFields.length) {
      const seen = new Set()
      finalFields = []
      ;(mapping.mappings || []).forEach(m => {
        if (!m.formKey || seen.has(m.formKey) || m.writeOnRegister === false) return
        seen.add(m.formKey)
        finalFields.push({
          key: m.formKey,
          label: m.label || m.formKey,
          component: m.userField === 'password' ? 'password' : 'input',
          componentType: m.componentType || null,
          userField: m.userField,
          required: m.isRequired === 1 || m.isRequired === '1' || m.isRequired === true
            || m.userField === 'userName' || m.userField === 'password' || m.userField === 'phonenumber'
            || m.formKey === 'confirmPassword' || m.formKey === 'username' || m.formKey === 'password',
          showOnForm: true
        })
      })
    } else {
      const mapByKey = {}
      ;(mapping.mappings || []).forEach(m => {
        if (m.formKey) mapByKey[m.formKey] = m
      })
      finalFields = finalFields.map(f => ({
        ...f,
        userField: mapByKey[f.key]?.userField || f.userField,
        component: f.component || (mapByKey[f.key]?.userField === 'password' ? 'password' : 'input')
      }))
    }
    formFields.value = finalFields
    const model = { code: '', uuid: '', smsCode: '', agree: false }
    finalFields.forEach(f => { model[f.key] = '' })
    form.value = model
    rules.value = buildRules(finalFields, config.value)
    ready.value = true
    if (config.value.captchaEnabled === '1') {
      getCode()
    }
  }).catch(e => {
    errorMsg.value = e?.message || e?.msg || '注册页面不可用'
  })
}

function getCode() {
  getCodeImg().then(res => {
    codeUrl.value = 'data:image/gif;base64,' + res.img
    form.value.uuid = res.uuid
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
  sendPublicRegisterSms(pageCode.value, { phone, captchaToken }).then(() => {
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
    requestCaptchaDataUrl: `${baseApi}/captcha/gen?type=SLIDER`,
    validCaptchaUrl: `${baseApi}/captcha/check`,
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
  if (!/^1\d{10}$/.test(phone)) {
    ElMessage.warning('请先填写正确的手机号')
    return
  }
  openSliderCaptcha()
}

function handleReset() {
  formFields.value.forEach(f => { form.value[f.key] = '' })
  form.value.code = ''
  form.value.smsCode = ''
  form.value.agree = false
  if (config.value.captchaEnabled === '1') getCode()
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
    formFields.value.forEach(f => {
      payload.form[f.key] = form.value[f.key]
    })
    submitPublicRegister(pageCode.value, payload).then(() => {
      loading.value = false
      const tip = config.value.needAudit === '1'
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
      if (config.value.captchaEnabled === '1') getCode()
    })
  })
}

onBeforeUnmount(() => {
  if (smsTimer) clearInterval(smsTimer)
  destroyTac()
})

watch(pageCode, () => loadConfig(), { immediate: true })
onMounted(() => loadSystemMeta())
</script>

<style lang="scss" scoped>
.visitor-register-page {
  --vr-primary: #3b82f6;
  --vr-primary-dark: #2563eb;
  min-height: 100%;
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
  .el-input {
    flex: 1;
  }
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
  border-radius: 4px;
  cursor: pointer;
  flex-shrink: 0;
}

.vr-agree {
  margin-top: 4px;
  :deep(.el-form-item__content) {
    justify-content: flex-start;
  }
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

.vr-btn-reset {
  min-width: 140px;
}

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
.error-box {
  padding: 48px 24px;
}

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
  .vr-card {
    padding: 28px 20px 20px;
  }
  .vr-title {
    font-size: 22px;
  }
  .vr-form :deep(.el-col) {
    max-width: 100%;
    flex: 0 0 100%;
  }
}
</style>
