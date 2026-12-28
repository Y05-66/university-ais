/**
 * 标签页状态管理。
 *
 * <p>管理侧边栏顶部标签导航栏（tags-view）的状态：
 * <ul>
 *   <li>visitedViews — 已打开的标签页列表</li>
 *   <li>cachedViews — keep-alive 缓存的组件名称列表</li>
 * </ul>
 *
 * <p>标签页通过路由导航自动添加，通过关闭按钮删除。
 */
import { defineStore } from 'pinia'
import { ref, toRaw } from 'vue'
import { useRouter } from 'vue-router'

export const useTagsViewStore = defineStore('tagsView', () => {
  /** 已打开的标签页列表（不包含首页，首页不作为标签显示） */
  const visitedViews = ref([])
  /** keep-alive 缓存的组件名称列表 */
  const cachedViews = ref([])
  /** 每个路由路径的缓存版本号，关闭标签时递增，用于强制重建页面组件 */
  const cacheVersions = ref({})

  /**
   * 获取指定路径当前的缓存版本号。
   * 组件以 `path + version` 作为 key 传给 keep-alive，
   * 版本号变化后 Vue 会认为它是全新的组件并重新创建（加载最新数据）。
   */
  const getCacheVersion = (path) => cacheVersions.value[path] || 0

  /** 重置全部标签与缓存 */
  const resetViews = () => {
    visitedViews.value = []
    cachedViews.value = []
    cacheVersions.value = {}
  }

  const addView = (view) => {
    // 首页不作为标签显示
    if (view.path === '/dashboard') return
    if (visitedViews.value.some(v => v.path === view.path)) return
    const tag = {
      ...view,
      title: view.meta?.title || 'no-name',
    }
    visitedViews.value.push(tag)
    if (!cachedViews.value.includes(view.name)) {
      cachedViews.value.push(view.name)
    }
  }

  const delView = (view) => {
    // 固定标签（affix）不允许关闭，例如首页
    if (view.meta?.affix) return
    const idx = visitedViews.value.findIndex(v => v.path === view.path)
    if (idx > -1) {
      const item = visitedViews.value.splice(idx, 1)[0]
      // 递增缓存版本号：下次进入该路由时强制重建组件（不再复用旧缓存实例）
      cacheVersions.value[item.path] = (cacheVersions.value[item.path] || 0) + 1
      const name = item.name
      if (name && cachedViews.value.includes(name)) {
        const cachedIdx = cachedViews.value.indexOf(name)
        cachedViews.value.splice(cachedIdx, 1)
      }
    }
  }

  const delVisitedView = () => {
    const route = useRouter().currentRoute
    return new Promise(resolve => {
      const currentPath = route.value.path
      const view = toRaw(visitedViews.value.find(v => v.path === currentPath))
      if (view) {
        delView(view)
      }
      resolve([...visitedViews.value])
    })
  }

  return {
    visitedViews,
    cachedViews,
    getCacheVersion,
    addView,
    delView,
    delVisitedView,
    resetViews,
  }
})