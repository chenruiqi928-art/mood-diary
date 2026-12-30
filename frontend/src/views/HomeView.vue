<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useShanghaiToday } from '../utils/useShanghaiToday'
import { ChevronDown, ChevronRight, ChevronLeft, X, Sunrise, Star } from 'lucide-vue-next'
import { dayKey, clock, moods } from '../preview'
import DiaryForm from '../components/DiaryForm.vue'
import AiAnalysis from '../components/AiAnalysis.vue'
import MoodFace from '../components/MoodFace.vue'
import Trend from '../components/Trend.vue'
import { useUserStore } from '../stores/user'
import { useRouter } from 'vue-router'
import { getDiaryPage, getDiaryDetail, deleteDiary, updateDiaryFavorite } from '../api/diary'
import { getCalendar, getOverview, getTrend } from '../api/statistics'
import MoodDistribution from '../components/MoodDistribution.vue'
import FactorStatistics from '../components/FactorStatistics.vue'
import WeeklyReport from '../components/WeeklyReport.vue'
import MoodInsight from '../components/MoodInsight.vue'
import YearlyHeatmap from '../components/YearlyHeatmap.vue'
import { updatePassword } from '../api/user'

const nav = ['今日', '我的日记', '心情日历', '情绪统计']
const tab = ref(0)
// 情绪趋势数据
const trendData = ref([])

// 趋势加载状态
const trendLoading = ref(false)

// 趋势加载错误信息
const trendError = ref('')

// 趋势请求编号
let trendRequestId = 0

// 日记加载状态
const loading = ref(false)

// 日记查询失败提示
const loadError = ref('')

// 当前用户的日记总数
const total = ref(0)

// 本月平均心情评分
const monthAvg = ref('—')

// 首页最近5条日记
const recentDiaries = ref([])

// 首页统计请求编号
let overviewRequestId = 0

const today = useShanghaiToday()
const date = computed(() => new Date(today.value))
const monthName = computed(() =>
  date.value.toLocaleString('en', { month: 'long', timeZone: 'UTC' })
)
// 仅在进入新的一周时重新读取周报，避免每天都关闭历史弹窗。
const weekStart = computed(() => {
  const monday = new Date(today.value)
  monday.setUTCDate(monday.getUTCDate() - ((monday.getUTCDay() + 6) % 7))
  return monday.toISOString().slice(0, 10)
})
// 获取用户状态管理实例
const userStore = useUserStore()

// 获取路由实例
const router = useRouter()

// 获取当前登录用户的昵称
const name = computed(() => userStore.userInfo?.nickname || '用户')

// 获取当前登录用户的用户名
const username = computed(() => userStore.userInfo?.username || '')

// 退出登录状态
const loggingOut = ref(false)

const menu = ref(false)

// 修改昵称弹窗
const nicknameDialog = ref(null)

// 新昵称
const newNickname = ref('')

// 昵称保存状态
const nicknameLoading = ref(false)

// 昵称错误提示
const nicknameError = ref('')

// 修改密码弹窗
const passwordDialog = ref(null)

// 原密码
const oldPassword = ref('')

// 新密码
const newPassword = ref('')

// 确认新密码
const confirmPassword = ref('')

// 保存状态
const passwordLoading = ref(false)

// 错误提示
const passwordError = ref('')

const dialog = ref()
const detail = ref()
const editing = ref(false)
const editSaving = ref(false)
const deleting = ref(false)
const deleteError = ref('')

// 当前查看的日记ID
const detailId = ref(null)

// 日记详情加载状态
const detailLoading = ref(false)

// 日记详情查询错误信息
const detailError = ref('')

// 防止过期请求覆盖最新详情
let detailRequestId = 0

const query = ref('')
// 日期筛选
const filterDate = ref('')

// 心情筛选
const filterMood = ref('')

// 是否只显示收藏的日记
const favoriteOnly = ref(false)

// 正在操作收藏的日记ID，防止重复点击
const favoriteLoadingId = ref(null)

// 当前页码
const currentPage = ref(1)

// 每页显示数量
const pageSize = ref(10)

// 我的日记列表
const diaryList = ref([])

// 我的日记查询总数
const diaryTotal = ref(0)

// 总页数
const totalPages = computed(() => Math.ceil(diaryTotal.value / pageSize.value))

// 列表加载状态
const listLoading = ref(false)

