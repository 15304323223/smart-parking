import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue') },
  // 余位大屏：独立全屏页面，可直接投屏（无需登录）
  { path: '/screen', component: () => import('../views/BigScreen.vue') },
  {
    path: '/',
    component: () => import('../layout/Layout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: '运营概览', component: () => import('../views/Dashboard.vue') },
      { path: 'lots', name: '车场管理', component: () => import('../views/Lots.vue') },
      { path: 'lot/:id', name: '车位平面图', component: () => import('../views/LotSpaces.vue') },
      { path: 'on-site', name: '在场车辆', component: () => import('../views/OnSite.vue') },
      { path: 'orders', name: '停车订单', component: () => import('../views/Orders.vue') },
      { path: 'billing', name: '计费规则', component: () => import('../views/Billing.vue') },
      { path: 'device', name: '设备与道闸', component: () => import('../views/Device.vue') },
      { path: 'cards', name: '月卡管理', component: () => import('../views/MonthlyCards.vue') },
      { path: 'autopay', name: '无感支付', component: () => import('../views/AutoPay.vue') },
      { path: 'tenants', name: '租户管理', component: () => import('../views/Tenants.vue') },
      { path: 'users', name: '账号管理', component: () => import('../views/Users.vue') },
      { path: 'settings', name: '平台设置', component: () => import('../views/Settings.vue') },
      { path: 'profile', name: '账号设置', component: () => import('../views/Profile.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('parking_token')
  if (to.path === '/screen') {
    return true
  }
  if (to.path !== '/login' && !token) {
    return '/login'
  }
  if (to.path === '/login' && token) {
    return '/dashboard'
  }
  return true
})

export default router
