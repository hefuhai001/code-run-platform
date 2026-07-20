<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { PlayCircleOutlined, ReloadOutlined, LogoutOutlined } from '@ant-design/icons-vue'
import CodeEditor from '../components/CodeEditor.vue'
import { createTask, getTaskResult } from '../api/worker.ts'
import { getUserInfo, logoutApi } from '../api/auth'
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

async function handleLogout() {
  try {
    await logoutApi()
  } finally {
    userStore.clearUser()
    router.push('/login')
  }
}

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
</script>

<template>
  <div class="min-h-screen bg-gray-50 dark:bg-gray-900 text-gray-900 dark:text-gray-100">
    <header class="bg-white dark:bg-gray-800 border-b border-gray-200 dark:border-gray-700 px-6 py-4">
      <div class="max-w-7xl mx-auto flex items-center justify-between">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-gradient-to-br from-purple-500 to-blue-500 flex items-center justify-center text-white font-bold text-lg">
            C
          </div>
          <h1 class="text-xl font-bold m-0">Code Run Platform</h1>
        </div>
        <div class="flex items-center gap-3">
          <span v-if="userStore.userInfo" class="text-sm text-gray-600 dark:text-gray-300">
            {{ userStore.userInfo.nickname || userStore.userInfo.username }}
          </span>
          <a-button v-if="userStore.isLoggedIn" @click="handleLogout">
            <template #icon>
              <LogoutOutlined />
            </template>
            退出
          </a-button>
          <a-select
            :value="currentLanguage"
            :options="languages"
            style="width: 140px"
            @change="handleLanguageChange"
          />
          <a-button type="primary" :loading="loading" @click="runCode">
            <template #icon>
              <PlayCircleOutlined />
            </template>
            运行
          </a-button>
          <a-button @click="reset">
            <template #icon>
              <ReloadOutlined />
            </template>
            重置
          </a-button>
        </div>
      </div>
    </header>

    <main class="max-w-7xl mx-auto p-6">
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 h-[calc(100vh-140px)]">
        <div class="flex flex-col gap-3 bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-200 dark:border-gray-700">
          <div class="flex items-center justify-between">
            <div class="font-medium">源代码</div>
            <a-tag color="blue">{{ languageLabel }}</a-tag>
          </div>
          <div class="flex-1 min-h-0">
            <CodeEditor v-model="code" :language="currentLanguage" />
          </div>
        </div>

        <div class="flex flex-col gap-6">
          <div class="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-200 dark:border-gray-700">
            <div class="font-medium mb-2">运行参数</div>
            <a-textarea
              v-model:value="argsInput"
              :rows="3"
              placeholder="每行输入一个参数，如：&#10;hello&#10;world"
            />
          </div>

          <div class="flex-1 bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-200 dark:border-gray-700 flex flex-col min-h-0">
            <div class="flex items-center justify-between mb-2">
              <div class="font-medium">运行结果</div>
              <a-tag v-if="output.status" :color="output.isError ? 'red' : output.status === '执行完成' ? 'green' : 'blue'">
                {{ output.status }}
              </a-tag>
            </div>
            <pre
              class="flex-1 m-0 p-4 rounded-lg bg-gray-900 text-gray-100 font-mono text-sm overflow-auto whitespace-pre-wrap break-words"
              :class="{ 'text-red-400': output.isError }"
            >{{ output.text || '点击“运行”查看结果' }}</pre>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>
