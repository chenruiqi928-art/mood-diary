<script setup>
import { computed } from 'vue'
const props = defineProps({
  data: { type: Array, required: true },
  days: { type: Number, required: true }
})

// 后端已按东八区自然日补齐日期，空值占据横轴位置，但不绘制评分点。
const points = computed(() =>
  props.data.map(({ date, averageScore }, index) => ({
    key: date,
    avg: averageScore,
    x: 36 + (index * 424) / (props.days - 1),
    y: averageScore === null ? null : 166 - averageScore * 15
  }))
)

// 缺失日期会把曲线切成独立片段。每段单独闭合填充区，避免跨过空白日连线。
const paths = computed(() => {
  const groups = []
  points.value.forEach((p, i) => {
    if (p.avg === null) return
    if (!i || points.value[i - 1].avg === null) groups.push([])
    groups.at(-1).push(p)
  })
  return groups.map((group) => {
    let d = 'M' + group[0].x + ' ' + group[0].y
    for (let i = 1; i < group.length; i++) {
      const a = group[i - 1],
        b = group[i],
        mid = (a.x + b.x) / 2
      d += ' C' + mid + ' ' + a.y + ' ' + mid + ' ' + b.y + ' ' + b.x + ' ' + b.y
    }
    return { d, area: d + ' V166 H' + group[0].x + ' Z' }
  })
})
</script>
<template>
  <svg viewBox="0 0 490 202" class="chart" role="img" :aria-label="'近' + days + '天心情评分'">
    <defs>
      <linearGradient id="shade" x2="0" y2="1">
        <stop stop-color="#94ada6" stop-opacity=".32" />
        <stop offset="1" stop-color="#94ada6" stop-opacity=".02" />
      </linearGradient>
    </defs>
    <g v-for="n in [0, 2, 4, 6, 8, 10]" :key="n">
      <text x="10" :y="170 - 15 * n">{{ n }}</text>
      <path :d="'M36 ' + (166 - 15 * n) + 'H460'" stroke="#e3ebe6" stroke-dasharray="4 4" />
    </g>
    <g v-for="line in paths" :key="line.d">
      <path :d="line.area" fill="url(#shade)" />
      <path :d="line.d" fill="none" stroke="#365c5a" stroke-width="3" />
    </g>
    <g v-for="(p, i) in points" :key="p.key">
      <circle
        v-if="p.avg !== null"
        :cx="p.x"
        :cy="p.y"
        r="4.5"
        fill="white"
        stroke="#365c5a"
        stroke-width="2.5"
      >
        <title>{{ p.key }} · {{ p.avg.toFixed(1) }} 分</title>
      </circle>
      <text v-if="days === 7 || i % 5 === 0 || i === days - 1" :x="p.x" y="193">
        {{ p.key.slice(5).replace('-', '/') }}
      </text>
    </g>
  </svg>
</template>
