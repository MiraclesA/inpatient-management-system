<script setup>
import ToastHost from '@/components/ui/ToastHost.vue'
</script>

<template>
  <router-view />
  <!-- 全局消息提示 -->
  <ToastHost />
</template>
