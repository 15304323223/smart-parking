const app = getApp()

function request(method, url, data) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.baseUrl + url,
      method,
      data,
      header: {
        'content-type': 'application/json',
        'Authorization': wx.getStorageSync('miniToken') || '',
        // 多租户：车主端所有请求都带租户，后端据此只处理该租户的车场/订单
        'X-Tenant-Id': String(app.globalData.tenantId || 1)
      },
      success(res) {
        const body = res.data
        if (body && body.code === 200) {
          resolve(body.data)
        } else {
          wx.showToast({ title: (body && body.msg) || '请求失败', icon: 'none' })
          reject(new Error((body && body.msg) || '请求失败'))
        }
      },
      fail(err) {
        wx.showToast({ title: '网络异常，请检查后端地址', icon: 'none' })
        reject(err)
      }
    })
  })
}

module.exports = {
  get: (url, data) => request('GET', url, data),
  post: (url, data) => request('POST', url, data)
}
