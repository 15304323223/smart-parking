<template>
  <div class="cockpit">
    <!-- 背景层：极光 + 网格 + 扫描线 -->
    <div class="bg-aurora"></div>
    <div class="bg-grid"></div>
    <div class="scanline"></div>

    <header class="head">
      <div class="head-left">
        <div class="hl-clock">{{ clock }}</div>
        <div class="hl-sub">
          <span class="hl-date">{{ dateText }}</span>
          <span v-if="weather" class="hl-wx">
            <i class="wx-ico">{{ weather.icon }}</i>
            <b>{{ weather.text }}</b>
            <span class="wx-temp">{{ weather.temperature }}°C</span>
            <span class="wx-range">{{ weather.tempMin }}° ~ {{ weather.tempMax }}°</span>
          </span>
          <span v-else class="hl-wx muted">天气获取中…</span>
        </div>
      </div>
      <h1 class="title">
        <span class="title-glow">{{ screenTitle }}</span>
        <span class="title-sub">实时余位指挥中心</span>
      </h1>
      <div class="head-side right">
        <span class="live" :class="{ on: connected }">
          <i class="dot"></i>{{ connected ? '实时推送' : '轮询模式' }}
        </span>
        <span class="head-label">SMART PARKING</span>
      </div>
    </header>

    <section class="kpis">
      <div v-for="k in kpis" :key="k.label" class="kpi" :class="k.theme">
        <div class="kpi-ico"><el-icon><component :is="k.icon" /></el-icon></div>
        <div class="kpi-body">
          <div class="kpi-label">{{ k.label }}</div>
          <div class="kpi-value">
            <span class="num">{{ k.value }}</span>
            <span v-if="k.unit" class="unit">{{ k.unit }}</span>
          </div>
        </div>
        <div class="kpi-bar"><i :style="{ width: k.percent + '%' }"></i></div>
      </div>
    </section>

    <section class="main">
      <!-- 左：各车场占用率 + 今日分时流量 -->
      <div class="panel">
        <span class="corner tl"></span><span class="corner tr"></span>
        <span class="corner bl"></span><span class="corner br"></span>
        <div class="panel-head">
          <span class="panel-title">车场占用率</span>
          <span class="panel-tag">{{ stat.lots.length }} LOTS</span>
        </div>

        <div class="lots">
          <div v-for="lot in stat.lots" :key="lot.lotId" class="lot">
            <div class="lot-ring" :style="{ '--deg': lot.usagePercent * 3.6 + 'deg' }">
              <span>{{ lot.usagePercent }}<i>%</i></span>
            </div>
            <div class="lot-info">
              <div class="lot-head">
                <span class="lot-name">{{ lot.lotName }}</span>
                <span class="lot-badge" :class="lot.status === '营业中' ? 'open' : 'closed'">
                  {{ lot.status }}
                </span>
              </div>
              <div class="lot-bar">
                <i class="fill" :style="{ width: lot.usagePercent + '%' }"></i>
                <i class="spark" :style="{ left: lot.usagePercent + '%' }"></i>
              </div>
              <div class="lot-meta">
                <span>已用 <b>{{ lot.used }}</b> / {{ lot.total }}</span>
                <span>空余 <b class="cyan">{{ lot.free }}</b></span>
              </div>
            </div>
          </div>
        </div>

        <div class="sub-head">
          <span class="sub-title">今日分时流量</span>
          <span class="sub-legend"><i class="d cyan"></i>入场 <i class="d purple"></i>出场</span>
        </div>
        <div ref="flowRef" class="flow"></div>
      </div>

      <!-- 中：余位总览仪表 -->
      <div class="panel center">
        <span class="corner tl"></span><span class="corner tr"></span>
        <span class="corner bl"></span><span class="corner br"></span>
        <div class="panel-head">
          <span class="panel-title">全场余位总览</span>
          <span class="panel-tag">RING · LIVE</span>
        </div>
        <div class="gauge-wrap">
          <div ref="gaugeRef" class="gauge"></div>
          <div class="gauge-center">
            <div class="gc-value">{{ stat.freeSpace }}</div>
            <div class="gc-label">剩余车位</div>
            <div class="gc-sub">总 {{ stat.totalSpace }} · 在场 {{ stat.onSiteCount }}</div>
          </div>
        </div>
        <div class="gauge-legend">
          <div><i class="lg free"></i>空余 {{ stat.freeSpace }}</div>
          <div><i class="lg used"></i>占用 {{ usedSpace }}</div>
        </div>
      </div>

      <!-- 右：实时动态 -->
      <div class="panel">
        <span class="corner tl"></span><span class="corner tr"></span>
        <span class="corner bl"></span><span class="corner br"></span>
        <div class="panel-head">
          <span class="panel-title">出入场实时动态</span>
          <span class="panel-tag">STREAM</span>
        </div>
        <ul class="events">
          <li v-for="(e, i) in stat.recentEvents" :key="e + i" :class="e.includes('出场') ? 'out' : 'in'">
            <span class="ev-dot"></span>
            <span class="ev-plate">{{ e.split(' ')[0] }}</span>
            <span class="ev-act">{{ e.includes('出场') ? '出场' : '入场' }}</span>
            <span class="ev-time">{{ e.split(' ').slice(2).join(' ') }}</span>
          </li>
          <li v-if="!stat.recentEvents.length" class="ev-empty">暂无出入场动态</li>
        </ul>
        <div class="rev">
          <div class="rev-label">今日收入</div>
          <div class="rev-value"><span class="cur">¥</span>{{ money(stat.todayRevenue) }}</div>
        </div>
      </div>
    </section>

    <footer class="foot">
      <span>数据时间 {{ stat.serverTime || '-' }}</span>
      <span class="foot-mid">出入场事件即时推送 · 每 3 秒全量广播</span>
      <span>{{ connected ? 'WebSocket /ws/parking 已连接' : '降级轮询 /api/stat/screen' }}</span>
    </footer>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { screenStat, weather as weatherApi } from '../api'

