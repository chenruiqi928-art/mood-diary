<script setup>
import { ref, onMounted, watch } from 'vue'
import { init, use } from 'echarts/core'
import { HeatmapChart } from 'echarts/charts'
import {
  CalendarComponent,
  TooltipComponent,
  VisualMapComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { dayKey } from '../preview'
import {
  getYearlyHeatmap,
  getRecordStreak
} from '../api/statistics'

// 按需注册年度热力图所需组件
use([
  HeatmapChart,
  CalendarComponent,
  TooltipComponent,
  VisualMapComponent,
  CanvasRenderer
])

// 热力图容器
const chartEl = ref(null)


// 点击热力图日期时通知父组件
const emit = defineEmits(['select-date'])

// 获取东八区当前年份
const currentYear = Number(dayKey().slice(0, 4))

// 当前选择的年份
const selectedYear = ref(currentYear)

// 年度热力图数据
const heatmapData = ref([])

// 连续记录统计
const streakData = ref({
  currentStreak: 0,
  longestStreak: 0,
  totalDays: 0
})

// 热力图加载状态
const loading = ref(false)
const error = ref('')

// 连续记录加载状态
const streakLoading = ref(false)
const streakError = ref('')

// 防止快速切换年份时旧请求覆盖新数据
let requestId = 0

/**
 * 加载指定年份的情绪热力图数据
 */
async function loadHeatmap() {
  const id = ++requestId

  loading.value = true
  error.value = ''
  heatmapData.value = []

  try {
    const result = await getYearlyHeatmap(selectedYear.value)

    if (id !== requestId) return

    heatmapData.value = result.data
  } catch (e) {
    if (id !== requestId) return

    error.value = e.message || '年度情绪数据加载失败'
  } finally {
    if (id === requestId) {
      loading.value = false
    }
  }
}

/**
 * 加载用户连续记录统计
 * 全部历史记录参与计算，不受年份切换影响
 */
async function loadStreak() {
  streakLoading.value = true
  streakError.value = ''

  try {
    const result = await getRecordStreak()

    streakData.value = result.data
  } catch (e) {
    streakError.value = e.message || '连续记录统计加载失败'
  } finally {
    streakLoading.value = false
  }
}

/**
 * 切换到上一年
 */
function previousYear() {
  if (selectedYear.value <= 1000) return

  selectedYear.value--

  loadHeatmap()
}

/**
 * 切换到下一年
 * 不允许查看未来年份
 */
function nextYear() {
  if (selectedYear.value >= currentYear) return

  selectedYear.value++

  loadHeatmap()
}

/**
 * 组件首次加载时并行请求两组数据
 */
onMounted(() => {
  loadHeatmap()
  loadStreak()
})

/**
 * 监听容器和年度数据变化
 * 数据加载完成后绘制年度情绪热力图
 */
watch(
  [chartEl, heatmapData, selectedYear],
  ([el, records, year], _, onCleanup) => {

    if (!el) return

    const chart = init(el)

    // 转换为 ECharts 热力图数据格式
    const data = records.map(item => [
      item.date,
      item.averageScore,
      item.recordCount
    ])

    chart.setOption({

      // 关闭动画，避免年份切换时闪烁
      animation: false,

      // 鼠标悬停提示
      tooltip: {
        trigger: 'item',
        confine: true,
        backgroundColor: '#fffdf8',
        borderColor: '#dce5dd',

        textStyle: {
          color: '#365c5a'
        },

        formatter(params) {
          const [date, score, count] = params.value

          return `
            <strong>${date}</strong><br/>
            平均心情：${Number(score).toFixed(1)} 分<br/>
            记录次数：${count} 次
          `
        }
      },

      // 根据每日平均评分映射颜色
      visualMap: {
        show: false,
        type: 'piecewise',
        dimension: 1,

        pieces: [
          { lte: 2, color: '#d99587' },
          { gt: 2, lte: 4, color: '#efb58e' },
          { gt: 4, lte: 6, color: '#ead18b' },
          { gt: 6, lte: 8, color: '#a9c9ad' },
          { gt: 8, color: '#4f8872' }
        ]
      },

      // 年度日历坐标系
      calendar: {
        range: String(year),

        top: 35,
        left: 35,
        right: 12,

        cellSize: ['auto', 18],

        // 隐藏默认年份标签
        yearLabel: {
          show: false
        },

        // 星期标签
        dayLabel: {
          firstDay: 1,
          nameMap: [
            '日', '一', '二', '三',
            '四', '五', '六'
          ],
          color: '#799087',
          fontSize: 12
        },

        // 月份标签
        monthLabel: {
          nameMap: [
            '1月', '2月', '3月', '4月',
            '5月', '6月', '7月', '8月',
            '9月', '10月', '11月', '12月'
          ],
          color: '#668078',
          fontSize: 12
        },

        // 隐藏月份分割线
        splitLine: {
          show: false
        },

        // 没有记录的日期使用浅灰色
        itemStyle: {
          color: '#e9ede7',
          borderWidth: 2,
          borderColor: '#fcfaf5'
        }
      },

      // 热力图数据系列
      series: [
        {
          type: 'heatmap',
          coordinateSystem: 'calendar',
          data,

          itemStyle: {
            borderWidth: 2,
            borderColor: '#fcfaf5'
          },

          // 鼠标悬停时突出显示
          emphasis: {
            itemStyle: {
              borderColor: '#365c5a',
              borderWidth: 2
            }
          }
        }
      ]
    })

    // 点击有记录的日期，通知父组件打开日历
    chart.on('click', params => {
      emit('select-date', params.value[0])
    })

    // 容器尺寸变化时自动适配
    const observer = new ResizeObserver(() => {
      chart.resize()
    })

    observer.observe(el)

    // 组件销毁或重新绘制时释放资源
    onCleanup(() => {
      observer.disconnect()
      chart.dispose()
    })
  },
  { flush: 'post' }
)
</script>

<template>
  <section class="yearly-heatmap">

    <!-- 标题与年份切换 -->
    <div class="heatmap-header">
      <div>
        <h2>情绪足迹</h2>
        <p>每一次记录，都是认识自己的过程。</p>
      </div>

      <div class="year-switch">
        <button
          type="button"
          aria-label="上一年"
          :disabled="selectedYear <= 1000"
          @click="previousYear"
        >
          <ChevronLeft />
        </button>

        <strong>{{ selectedYear }} 年</strong>

        <button
          type="button"
          aria-label="下一年"
          :disabled="selectedYear >= currentYear"
          @click="nextYear"
        >
          <ChevronRight />
        </button>
      </div>
    </div>

    <!-- 连续记录统计 -->
    <div v-if="streakLoading" class="heatmap-state">
      正在加载记录统计…
    </div>

    <div v-else-if="streakError" class="heatmap-state">
      <p>{{ streakError }}</p>
      <button type="button" @click="loadStreak">
        重新加载
      </button>
    </div>

    <div v-else class="streak-grid">

      <div class="streak-item">
        <span>当前连续记录</span>
        <div>
          <strong>{{ streakData.currentStreak }}</strong>
          <small>天</small>
        </div>
      </div>

      <div class="streak-item">
        <span>最长连续记录</span>
        <div>
          <strong>{{ streakData.longestStreak }}</strong>
          <small>天</small>
        </div>
      </div>

      <div class="streak-item">
        <span>累计记录天数</span>
        <div>
          <strong>{{ streakData.totalDays }}</strong>
          <small>天</small>
        </div>
      </div>

    </div>

    <!-- 年度热力图 -->
    <div v-if="loading" class="heatmap-state" role="status">
      正在加载情绪足迹…
    </div>

    <div v-else-if="error" class="heatmap-state" role="alert">
      <p>{{ error }}</p>
      <button type="button" @click="loadHeatmap">
        重新加载
      </button>
    </div>

    <div v-else>

      <!-- 小屏幕允许横向滚动 -->
      <div class="heatmap-scroll">
        <div
          ref="chartEl"
          class="heatmap-chart"
          :aria-label="`${selectedYear}年情绪热力图`"
        ></div>
      </div>

      <!-- 图表底部说明 -->
      <div class="heatmap-footer">

        <p v-if="heatmapData.length">
          这一年，你已记录了
          <b>{{ heatmapData.length }}</b> 天心情
        </p>

        <p v-else>
          这一年还没有留下情绪足迹
        </p>

        <!-- 颜色图例 -->
        <div class="heatmap-legend">
          <i style="background: #e9ede7"></i>
          <span>无记录</span>

          <span>低落</span>

          <i style="background: #d99587"></i>
          <i style="background: #efb58e"></i>
          <i style="background: #ead18b"></i>
          <i style="background: #a9c9ad"></i>
          <i style="background: #4f8872"></i>

          <span>愉悦</span>
        </div>

      </div>

    </div>
  </section>
</template>

<style scoped>
/* 年度热力图整体容器 */
.yearly-heatmap {
  min-width: 0;
  margin-bottom: 40px;
  padding-bottom: 36px;
  border-bottom: 1px solid var(--line);
}

/* 标题区域 */
.heatmap-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.heatmap-header h2 {
  color: var(--ink);
}

.heatmap-header p {
  margin-top: 8px;
  color: #71857c;
  font-size: 14px;
}

/* 年份切换 */
.year-switch {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}

.year-switch strong {
  font-family: var(--serif);
  font-size: 19px;
  color: var(--ink);
}

.year-switch button {
  width: 34px;
  height: 34px;
  border: 1px solid #dce5dd;
  border-radius: 50%;
  color: var(--ink);
  transition: background 0.2s;
}

.year-switch button:hover:not(:disabled) {
  background: #e7eee6;
}

.year-switch button:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

/* 连续记录统计区域 */
.streak-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  background: #eef2eb;
  border-radius: 18px;
  padding: 24px 0;
  margin-bottom: 26px;
}

