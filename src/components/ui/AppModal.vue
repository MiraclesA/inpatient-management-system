<script setup>
import { watch } from 'vue'

/**
 * 通用弹窗：Teleport 到 body，支持标题/底部插槽，ESC 关闭
 */
const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '' },
  width: { type: String, default: '520px' },
  closeOnMask: { type: Boolean, default: true },
})

const emit = defineEmits(['update:modelValue'])
const close = () => { if (props.closeOnMask) emit('update:modelValue', false) }

watch(() => props.modelValue, (v) => {
  document.body.style.overflow = v ? 'hidden' : ''
})
</script>

<template>
  <Teleport to="body">
    <Transition name="modal">
      <div v-if="modelValue" class="modal-mask" @click.self="close">
        <div class="modal" :style="{ maxWidth: width, width: 'calc(100vw - 32px)' }" role="dialog">
          <header class="modal__header">
            <h3 class="modal__title">{{ title }}</h3>
            <button class="modal__close" aria-label="关闭" @click="emit('update:modelValue', false)">✕</button>
          </header>
          <div class="modal__body"><slot /></div>
          <footer v-if="$slots.footer" class="modal__footer"><slot name="footer" /></footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.modal-mask {
  position: fixed; inset: 0; z-index: 1000;
  background: rgba(17, 24, 39, 0.45);
  display: flex; align-items: flex-start; justify-content: center;
  padding: 6vh 16px 24px;
  overflow-y: auto;
}
.modal {
  background: #fff;
  border-radius: 12px;
  box-shadow: var(--shadow-lg);
  display: flex; flex-direction: column;
  max-height: 84vh;
}
.modal__header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 18px;
  border-bottom: 1px solid var(--border-light);
}
.modal__title { font-size: 16px; font-weight: 600; }
.modal__close {
  border: none; background: none; cursor: pointer;
  color: var(--text-3); font-size: 14px; padding: 4px 8px;
  border-radius: 4px;
}
.modal__close:hover { background: var(--border-light); color: var(--text-1); }
.modal__body { padding: 18px; overflow-y: auto; }
.modal__footer {
  display: flex; justify-content: flex-end; gap: 10px;
  padding: 12px 18px;
  border-top: 1px solid var(--border-light);
}
/* 过渡动画 */
.modal-enter-active, .modal-leave-active { transition: opacity 0.18s; }
.modal-enter-active .modal, .modal-leave-active .modal { transition: transform 0.18s; }
.modal-enter-from, .modal-leave-to { opacity: 0; }
.modal-enter-from .modal, .modal-leave-to .modal { transform: translateY(-12px); }
</style>
