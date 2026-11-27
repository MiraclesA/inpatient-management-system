<script setup>
/**
 * 通用多行输入：v-model / placeholder / 错误提示
 */
const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '' },
  error: { type: String, default: '' },
  rows: { type: [String, Number], default: 3 },
  maxlength: { type: [String, Number], default: 500 },
})

const emit = defineEmits(['update:modelValue'])
</script>

<template>
  <textarea
    class="textarea"
    :class="{ 'is-error': error }"
    :value="modelValue"
    :placeholder="placeholder"
    :rows="rows"
    :maxlength="maxlength"
    @input="emit('update:modelValue', $event.target.value)"
  />
</template>

<style scoped>
.textarea {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  font-size: 14px;
  font-family: inherit;
  outline: none;
  resize: vertical;
  transition: border-color 0.15s, box-shadow 0.15s;
  box-sizing: border-box;
}
.textarea:focus { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(37,99,235,0.1); }
.is-error { border-color: var(--danger); }
</style>