.streak-item {
  text-align: center;
}

.streak-item + .streak-item {
  border-left: 1px solid #d5dfd5;
}

.streak-item span {
  font-size: 14px;
  color: #647b70;
}

.streak-item div {
  margin-top: 6px;
}

.streak-item strong {
  font-family: Georgia, serif;
  font-size: 36px;
  line-height: 1.2;
  color: var(--ink);
}

.streak-item small {
  margin-left: 6px;
  font-size: 14px;
  color: #70867c;
}

/* 热力图容器 */
.heatmap-scroll {
  width: 100%;
  overflow-x: auto;
}

.heatmap-chart {
  width: 100%;
  min-width: 780px;
  height: 180px;
}

/* 图表底部 */
.heatmap-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 12px;
  color: #71857c;
  font-size: 13px;
}

.heatmap-footer b {
  color: var(--ink);
  font-size: 16px;
}

/* 颜色图例 */
.heatmap-legend {
  display: flex;
  align-items: center;
  gap: 5px;
}

.heatmap-legend span {
  margin: 0 4px;
  font-size: 12px;
}

.heatmap-legend i {
  display: block;
  width: 13px;
  height: 13px;
  border-radius: 3px;
}

/* 加载及错误提示 */
.heatmap-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  min-height: 120px;
  color: #71857c;
}

.heatmap-state button {
  color: var(--ink);
  text-decoration: underline;
}

/* 手机端适配 */
@media (max-width: 640px) {
  .heatmap-header {
    flex-wrap: wrap;
  }

  .streak-grid {
    padding: 18px 0;
    border-radius: 14px;
  }

  .streak-item span {
    font-size: 12px;
  }

  .streak-item strong {
    font-size: 28px;
  }

  .streak-item small {
    font-size: 12px;
    margin-left: 3px;
  }

  .heatmap-footer {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>