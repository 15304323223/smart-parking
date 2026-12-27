<template>
  <div class="login-page">
    <!-- 左：品牌与卖点（宽屏显示） -->
    <aside class="brand">
      <div class="brand-grid"></div>
      <div class="glow glow-1"></div>
      <div class="glow glow-2"></div>

      <div class="brand-inner">
        <div class="brand-top">
          <div class="logo">P</div>
          <div class="brand-name">
            <b>{{ platformName }}</b>
            <span>{{ platformSubtitle }}</span>
          </div>
        </div>

        <div class="brand-copy">
          <h1>一套系统<br />管好每一座停车场</h1>
          <p>多租户独立运营、道闸设备直连上报、实时余位与无感支付，开箱即用。</p>
        </div>

        <ul class="features">
          <li v-for="f in features" :key="f.title">
            <el-icon class="f-icon"><component :is="f.icon" /></el-icon>
            <div class="f-body">
              <b>{{ f.title }}</b>
              <span>{{ f.desc }}</span>
            </div>
          </li>
        </ul>

        <!-- 装饰：车位示意 -->
        <div class="lot-deco" aria-hidden="true">
          <span v-for="i in 12" :key="i" :class="{ used: [2, 5, 9, 11].includes(i) }"></span>
        </div>

        <div class="brand-foot">
          <span class="ver">v1.0.0</span>
          <span>{{ platformSubtitle }}</span>
        </div>
      </div>
    </aside>

    <!-- 右：登录面板 -->
    <main class="panel">
      <div class="panel-inner">
        <div class="brand-mini">
          <div class="logo sm">P</div>
          <b>{{ platformName }}</b>
        </div>

        <header class="panel-head">
          <h2>{{ locked ? '员工登录' : '欢迎登录' }}</h2>
          <p v-if="locked">请使用 {{ entryTenant?.tenantName }} 分配的账号登录</p>
          <p v-else>使用平台或停车场账号登录，系统自动识别所属车场</p>
        </header>

        <!-- 专属登录入口标识 -->
        <div v-if="entryTenant" class="tenant-badge">
          <div class="tb-icon">
            <el-icon><OfficeBuilding /></el-icon>
          </div>
          <div class="tb-body">
            <b>{{ entryTenant.tenantName }}</b>
            <span>{{ entryTenant.tenantCode }} · 专属登录入口</span>
          </div>
          <a v-if="locked" class="tb-switch" href="#/login" @click.prevent="goPlatFormLogin">切换</a>
        </div>

        <el-form :model="form" class="login-form" @keyup.enter="onSubmit">
          <el-form-item>
            <el-input v-model="form.username" placeholder="请输入账号" size="large"
                      :prefix-icon="User" autocomplete="username" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large"
                      :prefix-icon="Lock" show-password autocomplete="current-password" />
          </el-form-item>

          <div class="form-aux">
            <el-checkbox v-model="remember">记住账号</el-checkbox>
            <el-tooltip content="请联系所属停车场管理员重置密码" placement="top">
              <span class="link-muted">忘记密码？</span>
            </el-tooltip>
          </div>

          <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">
            {{ loading ? '登录中…' : '登 录' }}
          </el-button>
        </el-form>

        <div class="auto-tip">
          <el-icon><CircleCheckFilled /></el-icon>
          <span>账号已绑定停车场，登录后直接进入本场系统，无需选择</span>
        </div>

        <!-- 指定停车场（折叠） -->
        <div v-if="!locked" class="more">
          <div class="more-switch" @click="showTenantPick = !showTenantPick">
            {{ showTenantPick ? '收起' : '指定停车场登录' }}
            <el-icon class="chev" :class="{ open: showTenantPick }"><ArrowDown /></el-icon>
          </div>
          <el-select v-show="showTenantPick" v-model="form.tenantCode" clearable filterable
                     placeholder="留空 = 按账号自动识别" size="large" class="tenant-select"
                     :loading="tenantLoading">
            <el-option v-for="t in tenants" :key="t.tenantCode"
                       :label="`${t.tenantCode} · ${t.tenantName}`" :value="t.tenantCode" />
          </el-select>
        </div>

        <div v-if="locked" class="locked-tip">
          本入口仅限该停车场账号登录；平台运营人员请前往
          <a href="#/login" @click.prevent="goPlatFormLogin">平台登录</a>
        </div>

        <!-- 演示账号（弱化入口，正式交付可整体删除） -->
        <div v-if="!locked" class="demo">
          <div class="demo-switch" @click="showDemo = !showDemo">
            <el-icon><Key /></el-icon>
            演示账号
            <el-icon class="chev" :class="{ open: showDemo }"><ArrowDown /></el-icon>
          </div>
          <div v-show="showDemo" class="demo-list">
            <div v-for="d in demoAccounts" :key="d.username" class="demo-item" @click="fill(d)">
              <span class="d-name">{{ d.username }}</span>
              <span class="d-role">{{ d.role }}</span>
            </div>
            <div class="demo-hint">点击任一账号自动填入，密码见账号说明</div>
          </div>
        </div>

        <footer class="panel-foot">
          <span>© {{ year }} {{ platformName }}</span>
          <span class="dot">·</span>
          <a href="#" @click.prevent>服务条款</a>
          <span class="dot">·</span>
          <a href="#" @click.prevent>隐私政策</a>
        </footer>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, markRaw, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  User, Lock, ArrowDown, Key, Odometer, Wallet, Connection, CircleCheckFilled, OfficeBuilding
} from '@element-plus/icons-vue'
import { login, tenantPublicOptions, platformPublicConfig, tenantLoginTenant } from '../api'

