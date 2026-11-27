<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import AppTag from '@/components/ui/AppTag.vue'
import AppModal from '@/components/ui/AppModal.vue'
import BedGrid from '@/components/common/BedGrid.vue'
import ContextMenu from '@/components/common/ContextMenu.vue'
import TreatmentPlanModal from '@/components/common/TreatmentPlanModal.vue'
import { getWards, getWardBeds } from '@/api/modules/ward'
import { toast } from '@/stores/toast'

/**
 * 病房视图：选择病房 → 展示病房平面图（病床方框）
 * 点击/右键病床 → 快捷菜单（姓名 / 年龄 / 症状 / 病名 / 治疗情况）
 */
const wards = ref([])
const wardsLoading = ref(false)
const currentWardId = ref(null)
const ward = ref(null)
const beds = ref([])
const bedsLoading = ref(false)

const fetchWards = async () => {
  wardsLoading.value = true
  try {
    wards.value = await getWards()
    if (wards.value.length && currentWardId.value === null) {
      selectWard(wards.value[0].id)
    }
  } catch (e) {
    toast(e.message || '获取病房列表失败', 'error')
  } finally {
    wardsLoading.value = false
  }
}

const selectWard = async (id) => {
  currentWardId.value = id
  bedsLoading.value = true
  ward.value = null
  beds.value = []
  try {
    const res = await getWardBeds(id)
    beds.value = res.beds
    // 病床详情接口返回病房基本信息，统计数字以当前床位列表为准。
    const occupied = res.beds.filter((bed) => bed.patient).length
    ward.value = { ...res.ward, occupied, available: res.beds.length - occupied }
  } catch (e) {
    toast(e.message || '获取病床信息失败', 'error')
  } finally {
    bedsLoading.value = false
  }
}

onMounted(fetchWards)

/* ===== 快捷菜单 ===== */
const menu = reactive({ visible: false, x: 0, y: 0, bed: null })

const menuItems = computed(() => {
  if (!menu.bed) return []
  const disabled = !menu.bed.patient
  return [
    { key: 'name', label: '姓名', disabled },
    { key: 'age', label: '年龄', disabled },
    { key: 'symptom', label: '症状', disabled },
    { key: 'disease', label: '病名', disabled },
    { key: 'treatment', label: '治疗情况', disabled },
  ]
})

const onBedClick = (b, e) => {
  menu.bed = b
  menu.x = e.clientX
  menu.y = e.clientY
  menu.visible = true
}

const onMenuSelect = (item) => {
  menu.visible = false
  const p = menu.bed?.patient
  if (!p) return
  if (item.key === 'symptom') {
    symptomModal.value = true
  } else if (item.key === 'treatment') {
    planModal.value = true
  } else {
    // 姓名 / 年龄 / 病名：基础信息弹窗
    infoModal.value = item.key
  }
}

/* ===== 弹窗 ===== */
const infoModal = ref(false)     // 'name' | 'age' | 'disease'
const symptomModal = ref(false)  // 症状
const planModal = ref(false)     // 治疗情况

const infoTitle = { name: '病人姓名', age: '年龄', disease: '病名' }
const currentPatient = computed(() => menu.bed?.patient || null)
const currentWardName = computed(() => ward.value?.name || '')
</script>

