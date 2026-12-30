<script setup>
import { ref, onMounted } from 'vue'
import { generateWeeklyReport, getWeeklyReport } from '../api/statistics'

import WeeklyReportHistory from './WeeklyReportHistory.vue'

const props = defineProps({
  weekStart: { type: String, required: true }
})

// 周报结果
const report = ref(null)

// 控制历史周报弹窗
const showHistory = ref(false)

// AI生成状态
const loading = ref(false)

// 数据库读取状态
const fetching = ref(false)

// 周报读取失败状态
const fetchFailed = ref(false)

// 错误信息
const error = ref('')

// 查询本周已有周报
async function loadWeeklyReport() {
  if (fetching.value || loading.value) return

  fetching.value = true
  fetchFailed.value = false
  error.value = ''
  // 删除后重读失败时不能继续展示已删除的快照。重新生成失败仍保留原报告。
  report.value = null

  try {
    const result = await getWeeklyReport()

    // 本周没有周报时保持空状态
    report.value = result.data ?? null
  } catch (e) {
    fetchFailed.value = true
    error.value = e.message || '周报读取失败，请稍后重试'
  } finally {
    fetching.value = false
  }
}

// 删除其他周的历史记录时，本周快照仍有效。
function handleDeleted(deletedWeek) {
  if (deletedWeek === props.weekStart) return loadWeeklyReport()
}

// 主动生成AI情绪周报
async function handleGenerate() {
  // 防止重复请求
  if (loading.value || fetching.value || fetchFailed.value) return

  loading.value = true
  error.value = ''

  try {
    const result = await generateWeeklyReport()

    // 生成成功后更新页面
    report.value = result.data
  } catch (e) {
    // 生成失败时保留之前的周报
    error.value = e.message || '周报生成失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

// 进入统计页面时自动读取已有周报
onMounted(() => {
  loadWeeklyReport()
})
</script>

<template>
  <section class="weekly-report">
    <div class="weekly-header">
      <h2>AI 情绪周报</h2>

      <button
        type="button"
        class="weekly-button"
        :disabled="loading || fetching"
        @click="showHistory = true"
      >
        历史周报
      </button>

      <button
        type="button"
        class="weekly-button"
        :disabled="loading || fetching"
        @click="fetchFailed ? loadWeeklyReport() : handleGenerate()"
      >
        {{
          fetching
            ? '正在读取…'
            : fetchFailed
              ? '重新读取'
              : loading
                ? '正在生成…'
                : report
                  ? '重新生成'
                  : '生成周报'
        }}
      </button>
    </div>

    <p class="weekly-description">回顾本周的心情变化，发现生活中的小规律。</p>

    <p class="weekly-notice">本周至少记录3天即可生成周报，仅使用统计数据，不发送日记正文。</p>

    <!-- 正在读取数据库中的周报 -->
    <p v-if="fetching" class="weekly-loading">正在读取本周情绪周报…</p>

    <!-- 本周尚未生成周报 -->
    <p v-if="!fetching && !loading && !report && !error" class="weekly-notice">
      本周还没有生成情绪周报，点击上方按钮，回顾这一周的心情变化。
    </p>

    <div v-if="loading" class="weekly-loading">正在整理你这一周的心情记录，请稍候…</div>

    <p v-if="error" class="weekly-error" role="alert">
      {{ error }}
    </p>

    <div v-if="report" class="weekly-content">
      <h3>本周回顾</h3>

      <p>{{ report.summary }}</p>

      <h3>下周建议</h3>

      <ul>
        <li v-for="(item, index) in report.suggestions" :key="index">
          {{ item }}
        </li>
      </ul>

      <p class="weekly-disclaimer">内容由 AI 生成，仅供个人情绪回顾参考。</p>
    </div>

    <!-- 历史周报弹窗 -->
    <WeeklyReportHistory v-if="showHistory" @close="showHistory = false" @deleted="handleDeleted" />
  </section>
</template>
