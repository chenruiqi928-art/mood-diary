<script setup>
import { ref, onMounted } from 'vue'
import { LoaderCircle } from 'lucide-vue-next'
import { analyzeDiary, getDiaryAnalysis } from '../api/diary'

// 接收父组件传来的日记信息
const props = defineProps({
  diaryId: {
    type: Number,
    required: true
  },
  analyzed: {
    type: Boolean,
    default: false
  }
})

// 通知父组件分析已完成
const emit = defineEmits(['saved'])

// AI分析结果
const result = ref(null)

// 加载状态
const loading = ref(false)

// 错误提示
const error = ref('')

// 是否正在读取已有结果
const reading = ref(false)

// 查询已有的分析结果
async function loadAnalysis() {
  if (loading.value) return

  loading.value = true
  reading.value = true
  error.value = ''

  try {
    const response = await getDiaryAnalysis(props.diaryId)

    result.value = response.data

  } catch (e) {
    if (e.response?.status !== 404) {
      error.value = e.message || '加载分析结果失败'
    }
  } finally {
    loading.value = false
    reading.value = false
  }
}

// 发起AI分析
async function handleAnalyze() {
  if (loading.value) return

  // 用户确认后才发送日记正文
  const confirmed = window.confirm(
    '将本篇日记正文发送至 DeepSeek 进行情绪分析，是否继续？'
  )

  if (!confirmed) return

  loading.value = true
  error.value = ''

  try {
    const response = await analyzeDiary(props.diaryId)

    result.value = response.data

    emit('saved')

  } catch (e) {
    error.value = e.message || 'AI分析失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

// 打开已有分析的日记时自动读取数据库
onMounted(() => {
  if (props.analyzed) {
    loadAnalysis()
  }
})
</script>

<template>
  <section class="ai-note">

    <!-- 标题和操作按钮 -->
    <div class="ai-head">

      <strong>AI 情绪分析</strong>

      <button
        type="button"
        :disabled="loading"
        @click="handleAnalyze"
      >
        <LoaderCircle
          v-if="loading"
          class="ai-spin"
          :size="16"
        />

        {{ loading
          ? (reading ? '加载中…' : '分析中…')
          : (result ? '重新分析' : '开始分析')
        }}
      </button>

    </div>

    <!-- 初始提示 -->
    <p v-if="!result && !loading && !error">
      从文字中了解自己的情绪，获得一些温暖的建议。
    </p>

    <!-- 加载提示 -->
    <p v-if="loading" role="status">
      {{ reading
        ? '正在读取分析结果…'
        : '正在分析你的日记，请稍候…'
      }}
    </p>

    <!-- 错误提示 -->
    <p v-if="error" class="ai-error" role="alert">
      {{ error }}
    </p>

    <!-- AI分析结果 -->
    <dl v-if="result">

      <dt>情绪识别</dt>

      <dd>
        <span
          v-for="(emotion, index) in result.emotions"
          :key="index"
        >
          {{ emotion }}
        </span>
      </dd>

      <dt>可能的原因</dt>

      <dd>{{ result.reason }}</dd>

      <dt>给你的话</dt>

      <dd>{{ result.comfort }}</dd>

      <dt>行动建议</dt>

      <dd>
        <ul>
          <li
            v-for="(suggestion, index) in result.suggestions"
            :key="index"
          >
            {{ suggestion }}
          </li>
        </ul>
      </dd>

    </dl>

    <p v-if="result">
      以上内容由 AI 生成，仅供参考。
    </p>

  </section>
</template>