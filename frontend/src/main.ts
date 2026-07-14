import { createApp } from 'vue'
import { createPinia } from 'pinia'
import piniaPluginPersistedstate from 'pinia-plugin-persistedstate'
import './style.css'
import App from './App.vue'
import Antd from 'ant-design-vue'
import router from './router'
import { setupAuthInterceptors } from './api/auth'
import { useUserStore } from './stores/user'

const pinia = createPinia()
pinia.use(piniaPluginPersistedstate)

const app = createApp(App)
app.use(pinia)
app.use(router).use(Antd).mount('#app')

setupAuthInterceptors(useUserStore())
