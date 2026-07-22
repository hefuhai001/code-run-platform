<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message, Tag } from 'ant-design-vue'
import {
  PlayCircleOutlined,
  SendOutlined,
  ArrowLeftOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
} from '@ant-design/icons-vue'
import AppLayout from '../components/AppLayout.vue'
import CodeEditor from '../components/CodeEditor.vue'
import {
  getQuestionDetail,
  runCode,
  submitCode,
  listQuestionSubmissions,
  type JudgeResult,
  type QuestionSubmission,
  type QuestionTestCase,
} from '../api/question.ts'
import { languages } from '../config/languages'

const route = useRoute()
const router = useRouter()
const questionId = Number(route.params.id)

const question = ref<any>(null)
const sampleCases = ref<QuestionTestCase[]>([])
const loading = ref(false)
const submitting = ref(false)
const currentLanguage = ref('python')
const code = ref('')
const judgeResult = ref<JudgeResult | null>(null)
const submissions = ref<QuestionSubmission[]>([])
const activeTab = ref('result')

const difficultyMap: Record<number, { label: string; color: string; bg: string; text: string }> = {
  1: { label: '简单', color: 'green', bg: 'bg-[#34C759]/10', text: 'text-[#34C759]' },
  2: { label: '中等', color: 'orange', bg: 'bg-[#FF9500]/10', text: 'text-[#FF9500]' },
  3: { label: '困难', color: 'red', bg: 'bg-[#FF3B30]/10', text: 'text-[#FF3B30]' },
}

const statusMap: Record<string, { label: string; color: string }> = {
  ACCEPTED: { label: '通过', color: 'green' },
  WRONG_ANSWER: { label: '答案错误', color: 'red' },
  RUNTIME_ERROR: { label: '运行错误', color: 'red' },
  TIME_LIMIT_EXCEEDED: { label: '超时', color: 'orange' },
  MEMORY_LIMIT_EXCEEDED: { label: '超内存', color: 'orange' },
  COMPILE_ERROR: { label: '编译错误', color: 'red' },
  SYSTEM_ERROR: { label: '系统错误', color: 'red' },
  JUDGING: { label: '判题中', color: 'blue' },
  PENDING: { label: '等待中', color: 'default' },
}

const supportedLanguageOptions = computed(() => {
  if (!question.value?.supportedLanguages) return languages
  return languages.filter((l) => question.value.supportedLanguages.includes(l.value))
})

onMounted(async () => {
  await fetchQuestion()
  await fetchSubmissions()
})

