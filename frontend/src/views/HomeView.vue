<script setup>
import { ref,computed } from 'vue'
import { ChevronDown, ChevronRight, ChevronLeft, X, Sunrise } from 'lucide-vue-next'
import { dayKey, clock, moods, examples } from '../preview'
import DiaryForm from '../components/DiaryForm.vue'
import MoodFace from '../components/MoodFace.vue'
import Trend from '../components/Trend.vue'
import { useUserStore } from '../stores/user'
import { useRouter } from 'vue-router'


const nav = ['今日','我的日记','心情日历','情绪统计']
const tab = ref(0)
const entries = ref(examples())
const today = dayKey()
const date = new Date(today)
const monthName = date.toLocaleString('en',{month:'long',timeZone:'UTC'})
// 获取用户状态管理实例
const userStore = useUserStore()

// 获取路由实例
const router = useRouter()

// 获取当前登录用户的昵称
const name = computed(() =>
  userStore.userInfo?.nickname || '用户'
)

// 获取当前登录用户的用户名
const username = computed(() =>
  userStore.userInfo?.username || ''
)

// 退出登录状态
const loggingOut = ref(false)

const menu = ref(false)
const dialog = ref()
const detail = ref()
const query = ref('')
const days = ref(7)
const selected = ref(today)
const month = ref(today.slice(0,7))
const message = ref('')
let timer

// 用 UTC 操作已转换好的日历日期，避免浏览器时区造成日期偏移。
const first = computed(()=>new Date(month.value+'-01'))
const cells = computed(()=>new Date(Date.UTC(first.value.getUTCFullYear(),first.value.getUTCMonth()+1,0)).getUTCDate())
function moveMonth(step){
  const next = new Date(first.value)
  next.setUTCMonth(next.getUTCMonth()+step)
  month.value = next.toISOString().slice(0,7)
  selected.value = month.value+'-01'
}
function key(n){return month.value+'-'+String(n).padStart(2,'0')}
function onDay(day){return entries.value.filter(e=>dayKey(e.time)===day)}
// 数据按时间倒序，同频时保留最新出现的心情。
function representative(n){
  const list=onDay(key(n))
  const count=m=>list.filter(e=>e.mood===m).length
  return list.map(e=>e.mood).sort((a,b)=>count(b)-count(a))[0]
}
function average(list){
  return list.length?(list.reduce((s,e)=>s+e.score,0)/list.length).toFixed(1):'—'
}
const monthAvg = computed(()=>average(entries.value.filter(e=>dayKey(e.time).startsWith(today.slice(0,7)))))
const shown = computed(()=>{
  if(tab.value===0)return entries.value.slice(0,5)
  if(tab.value===2)return onDay(selected.value)
  return entries.value.filter(e=>(e.title+e.body+moods[e.mood]).includes(query.value.trim()))
})
function open(entry){
  menu.value=false
  detail.value=entry
  dialog.value.showModal()
}
function save(entry){
  entries.value.unshift(entry)
  message.value='已加入预览，刷新后恢复示例'
  clearTimeout(timer)
  timer=setTimeout(()=>message.value='',3000)
}
// 处理退出登录
async function handleLogout() {

  // 防止重复点击
  if (loggingOut.value) {
    return
  }

  loggingOut.value = true

  try {

    // 调用 Pinia 中的退出登录方法
    await userStore.logoutUser()

  } catch (error) {

    // 401 表示当前凭证已经失效
    if (error.response?.status !== 401) {
      alert('本地已退出，服务器令牌撤销失败，请稍后重试')
    }

  } finally {

    // 关闭下拉菜单
    menu.value = false

    loggingOut.value = false

    // 返回登录页面
    await router.replace('/login')
  }
}
</script>

<template>
  <header @keydown.esc="menu=false">
    <div class="wrap bar">
      <button class="brand" @click="tab=0"><Sunrise/>心晴日记</button>
      <nav><button v-for="(label,i) in nav" :key="label" :class="{active:tab===i}" @click="tab=i;query='';menu=false">{{label}}</button></nav>
      <div class="account">
        <button @click="menu=!menu" :aria-expanded="menu"><span class="avatar">{{Array.from(name)[0]}}</span><b>{{name}}</b><ChevronDown/></button>
        <div v-if="menu" class="menu card">

  <!-- 当前登录用户名 -->
  <small>账号：{{ username }}</small>

  <!-- 退出登录 -->
  <button
    class="logout-button"
    :disabled="loggingOut"
    @click="handleLogout"
  >
    {{ loggingOut ? '退出中...' : '退出登录' }}
  </button>

