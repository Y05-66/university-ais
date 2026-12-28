<!-- 应用入口组件 -->
<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import { useAppStore } from '@/store/app'

// 初始化后应用用户选择的主题模式（浅色 / 深色 / 跟随系统）
const appStore = useAppStore()
onMounted(() => {
  appStore.applyTheme()
})
</script>