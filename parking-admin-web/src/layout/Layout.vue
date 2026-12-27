<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">🅿️ {{ platformName }}</div>
      <div class="tenant-box">
        <div class="tenant-name">{{ tenantName }}</div>
        <div class="tenant-code">{{ tenantCode }}</div>
      </div>
      <el-menu :default-active="$route.path" router class="menu" background-color="#0f172a"
               text-color="#cbd5e1" active-text-color="#38bdf8">
        <el-menu-item index="/dashboard"><el-icon><DataLine /></el-icon>运营概览</el-menu-item>
        <el-menu-item index="/lots"><el-icon><OfficeBuilding /></el-icon>车场管理</el-menu-item>
        <el-menu-item index="/on-site"><el-icon><Van /></el-icon>在场车辆</el-menu-item>
        <el-menu-item index="/orders"><el-icon><Tickets /></el-icon>停车订单</el-menu-item>
        <el-menu-item index="/billing"><el-icon><Money /></el-icon>计费规则</el-menu-item>
        <el-menu-item index="/cards"><el-icon><CreditCard /></el-icon>月卡管理</el-menu-item>
        <el-menu-item index="/autopay"><el-icon><Wallet /></el-icon>无感支付</el-menu-item>
        <el-menu-item index="/device"><el-icon><Cpu /></el-icon>设备与道闸</el-menu-item>
        <el-menu-item v-if="isPlatform" index="/tenants"><el-icon><Grid /></el-icon>租户管理</el-menu-item>
        <el-menu-item index="/users"><el-icon><User /></el-icon>账号管理</el-menu-item>
        <el-menu-item v-if="isPlatform" index="/settings"><el-icon><Setting /></el-icon>平台设置</el-menu-item>
      </el-menu>
      <div class="aside-foot">
        <el-button class="screen-btn" @click="openScreen">
          <el-icon><Monitor /></el-icon>&nbsp;打开余位大屏
        </el-button>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <span class="header-title">{{ $route.name }}</span>
        <div class="header-right">
          <el-select v-if="isPlatform" v-model="currentTenant" size="small"
                     style="width: 200px" @change="switchTenant">
            <el-option v-for="t in tenantList" :key="t.id"
                       :label="`${t.tenantCode} · ${t.tenantName}`" :value="t.id" />
          </el-select>
          <el-dropdown trigger="click" @command="onUserCommand">
            <div class="user-chip">
              <div class="avatar" :class="{ platform: isPlatform }">{{ avatarText }}</div>
              <div class="user-meta">
                <div class="user-name">
                  {{ username }}
                  <span class="role-tag" :class="isPlatform ? 'platform' : 'tenant'">{{ roleLabel }}</span>
                </div>
                <div class="user-sub">{{ tenantCode ? tenantCode + ' · ' : '' }}{{ tenantName }}</div>
              </div>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><Setting /></el-icon>账号设置
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { tenantOptions, platformPublicConfig } from '../api'

const router = useRouter()
const username = ref(localStorage.getItem('parking_user') || 'admin')
const syncUsername = () => { username.value = localStorage.getItem('parking_user') || 'admin' }
// 左上角头像取姓名最后一个字（「赵经理」取「经」不自然，取首字更好认）
const avatarText = computed(() => (username.value || 'U').trim().slice(0, 1).toUpperCase())
const platformName = ref(localStorage.getItem('parking_platform_name') || '智慧停车云平台')
const role = ref(localStorage.getItem('parking_role') || 'ADMIN')
const isPlatform = computed(() => role.value === 'PLATFORM')
const roleLabel = computed(() => {
  if (isPlatform.value) return '超级管理员'
  return role.value === 'ADMIN' ? '租户管理员' : '操作员'
})
const tenantName = ref(localStorage.getItem('parking_tenant_name') || '默认租户')
const tenantCode = ref(localStorage.getItem('parking_tenant_code') || '')
const currentTenant = ref(Number(localStorage.getItem('parking_tenant') || 1))
const tenantList = ref([])

onMounted(() => {
  window.addEventListener('parking:profile-updated', syncUsername)
})