const stat = reactive({
  lots: [],
  onSiteCount: 0,
  totalSpace: 0,
  freeSpace: 0,
  todayEntryCount: 0,
  todayExitCount: 0,
  unpaidOrderCount: 0,
  todayRevenue: 0,
  recentEvents: [],
  serverTime: '',
  entryByHour: [],
  exitByHour: []
})

const connected = ref(false)
const clock = ref('')
const dateText = ref('')
const weather = ref(null)
const gaugeRef = ref(null)
const flowRef = ref(null)

let ws = null
let pollTimer = null
let reconnectTimer = null
let clockTimer = null
let weatherTimer = null
let chart = null
let flowChart = null
let observer = null

const money = (v) => Number(v || 0).toFixed(2)

// 标题跟租户走：单车场显示车场名，多车场显示数量
const screenTitle = computed(() => {
  if (!stat.lots || stat.lots.length === 0) return '智慧停车场'
  if (stat.lots.length === 1) return stat.lots[0].lotName
  return `${stat.lots.length} 个车场实时调度`
})
const usedSpace = computed(() => Math.max(0, stat.totalSpace - stat.freeSpace))
const usagePercent = computed(() =>
  stat.totalSpace ? Math.round((usedSpace.value * 100) / stat.totalSpace) : 0
)

const kpis = computed(() => [
  {
    label: '全场总车位',
    value: stat.totalSpace,
    unit: '个',
    icon: 'Grid',
    theme: 'c-blue',
    percent: 100
  },
  {
    label: '剩余车位',
    value: stat.freeSpace,
    unit: '个',
    icon: 'CircleCheck',
    theme: 'c-green',
    percent: stat.totalSpace ? (stat.freeSpace * 100) / stat.totalSpace : 0
  },
  {
    label: '在场车辆',
    value: stat.onSiteCount,
    unit: '辆',
    icon: 'Van',
    theme: 'c-cyan',
    percent: stat.totalSpace ? (stat.onSiteCount * 100) / stat.totalSpace : 0
  },
  {
    label: '今日入场',
    value: stat.todayEntryCount,
    unit: '次',
    icon: 'Download',
    theme: 'c-purple',
    percent: Math.min(100, stat.todayEntryCount * 10)
  },
  {
    label: '待缴费订单',
    value: stat.unpaidOrderCount,
    unit: '笔',
    icon: 'Tickets',
    theme: 'c-amber',
    percent: Math.min(100, stat.unpaidOrderCount * 20)
  },
  {
    label: '今日收入',
    value: money(stat.todayRevenue),
    unit: '元',
    icon: 'Money',
    theme: 'c-gold',
    percent: Math.min(100, Number(stat.todayRevenue || 0))
  }
])

