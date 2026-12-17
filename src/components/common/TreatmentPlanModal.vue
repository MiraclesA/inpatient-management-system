<!--
  ============================================================================
  文件：src/components/common/TreatmentPlanModal.vue
  说明：治疗疗程计划表弹窗（横向为住院第几天，纵向为治疗项目）
  ----------------------------------------------------------------------------
  Props：
    modelValue  是否显示弹窗（支持 v-model）
    patient     病人对象 { id, name, age, gender, wardName, bed, disease }
  Events：
    update:modelValue  关闭时通知父组件
  数据来源：GET /treatment/:patientId（api/modules/treatment.js）
  展示逻辑：
    - 打开且传入 patient.id 时拉取疗程计划；
    - 将每个项目按天排布的 schedule 预处理成定长数组 cells（缺失的天补 null），
      方便模板直接按天渲染，避免在模板中反复查找；
    - 项目旁若 timable=true，显示 TimerButton（如「排痰」可设定时器）；
    - 末行展示「是否可以申请出院」（dischargeReady）。
  编辑能力（医生 / 护士 / 住院管理人员）：
    - 新增 / 改名 / 删除治疗项目，并可勾选「可设置定时器」；
    - 勾选后项目旁出现「⏱ 定时」按钮，可用于「排痰」等护理项目；
    - 保存后重新拉取计划，改动由后端写入 state.json 持久化。
  ============================================================================
-->
<script setup>
import { ref, computed, watch, reactive } from 'vue'
import AppModal from '@/components/ui/AppModal.vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppTag from '@/components/ui/AppTag.vue'
import TimerButton from './TimerButton.vue'
import {
  getTreatmentPlan,
  addTreatmentItem,
  updateTreatmentItem,
  deleteTreatmentItem,
} from '@/api/modules/treatment'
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

// loading：疗程数据加载中；plan：处理后的疗程计划
const loading = ref(false)
const plan = ref(null)

// 每日状态 → 标签文案与颜色
const STATUS_MAP = {
  done: { text: '已完成', type: 'success' },
  doing: { text: '进行中', type: 'warning' },
  pending: { text: '未开始', type: 'neutral' },
}

/* ===== 治疗项目编辑 ===== */
// editor：null=未编辑 | 'new'=新增 | 其他=正在编辑的项目 id
const editor = ref(null)
const saving = ref(false)
const form = reactive({ name: '', timable: false, days: 5 })

/** 打开编辑表单；不传项目时表示新增 */
const openEditor = (item) => {
  editor.value = item ? item.id : 'new'
  form.name = item ? item.name : ''
  form.timable = item ? !!item.timable : false
  form.days = 5
}

/** 保存新增 / 修改，成功后重新拉取计划 */
const saveItem = async () => {
  const name = form.name.trim()
  if (!name) { toast('请填写治疗项目名称', 'error'); return }
  saving.value = true
  try {
    if (editor.value === 'new') {
      await addTreatmentItem(props.patient.id, {
        name,
        timable: !!form.timable,
        days: Number(form.days) || 5,
      })
    } else {
      await updateTreatmentItem(props.patient.id, editor.value, { name, timable: !!form.timable })
    }
    editor.value = null
    await fetchPlan()
    toast('治疗项目已保存')
  } catch (e) {
    toast(e.message || '保存失败', 'error')
  } finally {
    saving.value = false
  }
}

/** 删除项目（原生确认框，避免误删） */
const removeItem = async (item) => {
  if (!window.confirm(`确定删除治疗项目「${item.name}」吗？`)) return
  try {
    await deleteTreatmentItem(props.patient.id, item.id)
    await fetchPlan()
    toast('治疗项目已删除')
  } catch (e) {
    toast(e.message || '删除失败', 'error')
  }
}

/**
 * 拉取并预处理疗程计划：把稀疏的 schedule 补成定长 cells 数组。
 * 后端在没有计划时会返回示例计划；新增 / 删除后可能为空，这里统一兼容。
 */
