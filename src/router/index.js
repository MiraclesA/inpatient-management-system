import { createRouter, createWebHistory } from 'vue-router'
import { isLoggedIn, getUser } from '@/stores/auth'

/**
 * 路由表
 * meta.requiresAuth: 需登录; meta.roles: 可访问角色; meta.title: 页面标题
 */
const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { title: '登录', public: true } },

  // 病人端页面（无需登录，模拟小程序/浏览器入口）
  { path: '/apply', name: 'apply', component: () => import('@/views/patient/ApplyView.vue'), meta: { title: '住院申请', public: true } },
  { path: '/call', name: 'call', component: () => import('@/views/patient/CallView.vue'), meta: { title: '呼叫服务', public: true } },
  { path: '/request-discharge', name: 'requestDischarge', component: () => import('@/views/patient/DischargeApplyView.vue'), meta: { title: '出院申请', public: true } },

  // 工作台（需登录）
  {
    path: '/',
    component: () => import('@/views/layout/MainLayout.vue'),
    redirect: '/patients',
    children: [
      { path: 'patients', name: 'patients', component: () => import('@/views/PatientsView.vue'), meta: { title: '病人总览', icon: '👥' } },
      { path: 'wards', name: 'wards', component: () => import('@/views/WardView.vue'), meta: { title: '病房视图', icon: '🏥' } },
      { path: 'admission-review', name: 'admissionReview', component: () => import('@/views/AdmissionReviewView.vue'), meta: { title: '住院审核', icon: '📝', roles: ['admin'] } },
      { path: 'discharge', name: 'discharge', component: () => import('@/views/DischargeView.vue'), meta: { title: '出院管理', icon: '🚪', roles: ['doctor', 'admin'] } },
      { path: 'checks', name: 'checks', component: () => import('@/views/CheckRecordsView.vue'), meta: { title: '检查记录', icon: '🩺', roles: ['doctor'] } },
      { path: 'messages', name: 'messages', component: () => import('@/views/MessagesView.vue'), meta: { title: '消息中心', icon: '🔔' } },
    ],
  },

  { path: '/:pathMatch(.*)*', redirect: '/patients' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} · 住院病人管理系统` : '住院病人管理系统'

  // 登录态校验
  if (!to.meta.public && !isLoggedIn()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  // 角色校验
  if (to.meta.roles && !to.meta.roles.includes(getUser()?.role)) {
    return { name: 'patients' }
  }
  return true
})

export default router
