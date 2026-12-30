<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ShieldCheck } from 'lucide-vue-next'
import { useUserStore } from '../stores/user'
import { getDashboard, getUserPage, updateUserStatus } from '../api/admin'

const router = useRouter()
const userStore = useUserStore()

// 后台统计数据
const dashboard = ref(null)

// 加载状态
const loading = ref(false)

// 错误提示
const errorMessage = ref('')

// 当前页用户列表
const users = ref([])

// 用户总数
const total = ref(0)

// 当前页码
const page = ref(1)

// 每页显示数量
const pageSize = 10

// 用户列表加载状态
const userLoading = ref(false)

// 用户列表错误提示
const userError = ref('')

// 用户名搜索关键词
const keyword = ref('')

// 账号状态筛选
const status = ref('')

// 保存已经提交的查询条件
const filters = ref({})

// 账号状态确认弹窗
const statusDialog = ref(null)

// 当前选中的用户
const selectedUser = ref(null)

// 状态修改中
const statusLoading = ref(false)

// 状态修改错误提示
const statusError = ref('')

// 获取后台统计数据
async function loadDashboard() {
  loading.value = true
  errorMessage.value = ''

  try {
    const result = await getDashboard()
    dashboard.value = result.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

// 分页查询用户列表
async function loadUsers(targetPage = page.value) {
  if (userLoading.value) return

  userLoading.value = true
  userError.value = ''

  try {
    const result = await getUserPage({
      page: targetPage,
      pageSize,
      ...filters.value
    })
    // 更新分页数据
    users.value = result.data.records
    total.value = result.data.total
    page.value = result.data.page
  } catch (error) {
    userError.value = error.message
  } finally {
    userLoading.value = false
  }
}

// 根据用户名和账号状态查询用户
function searchUsers() {
  filters.value = {
    keyword: keyword.value.trim() || undefined,
    status: status.value === '' ? undefined : status.value
  }

  // 搜索时从第一页开始
  page.value = 1
  loadUsers(1)
}

// 重置查询条件
function resetSearch() {
  keyword.value = ''
  status.value = ''

  searchUsers()
}

// 打开账号状态确认弹窗
function openStatusDialog(user) {
  selectedUser.value = user
  statusError.value = ''
  statusDialog.value.showModal()
}

// 确认修改用户账号状态
async function confirmStatusChange() {
  if (!selectedUser.value || statusLoading.value) return

  statusLoading.value = true
  statusError.value = ''

  try {
    const user = selectedUser.value

    // 正常账号改为禁用，禁用账号改为正常
    const newStatus = user.status === 1 ? 0 : 1

    await updateUserStatus(user.id, newStatus)

    // 关闭确认弹窗
    statusDialog.value.close()

    // 筛选状态下，当前页最后一条记录移除后返回上一页
    const targetPage =
      filters.value.status !== undefined && users.value.length === 1 && page.value > 1
        ? page.value - 1
        : page.value

    // 重新查询用户列表
    await loadUsers(targetPage)
  } catch (error) {
    statusError.value = error.message
  } finally {
    statusLoading.value = false
  }
}

// 管理员退出登录
async function handleLogout() {
  try {
    await userStore.logoutUser()
  } finally {
    router.replace('/login')
  }
}

// 页面加载时分别获取统计数据和用户列表
onMounted(() => {
  loadDashboard()
  loadUsers()
})
</script>

<template>
  <main class="wrap admin-page">
    <!-- 管理员顶部导航 -->
    <header class="bar">
      <h1>管理员后台</h1>

      <div class="admin-account">
        <span class="admin-role"><ShieldCheck :size="16" aria-hidden="true" />管理员</span>
        <span class="admin-username" :title="userStore.userInfo?.username">
          {{ userStore.userInfo?.username }}
        </span>
        <button type="button" class="link" @click="handleLogout">退出登录</button>
      </div>
    </header>

    <!-- 系统统计概览 -->
    <section class="admin-overview">
      <h2>系统概览</h2>

      <p v-if="loading">正在加载统计数据…</p>

      <div v-else-if="errorMessage">
        <p>{{ errorMessage }}</p>
        <button @click="loadDashboard">重新加载</button>
      </div>

      <div v-else-if="dashboard" class="admin-cards">
        <div class="admin-card">
          <span>普通用户总数</span>
          <strong>{{ dashboard.userCount }}</strong>
        </div>

        <div class="admin-card">
          <span>心情记录总数</span>
          <strong>{{ dashboard.diaryCount }}</strong>
        </div>
      </div>
    </section>

    <!-- 用户管理 -->
    <section class="admin-users">
      <h2>用户管理</h2>

      <!-- 用户搜索与筛选 -->
      <form class="admin-search" @submit.prevent="searchUsers">
        <input
          v-model="keyword"
          type="text"
          placeholder="搜索用户名"
          maxlength="50"
          :disabled="userLoading"
        />

        <select v-model="status" :disabled="userLoading">
          <option value="">全部状态</option>
          <option :value="1">正常</option>
          <option :value="0">已禁用</option>
        </select>

        <button type="submit" :disabled="userLoading">查询</button>

        <button type="button" :disabled="userLoading" @click="resetSearch">重置</button>
      </form>

      <p v-if="userLoading">正在加载用户列表…</p>

      <div v-else-if="userError">
        <p>{{ userError }}</p>
        <button @click="loadUsers()">重新加载</button>
      </div>

      <p v-else-if="users.length === 0">暂无用户数据</p>

      <div v-else class="admin-table-wrap">
        <table class="admin-table">
          <thead>
            <tr>
              <th>用户ID</th>
              <th>用户名</th>
              <th>昵称</th>
              <th>账号状态</th>
              <th>注册时间</th>
              <th>操作</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="user in users" :key="user.id">
              <td>{{ user.id }}</td>
              <td>{{ user.username }}</td>
              <td>{{ user.nickname }}</td>

              <td>
                <span :class="user.status === 1 ? 'status-active' : 'status-disabled'">
                  {{ user.status === 1 ? '正常' : '已禁用' }}
                </span>
              </td>

              <td>
                {{ user.createTime?.replace('T', ' ').slice(0, 19) }}
              </td>
              <td>
                <button :class="{ danger: user.status === 1 }" @click="openStatusDialog(user)">
                  {{ user.status === 1 ? '禁用' : '启用' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 分页操作 -->
      <div v-if="total > 0" class="admin-pagination">
        <span>共 {{ total }} 名用户</span>

        <button :disabled="page <= 1 || userLoading" @click="loadUsers(page - 1)">上一页</button>

        <span> 第 {{ page }} / {{ Math.ceil(total / pageSize) }} 页 </span>

        <button :disabled="page * pageSize >= total || userLoading" @click="loadUsers(page + 1)">
          下一页
        </button>
      </div>
    </section>

    <!-- 账号状态修改确认弹窗 -->
    <dialog
      ref="statusDialog"
      class="admin-confirm"
      @cancel="statusLoading && $event.preventDefault()"
    >
      <template v-if="selectedUser">
        <h2>
          {{ selectedUser.status === 1 ? '禁用账号' : '启用账号' }}
        </h2>

        <p>
          确定要{{ selectedUser.status === 1 ? '禁用' : '启用' }} 用户「{{
            selectedUser.username
          }}」吗？
        </p>

        <p v-if="selectedUser.status === 1">禁用后，该用户将无法登录，已有登录凭证也将失效。</p>

        <p v-if="statusError" role="alert">
          {{ statusError }}
        </p>

        <div class="buttons">
          <button :disabled="statusLoading" @click="statusDialog.close()">取消</button>

          <button
            class="confirm"
            :class="{ danger: selectedUser.status === 1 }"
            :disabled="statusLoading"
            @click="confirmStatusChange"
          >
            {{ statusLoading ? '处理中…' : '确认' }}
          </button>
        </div>
      </template>
    </dialog>
  </main>
</template>