const fetchPlan = async () => {
  loading.value = true
  try {
    const raw = await getTreatmentPlan(props.patient.id)
    const items = Array.isArray(raw.items) ? raw.items : []
    const dayCount = items.reduce(
      (max, it) => Math.max(max, ...(it.schedule || []).map((s) => s.day), 0),
      0,
    )
    items.forEach((it) => {
      it.cells = Array.from(
        { length: dayCount },
        (_, i) => (it.schedule || []).find((s) => s.day === i + 1) || null,
      )
    })
    plan.value = { ...raw, items }
  } catch (e) {
    toast(e.message || '获取治疗计划失败', 'error')
    plan.value = null
  } finally {
    loading.value = false
  }
}

// 监听弹窗打开：传入 patient.id 时加载其治疗疗程计划
watch(
  () => props.modelValue,
  (v) => {
    if (v && props.patient?.id) {
      editor.value = null
      fetchPlan()
    }
  },
)

/** 表头天数数组：列 = 所有项目中的最大天数（1..n） */
const days = computed(() => {
  if (!plan.value) return []
  const max = Math.max(0, ...plan.value.items.map((it) => it.cells.length))
  return Array.from({ length: max }, (_, i) => i + 1)
})

/** 取某个单元格的状态展示元数据（无单元格时视为未开始） */
const statusMeta = (cell) => STATUS_MAP[cell?.status] || STATUS_MAP.pending

/** 关闭弹窗 */
const onClose = () => emit('update:modelValue', false)
</script>

