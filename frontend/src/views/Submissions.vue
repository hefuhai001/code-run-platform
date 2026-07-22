<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import { useRouter } from 'vue-router'
import { message, Tag, Button } from 'ant-design-vue'
import { HistoryOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import AppLayout from '../components/AppLayout.vue'
import { pageQuestions, listAllSubmissions, type Question, type QuestionSubmission } from '../api/question.ts'

const router = useRouter()
const submissions = ref<QuestionSubmission[]>([])
const questions = ref<Record<number, Question>>({})
const loading = ref(false)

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

const columns = [
  {
    title: '题目',
    dataIndex: 'questionId',
    key: 'questionId',
    customRender: ({ record }: { record: QuestionSubmission }) =>
      h(Button, {
        type: 'link',
        class: 'p-0 text-[#007AFF] hover:text-[#0056D3]',
        onClick: () => goQuestion(record.questionId),
      }, () => questions.value[record.questionId]?.title || '题目' + record.questionId),
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    customRender: ({ text }: { text: string }) =>
      h(Tag, { color: statusMap[text]?.color || 'default', class: 'border-0' }, () => statusMap[text]?.label || text),
  },
  {
    title: '通过',
    dataIndex: 'passedCount',
    key: 'passedCount',
    customRender: ({ record }: { record: QuestionSubmission }) =>
      h('span', { class: 'text-[#1D1D1F]' }, `${record.passedCount}/${record.totalCount}`),
  },
  {
    title: '语言',
    dataIndex: 'language',
    key: 'language',
    customRender: ({ text }: { text: string }) => h('span', { class: 'text-[#6E6E73]' }, text),
  },
  {
    title: '提交时间',
    dataIndex: 'createdAt',
    key: 'createdAt',
    customRender: ({ text }: { text: string }) => h('span', { class: 'text-[#6E6E73]' }, text),
  },
  {
    title: '操作',
    key: 'action',
    customRender: ({ record }: { record: QuestionSubmission }) =>
      h(Button, {
        type: 'link',
        class: 'p-0 text-[#007AFF] hover:text-[#0056D3]',
        onClick: () => goQuestion(record.questionId),
      }, () => '继续做题'),
  },
]

onMounted(async () => {
  await fetchQuestions()
  await fetchSubmissions()
})

async function fetchQuestions() {
  try {
    const res = await pageQuestions({ pageNum: 1, pageSize: 1000 })
    if (res.data.code === 200) {
      res.data.data.records.forEach((q: Question) => {
        questions.value[q.id] = q
      })
    }
  } catch (err) {
    console.error(err)
  }
}

async function fetchSubmissions() {
  loading.value = true
  try {
    const res = await listAllSubmissions()
    if (res.data.code === 200) {
      submissions.value = res.data.data
    } else {
      message.error(res.data.message || '加载失败')
    }
  } catch (err: any) {
    message.error(err?.response?.data?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function goQuestion(id: number) {
  router.push(`/question/${id}`)
}

const HistoryOutlinedIcon = HistoryOutlined
const ReloadOutlinedIcon = ReloadOutlined
</script>

<template>
  <AppLayout>
    <div class="mx-auto max-w-7xl p-6">
      <!-- 页面标题 -->
      <div class="mb-8 flex items-center justify-between">
        <div class="flex items-center gap-3">
          <div
            class="flex h-10 w-10 items-center justify-center rounded-xl bg-[#007AFF] text-white shadow-sm"
          >
            <HistoryOutlinedIcon />
          </div>
          <div>
            <h1 class="text-3xl font-bold tracking-tight text-[#1D1D1F]">提交记录</h1>
            <p class="m-0 text-[13px] text-[#6E6E73]">查看你的所有做题记录与判题结果</p>
          </div>
        </div>
        <a-button
          class="border-black/[0.06] text-[#1D1D1F] hover:!bg-[#F5F5F7]"
          :loading="loading"
          @click="fetchSubmissions"
        >
          <ReloadOutlinedIcon />
          刷新
        </a-button>
      </div>

      <!-- 提交记录列表 -->
      <div class="overflow-hidden rounded-2xl border border-black/[0.06] bg-white shadow-sm shadow-black/[0.02]"
      >
        <a-table
          :columns="columns"
          :data-source="submissions"
          :pagination="{ pageSize: 15 }"
          row-key="id"
          class="bg-transparent"
        />
      </div>
    </div>
  </AppLayout>
</template>
