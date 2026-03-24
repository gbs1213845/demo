import Vue from 'vue'
import VueRouter from 'vue-router'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'
import Layout from '../views/Layout.vue'
import Dashboard from '../views/Dashboard.vue'
import StationManagement from '../views/StationManagement.vue'
import ReservationManagement from '../views/ReservationManagement.vue'
import ChargingRecord from '../views/ChargingRecord.vue'
import BillManagement from '../views/BillManagement.vue'
import UserManagement from '../views/UserManagement.vue'
import CouponManagement from '../views/CouponManagement.vue'
import CouponCenter from '../views/CouponCenter.vue'
import Profile from '../views/Profile.vue'

Vue.use(VueRouter)

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: Login
  },
  {
    path: '/register',
    name: 'Register',
    component: Register
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: Dashboard
      },
      {
        path: 'station',
        name: 'StationManagement',
        component: StationManagement
      },
      {
        path: 'reservation',
        name: 'ReservationManagement',
        component: ReservationManagement
      },
      {
        path: 'charging-record',
        name: 'ChargingRecord',
        component: ChargingRecord
      },
      {
        path: 'bill',
        name: 'BillManagement',
        component: BillManagement
      },
      {
        path: 'user',
        name: 'UserManagement',
        component: UserManagement
      },
      {
        path: 'coupon',
        name: 'CouponManagement',
        component: CouponManagement
      },
      {
        path: 'coupon-center',
        name: 'CouponCenter',
        component: CouponCenter
      },
      {
        path: 'profile',
        name: 'Profile',
        component: Profile
      }
    ]
  }
]

const router = new VueRouter({
  mode: 'history',
  base: process.env.BASE_URL,
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.path === '/login' || to.path === '/register') {
    next()
  } else {
    if (token) {
      // 检查是否是管理员专用页面
      const adminOnlyPaths = ['/station', '/user', '/coupon']
      if (adminOnlyPaths.includes(to.path)) {
        const user = JSON.parse(localStorage.getItem('user') || '{}')
        const userType = user.userType || 1
        if (userType !== 2) {
          // 普通用户访问管理员页面，重定向到首页
          next('/dashboard')
        } else {
          next()
        }
      } else {
        next()
      }
    } else {
      next('/login')
    }
  }
})

export default router

