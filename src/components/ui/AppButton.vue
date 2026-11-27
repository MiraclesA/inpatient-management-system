<script setup>
/**
 * 通用按钮：variant 风格 / size 尺寸 / loading 加载态
 */
const props = defineProps({
  variant: { type: String, default: 'primary' }, // primary | secondary | danger | ghost
  size: { type: String, default: 'md' }, // sm | md
  loading: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
  block: { type: Boolean, default: false },
  type: { type: String, default: 'button' },
})

const emit = defineEmits(['click'])
const onClick = (e) => {
  if (props.loading || props.disabled) return
  emit('click', e)
}
</script>

<template>
  <button
    :type="type"
    class="btn"
    :class="[`btn--${variant}`, `btn--${size}`, { 'is-loading': loading, 'is-block': block }]"
    :disabled="disabled || loading"
    @click="onClick"
  >
    <span v-if="loading" class="btn__spin" />
    <slot />
  </button>
</template>

<style scoped>
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border: 1px solid transparent;
  border-radius: var(--radius);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.15s;
  white-space: nowrap;
  user-select: none;
}
.btn--md { padding: 8px 16px; }
.btn--sm { padding: 4px 10px; font-size: 12px; }
.btn--primary { background: var(--primary); color: #fff; }
.btn--primary:hover:not(:disabled) { background: var(--primary-hover); }
.btn--secondary { background: #fff; color: var(--primary); border-color: var(--primary); }
.btn--secondary:hover:not(:disabled) { background: var(--primary-light); }
.btn--danger { background: var(--danger); color: #fff; }
.btn--danger:hover:not(:disabled) { background: #b91c1c; }
.btn--ghost { background: transparent; color: var(--text-2); }
.btn--ghost:hover:not(:disabled) { background: var(--border-light); color: var(--text-1); }
.btn:disabled { opacity: 0.55; cursor: not-allowed; }
.is-block { width: 100%; }
.btn__spin {
  width: 12px; height: 12px;
  border: 2px solid rgba(255,255,255,0.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}
.btn--secondary .btn__spin, .btn--ghost .btn__spin { border-color: rgba(37,99,235,0.25); border-top-color: var(--primary); }
@keyframes spin { to { transform: rotate(360deg); } }
</style>
