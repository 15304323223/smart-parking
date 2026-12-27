<template>
  <el-row :gutter="14">
    <el-col :span="10">
      <div class="page-card">
        <div class="page-title">模拟道闸</div>
        <el-form label-width="90px">
          <el-form-item label="车场">
            <el-select v-model="lotCode" style="width: 100%">
              <el-option v-for="lot in lots" :key="lot.id" :label="`${lot.lotName} (${lot.lotCode})`"
                         :value="lot.lotCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="车牌号">
            <el-input v-model="plateNo" placeholder="沪A12345" />
          </el-form-item>
          <el-form-item label="设备编码">
            <el-input v-model="deviceCode" />
          </el-form-item>
          <el-form-item>
            <el-button type="success" :loading="loading" @click="entry">入口识别 → 抬杆</el-button>
            <el-button type="warning" :loading="loading" @click="exit">出口识别 → 计费</el-button>
          </el-form-item>
        </el-form>

        <el-alert v-if="result" :type="resultType" :closable="false" style="margin-top: 6px">
          <div style="font-size: 13px; line-height: 1.8">{{ result }}</div>
        </el-alert>

        <el-divider content-position="left">说明</el-divider>
        <div style="font-size: 12px; color: #6b7280; line-height: 1.9">
          1. 入口识别：分配车位、余位减 1、写在场记录、发入场事件<br />
          2. 出口识别：按时长与规则计费，免费直接抬杆，否则生成待支付订单<br />
          3. 真实项目把这里的按钮换成相机 HTTP/MQTT 上报即可
        </div>
      </div>
    </el-col>

    <el-col :span="14">
      <div class="page-card" style="margin-bottom: 14px">
        <div class="page-title">设备列表</div>
        <el-table :data="devices" size="small">
          <el-table-column prop="deviceCode" label="设备编码" width="140" />
          <el-table-column prop="deviceName" label="名称" />
          <el-table-column label="方向" width="80">
            <template #default="{ row }">{{ row.direction === 1 ? '入口' : '出口' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                {{ row.status === 1 ? '在线' : '离线' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!devices.length" description="暂无设备（可由设备侧注册）" :image-size="60" />
      </div>

      <div class="page-card">
        <div class="page-title">
          <span>开关闸记录</span>
          <el-button link type="primary" @click="loadGates">刷新</el-button>
        </div>
        <el-table :data="gates" size="small" height="260">
          <el-table-column prop="plateNo" label="车牌" width="110" />
          <el-table-column prop="deviceCode" label="设备" width="130">
            <template #default="{ row }">{{ row.deviceCode || '-' }}</template>
          </el-table-column>
          <el-table-column label="方向" width="70">
            <template #default="{ row }">{{ row.direction === 1 ? '入口' : '出口' }}</template>
          </el-table-column>
          <el-table-column label="结果" width="80">
            <template #default="{ row }">
              <el-tag :type="row.result === 1 ? 'success' : 'danger'" size="small">
                {{ row.result === 1 ? '开闸' : '拒绝' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="message" label="说明" show-overflow-tooltip />
          <el-table-column prop="createTime" label="时间" width="160" />
        </el-table>
      </div>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { lotList, deviceList, gateRecords, deviceEntryReport, deviceExitReport } from '../api'

const lots = ref([])
const devices = ref([])
const gates = ref([])
const lotCode = ref('')
const plateNo = ref('沪A12345')
const deviceCode = ref('GATE-IN-01')
const result = ref('')
const resultType = ref('success')
const loading = ref(false)

const loadGates = async () => {
  gates.value = await gateRecords(20)
}

const entry = async () => {
  loading.value = true
  try {
    const data = await deviceEntryReport({ lotCode: lotCode.value, plateNo: plateNo.value, deviceCode: deviceCode.value })
    resultType.value = 'success'
    result.value = `入场成功｜车牌 ${data.plateNo}｜车位 ${data.spaceNo || '-'}｜时间 ${data.entryTime}`
    ElMessage.success('闸机已抬起')
    loadGates()
  } catch (e) {
    resultType.value = 'error'
    result.value = e.message
  } finally {
    loading.value = false
  }
}

const exit = async () => {
  loading.value = true
  try {
    const data = await deviceExitReport({ lotCode: lotCode.value, plateNo: plateNo.value, deviceCode: 'GATE-OUT-01' })
    if (data.needPay) {
      resultType.value = 'warning'
      result.value = `需缴费 ¥${data.amount}｜订单 ${data.orderNo}｜停放 ${data.durationMinutes} 分钟，请到「停车订单」支付或免单放行`
    } else {
      resultType.value = 'success'
      result.value = `${data.message}｜停放 ${data.durationMinutes} 分钟`
    }
    loadGates()
  } catch (e) {
    resultType.value = 'error'
    result.value = e.message
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  lots.value = await lotList()
  if (lots.value.length) lotCode.value = lots.value[0].lotCode
  devices.value = await deviceList()
  loadGates()
})
</script>
