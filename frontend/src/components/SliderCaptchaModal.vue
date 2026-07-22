<script setup lang="ts">
import { ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { RightOutlined, CheckOutlined } from '@ant-design/icons-vue'
import { getSliderCaptcha, verifySlider, sendEmailCode } from '../api/auth'

const props = defineProps<{
  open: boolean
  email: string
}>()

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
  (e: 'success'): void
}>()

const captchaToken = ref('')
const backgroundImage = ref('')
const sliderImage = ref('')
const sliderY = ref(0)
const sliderLeft = ref(0)
const dragging = ref(false)
const verified = ref(false)

const SLIDER_WIDTH = 50
const containerWidth = 280

watch(() => props.open, (visible) => {
  if (visible) {
    loadCaptcha()
  }
})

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
    const res = await sendEmailCode({ email: props.email, captchaToken: token })
    if (res.data.code === 200) {
      message.success('验证码已发送')
      close()
      emit('success')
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

function close() {
  emit('update:open', false)
}

function handleCancel() {
  close()
}
</script>

<template>
  <a-modal
    :open="open"
    title="请完成滑块验证"
    :footer="null"
    width="360px"
    centered
    @cancel="handleCancel"
  >
    <div class="flex flex-col gap-3 py-2">
      <div
        class="relative mx-auto w-[280px] h-[155px] rounded-xl overflow-hidden bg-background"
      >
        <img :src="backgroundImage" alt="background" class="w-full h-full object-cover block" />
        <div
          class="absolute top-0 left-0 w-[50px] h-[50px] rounded-xl cursor-pointer shadow-md overflow-hidden border border-white/50"
          :style="{ left: sliderLeft + 'px', top: sliderY + 'px' }"
          @mousedown="startDrag"
          @touchstart.prevent="startDrag"
        >
          <img :src="sliderImage" alt="slider" class="w-full h-full block" />
        </div>
      </div>

      <div class="relative mx-auto w-[280px] h-10 bg-background rounded-full overflow-hidden select-none touch-none">
        <div class="absolute inset-0 flex items-center justify-center text-[13px] text-text-tertiary pointer-events-none">
          {{ verified ? '验证通过' : '拖动滑块完成拼图' }}
        </div>
        <div
          class="absolute top-0 left-0 w-10 h-10 rounded-full bg-primary flex items-center justify-center text-surface cursor-pointer transition-all duration-200"
          :class="{ 'bg-success': verified, 'transition-none': dragging }"
          :style="{ left: sliderLeft + 'px' }"
          @mousedown="startDrag"
          @touchstart.prevent="startDrag"
        >
          <RightOutlined v-if="!verified" />
          <CheckOutlined v-else />
        </div>
      </div>

      <div
        class="text-center text-[13px] text-primary cursor-pointer hover:text-primary-dark"
        @click="loadCaptcha"
      >
        刷新验证码
      </div>
    </div>
  </a-modal>
</template>
