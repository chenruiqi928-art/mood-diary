import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

import HomeView from '../views/HomeView.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import AdminView from '../views/AdminView.vue'

// 路由配置
const routes = [
  // 系统首页
  {
    path: '/',
    name: 'home',
    component: HomeView,
    meta: {
      requiresAuth: true
    }
  },

  // 登录页面
  {
    path: '/login',
    name: 'login',
    component: LoginView
  },

  // 注册页面
  {
    path: '/register',
    name: 'register',
    component: RegisterView
  },

  // 管理员后台
  {
    path: '/admin/users',
    name: 'admin',
    component: AdminView,
    meta: {
      requiresAuth: true,
      requiresAdmin: true
    }
  },

  // 未匹配到的地址返回首页
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

// 创建路由实例
const router = createRouter({
  history: createWebHistory(),
  routes
})

// 全局前置路由守卫
router.beforeEach((to) => {
  const userStore = useUserStore()

  // 未登录用户访问受保护页面，跳转登录页
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return '/login'
  }

  // 普通用户禁止访问管理员后台
  if (to.meta.requiresAdmin && !userStore.isAdmin) {
    return '/'
  }

  // 管理员没有私人日记权限，直接访问首页时也应进入后台。
  if (to.name === 'home' && userStore.isAdmin) {
    return { name: 'admin', replace: true }
  }

  // 已登录用户访问登录或注册页面
  if (userStore.isLoggedIn && (to.path === '/login' || to.path === '/register')) {
    return userStore.isAdmin ? '/admin/users' : '/'
  }

  // 允许访问
  return true
})

// 导出路由
export default router
