<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../api/auth'
import { Sunrise } from 'lucide-vue-next'

// 获取路由实例
const router = useRouter()

// 注册表单数据
const username = ref('')
const nickname = ref('')
const password = ref('')
const confirmPassword = ref('')

// 加载状态与错误提示
const loading = ref(false)
const errorMessage = ref('')

// 表单校验
function validateForm() {

  const name = username.value.trim()
  const nick = nickname.value.trim()

  // 校验用户名
  if (!name) {
    return '请输入用户名'
  }

  if (name.length < 4 || name.length > 20) {
    return '用户名长度必须为4到20位'
  }

  // 校验昵称
  if (!nick) {
    return '请输入昵称'
  }

  if (nick.length > 20) {
    return '昵称不能超过20个字符'
  }

  // 校验密码
  if (!password.value.trim()) {
    return '请输入密码'
  }

  if (password.value.length < 8 || password.value.length > 64) {
    return '密码长度必须为8到64位'
  }

  // 校验确认密码
  if (!confirmPassword.value) {
    return '请再次输入密码'
  }

  if (password.value !== confirmPassword.value) {
    return '两次输入的密码不一致'
  }

  // 校验通过
  return ''
}

// 处理注册
async function handleRegister() {

  // 防止重复提交
  if (loading.value) {
    return
  }

  // 执行表单校验
  errorMessage.value = validateForm()

  if (errorMessage.value) {
    return
  }

  loading.value = true

  try {

    // 调用注册接口
    await register({
      username: username.value.trim(),
      nickname: nickname.value.trim(),
      password: password.value
    })

    // 注册成功后跳转登录页
    await router.replace({
      path: '/login',
      query: {
        registered: 'true'
      }
    })

  } catch (error) {

    errorMessage.value = error.message || '注册失败，请稍后重试'

  } finally {

    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">

    <!-- 左侧摄影背景 -->
    <div class="auth-cover"></div>

    <!-- 右侧注册区域 -->
    <div class="auth-panel">

      <div class="auth-content">

        <!-- 系统名称 -->
        <div class="auth-brand">
          <Sunrise :size="34" />
          <span>心晴日记</span>
        </div>

        <h1>创建账号</h1>

        <p class="auth-description">
          从今天开始，记录自己的心情。
        </p>

        <!-- 注册表单 -->
        <form @submit.prevent="handleRegister">

          <!-- 用户名 -->
          <div class="form-group">
            <label for="username">用户名</label>

            <input
              id="username"
              v-model="username"
              type="text"
              placeholder="请输入4～20位用户名"
              autocomplete="username"
              maxlength="20"
            />
          </div>

          <!-- 昵称 -->
          <div class="form-group">
            <label for="nickname">昵称</label>

            <input
              id="nickname"
              v-model="nickname"
              type="text"
              placeholder="请输入昵称"
              autocomplete="nickname"
              maxlength="20"
            />
          </div>

          <!-- 密码 -->
          <div class="form-group">
            <label for="password">密码</label>

            <input
              id="password"
              v-model="password"
              type="password"
              placeholder="请输入8～64位密码"
              autocomplete="new-password"
              maxlength="64"
            />
          </div>

          <!-- 确认密码 -->
          <div class="form-group">
            <label for="confirmPassword">确认密码</label>

            <input
              id="confirmPassword"
              v-model="confirmPassword"
              type="password"
              placeholder="请再次输入密码"
              autocomplete="new-password"
              maxlength="64"
            />
          </div>

          <!-- 错误提示 -->
          <p v-if="errorMessage" class="auth-error" role="alert">
            {{ errorMessage }}
          </p>

          <!-- 注册按钮 -->
          <button
            type="submit"
            class="auth-button"
            :disabled="loading"
          >
            {{ loading ? '注册中...' : '注册' }}
          </button>

        </form>

        <!-- 登录入口 -->
        <p class="auth-switch">
          已有账号？
          <RouterLink to="/login">立即登录</RouterLink>
        </p>

      </div>

    </div>

  </main>
</template>

<style scoped>

/* 注册表单较长，适当缩小间距 */
.auth-brand {
  margin-bottom: 32px;
}

.auth-description {
  margin-bottom: 24px;
}

.auth-page .form-group {
  margin-bottom: 18px;
}

.auth-switch {
  margin-top: 20px;
}

</style>