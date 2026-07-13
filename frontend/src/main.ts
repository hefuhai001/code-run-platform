import { createApp } from 'vue'
import { createPinia } from 'pinia'
import './style.css'
import App from './App.vue'
import Antd from 'ant-design-vue'
import router from './router'

createApp(App).use(createPinia()).use(router).use(Antd).mount('#app')
