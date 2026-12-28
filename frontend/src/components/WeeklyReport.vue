<script setup>
import { ref } from 'vue'
import { generateWeeklyReport } from '../api/statistics'

// 周报结果
const report = ref(null)

// 生成状态
const loading = ref(false)

// 错误信息
const error = ref('')

// 生成AI情绪周报
async function handleGenerate() {

  // 防止重复点击
  if (loading.value) return

  loading.value = true
  error.value = ''

  try {
    const result = await generateWeeklyReport()

    // 保存周报结果
    report.value = result.data

  } catch (e) {
    error.value = e.message || '周报生成失败，请稍后重试'

  } finally {
    loading.value = false
  }
}
</script>
<template>
  <section class="weekly-report">

    <div class="weekly-header">
      <h2>AI 情绪周报</h2>

      <button
        type="button"
        class="weekly-button"
        :disabled="loading"
        @click="handleGenerate"
      >
        {{
          loading
            ? '正在生成…'
            : report
              ? '重新生成'
              : '生成周报'
        }}
      </button>
    </div>

    <p class="weekly-description">
      回顾本周的心情变化，发现生活中的小规律。
    </p>

    <p class="weekly-notice">
      本周至少记录3天即可生成周报，仅使用统计数据，不发送日记正文。
    </p>

    <div v-if="loading" class="weekly-loading">
      正在整理你这一周的心情记录，请稍候…
    </div>

    <p v-if="error" class="weekly-error" role="alert">
      {{ error }}
    </p>

    <div v-if="report" class="weekly-content">

      <h3>本周回顾</h3>

      <p>{{ report.summary }}</p>

      <h3>下周建议</h3>

      <ul>
        <li
          v-for="(item, index) in report.suggestions"
          :key="index"
        >
          {{ item }}
        </li>
      </ul>

      <p class="weekly-disclaimer">
        内容由 AI 生成，仅供个人情绪回顾参考。
      </p>

    </div>

  </section>
</template>