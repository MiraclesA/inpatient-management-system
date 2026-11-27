<script setup>
import { ref, computed, onMounted } from 'vue'
import { auth } from '@/stores/auth'
import AppButton from '@/components/ui/AppButton.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import AppTag from '@/components/ui/AppTag.vue'
import AppModal from '@/components/ui/AppModal.vue'
import AppTextarea from '@/components/ui/AppTextarea.vue'
import FormField from '@/components/ui/FormField.vue'
import { getDischarges, doctorReview, adminReview, payFee } from '@/api/modules/discharge'
import { toast } from '@/stores/toast'

/**
 * 出院管理
 * - 主治医生：审核病人出院申请（未治愈经协商也可同意）
 * - 住院管理人员：核对 住院费已交 + 主治医生同意 → 通过
 */
const isDoctor = computed(() => auth.user?.role === 'doctor')
const isAdmin = computed(() => auth.user?.role === 'admin')

const tab = ref('todo') // todo: 与我相关待处理 | all: 全部
const list = ref([])
const loading = ref(false)

const statusTag = {
  '待主治医生审核': { text: '待主治医生审核', type: 'warning' },
  '待管理员审核': { text: '待管理员审核', type: 'info' },
  '已通过': { text: '已通过', type: 'success' },
  '已驳回': { text: '已驳回', type: 'danger' },
}

const fetchList = async () => {
  loading.value = true
  try {
    const all = await getDischarges()
    list.value = tab.value === 'todo'
      ? all.filter((d) =>
          isDoctor.value ? d.status === '待主治医生审核'
          : isAdmin.value ? d.status === '待管理员审核'
          : false)
      : all
  } catch (e) {
    toast(e.message || '获取出院申请失败', 'error')
  } finally {
    loading.value = false
  }
}
onMounted(fetchList)
const switchTab = (t) => { tab.value = t; fetchList() }

const feeTotal = (d) => Object.values(d.fees).reduce((s, f) => s + f.amount, 0)
const allPaid = (d) => Object.values(d.fees).every((f) => f.paid)
const canAdminPass = (d) => allPaid(d) && d.doctorApproved

/* ===== 医生审核 ===== */
const doctorModal = ref(false)
const current = ref(null)
const doctorForm = ref({ curedAgreed: false, note: '' })
const doctorSubmitting = ref(false)

const openDoctorModal = (d) => {
  current.value = d
  doctorForm.value = { curedAgreed: false, note: d.cured ? '' : '病情尚未完全治愈，经与病人协商，同意出院' }
  doctorModal.value = true
}

const doctorApprove = async () => {
  doctorSubmitting.value = true
  try {
    await doctorReview(current.value.id, {
      approve: true,
      curedAgreed: doctorForm.value.curedAgreed,
      note: doctorForm.value.note.trim() || undefined,
    })
    toast(`已同意 ${current.value.patient?.name} 的出院申请，等待管理员审核`)
    doctorModal.value = false
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    doctorSubmitting.value = false
  }
}

const doctorReject = async () => {
  if (!doctorForm.value.note.trim()) {
    toast('请填写不同意出院的原因', 'error')
    return
  }
  doctorSubmitting.value = true
  try {
    await doctorReview(current.value.id, { approve: false, note: doctorForm.value.note.trim() })
    toast(`已驳回 ${current.value.patient?.name} 的出院申请`)
    doctorModal.value = false
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    doctorSubmitting.value = false
  }
}

/* ===== 管理员：模拟缴费 ===== */
const paying = ref(false)
const onPay = async (d, feeKey) => {
  paying.value = true
  try {
    await payFee(d.id, feeKey)
    toast(`${d.patient?.name} 的${d.fees[feeKey].label}已缴纳`)
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    paying.value = false
  }
}

/* ===== 管理员终审 ===== */
const adminModal = ref(false)
const adminSubmitting = ref(false)
const openAdminModal = (d) => { current.value = d; adminModal.value = true }

const adminPass = async () => {
  adminSubmitting.value = true
  try {
    await adminReview(current.value.id, { approve: true })
    toast(`已通过 ${current.value.patient?.name} 的出院申请，准予出院`)
    adminModal.value = false
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    adminSubmitting.value = false
  }
}

const adminReject = async () => {
  adminSubmitting.value = true
  try {
    await adminReview(current.value.id, { approve: false, note: '费用或医生意见不齐，暂缓出院' })
    toast(`已驳回 ${current.value.patient?.name} 的出院申请`)
    adminModal.value = false
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    adminSubmitting.value = false
  }
}
</script>

