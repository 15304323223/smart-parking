<template>
  <div class="page">
    <el-card shadow="never" class="toolbar">
      <el-form inline @submit.prevent>
        <el-form-item label="车牌">
          <el-input v-model="query.plateNo" placeholder="支持模糊，如 沪B" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="生效中" :value="1" />
            <el-option label="已停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="openCreate">办理月卡</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="plateNo" label="车牌" width="120" />
        <el-table-column prop="startDate" label="生效日" width="120" />
        <el-table-column prop="endDate" label="到期日" width="120">
          <template #default="{ row }">
            <span :class="{ expired: isExpired(row) }">{{ row.endDate }}</span>
          </template>
        </el-table-column>
        <el-table-column label="剩余天数" width="110">
          <template #default="{ row }">
            <el-tag v-if="isExpired(row)" type="info" size="small">已到期</el-tag>
            <el-tag v-else-if="remainDays(row) <= 7" type="warning" size="small">{{ remainDays(row) }} 天</el-tag>
            <span v-else>{{ remainDays(row) }} 天</span>
          </template>
        </el-table-column>
        <el-table-column prop="months" label="月数" width="80" />
        <el-table-column label="金额（元）" width="110">
          <template #default="{ row }">{{ Number(row.amount || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '生效中' : '已停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="renew(row)">续费</el-button>
            <el-button link type="danger" :disabled="row.status !== 1" @click="disable(row)">停用</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" layout="total, prev, pager, next, sizes" :total="total"
                     v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
                     @current-change="load" @size-change="load" />
    </el-card>

    <el-dialog v-model="dialog" :title="form.plateNo ? '办理 / 续费月卡' : '办理月卡'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="车牌号" required>
          <el-input v-model="form.plateNo" placeholder="如 沪B88888" />
        </el-form-item>
        <el-form-item label="车场">
          <el-select v-model="form.lotId" style="width: 100%">
            <el-option v-for="lot in lots" :key="lot.id" :label="lot.lotName" :value="lot.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="办理月数">
          <el-input-number v-model="form.months" :min="1" :max="36" />
          <span class="tip">300 元/月，有效期内自动顺延</span>
        </el-form-item>
        <el-form-item label="金额">
          <el-input v-model="form.amount" placeholder="留空按 300×月数 自动计算" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cardCreate, cardDisable, cardPage, lotList } from '../api'

const rows = ref([])
const lots = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)

const query = reactive({ pageNum: 1, pageSize: 10, plateNo: '', status: null })
const form = reactive({ plateNo: '', lotId: 1, months: 1, amount: '', remark: '' })

const isExpired = (row) => row.endDate && row.endDate < new Date().toISOString().slice(0, 10)
const remainDays = (row) => {
  if (!row.endDate) return 0
  const diff = new Date(row.endDate + 'T00:00:00') - new Date(new Date().toISOString().slice(0, 10) + 'T00:00:00')
  return Math.max(0, Math.round(diff / 86400000))
}

const load = async () => {
  loading.value = true
  try {
    const data = await cardPage(query)
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  Object.assign(form, { plateNo: '', lotId: lots.value[0]?.id || 1, months: 1, amount: '', remark: '' })
  dialog.value = true
}

const renew = (row) => {
  Object.assign(form, {
    plateNo: row.plateNo,
    lotId: row.lotId,
    months: 1,
    amount: '',
    remark: `续费（原到期日 ${row.endDate}）`
  })
  dialog.value = true
}

const submit = async () => {
  if (!form.plateNo) {
    ElMessage.warning('请输入车牌号')
    return
  }
  saving.value = true
  try {
    const payload = {
      plateNo: form.plateNo,
      lotId: form.lotId,
      months: form.months,
      remark: form.remark
    }
    if (form.amount !== '' && form.amount !== null) {
      payload.amount = Number(form.amount)
    }
    const card = await cardCreate(payload)
    ElMessage.success(`办理成功，有效期至 ${card.endDate}`)
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const disable = async (row) => {
  await ElMessageBox.confirm(`确认停用车牌 ${row.plateNo} 的月卡？停用后出场将恢复正常计费。`, '提示', {
    type: 'warning'
  })
  await cardDisable(row.id)
  ElMessage.success('已停用')
  load()
}

onMounted(async () => {
  lots.value = await lotList()
  load()
})
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.expired {
  color: #94a3b8;
  text-decoration: line-through;
}

.tip {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