const router = useRouter()
const loading = ref(false)
const tenantLoading = ref(false)
const tenants = ref([])
const platformName = ref(localStorage.getItem('parking_platform_name') || '智慧停车云平台')
const platformSubtitle = ref(localStorage.getItem('parking_platform_subtitle') || 'Multi-Tenant Parking Cloud')
const entryTenant = ref(null)
const locked = ref(false)
const showTenantPick = ref(false)
const showDemo = ref(false)
const remember = ref(!!localStorage.getItem('parking_remember_username'))
const form = ref({
  username: localStorage.getItem('parking_remember_username') || '',
  password: '',
  tenantCode: ''
})
const year = computed(() => new Date().getFullYear())

const features = [
  { icon: markRaw(Odometer), title: '实时余位与运营看板', desc: '车位占用秒级刷新，可投屏岗亭大屏' },
  { icon: markRaw(Wallet), title: '无感支付与月卡续期', desc: '出场自动扣款，月卡到期提醒续费' },
  { icon: markRaw(Connection), title: '道闸设备直连上报', desc: '入场分配车位、出场计费抬杆全可追' },
  { icon: markRaw(CircleCheckFilled), title: '多租户数据隔离', desc: '每场独立账号体系，数据互不可见' }
]

const demoAccounts = [
  { username: 'platform', password: '123456', role: '超级管理员' },
  { username: 'admin', password: '123456', role: 'T001 管理员' },
  { username: 't2admin', password: '123456', role: 'T002 管理员' },
  { username: 't3admin', password: '123456', role: 'T003 管理员' },
  { username: 't4admin', password: '888888', role: 'T004 管理员' }
]

const fill = (d) => {
  form.value.username = d.username
  form.value.password = d.password
}

// 解析 ?tenant= / ?path= / ?domain=（hash 路由要解析 # 之后的部分）
const readQuery = () => {
  const hash = window.location.hash || ''
  const search = window.location.search || ''
  const fromHash = hash.includes('?') ? hash.slice(hash.indexOf('?') + 1) : ''
  const params = new URLSearchParams(fromHash)
  new URLSearchParams(search).forEach((v, k) => {
    if (!params.has(k)) params.set(k, v)
  })
  return params
}

const loadPlatform = async () => {
  try {
    const cfg = await platformPublicConfig()
    platformName.value = cfg.platformName || platformName.value
    platformSubtitle.value = cfg.platformSubtitle || platformSubtitle.value
    localStorage.setItem('parking_platform_name', platformName.value)
    localStorage.setItem('parking_platform_subtitle', platformSubtitle.value)
    document.title = `${platformName.value} · 运营后台`
  } catch (e) {
    // 配置接口异常不影响登录
  }
}

// 专属登录地址：?path=t002 或 ?tenant=T002 或 ?domain=t002.parking.com
const loadEntry = async (params) => {
  const tenant = params.get('tenant')
  const path = params.get('path')
  const domain = params.get('domain') || (window.location.hostname.includes('.') ? window.location.hostname : '')
  if (!tenant && !path && !domain) return
  try {
    const found = await tenantLoginTenant({ tenant, path, domain })
    if (found) {
      entryTenant.value = found
      form.value.tenantCode = found.tenantCode
      locked.value = true
    } else if (path || tenant) {
      ElMessage.warning('登录入口不存在，请检查链接')
    }
  } catch (e) {
    ElMessage.error(e?.message || '该租户已停用，请联系平台运营')
  }
}

const loadTenants = async () => {
  tenantLoading.value = true
  try {
    tenants.value = await tenantPublicOptions()
  } catch (e) {
    tenants.value = []
  } finally {
    tenantLoading.value = false
  }
}

const goPlatFormLogin = () => {
  window.location.hash = '#/login'
  window.location.reload()
}