const apply = (data) => {
  if (!data) return
  Object.assign(stat, data)
  stat.lots = data.lots || []
  stat.recentEvents = data.recentEvents || []
  renderGauge()
  renderFlow()
  // 车场列表渲染后容器高度会变，等 DOM 更新完再贴合一次
  nextTick(() => resize())
}

// ——— ECharts 双环仪表盘 ———
const renderGauge = () => {
  if (!chart) return
  const percent = stat.totalSpace ? Math.round((stat.freeSpace * 100) / stat.totalSpace) : 0
  chart.setOption({
    series: [
      {
        type: 'gauge',
        startAngle: 90,
        endAngle: -270,
        radius: '92%',
        center: ['50%', '52%'],
        pointer: { show: false },
        progress: {
          show: true,
          overlap: false,
          roundCap: true,
          clip: false,
          width: 18,
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 1, 1, [
              { offset: 0, color: '#22d3ee' },
              { offset: 0.5, color: '#34d399' },
              { offset: 1, color: '#a3e635' }
            ]),
            shadowColor: 'rgba(34, 211, 238, 0.65)',
            shadowBlur: 22
          }
        },
        axisLine: {
          lineStyle: { width: 18, color: [[1, 'rgba(148, 163, 184, 0.14)']] }
        },
        splitLine: { show: false },
        axisTick: { show: false },
        axisLabel: { show: false },
        anchor: { show: false },
        title: { show: false },
        detail: { show: false },
        data: [{ value: percent }]
      },
      {
        type: 'gauge',
        startAngle: 90,
        endAngle: -270,
        radius: '74%',
        center: ['50%', '52%'],
        pointer: { show: false },
        progress: {
          show: true,
          overlap: false,
          roundCap: true,
          clip: false,
          width: 4,
          itemStyle: { color: 'rgba(56, 189, 248, 0.55)' }
        },
        axisLine: { lineStyle: { width: 4, color: [[1, 'rgba(56, 189, 248, 0.12)']] } },
        splitLine: { show: false },
        axisTick: { show: false },
        axisLabel: { show: false },
        anchor: { show: false },
        title: { show: false },
        detail: { show: false },
        data: [{ value: percent }]
      }
    ]
  })
}

const initGauge = () => {
  if (!gaugeRef.value) return
  chart = echarts.init(gaugeRef.value)
  renderGauge()
}

let resizeTimer = null
const resize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => {
    if (chart) chart.resize()
    if (flowChart) flowChart.resize()
  }, 60)
}

// ——— 分时流量面积图 ———
const HOURS = Array.from({ length: 24 }, (_, i) => `${i}`)

const areaGradient = (from, to) =>
  new echarts.graphic.LinearGradient(0, 0, 0, 1, [
    { offset: 0, color: from },
    { offset: 1, color: to }
  ])

const renderFlow = () => {
  if (!flowChart) return
  const entry = stat.entryByHour && stat.entryByHour.length === 24 ? stat.entryByHour : new Array(24).fill(0)
  const exit = stat.exitByHour && stat.exitByHour.length === 24 ? stat.exitByHour : new Array(24).fill(0)
  flowChart.setOption({
    grid: { left: 4, right: 10, top: 22, bottom: 2, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(6, 16, 30, 0.92)',
      borderColor: 'rgba(56, 189, 248, 0.35)',
      textStyle: { color: '#cbd5e1', fontSize: 12 }
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: HOURS,
      axisLine: { lineStyle: { color: 'rgba(148, 163, 184, 0.22)' } },
      axisTick: { show: false },
      axisLabel: { color: '#64748b', fontSize: 10, interval: 3, formatter: '{value}时' }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: 'rgba(148, 163, 184, 0.08)' } },
      axisLabel: { color: '#64748b', fontSize: 10 }
    },
    series: [
      {
        name: '入场',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        showSymbol: false,
        lineStyle: { width: 2, color: '#22d3ee', shadowColor: 'rgba(34,211,238,.8)', shadowBlur: 12 },
        itemStyle: { color: '#22d3ee' },
        areaStyle: { color: areaGradient('rgba(34, 211, 238, 0.42)', 'rgba(34, 211, 238, 0.02)') },
        data: entry
      },
      {
        name: '出场',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        showSymbol: false,
        lineStyle: { width: 2, color: '#a78bfa', shadowColor: 'rgba(167,139,250,.8)', shadowBlur: 12 },
        itemStyle: { color: '#a78bfa' },
        areaStyle: { color: areaGradient('rgba(167, 139, 250, 0.36)', 'rgba(167, 139, 250, 0.02)') },
        data: exit
      }
    ]
  })
}