// 列表错误提示
const listError = ref('')
const days = ref(7)
// 首页固定展示一周，统计页保留用户选择的范围。
const trendDays = computed(() => (tab.value === 0 ? 7 : days.value))
const selected = ref(today.value)
const month = ref(today.value.slice(0, 7))
/**
 * 点击年度热力图中的日期
 * 跳转至心情日历，并展示当天的日记
 */
function openHeatmapDate(date) {
  // 切换日历月份
  month.value = date.slice(0, 7)

  // 选中目标日期
  selected.value = date

  // 切换到心情日历页面
  tab.value = 2
}
// 当前月份的心情统计数据
const calendarData = ref({})

// 日历加载状态
const calendarLoading = ref(false)

// 日历加载错误提示
const calendarError = ref('')

// 防止快速切换月份时旧请求覆盖新数据
let calendarRequestId = 0

// 加载指定月份的心情日历
async function loadCalendar() {
  const requestId = ++calendarRequestId

  calendarLoading.value = true
  calendarError.value = ''
  calendarData.value = {}

  try {
    // 请求后端日历统计接口
    const result = await getCalendar(month.value)

    // 忽略已经过期的请求
    if (requestId !== calendarRequestId) return

    const data = {}

    // 按日期建立索引，方便快速查找
    for (const item of result.data) {
      data[item.date] = item
    }

    calendarData.value = data
  } catch (error) {
    if (requestId !== calendarRequestId) return

    calendarError.value = error.message || '心情日历加载失败'
  } finally {
    if (requestId === calendarRequestId) {
      calendarLoading.value = false
    }
  }
}

const message = ref('')
let timer

// 用 UTC 操作已转换好的日历日期，避免浏览器时区造成日期偏移。
const first = computed(() => new Date(month.value + '-01'))
const cells = computed(() =>
  new Date(Date.UTC(first.value.getUTCFullYear(), first.value.getUTCMonth() + 1, 0)).getUTCDate()
)

// 从当月一号切换月份，避免从 31 日切到短月份时跳过整月。
function moveMonth(step) {
  const next = new Date(first.value)
  next.setUTCMonth(next.getUTCMonth() + step)
  month.value = next.toISOString().slice(0, 7)
  selected.value = month.value + '-01'
}

// 日期补齐两位，确保日历格子和后端返回的日期键一致。
function key(n) {
  return month.value + '-' + String(n).padStart(2, '0')
}
// 获取指定日期的代表心情
function representative(n) {
  // 获取日期字符串
  const date = key(n)

  // 从后端返回的日历数据中查询
  const data = calendarData.value[date]

  // 当天没有记录
  if (!data || !data.moodType) {
    return null
  }

  // 将心情名称转换为表情组件需要的下标
  const index = moods.indexOf(data.moodType)

  return index === -1 ? null : index
}

// 当前选中日期的平均评分
const selectedAverage = computed(() => {
  const data = calendarData.value[selected.value]

  if (!data || data.averageScore == null) {
    return '—'
  }

  return data.averageScore.toFixed(1)
})

// 根据当前页面决定展示的日记数据
const shown = computed(() => {
  // 搜索条件改变后，旧结果不能出现在新筛选条件或错误提示下。
  if (currentLoading.value || currentError.value) return []

  // 首页展示统计接口返回的最近5条日记
  if (tab.value === 0) {
    return recentDiaries.value
  }

  // 我的日记展示后端分页查询结果
  if (tab.value === 1) {
    return diaryList.value
  }

  // 日历展示后端按日期查询的记录
  if (tab.value === 2) {
    return diaryList.value
  }

  return []
})

// 判断当前页面是否使用分页查询
const isPagedView = computed(() => tab.value === 1 || tab.value === 2)

// 当前页面的加载状态
const currentLoading = computed(() => (isPagedView.value ? listLoading.value : loading.value))

// 当前页面的错误信息
const currentError = computed(() => (isPagedView.value ? listError.value : loadError.value))

// 根据当前页面重新加载数据
function retryLoad() {
  if (isPagedView.value) {
    loadDiaryList()
  } else {
    loadDiaries()
  }
}

// 打开日记详情弹窗
function open(entry) {
  deleteError.value = ''
  editing.value = false

  // 关闭右上角菜单
  menu.value = false

  // 保存当前日记ID
  detailId.value = entry.id

  // 打开弹窗
  dialog.value.showModal()

  // 查询完整日记
  loadDiaryDetail()
}

