<script setup>
import { ref, watch } from 'vue'
import { init, use } from 'echarts/core'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getFactorStatistics } from '../api/statistics'

// 注册柱状图及相关组件
use([BarChart, GridComponent, TooltipComponent, CanvasRenderer])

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

let requestId = 0

// 查询影响因素统计数据
async function loadFactors() {
  const id = ++requestId

  loading.value = true
  error.value = ''

  try {
    const result = await getFactorStatistics(props.days)

    if (id !== requestId) return

    rows.value = result.data
  } catch (e) {
    if (id !== requestId) return

    error.value = e.message || '影响因素加载失败'
  } finally {
    if (id === requestId) {
      loading.value = false
    }
  }
}

// 监听统计范围变化
watch(
  () => props.days,
  loadFactors,
  { immediate: true }
)

// 绘制横向柱状图
watch(
  [chartEl, rows],
  ([el, items], _, onCleanup) => {
    if (!el) return

    const chart = init(el)

    chart.setOption({
      tooltip: {
        trigger: 'item',
        confine: true,
        renderMode: 'richText',
        formatter(params) {
          const item = items[params.dataIndex]

          return `${item.tagName}\n记录次数：${item.recordCount} 次\n平均评分：${Number(item.averageScore).toFixed(1)} 分`
        }
      },

      grid: {
        left: 55,
        right: 55,
        top: 10,
        bottom: 30
      },

      // 横轴表示记录次数
      xAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: {
          lineStyle: {
            color: '#e4e7df',
            type: 'dashed'
          }
        }
      },

      // 纵轴表示因素标签
      yAxis: {
        type: 'category',
        inverse: true,
        data: items.map(item => item.tagName),
        axisLine: {
          show: false
        },
        axisTick: {
          show: false
        },
        axisLabel: {
          color: '#294b43',
          interval: 0
        }
      },

      series: [
        {
          type: 'bar',
          barMaxWidth: 20,

          data: items.map(item => item.recordCount),

          itemStyle: {
            color: '#86aa91',
            borderRadius: [0, 6, 6, 0]
          },

          label: {
            show: true,
            position: 'right',
            formatter: '{c} 次',
            color: '#294b43'
          }
        }
      ]
    })

    // 图表自适应容器大小
    const observer = new ResizeObserver(() => {
      chart.resize()
    })

    observer.observe(el)

    // 释放图表资源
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
    <h2>影响因素</h2>

    <div v-if="loading" class="statistics-state">
      正在加载影响因素…
    </div>

    <div v-else-if="error" class="statistics-state">
      <p>{{ error }}</p>
      <button type="button" @click="loadFactors">
        重新加载
      </button>
    </div>

    <div v-else-if="!rows.length" class="statistics-state">
      近 {{ days }} 天暂无影响因素记录
    </div>

    <template v-else>
      <div
        ref="chartEl"
        class="factor-chart"
        :style="{ height: `${Math.max(240, rows.length * 36 + 40)}px` }"
      ></div>

      <p class="factor-note">
        每条记录可选择多个标签，统计结果仅反映标签出现频次。
      </p>
    </template>
  </section>
</template>