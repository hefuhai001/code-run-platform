<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue'
import { login } from '../api/auth'
import { useUserStore } from '../stores/user'
import SliderCaptcha from '../components/SliderCaptcha.vue'

const router = useRouter()
const userStore = useUserStore()
const account = ref('')
const password = ref('')
const captchaTicket = ref('')
const loading = ref(false)

function onCaptchaSuccess(ticket: string) {
  captchaTicket.value = ticket
}

async function handleLogin() {
  if (!account.value || !password.value) {
    message.warning('请填写完整信息')
    return
  }
  if (!captchaTicket.value) {
    message.warning('请先完成滑块验证')
    return
  }
  loading.value = true
  try {
    const res = await login({ account: account.value, password: password.value })
    if (res.data.code === 200) {
      userStore.setToken(res.data.data.token)
      userStore.setUserInfo(res.data.data.user)
      message.success('登录成功')
      router.push('/')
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
  <div class="auth-container">
    <div class="auth-card">
      <div class="auth-title">
        <h1>Code Run Platform</h1>
        <p>欢迎回来</p>
      </div>

      <a-input v-model:value="account" size="large" placeholder="用户名或邮箱" class="mb-4">
        <template #prefix><UserOutlined /></template>
      </a-input>

      <a-input-password v-model:value="password" size="large" placeholder="密码" class="mb-4">
        <template #prefix><LockOutlined /></template>
      </a-input-password>

      <SliderCaptcha class="mb-6" @success="onCaptchaSuccess" />

      <a-button type="primary" size="large" block :loading="loading" class="auth-btn" @click="handleLogin">
        登录
      </a-button>

      <div class="mt-4 text-center text-sm text-gray-500">
        还没有账号？<router-link to="/register" class="auth-link">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #faf7f5 0%, #f2ece6 100%);
}

.auth-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(142, 67, 32, 0.12);
  padding: 40px 32px;
}

.auth-title {
  text-align: center;
  margin-bottom: 32px;
}

.auth-title h1 {
  color: #8e4320;
  font-size: 24px;
  font-weight: 700;
  margin: 0 0 8px 0;
}

.auth-title p {
  color: #999;
  font-size: 14px;
  margin: 0;
}

.auth-btn {
  background-color: #8e4320;
  border-color: #8e4320;
}

.auth-btn:hover {
  background-color: #7a3819 !important;
  border-color: #7a3819 !important;
}

.auth-link {
  color: #8e4320;
}

.auth-link:hover {
  color: #7a3819;
}
</style>