onUnmounted(() => {
  window.removeEventListener('parking:profile-updated', syncUsername)
})

onMounted(async () => {
  // 平台名称以服务端配置为准，登录页已缓存过就用缓存先显示
  try {
    const cfg = await platformPublicConfig()
    if (cfg.platformName) {
      platformName.value = cfg.platformName
      localStorage.setItem('parking_platform_name', cfg.platformName)
      localStorage.setItem('parking_platform_subtitle', cfg.platformSubtitle || '')
    }
  } catch (e) {
    // 忽略
  }
  document.title = `${platformName.value} · 运营后台`
  if (!isPlatform.value) {
    return
  }
  try {
    tenantList.value = await tenantOptions()
  } catch (e) {
    tenantList.value = []
  }
})

// 平台运营切换租户：换掉请求头里的租户，刷新页面让所有列表重新加载
const switchTenant = (id) => {
  const target = tenantList.value.find((t) => t.id === id)
  localStorage.setItem('parking_tenant', String(id))
  localStorage.setItem('parking_tenant_name', target ? target.tenantName : '')
  localStorage.setItem('parking_tenant_code', target ? target.tenantCode : '')
  ElMessage.success(`已切换到 ${target ? target.tenantName : id}`)
  setTimeout(() => window.location.reload(), 300)
}

// 大屏单独开窗口，便于投屏；带上当前租户
const openScreen = () => {
  const tenantId = localStorage.getItem('parking_tenant') || '1'
  window.open(`${window.location.origin}${window.location.pathname}#/screen?tenantId=${tenantId}`, '_blank')
}

const onUserCommand = (command) => {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    logout()
  }
}

const logout = () => {
  localStorage.removeItem('parking_token')
  localStorage.removeItem('parking_user')
  localStorage.removeItem('parking_role')
  localStorage.removeItem('parking_tenant')
  localStorage.removeItem('parking_tenant_name')
  localStorage.removeItem('parking_tenant_code')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  background: #0f172a;
  color: #fff;
  display: flex;
  flex-direction: column;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.tenant-box {
  padding: 10px 14px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(56, 189, 248, 0.08);
}

.tenant-name {
  font-size: 13px;
  color: #e2e8f0;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tenant-code {
  font-size: 11px;
  color: #38bdf8;
  margin-top: 2px;
  letter-spacing: 1px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 3px 8px 3px 3px;
  cursor: pointer;
  outline: none;
  transition: border-color 0.2s, box-shadow 0.2s;
  border-radius: 22px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.user-chip:hover {
  border-color: #bfdbfe;
  box-shadow: 0 0 0 2px rgba(56, 189, 248, 0.12);
}

.user-chip .caret {
  color: #94a3b8;
  font-size: 12px;
}

.user-chip .avatar {
  flex: 0 0 auto;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  background: linear-gradient(135deg, #7dd3fc, #38bdf8);
}

.user-chip .avatar.platform {
  background: linear-gradient(135deg, #c4b5fd, #8b5cf6);
  color: #fff;
}

.user-meta {
  min-width: 0;
}

.user-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #1f2937;
  line-height: 1.2;
  white-space: nowrap;
}

.role-tag {
  font-size: 10px;
  font-weight: 500;
  line-height: 1.7;
  padding: 0 6px;
  border-radius: 8px;
}

.role-tag.platform {
  color: #7c3aed;
  background: #f3e8ff;
}

.role-tag.tenant {
  color: #0369a1;
  background: #e0f2fe;
}

.user-sub {
  margin-top: 2px;
  font-size: 11px;
  color: #94a3b8;
  max-width: 190px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
}

.aside-foot {
  padding: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.screen-btn {
  width: 100%;
  background: linear-gradient(135deg, #0ea5e9, #6366f1);
  border: none;
  color: #fff;
}

.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.header-title {
  font-size: 16px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.mode-tag {
  font-size: 12px;
  color: #7c3aed;
  background: #f3e8ff;
  border-radius: 10px;
  padding: 2px 8px;
}

.mode-tag.tenant {
  color: #0369a1;
  background: #e0f2fe;
}

.main {
  background: #f5f7fa;
  padding: 18px;
}
</style>
