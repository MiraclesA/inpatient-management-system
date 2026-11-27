<script setup>
import { ref, computed, watch } from 'vue'
import AppModal from '@/components/ui/AppModal.vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppTag from '@/components/ui/AppTag.vue'
import TimerButton from './TimerButton.vue'
import { getTreatmentPlan } from '@/api/modules/treatment'
import { toast } from '@/stores/toast'

/**
 * 治疗疗程计划表弹窗
 * 横向：时间（天）；纵向：治疗项目；末行：是否可以申请出院
 */
const props = defineProps({
  modelValue: { type: Boolean, default: false },
  patient: { type: Object, default: null }, // { id, name, age, gender, wardName, bed, disease }
})

const emit = defineEmits(['update:modelValue'])

const loading = ref(false)
const plan = ref(null)

const STATUS_MAP = {
  done: { text: '已完成', type: 'success' },
  doing: { text: '进行中', type: 'warning' },
  pending: { text: '未开始', type: 'neutral' },
}

watch(
  () => props.modelValue,
  async (v) => {
    if (v && props.patient?.id) {
      loading.value = true
      plan.value = null
      try {
        const raw = await getTreatmentPlan(props.patient.id)
        // 预构建按天索引的单元格数组（稀疏天补 null），避免模板内重复 find
        const dayCount = Math.max(
          ...raw.items.map((it) => Math.max(...it.schedule.map((s) => s.day))),
        )
        raw.items.forEach((it) => {
          it.cells = Array.from(
            { length: dayCount },
            (_, i) => it.schedule.find((s) => s.day === i + 1) || null,
          )
        })
        plan.value = raw
      } catch (e) {
        toast(e.message || '获取治疗计划失败', 'error')
      } finally {
        loading.value = false
      }
    }
  },
)

/** 列 = 最大天数 */
const days = computed(() => {
  if (!plan.value) return []
  const max = Math.max(...plan.value.items.map((it) => it.cells.length))
  return Array.from({ length: max }, (_, i) => i + 1)
})

const statusMeta = (cell) => STATUS_MAP[cell?.status] || STATUS_MAP.pending

const onClose = () => emit('update:modelValue', false)
</script>

<template>
  <AppModal :model-value="modelValue" title="治疗情况 · 治疗疗程计划" width="860px" @update:model-value="onClose">
    <div v-if="patient" class="plan-head">
      <span class="plan-head__name">{{ patient.name }}</span>
      <span class="text-muted">{{ patient.age }}岁 · {{ patient.gender }}</span>
      <span class="text-muted">{{ patient.wardName }}病房 {{ patient.bed }}床</span>
      <span class="text-muted">病名：{{ patient.disease }}</span>
    </div>

    <div v-if="loading" class="plan-loading"><AppSpinner block text="正在加载治疗疗程…" /></div>

    <template v-else-if="plan">
      <div class="table-wrap plan-table-wrap">
        <table class="data-table plan-table">
          <thead>
            <tr>
              <th class="plan-table__item">项目</th>
              <th v-for="d in days" :key="d">第{{ d }}天</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in plan.items" :key="item.id">
              <td class="plan-table__item">
                {{ item.name }}
                <TimerButton
                  v-if="item.timable"
                  :item-name="item.name"
                  :room="patient.wardName"
                  :bed="patient.bed"
                />
              </td>
              <td v-for="(cell, i) in item.cells" :key="i">
                <div v-if="cell" class="plan-cell">
                  <span v-if="cell.content">{{ cell.content }}</span>
                  <AppTag :text="statusMeta(cell).text" :type="statusMeta(cell).type" />
                </div>
                <span v-else class="text-weak">—</span>
              </td>
            </tr>
            <tr class="plan-table__discharge">
              <td class="plan-table__item"><strong>是否可以申请出院</strong></td>
              <td :colspan="days.length">
                <AppTag :text="plan.dischargeReady ? '是' : '否'" :type="plan.dischargeReady ? 'success' : 'danger'" />
                <span v-if="!plan.dischargeReady" class="plan-table__note">（尚未治愈，须先经主治医生评估）</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="plan-tip">💡 "排痰"等护理项目旁可设置定时器，到时自动通知护士；仅示意，实际以医嘱为准。</p>
    </template>

    <template #footer>
      <AppButton variant="ghost" @click="onClose">关闭</AppButton>
    </template>
  </AppModal>
</template>

<style scoped>
.plan-head {
  display: flex; flex-wrap: wrap; align-items: center; gap: 10px;
  margin-bottom: 14px;
  font-size: 13px;
}
.plan-head__name { font-size: 15px; font-weight: 600; color: var(--primary); }
.plan-loading { min-height: 200px; }
.plan-table-wrap { max-height: 52vh; overflow: auto; border: 1px solid var(--border-light); border-radius: 8px; }
.plan-table { min-width: 720px; }
.plan-table__item { min-width: 150px; white-space: normal; line-height: 1.5; }
.plan-cell { display: flex; flex-direction: column; gap: 4px; align-items: flex-start; white-space: normal; }
.plan-table__discharge td { background: #f9fafb; }
.plan-table__note { font-size: 12px; color: var(--text-3); margin-left: 8px; }
.plan-tip { margin-top: 10px; font-size: 12px; color: var(--text-3); }
@media (max-width: 768px) {
  .plan-table { min-width: 640px; }
}
</style>
