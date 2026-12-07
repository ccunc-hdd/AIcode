import axios from 'axios'
import { ElNotification, ElMessageBox, ElMessage, ElLoading } from 'element-plus'
import { getToken, setToken, getRefreshToken, setRefreshToken, removeToken, removeRefreshToken } from '@/utils/auth'
import { refreshToken as refreshTokenApi } from '@/api/login'
import errorCode from '@/utils/errorCode'
import { tansParams, blobValidate } from '@/utils/huidiandian'
import cache from '@/plugins/cache'
import { saveAs } from 'file-saver'
import useUserStore from '@/store/modules/user'
import usePermissionStore from '@/store/modules/permission'
import { showWarningOnce, showAppAccessDeniedDialog } from '@/utils/messageOnce'

let downloadLoadingInstance
// 是否显示重新登录
export let isRelogin = { show: false }

// 是否正在刷新的标记
let isRefreshing = false
// 重试队列，每一项将是一个待执行的函数
let requests = []

// Token 刷新成功后的事件总线，供页面组件监听并重新初始化数据
export const tokenRefreshEvent = {
  _listeners: [],
  on(fn) { this._listeners.push(fn) },
  off(fn) { this._listeners = this._listeners.filter(l => l !== fn) },
  emit() { this._listeners.forEach(fn => fn()) }
}

axios.defaults.headers['Content-Type'] = 'application/json;charset=utf-8'
// 创建axios实例
const service = axios.create({
  // axios中请求配置有baseURL选项，表示请求URL公共部分
  baseURL: import.meta.env.VITE_APP_BASE_API ? (location.origin + import.meta.env.VITE_APP_BASE_API) : location.origin,
  // 超时
  timeout: 300000
})

// request拦截器
service.interceptors.request.use(config => {
  // 是否需要设置 token
  const isToken = (config.headers || {}).isToken === false
  // 是否需要防止数据重复提交
  const isRepeatSubmit = (config.headers || {}).repeatSubmit === false
  // 间隔时间(ms)，小于此时间视为重复提交
  const interval = (config.headers || {}).interval || 1000
  const userStore = useUserStore()
  // 优先从 Cookie 获取，若延迟则从 Store 获取最新值
  const token = getToken() || (userStore ? userStore.token : null)
  
  if (token && !isToken) {
    config.headers['Authorization'] = 'Bearer ' + token
  }

  // 注入微应用或主应用环境标识
  // 调用方若已显式指定 X-App-Id（如登录接口按 appKey 传入），不得用 sessionStorage/_MAIN_ 覆盖
  // getInfo 也必须带上：子应用 permissions 需在子库查询
  const existingAppId = (typeof config.headers.get === 'function'
    ? config.headers.get('X-App-Id')
    : null) || config.headers['X-App-Id'] || config.headers['x-app-id']
  if (!existingAppId) {
    const appId = sessionStorage.getItem('App-Id')
    config.headers['X-App-Id'] = appId ? appId : '_MAIN_'
  }

  // get请求映射params参数
  if (config.method === 'get' && config.params) {
    let url = config.url + '?' + tansParams(config.params)
    url = url.slice(0, -1)
    config.params = {}
    config.url = url
  }
  // 数据服务只读查询或显式声明 repeatSubmit: false 的请求，不进行防重复提交拦截
  const isDataService = config.url && (config.url.includes('/api/lc/data-service/') || config.url.includes('/dataService/'))
  if (!isRepeatSubmit && !isDataService && (config.method === 'post' || config.method === 'put')) {
    const requestObj = {
      url: config.url,
      data: typeof config.data === 'object' ? JSON.stringify(config.data) : config.data,
      time: new Date().getTime()
    }
    const requestSize = Object.keys(JSON.stringify(requestObj)).length // 请求数据大小
    const limitSize = 5 * 1024 * 1024 // 限制存放数据5M
    if (requestSize >= limitSize) {
      console.warn(`[${config.url}]: ` + '请求数据大小超出允许的5M限制，无法进行防重复提交验证。')
      return config
    }
    const sessionObj = cache.session.getJSON('sessionObj')
    if (sessionObj === undefined || sessionObj === null || sessionObj === '') {
      cache.session.setJSON('sessionObj', requestObj)
    } else {
      const s_url = sessionObj.url                // 请求地址
      const s_data = sessionObj.data              // 请求数据
      const s_time = sessionObj.time              // 请求时间
      if (s_data === requestObj.data && requestObj.time - s_time < interval && s_url === requestObj.url) {
        const message = '数据正在处理，请勿重复提交'
        console.warn(`[${s_url}]: ` + message)
        return Promise.reject(new Error(message))
      } else {
        cache.session.setJSON('sessionObj', requestObj)
      }
    }
  }
  return config
}, error => {
  // console.log(error)
  Promise.reject(error)
})

