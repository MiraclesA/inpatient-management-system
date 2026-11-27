<script setup>
import { ref, computed, onMounted } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import FormField from '@/components/ui/FormField.vue'
import { getPublicBeds } from '@/api/modules/ward'
import { sendCall } from '@/api/modules/message'
import { toast } from '@/stores/toast'
import { validateForm, rules } from '@/utils/validators'

/**
 * 病人端 · 呼叫服务（模拟病人微信小程序的床旁呼叫）
 * 选择自己所在病房/病床 → 呼叫医生或护士 → 消息推送至医护消息中心
 */
const patients = ref([])
const loading = ref(false)
const sending = ref(false)
const sent = ref(false)
const sentText = ref('')

const form = ref({ patientId: '', target: '', note: '' })
const errors = ref({})

const bedOptions = computed(() =>
  patients.value.map((p) => ({
    label: `${p.building}${p.wardName}病房 ${p.bed}床`,
    value: `${p.wardId}-${p.bed}`,
  })),
)

const targetOptions = [
  { label: '呼叫护士', value: 'nurse' },
  { label: '呼叫医生', value: 'doctor' },
]

const fetchPatients = async () => {
  loading.value = true
  try {
    patients.value = await getPublicBeds()
  } catch (e) {
    toast(e.message || '加载床位信息失败', 'error')
  } finally {
    loading.value = false
  }
}
onMounted(fetchPatients)

const validators = {
  patientId: [rules.required('请选择您所在的病房与病床')],
  target: [rules.required('请选择呼叫对象')],
}

const onCall = async () => {
  errors.value = validateForm(form.value, validators)
  if (Object.keys(errors.value).length) return

  const patient = patients.value.find((p) => `${p.wardId}-${p.bed}` === form.value.patientId)
  sending.value = true
  try {
    await sendCall({ room: patient?.wardName, bed: patient?.bed, target: form.value.target })
    sent.value = true
    sentText.value =
      `已通知${form.value.target === 'doctor' ? '医生' : '护士'}前往 ` +
      `${patient?.building}${patient?.wardName}病房 ${patient?.bed}床`
    toast('呼叫已发送，请稍候')
  } catch (e) {
    toast(e.message || '呼叫失败，请稍后重试', 'error')
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="call-page">
    <header class="call-header">
      <span class="call-header__logo">🔔</span>
      <h1>呼叫医护</h1>
      <p>病人可在床旁呼叫医生或护士到病床进行检查（模拟病人微信小程序端）</p>
      <nav class="call-header__links">
        <router-link to="/">返回首页</router-link> ·
        <router-link to="/apply">申请住院</router-link> ·
        <router-link to="/request-discharge">申请出院</router-link>
      </nav>
    </header>

    <div class="call-form card">
      <template v-if="loading">
        <AppSpinner block text="正在加载在院床位…" />
      </template>

      <template v-else>
        <FormField label="我的床位" required :error="errors.patientId">
          <AppSelect v-model="form.patientId" :options="bedOptions" placeholder="请选择您所在的病房与病床"
            :error="errors.patientId" />
        </FormField>

        <FormField label="呼叫对象" required :error="errors.target">
          <div class="target-group">
            <button v-for="t in targetOptions" :key="t.value" type="button" class="target-btn"
              :class="{ active: form.target === t.value }" @click="form.target = t.value">
              <span class="target-btn__icon">{{ t.value === 'doctor' ? '🩺' : '💉' }}</span>
              {{ t.label }}
            </button>
          </div>
        </FormField>

        <FormField label="补充说明（选填）">
          <AppInput v-model="form.note" placeholder="如：输液快结束了" maxlength="50" />
        </FormField>

        <AppButton block :loading="sending" @click="onCall">
          {{ sending ? '呼叫中…' : '发 起 呼 叫' }}
        </AppButton>

        <Transition name="fade">
          <div v-if="sent" class="call-success">
            ✅ {{ sentText }}，医护将尽快到达
          </div>
        </Transition>

        <p class="call-tip">提示：呼叫消息将实时推送到护士/医生的消息中心工作台</p>
      </template>
    </div>
  </div>
</template>

<style scoped>
.call-page {
  min-height: 100vh;
  background: linear-gradient(180deg, #fff7ed 0%, #f5f7fb 30%);
  padding: 24px 16px 60px;
}
.call-header { text-align: center; margin-bottom: 20px; }
.call-header__logo { font-size: 38px; }
.call-header h1 { font-size: 22px; margin: 8px 0 6px; }
.call-header p { font-size: 13px; color: var(--text-2); max-width: 420px; margin: 0 auto 10px; line-height: 1.6; }
.call-header__links { font-size: 12px; color: var(--text-3); }
.call-form { max-width: 460px; margin: 0 auto; padding: 24px; }
.target-group { display: flex; gap: 10px; }
.target-btn {
  flex: 1;
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  border: 1px solid var(--border);
  background: #fff;
  border-radius: 10px;
  padding: 14px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
}
.target-btn__icon { font-size: 24px; }
.target-btn:hover { border-color: var(--primary); }
.target-btn.active { border-color: var(--primary); background: var(--primary-light); color: var(--primary); font-weight: 600; }
.call-success {
  margin-top: 14px;
  background: var(--success-light);
  color: var(--success);
  border-radius: 8px;
  padding: 10px 14px;
  font-size: 13px;
}
.call-tip { margin-top: 12px; font-size: 12px; color: var(--text-3); text-align: center; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
