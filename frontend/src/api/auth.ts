import axios from 'axios'
import type { useUserStore } from '../stores/user'

export const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
})

export function setupAuthInterceptors(userStore: ReturnType<typeof useUserStore>) {
  api.interceptors.request.use((config) => {
    if (userStore.token) {
      config.headers.satoken = userStore.token
    }
    return config
  })

  api.interceptors.response.use(
    (response) => response,
    (error) => {
      if (error.response?.status === 401) {
        userStore.clearUser()
        window.location.href = '/login'
      }
      return Promise.reject(error)
    }
  )
}

export const sendEmailCode = (data: any) => api.post('/captcha/email/send', data)
export const getSliderCaptcha = () => api.get('/captcha/slider')
export const verifySlider = (data: any) => api.post('/captcha/slider/verify', data)
export const register = (data: any) => api.post('/auth/register', data)
export const login = (data: any) => api.post('/auth/login', data)
export const getUserInfo = () => api.get('/auth/info')
export const logoutApi = () => api.post('/auth/logout')

export default api
