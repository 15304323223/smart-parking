<template>
  <div class="page">
    <el-alert type="info" :closable="false" show-icon
              :title="`当前管理的是「${tenantName}」的运营账号：账号只能登录本租户，看不到其他租户的车场、订单与设备。`" />

    <el-card shadow="never">
      <div class="toolbar">
        <div class="left">
          <el-input v-model="keyword" placeholder="搜索账号 / 姓名" clearable style="width: 220px"
                    @keyup.enter="search" @clear="search" />
          <el-button @click="search">查询</el-button>
          <span class="tip">共 {{ total }} 个账号 · 管理员 {{ adminCount }} 个</span>
        </div>
        <el-button type="primary" @click="openCreate">新建账号</el-button>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="username" label="账号" width="150">
          <template #default="{ row }">
            <span class="mono">{{ row.username }}</span>
            <el-tag v-if="row.id === currentUserId" size="small" type="success" style="margin-left: 6px">当前登录</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="realName" label="姓名" width="140" show-overflow-tooltip />
        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <span class="pill" :class="row.role === 'ADMIN' ? 'pill-admin' : 'pill-staff'">
              {{ row.role === 'ADMIN' ? '租户管理员' : '操作员' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'pill-on' : 'pill-off'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" min-width="210">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link @click="resetPwd(row)">重置密码</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" :disabled="row.id === currentUserId"
                       @click="toggle(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button link type="danger" :disabled="row.id === currentUserId" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.pageSize" :current-page="query.pageNum"
                       @current-change="(p) => { query.pageNum = p; load() }" />
      </div>
    </el-card>

    <el-dialog v-model="dialog" :title="form.id ? '编辑账号' : '新建账号'" width="460px">
      <el-form label-width="90px">
        <el-form-item label="账号" required>
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="字母/数字/下划线，3-32 位" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码" required>
          <el-input v-model="form.password" placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" placeholder="如 张江岗亭 1" />
        </el-form-item>
        <el-form-item label="角色">
          <el-radio-group v-model="form.role">
            <el-radio-button value="ADMIN">租户管理员</el-radio-button>
            <el-radio-button value="STAFF">操作员</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0"
                     active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <div class="note">
        操作员（STAFF）可以做出入场、收费、月卡等日常业务，但不能进入「账号管理」和「租户管理」。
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
import { userPage, userCreate, userUpdate, userResetPassword, userDelete } from '../api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const keyword = ref('')
const form = ref({})
const query = ref({ pageNum: 1, pageSize: 10 })
const tenantName = ref(localStorage.getItem('parking_tenant_name') || '当前租户')

// 后端不下发当前用户 id，用本地保存的账号名标记「当前登录」
const currentUsername = localStorage.getItem('parking_user') || ''
const currentUserId = computed(() => {
  const me = rows.value.find((r) => r.username === currentUsername)
  return me ? me.id : -1
})
const adminCount = computed(() => rows.value.filter((r) => r.role === 'ADMIN').length)

const load = async () => {
  loading.value = true
  try {
    const page = await userPage({ ...query.value, keyword: keyword.value || undefined })
    rows.value = page.records || []
    total.value = page.total || 0
  } finally {
    loading.value = false
  }
}

const search = () => {
  query.value.pageNum = 1
  load()
}

const openCreate = () => {
  form.value = { role: 'STAFF', status: 1, password: '123456' }
  dialog.value = true
}

const openEdit = (row) => {
  form.value = { ...row }
  dialog.value = true
}

const save = async () => {
  if (!form.value.username) {
    ElMessage.warning('账号必填')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await userUpdate({ id: form.value.id, realName: form.value.realName, role: form.value.role, status: form.value.status })
      ElMessage.success('已保存')
    } else {
      await userCreate(form.value)
      ElMessage.success('账号已创建')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const resetPwd = async (row) => {
  const { value } = await ElMessageBox.prompt(`给账号 ${row.username} 设置新密码`, '重置密码', {
    inputPlaceholder: '至少 6 位',
    inputValidator: (v) => (v && v.length >= 6 ? true : '密码至少 6 位')
  })
  await userResetPassword(row.id, value)
  ElMessage.success('密码已重置')
}

const toggle = async (row) => {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(
    next === 0 ? `停用后 ${row.username} 将无法登录，确认停用？` : `确认启用 ${row.username}？`,
    '提示', { type: 'warning' }
  )
  await userUpdate({ id: row.id, status: next })
  ElMessage.success(next === 1 ? '已启用' : '已停用')
  load()
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确认删除账号 ${row.username}？删除后不可恢复。`, '提示', { type: 'warning' })
  await userDelete(row.id)
  ElMessage.success('已删除')
  load()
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

.left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tip {
  color: #6b7280;
  font-size: 13px;
}

.pill {
  display: inline-block;
  padding: 1px 9px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 20px;
}
.pill-admin { background: #fef3c7; color: #b45309; }
.pill-staff { background: #e0f2fe; color: #0369a1; }
.pill-on { background: #dcfce7; color: #15803d; }
.pill-off { background: #fee2e2; color: #b91c1c; }

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #0369a1;
  font-weight: 600;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.note {
  font-size: 12px;
  color: #9ca3af;
  line-height: 1.7;
}
</style>
