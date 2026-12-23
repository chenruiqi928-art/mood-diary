import axios from 'axios'

// 创建统一的 Axios 请求实例
const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 不需要身份认证的公共接口
const publicApis = [
  '/auth/login',
  '/auth/register',
  '/tags'
]

// 配置身份认证拦截器
export function setupAuthInterceptors(userStore, router) {

  // 请求拦截器
  request.interceptors.request.use(config => {

    // 判断当前接口是否为公共接口
    const isPublic = publicApis.includes(config.url)

    // 为受保护的本项目接口自动携带 JWT
    if (
      !isPublic &&
      userStore.token &&
      config.url?.startsWith('/') &&
      !config.url.startsWith('//')
    ) {
      config.headers.Authorization =
        `Bearer ${userStore.token}`
    }

    return config
  })

  // 响应拦截器
  request.interceptors.response.use(

    // 请求成功
    response => {
      return response.data
    },

    // 请求失败
    error => {

      const status = error.response?.status

      const url = error.config?.url

      // 登录凭证失效
      if (
        status === 401 &&
        !publicApis.includes(url) &&
        url !== '/auth/logout'
      ) {

        // 清除本地登录状态
        userStore.clearUser()

        // 返回登录页面
        router.replace('/login')
      }

      // 统一获取错误提示
      const message = error.response?.data?.message
        || '请求失败，请检查网络或后端服务'

      error.message = message

      return Promise.reject(error)
    }
  )
}

// 导出请求实例
export default request