<script setup>
import { ref } from 'vue'
import { Sparkles } from 'lucide-vue-next'
import { generateMoodInsight } from '../api/statistics'

// AI情绪洞察结果
const insight = ref(null)

// 控制生成状态
const loading = ref(false)

// 错误提示信息
const error = ref('')

// 主动生成情绪规律洞察
async function handleGenerate() {

  // 防止重复点击
  if (loading.value) return

  loading.value = true
  error.value = ''

  try {
    const result = await generateMoodInsight()

    // 生成成功后更新结果
    insight.value = result.data

  } catch (e) {

    // 生成失败时保留上一次成功的结果
    error.value = e.message || '情绪洞察生成失败，请稍后重试'

  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="weekly-report mood-insight">

    <div class="weekly-header">

      <h2 class="insight-title">
        <Sparkles :size="24" />
        AI 情绪规律洞察
      </h2>

      <button
        type="button"
        class="weekly-button"
        :disabled="loading"
        @click="handleGenerate"
      >
        {{
          loading
            ? '正在分析…'
            : error
              ? '重新尝试'
              : insight
                ? '重新生成'
                : '生成洞察'
        }}
      </button>

    </div>

    <p class="weekly-description">
      从近30天的心情记录中，发现属于你的情绪规律。
    </p>

    <p class="weekly-notice">
      至少记录5天且有足够的对比数据即可生成。
      仅使用统计数据，不发送日记正文。
    </p>

    <!-- 尚未生成洞察 -->
    <div
      v-if="!insight && !loading && !error"
      class="insight-preview"
    >
      <span>工作日与周末</span>
      <span>近期情绪变化</span>
      <span>生活因素关联</span>
    </div>

    <!-- AI正在生成 -->
    <p
      v-if="loading"
      class="weekly-loading"
      role="status"
    >
      正在整理你的心情记录，寻找其中的规律…
    </p>

    <!-- 生成失败 -->
    <p
      v-if="error"
      class="weekly-error"
      role="alert"
    >
      {{ error }}
    </p>

    <!-- AI洞察结果 -->
    <div v-if="insight" class="weekly-content">

      <h3>整体观察</h3>

      <p>{{ insight.summary }}</p>

      <h3>发现的情绪规律</h3>

      <div class="insight-patterns">

        <div
          v-for="(item, index) in insight.patterns"
          :key="index"
          class="insight-item"
        >
          <span class="insight-number">
            {{ String(index + 1).padStart(2, '0') }}
          </span>

          <p>{{ item }}</p>
        </div>

      </div>

      <h3>给你的小建议</h3>

      <ul>
        <li
          v-for="(item, index) in insight.suggestions"
          :key="index"
        >
          {{ item }}
        </li>
      </ul>

      <p class="weekly-disclaimer">
        内容由 AI 生成，仅供个人回顾参考。
        统计关联不代表因果关系。
      </p>

    </div>

  </section>
</template>


<style scoped>
.mood-insight {
  background: #f1f4ed;
  margin-bottom: 0;
}

.insight-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.insight-title svg {
  color: var(--rust);
}

.insight-preview {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 20px;
}

.insight-preview span {
  padding: 7px 16px;
  border: 1px solid #d7e1d3;
  border-radius: 20px;
  background: #fafbf7;
  color: #526859;
  font-size: 14px;
}

.insight-patterns {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 14px;
}

.insight-item {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  padding: 18px 22px;
  border-radius: 12px;
  background: #fafbf7;
}

.insight-number {
  flex-shrink: 0;
  color: var(--rust);
  font-family: var(--serif);
  font-size: 22px;
  font-weight: bold;
  line-height: 1.5;
}

.insight-item p {
  margin: 0;
  line-height: 1.9;
  color: var(--ink);
}

@media (max-width: 600px) {
  .insight-item {
    padding: 14px;
    gap: 12px;
  }

  .insight-number {
    font-size: 18px;
  }

  .insight-preview {
    gap: 8px;
  }

  .insight-preview span {
    font-size: 13px;
    padding: 6px 12px;
  }
}
</style>