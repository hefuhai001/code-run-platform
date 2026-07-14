import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface UserInfo {
  id: string
  username: string
  email: string
  nickname?: string
  avatar?: string
  role: string
}

export const useUserStore = defineStore('user', () => {
  const token = ref('')
  const userInfo = ref<UserInfo | null>(null)
  const isLoggedIn = computed(() => !!token.value)

  function setToken(value: string) {
    token.value = value
  }

  function setUserInfo(info: UserInfo) {
    userInfo.value = info
  }

  function clearUser() {
    token.value = ''
    userInfo.value = null
  }

  return { token, userInfo, isLoggedIn, setToken, setUserInfo, clearUser }
}, {
  persist: {
    key: 'code-run-user',
    paths: ['token', 'userInfo'],
  },
})