</div>
      </div>
    </div>
  </header>
  <section v-if="tab===0" class="cover" @click="menu=false">
    <div class="wrap date">
      <strong>{{today.slice(8)}}</strong>
      <div>{{monthName}} {{date.getUTCFullYear()}}<small>星期{{'日一二三四五六'[date.getUTCDay()]}}</small></div>
      <a href="https://unsplash.com/photos/zAjdgNXsMeg" target="_blank" rel="noopener">© Luca Bravo</a>
    </div>
  </section>
  <main class="wrap" :class="{home:tab===0}" @click="menu=false">
    <DiaryForm v-show="tab===0" @save="save"/>
    <section class="card" v-if="tab===2">
      <div class="row"><h2>心情日历</h2><button @click="moveMonth(-1)" aria-label="上个月"><ChevronLeft/></button>{{month}}<button @click="moveMonth(1)" aria-label="下个月"><ChevronRight/></button></div>
      <div class="calendar">
        <span v-for="d in '一二三四五六日'" :key="d">{{d}}</span>
        <button v-for="n in cells" :key="n" :style="{gridColumnStart:n===1?(first.getUTCDay()||7):'auto'}" :class="{active:selected===key(n)}" @click="selected=key(n)">
          {{n}}<MoodFace v-if="representative(n)!=null" :index="representative(n)"/>
        </button>
      </div>
    </section>
    <div class="sections">
      <section class="trend" v-if="tab===0||tab===3">
        <div class="row">
          <h2>情绪趋势</h2>
          <button v-if="tab===0" class="muted" @click="tab=3;days=7">近 7 天 <ChevronRight/></button>
          <select v-else v-model.number="days" aria-label="统计范围"><option value="7">近 7 天</option><option value="30">近 30 天</option></select>
        </div>
        <Trend :entries="entries" :days="tab===0?7:days"/>
        <div class="summary">累计记录 <b>{{entries.length}} 次</b>　 本月平均 <b>{{monthAvg}} 分</b></div>
      </section>
      <section class="recent" v-if="tab!==3">
        <div class="row">
          <h2>{{['最近日记','我的日记',selected][tab]}}</h2>
          <button v-if="tab===0" class="muted" @click="tab=1;query=''">查看全部<ChevronRight/></button>
          <input v-if="tab===1" v-model="query" placeholder="搜索日记或心情" aria-label="搜索">
          <small v-if="tab===2">日均评分 {{average(shown)}}</small>
        </div>
        <button class="entry" v-for="entry in shown" :key="entry.time" @click="open(entry)">
          <time>{{dayKey(entry.time)===today?'今天':dayKey(entry.time).slice(5).replace('-','/')}}<small>{{clock(entry.time)}}</small></time>
          <div><b>{{entry.title||entry.body||'快速记录'}}</b>
            <p v-if="entry.title">{{entry.body}}</p>
            <small><MoodFace :index="entry.mood"/>{{moods[entry.mood]}} · {{entry.score}} 分　{{entry.tags.map(tag=>'#'+tag).join(' ')}}</small>
          </div>
        </button>
        <p v-if="!shown.length">没有找到记录</p>
      </section>
    </div>
    <footer>演示模式 · 仅供试用，刷新后恢复示例数据</footer>
  </main>
  <dialog ref="dialog">
    <div class="row"><h2>{{detail?'日记详情':'修改昵称'}}</h2><button aria-label="关闭" @click="dialog.close()"><X/></button></div>
    <article v-if="detail">
      <MoodFace :index="detail.mood"/>{{moods[detail.mood]}} · {{detail.score}} 分
      <small>{{dayKey(detail.time)}} {{clock(detail.time)}}　{{detail.tags.join('、')}}</small>
      <h3>{{detail.title}}</h3><p>{{detail.body||'快速记录，暂无正文'}}</p>
    </article>
    
  </dialog>
  <div v-if="message" role="status">{{message}}</div>
</template>