// 查询完整日记详情
async function loadDiaryDetail() {
  const id = ++detailRequestId

  // 清除上一次查看的日记
  detail.value = null

  detailLoading.value = true
  detailError.value = ''

  try {
    // 调用后端详情接口
    const result = await getDiaryDetail(detailId.value)

    // 忽略过期请求
    if (id !== detailRequestId) return

    // 转换并保存日记详情
    detail.value = formatDiary(result.data)
  } catch (error) {
    if (id !== detailRequestId) return

    detailError.value = error.message || '日记详情加载失败'
  } finally {
    if (id === detailRequestId) {
      detailLoading.value = false
    }
  }
}

// 将后端日记数据转换为前端展示格式
function formatDiary(item) {
  return {
    id: item.id,
    title: item.title || '',
    body: item.content ?? item.contentPreview ?? '',
    mood: moods.indexOf(item.moodType),
    score: item.moodScore,
    tags: item.tags.map((tag) => tag.tagName),
    // 保留标签ID，用于编辑时回填
    tagIds: item.tags.map((tag) => tag.id),
    time: Date.parse(item.recordTime + '+08:00'),
    recordType: item.recordType,
    analyzed: item.analyzed,

    // 日记收藏状态
    favorite: Boolean(item.favorite)
  }
}

// 加载首页统计和最近日记
async function loadDiaries() {
  const id = ++overviewRequestId

  loading.value = true
  loadError.value = ''

  try {
    // 查询首页统计概览
    const result = await getOverview()

    // 忽略过期请求
    if (id !== overviewRequestId) return

    const data = result.data

    // 累计记录次数
    total.value = data.totalCount

    // 本月平均评分
    monthAvg.value = data.monthAverage == null ? '—' : data.monthAverage.toFixed(1)

    // 最近5条日记
    recentDiaries.value = data.recentDiaries.map(formatDiary)
  } catch (error) {
    if (id !== overviewRequestId) return

    loadError.value = error.message || '首页统计加载失败'
  } finally {
    if (id === overviewRequestId) {
      loading.value = false
    }
  }
}

// 加载情绪趋势数据
async function loadTrend() {
  const id = ++trendRequestId

  trendLoading.value = true
  trendError.value = ''
  trendData.value = []

  try {
    const result = await getTrend(trendDays.value)

    // 忽略过期请求
    if (id !== trendRequestId) return

    trendData.value = result.data
  } catch (error) {
    if (id !== trendRequestId) return

    trendError.value = error.message || '情绪趋势加载失败'
  } finally {
    if (id === trendRequestId) {
      trendLoading.value = false
    }
  }
}
// 标记最新请求，避免旧请求覆盖新结果
let requestId = 0

// 分页查询我的日记
async function loadDiaryList() {
  const id = ++requestId

  listLoading.value = true
  listError.value = ''

  try {
    // 日历和我的日记共用分页接口，日历只按选中日期读取，避免带入列表筛选。
    const isCalendar = tab.value === 2

    // 组装查询参数
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value,

      // 仅在我的日记页面启用收藏筛选
      favoriteOnly: isCalendar ? undefined : favoriteOnly.value || undefined,

      // 日历页面不使用关键词筛选
      keyword: isCalendar ? undefined : query.value.trim() || undefined,

      // 日历页面使用当前选中的日期
      date: isCalendar ? selected.value : filterDate.value || undefined,

      // 日历页面查询当天所有心情
      moodType: isCalendar ? undefined : filterMood.value || undefined
    }

    // 请求后端分页接口
    const result = await getDiaryPage(params)

    // 忽略已经过期的请求结果
    if (id !== requestId) return

    const data = result.data

    // 编辑或删除后当前页可能变空，回到最后一个有效页。
    const lastPage = Math.max(1, Math.ceil(data.total / pageSize.value))
    if (currentPage.value > lastPage) {
      currentPage.value = lastPage
      return loadDiaryList()
    }

    // 更新日记列表
    diaryList.value = data.records.map(formatDiary)

    // 更新记录总数
    diaryTotal.value = data.total
  } catch (error) {
    if (id !== requestId) return

    listError.value = error.message || '日记查询失败'
  } finally {
    if (id === requestId) {
      listLoading.value = false
    }
  }
}

// 修改查询条件后从第一页开始查询
function searchDiaries() {
  currentPage.value = 1
  loadDiaryList()
}

// 清空所有筛选条件
function resetFilters() {
  query.value = ''
  filterDate.value = ''
  filterMood.value = ''
  favoriteOnly.value = false

  searchDiaries()
}

// 切换页码
function changePage(page) {
  // 防止页码越界
  if (page < 1 || page > totalPages.value) {
    return
  }

  currentPage.value = page

  loadDiaryList()
}