async function fetchQuestion() {
  loading.value = true
  try {
    const res = await getQuestionDetail(questionId)
    if (res.data.code === 200) {
      question.value = res.data.data.question
      sampleCases.value = res.data.data.sampleCases
      const firstLang = question.value.supportedLanguages?.[0]
      if (firstLang) {
        currentLanguage.value = firstLang
        const lang = languages.find((l) => l.value === firstLang)
        code.value = lang?.defaultCode || ''
      }
    } else {
      message.error(res.data.message || '加载失败')
    }
  } catch (err: any) {
    message.error(err?.response?.data?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

async function fetchSubmissions() {
  try {
    const res = await listQuestionSubmissions(questionId)
    if (res.data.code === 200) {
      submissions.value = res.data.data
    }
  } catch (err: any) {
    console.error(err)
  }
}

function handleLanguageChange(value: string) {
  const lang = languages.find((l) => l.value === value)
  if (lang) {
    currentLanguage.value = value
    code.value = lang.defaultCode
  }
}

async function handleRun() {
  if (!code.value.trim()) {
    message.warning('请输入代码')
    return
  }
  loading.value = true
  judgeResult.value = null
  try {
    const res = await runCode(questionId, {
      language: currentLanguage.value,
      code: code.value,
    })
    if (res.data.code === 200) {
      judgeResult.value = res.data.data
      activeTab.value = 'result'
    } else {
      message.error(res.data.message || '运行失败')
    }
  } catch (err: any) {
    message.error(err?.response?.data?.message || '运行失败')
  } finally {
    loading.value = false
  }
}

async function handleSubmit() {
  if (!code.value.trim()) {
    message.warning('请输入代码')
    return
  }
  submitting.value = true
  try {
    const res = await submitCode(questionId, {
      language: currentLanguage.value,
      code: code.value,
    })
    if (res.data.code === 200) {
      message.success('提交成功')
      await fetchSubmissions()
      activeTab.value = 'submissions'
    } else {
      message.error(res.data.message || '提交失败')
    }
  } catch (err: any) {
    message.error(err?.response?.data?.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

const TagComponent = Tag
const PlayCircleOutlinedIcon = PlayCircleOutlined
const SendOutlinedIcon = SendOutlined
const ArrowLeftOutlinedIcon = ArrowLeftOutlined
const ClockCircleOutlinedIcon = ClockCircleOutlined
const CheckCircleOutlinedIcon = CheckCircleOutlined

function statusLabel(status: string) {
  return statusMap[status]?.label || status
}

function statusColor(status: string) {
  return statusMap[status]?.color || 'default'
}

function outputClass(status: string) {
  return status === 'ACCEPTED' ? 'text-[#34C759]' : 'text-[#FF3B30]'
}
</script>

<template>
  <AppLayout>
    <div class="mx-auto max-w-7xl p-6">
      <!-- 页面头部 -->
      <div
        class="mb-5 rounded-2xl border border-black/[0.06] bg-white p-4 shadow-sm shadow-black/[0.02]"
      >
        <div class="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div class="flex items-center gap-4">
            <a-button
              class="border-black/[0.06] text-[#1D1D1F] hover:!bg-[#F5F5F7]"
              @click="router.push('/questions')"
            >
              <ArrowLeftOutlinedIcon />
              返回题库
            </a-button>
            <div v-if="question">
              <h1 class="text-xl font-bold text-[#1D1D1F]">{{ question.title }}</h1>
              <div class="mt-1 flex items-center gap-3">
                <TagComponent
                  :class="[
                    difficultyMap[question.difficulty]?.bg,
                    difficultyMap[question.difficulty]?.text,
                  ]"
                  class="border-0"
                >
                  {{ difficultyMap[question.difficulty]?.label || '未知' }}
                </TagComponent>
                <span class="flex items-center gap-1 text-[13px] text-[#6E6E73]">
                  <ClockCircleOutlinedIcon />
                  {{ question.timeLimit }}ms
                </span>
              </div>
            </div>
          </div>

          <div class="flex items-center gap-3">
            <a-select
              :value="currentLanguage"
              :options="supportedLanguageOptions"
              style="width: 140px"
              @change="handleLanguageChange"
            />
            <a-button
              :loading="loading"
              class="border-black/[0.06] bg-[#F5F5F7] text-[#1D1D1F] hover:!bg-[#E8E8ED]"
              @click="handleRun"
            >
              <PlayCircleOutlinedIcon />
              运行示例
            </a-button>
            <a-button
              type="primary"
              :loading="submitting"
              class="shadow-sm"
              @click="handleSubmit"
            >
              <SendOutlinedIcon />
              提交
            </a-button>
          </div>
        </div>
      </div>

      <div class="grid h-[calc(100vh-12rem)] grid-cols-1 gap-5 lg:grid-cols-2">
        <!-- 左侧题目描述 -->
        <div
          class="overflow-hidden rounded-2xl border border-black/[0.06] bg-white shadow-sm shadow-black/[0.02]"
        >
          <div class="border-b border-black/[0.06] px-5 py-3.5">
            <div class="flex items-center gap-2">
              <div class="h-2 w-2 rounded-full bg-[#007AFF]"></div>
              <span class="text-[13px] font-semibold text-[#1D1D1F]">题目描述</span>
            </div>
          </div>

          <div class="h-[calc(100%-3.25rem)] overflow-auto p-5">
            <div v-if="loading" class="text-center py-10 text-[#6E6E73]">加载中...</div>
            <div v-else-if="question">
              <div class="prose max-w-none">
                <div class="text-[#1D1D1F] text-[15px] leading-relaxed">{{ question.content }}</div>
              </div>
              <div v-if="sampleCases.length > 0" class="mt-8">
                <h3 class="mb-4 flex items-center gap-2 text-base font-bold text-[#1D1D1F]">
                  <CheckCircleOutlinedIcon class="text-[#34C759]" />
                  示例用例
                </h3>
                <div v-for="(c, idx) in sampleCases" :key="c.id" class="mb-4 rounded-xl border border-black/[0.06] bg-[#FAFAFA] p-4"
                >
                  <div class="mb-2 text-[13px] font-semibold text-[#007AFF]">示例 {{ idx + 1 }}</div>
                  <div class="mb-1 text-xs text-[#8E8E93]">输入:</div>
                  <pre class="mb-3 rounded-lg border border-black/[0.06] bg-white p-3 font-mono text-[13px] text-[#1D1D1F]">{{ c.input }}</pre>
                  <div class="mb-1 text-xs text-[#8E8E93]">输出:</div>
                  <pre class="rounded-lg border border-black/[0.06] bg-white p-3 font-mono text-[13px] text-[#1D1D1F]">{{ c.expectedOutput }}</pre>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧代码与结果 -->
        <div class="flex min-h-0 flex-col gap-5">
          <div
            class="flex min-h-0 flex-1 flex-col rounded-2xl border border-black/[0.06] bg-white p-5 shadow-sm shadow-black/[0.02]"
          >
            <div class="mb-3 flex items-center justify-between">
              <div class="flex items-center gap-2">
                <div class="h-2 w-2 rounded-full bg-[#007AFF]"></div>
                <span class="text-[13px] font-semibold text-[#1D1D1F]">代码编辑器</span>
              </div>
            </div>
            <div class="flex-1 overflow-hidden rounded-xl border border-black/[0.06] bg-[#FAFAFA]"
            >
              <CodeEditor v-model="code" :language="currentLanguage" />
            </div>
          </div>

          <a-tabs
            v-model:active-key="activeTab"
            class="rounded-2xl border border-black/[0.06] bg-white p-4 shadow-sm shadow-black/[0.02]"
          >
            <a-tab-pane key="result" tab="运行结果">
              <div v-if="judgeResult" class="max-h-[300px] overflow-auto">
                <div class="mb-4 flex items-center gap-3">
                  <TagComponent
                    :color="statusColor(judgeResult.status)"
                    class="border-0"
                  >
                    {{ statusLabel(judgeResult.status) }}
                  </TagComponent>
                  <span class="text-[13px] text-[#6E6E73]">
                    通过 {{ judgeResult.passedCount }}/{{ judgeResult.totalCount }}
                  </span>
                </div>
                <div
                  v-for="c in judgeResult.caseResults"
                  :key="c.index"
                  class="mb-3 rounded-xl border border-black/[0.06] bg-[#FAFAFA] p-4"
                >
                  <div class="mb-2 flex items-center justify-between">
                    <span class="text-[13px] font-semibold text-[#1D1D1F]">用例 {{ c.index }}</span>
                    <TagComponent
                      :color="statusColor(c.status)"
                      class="border-0"
                    >
                      {{ statusLabel(c.status) }}
                    </TagComponent>
                  </div>
                  <div class="grid grid-cols-1 gap-2 lg:grid-cols-2">
                    <div v-if="c.expectedOutput" class="rounded-lg border border-black/[0.06] bg-white p-3"
                    >
                      <div class="mb-1 text-xs text-[#8E8E93]">期望输出</div>
                      <pre class="m-0 font-mono text-[13px] text-[#1D1D1F]">{{ c.expectedOutput }}</pre>
                    </div>
                    <div class="rounded-lg border border-black/[0.06] bg-white p-3">
                      <div class="mb-1 text-xs text-[#8E8E93]">实际输出</div>
                      <pre class="m-0 font-mono text-[13px]" :class="outputClass(c.status)"
                      >{{ c.actualOutput || c.errorMessage || '无输出' }}</pre>
                    </div>
                  </div>
                </div>
              </div>
              <div v-else class="py-10 text-center text-[#8E8E93]">
                点击“运行示例”查看结果
              </div>
            </a-tab-pane>

            <a-tab-pane key="submissions" tab="提交记录">
              <a-table
                :data-source="submissions"
                :pagination="{ pageSize: 5 }"
                row-key="id"
                size="small"
              >
                <!-- eslint-disable-next-line vue/no-unused-vars -->
                <a-column title="状态" data-index="status" key="status">
                  <template #default="{ text }">
                    <TagComponent :color="statusColor(text)" class="border-0">
                      {{ statusLabel(text) }}
                    </TagComponent>
                  </template>
                </a-column>
                <!-- eslint-disable-next-line vue/no-unused-vars -->
                <a-column title="通过" data-index="passedCount" key="passedCount">
                  <template #default="{ record }">
                    <span class="text-[#1D1D1F]">{{ record.passedCount }}/{{ record.totalCount }}</span>
                  </template>
                </a-column>
                <!-- eslint-disable-next-line vue/no-unused-vars -->
                <a-column title="语言" data-index="language" key="language">
                  <template #default="{ text }">
                    <span class="text-[#6E6E73]">{{ text }}</span>
                  </template>
                </a-column>
                <!-- eslint-disable-next-line vue/no-unused-vars -->
                <a-column title="提交时间" data-index="createdAt" key="createdAt">
                  <template #default="{ text }">
                    <span class="text-[#6E6E73]">{{ text }}</span>
                  </template>
                </a-column>
              </a-table>
            </a-tab-pane>
          </a-tabs>
        </div>
      </div>
    </div>
  </AppLayout>
</template>
