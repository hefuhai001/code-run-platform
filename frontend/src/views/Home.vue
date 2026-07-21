<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  PlayCircleOutlined,
  ReloadOutlined,
} from '@ant-design/icons-vue'
import AppLayout from '../components/AppLayout.vue'
import CodeEditor from '../components/CodeEditor.vue'
import { createTask, getTaskResult } from '../api/worker.ts'
import { getUserInfo } from '../api/auth'
import { useUserStore } from '../stores/user'
import { languages } from '../config/languages'

const router = useRouter()
const userStore = useUserStore()

onMounted(() => {
  if (userStore.isLoggedIn && !userStore.userInfo) {
    getUserInfo().then((res) => {
      if (res.data.code === 200) {
        userStore.setUserInfo(res.data.data)
      }
    }).catch(() => {
      userStore.clearUser()
      router.push('/login')
    })
  }
})

const currentLanguage = ref('python')
const code = ref(languages.find((l) => l.value === currentLanguage.value)?.defaultCode || '')
const argsInput = ref('')
const loading = ref(false)
const output = reactive({
  text: '',
  isError: false,
  status: '',
})

const languageLabel = computed(() => {
  return languages.find((l) => l.value === currentLanguage.value)?.label || currentLanguage.value
})

function handleLanguageChange(value: string) {
  const lang = languages.find((l) => l.value === value)
  if (lang) {
    currentLanguage.value = value
    code.value = lang.defaultCode
    output.text = ''
    output.isError = false
    output.status = ''
  }
}

interface TaskStatusMeta {
  label: string
  color: 'red' | 'green' | 'blue' | 'orange' | 'default'
  isError: boolean
  finished: boolean
}

const TASK_STATUS_MAP: Record<string, TaskStatusMeta> = {
  created: { label: '待执行', color: 'default', isError: false, finished: false },
  running: { label: '运行中', color: 'blue', isError: false, finished: false },
  completed: { label: '执行完成', color: 'green', isError: false, finished: true },
  failed: { label: '执行失败', color: 'red', isError: true, finished: true },
  error: { label: '执行异常', color: 'red', isError: true, finished: true },
  no_worker: { label: '无 Worker 在线', color: 'orange', isError: true, finished: true },
  timeout: { label: '查询超时', color: 'orange', isError: true, finished: true },
}

function getTaskStatusMeta(status: string): TaskStatusMeta {
  return TASK_STATUS_MAP[status.toLowerCase()] || { label: status, color: 'default', isError: false, finished: false }
}

function parseArgs(input: string): string[] {
  return input
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
}

async function pollResult(exeName: string, maxAttempts = 30) {
  for (let i = 0; i < maxAttempts; i++) {
    const res = await getTaskResult(exeName)
    const data = res.data.data

    const status = String(data.status ?? '').toLowerCase()
    const meta = getTaskStatusMeta(status)

    if (meta.finished) {
      output.status = meta.label
      output.text = data.result || data.output || data.error || ''
      output.isError = meta.isError || Boolean(data.error)
      return
    }

    if (data.output || data.error) {
      output.text = data.output || data.error || ''
      output.isError = Boolean(data.error)
    }

    await new Promise((resolve) => setTimeout(resolve, 1000))
  }
  const timeoutMeta = getTaskStatusMeta('timeout')
  output.status = timeoutMeta.label
  output.text = '查询结果超时，请稍后重试。'
  output.isError = timeoutMeta.isError
}

async function runCode() {
  if (!code.value.trim()) {
    message.warning('请输入代码')
    return
  }

  loading.value = true
  output.text = '运行中...'
  output.isError = false
  const runningMeta = getTaskStatusMeta('running')
  output.status = runningMeta.label

  try {
    const res = await createTask({
      language: currentLanguage.value,
      code: code.value,
      args: parseArgs(argsInput.value),
    })

    const taskData = res.data.data
    if (!taskData?.success) {
      const noWorkerMeta = getTaskStatusMeta('no_worker')
      output.status = noWorkerMeta.label
      output.isError = noWorkerMeta.isError
      output.text = taskData?.message || '任务创建失败'
      message.warning(output.text)
      return
    }

    const exeName = taskData?.exeName
    if (!exeName) {
      throw new Error('未获取到任务标识')
    }

    await pollResult(exeName)
  } catch (err: any) {
    const failedMeta = getTaskStatusMeta('failed')
    output.status = failedMeta.label
    output.isError = failedMeta.isError
    output.text = err?.response?.data?.message || err.message || '运行失败'
    message.error(output.text)
  } finally {
    loading.value = false
  }
}