const initFlow = () => {
  if (!flowRef.value) return
  flowChart = echarts.init(flowRef.value)
  renderFlow()
}

// ——— 多租户：URL 上的 tenantId > 后台切好的租户 > 默认租户 1 ———
const tenantId = (() => {
  const hash = window.location.hash || ''
  const qs = hash.includes('?') ? hash.slice(hash.indexOf('?') + 1) : ''
  const fromUrl = new URLSearchParams(qs).get('tenantId')
  return fromUrl || localStorage.getItem('parking_tenant') || '1'
})()
const tenantHeaders = { 'X-Tenant-Id': tenantId }

// ——— WebSocket ———
const wsUrl = () => {
  const proto = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${proto}://${window.location.host}/ws/parking?tenantId=${tenantId}`
}

const connect = () => {
  try {
    ws = new WebSocket(wsUrl())
  } catch (e) {
    fallbackPolling()
    return
  }
  ws.onopen = () => {
    connected.value = true
    stopPolling()
  }
  ws.onmessage = (event) => {
    try {
      const msg = JSON.parse(event.data)
      if (msg.type === 'screen') apply(msg.data)
    } catch (e) {
      /* 忽略非法帧 */
    }
  }
  ws.onclose = () => {
    connected.value = false
    fallbackPolling()
    reconnectTimer = setTimeout(connect, 5000)
  }
  ws.onerror = () => {
    connected.value = false
  }
}

const fallbackPolling = () => {
  if (pollTimer) return
  const load = () => screenStat(tenantHeaders).then(apply).catch(() => {})
  load()
  pollTimer = setInterval(load, 5000)
}

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

watch(usagePercent, renderGauge)

