/**
 * API请求封装模块。
 */
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const service = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API || '/api',
  timeout: 15000,
})

// ===== 防止导航期间后台请求误触发登出 =====
let pendingLogout = null
let lastNavTime = 0 // 记录最后一次导航时间

export function markNavigation() {
  lastNavTime = Date.now()
  // 清除之前的待处理登出
  if (pendingLogout) {
    clearTimeout(pendingLogout)
    pendingLogout = null
  }
}

service.interceptors.request.use(
  config => {
    // 记录请求发起时间，用于区分「导航前已发出的旧请求」与「导航后新页面发出的请求」
    config._startTime = Date.now()
    const token = sessionStorage.getItem('ueas_access_token')
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    if (!config.headers['Content-Type']?.includes('multipart')) {
      config.headers['Content-Type'] = 'application/json; charset=UTF-8'
    }
    return config
  },
  error => Promise.reject(error)
)

service.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      if (res.code === 401) {
        handleLogout(response.config)
      } else {
        ElMessage.error(res.msg || '请求失败')
      }
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    return res
  },
  error => {
    const status = error.response?.status
    const code = error.response?.data?.code
    // AbortError = 被取消的请求，静默忽略
    if (error.name === 'AbortError' || axios.isCancel(error)) {
      return Promise.reject(error)
    }
    if (status === 401 || code === 401) {
      handleLogout(error.config)
    } else {
      const message = error.response?.data?.msg || error.message || '网络异常'
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

/**
 * 统一处理登出逻辑。
 *
 * <p>只有「导航发生前就已发出的旧请求」的 401 才被抑制，避免导航期间
 * 上一个页面残留的请求误触发登出；导航之后新页面自己发起的请求若返回 401，
 * 说明会话确实已失效（如超过 30 分钟无操作被冻结），应立即登出。
 *
 * @param {object} config - 触发 401 的请求配置（含 _startTime 发起时间）
 */
function handleLogout(config) {
  const requestTime = config?._startTime || 0
  // 请求发起早于最后一次导航 → 属于导航前的旧请求，静默忽略，不触发登出
  if (requestTime > 0 && requestTime < lastNavTime) {
    console.log('[req] 401 suppressed - pre-navigation request:', config?.url,
      (lastNavTime - requestTime) + 'ms before navigation')
    return
  }
  // 否则真正触发登出
  const url = config?.url || ''
  console.warn('[req] 401 triggered logout:', url)
  if (pendingLogout) clearTimeout(pendingLogout)
  pendingLogout = setTimeout(() => {
    const userStore = useUserStore()
    userStore.clearAuthState()
    window.location.href = '/login'
  }, 0)
}

export default service