import { tr } from '../i18n'
import axios from 'axios'
import router from '../router'

const http = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:7000', timeout: 12000 })
http.interceptors.request.use(config => {
  const token = localStorage.getItem('fixflow.token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
http.interceptors.response.use(response => {
  const body = response.data
  if (body && typeof body.code === 'number' && body.code !== 0) {
    const error = new Error(tr(body.message || 'The request could not be completed.'))
    error.code = body.code
    error.data = body.data
    throw error
  }
  return body?.data ?? body
}, error => {
  if (error.response?.status === 401) {
    localStorage.removeItem('fixflow.token')
    localStorage.removeItem('fixflow.user')
    if (router.currentRoute.value.name !== 'sign-in') router.push({ name: 'sign-in' })
  }
  error.message = tr(error.response?.data?.message || error.message || 'The service is unavailable. Try again.')
  return Promise.reject(error)
})
export default http