function applyNewAccessTokenFromResponse(res) {
  const newAccessToken = res.headers?.['x-new-access-token']
  if (!newAccessToken) {
    return
  }
  setToken(newAccessToken)
  const userStore = useUserStore()
  if (userStore) {
    userStore.token = newAccessToken
  }
}

// 响应拦截器
service.interceptors.response.use(res => {
  applyNewAccessTokenFromResponse(res)
  // 未设置状态码则默认成功状态
  const code = res.data.code || 200
  // 获取错误信息
  const msg = errorCode[code] || res.data.msg || errorCode['default']
  // 二进制数据则直接返回
  if (res.request.responseType === 'blob' || res.request.responseType === 'arraybuffer') {
    return res.data
  }
  if (code === 401) {
    const permissionStore = usePermissionStore()
    const userStore = useUserStore()

    if (permissionStore.terminalType === 'portal') {
      // Portal 模式：仅在原本有 token（已登录）时才需要清理登出，否则是门户匿名访问的正常情况，静默忽略
      if (getToken()) {
        userStore.logOut().then(() => {
          const appId = sessionStorage.getItem('App-Id')
          if (appId) {
            location.href = `/app/${appId}/login`
          } else {
            location.href = '/login'
          }
        })
      }
      return Promise.reject('无效的会话，请重新登录。')
    }

    // 如果是退出登录接口，直接返回，避免触发后续刷新逻辑或弹窗
    if (res.config.url.includes('/logout')) {
      return Promise.reject('无效的会话，请重新登录。')
    }

    if (!isRefreshing) {
      isRefreshing = true
      const rToken = getRefreshToken()
      if (rToken) {
        // 保存原始请求配置
        const config = res.config
        // 带重试的刷新逻辑：网络抖动可能导致单次请求失败，重试 2 次（共 3 次尝试）
        let retryCount = 0
        const maxRetries = 2
        const doRefresh = () => {
          return refreshTokenApi(rToken).then(refreshRes => {
            if (refreshRes.code === 200) {
              const { access_token, refresh_token } = refreshRes.data
              setToken(access_token)
              setRefreshToken(refresh_token)
              userStore.token = access_token
              config.headers['Authorization'] = 'Bearer ' + access_token

              // 刷新成功，执行队列中的请求
              requests.forEach(cb => cb(access_token, null))
              requests = []

              // 通知所有监听者（如页面组件），Token 已刷新，可重新初始化
              tokenRefreshEvent.emit()

              // 重试原始失败的请求
              return service(config)
            } else {
              // 刷新失败（非网络错误，refresh token 无效），直接登出，不重试
              requests.forEach(cb => cb(null, new Error('刷新令牌失败')))
              requests = []
              return handleLogOut(userStore)
            }
          }).catch(err => {
            // 仅对网络错误（无 response）进行重试，避免对后端明确拒绝的 token 重复重试
            // axios 网络错误特征：err.isAxiosError === true 且 err.response === undefined
            const isNetworkError = err.isAxiosError && !err.response
            if (isNetworkError && retryCount < maxRetries) {
              retryCount++
              console.warn(`Token 刷新网络异常，正在进行第 ${retryCount} 次重试...`, err.message)
              return new Promise(resolve => setTimeout(resolve, 1000 * retryCount)).then(doRefresh)
            }
            // 所有重试均失败 或 后端明确拒绝
            requests.forEach(cb => cb(null, err))
            requests = []
            return handleLogOut(userStore)
          })
        }
        return doRefresh().finally(() => {
          isRefreshing = false
        })
      } else {
        return handleLogOut(userStore)
      }
    } else {
      // 防止刷新令牌本身的 401 被加入队列导致死锁
      if (res.config.url.includes('/auth/refresh')) {
        return Promise.reject('刷新令牌失效，请重新登录。')
      }
      // 正在刷新中，将请求存入队列
      return new Promise((resolve, reject) => {
        requests.push((token, err) => {
          if (err) {
            reject(err)
            return
          }
          res.config.headers['Authorization'] = 'Bearer ' + token
          resolve(service(res.config))
        })
      })
    }
  } else if (code === 500) {
    const ignoreGlobalError = res.config.headers?.ignoreGlobalError || res.config.headers?.ignoreglobalerror
    if (!ignoreGlobalError) {
      ElMessage({ message: msg, type: 'error' })
    }
    return Promise.reject(new Error(msg))
  } else if (code === 601) {
    // 子应用误入主应用：弹可选操作，避免仅 toast 且不跳转
    if (!showAppAccessDeniedDialog(msg)) {
      showWarningOnce(`warn-${msg}`, msg)
    }
    return Promise.reject(new Error(msg))
  } else if (code !== 200) {
    const ignoreGlobalError = res.config.headers?.ignoreGlobalError || res.config.headers?.ignoreglobalerror
    if (!ignoreGlobalError) {
      ElNotification.error({ title: msg })
    }
    return Promise.reject('error')
  } else {
    return Promise.resolve(res.data)
  }
},
  error => {
    // console.log('err' + error)
    let { message } = error
    if (message == "Network Error") {
      message = "后端接口连接异常"
    } else if (message.includes("timeout")) {
      message = "系统接口请求超时"
    } else if (message.includes("Request failed with status code")) {
      message = "系统接口" + message.slice(-3) + "异常"
    }
    ElMessage({ message: message, type: 'error', duration: 5 * 1000 })
    return Promise.reject(error)
  }
)

