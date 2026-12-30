<script setup>
defineProps({ index: Number })
// 顺序与心情列表一致，每种表情用独立的眼睛和嘴型。
const colors = [
  '#f7c566',
  '#b4ccaf',
  '#efaa75',
  '#a8bed2',
  '#c6b8cf',
  '#e39076',
  '#c6c7bd',
  '#abc8c7'
]
const eyes = [
  'M14 23q3-8 7 0m10 0q4-8 7 0',
  'M13 21q4 6 9 0m8 0q4 6 9 0',
  'M14 18l7 4-7 3m24-7-7 4 7 3',
  'M13 22l7-4m12 0 7 4M18 24v2m16-2v2',
  'M13 18l7-3m12 0 7 3M18 22v3m16-3v3',
  'M12 17l9 4m10 0 9-4M18 22v2m16-2v2',
  'M13 23h8m10 0h8',
  'M17 21v3m18-3v3M13 15h6m14 2 6-3'
]
const mouths = [
  'M19 29q7 10 14 0',
  'M22 31q4 4 8 0',
  'M18 29h16q-8 16-16 0Z',
  'M21 35q5-7 10 0',
  'M19 33l4-3 4 3 4-3 3 3',
  'M20 34q6-6 12 0',
  'M23 33h6',
  'M24 32a2 2 0 1 0 4 0a2 2 0 1 0-4 0'
]
</script>
<template>
  <svg viewBox="0 0 52 52" aria-hidden="true">
    <path d="M25 3C38 1 50 12 49 26S40 50 25 49S2 41 3 26S11 5 25 3" :fill="colors[index]" />
    <path
      d="M25 5C39 3 48 13 47 26S39 48 25 47S4 39 5 25S12 6 25 5Z"
      fill="none"
      stroke="#333932"
      stroke-width="1.5"
    />
    <g
      stroke="#333932"
      stroke-width="2.6"
      stroke-linecap="round"
      stroke-linejoin="round"
      fill="none"
    >
      <path :d="eyes[index]" />
      <path :d="mouths[index]" :fill="index === 2 ? '#743f32' : 'none'" />
    </g>
    <path v-if="index === 3" d="M13 26q-8 11 0 11t0-11" fill="#e4f6ff" />
  </svg>
</template>
