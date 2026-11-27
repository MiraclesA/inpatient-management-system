<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppButton from '@/components/ui/AppButton.vue'
import AppInput from '@/components/ui/AppInput.vue'
import FormField from '@/components/ui/FormField.vue'
import { login } from '@/api/modules/auth'
import { setAuth } from '@/stores/auth'
import { toast } from '@/stores/toast'
import { validateForm, rules } from '@/utils/validators'

const router = useRouter()
const route = useRoute()

const form = reactive({ username: '', password: '' })
const errors = ref({})
const loading = ref(false)

/** 快捷演示账号 */
const quickAccounts = [
  { label: '医生', username: 'doctor', desc: '张三 · 主治医生' },
  { label: '护士', username: 'nurse', desc: '李梅 · 护士' },
  { label: '管理员', username: 'admin', desc: '王强 · 住院管理人员' },
]
const fillQuick = (u) => {
  form.username = u
  form.password = '123456'
  errors.value = {}
}

const validators = {
  username: [rules.required('请输入用户名')],
  password: [rules.minLen(6, '密码至少 6 位')],
}

const onSubmit = async () => {
  errors.value = validateForm(form, validators)
  if (Object.keys(errors.value).length) return

  loading.value = true
  try {
    const { token, user } = await login({ ...form })
    setAuth(token, user)
    toast(`欢迎回来，${user.name}（${user.title}）`)
    router.push(route.query.redirect || '/')
  } catch (e) {
    toast(e.message || '登录失败，请稍后重试', 'error')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card card">
      <div class="login-head">
        <span class="login-logo">🏥</span>
        <h1>住院病人管理系统</h1>
        <p>医生 / 护士 / 住院管理人员 登录入口</p>
      </div>

      <FormField label="用户名" required :error="errors.username">
        <AppInput v-model="form.username" placeholder="请输入用户名" :error="errors.username" />
      </FormField>
      <FormField label="密码" required :error="errors.password">
        <AppInput v-model="form.password" type="password" placeholder="请输入密码" :error="errors.password"
          @keyup.enter="onSubmit" />
      </FormField>

      <AppButton block :loading="loading" @click="onSubmit">{{ loading ? '登录中…' : '登 录' }}</AppButton>

      <div class="quick-login">
        <p class="quick-login__tip">演示账号快捷填入（密码 123456）：</p>
        <div class="quick-login__list">
          <button v-for="q in quickAccounts" :key="q.username" class="quick-login__btn"
            @click="fillQuick(q.username)">
            <strong>{{ q.label }}</strong>
            <span>{{ q.desc }}</span>
          </button>
        </div>
      </div>

      <div class="login-links">
        病人入口：
        <router-link to="/apply">申请住院</router-link> ·
        <router-link to="/request-discharge">申请出院</router-link> ·
        <router-link to="/call">呼叫医护</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #eaf2ff 0%, #f5f7fb 45%, #e8f7f4 100%);
  padding: 20px;
}
.login-card { width: 400px; max-width: 100%; padding: 32px 28px; }
.login-head { text-align: center; margin-bottom: 24px; }
.login-logo { font-size: 40px; }
.login-head h1 { font-size: 20px; margin: 8px 0 4px; }
.login-head p { font-size: 12px; color: var(--text-3); }
.quick-login { margin-top: 22px; border-top: 1px dashed var(--border); padding-top: 14px; }
.quick-login__tip { font-size: 12px; color: var(--text-3); margin-bottom: 8px; }
.quick-login__list { display: flex; gap: 8px; }
.quick-login__btn {
  flex: 1;
  border: 1px solid var(--border);
  background: #fff;
  border-radius: 8px;
  padding: 8px 6px;
  cursor: pointer;
  transition: all 0.15s;
  display: flex; flex-direction: column; gap: 2px;
}
.quick-login__btn:hover { border-color: var(--primary); background: var(--primary-light); }
.quick-login__btn strong { font-size: 13px; color: var(--primary); }
.quick-login__btn span { font-size: 11px; color: var(--text-3); }
.login-links { margin-top: 18px; text-align: center; font-size: 12px; color: var(--text-3); }
</style>
