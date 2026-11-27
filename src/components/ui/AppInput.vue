<script setup>
import { computed } from 'vue'

/**
 * 通用输入框：v-model / placeholder / 错误提示
 */
const props = defineProps({
  modelValue: { type: [String, Number], default: '' },
  placeholder: { type: String, default: '' },
  error: { type: String, default: '' },
  type: { type: String, default: 'text' },
  disabled: { type: Boolean, default: false },
  maxlength: { type: [String, Number], default: undefined },
})

const emit = defineEmits(['update:modelValue'])
const onInput = (e) => emit('update:modelValue', e.target.value)
const hasValue = computed(() => String(props.modelValue ?? '') !== '')
</script>

<template>
  <div class="input" :class="{ 'is-error': error }">
    <input
      :type="type"
      :value="modelValue"
      :placeholder="placeholder"
      :disabled="disabled"
      :maxlength="maxlength"
      class="input__el"
      @input="onInput"
      @blur="onInput"
    />
    <span v-if="hasValue && !disabled" class="input__clear" @click="emit('update:modelValue', '')">✕</span>
  </div>
</template>

<style scoped>
.input { position: relative; width: 100%; }
.input__el {
  width: 100%;
  padding: 8px 28px 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  font-size: 14px;
  outline: none;
  transition: border-color 0.15s, box-shadow 0.15s;
  background: #fff;
  color: var(--text-1);
}
.input__el::placeholder { color: var(--text-3); }
.input__el:focus { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(37,99,235,0.1); }
.input__el:disabled { background: var(--border-light); cursor: not-allowed; }
.is-error .input__el { border-color: var(--danger); }
.is-error .input__el:focus { box-shadow: 0 0 0 3px rgba(220,38,38,0.1); }
.input__clear {
  position: absolute; right: 8px; top: 50%;
  transform: translateY(-50%);
  color: var(--text-3); cursor: pointer; font-size: 12px;
  padding: 2px 4px;
}
.input__clear:hover { color: var(--text-2); }
</style>
