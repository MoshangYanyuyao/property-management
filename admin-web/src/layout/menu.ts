export interface MenuEntry {
  title: string
  icon: string
  path?: string
  perm?: string
  children?: MenuEntry[]
}

/** 侧边菜单结构（按权限过滤后渲染） */
export const menuEntries: MenuEntry[] = [
  { title: '数据看板', icon: 'DataLine', path: '/dashboard' },
  {
    title: '基础资料',
    icon: 'OfficeBuilding',
    children: [
      { title: '房屋管理', icon: 'House', path: '/houses', perm: 'house:view' },
      { title: '业主管理', icon: 'User', path: '/owners', perm: 'owner:view' }
    ]
  },
  {
    title: '收费管理',
    icon: 'Money',
    children: [
      { title: '收费项目', icon: 'Tickets', path: '/fee-items', perm: 'fee:view' },
      { title: '计费规则', icon: 'SetUp', path: '/fee-rules', perm: 'fee:view' },
      { title: '账单管理', icon: 'Document', path: '/bills', perm: 'bill:view' },
      { title: '缴费登记', icon: 'CreditCard', path: '/payments', perm: 'payment:view' },
      { title: '收据管理', icon: 'Postcard', path: '/receipts', perm: 'receipt:view' }
    ]
  },
  {
    title: '报修管理',
    icon: 'Tools',
    children: [
      { title: '工单管理', icon: 'Service', path: '/repair-orders', perm: 'repair:view' },
      { title: '工单费用', icon: 'Coin', path: '/repair-fees', perm: 'repair:fee' }
    ]
  },
  {
    title: '统计报表',
    icon: 'TrendCharts',
    children: [{ title: '欠费与对账', icon: 'PieChart', path: '/reports', perm: 'statistics:view' }]
  },
  {
    title: '系统管理',
    icon: 'Setting',
    children: [
      { title: '用户管理', icon: 'UserFilled', path: '/users', perm: 'user:view' },
      { title: '角色权限', icon: 'Lock', path: '/roles', perm: 'role:view' },
      { title: '操作日志', icon: 'Tickets', path: '/logs', perm: 'log:view' }
    ]
  }
]
