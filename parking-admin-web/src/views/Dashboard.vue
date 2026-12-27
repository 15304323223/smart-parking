<template>
  <div>
    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">在场车辆</div>
        <div class="value" style="color:#2563eb">{{ stat.onSiteCount }}<span class="unit">辆</span></div>
      </div>
      <div class="stat-card">
        <div class="label">剩余车位</div>
        <div class="value" style="color:#22c55e">{{ stat.freeSpace }}<span class="unit">/ {{ stat.totalSpace }}</span></div>
      </div>
      <div class="stat-card">
        <div class="label">今日收入</div>
        <div class="value" style="color:#f59e0b">¥{{ stat.todayRevenue }}<span class="unit">元</span></div>
      </div>
      <div class="stat-card">
        <div class="label">待支付订单</div>
        <div class="value" style="color:#ef4444">{{ stat.unpaidOrderCount }}<span class="unit">笔</span></div>
      </div>
      <div class="stat-card">
        <div class="label">今日入场 / 出场</div>
        <div class="value">{{ stat.todayEntryCount }}<span class="unit">/ {{ stat.todayExitCount }}</span></div>
      </div>
      <div class="stat-card">
        <div class="label">车场数量</div>
        <div class="value">{{ stat.lotCount }}<span class="unit">个</span></div>
      </div>
    </div>

    <el-row :gutter="14" style="margin-top: 14px">
      <el-col :span="10">
        <div class="page-card">
          <div class="page-title">车位使用情况</div>
          <div class="usage">
            <div class="ring" :style="ringStyle">
              <div class="ring-inner">
                <div class="ring-num">{{ stat.freeSpace }}</div>
                <div class="ring-label">空闲车位</div>
              </div>
            </div>
            <div class="usage-legend">
              <div class="row"><i class="dot used"></i>已占用 <b>{{ usedSpace }}</b> 位</div>
              <div class="row"><i class="dot free"></i>空闲 <b>{{ stat.freeSpace || 0 }}</b> 位</div>
              <div class="row"><i class="dot total"></i>总车位 <b>{{ stat.totalSpace || 0 }}</b> 位</div>
              <div class="rate">占用率 <span>{{ usedRate }}%</span></div>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="14">
        <div class="page-card">
          <div class="page-title">
            <span>最近道闸记录</span>
            <el-button link type="primary" @click="loadAll">刷新</el-button>
          </div>
          <el-table :data="gates" size="small" height="280">
            <el-table-column prop="plateNo" label="车牌" width="110" />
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
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { overview, gateRecords } from '../api'

const stat = ref({ onSiteCount: 0, freeSpace: 0, totalSpace: 0, todayRevenue: 0, unpaidOrderCount: 0, todayEntryCount: 0, todayExitCount: 0, lotCount: 0 })
const gates = ref([])

const loadAll = async () => {
  stat.value = await overview()
  gates.value = await gateRecords(10)
}

const usedSpace = computed(() => Math.max((stat.value.totalSpace || 0) - (stat.value.freeSpace || 0), 0))
const usedRate = computed(() => {
  const total = stat.value.totalSpace || 0
  if (!total) return 0
  return Math.round((usedSpace.value / total) * 100)
})
const ringStyle = computed(() => ({
  background: `conic-gradient(#ef4444 0 ${usedRate.value}%, #22c55e ${usedRate.value}% 100%)`
}))

onMounted(() => {
  loadAll()
})
</script>

<style scoped>
.usage {
  display: flex;
  align-items: center;
  gap: 28px;
  height: 280px;
  padding: 0 10px;
}
.ring {
  position: relative;
  width: 168px;
  height: 168px;
  border-radius: 50%;
  flex: 0 0 auto;
}
.ring-inner {
  position: absolute;
  inset: 18px;
  border-radius: 50%;
  background: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
.ring-num {
  font-size: 34px;
  font-weight: 700;
  color: #22c55e;
  line-height: 1;
}
.ring-label {
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
}
.usage-legend {
  flex: 1;
  min-width: 0;
}
.usage-legend .row {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #475569;
  padding: 7px 0;
  border-bottom: 1px dashed #eef2f7;
}
.usage-legend .row b {
  margin-left: auto;
  color: #0f172a;
  font-size: 15px;
}
.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 8px;
}
.dot.used { background: #ef4444; }
.dot.free { background: #22c55e; }
.dot.total { background: #cbd5e1; }
.usage-legend .rate {
  margin-top: 14px;
  font-size: 13px;
  color: #64748b;
}
.usage-legend .rate span {
  color: #2563eb;
  font-size: 20px;
  font-weight: 700;
  margin-left: 6px;
}
</style>
