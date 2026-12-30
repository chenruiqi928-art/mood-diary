<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'
import { Sunrise } from 'lucide-vue-next'

// 获取路由实例
const router = useRouter()

// 获取当前路由参数
const route = useRoute()

// 获取用户状态管理实例
const userStore = useUserStore()

// 登录表单
const username = ref('')
const password = ref('')

// 加载状态
const loading = ref(false)

// 错误提示
const errorMessage = ref(route.query.expired === 'true' ? '登录已失效，请重新登录' : '')

// 处理用户登录
async function handleLogin() {
  // 防止重复提交
  if (loading.value) {
    return
  }

  // 清空上一次的错误提示
  errorMessage.value = ''

  // 校验用户名
  if (!username.value.trim()) {
    errorMessage.value = '请输入用户名'
    return
  }

  // 校验密码
  if (!password.value.trim()) {
    errorMessage.value = '请输入密码'
    return
  }

  loading.value = true

  try {
    // 调用 Pinia 中的登录方法
    await userStore.loginUser({
      username: username.value.trim(),
      password: password.value
    })

    // 根据用户角色跳转页面
    if (userStore.isAdmin) {
      await router.replace('/admin/users')
    } else {
      await router.replace('/')
    }
  } catch (error) {
    // 显示后端返回的错误信息
    errorMessage.value = error.message || '登录失败，请稍后重试'
  } finally {
    // 恢复登录按钮
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <!-- 左侧摄影背景 -->
    <div class="auth-cover"></div>

    <!-- 右侧登录区域 -->
    <div class="auth-panel">
      <div class="auth-content">
        <!-- 系统名称 -->
        <div class="auth-brand">
          <Sunrise :size="34" />
          <span>心晴日记</span>
        </div>

        <h1>欢迎回来</h1>

        <p class="auth-description">登录你的账号，继续记录生活。</p>

        <!-- 注册成功提示 -->
        <p v-if="route.query.registered === 'true'" class="auth-success">
          注册成功，请登录你的账号。
        </p>

        <!-- 登录表单 -->
        <form @submit.prevent="handleLogin">
          <div class="form-group">
            <label for="username">用户名</label>

            <input
              id="username"
              v-model="username"
              type="text"
              placeholder="请输入用户名"
              autocomplete="username"
              maxlength="20"
            />
          </div>

          <div class="form-group">
            <label for="password">密码</label>

            <input
              id="password"
              v-model="password"
              type="password"
              placeholder="请输入密码"
              autocomplete="current-password"
              maxlength="64"
            />
          </div>

          <!-- 错误提示 -->
          <p v-if="errorMessage" class="auth-error" role="alert">
            {{ errorMessage }}
          </p>

          <!-- 登录按钮 -->
          <button type="submit" class="auth-button" :disabled="loading">
            {{ loading ? '登录中...' : '登录' }}
          </button>
        </form>

        <p class="auth-role-hint">登录后将根据账号身份自动进入日记首页或管理员后台。</p>

        <!-- 注册入口 -->
        <p class="auth-switch">
          还没有账号？
          <RouterLink to="/register">立即注册</RouterLink>
        </p>
      </div>
    </div>
  </main>
</template>
