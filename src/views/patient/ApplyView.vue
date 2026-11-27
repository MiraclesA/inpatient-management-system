<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import AppButton from '@/components/ui/AppButton.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppTextarea from '@/components/ui/AppTextarea.vue'
import FormField from '@/components/ui/FormField.vue'
import AppModal from '@/components/ui/AppModal.vue'
import { submitAdmission } from '@/api/modules/admission'
import { toast } from '@/stores/toast'
import { validateForm, rules } from '@/utils/validators'

/**
 * 病人端 · 住院申请（浏览器 / 小程序入口，无需登录）
 * 提交个人信息 → 住院管理人员审核 → 病床足够则通过并指定病床
 */
const router = useRouter()

const departments = ['呼吸内科', '心血管内科', '消化内科', '普外科', '骨科', '儿科']

const form = reactive({
  name: '', age: '', gender: '', phone: '', address: '', department: '', symptom: '',
})

const errors = ref({})
const submitting = ref(false)
const successVisible = ref(false)
const successName = ref('')

const validators = {
  name: [rules.name('请输入真实姓名（2-20个字符）')],
  age: [rules.required('请输入年龄'), rules.age()],
  gender: [rules.required('请选择性别')],
  phone: [rules.phone()],
  address: [rules.minLen(5, '请填写详细的家庭住址（至少5个字符）')],
  department: [rules.required('请选择拟入住科室')],
  symptom: [rules.required('请简述病情'), rules.minLen(5, '病情说明至少填写5个字符')],
}

const onSubmit = async () => {
  errors.value = validateForm(form, validators)
  if (Object.keys(errors.value).length) {
    toast('表单存在未通过校验的项，请检查后重试', 'error')
    return
  }
  submitting.value = true
  try {
    await submitAdmission({ ...form, age: Number(form.age) })
    successName.value = form.name
    successVisible.value = true
  } catch (e) {
    toast(e.message || '提交失败，请稍后重试', 'error')
  } finally {
    submitting.value = false
  }
}

const resetAll = () => {
  Object.assign(form, { name: '', age: '', gender: '', phone: '', address: '', department: '', symptom: '' })
  errors.value = {}
  successVisible.value = false
}

const finishAndBack = () => {
  resetAll()
  router.push('/login')
}
</script>

<template>
  <div class="apply-page">
    <header class="apply-header">
      <span class="apply-header__logo">🏥</span>
      <h1>住院申请</h1>
      <p>提交个人信息后，由住院管理人员审核；病床充足时将为您安排病房与病床</p>
      <nav class="apply-header__links">
        <router-link to="/">返回首页</router-link> ·
        <router-link to="/call">呼叫医护</router-link> ·
        <router-link to="/request-discharge">申请出院</router-link>
      </nav>
    </header>

    <div class="apply-form card">
      <div class="form-grid">
        <FormField label="姓名" required :error="errors.name">
          <AppInput v-model="form.name" placeholder="请输入真实姓名" :error="errors.name" />
        </FormField>

        <FormField label="年龄" required :error="errors.age">
          <AppInput v-model="form.age" type="number" placeholder="如 35" :error="errors.age" />
        </FormField>

        <FormField label="性别" required :error="errors.gender">
          <AppSelect v-model="form.gender" :options="['男', '女']" placeholder="请选择" :error="errors.gender" />
        </FormField>

        <FormField label="联系方式" required :error="errors.phone">
          <AppInput v-model="form.phone" type="tel" maxlength="11" placeholder="请输入手机号" :error="errors.phone" />
        </FormField>

        <FormField label="拟入住科室" required :error="errors.department">
          <AppSelect v-model="form.department" :options="departments" placeholder="请选择科室" :error="errors.department" />
        </FormField>

        <FormField label="家庭住址" required :error="errors.address">
          <AppInput v-model="form.address" placeholder="如 幸福市平安区幸福路12号" :error="errors.address" />
        </FormField>
      </div>

      <FormField label="病情说明" required :error="errors.symptom">
        <AppTextarea v-model="form.symptom" :rows="4" placeholder="请简述症状、患病时长等，便于医生评估"
          :error="errors.symptom" />
      </FormField>

      <div class="form-actions">
        <AppButton block :loading="submitting" @click="onSubmit">
          {{ submitting ? '提交中…' : '提交住院申请' }}
        </AppButton>
        <p class="form-tip">提交后可在医院前台查询审核结果；审核通过后病床将显示您的姓名</p>
      </div>
    </div>

    <!-- 成功弹窗 -->
    <AppModal :model-value="successVisible" title="申请提交成功" width="400px" :close-on-mask="false"
      @update:model-value="resetAll">
      <div class="success-box">
        <span class="success-box__icon">✅</span>
        <p><strong>{{ successName }}</strong>，您的住院申请已提交成功！</p>
        <p class="text-muted">住院管理人员将在审核后为您安排病床，请保持手机畅通。</p>
      </div>
      <template #footer>
        <AppButton variant="ghost" @click="resetAll">再申请一份</AppButton>
        <AppButton @click="finishAndBack">完成</AppButton>
      </template>
    </AppModal>
  </div>
</template>

<style scoped>
.apply-page {
  min-height: 100vh;
  background: linear-gradient(180deg, #eef4ff 0%, #f5f7fb 30%);
  padding: 24px 16px 60px;
}
.apply-header { text-align: center; margin-bottom: 20px; }
.apply-header__logo { font-size: 38px; }
.apply-header h1 { font-size: 22px; margin: 8px 0 6px; }
.apply-header p { font-size: 13px; color: var(--text-2); max-width: 420px; margin: 0 auto 10px; line-height: 1.6; }
.apply-header__links { font-size: 12px; color: var(--text-3); }
.apply-form { max-width: 720px; margin: 0 auto; padding: 24px; }
.form-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 0 16px; }
.form-grid > :nth-child(n+5) { grid-column: auto; }
.form-actions { margin-top: 8px; }
.form-tip { font-size: 12px; color: var(--text-3); text-align: center; margin-top: 10px; }
.success-box { text-align: center; padding: 8px 0; }
.success-box__icon { font-size: 40px; display: block; margin-bottom: 10px; }
.success-box p { margin-bottom: 6px; font-size: 14px; }
@media (max-width: 768px) {
  .form-grid { grid-template-columns: 1fr; }
}
</style>
