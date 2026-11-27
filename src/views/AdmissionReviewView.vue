<script setup>
import { ref, onMounted } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import AppTag from '@/components/ui/AppTag.vue'
import AppModal from '@/components/ui/AppModal.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppTextarea from '@/components/ui/AppTextarea.vue'
import FormField from '@/components/ui/FormField.vue'
import { getAdmissions, reviewAdmission } from '@/api/modules/admission'
import { getAvailableBeds } from '@/api/modules/ward'
import { toast } from '@/stores/toast'

/**
 * 住院申请审核（住院管理人员）
 * 病床足够 → 通过并指定病床；否则驳回
 */
const tab = ref('pending') // pending | approved | rejected
const list = ref([])
const loading = ref(false)

const statusTag = {
  pending: { text: '待审核', type: 'warning' },
  approved: { text: '已通过', type: 'success' },
  rejected: { text: '已驳回', type: 'danger' },
}

const fetchList = async () => {
  loading.value = true
  try {
    list.value = await getAdmissions(tab.value)
  } catch (e) {
    toast(e.message || '获取申请列表失败', 'error')
  } finally {
    loading.value = false
  }
}

onMounted(fetchList)
const switchTab = (t) => { tab.value = t; fetchList() }

/* ===== 通过并分配病床 ===== */
const assignModal = ref(false)
const current = ref(null)
const bedOptions = ref([])
const bedsLoading = ref(false)
// 选中病床的复合自然键："wardId:bed"（可用床位无独立 id，由病房+床号唯一定位）
const assignForm = ref({ wardBed: '' })
const submitting = ref(false)

const openAssign = async (record) => {
  current.value = record
  assignForm.value = { wardBed: '' }
  assignModal.value = true
  bedsLoading.value = true
  try {
    const beds = await getAvailableBeds(record.department)
    bedOptions.value = beds.map((b) => ({
      label: `${b.building} ${b.name}病房 ${b.bed}床（${b.department}）`,
      value: `${b.wardId}:${b.bed}`,
    }))
    if (!bedOptions.value.length) toast('该科室暂无空余病床，可直接驳回申请', 'info')
  } finally {
    bedsLoading.value = false
  }
}

const confirmAssign = async () => {
  if (!assignForm.value.wardBed) {
    toast('请先为病人指定病床', 'error')
    return
  }
  const [wardId, bed] = assignForm.value.wardBed.split(':').map(Number)
  submitting.value = true
  try {
    await reviewAdmission(current.value.id, {
      approve: true,
      assigned: { wardId, bed },
      note: '',
    })
    toast(`已通过 ${current.value.name} 的住院申请并分配病床`)
    assignModal.value = false
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    submitting.value = false
  }
}

/* ===== 驳回 ===== */
const rejectModal = ref(false)
const rejectNote = ref('')
const rejectSubmitting = ref(false)

const openReject = (record) => {
  current.value = record
  rejectNote.value = ''
  rejectModal.value = true
}

const confirmReject = async () => {
  if (!rejectNote.value.trim()) {
    toast('请填写驳回原因', 'error')
    return
  }
  rejectSubmitting.value = true
  try {
    await reviewAdmission(current.value.id, { approve: false, note: rejectNote.value.trim() })
    toast(`已驳回 ${current.value.name} 的住院申请`)
    rejectModal.value = false
    fetchList()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    rejectSubmitting.value = false
  }
}
</script>

<template>
  <div class="page">
    <h2 class="page-title">住院申请审核</h2>
    <p class="page-desc">审核病人提交的住院申请；病床足够则通过并指定病床，通过后病房平面图将显示病人姓名</p>

    <!-- 状态页签 -->
    <div class="tabs card mb-16">
      <button v-for="t in ['pending','approved','rejected']" :key="t" class="tabs__item"
        :class="{ active: tab === t }" @click="switchTab(t)">
        {{ { pending: '待审核', approved: '已通过', rejected: '已驳回' }[t] }}
      </button>
    </div>

    <div class="card">
      <div v-if="loading"><AppSpinner block text="正在加载申请列表…" /></div>
      <AppEmpty v-else-if="list.length === 0"
        :text="tab === 'pending' ? '暂无待审核的住院申请' : '暂无相关记录'" />

      <div v-else class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>申请人</th><th>年龄/性别</th><th class="hide-mobile">联系方式</th>
              <th class="hide-mobile">家庭住址</th><th>申请说明</th>
              <th>申请时间</th><th>状态</th><th>审核意见</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in list" :key="r.id">
              <td><strong>{{ r.name }}</strong></td>
              <td>{{ r.age }} / {{ r.gender }}</td>
              <td class="hide-mobile">{{ r.phone }}</td>
              <td class="hide-mobile">{{ r.address }}</td>
              <td class="apply-note">{{ r.symptom }}</td>
              <td>{{ r.applyTime }}</td>
              <td><AppTag :type="statusTag[r.status].type" :text="statusTag[r.status].text" /></td>
              <td class="apply-note">
                <template v-if="r.status === 'approved'">{{ r.reviewNote }}</template>
                <template v-else-if="r.status === 'rejected'">{{ r.reviewNote }}</template>
                <span v-else class="text-weak">—</span>
              </td>
              <td>
                <template v-if="r.status === 'pending'">
                  <AppButton size="sm" @click="openAssign(r)">通过并分配病床</AppButton>
                  <AppButton size="sm" variant="danger" style="margin-left:6px" @click="openReject(r)">驳回</AppButton>
                </template>
                <span v-else class="text-weak">已处理</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 分配病床弹窗 -->
    <AppModal v-model="assignModal" :title="`通过申请 · ${current?.name || ''}`" width="460px">
      <div v-if="current" class="assign-info">
        <p><span>申请人：</span>{{ current.name }}（{{ current.age }}岁 / {{ current.gender }}）</p>
        <p><span>申请科室：</span>{{ current.department }}</p>
      </div>
      <FormField label="指定病床" required>
        <div v-if="bedsLoading"><AppSpinner text="正在查询空余病床…" /></div>
        <AppSelect v-else v-model="assignForm.wardBed" :options="bedOptions" placeholder="请选择空余病床" />
      </FormField>
      <p class="assign-tip">💡 通过后，该病人的姓名将显示在对应病房平面图的病床方框上。</p>
      <template #footer>
        <AppButton variant="ghost" @click="assignModal = false">取消</AppButton>
        <AppButton :loading="submitting" @click="confirmAssign">确认通过</AppButton>
      </template>
    </AppModal>

    <!-- 驳回弹窗 -->
    <AppModal v-model="rejectModal" :title="`驳回申请 · ${current?.name || ''}`" width="420px">
      <FormField label="驳回原因" required>
        <AppTextarea v-model="rejectNote" placeholder="如：病床已满 / 病情不符合住院条件" :rows="3" />
      </FormField>
      <template #footer>
        <AppButton variant="ghost" @click="rejectModal = false">取消</AppButton>
        <AppButton variant="danger" :loading="rejectSubmitting" @click="confirmReject">确认驳回</AppButton>
      </template>
    </AppModal>
  </div>
</template>

<style scoped>
/* tabs 样式使用全局组件类（base.css），此处仅保留本页特有样式 */
.apply-note { white-space: normal; min-width: 140px; max-width: 240px; }
.assign-info { margin-bottom: 14px; font-size: 13px; }
.assign-info p { margin-bottom: 6px; }
.assign-info span { color: var(--text-3); margin-right: 4px; }
.assign-tip { font-size: 12px; color: var(--text-3); margin-top: 4px; }
</style>
