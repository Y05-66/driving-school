/**
 * @description 角色化菜单标题映射
 * 依据“现实驾校业务 + 角色视角”为每个菜单/页面提供差异化的展示名称：
 * - 学员：突出“我的”（我的预约 / 我的考试 / 我的合同）
 * - 教练：突出“我的教学”（我的学员 / 我的课时 / 我的绩效 / 课时签到）
 * - 前台 / 管理员：保持管理视角名称（学员管理 / 考试管理 / 电子合同）
 * 分组标题同样按角色区分（教学管理 / 我的教学 / 学习中心 等）。
 */

/**
 * @description 页面 / 菜单项标题映射
 * key 对应路由 meta.titleKey，DEFAULT 为兜底名称，其余按角色覆盖
 */
const MENU_TITLES = {
  dashboard: { DEFAULT: '仪表盘' },
  students: { ADMIN: '学员管理', STAFF: '学员管理', COACH: '我的学员' },
  studentDetail: { ADMIN: '学员详情', STAFF: '学员详情', COACH: '我的学员详情' },
  coaches: { DEFAULT: '教练管理' },
  performance: { ADMIN: '教练绩效', STAFF: '教练绩效', COACH: '我的绩效' },
  checkin: { ADMIN: '学时签到', STAFF: '学时签到', COACH: '学员考勤' },
  lessons: { ADMIN: '课时预约', STAFF: '课时预约', COACH: '我的课表', STUDENT: '我的预约' },
  exams: { ADMIN: '考试管理', STAFF: '考试管理', COACH: '约考报名', STUDENT: '我的考试' },
  contracts: { ADMIN: '电子合同', STAFF: '电子合同', STUDENT: '我的合同' },
  registrations: { DEFAULT: '报名审核' },
  vehicles: { DEFAULT: '车辆管理' },
  channels: { DEFAULT: '招生渠道' },
  statistics: { DEFAULT: '数据统计' },
  finance: { DEFAULT: '收费记录' },
  installment: { DEFAULT: '分期付款' },
  practice: { DEFAULT: '在线刷题' },
  survey: { DEFAULT: '满意度调查' },
  notifications: { DEFAULT: '通知公告' },
  reminders: { DEFAULT: '提醒管理' },
  users: { DEFAULT: '用户管理' },
  logs: { DEFAULT: '操作日志' },
  profile: { DEFAULT: '个人信息' }
}

/**
 * @description 菜单分组标题映射
 * key 对应 Layout.vue 中 el-sub-menu 的 index / 业务分组
 */
const GROUP_TITLES = {
  teaching: { ADMIN: '教学管理', STAFF: '教学管理', COACH: '我的教学', STUDENT: '学习中心' },
  business: { ADMIN: '业务运营', STAFF: '业务运营', STUDENT: '个人中心' },
  learner: { DEFAULT: '学员服务' },
  message: { DEFAULT: '消息中心' },
  system: { DEFAULT: '系统管理' }
}

/**
 * @description 获取指定角色的菜单/页面标题
 * @param {string} key - 标题映射键（路由 meta.titleKey）
 * @param {string} role - 当前用户角色（ADMIN/STAFF/COACH/STUDENT）
 * @returns {string} 按角色解析后的展示名称
 */
export function getMenuTitle(key, role) {
  const cfg = MENU_TITLES[key]
  if (!cfg) return ''
  return cfg[role] || cfg.DEFAULT || ''
}

/**
 * @description 获取指定角色的菜单分组标题
 * @param {string} key - 分组映射键
 * @param {string} role - 当前用户角色
 * @returns {string} 按角色解析后的分组名称
 */
export function getGroupTitle(key, role) {
  const cfg = GROUP_TITLES[key]
  if (!cfg) return ''
  return cfg[role] || cfg.DEFAULT || ''
}