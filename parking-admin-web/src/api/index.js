import request from './request'

// 认证
export const login = (data) => request.post('/auth/login', data)
export const myProfile = () => request.get('/auth/profile')
export const updateMyProfile = (data) => request.put('/auth/profile', data)
export const changeMyPassword = (data) => request.post('/auth/password', data)

// 车场
export const lotList = () => request.get('/lot/list')
export const lotPage = (params) => request.get('/lot/page', { params })
export const lotDetail = (id) => request.get(`/lot/${id}`)
export const lotCreate = (data) => request.post('/lot', data)
export const lotUpdate = (data) => request.put('/lot', data)
export const lotDelete = (id) => request.delete(`/lot/${id}`)
export const spaceMap = (id) => request.get(`/lot/${id}/space-map`)
export const generateSpaces = (id, params) => request.post(`/lot/${id}/spaces/generate`, null, { params })

// 记录
export const onSiteList = (params) => request.get('/record/on-site', { params })
export const historyList = (params) => request.get('/record/history', { params })

// 订单
export const orderPage = (params) => request.get('/order/page', { params })
export const orderPay = (orderNo) => request.post(`/order/${orderNo}/pay`)
export const orderFreePass = (orderNo) => request.post(`/order/${orderNo}/free-pass`)

// 计费规则
export const getBilling = (lotId) => request.get(`/billing/${lotId}`)
export const saveBilling = (lotId, data) => request.put(`/billing/${lotId}`, data)

// 月卡
export const cardPage = (params) => request.get('/card/page', { params })
export const cardCreate = (data) => request.post('/card', data)
export const cardDisable = (id) => request.post(`/card/${id}/disable`)

// 无感支付
export const autopayPage = (params) => request.get('/autopay/page', { params })
export const autopaySign = (params) => request.post('/autopay/sign', null, { params })
export const autopayCancel = (plateNo) => request.post(`/autopay/${encodeURIComponent(plateNo)}/cancel`)

// 统计
export const overview = () => request.get('/stat/overview')
export const screenStat = (headers) => request.get('/stat/screen', { headers })
export const weather = (headers) => request.get('/stat/weather', { headers })

// 租户（多租户）
export const tenantPublicOptions = () => request.get('/tenant/public-options')
export const tenantCurrent = () => request.get('/tenant/current')
export const tenantOptions = () => request.get('/tenant/options')
export const tenantList = () => request.get('/tenant/list')
export const tenantCreate = (data) => request.post('/tenant', data)
export const tenantUpdate = (data) => request.put('/tenant', data)
export const tenantChangeStatus = (id, status) => request.post(`/tenant/${id}/status`, null, { params: { status } })
export const tenantDetail = (id) => request.get(`/tenant/${id}`)
export const tenantLoginTenant = (params) => request.get('/tenant/login-tenant', { params })
export const tenantAdminStatus = (id, status) =>
  request.post(`/tenant/${id}/admin/status`, null, { params: { status } })
export const tenantResetAdminPassword = (id, password) =>
  request.post(`/tenant/${id}/admin/password`, null, { params: { password } })

// 平台设置（超级管理员）
export const platformPublicConfig = () => request.get('/platform/public-config')
export const platformConfig = () => request.get('/platform/config')
export const platformSave = (data) => request.post('/platform/config', data)

// 账号管理（当前租户）
export const userPage = (params) => request.get('/user/page', { params })
export const userCreate = (data) => request.post('/user', data)
export const userUpdate = (data) => request.put('/user', data)
export const userResetPassword = (id, password) =>
  request.post(`/user/${id}/password`, null, { params: { password } })
export const userDelete = (id) => request.delete(`/user/${id}`)

// 手工出入场
export const manualEntry = (data) => request.post('/parking/entry', data)
export const manualExit = (data) => request.post('/parking/exit', data)

// 设备
export const deviceList = () => request.get('/device/list')
export const gateRecords = (limit = 20) => request.get('/device/gate-records', { params: { limit } })
export const deviceEntryReport = (data) => request.post('/device/entry/report', data)
export const deviceExitReport = (data) => request.post('/device/exit/report', data)
