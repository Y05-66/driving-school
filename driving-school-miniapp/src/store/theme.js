/**
 * @description 主题模式管理模块 (Pinia Store)
 * 针对 uni-app 多端平台实现，支持 3 种模式：浅色、深色、跟随系统
 * - light: 始终使用浅色
 * - dark: 始终使用深色
 * - system: 跟随系统明暗偏好（小程序监听主题变化 / H5 监听 prefers-color-scheme）
 * 样式层面通过 CSS 自定义属性（var()）+ 页面根节点挂载 class 实现主题切换
 */

import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

/**
 * @description 主题模式配置表
 */
const modes = {
  light: { label: '浅色' },
  dark: { label: '深色' },
  system: { label: '跟随系统' }
}

/**
 * @description 定义主题状态 Store
 */
export const useThemeStore = defineStore('theme', () => {
  /**
   * @description 当前主题模式名称，默认跟随系统
   * Store 初始化时从本地存储恢复用户上次的选择
   */
  const mode = ref(uni.getStorageSync('theme-mode') || 'system')

  /** 系统当前主题（小程序 / H5 平台能力获取） */
  const systemTheme = ref('light')

  /**
   * @description 实际生效主题（light / dark）
   * - light / dark 模式固定返回对应值
   * - system 模式返回系统当前主题
   */
  const effectiveTheme = computed(() => {
    if (mode.value === 'dark') return 'dark'
    if (mode.value === 'light') return 'light'
    return systemTheme.value === 'dark' ? 'dark' : 'light'
  })

  /** 是否为深色主题（供原生 UI 适配判断） */
  const isDark = computed(() => effectiveTheme.value === 'dark')

  /** 页面根节点需要绑定的主题 class：theme-light / theme-dark */
  const themeClass = computed(() => (isDark.value ? 'theme-dark' : 'theme-light'))

  /** 主题模式标签（用于设置页展示） */
  const modeLabel = computed(() => modes[mode.value].label)

  /**
   * @description 初始化：
   * 1. 获取系统当前主题
   * 2. 监听系统主题变化（system 模式下自动联动）
   * 3. 同步小程序原生 UI（NavigationBar / TabBar）
   */
  function init() {
    // 小程序端：读取系统主题
    // #ifndef H5
    try {
      const info = uni.getSystemInfoSync()
      systemTheme.value = info.theme || 'light'
    } catch (e) {
      systemTheme.value = 'light'
    }
    if (typeof uni.onThemeChange === 'function') {
      uni.onThemeChange((res) => {
        systemTheme.value = res.theme || 'light'
      })
    }
    // #endif

    // H5 端：matchMedia 感知系统明暗偏好
    // #ifdef H5
    try {
      const mq = window.matchMedia('(prefers-color-scheme: dark)')
      systemTheme.value = mq.matches ? 'dark' : 'light'
      mq.addEventListener('change', (e) => {
        systemTheme.value = e.matches ? 'dark' : 'light'
      })
    } catch (e) {
      systemTheme.value = 'light'
    }
    // #endif

    applyNativeUi()
  }

  /**
   * @description 切换主题模式
   * @param {string} m - 模式名称：light / dark / system
   */
  function setMode(m) {
    if (!modes[m]) return
    mode.value = m
    uni.setStorageSync('theme-mode', m)
    applyNativeUi()
  }

  /**
   * @description 同步小程序原生 UI 颜色（NavigationBar 背景、TabBar）
   * 仅作用于使用系统导航栏的页面；自定义导航栏页面由 CSS 变量接管
   */
  function applyNativeUi() {
    if (uni.setTabBarStyle) {
      try {
        uni.setTabBarStyle({
          color: isDark.value ? '#8b94a7' : '#999999',
          selectedColor: '#4A7DFF',
          backgroundColor: isDark.value ? '#111827' : '#ffffff',
          borderStyle: isDark.value ? 'black' : 'white'
        })
      } catch (e) { /* 非 tabBar 页面会报错，忽略 */ }
    }
    if (uni.setNavigationBarColor) {
      try {
        uni.setNavigationBarColor({
          frontColor: '#ffffff',
          backgroundColor: isDark.value ? '#111827' : '#4A7DFF'
        })
      } catch (e) { /* 忽略 */ }
    }
  }

  return { mode, modes, systemTheme, effectiveTheme, isDark, themeClass, modeLabel, init, setMode }
})