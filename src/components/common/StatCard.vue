<script setup>
/**
 * 统计卡片
 */
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], default: 0 },
  icon: { type: String, default: '📊' },
  tone: { type: String, default: 'primary' }, // primary | success | warning | info
})
</script>

<template>
  <div class="stat" :class="`stat--${tone}`">
    <div class="stat__icon">{{ icon }}</div>
    <div>
      <p class="stat__value">{{ value }}</p>
      <p class="stat__label">{{ label }}</p>
    </div>
  </div>
</template>

<style scoped>
.stat {
  display: flex; align-items: center; gap: 12px;
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: var(--radius);
  padding: 14px 16px;
  box-shadow: var(--shadow-sm);
}
.stat__icon {
  width: 40px; height: 40px;
  border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px;
}
.stat--primary .stat__icon { background: var(--primary-light); }
.stat--success .stat__icon { background: var(--success-light); }
.stat--warning .stat__icon { background: var(--warning-light); }
.stat--info .stat__icon { background: var(--info-light); }
.stat__value { font-size: 22px; font-weight: 700; line-height: 1.1; }
.stat__label { font-size: 12px; color: var(--text-2); margin-top: 2px; }
</style>
