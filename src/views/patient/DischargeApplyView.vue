<script setup>
import { computed, onMounted, ref } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import FormField from '@/components/ui/FormField.vue'
import { getPublicBeds } from '@/api/modules/ward'
import { submitDischarge } from '@/api/modules/discharge'
import { toast } from '@/stores/toast'

// 公开入口只展示床位，不显示病人姓名和病历。
const beds = ref([])
const selected = ref('')
const loading = ref(true)
const submitting = ref(false)
const success = ref(false)
const error = ref('')
const bedKey = (bed) => `${bed.wardId}-${bed.bed}`
const options = computed(() => beds.value.map((bed) => ({
  value: bedKey(bed),
  label: `${bed.building}${bed.wardName}病房 ${bed.bed}床`,
})))

onMounted(async () => {
  try {
    beds.value = await getPublicBeds()
  } catch (e) {
    error.value = e.message || '床位信息加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
})

async function submit() {
  const bed = beds.value.find((item) => bedKey(item) === selected.value)
  if (!bed) {
    error.value = '请选择所在床位'
    return
  }
  if (submitting.value) return
  error.value = ''
  submitting.value = true
  try {
    await submitDischarge({ wardId: bed.wardId, bed: bed.bed })
    success.value = true
    toast('出院申请已提交')
  } catch (e) {
    error.value = e.message || '提交失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="discharge-apply-page">
    <header class="discharge-apply-header">
      <span class="discharge-apply-logo">📋</span>
      <h1>出院申请</h1>
      <p>提交后由主治医生和住院管理人员审核。</p>
      <nav>
        <router-link to="/login">返回登录</router-link> ·
        <router-link to="/apply">申请住院</router-link> ·
        <router-link to="/call">呼叫医护</router-link>
      </nav>
    </header>
    <div class="discharge-apply-form card">
      <AppSpinner v-if="loading" block text="正在加载床位…" />
      <template v-else-if="success">
        <h2>申请已提交</h2>
        <p>请等待主治医生和住院管理人员审核。</p>
        <router-link to="/login">返回登录</router-link>
      </template>
      <template v-else>
        <FormField label="我的床位" required :error="error">
          <AppSelect v-model="selected" :options="options" placeholder="请选择您所在的病房与病床" :error="error" />
        </FormField>
        <p class="discharge-apply-tip">费用需由住院管理人员核实；提交申请并不代表已办理出院。</p>
        <AppButton block :loading="submitting" @click="submit">提交出院申请</AppButton>
      </template>
    </div>
  </div>
</template>

<style scoped>
.discharge-apply-page { min-height: 100vh; background: #f5f7fb; padding: 24px 16px 60px; }
.discharge-apply-header { text-align: center; margin-bottom: 20px; }
.discharge-apply-logo { font-size: 38px; }
.discharge-apply-header h1 { font-size: 22px; margin: 8px 0 6px; }
.discharge-apply-header p, .discharge-apply-header nav { color: var(--text-2); font-size: 13px; }
.discharge-apply-form { max-width: 460px; margin: 0 auto; padding: 24px; }
.discharge-apply-form h2 { font-size: 18px; margin-bottom: 10px; }
.discharge-apply-tip { color: var(--text-3); font-size: 12px; margin: 16px 0; }
</style>
