<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  CodeOutlined,
  BookOutlined,
  EditOutlined,
  HistoryOutlined,
  LogoutOutlined,
  DownOutlined,
} from '@ant-design/icons-vue'
import { useUserStore } from '../stores/user'
import { logoutApi } from '../api/auth'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const navItems = [
  { path: '/', label: '代码运行', icon: CodeOutlined },
  { path: '/questions', label: '题库', icon: BookOutlined },
  { path: '/submissions', label: '提交记录', icon: HistoryOutlined },
]

const isActive = (item: typeof navItems[0]) => {
  if (route.path === item.path) return true
  if (route.path.startsWith(item.path)) return true
  return false
}

function navigate(path: string) {
  router.push(path)
}

async function handleLogout() {
  try {
    await logoutApi()
  } finally {
    userStore.clearUser()
    router.push('/login')
  }
}

const userDisplayName = computed(() => {
  return userStore.userInfo?.nickname || userStore.userInfo?.username || '用户'
})

const userAvatar = computed(() => userStore.userInfo?.avatar)

const AvatarLetter = computed(() => {
  const name = userDisplayName.value
  return name.charAt(0).toUpperCase()
})

const DownOutlinedIcon = DownOutlined
</script>

<template>
  <div class="min-h-screen bg-slate-950 text-slate-200 font-sans selection:bg-cyan-500/30">
    <!-- 顶部导航栏 -->
    <nav
      class="fixed top-0 left-0 right-0 z-50 h-16 border-b border-slate-800/60 bg-slate-950/70 backdrop-blur-xl"
    >
      <div class="mx-auto flex h-full max-w-7xl items-center justify-between px-6">
        <!-- Logo -->
        <div class="flex items-center gap-8">
          <div class="group flex cursor-pointer items-center gap-3" @click="navigate('/')">
            <div
              class="relative flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-cyan-500 to-blue-600 text-lg font-bold text-white shadow-lg shadow-cyan-500/20 transition-all duration-300 group-hover:shadow-cyan-500/40"
            >
              C
              <div class="absolute inset-0 rounded-xl bg-white/20 opacity-0 transition-opacity group-hover:opacity-100"></div>
            </div>
            <div class="flex flex-col">
              <span class="text-lg font-bold tracking-tight text-white">CodeRun</span>
              <span class="text-[10px] font-medium uppercase tracking-widest text-slate-500">Platform</span>
            </div>
          </div>

          <!-- 导航菜单 -->
          <div class="hidden items-center gap-1 md:flex">
            <button
              v-for="item in navItems"
              :key="item.path"
              class="group relative flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-all duration-200"
              :class="[
                isActive(item)
                  ? 'text-cyan-400'
                  : 'text-slate-400 hover:text-slate-100',
              ]"
              @click="navigate(item.path)"
            >
              <component :is="item.icon" />
              <span>{{ item.label }}</span>
              <span
                v-if="isActive(item)"
                class="absolute bottom-0 left-1/2 h-0.5 w-5 -translate-x-1/2 rounded-full bg-cyan-400 shadow-[0_0_10px_rgba(34,211,238,0.6)]"
              ></span>
            </button>
          </div>
        </div>

        <!-- 右侧用户区 -->
        <div class="flex items-center gap-4">
          <a-dropdown placement="bottomRight">
            <div
              class="flex cursor-pointer items-center gap-3 rounded-full border border-slate-700/50 bg-slate-900/50 px-3 py-1.5 transition-all hover:border-cyan-500/30 hover:bg-slate-800/50"
            >
              <div
                v-if="userAvatar"
                class="h-8 w-8 overflow-hidden rounded-full ring-2 ring-cyan-500/20"
              >
                <img :src="userAvatar" alt="avatar" class="h-full w-full object-cover" />
              </div>
              <div
                v-else
                class="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-cyan-500 to-blue-600 text-sm font-bold text-white ring-2 ring-cyan-500/20"
              >
                {{ AvatarLetter }}
              </div>
              <span class="hidden text-sm font-medium text-slate-200 sm:inline">
                {{ userDisplayName }}
              </span>
              <DownOutlinedIcon class="text-xs text-slate-500" />
            </div>
            <template #overlay>
              <a-menu class="border border-slate-700/50 bg-slate-900/95 text-slate-200 shadow-xl shadow-black/20">
                <a-menu-item key="submissions" class="hover:bg-slate-800" @click="router.push('/submissions')"
                >
                  <HistoryOutlined />
                  提交记录
                </a-menu-item>
                <a-menu-divider class="bg-slate-700/50" />
                <a-menu-item key="logout" class="hover:bg-slate-800" @click="handleLogout"
                >
                  <LogoutOutlined />
                  退出登录
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </div>
      </div>
    </nav>

    <!-- 主内容区 -->
    <main class="min-h-screen pt-16">
      <slot />
    </main>
  </div>
</template>
