import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.satoken = token
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export const sendEmailCode = (data: any) => api.post('/captcha/email/send', data)
export const getSliderCaptcha = () => api.get('/captcha/slider')
export const verifySlider = (data: any) => api.post('/captcha/slider/verify', data)
export const register = (data: any) => api.post('/auth/register', data)
export const login = (data: any) => api.post('/auth/login', data)
export const getUserInfo = () => api.get('/auth/info')
export const logoutApi = () => api.post('/auth/logout')

export default api
