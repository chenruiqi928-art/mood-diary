<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  getWeeklyReportHistory,
  getWeeklyReportDetail,
  deleteWeeklyReport
} from '../api/statistics'

// 通知父组件关闭弹窗或刷新本周周报
const emit = defineEmits(['close', 'deleted'])

const dialog = ref(null)

// 历史周报列表
const reports = ref([])

// 分页信息
const page = ref(1)
const pageSize = 5
const total = ref(0)

// 加载和错误状态
const loading = ref(false)
const error = ref('')

// 当前查看的周报详情
const detail = ref(null)

// 正在读取详情的周报ID
const detailLoadingId = ref(null)

// 删除状态
const deleting = ref(false)

// 操作错误提示
const actionError = ref('')

// 计算总页数
const totalPages = computed(() =>
  Math.ceil(total.value / pageSize)
)

// 查询历史周报
async function loadHistory(targetPage = 1) {
  if (loading.value) return

  loading.value = true
  error.value = ''

  try {
    const result = await getWeeklyReportHistory(
      targetPage,
      pageSize
    )

    reports.value = result.data.records
    total.value = result.data.total
    page.value = result.data.page

  } catch (e) {
    error.value = e.message || '历史周报读取失败'

  } finally {
    loading.value = false
  }
}

// 查看指定周报详情
async function handleDetail(id) {
  if (detailLoadingId.value !== null || deleting.value) return

  detailLoadingId.value = id
  actionError.value = ''

  try {
    const result = await getWeeklyReportDetail(id)

    detail.value = result.data

    // 打开详情时回到弹窗顶部
    dialog.value?.scrollTo(0, 0)

  } catch (e) {
    actionError.value = e.message || '周报详情读取失败'

  } finally {
    detailLoadingId.value = null
  }
}

// 返回历史周报列表
function backToList() {
  if (deleting.value) return

  detail.value = null
  actionError.value = ''
}

// 删除当前查看的周报
async function handleDelete() {
  if (!detail.value || deleting.value) return

  // 删除前进行二次确认
  const confirmed = window.confirm(
    '确定删除这份情绪周报吗？删除后无法恢复，原始日记不会受到影响。'
  )

  if (!confirmed) return

  deleting.value = true
  actionError.value = ''

  try {
    await deleteWeeklyReport(detail.value.id)

    // 清空当前详情
    detail.value = null

    // 通知父组件重新读取本周周报
    emit('deleted')

    // 当前页最后一条记录被删除时返回上一页
    const targetPage =
      reports.value.length === 1 && page.value > 1
        ? page.value - 1
        : page.value

    // 刷新历史列表
    page.value = targetPage
    await loadHistory(targetPage)

  } catch (e) {
    actionError.value = e.message || '删除失败，请稍后重试'

  } finally {
    deleting.value = false
  }
}

// 组件加载时打开弹窗并查询第一页
onMounted(() => {
  dialog.value.showModal()
  loadHistory()
})
</script>

<template>
  <dialog
    ref="dialog"
    class="report-history"
    aria-labelledby="history-title"
    @close="emit('close')"
  >
    <div class="history-header">
      <h2 id="history-title">历史情绪周报</h2>

      <button
        type="button"
        class="history-close"
        aria-label="关闭"
        @click="dialog.close()"
      >
        ×
      </button>
    </div>

    <p class="history-description">
      回顾每一周的心情变化，看看一路走来的自己。
    </p>

<!-- 操作失败提示 -->
<p v-if="actionError" class="history-error" role="alert">
  {{ actionError }}
</p>

<!-- 周报详情 -->
<div v-if="detail" class="history-detail">

  <button
    type="button"
    class="history-back"
    :disabled="deleting"
    @click="backToList"
  >
    ← 返回历史列表
  </button>

  <h3>
    {{ detail.weekStart }} 至 {{ detail.weekEnd }}
  </h3>

  <!-- 周报统计数据 -->
  <div class="history-metrics">
    <span>记录 {{ detail.recordCount }} 次</span>
    <span>共 {{ detail.recordDays }} 天</span>
    <span>均分 {{ Number(detail.avgScore).toFixed(1) }}</span>
  </div>

  <p class="history-time">
    统计截止
    {{ detail.statisticsEndTime?.replace('T', ' ').slice(0, 16) }}
  </p>

  <p class="history-time">
    最近生成
    {{ detail.updateTime?.replace('T', ' ').slice(0, 16) }}
  </p>

  <div class="detail-section">
    <h3>本周回顾</h3>
    <p>{{ detail.summary }}</p>
  </div>

  <div class="detail-section">
    <h3>下周建议</h3>

    <ul>
      <li
        v-for="(item, index) in detail.suggestions"
        :key="index"
      >
        {{ item }}
      </li>
    </ul>
  </div>

  <p class="history-time">
    内容由 AI 生成，仅供个人情绪回顾参考。
  </p>

  <div class="detail-actions">
    <button
      type="button"
      class="history-delete"
      :disabled="deleting"
      @click="handleDelete"
    >
      {{ deleting ? '正在删除…' : '删除周报' }}
    </button>
  </div>

</div>

