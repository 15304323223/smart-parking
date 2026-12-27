<template>
  <div class="page">
    <el-alert type="warning" :closable="false" show-icon
              title="超级管理员专属：这里改的是整个平台的门面 —— 平台名称会出现在登录页、侧边栏和浏览器标题；登录地址决定每个车场管理员从哪里进入后台。" />

    <el-card shadow="never" class="block">
      <template #header><span class="card-title">平台命名</span></template>
      <el-form label-width="120px" style="max-width: 620px">
        <el-form-item label="平台名称">
          <el-input v-model="form.platformName" maxlength="32" show-word-limit placeholder="如 智慧停车云平台" />
        </el-form-item>
        <el-form-item label="平台副标题">
          <el-input v-model="form.platformSubtitle" maxlength="64" placeholder="如 Multi-Tenant Parking Cloud" />
        </el-form-item>
        <el-form-item label="登录地址基址">
          <el-input v-model="form.loginBaseUrl" placeholder="如 https://park.example.com" />
          <div class="hint">用于生成各租户的登录链接，正式部署后改成你的域名（含协议，不带结尾斜杠）。</div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
          <el-button @click="load">还原</el-button>
          <el-button link type="primary" @click="openPreview">预览登录页</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span class="card-title">各租户登录地址</span>
          <span class="sub">短链（?path=）和独立域名两种入口都指向同一个登录页，进入后自动锁定该租户</span>
        </div>
      </template>
      <el-table :data="tenants" v-loading="loading" stripe>
        <el-table-column prop="tenantCode" label="租户编码" width="100">
          <template #default="{ row }"><span class="mono">{{ row.tenantCode }}</span></template>
        </el-table-column>
        <el-table-column prop="tenantName" label="租户名称" min-width="160" show-overflow-tooltip />
        <el-table-column label="登录短链" width="120">
          <template #default="{ row }">
            <span class="mono" :class="{ dim: !row.loginPath }">{{ row.loginPath || '未设置' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="独立域名" width="160">
          <template #default="{ row }">
            <span :class="{ dim: !row.loginDomain }">{{ row.loginDomain || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="登录地址（点复制）" min-width="260">
          <template #default="{ row }">
            <div class="url-line">
              <el-tooltip :content="loginUrl(row)" placement="top">
                <span class="url">?tenant={{ row.tenantCode }}</span>
              </el-tooltip>
              <el-button link type="primary" @click="copy(loginUrl(row))">复制</el-button>
            </div>
            <div v-if="row.loginDomain" class="url-line tiny">
              <el-tooltip :content="`https://${row.loginDomain}/`" placement="top">
                <span class="url">https://{{ row.loginDomain }}/</span>
              </el-tooltip>
              <el-button link @click="copy(`https://${row.loginDomain}/`)">复制</el-button>
            </div>
            <div v-else-if="row.loginPath" class="url-line tiny">
              <el-tooltip :content="shortUrl(row)" placement="top">
                <span class="url">?path={{ row.loginPath }}</span>
              </el-tooltip>
              <el-button link @click="copy(shortUrl(row))">复制</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { platformConfig, platformSave, tenantList } from '../api'

const loading = ref(false)
const saving = ref(false)
const tenants = ref([])
const form = ref({ platformName: '', platformSubtitle: '', loginBaseUrl: '' })

const load = async () => {
  loading.value = true
  try {
    const [cfg, list] = await Promise.all([platformConfig(), tenantList()])
    form.value = {
      platformName: cfg.platformName || '',
      platformSubtitle: cfg.platformSubtitle || '',
      loginBaseUrl: cfg.loginBaseUrl || window.location.origin
    }
    tenants.value = list || []
  } finally {
    loading.value = false
  }
}

const base = () => (form.value.loginBaseUrl || window.location.origin).replace(/\/$/, '')

// 独立域名优先：域名已经代表租户，不需要再带参数
const loginUrl = (row) => {
  if (row.loginDomain) {
    return `https://${row.loginDomain}/`
  }
  return `${base()}/#/login?tenant=${row.tenantCode}`
}

const shortUrl = (row) => `${base()}/#/login?path=${row.loginPath}`

const copy = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制：' + text)
  } catch (e) {
    ElMessage.warning('复制失败，请手动选择文本复制')
  }
}

const save = async () => {
  if (!form.value.platformName) {
    ElMessage.warning('平台名称不能为空')
    return
  }
  saving.value = true
  try {
    const cfg = await platformSave(form.value)
    localStorage.setItem('parking_platform_name', cfg.platformName)
    localStorage.setItem('parking_platform_subtitle', cfg.platformSubtitle || '')
    document.title = `${cfg.platformName} · 运营后台`
    ElMessage.success('平台配置已保存，刷新后侧边栏名称同步更新')
    load()
  } finally {
    saving.value = false
  }
}

const openPreview = () => {
  window.open(`${base()}/#/login`, '_blank')
}

onMounted(load)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.block {
  max-width: 100%;
}

.card-title {
  font-weight: 600;
  color: #0f172a;
}

.card-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.sub {
  font-size: 12px;
  color: #94a3b8;
}

.hint {
  font-size: 12px;
  color: #9ca3af;
  line-height: 1.6;
  margin-top: 4px;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #0369a1;
  font-weight: 600;
}

.dim {
  color: #cbd5e1;
  font-weight: 400;
}

.url-line {
  display: flex;
  align-items: center;
  gap: 8px;
}

.url {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  color: #334155;
  word-break: break-all;
}

.tiny .url {
  color: #94a3b8;
}
</style>
