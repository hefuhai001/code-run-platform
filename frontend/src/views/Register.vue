<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, MailOutlined, LockOutlined, SafetyOutlined } from '@ant-design/icons-vue'
import { register } from '../api/auth'
import { useUserStore } from '../stores/user'
import SliderCaptchaModal from '../components/SliderCaptchaModal.vue'

const router = useRouter()
const userStore = useUserStore()

const form = ref({
  username: '',
  email: '',
  password: '',
  code: '',
})
const registerLoading = ref(false)
const captchaVisible = ref(false)

function openCaptchaModal() {
  if (!form.value.email) {
    message.warning('请先填写邮箱')
    return
  }
  captchaVisible.value = true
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
  <div class="flex min-h-screen items-center justify-center bg-[#F5F5F7]">
    <div class="w-full max-w-[420px] rounded-2xl border border-black/[0.06] bg-white p-10 shadow-lg shadow-black/[0.06]">
      <div class="mb-8 text-center">
        <div class="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-[#007AFF] text-2xl font-bold text-white shadow-sm">
          C
        </div>
        <h1 class="mb-1 text-2xl font-bold text-[#1D1D1F]">Code Run Platform</h1>
        <p class="m-0 text-sm text-[#6E6E73]">创建新账号</p>
      </div>

      <a-input v-model:value="form.username" size="large" placeholder="用户名" class="mb-4">
        <template #prefix><UserOutlined class="text-[#8E8E93]" /></template>
      </a-input>

      <a-input v-model:value="form.email" size="large" placeholder="邮箱" class="mb-4">
        <template #prefix><MailOutlined class="text-[#8E8E93]" /></template>
      </a-input>

      <a-input-password v-model:value="form.password" size="large" placeholder="密码" class="mb-4">
        <template #prefix><LockOutlined class="text-[#8E8E93]" /></template>
      </a-input-password>

      <div class="flex gap-2 mb-6">
        <a-input v-model:value="form.code" size="large" placeholder="邮箱验证码" class="flex-1">
          <template #prefix><SafetyOutlined class="text-[#8E8E93]" /></template>
        </a-input>
        <a-button size="large" @click="openCaptchaModal" class="whitespace-nowrap border-black/[0.06] text-[#1D1D1F]">
          获取验证码
        </a-button>
      </div>

      <a-button
        type="primary"
        size="large"
        block
        :loading="registerLoading"
        class="bg-[#007AFF] hover:!bg-[#0056D3] border-[#007AFF] hover:!border-[#0056D3]"
        @click="handleRegister"
      >
        注册
      </a-button>

      <div class="mt-4 text-center text-[13px] text-[#6E6E73]">
        已有账号？<router-link to="/login" class="text-[#007AFF] hover:text-[#0056D3]">立即登录</router-link>
      </div>
    </div>

    <SliderCaptchaModal v-model:open="captchaVisible" :email="form.email" />
  </div>
</template>

<style scoped>
:host {
  display: block;
}
</style>
