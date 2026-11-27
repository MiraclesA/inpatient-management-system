<script setup>
import AppTag from '@/components/ui/AppTag.vue'

/**
 * 病房平面图（病床方框可视化）
 * - 有病人入住：方框上显示病人姓名与病名
 * - 左键 / 右键点击方框 → 父组件弹出快捷菜单（移动端支持点按）
 */
defineProps({
  ward: { type: Object, required: true }, // { id, building, name, department, bedsCount, occupied, available }
  beds: { type: Array, required: true }, // [{ bed, patient: null | {...} }]
})

const emit = defineEmits(['bed-click'])

const onBedClick = (b, e) => emit('bed-click', b, e)
</script>

<template>
  <div class="ward-map">
    <header class="ward-map__header">
      <div class="ward-map__title">
        <strong>{{ ward.building }} · {{ ward.name }} 病房</strong>
        <span class="text-muted">{{ ward.department }}</span>
      </div>
      <div class="ward-map__meta">
        <AppTag type="info" :text="`床位 ${ward.occupied}/${ward.bedsCount}`" />
        <AppTag v-if="ward.available > 0" type="success" :text="`空余 ${ward.available}`" />
        <AppTag v-else type="danger" text="满员" />
      </div>
    </header>

    <div class="ward-map__plan">
      <!-- 走廊示意 -->
      <div class="ward-map__corridor">
        <span>走廊 · 护士站 →</span>
      </div>

      <div class="ward-map__grid">
        <button
          v-for="b in beds"
          :key="b.bed"
          class="bed"
          :class="b.patient ? 'bed--occupied' : 'bed--empty'"
          @click="onBedClick(b, $event)"
          @contextmenu.prevent="onBedClick(b, $event)"
        >
          <span class="bed__no">{{ b.bed }}床</span>
          <template v-if="b.patient">
            <span class="bed__name">{{ b.patient.name }}</span>
            <span class="bed__disease">{{ b.patient.disease }}</span>
          </template>
          <span v-else class="bed__empty-text">空床</span>
        </button>
      </div>

      <!-- 门窗示意 -->
      <div class="ward-map__door">🚪 房门</div>
      <div class="ward-map__window">🪟 阳台窗</div>
    </div>

    <p class="ward-map__tip">左键 / 右键点击病床方框，可查看病人快捷菜单（移动端支持点按）</p>
  </div>
</template>

<style scoped>
.ward-map {
  border: 1px solid var(--border-light);
  border-radius: 12px;
  background: #fff;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}
.ward-map__header {
  display: flex; align-items: center; justify-content: space-between;
  flex-wrap: wrap; gap: 8px;
  padding: 14px 18px;
  background: linear-gradient(135deg, #eff6ff, #f0f9ff);
  border-bottom: 1px solid var(--border-light);
}
.ward-map__title { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.ward-map__title strong { font-size: 16px; }
.ward-map__meta { display: flex; gap: 6px; }
.ward-map__plan {
  position: relative;
  padding: 16px;
  background:
    repeating-linear-gradient(45deg, #fbfcfe 0 12px, #f6f8fc 12px 24px);
  border: 10px solid #e8edf5;
  border-radius: 6px;
  margin: 14px;
}
.ward-map__corridor {
  border: 2px dashed #c3cede;
  border-radius: 6px;
  color: var(--text-3);
  font-size: 12px;
  padding: 6px 10px;
  margin-bottom: 14px;
  background: #f9fbfe;
}
.ward-map__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 12px;
}
.bed {
  border: 2px solid var(--border);
  background: #fff;
  border-radius: 8px;
  padding: 10px 8px;
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  cursor: pointer;
  min-height: 92px;
  transition: all 0.15s;
  position: relative;
}
.bed--occupied {
  border-color: #93c5fd;
  background: linear-gradient(180deg, #eff6ff, #ffffff);
}
.bed--occupied:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); border-color: var(--primary); }
.bed--empty {
  border-style: dashed;
  color: var(--text-3);
  background: repeating-linear-gradient(-45deg, #fafbfc 0 10px, #f2f4f7 10px 20px);
}
.bed--empty:hover { border-color: var(--success); color: var(--success); }
.bed__no {
  position: absolute; top: 6px; left: 8px;
  font-size: 11px; color: var(--text-3);
}
.bed--occupied .bed__no { color: var(--primary); }
.bed__name { font-size: 15px; font-weight: 600; margin-top: 12px; }
.bed__disease { font-size: 11px; color: var(--text-2); background: #e0ecff; border-radius: 999px; padding: 1px 8px; }
.bed--empty .bed__empty-text { margin-top: auto; font-size: 12px; }
.ward-map__door, .ward-map__window {
  position: absolute; bottom: -10px;
  font-size: 11px; color: var(--text-3);
  background: #e8edf5;
  padding: 2px 10px;
  border-radius: 4px 4px 0 0;
}
.ward-map__door { right: 24px; }
.ward-map__window { left: 24px; bottom: -10px; }
.ward-map__tip {
  padding: 10px 18px 14px;
  font-size: 12px;
  color: var(--text-3);
}
@media (max-width: 768px) {
  .ward-map__grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
