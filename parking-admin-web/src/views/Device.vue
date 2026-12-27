<template>
  <div class="page">
    <!-- 概览：设备与闸机动作一眼看完 -->
    <div class="stat-row">
      <div class="stat">
        <span class="stat-label">设备总数</span>
        <b>{{ devices.length }}</b>
      </div>
      <div class="stat">
        <span class="stat-label">在线</span>
        <b class="ok">{{ onlineCount }}</b>
      </div>
      <div class="stat">
        <span class="stat-label">离线</span>
        <b class="off">{{ offlineCount }}</b>
      </div>
      <div class="stat">
        <span class="stat-label">近期开闸</span>
        <b>{{ openedCount }}</b>
        <span class="stat-unit">/ 最近 {{ gates.length }} 次</span>
      </div>
    </div>

    <el-row :gutter="14">
      <!-- 左侧：模拟道闸 -->
      <el-col :span="8">
        <div class="page-card">
          <div class="page-title">
            模拟道闸
            <span class="sub">调试用，等价于相机上报</span>
          </div>

          <el-form label-width="70px" label-position="left" class="gate-form">
            <el-form-item label="车场">
              <el-select v-model="lotCode" style="width: 100%">
                <el-option v-for="lot in lots" :key="lot.id"
                           :label="lot.lotName" :value="lot.lotCode">
                  <span>{{ lot.lotName }}</span>
                  <span class="opt-code">{{ lot.lotCode }}</span>
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="车牌号">
              <el-input v-model="plateNo" placeholder="沪A12345" maxlength="8" />
            </el-form-item>
            <el-form-item label="设备编码">
              <el-input v-model="deviceCode" placeholder="GATE-IN-01" />
            </el-form-item>
          </el-form>

          <div class="btn-row">
            <el-button type="success" :loading="loading" @click="entry">
              <el-icon><Top /></el-icon>入口识别 · 抬杆
            </el-button>
            <el-button type="warning" :loading="loading" @click="exit">
              <el-icon><Bottom /></el-icon>出口识别 · 计费
            </el-button>
          </div>

          <el-alert v-if="result" :type="resultType" :closable="false" class="result">
            <div class="result-text">{{ result }}</div>
          </el-alert>

          <div class="tips">
            <div class="tips-title">识别流程</div>
            <ol class="tips-list">
              <li>入口识别：分配车位、余位减 1、写在场记录、发入场事件</li>
              <li>出口识别：按时长与计费规则算钱，免费直接抬杆，否则生成待支付订单</li>
              <li>真实项目把这两个按钮换成相机 HTTP / MQTT 上报即可</li>
            </ol>
          </div>
        </div>
      </el-col>

      <!-- 右侧：设备清单 + 开闸流水 -->
      <el-col :span="16">
        <div class="page-card block">
          <div class="page-title">
            设备列表
            <span class="sub">由设备侧注册，含相机与道闸</span>
          </div>
          <el-table :data="devices" stripe empty-text="暂无设备，等待设备侧注册">
            <el-table-column prop="deviceCode" label="设备编码" width="150">
              <template #default="{ row }">
                <span class="mono">{{ row.deviceCode }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="deviceName" label="名称" min-width="130" show-overflow-tooltip />
            <el-table-column label="方向" width="88">
              <template #default="{ row }">
                <span class="dir" :class="row.direction === 1 ? 'in' : 'out'">
                  {{ row.direction === 1 ? '入口' : '出口' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="96">
              <template #default="{ row }">
                <span class="pill" :class="row.status === 1 ? 'on' : 'off'">
                  <i class="dot" />{{ row.status === 1 ? '在线' : '离线' }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="page-card">
          <div class="page-title">
            开关闸记录
            <span class="sub">最近 20 次</span>
            <el-button link type="primary" class="refresh" :loading="gateLoading" @click="loadGates">
              <el-icon><Refresh /></el-icon>刷新
            </el-button>
          </div>
          <el-table :data="gates" stripe max-height="360" empty-text="暂无开闸记录，可在左侧模拟一次识别">
            <el-table-column prop="plateNo" label="车牌" width="100">
              <template #default="{ row }">
                <span class="plate">{{ row.plateNo }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="deviceCode" label="设备" min-width="128" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="mono">{{ row.deviceCode || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="方向 / 结果" width="100">
              <template #default="{ row }">
                <span class="dir" :class="row.direction === 1 ? 'in' : 'out'">
                  {{ row.direction === 1 ? '入口' : '出口' }}
                </span>
                <span class="pill" :class="row.result === 1 ? 'on' : 'reject'">
                  {{ row.result === 1 ? '开闸' : '拒绝' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="说明" min-width="124" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="158" fixed="right">
              <template #default="{ row }">
                <span class="time">{{ row.createTime }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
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
const gateLoading = ref(false)

const onlineCount = computed(() => devices.value.filter(d => d.status === 1).length)
const offlineCount = computed(() => devices.value.length - onlineCount.value)
const openedCount = computed(() => gates.value.filter(g => g.result === 1).length)

const loadGates = async () => {
  gateLoading.value = true
  try {
    gates.value = await gateRecords(20)
  } finally {
    gateLoading.value = false
  }
}

const entry = async () => {
  if (!plateNo.value) {
    ElMessage.warning('请先填车牌号')
    return
  }
  loading.value = true
  try {
    const data = await deviceEntryReport({ lotCode: lotCode.value, plateNo: plateNo.value, deviceCode: deviceCode.value })
    resultType.value = 'success'
    result.value = `入场成功｜车位 ${data.spaceNo || '—'}｜${data.entryTime}`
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
  if (!plateNo.value) {
    ElMessage.warning('请先填车牌号')
    return
  }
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

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.block {
  margin-bottom: 14px;
}

.sub {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
  margin-left: 8px;
}

/* 顶部统计条 */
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

.stat b.off {
  color: #94a3b8;
}

.stat-unit {
  font-size: 12px;
  color: #9ca3af;
}

/* 左侧表单 */
.gate-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.gate-form :deep(.el-select__selected-item) {
  font-size: 13px;
}

.opt-code {
  float: right;
  font-size: 11px;
  color: #94a3b8;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

.btn-row {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}

.btn-row .el-button {
  flex: 1;
  margin-left: 0;
  font-size: 13px;
  white-space: nowrap;
  padding: 8px 6px;
}

.result {
  margin-bottom: 14px;
}

.result-text {
  font-size: 13px;
  line-height: 1.7;
  word-break: break-all;
}

.tips {
  background: #f8fafc;
  border: 1px solid #eef2f6;
  border-radius: 8px;
  padding: 12px 14px;
}

.tips-title {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
  margin-bottom: 6px;
}

.tips-list {
  margin: 0;
  padding-left: 18px;
  font-size: 12px;
  color: #7c8798;
  line-height: 1.9;
}

/* 表格内元素 */
.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  color: #334155;
}

.plate {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  font-weight: 600;
  color: #0f172a;
}

.time {
  font-size: 12px;
  color: #64748b;
}

.dir {
  font-size: 12px;
  color: #475569;
  margin-right: 4px;
}

.dir.in {
  color: #0369a1;
}

.dir.out {
  color: #b45309;
}

.pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  line-height: 20px;
  padding: 0 8px;
  border-radius: 10px;
}

.pill .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.pill.on {
  color: #16a34a;
  background: #ecfdf5;
}

.pill.off {
  color: #94a3b8;
  background: #f1f5f9;
}

.pill.reject {
  color: #dc2626;
  background: #fef2f2;
}

.refresh {
  margin-left: auto;
  font-weight: 400;
  font-size: 12px;
}
</style>