// 进入我的日记页面时重新查询
watch(tab, (newTab) => {
  if (newTab === 1) {
    resetFilters()
  }
})

// 进入心情日历或切换月份时加载统计数据
watch([tab, month], ([newTab]) => {
  if (newTab === 2) {
    loadCalendar()
  }
})

// 进入心情日历或切换日期时查询当天日记
watch([tab, selected], ([newTab]) => {
  if (newTab === 2) {
    currentPage.value = 1

    // 清除上一个日期的记录
    diaryList.value = []
    diaryTotal.value = 0

    loadDiaryList()
  }
})

// 从日记列表或日历返回时重新获取趋势，避免显示编辑前的评分。
watch(
  [tab, trendDays],
  ([currentTab]) => {
    if (currentTab === 0 || currentTab === 3) {
      loadTrend()
    }
  },
  { immediate: true }
)

// 页面首次加载时查询日记
onMounted(() => {
  loadDiaries()
})

// 自动跟随“今天”，但保留用户正在回看的历史日期和未提交的表单。
watch(today, (next, previous) => {
  if (selected.value === previous) {
    const nextMonth = next.slice(0, 7)
    if (tab.value === 2 && month.value === nextMonth) loadCalendar()
    month.value = nextMonth
    selected.value = next
  }
  loadDiaries()
  if (tab.value === 0 || tab.value === 3) loadTrend()
})

onUnmounted(() => clearTimeout(timer))

// 保存成功后重新查询数据库
async function save() {
  // 显示保存成功提示
  message.value = '心情记录保存成功'

  clearTimeout(timer)

  timer = setTimeout(() => {
    message.value = ''
  }, 3000)

  // 新增记录会同时影响概览与当日均分。
  await Promise.all([loadDiaries(), loadTrend()])
}

// 编辑和删除成功后统一刷新，保留“我的日记”的筛选条件。
async function finishDiaryChange(notice) {
  dialog.value.close()
  editing.value = false
  detail.value = null
  detailId.value = null
  message.value = notice
  clearTimeout(timer)
  timer = setTimeout(() => {
    message.value = ''
  }, 3000)
  // 同步刷新首页、日记列表及日历统计数据
  await Promise.all([
    loadDiaries(),
    isPagedView.value && loadDiaryList(),
    tab.value === 2 && loadCalendar(),
    (tab.value === 0 || tab.value === 3) && loadTrend()
  ])
}

// 收藏或取消收藏日记
async function toggleFavorite(entry) {
  // 先等待服务器确认再同步星标，避免连续点击产生顺序相反的响应。
  if (favoriteLoadingId.value !== null) return

  favoriteLoadingId.value = entry.id

  // 获取目标收藏状态
  const newFavorite = !entry.favorite

  try {
    // 请求后端修改收藏状态
    await updateDiaryFavorite(entry.id, newFavorite)

    // 更新当前日记收藏状态
    entry.favorite = newFavorite

    // 同步首页最近日记和日记列表
    for (const item of [...recentDiaries.value, ...diaryList.value]) {
      if (item.id === entry.id) {
        item.favorite = newFavorite
      }
    }

    // 同步日记详情弹窗
    if (detail.value?.id === entry.id) {
      detail.value.favorite = newFavorite
    }

    // 在只看收藏模式下取消收藏，重新加载分页数据
    if (tab.value === 1 && favoriteOnly.value && !newFavorite) {
      await loadDiaryList()
    }
  } catch (error) {
    window.alert(error.message || '收藏操作失败，请稍后重试')
  } finally {
    favoriteLoadingId.value = null
  }
}

// 用户确认后才发送删除请求，失败时保留详情以便重试。
async function handleDelete() {
  if (deleting.value || !detail.value) return
  if (!window.confirm('确定要删除这条日记吗？删除后无法恢复。')) return

  const id = detail.value.id
  deleting.value = true
  deleteError.value = ''
  try {
    await deleteDiary(id)
  } catch (error) {
    deleteError.value = error.message || '日记删除失败，请重试'
    return
  } finally {
    deleting.value = false
  }

  // 即使后续刷新失败，也不再展示已经删除的记录。
  recentDiaries.value = recentDiaries.value.filter((entry) => entry.id !== id)
  diaryList.value = diaryList.value.filter((entry) => entry.id !== id)
  total.value = Math.max(0, total.value - 1)
  await finishDiaryChange('日记删除成功')
}

// 打开修改昵称弹窗
function openNicknameDialog() {
  // 关闭个人菜单
  menu.value = false

  // 回填当前昵称
  newNickname.value = userStore.userInfo?.nickname || ''

  // 清除之前的错误提示
  nicknameError.value = ''

  // 打开弹窗
  nicknameDialog.value.showModal()
}

