const http = require('../../utils/request')

Page({
  data: {
    plateNo: '',
    orders: []
  },

  onShow() {
    const plateNo = wx.getStorageSync('plateNo') || ''
    this.setData({ plateNo })
    if (plateNo) {
      this.loadOrders(plateNo)
    }
  },

  loadOrders(plateNo) {
    http.get('/api/mini/orders', { plateNo }).then((orders) => {
      const mapped = (orders || []).map((o) => ({
        ...o,
        statusText: this.statusText(o.status)
      }))
      this.setData({ orders: mapped })
    })
  },

  statusText(status) {
    return { 0: '待支付', 1: '已支付', 2: '已关闭', 3: '已退款' }[status] || '-'
  },

  pay(e) {
    const { orderno } = e.currentTarget.dataset
    wx.showModal({
      title: '确认支付',
      content: '支付成功后闸机自动放行',
      success: (res) => {
        if (!res.confirm) return
        http.post(`/api/mini/pay?orderNo=${orderno}`).then(() => {
          wx.showToast({ title: '支付成功' })
          this.loadOrders(this.data.plateNo)
        })
      }
    })
  }
})