<template>
  <div class="page">
    <h2 class="page-title">病房视图</h2>
    <p class="page-desc">选择病房查看平面图；点击病床方框弹出快捷菜单（姓名 / 年龄 / 症状 / 病名 / 治疗情况）</p>

    <div class="ward-layout">
      <!-- 病房选择 -->
      <aside class="ward-list card">
        <h3 class="ward-list__title">住院楼 / 病房</h3>
        <div v-if="wardsLoading"><AppSpinner block text="加载病房…" /></div>
        <AppEmpty v-else-if="wards.length === 0" text="暂无病房数据" />
        <template v-else>
          <button
            v-for="w in wards"
            :key="w.id"
            class="ward-list__item"
            :class="{ active: w.id === currentWardId }"
            @click="selectWard(w.id)"
          >
            <div class="ward-list__name">
              <strong>{{ w.building }} {{ w.name }}</strong>
              <span>{{ w.department }}</span>
            </div>
            <AppTag :type="w.available > 0 ? 'success' : 'danger'" :text="`${w.occupied}/${w.bedsCount}`" />
          </button>
        </template>
      </aside>

      <!-- 病房平面图 -->
      <section class="ward-main">
        <div v-if="bedsLoading" class="card"><AppSpinner block text="正在加载病房平面图…" /></div>
        <div v-else-if="!ward" class="card"><AppEmpty text="请选择左侧病房查看平面图" /></div>
        <BedGrid v-else :ward="ward" :beds="beds" @bed-click="onBedClick" />
      </section>
    </div>

    <!-- 右键快捷菜单 -->
    <ContextMenu
      :visible="menu.visible"
      :x="menu.x"
      :y="menu.y"
      :items="menuItems"
      @select="onMenuSelect"
      @close="menu.visible = false"
    />

    <!-- 姓名 / 年龄 / 病名 弹窗 -->
    <AppModal :model-value="infoModal !== false" :title="currentPatient ? `${infoTitle[infoModal]} · ${currentPatient.name}` : ''"
      width="360px" @update:model-value="infoModal = false">
      <div v-if="currentPatient" class="quick-info">
        <template v-if="infoModal === 'name'">
          <p class="quick-info__big">{{ currentPatient.name }}</p>
          <p class="text-muted">{{ currentWardName }}病房 {{ menu.bed.bed }}床</p>
        </template>
        <template v-else-if="infoModal === 'age'">
          <p class="quick-info__big">{{ currentPatient.age }} 岁</p>
          <p class="text-muted">{{ currentPatient.gender }} · {{ currentPatient.name }}</p>
        </template>
        <template v-else-if="infoModal === 'disease'">
          <p class="quick-info__big">{{ currentPatient.disease }}</p>
          <p class="text-muted">{{ currentPatient.name }} · {{ currentPatient.department }}</p>
        </template>
      </div>
      <template #footer>
        <AppButton variant="ghost" @click="infoModal = false">关闭</AppButton>
      </template>
    </AppModal>

    <!-- 症状弹窗：病名 + 症状 -->
    <AppModal :model-value="symptomModal" :title="currentPatient ? `症状 · ${currentPatient.name}` : '症状'"
      width="460px" @update:model-value="symptomModal = false">
      <div v-if="currentPatient" class="symptom">
        <div class="symptom__row">
          <span class="symptom__label">病名</span>
          <AppTag type="info" :text="currentPatient.disease" />
        </div>
        <div class="symptom__row symptom__block">
          <span class="symptom__label">症状</span>
          <p class="symptom__text">{{ currentPatient.symptoms }}</p>
        </div>
        <p class="text-weak">提示：详细治疗信息可在快捷菜单中点击"治疗情况"查看</p>
      </div>
      <template #footer>
        <AppButton variant="ghost" @click="symptomModal = false">关闭</AppButton>
        <AppButton @click="symptomModal = false; planModal = true">查看治疗情况</AppButton>
      </template>
    </AppModal>

    <!-- 治疗疗程 -->
    <TreatmentPlanModal
      :model-value="planModal"
      :patient="currentPatient ? { ...currentPatient, wardName: currentWardName, bed: menu.bed?.bed } : null"
      @update:model-value="planModal = false"
    />
  </div>
</template>

<style scoped>
.ward-layout { display: grid; grid-template-columns: 260px 1fr; gap: 16px; align-items: start; }
.ward-list__title { font-size: 14px; margin-bottom: 10px; color: var(--text-2); }
.ward-list__item {
  width: 100%;
  display: flex; align-items: center; justify-content: space-between;
  border: 1px solid var(--border-light);
  background: #fff;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.15s;
  text-align: left;
}
.ward-list__item:hover { border-color: var(--primary); }
.ward-list__item.active {
  border-color: var(--primary);
  background: var(--primary-light);
  box-shadow: 0 0 0 1px var(--primary);
}
.ward-list__name strong { display: block; font-size: 13px; }
.ward-list__name span { font-size: 11px; color: var(--text-3); }
.quick-info { text-align: center; padding: 8px 0; }
.quick-info__big { font-size: 22px; font-weight: 700; color: var(--primary); margin-bottom: 6px; }
.symptom__row { display: flex; gap: 12px; margin-bottom: 12px; font-size: 14px; }
.symptom__label { color: var(--text-3); flex-shrink: 0; }
.symptom__block { flex-direction: column; gap: 6px; }
.symptom__text { line-height: 1.7; color: var(--text-1); background: var(--bg-page); padding: 10px 12px; border-radius: 8px; }
@media (max-width: 768px) {
  .ward-layout { grid-template-columns: 1fr; }
  .ward-list { display: flex; gap: 8px; overflow-x: auto; }
  .ward-list__title { display: none; }
  .ward-list__item { min-width: 150px; margin-bottom: 0; }
}
</style>
