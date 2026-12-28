<script setup>
import { ref, computed, watch } from 'vue'
import { init, use } from 'echarts/core'
import { PieChart } from 'echarts/charts'
import { TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getMoodDistribution } from '../api/statistics'
import { moods } from '../preview'

// 按需注册 ECharts 组件
use([PieChart, TooltipComponent, CanvasRenderer])

// 接收父组件传递的统计天数
const props = defineProps({
  days: {
    type: Number,
    default: 7
  }
})

const chartEl = ref(null)
const rows = ref([])
const loading = ref(false)
const error = ref('')

// 与八种心情对应的颜色
const colors = [
  '#f7c566', '#b4ccaf', '#efaa75', '#a8bed2',
  '#c6b8cf', '#e39076', '#c6c7bd', '#abc8c7'
]

// 计算记录总数
const total = computed(() =>
  rows.value.reduce((sum, item) => sum + item.value, 0)
)

let requestId = 0

// 加载心情分布数据
async function loadDistribution() {
  const id = ++requestId

  loading.value = true
  error.value = ''

  try {
    const result = await getMoodDistribution(props.days)

    // 防止旧请求覆盖最新数据
    if (id !== requestId) return

    rows.value = result.data.map(item => ({
      name: item.moodType,
      value: item.recordCount,
      itemStyle: {
        color: colors[moods.indexOf(item.moodType)] ?? '#abc8c7'
      }
    }))
  } catch (e) {
    if (id !== requestId) return

    error.value = e.message || '心情分布加载失败'
  } finally {
    if (id === requestId) {
      loading.value = false
    }
  }
}

// 首次进入页面及切换统计范围时加载数据
watch(
  () => props.days,
  loadDistribution,
  { immediate: true }
)

// 等待页面元素渲染完成后绘制环形图
watch(
  [chartEl, rows],
  ([el, items], _, onCleanup) => {
    if (!el) return

    const chart = init(el)

    chart.setOption({
      tooltip: {
        trigger: 'item',
        confine: true,
        formatter: '{b}：{c} 次（{d}%）'
      },
      series: [
        {
          type: 'pie',
          radius: ['60%', '88%'],
          percentPrecision: 1,
          label: {
            show: false
          },
          itemStyle: {
            borderColor: '#fcfaf5',
            borderWidth: 2
          },
          data: items
        }
      ]
    })

    // 容器大小变化时自动调整图表
    const observer = new ResizeObserver(() => {
      chart.resize()
    })

    observer.observe(el)

    // 销毁旧图表，释放资源
    onCleanup(() => {
      observer.disconnect()
      chart.dispose()
    })
  },
  { flush: 'post' }
)
</script>

<template>
  <section class="statistics-panel">
    <h2>心情分布</h2>

    <div v-if="loading" class="statistics-state">
      正在加载心情分布…
    </div>

    <div v-else-if="error" class="statistics-state">
      <p>{{ error }}</p>
      <button type="button" @click="loadDistribution">
        重新加载
      </button>
    </div>

    <div v-else-if="!total" class="statistics-state">
      近 {{ days }} 天暂无心情记录
    </div>

    <div v-else class="mood-breakdown">
      <div class="mood-ring">
        <div ref="chartEl" class="mood-ring-chart"></div>

        <div class="mood-ring-total">
          <strong>{{ total }}</strong>
          <small>条记录</small>
        </div>
      </div>

      <ul class="mood-legend">
        <li v-for="item in rows" :key="item.name">
          <i :style="{ backgroundColor: item.itemStyle.color }"></i>

          <span>{{ item.name }}</span>

          <small>{{ item.value }} 次</small>

          <b>{{ (item.value * 100 / total).toFixed(1) }}%</b>
        </li>
      </ul>
    </div>
  </section>
</template>