// 保存修改后的昵称
async function saveNickname() {
  // 防止重复提交
  if (nicknameLoading.value) return

  // 去除首尾空白
  const nickname = newNickname.value.trim()

  // 校验昵称
  if (!nickname) {
    nicknameError.value = '昵称不能为空'
    return
  }

  if (nickname.length > 20) {
    nicknameError.value = '昵称不能超过20个字符'
    return
  }

  // 判断昵称是否发生变化
  if (nickname === userStore.userInfo?.nickname) {
    nicknameError.value = '昵称没有发生变化'
    return
  }

  nicknameLoading.value = true
  nicknameError.value = ''

  try {
    // 调用Pinia中的修改昵称方法
    await userStore.changeNickname(nickname)

    // 关闭弹窗
    nicknameDialog.value?.close()

    // 显示成功提示
    message.value = '昵称修改成功'

    clearTimeout(timer)

    timer = setTimeout(() => {
      message.value = ''
    }, 3000)
  } catch (error) {
    nicknameError.value = error.message || '昵称修改失败，请稍后重试'
  } finally {
    nicknameLoading.value = false
  }
}

// 清空密码表单
function resetPasswordForm() {
  oldPassword.value = ''
  newPassword.value = ''
  confirmPassword.value = ''
  passwordError.value = ''
}

// 打开修改密码弹窗
function openPasswordDialog() {
  menu.value = false

  resetPasswordForm()

  passwordDialog.value.showModal()
}

// 保存新密码
async function savePassword() {
  // 防止重复提交
  if (passwordLoading.value) return

  passwordError.value = ''

  // 检查原密码
  if (!oldPassword.value.trim()) {
    passwordError.value = '请输入原密码'
    return
  }

  // 检查新密码
  if (!newPassword.value.trim()) {
    passwordError.value = '请输入新密码'
    return
  }

  // 校验密码长度
  if (newPassword.value.length < 8 || newPassword.value.length > 64) {
    passwordError.value = '新密码长度必须为8到64位'
    return
  }

  // 检查新旧密码是否相同
  if (oldPassword.value === newPassword.value) {
    passwordError.value = '新密码不能与原密码相同'
    return
  }

  // 检查两次输入是否一致
  if (newPassword.value !== confirmPassword.value) {
    passwordError.value = '两次输入的新密码不一致'
    return
  }

  passwordLoading.value = true

  try {
    // 请求后端修改密码
    await updatePassword(oldPassword.value, newPassword.value)

    // 关闭弹窗
    passwordDialog.value?.close()

    // 清除本地登录信息
    userStore.clearUser()

    // 提示用户重新登录
    window.alert('密码修改成功，请重新登录')

    // 跳转登录页面
    await router.replace('/login')
  } catch (error) {
    passwordError.value = error.message || '密码修改失败，请稍后重试'
  } finally {
    passwordLoading.value = false
  }
}

// 处理退出登录
async function handleLogout() {
  // 防止重复点击
  if (loggingOut.value) {
    return
  }

  loggingOut.value = true

  try {
    // 调用 Pinia 中的退出登录方法
    await userStore.logoutUser()
  } catch (error) {
    // 401 表示当前凭证已经失效
    if (error.response?.status !== 401) {
      alert('本地已退出，服务器令牌撤销失败，请稍后重试')
    }
  } finally {
    // 关闭下拉菜单
    menu.value = false

    loggingOut.value = false

    // 返回登录页面
    await router.replace('/login')
  }
}
</script>

