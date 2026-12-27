<template>
  <div class="page">
    <!-- 概览：车场与车位一眼看完（车位数据取自当前页列表） -->
    <div class="stat-row">
      <div class="stat">
        <span class="stat-label">车场数</span>
        <b>{{ total }}</b>
      </div>
      <div class="stat">
        <span class="stat-label">车位总数</span>
        <b>{{ sumTotalSpace }}</b>
      </div>
      <div class="stat">
        <span class="stat-label">空闲车位</span>
        <b class="ok">{{ sumFreeSpace }}</b>
      </div>
      <div class="stat">
        <span class="stat-label">占用率</span>
        <b>{{ usageRate }}<span class="stat-unit">%</span></b>
      </div>
    </div>

    <div class="page-card">
      <div class="page-title">
        <span>车场列表</span>
        <span class="sub">编码与名称是设备上报和小程序定位车场的依据</span>
        <el-button type="primary" class="title-action" @click="openDialog()">
          <el-icon><Plus /></el-icon>新增车场
        </el-button>
      </div>

      <div class="toolbar">
        <el-input v-model="keyword" placeholder="车场名称 / 编码" clearable style="width: 220px"
                  @keyup.enter="load" @clear="load" />
        <el-button @click="load">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe empty-text="还没有车场，点右上角新增一个">
        <el-table-column prop="lotCode" label="编码" width="104">
          <template #default="{ row }">
            <span class="mono">{{ row.lotCode }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="lotName" label="车场名称" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="lot-name">{{ row.lotName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="170" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="addr">{{ row.address || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="车位" width="126">
          <template #default="{ row }">
            <span class="pill" :class="row.freeSpace > 0 ? 'on' : 'full'">
              {{ row.freeSpace }} 空闲
            </span>
            <span class="total-space">/ {{ row.totalSpace }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'busy-on' : 'off'">
              {{ row.status === 1 ? '营业中' : '停业' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="营业时间" width="122">
          <template #default="{ row }">
            <span class="hours">{{ row.openTime }}–{{ row.closeTime }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="176" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push(`/lot/${row.id}`)">车位图</el-button>
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" layout="total, prev, pager, next"
                     :total="total" :page-size="pageSize" :current-page="pageNum"
                     @current-change="onPageChange" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑车场' : '新增车场'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="车场编码">
          <el-input v-model="form.lotCode" placeholder="如 LOT002" />
          <div class="hint">设备上报与小程序上车场都用它定位，建议大写下划线</div>
        </el-form-item>
        <el-form-item label="车场名称">
          <el-input v-model="form.lotName" placeholder="如 浦东机场 T2 停车场" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" placeholder="选填" />
        </el-form-item>
        <el-form-item label="营业时间">
          <div class="time-row">
            <el-input v-model="form.openTime" placeholder="00:00" style="width: 100px" />
            <span class="time-sep">至</span>
            <el-input v-model="form.closeTime" placeholder="24:00" style="width: 100px" />
          </div>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0"
                     active-text="营业" inactive-text="停业" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { lotPage, lotCreate, lotUpdate, lotDelete } from '../api'

const rows = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)

const sumTotalSpace = computed(() => rows.value.reduce((s, r) => s + (r.totalSpace || 0), 0))
const sumFreeSpace = computed(() => rows.value.reduce((s, r) => s + (r.freeSpace || 0), 0))
const usageRate = computed(() => {
  if (!sumTotalSpace.value) return 0
  return Math.round((1 - sumFreeSpace.value / sumTotalSpace.value) * 100)
})

const emptyForm = () => ({
  id: null, lotCode: '', lotName: '', address: '', openTime: '00:00', closeTime: '24:00', status: 1
})
const form = ref(emptyForm())

const load = async () => {
  loading.value = true
  try {
    const data = await lotPage({ pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const onPageChange = (page) => {
  pageNum.value = page
  load()
}

const openDialog = (row) => {
  form.value = row ? { ...row } : emptyForm()
  dialogVisible.value = true
}

const submit = async () => {
  if (!form.value.lotCode || !form.value.lotName) {
    ElMessage.warning('编码和名称不能为空')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await lotUpdate(form.value)
    } else {
      await lotCreate(form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确认删除车场「${row.lotName}」？会同时删除其车位数据`, '提示', { type: 'warning' })
  await lotDelete(row.id)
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

.sub {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
  margin-left: 8px;
}

.title-action {
  margin-left: auto;
}

/* 统计条 */
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.stat {
  background: #fff;
  border-radius: 10px;
  padding: 14px 18px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.stat-label {
  font-size: 13px;
  color: #6b7280;
}

.stat b {
  font-size: 24px;
  line-height: 1;
  color: #0f172a;
}

.stat b.ok {
  color: #16a34a;
}

.stat-unit {
  font-size: 13px;
  color: #94a3b8;
  margin-left: 2px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #f8fafc;
  border: 1px solid #eef2f6;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 14px;
}

/* 表格内元素 */
.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  font-weight: 600;
  color: #0369a1;
}

.lot-name {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}

.addr {
  font-size: 12px;
  color: #64748b;
}

.hours {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  color: #475569;
}

.total-space {
  font-size: 12px;
  color: #94a3b8;
  margin-left: 4px;
}

.pill {
  display: inline-block;
  font-size: 12px;
  line-height: 20px;
  padding: 0 8px;
  border-radius: 10px;
  white-space: nowrap;
}

.pill.on {
  color: #16a34a;
  background: #ecfdf5;
}

.pill.full {
  color: #b45309;
  background: #fef3c7;
}

.pill.busy-on {
  color: #16a34a;
  background: #ecfdf5;
}

.pill.off {
  color: #64748b;
  background: #f1f5f9;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}

/* 弹窗 */
.hint {
  font-size: 12px;
  color: #9ca3af;
  line-height: 1.6;
  margin-top: 4px;
}

.time-row {
  display: flex;
  align-items: center;
}

.time-sep {
  margin: 0 8px;
  font-size: 12px;
  color: #94a3b8;
}
</style>
