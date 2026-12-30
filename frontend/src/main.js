import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'

import './style.css'
import './styles/auth.css'

import { useUserStore } from './stores/user'
import { setupAuthInterceptors } from './utils/request'

// 创建 Vue 应用
const app = createApp(App)

// 创建 Pinia 实例
const pinia = createPinia()

// 注册 Pinia
app.use(pinia)

// 获取用户状态管理实例
const userStore = useUserStore()

// 注册身份认证拦截器
setupAuthInterceptors(userStore, router)

// 注册 Vue Router
app.use(router)

// 挂载应用
app.mount('#app')
