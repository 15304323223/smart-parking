<template>
  <div class="page-card">
    <div class="page-title">
      <span>停车订单</span>
      <span class="sub">共 {{ total }} 单{{ status === null || status === '' ? '' : '（已按状态筛选）' }}</span>
      <el-button link type="primary" class="title-action" :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="plateNo" placeholder="车牌号" clearable style="width: 170px"
                @keyup.enter="load" @clear="load" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
        <el-option label="待支付" :value="0" />
        <el-option label="已支付" :value="1" />
        <el-option label="已关闭" :value="2" />
        <el-option label="已退款" :value="3" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" stripe empty-text="暂无订单">
      <el-table-column prop="orderNo" label="订单号" width="176">
        <template #default="{ row }">
          <span class="mono">{{ row.orderNo }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="plateNo" label="车牌" width="96">
        <template #default="{ row }">
          <span class="plate">{{ row.plateNo }}</span>
        </template>
      </el-table-column>
      <el-table-column label="进出场" width="170">
        <template #default="{ row }">
          <div class="ts" :title="row.entryTime">
            <span class="k in">入</span>{{ shortTime(row.entryTime) }}
          </div>
          <div class="ts" :title="row.exitTime">
            <span class="k out">出</span>{{ shortTime(row.exitTime) }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="时长" width="80">
        <template #default="{ row }">
          <span class="dur">{{ row.durationMinutes }}<span class="unit">分钟</span></span>
        </template>
      </el-table-column>
      <el-table-column label="应收" width="84">
        <template #default="{ row }">
          <span class="money">¥{{ row.receivableAmount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="实收" width="86">
        <template #default="{ row }">
          <span class="money paid">¥{{ row.paidAmount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="84">
        <template #default="{ row }">
          <span class="pill" :class="pillClass(row.status)">{{ statusText(row.status) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="136" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 0">
            <el-button link type="primary" @click="pay(row)">支付</el-button>
            <el-button link type="warning" @click="freePass(row)">免单</el-button>
          </template>
          <span v-else class="dash">—</span>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next"
                   :total="total" :page-size="pageSize" :current-page="pageNum"
                   @current-change="onPageChange" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderPage, orderPay, orderFreePass } from '../api'

const rows = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const plateNo = ref('')
const status = ref(null)
const loading = ref(false)

const statusText = (s) => ({ 0: '待支付', 1: '已支付', 2: '已关闭', 3: '已退款' }[s] || '—')
const pillClass = (s) => ({ 0: 'warn', 1: 'on', 2: 'off', 3: 'reject' }[s] || 'off')
const shortTime = (t) => (t ? String(t).slice(5) : '—')

const load = async () => {
  loading.value = true
  try {
    const data = await orderPage({
      pageNum: pageNum.value, pageSize: pageSize.value, plateNo: plateNo.value, status: status.value
    })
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

const pay = async (row) => {
  await ElMessageBox.confirm(`确认支付订单 ${row.orderNo}，金额 ¥${row.receivableAmount}？`, '模拟支付')
  const result = await orderPay(row.orderNo)
  ElMessage.success(result.message)
  load()
}

const freePass = async (row) => {
  await ElMessageBox.confirm('免单放行后不再收费，确认继续？', '提示', { type: 'warning' })
  const result = await orderFreePass(row.orderNo)
  ElMessage.success(result.message)
  load()
}

onMounted(load)
</script>

<style scoped>
.sub {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
  margin-left: 8px;
}

.title-action {
  margin-left: auto;
  font-size: 13px;
  font-weight: 400;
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

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
  color: #475569;
}

.plate {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  font-weight: 600;
  color: #0f172a;
}

.ts {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
  color: #64748b;
  line-height: 1.55;
  white-space: nowrap;
}

.ts .k {
  display: inline-block;
  width: 14px;
  margin-right: 3px;
  font-size: 10px;
  text-align: center;
  border-radius: 3px;
}

.ts .k.in {
  color: #0369a1;
  background: #e0f2fe;
}

.ts .k.out {
  color: #b45309;
  background: #fef3c7;
}

.dur {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}

.dur .unit {
  font-size: 11px;
  font-weight: 400;
  color: #94a3b8;
  margin-left: 2px;
}

.money {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}

.money.paid {
  color: #16a34a;
}

.pill {
  display: inline-block;
  font-size: 12px;
  line-height: 20px;
  padding: 0 8px;
  border-radius: 10px;
  white-space: nowrap;
}

.pill.warn {
  color: #b45309;
  background: #fef3c7;
}

.pill.on {
  color: #16a34a;
  background: #ecfdf5;
}

.pill.off {
  color: #64748b;
  background: #f1f5f9;
}

.pill.reject {
  color: #dc2626;
  background: #fef2f2;
}

.dash {
  color: #cbd5e1;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>
