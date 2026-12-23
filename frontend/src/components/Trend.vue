<script setup>
import { computed } from 'vue'
import { dayKey } from '../preview'
const props = defineProps({ entries:Array, days:Number })

// 按记录等权求日均分，缺失日期断开折线。
const points = computed(()=>Array.from({length:props.days},(_,i)=>{
  const key = dayKey(Date.now()-(props.days-1-i)*86400000)
  const list = props.entries.filter(e=>dayKey(e.time)===key)
  const avg = list.length?list.reduce((sum,e)=>sum+e.score,0)/list.length:null
  return {x:36+i*424/(props.days-1),y:166-avg*15,key,avg}
}))
const paths = computed(()=>{
  const groups = []
  points.value.forEach((p,i)=>{
    if(p.avg===null) return
    if(!i || points.value[i-1].avg===null) groups.push([])
    groups.at(-1).push(p)
  })
  return groups.map(group=>{
    let d = 'M'+group[0].x+' '+group[0].y
    for(let i=1;i<group.length;i++){
      const a=group[i-1], b=group[i], mid=(a.x+b.x)/2
      d+=' C'+mid+' '+a.y+' '+mid+' '+b.y+' '+b.x+' '+b.y
    }
    return {d,area:d+' V166 H'+group[0].x+' Z'}
  })
})
</script>
<template>
  <svg viewBox="0 0 490 202" class="chart" role="img" :aria-label="'近'+days+'天心情评分'">
    <defs><linearGradient id="shade" x2="0" y2="1"><stop stop-color="#94ada6" stop-opacity=".32"/><stop offset="1" stop-color="#94ada6" stop-opacity=".02"/></linearGradient></defs>
    <g v-for="n in [0,2,4,6,8,10]" :key="n">
      <text x="10" :y="170-15*n">{{n}}</text>
      <path :d="'M36 '+(166-15*n)+'H460'" stroke="#e3ebe6" stroke-dasharray="4 4"/>
    </g>
    <g v-for="line in paths" :key="line.d">
      <path :d="line.area" fill="url(#shade)"/><path :d="line.d" fill="none" stroke="#365c5a" stroke-width="3"/>
    </g>
    <g v-for="(p,i) in points" :key="p.key">
      <circle v-if="p.avg!==null" :cx="p.x" :cy="p.y" r="4.5" fill="white" stroke="#365c5a" stroke-width="2.5"><title>{{p.key}} · {{p.avg.toFixed(1)}} 分</title></circle>
      <text v-if="days===7 || i%5===0" :x="p.x" y="193">{{p.key.slice(5).replace('-','/')}}</text>
    </g>
  </svg>
</template>
