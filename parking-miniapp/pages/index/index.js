const http = require('../../utils/request')

Page({
  data: {
    plateNo: '',
    info: null,
    loading: false,
    durationText: '',
    card: null,
    cardValid: false,
    autoPay: false
  },

  onShow() {
    const plateNo = wx.getStorageSync('plateNo') || ''
    this.setData({ plateNo })
    if (plateNo) {
      this.loadInfo(plateNo)
      this.loadCard(plateNo)
    }
  },

  onPlateInput(e) {
    this.setData({ plateNo: e.detail.value })
  },

  // 绑定车牌并登录
  bindPlate() {
    const plateNo = (this.data.plateNo || '').trim().toUpperCase()
    if (plateNo.length < 6) {
      wx.showToast({ title: '请输入完整车牌', icon: 'none' })
      return
    }
    http.post('/api/mini/login', { plateNo }).then((data) => {
      wx.setStorageSync('plateNo', plateNo)
      wx.setStorageSync('miniToken', data.token)
      getApp().globalData.plateNo = plateNo
      wx.showToast({ title: '绑定成功' })
      this.loadInfo(plateNo)
      this.loadCard(plateNo)
    })
  },

  loadInfo(plateNo) {
    this.setData({ loading: true })
    http.get('/api/mini/info', { plateNo })
      .then((info) => {
        this.setData({
          info,
          durationText: this.formatMinutes(info.durationMinutes || 0),
          autoPay: !!info.autoPay
        })
      })
      .finally(() => this.setData({ loading: false }))
  },

  // 月卡信息
  loadCard(plateNo) {
    http.get('/api/mini/card', { plateNo }).then((card) => {
      const today = this.today()
      const valid = !!(card && card.status === 1 && card.startDate <= today && card.endDate >= today)
      this.setData({ card, cardValid: valid })
    })
  },

  today() {
    const d = new Date()
    const m = `${d.getMonth() + 1}`.padStart(2, '0')
    const day = `${d.getDate()}`.padStart(2, '0')
    return `${d.getFullYear()}-${m}-${day}`
  },

  // 模拟支付后办理 / 续费月卡
  buyCard() {
    const plateNo = this.data.plateNo
    if (!plateNo) {
      wx.showToast({ title: '请先绑定车牌', icon: 'none' })
      return
    }
    wx.showModal({
      title: '办理月卡',
      content: '模拟支付 ¥300，办理 1 个月月卡，有效期内在该车场出场免费。',
      success: (res) => {
        if (!res.confirm) return
        http.post(`/api/mini/card/buy?plateNo=${encodeURIComponent(plateNo)}&months=1`).then((card) => {
          wx.showToast({ title: `办理成功，到期 ${card.endDate}`, icon: 'none' })
          this.loadCard(plateNo)
          this.loadInfo(plateNo)
        })
      }
    })
  },

  // 无感支付开关
  toggleAutoPay(e) {
    const on = e.detail.value
    const plateNo = this.data.plateNo
    wx.showModal({
      title: on ? '开通无感支付' : '关闭无感支付',
      content: on ? '签约后出场自动扣款并直接开闸，无需扫码。' : '关闭后出场需手动缴费才能放行。',
      success: (res) => {
        if (!res.confirm) {
          this.setData({ autoPay: !on })
          return
        }
        const url = on
          ? `/api/mini/autopay/sign?plateNo=${encodeURIComponent(plateNo)}`
          : `/api/mini/autopay/cancel?plateNo=${encodeURIComponent(plateNo)}`
        http.post(url).then(() => {
          wx.showToast({ title: on ? '已开通无感支付' : '已关闭无感支付' })
          this.setData({ autoPay: on })
        }).catch(() => this.setData({ autoPay: !on }))
      }
    })
  },

  formatMinutes(minutes) {
    const d = Math.floor(minutes / 1440)
    const h = Math.floor((minutes % 1440) / 60)
    const m = minutes % 60
    if (d > 0) return `${d} 天 ${h} 小时`
    if (h > 0) return `${h} 小时 ${m} 分`
    return `${m} 分钟`
  },

  goPay() {
    const { info } = this.data
    if (!info || !info.orderNo) {
      wx.showToast({ title: '暂无待支付订单', icon: 'none' })
      return
    }
    wx.showModal({
      title: '确认支付',
      content: `需支付 ¥${info.needPayAmount}，支付后闸机自动放行`,
      success: (res) => {
        if (!res.confirm) return
        http.post(`/api/mini/pay?orderNo=${info.orderNo}`).then(() => {
          wx.showToast({ title: '支付成功，闸机已开' })
          this.loadInfo(this.data.plateNo)
        })
      }
    })
  },

  goRecord() {
    wx.navigateTo({ url: '/pages/record/record' })
  }
})
