<script setup>
import { toastState, dismiss } from '@/stores/toast'

/** 全局 Toast 挂载点（App.vue 引入一次即可） */
</script>

<template>
  <Teleport to="body">
    <div class="toast-host">
      <TransitionGroup name="toast">
        <div
          v-for="t in toastState.toasts"
          :key="t.id"
          class="toast"
          :class="`toast--${t.type}`"
          role="alert"
          @click="dismiss(t.id)"
        >
          <span class="toast__dot" />
          <span>{{ t.text }}</span>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.toast-host {
  position: fixed; top: 16px; left: 50%; transform: translateX(-50%);
  z-index: 2000;
  display: flex; flex-direction: column; align-items: center; gap: 8px;
  pointer-events: none;
  width: min(92vw, 480px);
}
.toast {
  pointer-events: auto;
  cursor: pointer;
  display: flex; align-items: center; gap: 8px;
  background: #fff;
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-md);
  border-radius: 8px;
  padding: 10px 16px;
  font-size: 13px;
  width: fit-content;
  max-width: 100%;
}
.toast__dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.toast--success .toast__dot { background: var(--success); }
.toast--error .toast__dot { background: var(--danger); }
.toast--info .toast__dot { background: var(--info); }
.toast--error { color: var(--danger); }
.toast-enter-active, .toast-leave-active { transition: all 0.25s; }
.toast-enter-from, .toast-leave-to { opacity: 0; transform: translateY(-10px); }
</style>