<template>
  <AppModal :model-value="modelValue" title="治疗情况 · 治疗疗程计划" width="860px" @update:model-value="onClose">
    <!-- 病人概况栏 -->
    <div v-if="patient" class="plan-head">
      <span class="plan-head__name">{{ patient.name }}</span>
      <span class="text-muted">{{ patient.age }}岁 · {{ patient.gender }}</span>
      <span class="text-muted">{{ patient.wardName }}病房 {{ patient.bed }}床</span>
      <span class="text-muted">病名：{{ patient.disease }}</span>
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="plan-loading"><AppSpinner block text="正在加载治疗疗程…" /></div>

    <!-- 疗程表格 + 编辑区 -->
    <template v-else-if="plan">
      <div class="plan-toolbar">
        <span class="plan-toolbar__hint">可编辑治疗项目；勾选「可设置定时器」的项目旁会出现「⏱ 定时」按钮</span>
        <AppButton size="sm" variant="secondary" @click="openEditor()">+ 添加治疗项目</AppButton>
      </div>

      <!-- 新增 / 编辑表单 -->
      <div v-if="editor" class="plan-editor">
        <div class="plan-editor__row">
          <span class="plan-editor__label">项目名称</span>
          <AppInput v-model="form.name" class="plan-editor__input" maxlength="40"
            placeholder="如：排痰 / 雾化吸入" />
          <label class="plan-editor__check">
            <input type="checkbox" v-model="form.timable" /> 可设置定时器
          </label>
          <template v-if="editor === 'new'">
            <span class="plan-editor__label">排期天数</span>
            <AppInput v-model="form.days" type="number" class="plan-editor__days" />
          </template>
          <AppButton size="sm" :loading="saving" @click="saveItem">保存</AppButton>
          <AppButton size="sm" variant="ghost" @click="editor = null">取消</AppButton>
        </div>
        <p class="plan-editor__tip">示例：名称填「排痰」并勾选「可设置定时器」，保存后即可设定护理定时器。</p>
      </div>

      <p v-if="!plan.items.length" class="plan-empty">暂无治疗项目，点「+ 添加治疗项目」新增。</p>

      <div v-else class="table-wrap plan-table-wrap">
        <table class="data-table plan-table">
          <thead>
            <tr>
              <th class="plan-table__item">项目</th>
              <!-- 表头：第 1 天 … 第 N 天 -->
              <th v-for="d in days" :key="d">第{{ d }}天</th>
            </tr>
          </thead>
          <tbody>
            <!-- 每个治疗项目一行 -->
            <tr v-for="item in plan.items" :key="item.id">
              <td class="plan-table__item">
                <div class="plan-item">
                  <span class="plan-item__name">{{ item.name }}</span>
                  <!-- 可定时的护理项目（如排痰）显示定时器按钮 -->
                  <TimerButton
                    v-if="item.timable"
                    :item-name="item.name"
                    :room="patient.wardName"
                    :bed="patient.bed"
                  />
                  <span class="plan-item__actions">
                    <button title="编辑项目" @click="openEditor(item)">✎</button>
                    <button title="删除项目" @click="removeItem(item)">✕</button>
                  </span>
                </div>
              </td>
              <!-- 每天的内容与状态；空白天显示占位符 -->
              <td v-for="(cell, i) in item.cells" :key="i">
                <div v-if="cell" class="plan-cell">
                  <span v-if="cell.content">{{ cell.content }}</span>
                  <AppTag :text="statusMeta(cell).text" :type="statusMeta(cell).type" />
                </div>
                <span v-else class="text-weak">—</span>
              </td>
            </tr>
            <!-- 末行：是否可以申请出院 -->
            <tr class="plan-table__discharge">
              <td class="plan-table__item"><strong>是否可以申请出院</strong></td>
              <td :colspan="Math.max(days.length, 1)">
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
/* 病人概况栏 */
.plan-head {
  display: flex; flex-wrap: wrap; align-items: center; gap: 10px;
  margin-bottom: 14px;
  font-size: 13px;
}
.plan-head__name { font-size: 15px; font-weight: 600; color: var(--primary); }
.plan-loading { min-height: 200px; }
/* 编辑工具条 */
.plan-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.plan-toolbar__hint { font-size: 12px; color: var(--text-3); }
/* 新增 / 编辑表单 */
.plan-editor { background: var(--bg-page); border-radius: 8px; padding: 12px; margin-bottom: 12px; }
.plan-editor__row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.plan-editor__label { font-size: 12px; color: var(--text-3); white-space: nowrap; }
.plan-editor__input { flex: 1; min-width: 150px; }
.plan-editor__days { width: 72px; }
.plan-editor__check { font-size: 12px; display: inline-flex; align-items: center; gap: 4px; white-space: nowrap; }
.plan-editor__tip { font-size: 12px; color: var(--text-3); margin-top: 8px; }
.plan-empty { font-size: 13px; color: var(--text-3); padding: 24px 0; text-align: center; }
/* 表格外层：限高并可滚动，天数列多时横向滚动 */
.plan-table-wrap { max-height: 52vh; overflow: auto; border: 1px solid var(--border-light); border-radius: 8px; }
.plan-table { min-width: 720px; }
/* 项目名称列：允许换行 */
.plan-table__item { min-width: 150px; white-space: normal; line-height: 1.5; }
.plan-item { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.plan-item__name { font-weight: 500; }
.plan-item__actions { display: inline-flex; gap: 2px; margin-left: auto; }
.plan-item__actions button {
  border: none; background: none; cursor: pointer; font-size: 12px;
  color: var(--text-3); padding: 2px 4px; border-radius: 4px;
}
.plan-item__actions button:hover { background: var(--primary-light); color: var(--primary); }
/* 单元格内纵向排列内容与状态标签 */
.plan-cell { display: flex; flex-direction: column; gap: 4px; align-items: flex-start; white-space: normal; }
.plan-table__discharge td { background: #f9fafb; }
.plan-table__note { font-size: 12px; color: var(--text-3); margin-left: 8px; }
.plan-tip { margin-top: 10px; font-size: 12px; color: var(--text-3); }
/* 移动端：适当缩小表格最小宽度，靠横向滚动查看 */
@media (max-width: 768px) {
  .plan-table { min-width: 640px; }
}
</style>
