import axios from 'axios'

// 创建统一的 Axios 请求实例
const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 不需要身份认证的公共接口
const publicApis = ['/auth/login', '/auth/register', '/tags']

// 保留后端明确返回的业务提示，代理错误页和内部异常不直接展示。
function requestMessage(error, expired) {
  const { status, data } = error.response ?? {}
  if (expired) return '登录已失效，请重新登录'
  if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT' || status === 504) {
    return '请求超时，请稍后重试'
  }
  if (status === 502 || status === 503) return '服务暂时不可用，请稍后重试'
  if (
    typeof data?.message === 'string' &&
    data.message.trim() &&
    (status < 500 || data.code === status)
  ) {
    return data.message
  }
  if (status === 401) return '登录失败，请检查用户名和密码'
  if (status === 403) return '当前账号无权执行此操作'
  if (status >= 500) return '服务器处理失败，请稍后重试'
  if (!error.response) return '网络连接异常，请检查网络后重试'
  return '请求失败，请检查输入后重试'
}

// 配置身份认证拦截器
export function setupAuthInterceptors(userStore, router) {
  // 请求拦截器
  request.interceptors.request.use((config) => {
    // 判断当前接口是否为公共接口
    const isPublic = publicApis.includes(config.url)

    // 为受保护的本项目接口自动携带 JWT
    if (
      !isPublic &&
      userStore.token &&
      config.url?.startsWith('/') &&
      !config.url.startsWith('//')
    ) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }

    return config
  })

  // 响应拦截器
  request.interceptors.response.use(
    // 请求成功
    (response) => {
      return response.data
    },

    // 请求失败
    (error) => {
      const status = error.response?.status

      const url = error.config?.url

      // 登录凭证失效
      // 旧请求可能在重新登录后才返回 401，只清除发起该请求时的会话。
      const expired = status === 401 && !publicApis.includes(url) && url !== '/auth/logout'
      if (
        expired &&
        userStore.token &&
        error.config.headers.Authorization === `Bearer ${userStore.token}`
      ) {
        // 清除本地登录状态
        userStore.clearUser()

        // 返回登录页面
        router.replace({ path: '/login', query: { expired: 'true' } })
      }

      // 统一获取错误提示
      error.message = requestMessage(error, expired)

      return Promise.reject(error)
    }
  )
}

// 导出请求实例
export default request
