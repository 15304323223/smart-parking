<template>
  <div class="login-wrap">
    <div class="login-card">
      <h2>{{ platformName }}<span class="dot">·</span>运营后台</h2>
      <p class="sub">{{ platformSubtitle }}</p>

      <div v-if="entryTenant" class="entry-tip">
        <el-icon><Link /></el-icon>
        已进入 <b>{{ entryTenant.tenantName }}</b> 专属登录页
        <span class="entry-code">{{ entryTenant.tenantCode }}</span>
      </div>

      <el-form :model="form" @keyup.enter="onSubmit">
        <el-form-item>
          <el-input v-model="form.username" placeholder="账号" size="large" :prefix-icon="User" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" placeholder="密码" size="large"
                    :prefix-icon="Lock" show-password />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="onSubmit">
          登 录
        </el-button>
      </el-form>

      <div class="auto-tip">
        <el-icon><InfoFilled /></el-icon>
        账号已绑定停车场，登录后直接进入本场系统，无需选择
      </div>

      <div v-if="!locked" class="more">
        <div class="more-switch" @click="showTenantPick = !showTenantPick">
          {{ showTenantPick ? '收起' : '指定停车场登录（一般不用填）' }}
          <el-icon><ArrowDown :class="{ open: showTenantPick }" /></el-icon>
        </div>
        <el-select v-show="showTenantPick" v-model="form.tenantCode" clearable filterable
                   placeholder="留空 = 按账号自动识别" size="large" style="width: 100%; margin-top: 8px"
                   :loading="tenantLoading">
          <el-option v-for="t in tenants" :key="t.tenantCode"
                     :label="`${t.tenantCode} · ${t.tenantName}`" :value="t.tenantCode" />
        </el-select>
      </div>

      <div class="tip">
        <template v-if="locked">
          本页仅允许 <b>{{ entryTenant.tenantName }}</b> 的账号登录；如需平台入口，请访问
          <a href="#/login" @click.prevent="goPlatFormLogin">平台登录地址</a>
        </template>
        <template v-else>
          demo：admin / t2admin / t3admin / t4admin（密码 123456，登录直接进各自停车场）<br />
          超级管理员：platform / 123456（登录后可管租户、平台设置）
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Link, InfoFilled, ArrowDown } from '@element-plus/icons-vue'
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
const form = ref({ username: '', password: '', tenantCode: '' })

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
.login-wrap {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 30% 20%, #1e3a8a, #0f172a 60%);
}

.login-card {
  width: 380px;
  background: #fff;
  border-radius: 14px;
  padding: 32px 30px;
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.3);
}

h2 {
  margin: 0;
  font-size: 20px;
}

.dot {
  margin: 0 4px;
  color: #c7d2fe;
}

.sub {
  color: #9ca3af;
  font-size: 12px;
  margin: 6px 0 18px;
}

.entry-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  color: #1d4ed8;
  font-size: 12px;
  border-radius: 8px;
  padding: 8px 10px;
  margin-bottom: 16px;
}

.entry-code {
  margin-left: auto;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  background: #dbeafe;
  border-radius: 6px;
  padding: 0 6px;
}

.auto-tip {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 14px;
  font-size: 12px;
  color: #10b981;
  background: #ecfdf5;
  border-radius: 8px;
  padding: 7px 10px;
}

.more {
  margin-top: 10px;
}

.more-switch {
  font-size: 12px;
  color: #9ca3af;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
}

.more-switch:hover {
  color: #2563eb;
}

.more-switch .open {
  transform: rotate(180deg);
  transition: transform 0.2s;
}

.tip {
  margin-top: 14px;
  font-size: 12px;
  color: #9ca3af;
  line-height: 1.7;
  text-align: center;
}

.tip a {
  color: #2563eb;
}
</style>
