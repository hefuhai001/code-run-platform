<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, MailOutlined, LockOutlined, SafetyOutlined } from '@ant-design/icons-vue'
import { sendEmailCode, register } from '../api/auth'
import { useUserStore } from '../stores/user'
import SliderCaptcha from '../components/SliderCaptcha.vue'

const router = useRouter()
const userStore = useUserStore()
const form = ref({
  username: '',
  email: '',
  password: '',
  code: '',
})
const captchaTicket = ref('')
const codeLoading = ref(false)
const registerLoading = ref(false)

function onCaptchaSuccess(ticket: string) {
  captchaTicket.value = ticket
}

async function handleSendCode() {
  if (!form.value.email) {
    message.warning('请先填写邮箱')
    return
  }
  if (!captchaTicket.value) {
    message.warning('请先完成滑块验证')
    return
  }
  codeLoading.value = true
  try {
    const res = await sendEmailCode({ email: form.value.email, captchaTicket: captchaTicket.value })
    if (res.data.code === 200) {
      message.success('验证码已发送')
    } else {
      message.error(res.data.msg)
    }
  } catch (e: any) {
    message.error(e?.response?.data?.msg || '发送失败')
  } finally {
    codeLoading.value = false
  }
}

async function handleRegister() {
  if (!form.value.username || !form.value.email || !form.value.password || !form.value.code) {
    message.warning('请填写完整信息')
    return
  }
  registerLoading.value = true
  try {
    const res = await register(form.value)
    if (res.data.code === 200) {
      userStore.setToken(res.data.data.token)
      userStore.setUserInfo(res.data.data.user)
      message.success('注册成功')
      router.push('/')
    } else {
      message.error(res.data.msg)
    }
  } catch (e: any) {
    message.error(e?.response?.data?.msg || '注册失败')
  } finally {
    registerLoading.value = false
  }
}
</script>

<template>
  <div class="auth-container">
    <div class="auth-card">
      <div class="auth-title">
        <h1>Code Run Platform</h1>
        <p>创建新账号</p>
      </div>

      <a-input v-model:value="form.username" size="large" placeholder="用户名" class="mb-4">
        <template #prefix><UserOutlined /></template>
      </a-input>

      <a-input v-model:value="form.email" size="large" placeholder="邮箱" class="mb-4">
        <template #prefix><MailOutlined /></template>
      </a-input>

      <a-input-password v-model:value="form.password" size="large" placeholder="密码" class="mb-4">
        <template #prefix><LockOutlined /></template>
      </a-input-password>

      <SliderCaptcha class="mb-4" @success="onCaptchaSuccess" />

      <div class="flex gap-2 mb-6">
        <a-input v-model:value="form.code" size="large" placeholder="邮箱验证码" class="flex-1">
          <template #prefix><SafetyOutlined /></template>
        </a-input>
        <a-button size="large" @click="handleSendCode" :loading="codeLoading" :disabled="!captchaTicket"
          class="whitespace-nowrap">
          获取验证码
        </a-button>
      </div>

      <a-button type="primary" size="large" block :loading="registerLoading" class="auth-btn" @click="handleRegister">
        注册
      </a-button>

      <div class="mt-4 text-center text-sm text-gray-500">
        已有账号？<router-link to="/login" class="auth-link">立即登录</router-link>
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