<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, MailOutlined, LockOutlined, SafetyOutlined } from '@ant-design/icons-vue'
import { sendEmailCode, getSliderCaptcha, verifySlider, register } from '../api/auth'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()

const form = ref({
  username: '',
  email: '',
  password: '',
  code: '',
})
const codeLoading = ref(false)
const registerLoading = ref(false)

const captchaVisible = ref(false)
const captchaToken = ref('')
const backgroundImage = ref('')
const sliderImage = ref('')
const sliderY = ref(0)
const sliderLeft = ref(0)
const dragging = ref(false)
const verified = ref(false)

const SLIDER_WIDTH = 50
const containerWidth = 280

async function openCaptchaModal() {
  if (!form.value.email) {
    message.warning('请先填写邮箱')
    return
  }
  captchaVisible.value = true
  await loadCaptcha()
}

async function loadCaptcha() {
  try {
    const res = await getSliderCaptcha()
    if (res.data.code === 200) {
      const data = res.data.data
      captchaToken.value = data.token
      backgroundImage.value = data.backgroundImage
      sliderImage.value = data.sliderImage
      sliderY.value = data.sliderY
      sliderLeft.value = 0
      verified.value = false
    } else {
      message.error(res.data.msg || '获取验证码失败')
    }
  } catch (e: any) {
    message.error(e?.response?.data?.msg || '获取验证码失败')
  }
}

function startDrag(e: MouseEvent | TouchEvent) {
  if (verified.value) return
  dragging.value = true
  const startX = 'touches' in e ? e.touches[0].clientX : e.clientX
  const startLeft = sliderLeft.value

  const move = (ev: MouseEvent | TouchEvent) => {
    const clientX = 'touches' in ev ? ev.touches[0].clientX : ev.clientX
    const delta = clientX - startX
    sliderLeft.value = Math.max(0, Math.min(containerWidth - SLIDER_WIDTH, startLeft + delta))
  }

  const up = async () => {
    dragging.value = false
    window.removeEventListener('mousemove', move as EventListener)
    window.removeEventListener('mouseup', up as EventListener)
    window.removeEventListener('touchmove', move as EventListener)
    window.removeEventListener('touchend', up as EventListener)

    try {
      const res = await verifySlider({ token: captchaToken.value, position: sliderLeft.value })
      if (res.data.code === 200) {
        verified.value = true
        await sendEmailCodeAfterVerify(res.data.data)
      } else {
        message.error(res.data.msg || '验证失败')
        sliderLeft.value = 0
        await loadCaptcha()
      }
    } catch (e: any) {
      message.error(e?.response?.data?.msg || '验证失败')
      sliderLeft.value = 0
      await loadCaptcha()
    }
  }

  window.addEventListener('mousemove', move as EventListener)
  window.addEventListener('mouseup', up as EventListener)
  window.addEventListener('touchmove', move as EventListener)
  window.addEventListener('touchend', up as EventListener)
}

async function sendEmailCodeAfterVerify(token: string) {
  try {
    const res = await sendEmailCode({ email: form.value.email, captchaToken: token })
    if (res.data.code === 200) {
      message.success('验证码已发送')
      captchaVisible.value = false
    } else {
      message.error(res.data.msg || '发送失败')
      verified.value = false
      sliderLeft.value = 0
      await loadCaptcha()
    }
  } catch (e: any) {
    message.error(e?.response?.data?.msg || '发送失败')
    verified.value = false
    sliderLeft.value = 0
    await loadCaptcha()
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

      <div class="flex gap-2 mb-6">
        <a-input v-model:value="form.code" size="large" placeholder="邮箱验证码" class="flex-1">
          <template #prefix><SafetyOutlined /></template>
        </a-input>
        <a-button size="large" @click="openCaptchaModal" :loading="codeLoading" class="whitespace-nowrap">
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

    <a-modal
      v-model:open="captchaVisible"
      title="请完成滑块验证"
      :footer="null"
      width="360px"
      centered
      @cancel="captchaVisible = false"
    >
      <div class="slider-captcha-modal">
        <div class="captcha-bg">
          <img :src="backgroundImage" alt="background" />
          <div
            class="captcha-slider"
            :style="{ left: sliderLeft + 'px', top: sliderY + 'px' }"
            @mousedown="startDrag"
            @touchstart.prevent="startDrag"
          >
            <img :src="sliderImage" alt="slider" />
          </div>
        </div>

        <div class="captcha-track">
          <div class="captcha-track-text">
            {{ verified ? '验证通过' : '拖动滑块完成拼图' }}
          </div>
          <div
            class="captcha-thumb"
            :class="{ success: verified, dragging }"
            :style="{ left: sliderLeft + 'px' }"
            @mousedown="startDrag"
            @touchstart.prevent="startDrag"
          >
            <span v-if="!verified">&gt;</span>
            <span v-else>✓</span>
          </div>
        </div>

        <div class="captcha-refresh" @click="loadCaptcha">刷新验证码</div>
      </div>
    </a-modal>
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

.mb-4 {
  margin-bottom: 16px;
}

.mb-6 {
  margin-bottom: 24px;
}

.mt-4 {
  margin-top: 16px;
}

.flex {
  display: flex;
}

.gap-2 {
  gap: 8px;
}

.flex-1 {
  flex: 1;
}

.whitespace-nowrap {
  white-space: nowrap;
}

.text-center {
  text-align: center;
}

.text-gray-500 {
  color: #6b7280;
}

.text-sm {
  font-size: 14px;
}

.slider-captcha-modal {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 8px 0;
}

.captcha-bg {
  width: 280px;
  height: 155px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  background-color: #f3f4f6;
  margin: 0 auto;
}

.captcha-bg img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.captcha-slider {
  position: absolute;
  top: 0;
  left: 0;
  width: 50px;
  height: 50px;
  border-radius: 8px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
  overflow: hidden;
}

.captcha-slider img {
  width: 100%;
  height: 100%;
  display: block;
}

.captcha-track {
  height: 40px;
  background-color: #f3f4f6;
  border-radius: 9999px;
  position: relative;
  overflow: hidden;
  user-select: none;
  touch-action: none;
  width: 280px;
  margin: 0 auto;
}

.captcha-track-text {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: #6b7280;
  pointer-events: none;
}

.captcha-thumb {
  position: absolute;
  top: 0;
  left: 0;
  width: 40px;
  height: 40px;
  background-color: #8e4320;
  border-radius: 9999px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  cursor: pointer;
  transition: left 0.2s ease;
}

.captcha-thumb.success {
  background-color: #22c55e;
}

.captcha-thumb.dragging {
  transition: none;
}

.captcha-refresh {
  text-align: center;
  font-size: 13px;
  color: #8e4320;
  cursor: pointer;
}

.captcha-refresh:hover {
  color: #7a3819;
}
</style>