onMounted(async () => {
  await loadPlatform()
  await Promise.all([loadTenants(), loadEntry(readQuery())])
})

const onSubmit = async () => {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await login(form.value)
    if (remember.value) {
      localStorage.setItem('parking_remember_username', form.value.username)
    } else {
      localStorage.removeItem('parking_remember_username')
    }
    localStorage.setItem('parking_token', data.token)
    localStorage.setItem('parking_user', data.realName || data.username)
    localStorage.setItem('parking_user_name', data.username)
    localStorage.setItem('parking_role', data.role || 'ADMIN')
    localStorage.setItem('parking_tenant', String(data.tenantId || 1))
    localStorage.setItem('parking_tenant_name', data.tenantName || '')
    localStorage.setItem('parking_tenant_code', data.tenantCode || '')
    ElMessage.success(`${data.realName || data.username} 登录成功 · ${data.tenantName || '平台'}`)
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 2fr 1fr;
  background: #fff;
}

/* ---------- 左侧品牌区 ---------- */
.brand {
  position: relative;
  overflow: hidden;
  background: linear-gradient(150deg, #0b1220 0%, #101c33 45%, #0d2a4a 100%);
  color: #e2e8f0;
  display: block;
}

.brand-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 163, 184, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.07) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(circle at 30% 30%, #000 20%, transparent 75%);
  -webkit-mask-image: radial-gradient(circle at 30% 30%, #000 20%, transparent 75%);
}

.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.55;
}

.glow-1 {
  width: 380px;
  height: 380px;
  left: -80px;
  top: -90px;
  background: #2563eb;
}

.glow-2 {
  width: 320px;
  height: 320px;
  right: -60px;
  bottom: -80px;
  background: #0ea5e9;
  opacity: 0.4;
}

.brand-inner {
  position: relative;
  z-index: 2;
  padding: 84px 60px 52px;
  width: 100%;
  max-width: 700px;
  margin: 0 auto;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  min-height: 100%;
  gap: 34px;
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  width: 42px;
  height: 42px;
  border-radius: 11px;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  color: #fff;
  font-weight: 800;
  font-size: 22px;
  display: grid;
  place-items: center;
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.45);
  flex: none;
}

.logo.sm {
  width: 32px;
  height: 32px;
  font-size: 17px;
  border-radius: 9px;
}

