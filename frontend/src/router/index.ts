import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'
import AppLayout from '../components/AppLayout.vue'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'
import Home from '../views/Home.vue'
import Questions from '../views/Questions.vue'
import QuestionDetail from '../views/QuestionDetail.vue'
import Submissions from '../views/Submissions.vue'

const routes = [
  {
    path: '/',
    component: AppLayout,
    redirect: '/home',
    children: [
      { path: 'home', name: 'Home', component: Home },
      { path: 'questions', name: 'Questions', component: Questions },
      { path: 'question/:id', name: 'QuestionDetail', component: QuestionDetail },
      { path: 'submissions', name: 'Submissions', component: Submissions },
    ],
  },
  { path: '/login', name: 'Login', component: Login, meta: { public: true } },
  { path: '/register', name: 'Register', component: Register, meta: { public: true } },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const userStore = useUserStore()
  const isPublic = to.meta.public as boolean

  // 已登录用户访问登录/注册页，重定向到首页
  if (isPublic && userStore.isLoggedIn) {
    next('/')
    return
  }

  // 未登录用户访问非公开页，重定向到登录页
  if (!isPublic && !userStore.isLoggedIn) {
    next('/login')
    return
  }

  next()
})

export default router
