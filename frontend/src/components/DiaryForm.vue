<script setup>
import { ref, onMounted } from 'vue'
import { Tag, PenLine, ArrowRight, ChevronDown } from 'lucide-vue-next'
import MoodFace from './MoodFace.vue'
import { moods } from '../preview'
import { getTags } from '../api/tags'
import { createDiary, updateDiary } from '../api/diary'

// 接收父组件传入的日记详情
const props = defineProps({
  // 新增时为空，编辑时传入原始日记
  diary: {
    type: Object,
    default: null
  }
})

// 向父组件发送保存和取消事件
const emit = defineEmits(['save', 'cancel', 'saving'])
// 是否处于编辑模式
const isEdit = props.diary !== null

// 是否为完整日记
const full = ref(props.diary?.recordType === 1)

// 编辑时默认展开标签区域
const expanded = ref(isEdit)

// 心情
const mood = ref(props.diary?.mood ?? 0)

// 心情评分
const score = ref(props.diary?.score ?? 8)

// 所有可用标签
const tags = ref([])

// 已选择的标签ID
const selected = ref([...(props.diary?.tagIds ?? [])])

// 标签加载状态
const loading = ref(false)

// 标签加载失败状态
const failed = ref(false)

// 日记标题
const title = ref(props.diary?.title ?? '')

// 日记正文
const body = ref(props.diary?.body ?? '')
// 日记保存状态
const saving = ref(false)

// 保存失败提示
const errorMessage = ref('')

// 从数据库加载影响因素标签
async function loadTags() {
  loading.value = true
  failed.value = false

  try {
    // 保留完整的标签对象，包括ID和名称
    tags.value = await getTags()
  } catch {
    failed.value = true
    tags.value = []
  } finally {
    loading.value = false
  }
}
onMounted(loadTags)

// 保存快速记录或完整日记
async function save() {
  // 防止重复提交
  if (saving.value) {
    return
  }

  errorMessage.value = ''

  // 校验心情类型
  if (!moods[mood.value]) {
    errorMessage.value = '请选择心情'
    return
  }

  // 校验完整日记正文
  if (full.value && !body.value.trim()) {
    errorMessage.value = '请输入日记正文'
    return
  }

  // 校验心情评分
  if (!Number.isInteger(score.value) || score.value < 1 || score.value > 10) {
    errorMessage.value = '心情评分必须为1到10的整数'
    return
  }

  // 构造后端需要的请求数据
  // 切换到快速记录不会立即丢弃草稿，但提交时必须排除隐藏的标题和正文。
  const data = {
    title: full.value ? title.value.trim() : null,
    content: full.value ? body.value.trim() : null,
    moodType: moods[mood.value],
    moodScore: score.value,
    recordType: full.value ? 1 : 0,
    tagIds: [...selected.value]
  }

  saving.value = true

  try {
    // 编辑模式调用修改接口
    if (isEdit) {
      emit('saving', true)

      // 提交修改后的日记数据
      await updateDiary(props.diary.id, data)

      // 通知父组件保存成功
      emit('save')

      // 编辑完成后不再执行新增逻辑
      return
    }

    // 调用后端新增日记接口
    const result = await createDiary(data)

    // 获取选中的标签名称，用于页面展示
    const tagNames = tags.value
      .filter((tag) => data.tagIds.includes(tag.id))
      .map((tag) => tag.tagName)

    // 保存成功后通知父组件更新列表
    emit('save', {
      id: result.data,
      mood: moods.indexOf(data.moodType),
      score: data.moodScore,
      tags: tagNames,
      title: data.title || '',
      body: data.content || '',
      time: Date.now()
    })

    // 快速记录也可能有切换模式前留下的隐藏文本。只在新增成功后重置。
    selected.value = []
    body.value = ''
    title.value = ''
    mood.value = 0
    score.value = 8
    expanded.value = false
    full.value = false
  } catch (error) {
    // 普通请求失败时保留用户输入
    errorMessage.value = error.message || '日记保存失败'
  } finally {
    saving.value = false
    if (isEdit) emit('saving', false)
  }
}
</script>
<template>
  <form class="card" @submit.prevent="save">
    <fieldset :disabled="saving" style="border: 0; padding: 0; margin: 0; min-width: 0">
      <div class="row">
        <button v-if="isEdit" type="button" class="link" @click="emit('cancel')">取消编辑</button>
        <h2 v-else>{{ full ? '写日记' : '此刻的心情' }}</h2>
        <!-- 已保存的完整日记不能降级，避免丢失正文 -->
        <button
          v-if="!isEdit || props.diary.recordType === 0"
          type="button"
          class="link"
          @click="full = !full"
        >
          <PenLine />{{ full ? '切回快速记录' : '写完整日记' }}
        </button>
      </div>
      <div class="moods">
        <button
          v-for="(name, i) in moods"
          :key="name"
          type="button"
          :aria-pressed="mood === i"
          @click="mood = i"
        >
          <MoodFace :index="i" />{{ name }}
        </button>
      </div>
      <div class="writing">
        <input
          v-if="full"
          v-model="title"
          placeholder="标题（选填）"
          maxlength="100"
          aria-label="标题"
        />
        <button
          v-if="!full"
          type="button"
          class="start"
          @click="full = true; $nextTick(() => $refs.editor.focus())"
        >
          今天发生了什么？
        </button>
        <textarea
          v-else
          ref="editor"
          v-model="body"
          rows="5"
          placeholder="发生了什么？写下你的感受…"
          maxlength="5000"
          required
          aria-label="正文"
        ></textarea>
        <small v-if="full">{{ body.trim() ? '' : '请输入正文 · ' }}{{ body.length }} / 5000</small>
      </div>
      <div class="actions">
        <label
          >心情评分 <strong>{{ score }} 分</strong>
          <input
            type="range"
            min="1"
            max="10"
            v-model.number="score"
            :style="{ '--progress': ((score - 1) / 9) * 100 + '%' }"
          />
        </label>
        <button type="button" :aria-expanded="expanded" @click="expanded = !expanded">
          <Tag />影响因素{{ selected.length ? ' (' + selected.length + ')' : '' }}<ChevronDown />
        </button>
        <button type="submit" class="primary" :disabled="saving || (full && !body.trim())">
          {{ saving ? '保存中...' : isEdit ? '保存修改' : full ? '保存日记' : '快速记录' }}

          <ArrowRight />
        </button>
      </div>
      <!-- 影响因素标签 -->
      <div v-if="expanded" class="tags">
        <small v-if="loading"> 正在加载标签… </small>

        <small v-else-if="failed">
          标签加载失败

          <button type="button" class="link" @click="loadTags">重试</button>
        </small>

        <template v-else>
          <small v-if="!tags.length"> 暂无标签 </small>

          <label v-for="tag in tags" :key="tag.id">
            <input type="checkbox" v-model="selected" :value="tag.id" />

            {{ tag.tagName }}
          </label>

          <button v-if="selected.length" type="button" @click="selected = []">清空</button>
        </template>
      </div>
    </fieldset>

    <!-- 保存错误提示 -->
    <p v-if="errorMessage" class="auth-error" role="alert">
      {{ errorMessage }}
    </p>
  </form>
</template>
