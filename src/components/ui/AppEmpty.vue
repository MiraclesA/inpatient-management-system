<script setup>
/**
 * 空状态占位
 */
defineProps({
  text: { type: String, default: '暂无数据' },
  hint: { type: String, default: '' },
})
</script>

<template>
  <div class="empty">
    <svg class="empty__icon" viewBox="0 0 96 72" fill="none">
      <rect x="14" y="18" width="68" height="40" rx="4" fill="#eef2f7" />
      <path d="M14 30h68" stroke="#dde3ec" stroke-width="2" />
      <circle cx="26" cy="24" r="2.4" fill="#c6cfdb" />
      <circle cx="34" cy="24" r="2.4" fill="#c6cfdb" />
      <rect x="26" y="38" width="44" height="4" rx="2" fill="#dbe2ec" />
      <rect x="26" y="48" width="30" height="4" rx="2" fill="#e6ebf2" />
    </svg>
    <p class="empty__text">{{ text }}</p>
    <p v-if="hint" class="empty__hint">{{ hint }}</p>
    <div v-if="$slots.default" class="empty__action"><slot /></div>
  </div>
</template>

<style scoped>
.empty {
  padding: 40px 16px;
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  text-align: center;
}
.empty__icon { width: 120px; margin-bottom: 8px; }
.empty__text { color: var(--text-2); font-size: 14px; }
.empty__hint { color: var(--text-3); font-size: 12px; }
.empty__action { margin-top: 10px; }
</style>
