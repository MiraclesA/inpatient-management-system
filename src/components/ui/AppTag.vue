<script setup>
import { computed } from 'vue'

/**
 * 状态标签：type 对应不同语义色
 */
const props = defineProps({
  type: { type: String, default: 'info' }, // success | warning | danger | info | neutral
  text: { type: String, default: '' },
})

const PALETTE = {
  success: { bg: 'var(--success-light)', c: 'var(--success)' },
  warning: { bg: 'var(--warning-light)', c: 'var(--warning)' },
  danger: { bg: 'var(--danger-light)', c: 'var(--danger)' },
  info: { bg: 'var(--info-light)', c: 'var(--info)' },
  neutral: { bg: '#f3f4f6', c: 'var(--text-2)' },
}

const style = computed(() => PALETTE[props.type] || PALETTE.info)
</script>

<template>
  <span class="tag" :style="style">{{ text || $slots.default?.() }}</span>
</template>

<style scoped>
.tag {
  display: inline-flex; align-items: center;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  line-height: 18px;
  white-space: nowrap;
}
</style>
