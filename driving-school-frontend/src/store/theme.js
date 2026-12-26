/**
 * @description 主题模式管理模块 (Pinia Store)
 * 管理系统的主题明暗模式切换
 * 支持 3 种模式：浅色、深色、跟随系统
 * 每种模式定义了完整的设计 Token（主色、侧边栏、背景色等）
 * 切换主题时通过 CSS 自定义属性（CSS Variables）动态更新全站样式
 */

import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * @description 浅色主题 - 默认明亮风格
 * 包含以下设计 Token：
 * - primary / primaryLight: 主色及浅色变体（按钮、链接等强调色）
 * - sidebar: 侧边栏渐变背景
 * - sidebarText: 侧边栏菜单文字颜色
 * - sidebarActive: 侧边栏激活菜单项的渐变背景
 * - headerBg: 顶部导航栏背景色
 * - mainBg: 主内容区背景色
 * - cardBg: 卡片组件背景色
 * - textColor: 主文字颜色
 * - textSecondary: 次要文字颜色
 * - borderColor: 边框颜色
 * - isDark: 是否为暗色主题（影响 data-theme 属性，供其他组件判断）
 */
const lightTheme = {
  primary: '#6366f1',
  primaryLight: '#818cf8',
  sidebar: 'linear-gradient(180deg, #ffffff 0%, #f4f6fb 100%)',
  sidebarText: '#334155',
  sidebarActive: 'linear-gradient(135deg, #6366f1 0%, #818cf8 100%)',
  headerBg: '#fff',
  mainBg: '#f8fafc',
  cardBg: '#fff',
  textColor: '#1e293b',
  textSecondary: '#64748b',
  borderColor: '#f1f5f9',
  isDark: false
}

/**
 * @description 深色主题 - 暗色护眼风格
 * 字段结构与浅色主题一致，仅风格为暗色系
 */
const darkTheme = {
  primary: '#818cf8',
  primaryLight: '#a5b4fc',
  sidebar: 'linear-gradient(180deg, #12151f 0%, #1f2430 100%)',
  sidebarText: '#a5b4fc',
  sidebarActive: 'linear-gradient(135deg, #6366f1 0%, #818cf8 100%)',
  headerBg: '#232a38',
  mainBg: '#1b212e',
  cardBg: '#232a38',
  textColor: '#edf0f5',
  textSecondary: '#a9b2c3',
  borderColor: '#373e4e',
  isDark: true
}

/**
 * @description 主题模式配置表
 * - light: 始终使用浅色
 * - dark: 始终使用深色
 * - system: 跟随操作系统明暗偏好自动切换，修改系统主题时页面自动同步
 */
const modes = {
  light: { label: '浅色', theme: lightTheme },
  dark: { label: '深色', theme: darkTheme },
  system: { label: '跟随系统', theme: lightTheme, themes: [lightTheme, darkTheme] }
}

/**
 * @description 定义主题状态 Store
 * Store ID 为 'theme'，通过 useThemeStore() 调用
 */
export const useThemeStore = defineStore('theme', () => {
  /**
   * @description 当前主题模式名称
   * 初始化时从 localStorage 读取用户上次选择的模式，默认为 'light'（浅色）
   */
  const currentTheme = ref(localStorage.getItem('theme-mode') || 'light')

  // 系统明暗偏好查询器，用于「跟随系统」模式
  const media = window.matchMedia('(prefers-color-scheme: dark)')
  let mediaListener = null

  /**
   * @description 根据当前模式解析实际应用的主题配置
   * - light / dark 模式固定返回对应主题
   * - system 模式根据操作系统偏好返回浅色或深色主题
   */
  function resolveTheme() {
    if (currentTheme.value === 'dark') return darkTheme
    if (currentTheme.value === 'system') return media.matches ? darkTheme : lightTheme
    return lightTheme
  }

  /**
   * @description 切换主题模式
   * @param {string} mode - 模式名称，对应 modes 对象的 key（light / dark / system）
   * 切换流程：更新模式 -> 持久化存储 -> 维护系统偏好监听 -> 应用主题样式
   */
  function setTheme(mode) {
    // 模式名称无效则直接返回
    if (!modes[mode]) return
    currentTheme.value = mode
    // 持久化到 localStorage，下次打开页面自动应用
    localStorage.setItem('theme-mode', mode)
    // 跟随系统模式下监听系统偏好变化，实现自动切换
    if (mediaListener) {
      media.removeEventListener('change', mediaListener)
      mediaListener = null
    }
    if (mode === 'system') {
      mediaListener = () => applyTheme(resolveTheme())
      media.addEventListener('change', mediaListener)
    }
    applyTheme(resolveTheme())
  }

  /**
   * @description 将主题配置应用到页面
   * 通过修改 document.documentElement（即 <html> 标签）的 CSS 自定义属性
   * 使全局样式能够通过 var(--xxx) 引用当前主题的颜色值
   * @param {object} t - 主题配置对象
   */
  function applyTheme(t) {
    const root = document.documentElement
    // 设置各设计 Token 对应的 CSS 变量
    root.style.setProperty('--primary', t.primary)
    root.style.setProperty('--primary-light', t.primaryLight)
    root.style.setProperty('--primary-bg', t.primary + '18')
    root.style.setProperty('--sidebar-bg', t.sidebar)
    root.style.setProperty('--sidebar-text', t.sidebarText)
    root.style.setProperty('--sidebar-active', t.sidebarActive)
    root.style.setProperty('--header-bg', t.headerBg)
    root.style.setProperty('--main-bg', t.mainBg)
    root.style.setProperty('--card-bg', t.cardBg)
    root.style.setProperty('--text-color', t.textColor)
    root.style.setProperty('--text-secondary', t.textSecondary)
    root.style.setProperty('--border-color', t.borderColor)
    // 设置 data-theme 属性，供 CSS 选择器判断是否为暗色模式
    root.setAttribute('data-theme', t.isDark ? 'dark' : 'light')
    // 派发主题切换事件，供 ECharts 图表等 JS 渲染内容监听并重新计算颜色
    window.dispatchEvent(new CustomEvent('theme-changed', { detail: { isDark: t.isDark } }))
  }

  // 模块加载时立即应用当前主题，确保页面首次渲染即为正确主题
  setTheme(currentTheme.value)

  return { currentTheme, modes, setTheme }
})