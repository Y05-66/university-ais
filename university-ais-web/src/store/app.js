import { defineStore } from 'pinia'
import { ref, computed, watch } from 'vue'

/**
 * 应用状态管理（主题、侧边栏、设备类型）。
 *
 * <p>管理内容：
 * <ul>
 *   <li>theme — 主题模式：'light'（浅色）| 'dark'（深色）| 'auto'（跟随系统），持久化到 localStorage</li>
 *   <li>resolvedTheme — 实际生效主题，auto 模式下根据系统偏好解析</li>
 *   <li>sidebarOpened — 侧边栏展开/收起状态</li>
 *   <li>device — 设备类型（desktop/mobile）</li>
 * </ul>
 */
export const useAppStore = defineStore('app', () => {
  /** 侧边栏是否展开 */
  const sidebarOpened = ref(true)

  /** 设备类型：'desktop' | 'mobile' */
  const device = ref('desktop')

  /** 系统当前是否处于深色模式（auto 模式时的判断依据） */
  const systemPrefersDark = ref(window.matchMedia('(prefers-color-scheme: dark)').matches)

  /**
   * 主题模式：'light'（浅色）| 'dark'（深色）| 'auto'（跟随系统）。
   * 从 localStorage 读取，无值时默认为 'auto'（跟随系统）。
   */
  const theme = ref(localStorage.getItem('theme') || 'auto')

  /** 实际生效的主题：auto 模式下按系统偏好解析为 light / dark */
  const resolvedTheme = computed(() => {
    if (theme.value !== 'auto') return theme.value
    return systemPrefersDark.value ? 'dark' : 'light'
  })

  /** 当前是否处于深色模式 */
  const isDark = computed(() => resolvedTheme.value === 'dark')

  /** 设置主题模式并持久化到 localStorage */
  const setTheme = (value) => {
    if (!['light', 'dark', 'auto'].includes(value)) return
    theme.value = value
    localStorage.setItem('theme', value)
  }

  /** 三种模式间循环切换：浅色 → 深色 → 跟随系统 → 浅色 …… */
  const toggleTheme = () => {
    const order = ['light', 'dark', 'auto']
    const idx = order.indexOf(theme.value)
    setTheme(order[(idx + 1) % order.length])
  }

  /** 将实际生效主题应用到 DOM：给 body 添加 light-theme / dark-theme 类 */
  const applyTheme = () => {
    document.body.classList.remove('light-theme', 'dark-theme')
    document.body.classList.add(`${resolvedTheme.value}-theme`)
  }

  /** 监听系统主题偏好变化，auto 模式下即时响应 */
  const media = window.matchMedia('(prefers-color-scheme: dark)')
  media.addEventListener('change', (e) => {
    systemPrefersDark.value = e.matches
  })

  /** 主题模式或系统偏好变化后同步到 DOM；store 首次初始化时立即应用一次 */
  watch([theme, systemPrefersDark], () => applyTheme(), { immediate: true })

  /** 切换侧边栏展开/收起 */
  const toggleSidebar = () => {
    sidebarOpened.value = !sidebarOpened.value
  }

  /** 收起侧边栏 */
  const closeSidebar = () => {
    sidebarOpened.value = false
  }

  return {
    sidebarOpened,
    device,
    theme,
    resolvedTheme,
    isDark,
    setTheme,
    toggleTheme,
    applyTheme,
    toggleSidebar,
    closeSidebar,
  }
})