<script setup>
/**
 * 表单字段：统一 label + 控件插槽 + 错误文案
 */
defineProps({
  label: { type: String, default: '' },
  error: { type: String, default: '' },
  required: { type: Boolean, default: false },
})
</script>

<template>
  <div class="field" :class="{ 'has-error': error }">
    <label v-if="label" class="field__label">
      <span v-if="required" class="field__req">*</span>{{ label }}
    </label>
    <div class="field__control"><slot /></div>
    <p v-if="error" class="field__error">{{ error }}</p>
  </div>
</template>

<style scoped>
.field { margin-bottom: 16px; }
.field__label {
  display: block;
  font-size: 13px;
  color: var(--text-2);
  margin-bottom: 6px;
}
.field__req { color: var(--danger); margin-right: 2px; }
.field__error {
  margin-top: 4px;
  font-size: 12px;
  color: var(--danger);
}
</style>