<!-- 加载状态 -->
<p v-else-if="loading" class="history-state">
      正在读取历史周报…
    </p>

    <!-- 错误和重试 -->
    <div v-else-if="error" class="history-state">
      <p role="alert">{{ error }}</p>

      <button @click="loadHistory(page)">
        重新加载
      </button>
    </div>

    <!-- 空数据状态 -->
    <div v-else-if="!reports.length" class="history-state">
      <p>还没有保存过情绪周报</p>
      <p>生成第一份周报后，就可以在这里回顾啦。</p>
    </div>

    <template v-else>
      <!-- 历史周报列表 -->
      <article
        v-for="item in reports"
        :key="item.id"
        class="history-card"
      >
        <h3>
          {{ item.weekStart }} 至 {{ item.weekEnd }}
        </h3>

        <div class="history-metrics">
          <span>记录 {{ item.recordCount }} 次</span>
          <span>共 {{ item.recordDays }} 天</span>
          <span>均分 {{ Number(item.avgScore).toFixed(1) }}</span>
        </div>

        <p class="history-summary">
          {{ item.summary }}
        </p>

        <small>
          统计截止 {{ item.statisticsEndTime?.replace('T', ' ').slice(0, 16) }}
        </small>

        <br>

        <small>
          最近生成 {{ item.updateTime?.replace('T', ' ').slice(0, 16) }}
        </small>

        <!-- 查看完整周报 -->
        <div class="history-actions">
            <button
                type="button"
                class="history-view"
                :disabled="detailLoadingId !== null"
                @click="handleDetail(item.id)"
            >
                {{
                detailLoadingId === item.id
                    ? '正在读取…'
                    : '查看详情 →'
                }}
            </button>
        </div>
      </article>

      <!-- 分页 -->
      <div class="history-pagination">
        <button
          :disabled="page <= 1 || detailLoadingId !== null"
          @click="loadHistory(page - 1)"
        >
          上一页
        </button>

        <span>
          {{ page }} / {{ totalPages }}
        </span>

        <button
          :disabled="page >= totalPages || detailLoadingId !== null"
          @click="loadHistory(page + 1)"
        >
          下一页
        </button>
      </div>
    </template>
  </dialog>
</template>

<style scoped>
.report-history {
  width: min(680px, 92vw);
  max-height: 85vh;
  overflow-y: auto;
  padding: 28px;
  border-radius: 24px;
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.history-header h2 {
  margin: 0;
  color: var(--ink);
}

.history-close {
  font-size: 28px;
  background: transparent;
  color: var(--ink);
  cursor: pointer;
}

.history-description {
  margin: 12px 0 24px;
  color: #64796e;
  font-size: 14px;
}

.history-card {
  padding: 20px;
  margin-bottom: 16px;
  background: #f0f5ef;
  border: 1px solid #dce7dc;
  border-radius: 16px;
}

.history-card h3 {
  margin: 0 0 12px;
  color: var(--ink);
  font-size: 17px;
}

.history-metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.history-metrics span {
  padding: 5px 12px;
  background: #dfece2;
  color: #345b4c;
  border-radius: 20px;
  font-size: 13px;
}

.history-summary {
  line-height: 1.8;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.history-card small {
  color: #60766a;
}

.history-state {
  text-align: center;
  padding: 36px 0;
  color: #60766a;
}

.history-pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 18px;
  margin-top: 24px;
}

.history-pagination button {
  background: var(--ink);
  color: white;
  padding: 9px 18px;
  border-radius: 20px;
  cursor: pointer;
}

.history-pagination button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

@media (max-width: 600px) {
  .report-history {
    padding: 18px;
  }

  .history-card {
    padding: 15px;
  }
}

/* 查看详情按钮 */
.history-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.history-view {
  background: #345b4c;
  color: white;
  padding: 9px 18px;
  border-radius: 20px;
  cursor: pointer;
}

.history-view:hover {
  background: #467460;
}

/* 周报详情 */
.history-detail {
  line-height: 1.9;
}

.history-detail h3 {
  color: var(--ink);
}

.history-back {
  background: transparent;
  color: #345b4c;
  padding: 8px 0;
  cursor: pointer;
}

.history-time {
  color: #64796e;
  font-size: 13px;
  margin: 10px 0;
}

.detail-section {
  margin-top: 20px;
  padding: 20px;
  background: #f0f5ef;
  border-radius: 16px;
}

.detail-section h3 {
  margin: 0 0 12px;
}

.detail-section p {
  white-space: pre-line;
  margin: 0;
}

.detail-section ul {
  padding-left: 20px;
  margin: 0;
}

.detail-section li {
  margin-bottom: 10px;
}

.detail-section li::marker {
  color: var(--rust);
}

/* 删除操作 */
.detail-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 24px;
}

.history-delete {
  background: #f9e8e3;
  color: #a34432;
  padding: 10px 20px;
  border-radius: 20px;
  cursor: pointer;
}

.history-delete:hover {
  background: #f4d5cc;
}

.history-error {
  color: #a34432;
  font-size: 14px;
}

.history-view:disabled,
.history-delete:disabled,
.history-back:disabled {
  opacity: 0.6;
  cursor: wait;
}
</style>