<template>
  <header @keydown.esc="menu = false">
    <div class="wrap bar">
      <button class="brand" @click="tab = 0"><Sunrise />心晴日记</button>
      <nav>
        <button
          v-for="(label, i) in nav"
          :key="label"
          :class="{ active: tab === i }"
          @click="tab = i; query = ''; menu = false"
        >
          {{ label }}
        </button>
      </nav>
      <div class="account">
        <button @click="menu = !menu" :aria-expanded="menu">
          <span class="avatar">{{ Array.from(name)[0] }}</span
          ><b>{{ name }}</b
          ><ChevronDown />
        </button>
        <div v-if="menu" class="menu card">
          <!-- 当前登录用户名 -->
          <small>账号：{{ username }}</small>
          <!-- 修改昵称 -->
          <button type="button" @click="openNicknameDialog">修改昵称</button>
          <!-- 修改密码 -->
          <button type="button" @click="openPasswordDialog">修改密码</button>

          <!-- 退出登录 -->
          <button class="logout-button" :disabled="loggingOut" @click="handleLogout">
            {{ loggingOut ? '退出中...' : '退出登录' }}
          </button>
        </div>
      </div>
    </div>
  </header>
  <section v-if="tab === 0" class="cover" @click="menu = false">
    <div class="wrap date">
      <strong>{{ today.slice(8) }}</strong>
      <div>
        {{ monthName }} {{ date.getUTCFullYear()
        }}<small>星期{{ '日一二三四五六'[date.getUTCDay()] }}</small>
      </div>
      <a href="https://unsplash.com/photos/zAjdgNXsMeg" target="_blank" rel="noopener"
        >© Luca Bravo</a
      >
    </div>
  </section>
  <main class="wrap" :class="{ home: tab === 0 }" @click="menu = false">
    <DiaryForm v-show="tab === 0" @save="save" />
    <section class="card" v-if="tab === 2">
      <div class="row">
        <h2>心情日历</h2>
        <button @click="moveMonth(-1)" aria-label="上个月"><ChevronLeft /></button>{{ month
        }}<button @click="moveMonth(1)" aria-label="下个月"><ChevronRight /></button>
      </div>
      <!-- 日历加载状态 -->
      <p v-if="calendarLoading">正在加载心情日历...</p>

      <!-- 日历加载失败 -->
      <div v-else-if="calendarError">
        <p>{{ calendarError }}</p>

        <button @click="loadCalendar">重新加载</button>
      </div>

      <!-- 日历正常展示 -->
      <div v-else class="calendar">
        <span v-for="d in '一二三四五六日'" :key="d">{{ d }}</span>
        <button
          v-for="n in cells"
          :key="n"
          :style="{ gridColumnStart: n === 1 ? first.getUTCDay() || 7 : 'auto' }"
          :class="{ active: selected === key(n) }"
          @click="selected = key(n)"
        >
          {{ n }}<MoodFace v-if="representative(n) != null" :index="representative(n)" />
        </button>
      </div>
    </section>
    <div class="sections">
      <!-- 年度情绪热力图 -->
      <YearlyHeatmap v-if="tab === 3" :key="'heatmap-' + today" @select-date="openHeatmapDate" />
      <section class="trend" v-if="tab === 0 || tab === 3">
        <div class="row">
          <h2>情绪趋势</h2>
          <button
            v-if="tab === 0"
            class="muted"
            @click="tab = 3; days = 7"
          >
            近 7 天 <ChevronRight />
          </button>
          <select v-else v-model.number="days" aria-label="统计范围">
            <option value="7">近 7 天</option>
            <option value="30">近 30 天</option>
          </select>
        </div>
        <p v-if="trendLoading" role="status">正在加载情绪趋势…</p>
        <div v-else-if="trendError" role="alert">
          <p>{{ trendError }}</p>
          <button type="button" class="link" @click="loadTrend">重新加载</button>
        </div>
        <p v-else-if="!trendData.some((item) => item.averageScore != null)">
          近 {{ trendDays }} 天暂无心情记录
        </p>
        <Trend v-else :data="trendData" :days="trendDays" />
        <div class="summary">
          累计记录 <b>{{ total }} 次</b>　 本月平均 <b>{{ monthAvg }} 分</b>
        </div>
      </section>
      <div v-if="tab === 3" :key="'stats-' + today" class="statistics-grid">
        <MoodDistribution :days="trendDays" />
        <FactorStatistics :days="trendDays" />
      </div>
      <!-- AI情绪规律洞察 -->
      <MoodInsight v-if="tab === 3" :key="'insight-' + today" />
      <!-- AI情绪周报 -->
      <WeeklyReport v-if="tab === 3" :key="'weekly-' + weekStart" :week-start="weekStart" />
      <section class="recent" v-if="tab !== 3">
        <div class="row">
          <h2>{{ ['最近日记', '我的日记', selected][tab] }}</h2>
          <button
            v-if="tab === 0"
            class="muted"
            @click="tab = 1; query = ''"
          >
            查看全部<ChevronRight />
          </button>
          <small v-if="tab === 2"> 日均评分 {{ selectedAverage }} </small>
        </div>

        <!-- 我的日记筛选区域 -->
        <form v-if="tab === 1" class="diary-filters" @submit.prevent="searchDiaries">
          <!-- 关键词搜索 -->
          <input
            v-model="query"
            type="search"
            placeholder="搜索标题或正文"
            aria-label="搜索日记"
            maxlength="100"
          />

          <!-- 日期筛选 -->
          <input v-model="filterDate" type="date" aria-label="选择日期" />

          <!-- 心情筛选 -->
          <select v-model="filterMood" aria-label="选择心情">
            <option value="">全部心情</option>

            <option v-for="mood in moods" :key="mood" :value="mood">
              {{ mood }}
            </option>
          </select>

          <!-- 查询按钮 -->
          <button type="submit" class="search-btn" :disabled="listLoading">查询</button>

          <!-- 重置按钮 -->
          <button type="button" class="reset-btn" @click="resetFilters">重置</button>
        </form>

        <!-- 收藏筛选 -->
        <div v-if="tab === 1" class="favorite-toolbar">
          <button
            type="button"
            class="favorite-filter"
            :class="{ active: favoriteOnly }"
            :aria-pressed="favoriteOnly"
            :disabled="listLoading || favoriteLoadingId !== null"
            @click="favoriteOnly = !favoriteOnly; searchDiaries()"
          >
            <Star :size="17" :fill="favoriteOnly ? 'currentColor' : 'none'" />

            只看收藏
          </button>
        </div>

        <!-- 日记列表 -->
        <div v-for="entry in shown" :key="entry.id" class="diary-entry-row">
          <!-- 点击日记打开详情 -->
          <button type="button" class="entry" @click="open(entry)">
            <time>
              {{
                dayKey(entry.time) === today
                  ? '今天'
                  : dayKey(entry.time).slice(5).replace('-', '/')
              }}

              <small>{{ clock(entry.time) }}</small>
            </time>

            <div>
              <b>{{ entry.title || entry.body || '快速记录' }}</b>

              <p v-if="entry.title">
                {{ entry.body }}
              </p>

              <small>
                <MoodFace :index="entry.mood" />

                {{ moods[entry.mood] }} · {{ entry.score }} 分

                {{ entry.tags.map((tag) => '#' + tag).join(' ') }}
              </small>
            </div>
          </button>

          <!-- 收藏按钮 -->
          <button
            type="button"
            class="favorite-star"
            :class="{ active: entry.favorite }"
            :disabled="favoriteLoadingId !== null || currentLoading"
            :title="entry.favorite ? '取消收藏' : '收藏日记'"
            :aria-label="entry.favorite ? '取消收藏' : '收藏日记'"
            :aria-pressed="entry.favorite"
            @click="toggleFavorite(entry)"
          >
            <Star :size="21" :stroke-width="1.7" :fill="entry.favorite ? 'currentColor' : 'none'" />
          </button>
        </div>

        <!-- 加载状态 -->
        <p v-if="currentLoading">正在加载日记...</p>

        <!-- 查询失败 -->
        <div v-else-if="currentError">
          <p>{{ currentError }}</p>

          <button @click="retryLoad">重新加载</button>
        </div>

        <!-- 空数据状态 -->
        <p v-else-if="!shown.length">暂无符合条件的日记</p>

        <!-- 分页导航 -->
        <div
          v-if="isPagedView && diaryTotal > 0 && !listLoading && !listError"
          class="diary-pagination"
        >
          <span>共 {{ diaryTotal }} 条记录</span>

          <div class="page-actions">
            <!-- 上一页 -->
            <button :disabled="currentPage <= 1" @click="changePage(currentPage - 1)">
              <ChevronLeft />
              上一页
            </button>

            <!-- 当前页码 -->
            <span> {{ currentPage }} / {{ totalPages }} </span>

            <!-- 下一页 -->
            <button :disabled="currentPage >= totalPages" @click="changePage(currentPage + 1)">
              下一页
              <ChevronRight />
            </button>
          </div>
        </div>
      </section>
    </div>
  </main>
  <!-- 日记详情弹窗 -->
  <dialog
    ref="dialog"
    class="diary-detail"
    :class="{ editing }"
    aria-labelledby="diary-heading"
    @cancel="(editSaving || deleting) && $event.preventDefault()"
    @close="editing = false"
  >
    <!-- 弹窗标题 -->
    <div class="row">
      <h2 id="diary-heading">{{ editing ? '编辑日记' : '日记详情' }}</h2>

      <button aria-label="关闭" :disabled="editSaving || deleting" @click="dialog.close()">
        <X />
      </button>
    </div>

    <!-- 加载状态 -->
    <p v-if="detailLoading">正在加载日记详情...</p>

    <!-- 查询失败 -->
    <div v-else-if="detailError">
      <p>{{ detailError }}</p>

      <button @click="loadDiaryDetail">重新加载</button>
    </div>

    <!-- 取消后销毁表单草稿，重新编辑时从详情回填。 -->
    <DiaryForm
      v-else-if="editing && detail"
      :key="detail.id"
      :diary="detail"
      @saving="editSaving = $event"
      @save="finishDiaryChange('日记修改成功')"
      @cancel="editing = false"
    />

    <!-- 日记详情 -->
    <article v-else-if="detail">
      <!-- 心情和评分 -->
      <div class="detail-mood">
        <MoodFace :index="detail.mood" />

        <span>
          {{ moods[detail.mood] }}
          ·
          {{ detail.score }} 分
        </span>
      </div>

      <!-- 记录时间 -->
      <small>
        {{ dayKey(detail.time) }}
        {{ clock(detail.time) }}
      </small>

      <!-- 影响因素标签 -->
      <div class="detail-tags">
        <span v-for="tag in detail.tags" :key="tag"> #{{ tag }} </span>
      </div>

      <!-- 日记标题 -->
      <h3>
        {{ detail.title || '无标题' }}
      </h3>

      <!-- 完整日记正文 -->
      <p>
        {{ detail.body || '快速记录，暂无正文' }}
      </p>

      <!-- 只有完整日记才展示AI分析 -->
      <AiAnalysis
        v-if="detail.recordType === 1"
        :key="detail.id"
        :diary-id="detail.id"
        :analyzed="detail.analyzed"
        @saved="detail.analyzed = true"
      />

      <div class="detail-actions">
        <button type="button" class="delete-entry" :disabled="deleting" @click="handleDelete">
          {{ deleting ? '删除中…' : '删除日记' }}
        </button>
        <button
          type="button"
          class="primary edit-entry"
          :disabled="deleting"
          @click="deleteError = ''; editing = true"
        >
          编辑日记
        </button>
      </div>
      <p v-if="deleteError" class="delete-error" role="alert">{{ deleteError }}</p>
    </article>
  </dialog>
  <!-- 修改昵称弹窗 -->
  <dialog
    ref="nicknameDialog"
    class="profile-dialog"
    aria-labelledby="nickname-title"
    @cancel="nicknameLoading && $event.preventDefault()"
  >
    <h2 id="nickname-title">修改昵称</h2>

    <form @submit.prevent="saveNickname">
      <label>
        新昵称

        <input
          v-model="newNickname"
          type="text"
          placeholder="请输入新昵称"
          maxlength="20"
          :disabled="nicknameLoading"
          autofocus
        />
      </label>

      <!-- 错误提示 -->
      <p v-if="nicknameError" role="alert">
        {{ nicknameError }}
      </p>

      <!-- 操作按钮 -->
      <div class="profile-actions">
        <button type="button" :disabled="nicknameLoading" @click="nicknameDialog.close()">
          取消
        </button>

        <button type="submit" :disabled="nicknameLoading">
          {{ nicknameLoading ? '保存中…' : '保存修改' }}
        </button>
      </div>
    </form>
  </dialog>

  <!-- 修改密码弹窗 -->
  <dialog
    ref="passwordDialog"
    class="profile-dialog"
    aria-labelledby="password-title"
    @close="resetPasswordForm"
    @cancel="passwordLoading && $event.preventDefault()"
  >
    <h2 id="password-title">修改密码</h2>

    <form @submit.prevent="savePassword">
      <label>
        原密码

        <input
          v-model="oldPassword"
          type="password"
          placeholder="请输入原密码"
          autocomplete="current-password"
          :disabled="passwordLoading"
          autofocus
        />
      </label>

      <label>
        新密码

        <input
          v-model="newPassword"
          type="password"
          placeholder="请输入8到64位新密码"
          maxlength="64"
          autocomplete="new-password"
          :disabled="passwordLoading"
        />
      </label>

      <label>
        确认新密码

        <input
          v-model="confirmPassword"
          type="password"
          placeholder="请再次输入新密码"
          maxlength="64"
          autocomplete="new-password"
          :disabled="passwordLoading"
        />
      </label>

      <p v-if="passwordError" role="alert">
        {{ passwordError }}
      </p>

      <div class="profile-actions">
        <button type="button" :disabled="passwordLoading" @click="passwordDialog.close()">
          取消
        </button>

        <button type="submit" :disabled="passwordLoading">
          {{ passwordLoading ? '修改中…' : '确认修改' }}
        </button>
      </div>
    </form>
  </dialog>
  <div v-if="message" role="status">{{ message }}</div>
</template>
