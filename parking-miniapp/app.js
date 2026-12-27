App({
  globalData: {
    plateNo: '',
    baseUrl: 'http://127.0.0.1:8080',
    // 多租户：当前小程序属于哪个租户（1=T001 虹桥、2=T002 浦东机场、3=T003 徐家汇）
    tenantId: 1
  },
  onLaunch() {
    const plateNo = wx.getStorageSync('plateNo')
    if (plateNo) {
      this.globalData.plateNo = plateNo
    }
    const tenantId = wx.getStorageSync('tenantId')
    if (tenantId) {
      this.globalData.tenantId = tenantId
    }
  }
})
