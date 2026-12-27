<template>
  <div class="page-card">
    <div class="page-title">
      <span>{{ lot.lotName || '车位平面图' }}</span>
      <div>
        <el-tag type="success" size="small">空闲 {{ lot.freeSpace }}</el-tag>
        <el-tag type="danger" size="small" style="margin-left:6px">
          占用 {{ (lot.totalSpace || 0) - (lot.freeSpace || 0) }}
        </el-tag>
        <el-button style="margin-left: 12px" @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-divider content-position="left">车位分布</el-divider>
    <div v-for="area in areas" :key="area.id" style="margin-bottom: 18px">
      <div style="font-size: 13px; color: #6b7280; margin-bottom: 8px">{{ area.areaName }}</div>
      <div class="space-grid">
        <div v-for="space in spacesOf(area.id)" :key="space.id"
             :class="['space-item', space.status === 0 ? 'space-free' : (space.status === 1 ? 'space-used' : 'space-repair')]"
             @click="showSpace(space)">
          {{ space.spaceNo }}
        </div>
      </div>
    </div>

    <el-divider content-position="left">手工操作（无硬件时演示用）</el-divider>
    <div class="toolbar">
      <el-input v-model="plateNo" placeholder="输入车牌，如 沪E12345" style="width: 200px" />
      <el-button type="primary" @click="entry">模拟入场</el-button>
      <el-button type="warning" @click="exit">模拟出场 / 计费</el-button>
      <span style="color:#9ca3af;font-size:12px">车场编码 {{ lot.lotCode }}</span>
    </div>

    <el-dialog v-model="dialogVisible" title="车位详情" width="360px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="车位号">{{ current.spaceNo }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ current.spaceType === 2 ? '充电车位' : '普通车位' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          {{ current.status === 0 ? '空闲' : (current.status === 1 ? '占用' : '维修') }}
        </el-descriptions-item>
        <el-descriptions-item label="占用车牌">{{ current.plateNo || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { spaceMap, manualEntry, manualExit } from '../api'

const route = useRoute()
const lot = ref({})
const areas = ref([])
const spaces = ref([])
const plateNo = ref('沪E12345')
const dialogVisible = ref(false)
const current = ref({})

const load = async () => {
  const data = await spaceMap(route.params.id)
  lot.value = data.lot || {}
  areas.value = data.areas || []
  spaces.value = data.spaces || []
}

const spacesOf = (areaId) => spaces.value.filter((s) => s.areaId === areaId)

const showSpace = (space) => {
  current.value = space
  dialogVisible.value = true
}

const entry = async () => {
  await manualEntry({ lotCode: lot.value.lotCode, plateNo: plateNo.value })
  ElMessage.success('入场成功，闸机已开')
  load()
}

const exit = async () => {
  const result = await manualExit({ lotCode: lot.value.lotCode, plateNo: plateNo.value })
  if (result.needPay) {
    ElMessage.warning(`需支付 ¥${result.amount}，订单号 ${result.orderNo}，请到「停车订单」缴费或免单放行`)
  } else {
    ElMessage.success(result.message)
  }
  load()
}

onMounted(load)
</script>