function reset() {
  const lang = languages.find((l) => l.value === currentLanguage.value)
  if (lang) code.value = lang.defaultCode
  argsInput.value = ''
  output.text = ''
  output.isError = false
  output.status = ''
}

const PlayCircleOutlinedIcon = PlayCircleOutlined
const ReloadOutlinedIcon = ReloadOutlined
</script>

<template>
  <AppLayout>
    <div class="mx-auto max-w-7xl p-6">
      <div class="grid h-[calc(100vh-7rem)] grid-cols-1 gap-6 lg:grid-cols-2">
        <!-- 左侧编辑器 -->
        <div
          class="group flex min-h-0 flex-col rounded-2xl border border-slate-800 bg-slate-900/50 p-5 shadow-2xl shadow-black/20 backdrop-blur-sm transition-all hover:border-cyan-500/20"
        >
          <div class="mb-4 flex items-center justify-between">
            <div class="flex items-center gap-3">
              <div class="h-2 w-2 rounded-full bg-cyan-400 shadow-[0_0_8px_rgba(34,211,238,0.8)]"></div>
              <span class="text-sm font-semibold tracking-wide text-slate-300">源代码</span>
            </div>
            <a-tag color="cyan" class="border-0 bg-cyan-500/10 text-cyan-300">
              {{ languageLabel }}
            </a-tag>
          </div>

          <div class="flex-1 min-h-0 overflow-hidden rounded-xl border border-slate-800 bg-slate-950"
          >
            <CodeEditor v-model="code" :language="currentLanguage" />
          </div>

          <div class="mt-4 flex items-center gap-3">
            <a-select
              :value="currentLanguage"
              :options="languages"
              style="width: 140px"
              @change="handleLanguageChange"
            />
            <a-button type="primary" :loading="loading" class="shadow-lg shadow-cyan-500/20" @click="runCode"
              >
              <PlayCircleOutlinedIcon />
              运行
            </a-button>
            <a-button class="border-slate-700 text-slate-300 hover:bg-slate-800 hover:text-white" @click="reset"
              >
              <ReloadOutlinedIcon />
              重置
            </a-button>
          </div>
        </div>

        <!-- 右侧参数与结果 -->
        <div class="flex min-h-0 flex-col gap-6">
          <div
            class="rounded-2xl border border-slate-800 bg-slate-900/50 p-5 shadow-xl shadow-black/20 backdrop-blur-sm"
          >
            <div class="mb-3 flex items-center gap-2">
              <div class="h-2 w-2 rounded-full bg-amber-400"></div>
              <span class="text-sm font-semibold text-slate-300">运行参数</span>
            </div>
            <a-textarea
              v-model:value="argsInput"
              :rows="3"
              placeholder="每行输入一个参数，如：&#10;hello&#10;world"
              class="border-slate-700 bg-slate-950 text-slate-200 placeholder:text-slate-600"
            />
          </div>

          <div
            class="flex flex-1 flex-col rounded-2xl border border-slate-800 bg-slate-900/50 p-5 shadow-xl shadow-black/20 backdrop-blur-sm"
          >
            <div class="mb-4 flex items-center justify-between">
              <div class="flex items-center gap-2">
                <div class="h-2 w-2 rounded-full bg-emerald-400"></div>
                <span class="text-sm font-semibold text-slate-300">运行结果</span>
              </div>
              <a-tag
                v-if="output.status"
                :color="output.isError ? 'red' : output.status === '执行完成' ? 'green' : 'blue'"
                class="border-0"
              >
                {{ output.status }}
              </a-tag>
            </div>

            <pre
              class="flex-1 overflow-auto rounded-xl border border-slate-800 bg-slate-950 p-5 font-mono text-sm leading-relaxed text-slate-300 whitespace-pre-wrap break-words"
              :class="{ 'text-red-400': output.isError }"
            >{{ output.text || '点击“运行”查看结果' }}</pre>
          </div>
        </div>
      </div>
    </div>
  </AppLayout>
</template>
