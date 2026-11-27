<script setup>
import { onMounted, onBeforeUnmount, computed } from 'vue'

/**
 * 右键快捷菜单
 * - 用法：<ContextMenu :visible="v" :x="x" :y="y" :items="[{key,label,disabled}]" @select="..." @close="..." />
 * - 自动按视口边界调整位置；点击外部 / 滚动 / ESC 关闭
 */
const props = defineProps({
  visible: { type: Boolean, default: false },
  x: { type: Number, default: 0 },
  y: { type: Number, default: 0 },
  items: { type: Array, default: () => [] }, // { key, label, disabled }
})

const emit = defineEmits(['select', 'close'])

function onDocClick(e) {
  // 打开菜单的床位点击也会冒泡到 document，不能把它当作外部点击。
  if (e.target.closest?.('.ctx-menu, .bed')) return
  emit('close')
}
function onKey(e) {
  if (e.key === 'Escape') emit('close')
}

onMounted(() => {
  document.addEventListener('click', onDocClick)
  document.addEventListener('contextmenu', onDocClick)
  document.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', onDocClick)
  document.removeEventListener('contextmenu', onDocClick)
  document.removeEventListener('keydown', onKey)
})

/** 边界修正（按内容估算尺寸，避免超出视口） */
const estW = 164
const estH = () => props.items.length * 36 + 8
const style = computed(() => ({
  left: Math.min(Math.max(props.x, 8), window.innerWidth - estW - 8) + 'px',
  top: Math.min(Math.max(props.y, 8), window.innerHeight - estH() - 8) + 'px',
}))
</script>

<template>
  <Teleport to="body">
    <div
      v-if="visible"
      class="ctx-menu"
      :style="style"
      @contextmenu.prevent
    >
      <button
        v-for="item in items"
        :key="item.key"
        class="ctx-menu__item"
        :class="{ 'is-disabled': item.disabled }"
        @click="!item.disabled && emit('select', item)"
      >
        <span class="ctx-menu__label">{{ item.label }}</span>
        <span v-if="item.disabled" class="ctx-menu__hint">无病人</span>
      </button>
    </div>
  </Teleport>
</template>

<style scoped>
.ctx-menu {
  position: fixed; z-index: 1500;
  min-width: 148px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 8px;
  box-shadow: var(--shadow-lg);
  padding: 4px;
  animation: pop 0.12s ease-out;
}
@keyframes pop { from { opacity: 0; transform: scale(0.96); } }
.ctx-menu__item {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  width: 100%;
  padding: 8px 12px;
  border: none; background: none; border-radius: 6px;
  font-size: 13px; color: var(--text-1);
  cursor: pointer; text-align: left;
}
.ctx-menu__item:hover:not(.is-disabled) { background: var(--primary-light); color: var(--primary); }
.is-disabled { color: var(--text-3); cursor: not-allowed; }
.ctx-menu__hint { font-size: 11px; color: var(--text-3); }
</style>
