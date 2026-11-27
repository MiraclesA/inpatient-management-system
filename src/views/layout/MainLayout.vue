<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { auth, logout, ROLE_TEXT } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const mobileOpen = ref(false)

/** 侧边导航（依据路由 meta 生成，并按角色过滤） */
const navItems = computed(() => {
  const main = router.getRoutes()
    .filter((r) => r.meta?.title && r.meta?.icon && r.path !== '/')
    .filter((r) => !r.meta.roles || r.meta.roles.includes(auth.user?.role))
    .map((r) => ({ path: r.path, title: r.meta.title, icon: r.meta.icon }))
  return main
})

const go = (path) => {
  router.push(path)
  mobileOpen.value = false
}
const onLogout = () => {
  logout()
  router.push('/login')
}
</script>

<template>
  <div class="layout">
    <!-- ===== 移动端顶栏 ===== -->
    <header class="layout__mobilebar only-mobile">
      <button class="layout__burger" aria-label="菜单" @click="mobileOpen = true">☰</button>
      <span class="layout__mobile-title">住院病人管理系统</span>
      <span class="layout__mobile-user">{{ auth.user?.name }}</span>
    </header>

    <!-- ===== 侧边导航 ===== -->
    <aside class="layout__sidebar" :class="{ open: mobileOpen }">
      <div class="brand">
        <span class="brand__logo">🏥</span>
        <div class="brand__text">
          <strong>住院病人管理系统</strong>
          <small>Inpatient MS</small>
        </div>
        <button class="brand__close only-mobile" @click="mobileOpen = false">✕</button>
      </div>

      <nav class="nav">
        <a
          v-for="item in navItems"
          :key="item.path"
          class="nav__item"
          :class="{ active: route.path.startsWith(item.path) }"
          @click="go(item.path)"
        >
          <span class="nav__icon">{{ item.icon }}</span>
          <span>{{ item.title }}</span>
        </a>
      </nav>

      <div class="sidebar-footer">
        <div class="patient-entry">
          <p class="patient-entry__title">病人端入口</p>
          <a @click="go('/apply')">📝 住院申请</a>
          <a @click="go('/request-discharge')">📋 出院申请</a>
          <a @click="go('/call')">🔔 呼叫服务</a>
        </div>
        <div class="user-card" v-if="auth.user">
          <span class="user-card__avatar">{{ auth.user.name[0] }}</span>
          <div class="flex-1">
            <p class="user-card__name">{{ auth.user.name }}</p>
            <p class="user-card__role">{{ auth.user.title }} · {{ ROLE_TEXT[auth.user.role] }}</p>
          </div>
          <button class="user-card__logout" title="退出登录" @click="onLogout">退出</button>
        </div>
      </div>
    </aside>
    <div v-if="mobileOpen" class="layout__mask only-mobile" @click="mobileOpen = false" />

    <!-- ===== 内容区 ===== -->
    <main class="layout__main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.layout { display: flex; min-height: 100vh; }

/* 侧边栏 */
.layout__sidebar {
  width: var(--sidebar-w);
  flex-shrink: 0;
  background: #fff;
  border-right: 1px solid var(--border-light);
  display: flex; flex-direction: column;
  position: sticky; top: 0;
  height: 100vh;
}
.brand {
  display: flex; align-items: center; gap: 10px;
  padding: 16px;
  border-bottom: 1px solid var(--border-light);
}
.brand__logo { font-size: 26px; }
.brand__text strong { font-size: 14px; display: block; line-height: 1.3; }
.brand__text small { color: var(--text-3); font-size: 11px; }
.brand__close { margin-left: auto; border: none; background: none; font-size: 14px; cursor: pointer; color: var(--text-3); display: none; }

.nav { padding: 12px 10px; flex: 1; overflow-y: auto; }
.nav__item {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  color: var(--text-2);
  font-size: 14px;
  cursor: pointer;
  margin-bottom: 2px;
  transition: all 0.15s;
}
.nav__item:hover { background: var(--primary-light); color: var(--primary); }
.nav__item.active {
  background: var(--primary);
  color: #fff;
  font-weight: 500;
}
.nav__icon { width: 20px; text-align: center; }

.sidebar-footer { border-top: 1px solid var(--border-light); padding: 12px; }
.patient-entry { margin-bottom: 12px; }
.patient-entry__title { font-size: 11px; color: var(--text-3); margin-bottom: 6px; }
.patient-entry a {
  display: block; font-size: 12px; color: var(--text-2);
  padding: 6px 8px; border-radius: 6px; cursor: pointer;
}
.patient-entry a:hover { background: var(--border-light); color: var(--primary); }

.user-card {
  display: flex; align-items: center; gap: 10px;
  background: var(--bg-page);
  border-radius: 8px;
  padding: 10px;
}
.user-card__avatar {
  width: 34px; height: 34px;
  border-radius: 50%;
  background: var(--primary);
  color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}
.user-card__name { font-size: 13px; font-weight: 600; }
.user-card__role { font-size: 11px; color: var(--text-3); }
.user-card__logout {
  border: none; background: none;
  color: var(--danger); font-size: 12px;
  cursor: pointer; padding: 4px 6px; border-radius: 4px;
}
.user-card__logout:hover { background: var(--danger-light); }

.layout__main { flex: 1; min-width: 0; }

/* 移动端 */
.layout__mobilebar {
  position: sticky; top: 0; z-index: 500;
  display: flex; align-items: center; gap: 10px;
  height: 50px;
  background: #fff;
  border-bottom: 1px solid var(--border-light);
  padding: 0 14px;
}
.layout__burger {
  border: none; background: none; font-size: 20px; cursor: pointer; color: var(--text-1);
  padding: 6px;
}
.layout__mobile-title { font-weight: 600; font-size: 15px; flex: 1; }
.layout__mobile-user { font-size: 12px; color: var(--text-3); }

@media (max-width: 768px) {
  .layout__sidebar {
    position: fixed; z-index: 600; left: 0; top: 0;
    transform: translateX(-100%);
    transition: transform 0.22s;
    box-shadow: none;
  }
  .layout__sidebar.open {
    transform: translateX(0);
    box-shadow: var(--shadow-lg);
  }
  .brand__close { display: block; }
  .layout__mask {
    position: fixed; inset: 0; z-index: 550;
    background: rgba(17,24,39,0.4);
  }
  .layout__main { padding-top: 0; }
}
</style>
