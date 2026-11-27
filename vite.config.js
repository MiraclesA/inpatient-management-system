import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    host: true,
    // 对接 Spring Boot（默认 8080）：前端统一以 /api 前缀发起，代理转发到后端
    // 后端 context-path 若为 /api，则改为 target: 'http://localhost:8080' + rewrite 去掉 /api
    proxy: {
      '/api': {
        target: process.env.HOSPITAL_API_PROXY || 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
