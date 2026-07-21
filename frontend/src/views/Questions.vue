<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message, Tag } from 'ant-design-vue'
import { SearchOutlined, FilterOutlined } from '@ant-design/icons-vue'
import AppLayout from '../components/AppLayout.vue'
import { pageQuestions, type Question } from '../api/question.ts'

const router = useRouter()
const questions = ref<Question[]>([])
const loading = ref(false)
const total = ref(0)
const query = ref({
  pageNum: 1,
  pageSize: 12,
  keyword: '',
  difficulty: undefined as number | undefined,
})

const difficultyOptions = [
  { label: '全部难度', value: undefined },
  { label: '简单', value: 1 },
  { label: '中等', value: 2 },
  { label: '困难', value: 3 },
]

const difficultyMap: Record<number, { label: string; color: string; border: string; bg: string }> = {
  1: { label: '简单', color: 'emerald', border: 'border-emerald-500/20', bg: 'bg-emerald-500/10' },
  2: { label: '中等', color: 'amber', border: 'border-amber-500/20', bg: 'bg-amber-500/10' },
  3: { label: '困难', color: 'rose', border: 'border-rose-500/20', bg: 'bg-rose-500/10' },
}

async function fetchQuestions() {
  loading.value = true
  try {
    const res = await pageQuestions({
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize,
      keyword: query.value.keyword,
      difficulty: query.value.difficulty,
    })
    if (res.data.code === 200) {
      questions.value = res.data.data.records
      total.value = res.data.data.total
    } else {
      message.error(res.data.message || '加载失败')
    }
  } catch (err: any) {
    message.error(err?.response?.data?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.value.pageNum = 1
  fetchQuestions()
}

function onPageChange(page: number, pageSize: number) {
  query.value.pageNum = page
  query.value.pageSize = pageSize
  fetchQuestions()
}

function goDetail(id: number) {
  router.push(`/question/${id}`)
}

onMounted(() => {
  fetchQuestions()
})

const TagComponent = Tag
const SearchOutlinedIcon = SearchOutlined
const FilterOutlinedIcon = FilterOutlined
</script>

<template>
  <AppLayout>
    <div class="mx-auto max-w-7xl p-6">
      <!-- 页面标题 -->
      <div class="mb-8">
        <h1 class="text-3xl font-bold text-white">
          题库
          <span class="ml-2 text-sm font-normal text-slate-400">在线算法练习</span>
        </h1>
      </div>

      <!-- 搜索过滤 -->
      <div
        class="mb-8 flex flex-col gap-4 rounded-2xl border border-slate-800 bg-slate-900/50 p-5 shadow-xl shadow-black/20 backdrop-blur-sm sm:flex-row sm:items-center"
      >
        <div class="flex items-center gap-2 text-slate-400">
          <FilterOutlinedIcon />
          <span class="text-sm font-medium">筛选</span>
        </div>
        <a-input-search
          v-model:value="query.keyword"
          placeholder="搜索题目"
          class="flex-1"
          @search="onSearch"
        >
          <template #prefix>
            <SearchOutlinedIcon class="text-slate-500" />
          </template>
        </a-input-search>
        <a-select
          v-model:value="query.difficulty"
          :options="difficultyOptions"
          style="width: 140px"
          placeholder="难度"
          @change="onSearch"
        />
      </div>

      <!-- 题目卡片网格 -->
      <div class="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
        <div
          v-for="q in questions"
          :key="q.id"
          class="group relative cursor-pointer rounded-2xl border border-slate-800 bg-slate-900/50 p-6 shadow-xl shadow-black/20 backdrop-blur-sm transition-all duration-300 hover:-translate-y-1 hover:border-cyan-500/30 hover:bg-slate-800/50 hover:shadow-cyan-500/10"
          @click="goDetail(q.id)"
        >
          <div class="absolute inset-x-0 top-0 h-1 rounded-t-2xl bg-gradient-to-r from-cyan-500/0 via-cyan-500/40 to-cyan-500/0 opacity-0 transition-opacity group-hover:opacity-100"></div>

          <div class="mb-4 flex items-start justify-between">
            <h3 class="text-lg font-bold text-white transition-colors group-hover:text-cyan-300">
              {{ q.title }}
            </h3>
            <TagComponent
              :class="[
                difficultyMap[q.difficulty]?.border,
                difficultyMap[q.difficulty]?.bg,
                difficultyMap[q.difficulty]?.color,
              ]"
              class="border-0"
            >
              {{ difficultyMap[q.difficulty]?.label || '未知' }}
            </TagComponent>
          </div>

          <div class="mb-4 line-clamp-2 text-sm leading-relaxed text-slate-400">
            {{ q.content.replace(/[#*_`]/g, '').slice(0, 100) }}...
          </div>

          <div class="flex items-center justify-between">
            <div class="flex items-center gap-3 text-xs text-slate-500">
              <span class="flex items-center gap-1">
                <span class="h-1.5 w-1.5 rounded-full bg-cyan-400"></span>
                {{ q.supportedLanguages?.length || 0 }} 种语言
              </span>
              <span class="flex items-center gap-1">
                <span class="h-1.5 w-1.5 rounded-full bg-emerald-400"></span>
                {{ q.timeLimit }}ms
              </span>
            </div>
            <span class="text-sm font-medium text-cyan-400 opacity-0 transition-opacity group-hover:opacity-100">
              开始做题 →
            </span>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="mt-8 flex justify-center">
        <a-pagination
          v-model:current="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          show-size-changer
          @change="onPageChange"
        />
      </div>
    </div>
  </AppLayout>
</template>