onMounted(() => {
  const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const tick = () => {
    const now = new Date()
    clock.value = now.toLocaleTimeString('zh-CN', { hour12: false })
    dateText.value = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${WEEK[now.getDay()]}`
  }
  tick()
  clockTimer = setInterval(tick, 1000)

  // 天气：进页面拉一次，之后每 10 分钟刷新（后端有缓存，10 分钟更新一次第三方数据）
  const loadWeather = () => weatherApi(tenantHeaders).then((data) => { weather.value = data }).catch(() => {})
  loadWeather()
  weatherTimer = setInterval(loadWeather, 600000)

  initGauge()
  initFlow()
  window.addEventListener('resize', resize)
  // 面板高度会随车场数量/数据到达变化，用 ResizeObserver 保证图表始终贴满容器
  if (typeof ResizeObserver !== 'undefined') {
    observer = new ResizeObserver(() => resize())
    if (gaugeRef.value) observer.observe(gaugeRef.value)
    if (flowRef.value) observer.observe(flowRef.value)
  }
  screenStat(tenantHeaders).then(apply).catch(() => {})
  connect()
})

onBeforeUnmount(() => {
  clearTimeout(reconnectTimer)
  clearInterval(clockTimer)
  clearInterval(weatherTimer)
  stopPolling()
  window.removeEventListener('resize', resize)
  clearTimeout(resizeTimer)
  if (observer) {
    observer.disconnect()
    observer = null
  }
  if (ws) {
    ws.onclose = null
    ws.close()
  }
  if (chart) {
    chart.dispose()
    chart = null
  }
  if (flowChart) {
    flowChart.dispose()
    flowChart = null
  }
})
</script>

<style scoped>
.cockpit {
  position: relative;
  height: 100vh;
  overflow: hidden;
  padding: 14px 20px 10px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: #030a16;
  color: #dbeafe;
  font-family: 'PingFang SC', 'Microsoft YaHei', system-ui, sans-serif;
}

/* ===== 背景 ===== */
.bg-aurora {
  position: absolute;
  inset: -20%;
  background:
    radial-gradient(circle at 18% 8%, rgba(34, 211, 238, 0.22), transparent 42%),
    radial-gradient(circle at 82% 12%, rgba(139, 92, 246, 0.22), transparent 40%),
    radial-gradient(circle at 50% 108%, rgba(16, 185, 129, 0.18), transparent 45%);
  filter: blur(6px);
  animation: breathe 9s ease-in-out infinite alternate;
  pointer-events: none;
}

@keyframes breathe {
  from {
    transform: scale(1);
    opacity: 0.85;
  }
  to {
    transform: scale(1.06) translate3d(0, -1.5%, 0);
    opacity: 1;
  }
}

.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(56, 189, 248, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(56, 189, 248, 0.07) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(circle at 50% 40%, #000 35%, transparent 78%);
  -webkit-mask-image: radial-gradient(circle at 50% 40%, #000 35%, transparent 78%);
  pointer-events: none;
}

.scanline {
  position: absolute;
  left: 0;
  right: 0;
  height: 180px;
  background: linear-gradient(
    180deg,
    transparent,
    rgba(56, 189, 248, 0.07) 45%,
    rgba(56, 189, 248, 0.16) 50%,
    rgba(56, 189, 248, 0.07) 55%,
    transparent
  );
  animation: scan 7s linear infinite;
  pointer-events: none;
}

@keyframes scan {
  from {
    transform: translateY(-200px);
  }
  to {
    transform: translateY(105vh);
  }
}

/* ===== 头部 ===== */
.head {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 6px 6px 12px;
  border-bottom: 1px solid rgba(56, 189, 248, 0.22);
}

.head-side {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #64748b;
  letter-spacing: 1px;
  flex: 0 0 auto;
}

.head-left {
  display: flex;
  flex-direction: column;
  gap: 3px;
  flex: 0 0 auto;
}

.hl-clock {
  font-family: Menlo, monospace;
  font-size: clamp(18px, 1.7vw, 26px);
  font-weight: 700;
  letter-spacing: 1px;
  color: #e0f2fe;
  text-shadow: 0 0 18px rgba(34, 211, 238, 0.55);
  line-height: 1.1;
}

.hl-sub {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #94a3b8;
  white-space: nowrap;
}

.hl-date {
  letter-spacing: 0.5px;
}

.hl-wx {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(56, 189, 248, 0.08);
  border: 1px solid rgba(56, 189, 248, 0.22);
  color: #bae6fd;
  font-size: 12px;
}

.hl-wx.muted {
  color: #64748b;
  border-color: rgba(148, 163, 184, 0.2);
  background: transparent;
}

.hl-wx b {
  font-weight: 600;
  color: #e0f2fe;
}

.wx-ico {
  font-size: 14px;
  font-style: normal;
  line-height: 1;
}

.wx-temp {
  font-family: Menlo, monospace;
  font-weight: 700;
  color: #67e8f9;
}

.wx-range {
  color: #7c8ba1;
  font-family: Menlo, monospace;
  font-size: 11px;
}

.head-label {
  font-family: Menlo, monospace;
}

.tick {
  width: 26px;
  height: 2px;
  background: linear-gradient(90deg, #22d3ee, transparent);
}

.title {
  margin: 0;
  text-align: center;
  line-height: 1.2;
}

.title-glow {
  display: block;
  font-size: clamp(18px, 2.1vw, 34px);
  font-weight: 800;
  letter-spacing: 3px;
  background: linear-gradient(92deg, #67e8f9, #a5b4fc 45%, #f0abfc);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  filter: drop-shadow(0 0 16px rgba(56, 189, 248, 0.45));
}

.title-sub {
  display: block;
  margin-top: 4px;
  font-size: clamp(10px, 0.85vw, 13px);
  letter-spacing: 6px;
  color: #7dd3fc;
  opacity: 0.75;
}

.live {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  color: #fbbf24;
  border: 1px solid rgba(251, 191, 36, 0.35);
  background: rgba(251, 191, 36, 0.08);
}

.live.on {
  color: #4ade80;
  border-color: rgba(74, 222, 128, 0.4);
  background: rgba(74, 222, 128, 0.1);
}

.live .dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
  box-shadow: 0 0 8px currentColor;
  animation: pulse 1.6s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.35; transform: scale(0.72); }
}



/* ===== KPI ===== */
.kpis {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 10px;
}

.kpi {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px 16px;
  border-radius: 12px;
  background: linear-gradient(155deg, rgba(23, 42, 74, 0.85), rgba(8, 17, 32, 0.92));
  border: 1px solid rgba(56, 189, 248, 0.16);
  overflow: hidden;
}

.kpi::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 100% 0%, currentColor, transparent 60%);
  opacity: 0.1;
  pointer-events: none;
}

.kpi-ico {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-size: 17px;
  color: currentColor;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  flex: 0 0 auto;
}

.kpi-body {
  min-width: 0;
}

.kpi-label {
  font-size: 11.5px;
  color: #94a3b8;
  letter-spacing: 0.5px;
  white-space: nowrap;
}

.kpi-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-top: 2px;
}

.num {
  font-family: Menlo, monospace;
  font-size: clamp(19px, 1.7vw, 28px);
  font-weight: 700;
  line-height: 1.1;
  color: currentColor;
  text-shadow: 0 0 18px currentColor;
}

.unit {
  font-size: 11px;
  color: #64748b;
}

.kpi-bar {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 3px;
  background: rgba(148, 163, 184, 0.12);
}

.kpi-bar i {
  display: block;
  height: 100%;
  border-radius: 0 3px 3px 0;
  background: currentColor;
  box-shadow: 0 0 12px currentColor;
  transition: width 0.8s cubic-bezier(0.22, 1, 0.36, 1);
}

.c-blue { color: #60a5fa; }
.c-green { color: #4ade80; }
.c-cyan { color: #22d3ee; }
.c-purple { color: #a78bfa; }
.c-amber { color: #fbbf24; }
.c-gold { color: #fcd34d; }

/* ===== 主区域 ===== */
.main {
  position: relative;
  z-index: 2;
  flex: 1;
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr) minmax(0, 1.05fr);
  gap: 12px;
  min-height: 0;
}

.panel {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 14px 16px 16px;
  border-radius: 14px;
  background: linear-gradient(160deg, rgba(16, 32, 56, 0.82), rgba(6, 14, 27, 0.94));
  border: 1px solid rgba(56, 189, 248, 0.16);
  box-shadow: inset 0 1px 0 rgba(148, 163, 184, 0.1), 0 10px 30px rgba(2, 6, 16, 0.45);
  overflow: hidden;
  min-height: 0;
}

.panel::before {
  content: '';
  position: absolute;
  top: 0;
  left: 12%;
  right: 12%;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(56, 189, 248, 0.75), transparent);
}

.corner {
  position: absolute;
  width: 12px;
  height: 12px;
  border: 2px solid rgba(56, 189, 248, 0.6);
  pointer-events: none;
}

.corner.tl { top: 6px; left: 6px; border-right: none; border-bottom: none; }
.corner.tr { top: 6px; right: 6px; border-left: none; border-bottom: none; }
.corner.bl { bottom: 6px; left: 6px; border-right: none; border-top: none; }
.corner.br { bottom: 6px; right: 6px; border-left: none; border-top: none; }

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  flex: 0 0 auto;
}

.panel-title {
  position: relative;
  padding-left: 12px;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #e0f2fe;
}

.panel-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 2px;
  bottom: 2px;
  width: 3px;
  border-radius: 2px;
  background: linear-gradient(180deg, #22d3ee, #6366f1);
  box-shadow: 0 0 10px rgba(34, 211, 238, 0.8);
}

.panel-tag {
  font-family: Menlo, monospace;
  font-size: 11px;
  color: #0ea5e9;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.1);
  border: 1px solid rgba(14, 165, 233, 0.25);
}

/* 车场列表 */
.lots {
  flex: 0 1 auto;
  overflow-y: auto;
  min-height: 0;
}

.lot {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  background: linear-gradient(100deg, rgba(30, 58, 95, 0.42), rgba(10, 20, 36, 0.2));
  border: 1px solid rgba(56, 189, 248, 0.12);
}

.lot + .lot {
  margin-top: 10px;
}

.lot-ring {
  position: relative;
  width: 62px;
  height: 62px;
  flex: 0 0 auto;
  border-radius: 50%;
  background: conic-gradient(from -90deg, #22d3ee 0 var(--deg), rgba(148, 163, 184, 0.14) var(--deg) 360deg);
  display: grid;
  place-items: center;
  filter: drop-shadow(0 0 12px rgba(34, 211, 238, 0.45));
  transition: background 0.8s ease;
}

.lot-ring::after {
  content: '';
  position: absolute;
  inset: 7px;
  border-radius: 50%;
  background: #0a1729;
}

.lot-ring span {
  position: relative;
  z-index: 1;
  font-family: Menlo, monospace;
  font-size: 17px;
  font-weight: 700;
  color: #e0f2fe;
}

.lot-ring span i {
  font-size: 9px;
  font-style: normal;
  color: #7dd3fc;
}

.lot-info {
  flex: 1;
  min-width: 0;
}

.lot-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.lot-name {
  font-size: 13.5px;
  font-weight: 600;
  color: #e2e8f0;
}

.lot-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
}

.lot-badge.open {
  color: #4ade80;
  background: rgba(74, 222, 128, 0.12);
  border: 1px solid rgba(74, 222, 128, 0.28);
}

.lot-badge.closed {
  color: #f87171;
  background: rgba(248, 113, 113, 0.12);
  border: 1px solid rgba(248, 113, 113, 0.28);
}

.lot-bar {
  position: relative;
  height: 10px;
  border-radius: 999px;
  background: rgba(148, 163, 184, 0.14);
}

.lot-bar .fill {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #22d3ee, #34d399 55%, #fbbf24);
  box-shadow: 0 0 14px rgba(52, 211, 153, 0.55);
  transition: width 0.8s cubic-bezier(0.22, 1, 0.36, 1);
}

.lot-bar .spark {
  position: absolute;
  top: 50%;
  width: 6px;
  height: 6px;
  margin-left: -3px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 0 10px #fff, 0 0 20px #22d3ee;
  transform: translateY(-50%);
  transition: left 0.8s cubic-bezier(0.22, 1, 0.36, 1);
}

.lot-meta {
  display: flex;
  justify-content: space-between;
  margin-top: 6px;
  font-size: 11.5px;
  color: #7c8ba1;
}

.lot-meta b {
  color: #cbd5e1;
  font-family: Menlo, monospace;
}

.lot-meta b.cyan { color: #22d3ee; }
.lot-meta b.amber { color: #fbbf24; }

.sub-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed rgba(148, 163, 184, 0.18);
  flex: 0 0 auto;
}

.sub-title {
  font-size: 12.5px;
  font-weight: 600;
  color: #cbd5e1;
  letter-spacing: 0.5px;
}

.sub-legend {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: #7c8ba1;
}

.sub-legend .d {
  width: 8px;
  height: 8px;
  border-radius: 2px;
  display: inline-block;
  margin-left: 6px;
}

.sub-legend .d.cyan { background: #22d3ee; box-shadow: 0 0 8px #22d3ee; }
.sub-legend .d.purple { background: #a78bfa; box-shadow: 0 0 8px #a78bfa; }

.flow {
  flex: 1 1 140px;
  min-height: 130px;
  margin-top: 8px;
}

/* 中间仪表 */
.gauge-wrap {
  position: relative;
  flex: 1;
  min-height: 180px;
}

.gauge {
  position: absolute;
  inset: 0;
}

.gauge-center {
  position: absolute;
  left: 0;
  right: 0;
  top: 50%;
  transform: translateY(-46%);
  text-align: center;
  pointer-events: none;
}

.gc-value {
  font-family: Menlo, monospace;
  font-size: clamp(38px, 4.6vw, 74px);
  font-weight: 800;
  line-height: 1;
  color: #e0f2fe;
  text-shadow: 0 0 26px rgba(34, 211, 238, 0.85), 0 0 60px rgba(34, 211, 238, 0.35);
}

.gc-label {
  margin-top: 4px;
  font-size: clamp(11px, 1vw, 14px);
  letter-spacing: 4px;
  color: #67e8f9;
}

.gc-sub {
  margin-top: 6px;
  font-size: 11.5px;
  color: #7c8ba1;
  font-family: Menlo, monospace;
}

.gauge-legend {
  display: flex;
  justify-content: center;
  gap: 22px;
  padding-top: 10px;
  font-size: 12px;
  color: #94a3b8;
  flex: 0 0 auto;
}

.gauge-legend .lg {
  display: inline-block;
  width: 9px;
  height: 9px;
  border-radius: 3px;
  margin-right: 6px;
}

.lg.free { background: #34d399; box-shadow: 0 0 10px #34d399; }
.lg.used { background: rgba(148, 163, 184, 0.5); }

/* 事件流 */
.events {
  list-style: none;
  padding: 0;
  margin: 0;
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  min-height: 0;
  mask-image: linear-gradient(180deg, #000 88%, transparent 100%);
  -webkit-mask-image: linear-gradient(180deg, #000 88%, transparent 100%);
}

.events li {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 11px 12px;
  margin-bottom: 8px;
  border-radius: 9px;
  font-size: 13px;
  min-width: 0;
  background: linear-gradient(90deg, rgba(30, 58, 95, 0.5), rgba(12, 24, 41, 0.25));
  border-left: 2px solid transparent;
  transition: box-shadow 0.4s ease;
}

/* 只让最新一条做呼吸高亮，避免入场动画在后台标签页被冻结导致整列表不可见 */
.events li:first-child {
  animation: freshGlow 2.4s ease-in-out infinite;
}

@keyframes freshGlow {
  0%, 100% {
    box-shadow: inset 0 0 0 1px rgba(34, 211, 238, 0.12);
  }
  50% {
    box-shadow: inset 0 0 0 1px rgba(34, 211, 238, 0.42), 0 0 16px rgba(34, 211, 238, 0.18);
  }
}

.events li.in {
  border-left-color: #22d3ee;
}

.events li.out {
  border-left-color: #a78bfa;
}

.ev-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex: 0 0 auto;
}

.in .ev-dot { background: #22d3ee; box-shadow: 0 0 10px #22d3ee; }
.out .ev-dot { background: #a78bfa; box-shadow: 0 0 10px #a78bfa; }

.ev-plate {
  font-family: Menlo, monospace;
  font-weight: 700;
  color: #e2e8f0;
  letter-spacing: 0.5px;
}

.ev-act {
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 999px;
  color: #a5f3fc;
  background: rgba(34, 211, 238, 0.12);
}

.out .ev-act {
  color: #ddd6fe;
  background: rgba(167, 139, 250, 0.14);
}

.ev-time {
  margin-left: auto;
  font-family: Menlo, monospace;
  font-size: 11.5px;
  color: #7c8ba1;
}

.ev-empty {
  justify-content: center;
  color: #64748b;
  background: transparent;
  border-left-color: transparent;
}

.rev {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  background: linear-gradient(100deg, rgba(251, 191, 36, 0.14), rgba(251, 146, 60, 0.04));
  border: 1px solid rgba(251, 191, 36, 0.28);
  flex: 0 0 auto;
}

.rev-label {
  font-size: 12px;
  color: #fcd34d;
  letter-spacing: 1px;
}

.rev-value {
  font-family: Menlo, monospace;
  font-size: clamp(20px, 1.8vw, 30px);
  font-weight: 800;
  color: #fbbf24;
  text-shadow: 0 0 20px rgba(251, 191, 36, 0.65);
}

.rev-value .cur {
  font-size: 0.6em;
  margin-right: 2px;
}

/* 底部 */
.foot {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 8px 2px;
  font-family: Menlo, monospace;
  font-size: 11px;
  color: #475569;
  border-top: 1px solid rgba(56, 189, 248, 0.12);
}

.foot-mid {
  color: #0ea5e9;
  opacity: 0.7;
}

/* 窄屏兜底 */
@media (max-width: 1080px) {
  .kpis {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .main {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }

  .panel {
    min-height: 260px;
  }

  .gauge-wrap {
    min-height: 220px;
  }

  .head-label,
  .wx-range {
    display: none;
  }
}
</style>
