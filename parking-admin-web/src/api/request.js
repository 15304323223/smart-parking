import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('parking_token')
  if (token) {
    config.headers.Authorization = token
  }
  // 多租户：普通租户管理员后端只认 token 里的租户，这个头主要给平台运营切换租户用
  const tenantId = localStorage.getItem('parking_tenant')
  if (tenantId && !config.headers['X-Tenant-Id']) {
    config.headers['X-Tenant-Id'] = tenantId
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 200) {
      return body.data
    }
    if (body && body.code === 401) {
      ElMessage.error(body.msg || '登录已失效')
      localStorage.removeItem('parking_token')
      router.push('/login')
      return Promise.reject(new Error(body.msg))
    }
    ElMessage.error((body && body.msg) || '请求失败')
    return Promise.reject(new Error((body && body.msg) || '请求失败'))
  },
  (error) => {
    ElMessage.error(error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default request