.brand-name {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.brand-name b {
  font-size: 17px;
  letter-spacing: 0.3px;
}

.brand-name span {
  font-size: 11px;
  color: #7c8aa3;
  letter-spacing: 1.2px;
  text-transform: uppercase;
}

.brand-copy {
  margin-top: auto;
}

.brand-copy + .features {
  margin-top: 2px;
}

.brand-copy h1 {
  margin: 0;
  font-size: 42px;
  line-height: 1.24;
  font-weight: 700;
  letter-spacing: 0.5px;
  background: linear-gradient(100deg, #ffffff 20%, #93c5fd 90%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.brand-copy p {
  margin: 16px 0 0;
  font-size: 14.5px;
  line-height: 1.8;
  color: #94a3b8;
  max-width: 540px;
}

.features {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.features li {
  display: flex;
  gap: 10px;
  background: rgba(148, 163, 184, 0.08);
  border: 1px solid rgba(148, 163, 184, 0.14);
  border-radius: 10px;
  padding: 13px 14px;
}

.f-icon {
  font-size: 17px;
  color: #60a5fa;
  margin-top: 2px;
  flex: none;
}

.f-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.f-body b {
  font-size: 13px;
  color: #e2e8f0;
  font-weight: 600;
}

.f-body span {
  font-size: 11px;
  color: #8394ab;
  line-height: 1.5;
}

.brand-foot {
  margin-top: auto;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 11px;
  color: #64748b;
  letter-spacing: 0.2px;
}

.ver {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #7c8aa3;
  background: rgba(148, 163, 184, 0.12);
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 5px;
  padding: 1px 6px;
  letter-spacing: 0;
}

.lot-deco {
  position: absolute;
  right: 46px;
  bottom: 46px;
  display: grid;
  grid-template-columns: repeat(4, 50px);
  gap: 8px;
  transform: rotate(-6deg);
  opacity: 0.3;
  pointer-events: none;
}

.lot-deco span {
  height: 30px;
  border: 1px dashed rgba(147, 197, 253, 0.45);
  border-radius: 5px;
  background: rgba(59, 130, 246, 0.04);
}

.lot-deco span.used {
  border-style: solid;
  border-color: rgba(96, 165, 250, 0.65);
  background: rgba(96, 165, 250, 0.22);
}

/* ---------- 右侧登录面板 ---------- */
.panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}

.panel-inner {
  width: 100%;
  max-width: 392px;
}

.brand-mini {
  display: none;
  align-items: center;
  gap: 9px;
  margin-bottom: 26px;
  font-size: 15px;
  color: #0f172a;
}

.panel-head h2 {
  margin: 0;
  font-size: 25px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: 0.3px;
}

.panel-head p {
  margin: 9px 0 0;
  font-size: 13px;
  color: #94a3b8;
  line-height: 1.6;
}

/* 租户标识 */
.tenant-badge {
  display: flex;
  align-items: center;
  gap: 11px;
  margin-top: 22px;
  padding: 11px 13px;
  background: #f8fafc;
  border: 1px solid #e8eef5;
  border-radius: 11px;
}

.tb-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: #e0edff;
  color: #2563eb;
  display: grid;
  place-items: center;
  font-size: 17px;
  flex: none;
}

.tb-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.tb-body b {
  font-size: 13px;
  color: #0f172a;
}

.tb-body span {
  font-size: 11px;
  color: #94a3b8;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

.tb-switch {
  margin-left: auto;
  font-size: 12px;
  color: #2563eb;
  text-decoration: none;
  flex: none;
}

.login-form {
  margin-top: 24px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.login-form :deep(.el-input__wrapper) {
  border-radius: 9px;
  padding: 2px 12px;
  box-shadow: 0 0 0 1px #e2e8f0 inset;
  background: #fbfcfe;
  transition: box-shadow 0.2s, background 0.2s;
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #cbd5e1 inset;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px #2563eb inset, 0 0 0 4px rgba(37, 99, 235, 0.1);
}

.form-aux {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -4px 0 18px;
}

.form-aux :deep(.el-checkbox__label) {
  font-size: 12px;
  color: #64748b;
}

.link-muted {
  font-size: 12px;
  color: #94a3b8;
  cursor: help;
}

.submit {
  width: 100%;
  height: 44px;
  border-radius: 9px;
  font-size: 15px;
  letter-spacing: 3px;
  font-weight: 600;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  border: none;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.25);
}

.submit:hover {
  background: linear-gradient(135deg, #2563eb, #1d4ed8);
  box-shadow: 0 10px 22px rgba(37, 99, 235, 0.32);
}

.auto-tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-top: 18px;
  font-size: 12px;
  color: #0f9f6e;
  background: #f0fdf7;
  border: 1px solid #d1fae5;
  border-radius: 9px;
  padding: 9px 11px;
  line-height: 1.55;
}

.auto-tip .el-icon {
  margin-top: 2px;
  flex: none;
}

/* 折叠区 */
.more {
  margin-top: 14px;
}

.more-switch,
.demo-switch {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #9ca3af;
  cursor: pointer;
  user-select: none;
}

.more-switch:hover,
.demo-switch:hover {
  color: #2563eb;
}

.chev {
  transition: transform 0.2s;
}

.chev.open {
  transform: rotate(180deg);
}

.tenant-select {
  width: 100%;
  margin-top: 9px;
}

.locked-tip {
  margin-top: 16px;
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.7;
}

.locked-tip a {
  color: #2563eb;
  text-decoration: none;
}

.demo {
  margin-top: 10px;
}

.demo-list {
  margin-top: 9px;
  border: 1px solid #eef2f6;
  border-radius: 9px;
  overflow: hidden;
}

.demo-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 11px;
  font-size: 12px;
  cursor: pointer;
  border-bottom: 1px solid #f4f7fa;
}

.demo-item:last-of-type {
  border-bottom: none;
}

.demo-item:hover {
  background: #f8fafc;
}

.d-name {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #2563eb;
  font-weight: 600;
}

.d-role {
  margin-left: auto;
  color: #94a3b8;
}

.demo-hint {
  font-size: 11px;
  color: #b0bac7;
  padding: 7px 11px;
  background: #fafcfe;
}

.panel-foot {
  margin-top: 30px;
  text-align: center;
  font-size: 11px;
  color: #b6c0cc;
}

.panel-foot a {
  color: #b6c0cc;
  text-decoration: none;
}

.panel-foot a:hover {
  color: #64748b;
}

.panel-foot .dot {
  margin: 0 6px;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1180px) {
  .brand-copy h1 {
    font-size: 32px;
  }

  .lot-deco {
    display: none;
  }

  .features {
    grid-template-columns: 1fr;
  }

  .brand-inner {
    padding: 52px 40px 40px;
    gap: 28px;
  }
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .brand {
    display: none;
  }

  .brand-mini {
    display: flex;
  }

  .panel {
    padding: 48px 22px 28px;
    align-items: flex-start;
  }

  .panel-head h2 {
    font-size: 22px;
  }
}
</style>
