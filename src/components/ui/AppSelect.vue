<script setup>
import { computed } from 'vue'

/**
 * 通用下拉选择：v-model / options: [{ label, value }] 或 ['a','b']
 */
const props = defineProps({
  modelValue: { type: [String, Number], default: '' },
  options: { type: Array, default: () => [] },
  placeholder: { type: String, default: '请选择' },
  error: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue'])

/** 字符串数组与对象数组统一为 { label, value } */
const normalized = computed(() =>
  props.options.map((o) => (typeof o === 'object' ? o : { label: String(o), value: o })),
)
</script>

<template>
  <select
    class="select"
    :class="{ 'is-error': error }"
    :value="modelValue"
    :disabled="disabled"
    @change="emit('update:modelValue', $event.target.value)"
  >
    <option value="" disabled>{{ placeholder }}</option>
    <option v-for="o in normalized" :key="o.value" :value="o.value">{{ o.label }}</option>
  </select>
</template>

<style scoped>
.select {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  font-size: 14px;
  outline: none;
  background: #fff;
  color: var(--text-1);
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.select:focus { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(37,99,235,0.1); }
.select:disabled { background: var(--border-light); cursor: not-allowed; }
.is-error { border-color: var(--danger) !important; }
</style>
