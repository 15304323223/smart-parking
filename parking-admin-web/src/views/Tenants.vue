<template>
  <div class="page">
    <el-alert type="info" :closable="false" show-icon
              title="超级管理员视角：每个租户是一套独立的运营方 —— 有自己的管理员、自己的登录地址；车场、订单、月卡、设备数据互相隔离。租户管理员只能在本租户内开账号。" />

    <el-card shadow="never">
      <div class="toolbar">
        <div class="stats">
          <span>租户 <b>{{ rows.length }}</b> 个</span>
          <span>车场 <b>{{ sum('lotCount') }}</b> 个</span>
          <span>车位 <b>{{ sum('spaceCount') }}</b> 个</span>
          <span>今日收入 <b>¥{{ sum('todayRevenue').toFixed(2) }}</b></span>
        </div>
        <div>
          <el-button @click="load">刷新</el-button>
          <el-button type="primary" @click="openCreate">新建租户</el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="租户" width="215">
          <template #default="{ row }">
            <div class="code">{{ row.tenantCode }}</div>
            <div class="tname" :title="row.tenantName">{{ row.tenantName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="租户管理员" width="145">
          <template #default="{ row }">
            <template v-if="row.adminUsername">
              <span class="mono">{{ row.adminUsername }}</span>
              <span class="pill" :class="row.adminStatus === 1 ? 'pill-on' : 'pill-off'">
                {{ row.adminStatus === 1 ? '启用' : '停用' }}
              </span>
            </template>
            <span v-else class="dim">未创建</span>
          </template>
        </el-table-column>
        <el-table-column label="资源" width="112" align="center">
          <template #default="{ row }">{{ row.lotCount }} 车场 · {{ row.spaceCount }} 位</template>
        </el-table-column>
        <el-table-column label="今日收入" width="92" align="right">
          <template #default="{ row }">¥{{ Number(row.todayRevenue || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="登录入口" width="112">
          <template #default="{ row }">
            <el-tooltip v-if="row.loginPath || row.loginDomain" placement="top" :content="loginUrl(row)">
              <span class="link-chain">↵ {{ row.loginPath || row.loginDomain }}</span>
            </el-tooltip>
            <span v-else class="dim">未设置</span>
          </template>
        </el-table-column>
        <el-table-column label="租户状态" width="84">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'pill-on' : 'pill-off'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="175">
          <template #default="{ row }">
            <el-button link type="primary" @click="enter(row)">进入</el-button>
            <el-button link @click="openEdit(row)">编辑</el-button>
            <el-dropdown trigger="click" @command="(cmd) => onCommand(cmd, row)">
              <el-button link>更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="resetPwd">重置管理员密码</el-dropdown-item>
                  <el-dropdown-item command="toggleAdmin" :disabled="!row.adminUsername">
                    {{ row.adminStatus === 1 ? '停用管理员账号' : '启用管理员账号' }}
                  </el-dropdown-item>
                  <el-dropdown-item command="copyLogin" :disabled="!row.loginPath && !row.loginDomain">
                    复制登录地址
                  </el-dropdown-item>
                  <el-dropdown-item command="toggleTenant" divided>
                    {{ row.status === 1 ? '停用整个租户' : '启用整个租户' }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialog" :title="form.id ? '编辑租户' : '新建租户'" width="500px">
      <el-form label-width="96px">
        <el-form-item label="租户编码" required>
          <el-input v-model="form.tenantCode" :disabled="!!form.id" placeholder="如 T004（登录时使用，不可修改）" />
        </el-form-item>
        <el-form-item label="租户名称" required>
          <el-input v-model="form.tenantName" placeholder="如 张江园区停车运营有限公司" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contact" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="到期日">
          <el-date-picker v-model="form.expireDate" type="date" value-format="YYYY-MM-DD"
                          placeholder="服务到期日" style="width: 100%" />
        </el-form-item>
        <el-form-item label="登录短链">
          <el-input v-model="form.loginPath" placeholder="如 hongqiao，留空默认租户编码小写">
            <template #prepend>{{ baseUrl }}/#/login?path=</template>
          </el-input>
        </el-form-item>
        <el-form-item label="独立域名">
          <el-input v-model="form.loginDomain" placeholder="如 t001.parking.com（可选，部署独立域名时填）" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
        <template v-if="!form.id">
          <el-form-item label="管理员账号">
            <el-input v-model="form.adminUsername" placeholder="留空自动生成：租户编码小写 + admin" />
          </el-form-item>
          <el-form-item label="初始密码">
            <el-input v-model="form.adminPassword" placeholder="留空默认 123456" />
          </el-form-item>
          <el-form-item label="管理员姓名">
            <el-input v-model="form.adminRealName" placeholder="留空用「租户名称 + 管理员」" />
          </el-form-item>
        </template>
      </el-form>
      <div class="note">
        保存时会同时创建该租户的管理员账号（唯一键 tenant_id + username），建完即可用「租户编码 + 管理员账号」或该租户的登录短链登录。
        岗亭操作员由租户管理员在「账号管理」里自行添加。
      </div>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import {
  tenantList, tenantCreate, tenantUpdate, tenantChangeStatus,
  tenantResetAdminPassword, tenantAdminStatus
} from '../api'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const form = ref({})
const baseUrl = computed(() => (localStorage.getItem('parking_login_base') || window.location.origin).replace(/\/$/, ''))

const load = async () => {
  loading.value = true
  try {
    rows.value = await tenantList()
  } finally {
    loading.value = false
  }
}

const sum = (key) => rows.value.reduce((acc, r) => acc + Number(r[key] || 0), 0)

const loginUrl = (row) => {
  if (row.loginDomain) {
    return `https://${row.loginDomain}/`
  }
  return `${baseUrl.value}/#/login?path=${row.loginPath || ''}`
}

const openCreate = () => {
  form.value = { status: 1, adminPassword: '123456' }
  dialog.value = true
}

const openEdit = (row) => {
  form.value = { ...row }
  dialog.value = true
}

const save = async () => {
  if (!form.value.tenantCode || !form.value.tenantName) {
    ElMessage.warning('租户编码与名称必填')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await tenantUpdate(form.value)
      ElMessage.success('已保存')
    } else {
      await tenantCreate(form.value)
      ElMessage.success('租户与管理员账号已创建')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const enter = (row) => {
  localStorage.setItem('parking_tenant', String(row.id))
  localStorage.setItem('parking_tenant_name', row.tenantName)
  localStorage.setItem('parking_tenant_code', row.tenantCode)
  ElMessage.success(`已切换到 ${row.tenantName}`)
  setTimeout(() => window.location.reload(), 300)
}

const onCommand = async (cmd, row) => {
  if (cmd === 'resetPwd') {
    if (!row.adminUsername) {
      ElMessage.warning('该租户还没有管理员账号')
      return
    }
    const { value } = await ElMessageBox.prompt(
      `为 ${row.tenantName} 的管理员 ${row.adminUsername} 设置新密码（同时会启用账号）`,
      '重置管理员密码',
      { inputPlaceholder: '至少 6 位', inputValidator: (v) => (v && v.length >= 6 ? true : '密码至少 6 位') }
    )
    await tenantResetAdminPassword(row.id, value)
    ElMessage.success('管理员密码已重置')
    load()
    return
  }
  if (cmd === 'toggleAdmin') {
    const next = row.adminStatus === 1 ? 0 : 1
    await ElMessageBox.confirm(
      next === 0
        ? `停用后 ${row.adminUsername} 将无法登录（该租户的车场、订单数据不受影响），确认停用？`
        : `确认启用 ${row.adminUsername}？`,
      '提示', { type: 'warning' }
    )
    await tenantAdminStatus(row.id, next)
    ElMessage.success(next === 1 ? '管理员账号已启用' : '管理员账号已停用')
    load()
    return
  }
  if (cmd === 'copyLogin') {
    const url = loginUrl(row)
    try {
      await navigator.clipboard.writeText(url)
      ElMessage.success('已复制：' + url)
    } catch (e) {
      ElMessage.warning('复制失败，地址：' + url)
    }
    return
  }
  if (cmd === 'toggleTenant') {
    const next = row.status === 1 ? 0 : 1
    await ElMessageBox.confirm(
      next === 0
        ? `停用后 ${row.tenantName} 的所有账号都无法登录，其名下设备上报也会被拒绝，确认停用？`
        : `确认启用 ${row.tenantName}？`,
      '提示', { type: 'warning' }
    )
    await tenantChangeStatus(row.id, next)
    ElMessage.success(next === 1 ? '已启用' : '已停用')
    load()
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stats {
  display: flex;
  gap: 22px;
  color: #6b7280;
  font-size: 13px;
}

.stats b {
  color: #0f172a;
  font-size: 16px;
  margin-left: 4px;
}

:deep(.el-table .cell) {
  white-space: nowrap;
}

.code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #0369a1;
  font-weight: 600;
  font-size: 13px;
}

.tname {
  font-size: 12px;
  color: #64748b;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #0f172a;
  font-weight: 600;
  font-size: 12px;
}

.link-chain {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  color: #2563eb;
  cursor: help;
}

.dim {
  color: #cbd5e1;
  font-size: 12px;
}

.pill {
  display: inline-block;
  padding: 0 7px;
  border-radius: 9px;
  font-size: 11px;
  line-height: 18px;
  margin-left: 4px;
}

.pill-on {
  background: #dcfce7;
  color: #15803d;
}

.pill-off {
  background: #fee2e2;
  color: #b91c1c;
}

.note {
  font-size: 12px;
  color: #9ca3af;
  line-height: 1.7;
}
</style>
