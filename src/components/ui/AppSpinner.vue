<script setup>
/**
 * 加载指示器：spinner / 区块加载态
 */
defineProps({
  text: { type: String, default: '加载中…' },
  block: { type: Boolean, default: false },
})
</script>

<template>
  <div v-if="block" class="loading-block">
    <span class="spin" />
    <span>{{ text }}</span>
  </div>
  <span v-else class="spin" />
</template>

<style scoped>
.spin {
  display: inline-block;
  width: 16px; height: 16px;
  border: 2px solid rgba(37,99,235,0.2);
  border-top-color: var(--primary);
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
  flex-shrink: 0;
}
.loading-block {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 40px 0;
  color: var(--text-2);
  font-size: 13px;
}
@keyframes spin { to { transform: rotate(360deg); } }
</style>
