import { onMounted, onUnmounted, ref } from 'vue'
import { dayKey } from '../preview.js'

// 与后端共用东八区自然日。后台标签页的定时器可能延迟，恢复可见时再校准。
export function useShanghaiToday() {
  const today = ref(dayKey())
  let timer

  // 每次按当前时刻重新计算距离次日零点的时长，防止休眠后定时器逐日偏移。
  function syncDate() {
    clearTimeout(timer)
    const now = Date.now()
    today.value = dayKey(now)
    const midnight = Date.parse(today.value + 'T00:00:00+08:00')
    timer = setTimeout(syncDate, midnight + 86400000 - now)
  }

  // 浏览器从后台或页面缓存恢复时，立即补上错过的日期变化。
  function resume() {
    if (!document.hidden) syncDate()
  }

  onMounted(() => {
    syncDate()
    document.addEventListener('visibilitychange', resume)
    window.addEventListener('pageshow', resume)
  })

  onUnmounted(() => {
    clearTimeout(timer)
    document.removeEventListener('visibilitychange', resume)
    window.removeEventListener('pageshow', resume)
  })

  return today
}
