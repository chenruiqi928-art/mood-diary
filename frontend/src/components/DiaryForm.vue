<script setup>
import { ref, onMounted } from 'vue'
import { Tag, PenLine, ArrowRight, ChevronDown } from 'lucide-vue-next'
import MoodFace from './MoodFace.vue'
import { moods } from '../preview'
import { getTags } from '../api/tags'

const emit = defineEmits(['save'])
const full = ref(false)
const expanded = ref(false)
const mood = ref(0)
const score = ref(8)
const tags = ref([])
const selected = ref([])
const loading = ref(false)
const failed = ref(false)
const title = ref('')
const body = ref('')

// 公共接口离线时仍可用示例标签试填。
async function loadTags() {
  loading.value = true
  failed.value = false
  try {
    tags.value = (await getTags()).map(t=>t.tagName)
  } catch {
    failed.value = true
    tags.value = '学习 工作 家庭 感情 朋友 运动 睡眠 健康 美食 娱乐 天气 其他'.split(' ')
  } finally {
    loading.value = false
  }
}
onMounted(loadTags)

// 快速模式不提交隐藏的正文。只在保存成功后清空草稿。
function save() {
  if (full.value && !body.value.trim()) return
  emit('save',{mood:mood.value,score:score.value,tags:[...selected.value],
    title:full.value?title.value.trim():'',body:full.value?body.value.trim():'',time:Date.now()})
  selected.value = []
  body.value = title.value = ''
  expanded.value = full.value = false
}
</script>
<template>
  <form class="card" @submit.prevent="save">
    <div class="row">
      <h2>{{ full?'写日记':'此刻的心情' }}</h2>
      <button type="button" class="link" @click="full=!full"><PenLine/>{{ full?'切回快速记录':'写完整日记' }}</button>
    </div>
    <div class="moods">
      <button v-for="(name,i) in moods" :key="name" type="button" :aria-pressed="mood===i" @click="mood=i">
        <MoodFace :index="i"/>{{ name }}
      </button>
    </div>
    <div class="writing">
      <input v-if="full" v-model="title" placeholder="标题（选填）" maxlength="100" aria-label="标题">
      <button v-if="!full" type="button" class="start" @click="full=true;$nextTick(()=>$refs.editor.focus())">今天发生了什么？</button>
      <textarea v-else ref="editor" v-model="body" rows="5" placeholder="发生了什么？写下你的感受…" maxlength="5000" required aria-label="正文"></textarea>
      <small v-if="full">{{ body.trim()?'':'请输入正文 · ' }}{{ body.length }} / 5000</small>
    </div>
    <div class="actions">
      <label>心情评分 <strong>{{ score }} 分</strong>
        <input type="range" min="1" max="10" v-model.number="score" :style="{'--progress':(score-1)/9*100+'%'}">
      </label>
      <button type="button" :aria-expanded="expanded" @click="expanded=!expanded"><Tag/>影响因素{{ selected.length?' ('+selected.length+')':'' }}<ChevronDown/></button>
      <button class="primary" :disabled="full&&!body.trim()">{{ full?'保存日记':'快速记录' }}<ArrowRight/></button>
    </div>
    <div v-if="expanded" class="tags">
      <small v-if="loading">正在加载…</small>
      <template v-else>
        <small v-if="failed">接口离线，使用示例标签 <button type="button" class="link" @click="loadTags">重试</button></small>
        <small v-if="!tags.length">暂无标签</small>
        <label v-for="tag in tags" :key="tag"><input type="checkbox" v-model="selected" :value="tag">{{ tag }}</label>
        <button type="button" v-if="selected.length" @click="selected=[]">清空</button>
      </template>
    </div>
  </form>
</template>
