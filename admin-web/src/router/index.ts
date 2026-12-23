import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    icon?: string
    perm?: string
    public?: boolean
  }
}

const Layout = () => import('@/layout/index.vue')

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '数据看板', icon: 'DataLine' }
      },
      {
        path: 'houses',
        name: 'Houses',
        component: () => import('@/views/house/index.vue'),
        meta: { title: '房屋管理', perm: 'house:view' }
      },
      {
        path: 'owners',
        name: 'Owners',
        component: () => import('@/views/owner/index.vue'),
        meta: { title: '业主管理', perm: 'owner:view' }
      },
      {
        path: 'parking-spaces',
        name: 'ParkingSpaces',
        component: () => import('@/views/parking/index.vue'),
        meta: { title: '车位管理', perm: 'parking:view' }
      },
      {
        path: 'fee-items',
        name: 'FeeItems',
        component: () => import('@/views/fee/item.vue'),
        meta: { title: '收费项目', perm: 'fee:view' }
      },
      {
        path: 'fee-rules',
        name: 'FeeRules',
        component: () => import('@/views/fee/rule.vue'),
        meta: { title: '计费规则', perm: 'fee:view' }
      },
      {
        path: 'bills',
        name: 'Bills',
        component: () => import('@/views/bill/index.vue'),
        meta: { title: '账单管理', perm: 'bill:view' }
      },
      {
        path: 'payments',
        name: 'Payments',
        component: () => import('@/views/payment/index.vue'),
        meta: { title: '缴费登记', perm: 'payment:view' }
      },
      {
        path: 'receipts',
        name: 'Receipts',
        component: () => import('@/views/receipt/index.vue'),
        meta: { title: '收据管理', perm: 'receipt:view' }
      },
      {
        path: 'repair-orders',
        name: 'RepairOrders',
        component: () => import('@/views/repair/order.vue'),
        meta: { title: '工单管理', perm: 'repair:view' }
      },
      {
        path: 'repair-fees',
        name: 'RepairFees',
        component: () => import('@/views/repair/fee.vue'),
        meta: { title: '工单费用', perm: 'repair:fee' }
      },
      {
        path: 'reports',
        name: 'Reports',
        component: () => import('@/views/report/index.vue'),
        meta: { title: '欠费与对账', perm: 'statistics:view' }
      },
      {
        path: 'users',
        name: 'SysUsers',
        component: () => import('@/views/system/user.vue'),
        meta: { title: '用户管理', perm: 'user:view' }
      },
      {
        path: 'roles',
        name: 'SysRoles',
        component: () => import('@/views/system/role.vue'),
        meta: { title: '角色权限', perm: 'role:view' }
      },
      {
        path: 'logs',
        name: 'SysLogs',
        component: () => import('@/views/system/log.vue'),
        meta: { title: '操作日志', perm: 'log:view' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  document.title = to.meta.title ? `${to.meta.title} · 物业管理系统` : '物业管理系统'

  if (to.meta.public) {
    if (userStore.token && to.path === '/login') {
      return { path: '/' }
    }
    return true
  }

  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!userStore.user) {
    try {
      await userStore.loadInfo()
    } catch {
      userStore.reset()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  if (to.meta.perm && !userStore.hasPerm(to.meta.perm)) {
    ElMessage.warning('您没有访问该页面的权限')
    return { path: '/profile' }
  }

  return true
})

export default router
