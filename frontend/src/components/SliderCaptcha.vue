<script setup lang="ts">
import { ref, computed } from 'vue'

const emit = defineEmits<{
  (e: 'success', ticket: string): void
}>()

const THUMB_WIDTH = 40
const trackRef = ref<HTMLElement | null>(null)
const left = ref(0)
const dragging = ref(false)
const success = ref(false)

const trackWidth = computed(() => {
  return trackRef.value ? trackRef.value.clientWidth : 320
})
const maxLeft = computed(() => Math.max(0, trackWidth.value - THUMB_WIDTH))

function startDrag(e: MouseEvent | TouchEvent) {
  if (success.value) return
  dragging.value = true
  const startX = 'touches' in e ? e.touches[0].clientX : e.clientX
  const startLeft = left.value

  const move = (ev: MouseEvent | TouchEvent) => {
    const clientX = 'touches' in ev ? ev.touches[0].clientX : ev.clientX
    const delta = clientX - startX
    left.value = Math.max(0, Math.min(maxLeft.value, startLeft + delta))
  }

  const up = () => {
    dragging.value = false
    window.removeEventListener('mousemove', move as EventListener)
    window.removeEventListener('mouseup', up as EventListener)
    window.removeEventListener('touchmove', move as EventListener)
    window.removeEventListener('touchend', up as EventListener)
    if (left.value >= maxLeft.value - 5) {
      success.value = true
      left.value = maxLeft.value
      emit('success', 'valid:' + Date.now())
    } else {
      left.value = 0
    }
  }

  window.addEventListener('mousemove', move as EventListener)
  window.addEventListener('mouseup', up as EventListener)
  window.addEventListener('touchmove', move as EventListener)
  window.addEventListener('touchend', up as EventListener)
}

function reset() {
  left.value = 0
  success.value = false
  dragging.value = false
}

defineExpose({ reset })
</script>

<template>
  <div ref="trackRef" class="slider-captcha">
    <div class="slider-track-text">
      {{ success ? '验证通过' : '按住滑块拖到最右侧' }}
    </div>
    <div
      class="slider-thumb"
      :class="{ success, dragging }"
      :style="{ left: left + 'px' }"
      @mousedown="startDrag"
      @touchstart.prevent="startDrag"
    >
      <span v-if="!success">&gt;</span>
      <span v-else>✓</span>
    </div>
  </div>
</template>

<style scoped>
.slider-captcha {
  position: relative;
  height: 40px;
  background-color: #f3f4f6;
  border-radius: 9999px;
  overflow: hidden;
  user-select: none;
  touch-action: none;
}

.slider-track-text {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: #6b7280;
  pointer-events: none;
}

.slider-thumb {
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

.slider-thumb.success {
  background-color: #22c55e;
}

.slider-thumb.dragging {
  transition: none;
}
</style>