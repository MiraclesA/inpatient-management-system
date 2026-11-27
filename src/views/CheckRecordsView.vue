<script setup>
import { ref, onMounted } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppTextarea from '@/components/ui/AppTextarea.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import FormField from '@/components/ui/FormField.vue'
import { getPatients } from '@/api/modules/patient'
import { getCheckRecords, addCheckRecord } from '@/api/modules/check'
import { auth } from '@/stores/auth'
import { toast } from '@/stores/toast'
import { validateForm, rules } from '@/utils/validators'

/**
 * 检查记录（医生）：书写病人的检查结果
 */
const patients = ref([])
const patientsLoading = ref(false)

const form = ref({ patientId: '', content: '' })
const errors = ref({})
const submitting = ref(false)

const records = ref([])
const recordsLoading = ref(false)

const fetchPatients = async () => {
  patientsLoading.value = true
  try {
    patients.value = await getPatients({})
  } catch (e) {
    toast(e.message || '获取病人列表失败', 'error')
  } finally {
    patientsLoading.value = false
  }
}

const fetchRecords = async () => {
  recordsLoading.value = true
  try {
    records.value = await getCheckRecords()
  } catch (e) {
    toast(e.message || '获取检查记录失败', 'error')
  } finally {
    recordsLoading.value = false
  }
}

onMounted(() => {
  fetchPatients()
  fetchRecords()
})

const validators = {
  patientId: [rules.required('请选择病人')],
  content: [rules.required('请填写检查结果'), rules.minLen(5, '检查结果至少填写5个字符')],
}

const onSubmit = async () => {
  errors.value = validateForm(form.value, validators)
  if (Object.keys(errors.value).length) return

  submitting.value = true
  try {
    await addCheckRecord({ ...form.value, doctor: auth.user?.name })
    toast('检查结果已保存')
    form.value.content = ''
    fetchRecords()
  } catch (e) {
    toast(e.message || '保存失败', 'error')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="page">
    <h2 class="page-title">检查记录</h2>
    <p class="page-desc">医生书写病人的检查结果，保存后可在病人详情与疗程表中查看</p>

    <div class="check-layout">
      <!-- 书写检查结果 -->
      <div class="card check-form">
        <h3 class="check-form__title">🩺 新增检查结果</h3>
        <FormField label="病人" required :error="errors.patientId">
          <div v-if="patientsLoading"><AppSpinner text="加载病人列表…" /></div>
          <AppSelect v-else v-model="form.patientId" :error="errors.patientId"
            :options="patients.map((p) => ({ label: `${p.name}（${p.disease} / ${p.building}${p.wardName}-${p.bed}床）`, value: p.id }))"
            placeholder="请选择病人" />
        </FormField>
        <FormField label="检查结果" required :error="errors.content">
          <AppTextarea v-model="form.content" :rows="5" :maxlength="500"
            placeholder="如：双肺呼吸音粗，可闻及湿啰音，继续抗感染治疗…" />
        </FormField>
        <AppButton block :loading="submitting" @click="onSubmit">保存检查结果</AppButton>
      </div>

      <!-- 历史记录 -->
      <div class="card check-records">
        <h3 class="check-form__title">📋 历史检查记录</h3>
        <div v-if="recordsLoading"><AppSpinner block text="加载记录…" /></div>
        <AppEmpty v-else-if="records.length === 0" text="暂无检查记录" hint="保存的第一条检查结果将显示在这里" />
        <ul v-else class="record-list">
          <li v-for="r in records" :key="r.id" class="record">
            <div class="record__head">
              <strong>{{ r.patientName }}</strong>
              <span class="text-weak">{{ r.time }}</span>
            </div>
            <p class="record__content">{{ r.content }}</p>
            <p class="record__doctor">记录医生：{{ r.doctor }}</p>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<style scoped>
.check-layout { display: grid; grid-template-columns: 380px 1fr; gap: 16px; align-items: start; }
.check-form__title { font-size: 15px; margin-bottom: 16px; }
.record-list { display: flex; flex-direction: column; gap: 10px; max-height: 60vh; overflow-y: auto; }
.record { border: 1px solid var(--border-light); border-radius: 10px; padding: 12px 14px; }
.record__head { display: flex; justify-content: space-between; margin-bottom: 6px; }
.record__content { font-size: 13px; line-height: 1.7; color: var(--text-2); }
.record__doctor { font-size: 12px; color: var(--text-3); margin-top: 6px; }
@media (max-width: 768px) {
  .check-layout { grid-template-columns: 1fr; }
}
</style>