function handleLogOut(userStore) {
  const permissionStore = usePermissionStore()
  
  // 立即清除本地 Token，防止因 Token 残留导致路由守卫无限死循环跳转
  removeToken()
  removeRefreshToken()
  if (userStore) {
    userStore.token = ''
  }

  if (!isRelogin.show) {
    isRelogin.show = true
    ElMessageBox.confirm('登录状态已过期，您可以继续留在该页面，或者重新登录', '系统提示', {
      confirmButtonText: '重新登录',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      isRelogin.show = false
      userStore.logOut().then((appId) => {
        if (permissionStore.terminalType === 'portal') {
          location.reload()
        } else {
          if (appId) {
            location.href = `/app/${appId}/login`
          } else {
            location.href = '/login'
          }
        }
      })
    }).catch(() => {
      isRelogin.show = false
    })
  }
  return Promise.reject('无效的会话，或者会话已过期，请重新登录。')
}

// 通用下载方法
export function download(url, params, filename, config) {
  downloadLoadingInstance = ElLoading.service({ text: "正在下载数据，请稍候", background: "rgba(0, 0, 0, 0.7)", })
  const method = ((config && config.method) || 'post').toLowerCase()
  const baseOptions = {
    url,
    method,
    responseType: 'blob',
    ...config
  }
  const requestConfig = method === 'get' ? {
    ...baseOptions,
    params: { ...params, ...(baseOptions.params || {}) }
  } : {
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    transformRequest: [(params) => { return tansParams(params) }],
    ...baseOptions,
    data: params
  }
  return service.request(requestConfig).then(async (data) => {
    const isBlob = blobValidate(data)
    if (isBlob) {
      const blob = new Blob([data])
      saveAs(blob, filename)
    } else {
      const resText = await data.text()
      const rspObj = JSON.parse(resText)
      const errMsg = errorCode[rspObj.code] || rspObj.msg || errorCode['default']
      ElMessage.error(errMsg)
    }
    downloadLoadingInstance.close()
  }).catch((r) => {
    // console.error(r)
    ElMessage.error('下载文件出现错误，请联系管理员！')
    downloadLoadingInstance.close()
  })
}

export default service
