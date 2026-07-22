<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, LockOutlined, SafetyOutlined, MailOutlined } from '@ant-design/icons-vue'
import { login } from '../api/auth'
import { useUserStore } from '../stores/user'
import SliderCaptchaModal from '../components/SliderCaptchaModal.vue'

const router = useRouter()
const userStore = useUserStore()

const account = ref('')
const password = ref('')
const email = ref('')
const code = ref('')
const loginType = ref<'password' | 'email_code'>('password')
const loading = ref(false)
const captchaVisible = ref(false)

function toggleLoginType(type: 'password' | 'email_code') {
  loginType.value = type
  account.value = ''
  password.value = ''
  email.value = ''
  code.value = ''
}

function openCaptchaModal() {
  if (!email.value) {
    message.warning('请先填写邮箱')
    return
  }
  captchaVisible.value = true
}

function onCaptchaSuccess() {
  // 验证码已发送，自动聚焦或提示已由组件处理
}

async function handleLogin() {
  if (loginType.value === 'password') {
    if (!account.value || !password.value) {
      message.warning('请填写用户名/邮箱和密码')
      return
    }
  } else {
    if (!email.value || !code.value) {
      message.warning('请填写邮箱和验证码')
      return
    }
  }

  loading.value = true
  try {
    const payload = loginType.value === 'password'
      ? { account: account.value, password: password.value, type: 'password' }
      : { account: email.value, code: code.value, type: 'email_code' }
    const res = await login(payload)
    if (res.data.code === 200) {
      userStore.setToken(res.data.data.token)
      userStore.setUserInfo(res.data.data.user)
      message.success('登录成功')
      router.push('/home')
    } else {
      message.error(res.data.msg)
    }
  } catch (e: any) {
    message.error(e?.response?.data?.msg || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="flex min-h-screen items-center justify-center bg-background">
    <div class="w-full max-w-[420px] rounded-2xl border border-black/6 bg-surface p-10 shadow-lg shadow-black/6">
      <div class="mb-6 text-center">
        <div class="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-primary text-2xl font-bold text-surface shadow-sm">
          C
        </div>
        <h1 class="mb-1 text-2xl font-bold text-text">Code Run Platform</h1>
        <p class="m-0 text-sm text-text-secondary">欢迎回来</p>
      </div>

      <div class="mb-6 flex border-b border-black/6">
        <div
          class="relative flex-1 cursor-pointer py-3 text-center text-[13px] text-text-secondary transition-colors"
          :class="{ 'text-primary font-semibold': loginType === 'password' }"
          @click="toggleLoginType('password')"
        >
          密码登录
          <span
            v-if="loginType === 'password'"
            class="absolute left-1/2 -bottom-px h-0.5 w-12 -translate-x-1/2 bg-primary"
          />
        </div>
        <div
          class="relative flex-1 cursor-pointer py-3 text-center text-[13px] text-text-secondary transition-colors"
          :class="{ 'text-primary font-semibold': loginType === 'email_code' }"
          @click="toggleLoginType('email_code')"
        >
          邮箱验证码
          <span
            v-if="loginType === 'email_code'"
            class="absolute left-1/2 -bottom-px h-0.5 w-12 -translate-x-1/2 bg-primary"
          />
        </div>
      </div>

      <div v-if="loginType === 'password'">
        <a-input v-model:value="account" size="large" placeholder="用户名或邮箱" class="mb-4">
          <template #prefix><UserOutlined class="text-text-tertiary" /></template>
        </a-input>

        <a-input-password v-model:value="password" size="large" placeholder="密码" class="mb-4">
          <template #prefix><LockOutlined class="text-text-tertiary" /></template>
        </a-input-password>
      </div>

      <div v-else>
        <a-input v-model:value="email" size="large" placeholder="邮箱" class="mb-4">
          <template #prefix><MailOutlined class="text-text-tertiary" /></template>
        </a-input>

        <div class="flex gap-2 mb-4">
          <a-input v-model:value="code" size="large" placeholder="邮箱验证码" class="flex-1">
            <template #prefix><SafetyOutlined class="text-text-tertiary" /></template>
          </a-input>
          <a-button size="large" @click="openCaptchaModal" class="whitespace-nowrap border-black/6 text-text">
            获取验证码
          </a-button>
        </div>
      </div>

      <a-button
        type="primary"
        size="large"
        block
        :loading="loading"
        class="bg-primary hover:!bg-primary-dark border-primary hover:!border-primary-dark"
        @click="handleLogin"
      >
        登录
      </a-button>

      <div class="mt-4 text-center text-[13px] text-text-secondary">
        还没有账号？<router-link to="/register" class="text-primary hover:text-primary-dark">立即注册</router-link>
      </div>
    </div>

    <SliderCaptchaModal v-model:open="captchaVisible" :email="email" @success="onCaptchaSuccess" />
  </div>
</template>

<style scoped>
:host {
  display: block;
}
</style>
