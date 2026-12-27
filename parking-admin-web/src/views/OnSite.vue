<template>
  <div class="page-card">
    <div class="page-title">
      <span>在场车辆</span>
      <el-button @click="load">刷新</el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="车牌号" clearable style="width: 200px"
                @keyup.enter="load" @clear="load" />
      <el-select v-model="lotId" placeholder="全部车场" clearable style="width: 200px" @change="load">
        <el-option v-for="lot in lots" :key="lot.id" :label="lot.lotName" :value="lot.id" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="plateNo" label="车牌号" width="120" />
      <el-table-column prop="lotName" label="车场" min-width="170" />
      <el-table-column prop="spaceNo" label="车位" width="100">
        <template #default="{ row }">{{ row.spaceNo || '-' }}</template>
      </el-table-column>
      <el-table-column prop="entryTime" label="入场时间" width="175" />
      <el-table-column label="已停时长" width="110">
        <template #default="{ row }">{{ formatMinutes(row.durationMinutes) }}</template>
      </el-table-column>
      <el-table-column label="预估费用" width="110">
        <template #default="{ row }"><span style="color:#f59e0b">¥{{ row.estimatedAmount }}</span></template>
      </el-table-column>
      <el-table-column prop="entryChannel" label="入场通道" width="140" />
    </el-table>

    <el-pagination style="margin-top: 14px; justify-content: flex-end" layout="total, prev, pager, next"
                   :total="total" :page-size="pageSize" :current-page="pageNum"
                   @current-change="onPageChange" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { onSiteList, lotList } from '../api'

const rows = ref([])
const lots = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const lotId = ref(null)
const loading = ref(false)

const formatMinutes = (minutes) => {
  if (minutes == null) return '-'
  const d = Math.floor(minutes / 1440)
  const h = Math.floor((minutes % 1440) / 60)
  const m = minutes % 60
  if (d > 0) return `${d}天${h}小时`
  if (h > 0) return `${h}小时${m}分`
  return `${m}分钟`
}

const load = async () => {
  loading.value = true
  try {
    const data = await onSiteList({
      pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value, lotId: lotId.value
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

onMounted(async () => {
  lots.value = await lotList()
  load()
})
</script>
