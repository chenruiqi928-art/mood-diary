import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, logout } from '../api/auth'
import { getProfile, updateNickname } from '../api/user'
// 浏览器会话存储的键名
const STORAGE_KEY = 'mood_user'

// 恢复当前会话中的登录信息
function loadUser() {
  try {
    const data = sessionStorage.getItem(STORAGE_KEY)
    return data ? JSON.parse(data) : null
  } catch {
    return null
  }
}

// 定义用户状态管理
export const useUserStore = defineStore('user', () => {

  // 当前用户信息
  const userInfo = ref(loadUser())

  // 获取 Token
  const token = computed(() => userInfo.value?.token || '')

  // 判断本地是否存在登录凭证
  const isLoggedIn = computed(() => !!token.value)

  // 判断是否为管理员
  const isAdmin = computed(() => userInfo.value?.role === 'ADMIN')

    // 用户登录
  async function loginUser(data) {

    // 调用后端登录接口
    const result = await login(data)

    // 保存用户信息到当前浏览器会话
    sessionStorage.setItem(
      STORAGE_KEY,
      JSON.stringify(result.data)
    )

    // 更新 Pinia 中的用户信息
    userInfo.value = result.data
  }

    // 清除本地登录信息
  function clearUser() {

    userInfo.value = null

    sessionStorage.removeItem(STORAGE_KEY)
  }

    // 用户退出登录
  async function logoutUser() {
    try {

      // 通知后端撤销当前 Token
      if (token.value) {
        await logout(token.value)
      }

    } finally {

      // 即使后端请求失败，也清除本地登录状态
      clearUser()
    }
  }

  // 同步用户资料，同时保留原有登录信息
  function saveProfile(profile) {

    if (!userInfo.value) return

    const updatedUser = {
      ...userInfo.value,
      username: profile.username,
      nickname: profile.nickname
    }

    // 更新浏览器会话存储
    sessionStorage.setItem(
      STORAGE_KEY,
      JSON.stringify(updatedUser)
    )

    // 更新Pinia响应式状态
    userInfo.value = updatedUser
  }

  // 获取最新个人资料
  async function loadProfile() {

    const currentToken = token.value

    const result = await getProfile()

    // 防止切换账号后旧请求覆盖新用户信息
    if (currentToken !== token.value) return

    saveProfile(result.data)
  }

  // 修改昵称并同步用户状态
  async function changeNickname(nickname) {

    const currentToken = token.value

    const result = await updateNickname(nickname)

    if (currentToken !== token.value) return

    saveProfile(result.data)
  }

    // 对外提供状态和操作方法
  return {
    userInfo,
    token,
    isLoggedIn,
    isAdmin,
    loginUser,
    logoutUser,
    clearUser,
    loadProfile,
    changeNickname
  }

})