<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppModal from '@/components/ui/AppModal.vue'
import AppInput from '@/components/ui/AppInput.vue'
import FormField from '@/components/ui/FormField.vue'
import { getActiveTimers, createTimer, cancelTimer } from '@/api/modules/message'
import { toast } from '@/stores/toast'

/**
 * 定时器按钮（用于"排痰"等护理项目）
 * 设置时间（分钟）→ 倒计时 → 结束后向护士发送消息 "{room}房{bed}床排痰结束"
 */
const props = defineProps({
  itemName: { type: String, required: true }, // 项目名，如"排痰"
  room: { type: [String, Number], required: true },
  bed: { type: [String, Number], required: true },
})

const showModal = ref(false)
const minutes = ref(5)
const remain = ref(0) // 剩余秒数
let tickId = null
const activeTimer = ref(null)
let disposed = false
const sending = ref(false)

const presets = [3, 5, 10]

const fmtRemain = () => {
  const s = remain.value
  return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`
}

const onSet = async () => {
  if (sending.value) return
  const m = Number(minutes.value)
  if (!Number.isFinite(m) || m < 1 || m > 120) {
    toast('请输入 1-120 之间的分钟数', 'error')
    return
  }
  sending.value = true
  try {
    activeTimer.value = await createTimer({ room: props.room, bed: props.bed, itemName: props.itemName, minutes: m })
    if (disposed) return
    showModal.value = false
    startDisplay()
    toast('定时已设置，离开页面后仍会继续')
  } catch (e) {
    toast(e.message || '设置定时失败', 'error')
  } finally {
    sending.value = false
  }
}

// 倒计时仅负责显示；到时通知由后端执行，页面销毁不会取消任务。
const updateDisplay = () => {
  if (!activeTimer.value) return
  remain.value = Math.max(0, Math.ceil((Number(activeTimer.value.dueAt) - Date.now()) / 1000))
  if (remain.value <= 0) {
    stopDisplay()
    activeTimer.value = null
  }
}

const startDisplay = () => {
  stopDisplay()
  updateDisplay()
  if (remain.value > 0) tickId = setInterval(() => {
    updateDisplay()
  }, 1000)
}

const stopDisplay = () => {
  if (tickId) clearInterval(tickId)
  tickId = null
}

const cancel = async () => {
  if (!activeTimer.value || sending.value) return
  sending.value = true
  try {
    await cancelTimer(activeTimer.value.id)
    stopDisplay()
    activeTimer.value = null
    remain.value = 0
    toast('定时已取消')
  } catch (e) {
    toast(e.message || '取消定时失败', 'error')
  } finally {
    sending.value = false
  }
}

onMounted(async () => {
  try {
    const timers = await getActiveTimers()
    if (disposed) return
    activeTimer.value = timers.find((timer) => String(timer.room) === String(props.room) && String(timer.bed) === String(props.bed) && timer.itemName === props.itemName) || null
    if (activeTimer.value) startDisplay()
  } catch (e) {
    if (!disposed) toast(e.message || '无法加载定时任务', 'error')
  }
})
onBeforeUnmount(() => {
  disposed = true
  stopDisplay()
})
</script>

<template>
  <span class="timer-btn">
    <template v-if="remain > 0">
      <span class="timer-btn__count" title="定时进行中">⏳ {{ fmtRemain() }}</span>
      <button class="timer-btn__cancel" title="取消定时" @click="cancel">✕</button>
    </template>
    <template v-else>
      <span v-if="sending" class="timer-btn__sending">发送中…</span>
      <button class="timer-btn__set" :title="`设置${itemName}定时器`" @click="showModal = true">⏱ 定时</button>
    </template>

    <AppModal v-model="showModal" :title="`设置「${itemName}」定时器`" width="380px">
      <p class="timer-btn__tip">
        定时结束后将自动通知护士：{{ room }}房{{ bed }}床{{ itemName }}结束
      </p>
      <div class="timer-btn__presets">
        <AppButton
          v-for="m in presets"
          :key="m"
          :variant="Number(minutes) === m ? 'primary' : 'secondary'"
          size="sm"
          @click="minutes = m"
        >{{ m }} 分钟</AppButton>
      </div>
      <FormField label="自定义时间（分钟）" required>
        <AppInput v-model="minutes" type="number" placeholder="如 5" />
      </FormField>
      <template #footer>
        <AppButton variant="ghost" @click="showModal = false">取消</AppButton>
        <AppButton :loading="sending" @click="onSet">开始定时</AppButton>
      </template>
    </AppModal>
  </span>
</template>

<style scoped>
.timer-btn { display: inline-flex; align-items: center; gap: 6px; }
.timer-btn__set {
  border: 1px solid var(--primary);
  background: #fff;
  color: var(--primary);
  border-radius: 999px;
  padding: 2px 10px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}
.timer-btn__set:hover { background: var(--primary-light); }
.timer-btn__count {
  font-size: 12px;
  color: var(--warning);
  background: var(--warning-light);
  padding: 2px 8px;
  border-radius: 999px;
  font-variant-numeric: tabular-nums;
}
.timer-btn__cancel {
  border: none; background: none; cursor: pointer;
  color: var(--text-3); font-size: 11px;
}
.timer-btn__cancel:hover { color: var(--danger); }
.timer-btn__sending { font-size: 12px; color: var(--text-3); }
.timer-btn__tip { font-size: 13px; color: var(--text-2); margin-bottom: 12px; }
.timer-btn__presets { display: flex; gap: 8px; margin-bottom: 8px; }
</style>