<template>
  <div class="page">
    <h2 class="page-title">出院管理</h2>
    <p class="page-desc">
      出院条件：① 住院费已缴清（药物 / 耗材 / 检查）② 主治医生同意 ③ 住院管理人员终审通过
    </p>

    <div class="tabs card mb-16">
      <button class="tabs__item" :class="{ active: tab === 'todo' }" @click="switchTab('todo')">待我处理</button>
      <button class="tabs__item" :class="{ active: tab === 'all' }" @click="switchTab('all')">全部申请</button>
    </div>

    <div class="card">
      <div v-if="loading"><AppSpinner block text="正在加载出院申请…" /></div>
      <AppEmpty v-else-if="list.length === 0" text="暂无相关出院申请" hint="病人提交出院申请后将显示在这里" />

      <div v-else class="discharge-list">
        <div v-for="d in list" :key="d.id" class="discharge-item">
          <div class="discharge-item__head">
            <div>
              <strong class="discharge-item__name">{{ d.patient?.name }}</strong>
              <span class="text-muted">{{ d.patient?.age }}岁 · {{ d.patient?.disease }} · {{ d.patient?.wardName }}病房 {{ d.patient?.bed }}床</span>
            </div>
            <div class="flex gap-8">
              <AppTag :type="statusTag[d.status].type" :text="statusTag[d.status].text" />
              <span class="text-weak">{{ d.applyTime }}</span>
            </div>
          </div>

          <!-- 费用明细 -->
          <div class="fee-row">
            <div v-for="(f, key) in d.fees" :key="key" class="fee-item">
              <span class="fee-item__label">{{ f.label }}</span>
              <span class="fee-item__amount">¥{{ f.amount }}</span>
              <AppTag :type="f.paid ? 'success' : 'danger'" :text="f.paid ? '已缴' : '未缴'" />
              <AppButton v-if="!f.paid && isAdmin && d.status === '待管理员审核'" size="sm" variant="secondary"
                :loading="paying" @click="onPay(d, key)">缴费</AppButton>
            </div>
            <div class="fee-item fee-item--total">
              <span class="fee-item__label">合计</span>
              <span class="fee-item__amount">¥{{ feeTotal(d) }}</span>
            </div>
          </div>

          <!-- 医生意见 -->
          <p class="discharge-item__doctor">
            主治医生意见：
            <template v-if="d.doctorApproved === true"><AppTag type="success" :text="`同意 · ${d.doctorNote}`" /></template>
            <template v-else-if="d.doctorApproved === false"><AppTag type="danger" :text="`不同意 · ${d.doctorNote}`" /></template>
            <template v-else><span class="text-weak">未审核</span></template>
          </p>

          <!-- 操作 -->
          <div class="discharge-item__actions">
            <template v-if="isDoctor && d.status === '待主治医生审核'">
              <AppButton size="sm" @click="openDoctorModal(d)">审核出院申请</AppButton>
            </template>
            <template v-else-if="isAdmin && d.status === '待管理员审核'">
              <AppButton size="sm" :disabled="!canAdminPass(d)" @click="openAdminModal(d)">
                {{ canAdminPass(d) ? '终审通过' : '条件未满足，不可通过' }}
              </AppButton>
            </template>
            <span v-else class="text-weak">无待办操作</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 医生审核弹窗 -->
    <AppModal v-model="doctorModal" :title="`主治医生审核 · ${current?.patient?.name || ''}`" width="480px">
      <div v-if="current" class="doc-modal">
        <p class="text-muted" style="margin-bottom: 12px">
          病人：{{ current.patient?.name }}（{{ current.patient?.age }}岁 / {{ current.patient?.disease }}）
        </p>
        <label class="doc-modal__check">
          <input v-model="doctorForm.curedAgreed" type="checkbox" />
          病人尚未治愈，经协商后同意出院
        </label>
        <FormField label="审核意见" required>
          <AppTextarea v-model="doctorForm.note" :rows="3"
            placeholder="同意出院请说明病情；不同意请说明原因（必填）" />
        </FormField>
      </div>
      <template #footer>
        <AppButton variant="ghost" @click="doctorModal = false">取消</AppButton>
        <AppButton variant="danger" :loading="doctorSubmitting" @click="doctorReject">不同意出院</AppButton>
        <AppButton :loading="doctorSubmitting" @click="doctorApprove">同意出院</AppButton>
      </template>
    </AppModal>

    <!-- 管理员终审弹窗 -->
    <AppModal v-model="adminModal" :title="`出院终审 · ${current?.patient?.name || ''}`" width="460px">
      <div v-if="current" class="admin-modal">
        <p>住院管理人员需核对以下三项，全部满足方可通过：</p>
        <ul class="admin-modal__checks">
          <li :class="{ ok: allPaid(current) }">{{ allPaid(current) ? '✅' : '❌' }} 住院费已缴清（药物/耗材/检查费用）</li>
          <li :class="{ ok: current.doctorApproved }">{{ current.doctorApproved ? '✅' : '❌' }} 主治医生同意出院</li>
        </ul>
      </div>
      <template #footer>
        <AppButton variant="ghost" @click="adminModal = false">取消</AppButton>
        <AppButton variant="danger" :loading="adminSubmitting" @click="adminReject">驳回</AppButton>
        <AppButton :loading="adminSubmitting" @click="adminPass">通过，准予出院</AppButton>
      </template>
    </AppModal>
  </div>
</template>

<style scoped>
/* tabs 样式使用全局组件类（base.css），此处仅保留本页特有样式 */
.discharge-list { display: flex; flex-direction: column; gap: 12px; }
.discharge-item { border: 1px solid var(--border-light); border-radius: 10px; padding: 14px 16px; }
.discharge-item__head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; }
.discharge-item__name { font-size: 15px; margin-right: 10px; }

.fee-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; }
.fee-item {
  display: flex; align-items: center; gap: 8px;
  background: var(--bg-page);
  border-radius: 8px;
  padding: 6px 12px;
  font-size: 13px;
}
.fee-item--total { background: var(--primary-light); font-weight: 600; }
.fee-item__label { color: var(--text-2); }
.fee-item__amount { color: var(--danger); font-weight: 600; }
.fee-item--total .fee-item__amount { color: var(--primary); }

.discharge-item__doctor { font-size: 13px; color: var(--text-2); margin-bottom: 10px; }
.discharge-item__actions { display: flex; gap: 8px; align-items: center; }

.doc-modal__check {
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; color: var(--text-2);
  margin-bottom: 14px;
  cursor: pointer;
}
.admin-modal p { font-size: 13px; color: var(--text-2); margin-bottom: 8px; }
.admin-modal__checks { list-style: none; display: flex; flex-direction: column; gap: 6px; font-size: 13px; }
.admin-modal__checks li { padding: 8px 12px; background: var(--bg-page); border-radius: 6px; }
.admin-modal__checks li.ok { color: var(--text-1); }
</style>
