<template>
  <div class="page-card">
    <div class="page-title">
      <span>停车订单</span>
      <el-button @click="load">刷新</el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="plateNo" placeholder="车牌号" clearable style="width: 180px"
                @keyup.enter="load" @clear="load" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px" @change="load">
        <el-option label="待支付" :value="0" />
        <el-option label="已支付" :value="1" />
        <el-option label="已关闭" :value="2" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="orderNo" label="订单号" width="200" />
      <el-table-column prop="plateNo" label="车牌" width="110" />
      <el-table-column prop="entryTime" label="入场" width="170" />
      <el-table-column prop="exitTime" label="出场" width="170" />
      <el-table-column label="时长" width="90">
        <template #default="{ row }">{{ row.durationMinutes }} 分钟</template>
      </el-table-column>
      <el-table-column label="应收" width="90">
        <template #default="{ row }">¥{{ row.receivableAmount }}</template>
      </el-table-column>
      <el-table-column label="实收" width="90">
        <template #default="{ row }">¥{{ row.paidAmount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 0">
            <el-button link type="primary" @click="pay(row)">模拟支付</el-button>
            <el-button link type="warning" @click="freePass(row)">免单放行</el-button>
          </template>
          <span v-else style="color:#c0c4cc">-</span>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top: 14px; justify-content: flex-end" layout="total, prev, pager, next"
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

const statusText = (s) => ({ 0: '待支付', 1: '已支付', 2: '已关闭', 3: '已退款' }[s] || '-')
const statusType = (s) => ({ 0: 'warning', 1: 'success', 2: 'info', 3: 'danger' }[s] || 'info')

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
