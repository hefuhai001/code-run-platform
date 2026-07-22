<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  CodeOutlined,
  BookOutlined,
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
  { path: '/home', label: '代码运行', icon: CodeOutlined },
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
  <div class="min-h-screen bg-[#F5F5F7] font-sans selection:bg-primary/20 text-[#1D1D1F]">
    <!-- 顶部导航栏 -->
    <nav
      class="fixed top-0 left-0 right-0 z-50 h-[52px] border-b border-black/[0.06] bg-white/80 backdrop-blur-xl"
    >
      <div class="mx-auto flex h-full max-w-7xl items-center justify-between px-6">
        <!-- Logo -->
        <div class="flex items-center gap-8">
          <div class="group flex cursor-pointer items-center gap-3" @click="navigate('/')">
            <div
              class="relative flex h-8 w-8 items-center justify-center rounded-lg bg-[#007AFF] text-sm font-semibold text-white shadow-sm transition-all duration-200 group-hover:bg-[#0056D3]"
            >
              C
            </div>
            <div class="flex flex-col">
              <span class="text-sm font-semibold tracking-tight text-[#1D1D1F]">CodeRun</span>
              <span class="text-[10px] font-medium text-[#8E8E93]">Platform</span>
            </div>
          </div>

          <!-- 导航菜单 -->
          <div class="hidden items-center gap-1 md:flex">
            <button
              v-for="item in navItems"
              :key="item.path"
              class="group relative flex items-center gap-2 rounded-lg px-3 py-1.5 text-[13px] font-medium transition-all duration-200"
              :class="[
                isActive(item)
                  ? 'text-[#007AFF] bg-[#007AFF]/10'
                  : 'text-[#6E6E73] hover:text-[#1D1D1F] hover:bg-black/[0.04]',
              ]"
              @click="navigate(item.path)"
            >
              <component :is="item.icon" />
              <span>{{ item.label }}</span>
            </button>
          </div>
        </div>

        <!-- 右侧用户区 -->
        <div class="flex items-center gap-4">
          <a-dropdown placement="bottomRight">
            <div
              class="flex cursor-pointer items-center gap-2 rounded-full bg-[#F5F5F7] px-2.5 py-1.5 transition-all hover:bg-[#E8E8ED]"
            >
              <div
                v-if="userAvatar"
                class="h-7 w-7 overflow-hidden rounded-full ring-1 ring-black/[0.06]"
              >
                <img :src="userAvatar" alt="avatar" class="h-full w-full object-cover" />
              </div>
              <div
                v-else
                class="flex h-7 w-7 items-center justify-center rounded-full bg-[#007AFF] text-xs font-semibold text-white"
              >
                {{ AvatarLetter }}
              </div>
              <span class="hidden text-[13px] font-medium text-[#1D1D1F] sm:inline">
                {{ userDisplayName }}
              </span>
              <DownOutlinedIcon class="text-xs text-[#8E8E93]" />
            </div>
            <template #overlay>
              <a-menu class="border border-black/[0.06] bg-white/95 shadow-xl shadow-black/10">
                <a-menu-item key="submissions" class="hover:!bg-[#F5F5F7]" @click="router.push('/submissions')"
                >
                  <HistoryOutlined class="text-[#6E6E73]" />
                  <span class="text-[#1D1D1F]">提交记录</span>
                </a-menu-item>
                <a-menu-divider class="bg-black/[0.06]" />
                <a-menu-item key="logout" class="hover:!bg-[#F5F5F7]" @click="handleLogout"
                >
                  <LogoutOutlined class="text-[#FF3B30]" />
                  <span class="text-[#FF3B30]">退出登录</span>
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </div>
      </div>
    </nav>

    <!-- 主内容区 -->
    <main class="min-h-screen pt-[52px]">
      <router-view />
    </main>
  </div>
</template>
