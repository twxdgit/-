<template>
  <el-container class="app-container">
    <el-main>
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { onMounted } from 'vue';
import { useAuthStore } from './stores/auth'; // 使用相对路径
import { useAttractionsStore } from './stores/attractions';

onMounted(async () => {
  const authStore = useAuthStore();
  const attractionsStore = useAttractionsStore();
  
  // 检查认证状态
  if (!authStore.user && authStore.token) {
    try {
      await authStore.checkAuthStatus();
    } catch (error) {
      console.error("App.vue: Failed to check auth status on mount:", error);
      // 可以在这里处理全局的认证失败，比如强制登出或显示错误信息
    }
  }
  
  // 检查并初始化景点数据
  try {
    console.log('检查是否需要初始化景点数据...');
    const result = await attractionsStore.checkAndInitializeIfNeeded();
    if (result.success) {
      console.log('数据检查完成:', result.message);
    } else {
      console.warn('数据初始化检查失败:', result.message);
    }
  } catch (error) {
    console.error("App.vue: Failed to initialize attractions data:", error);
  }
});
</script>

<style scoped>
.app-container {
  min-height: 100vh;
}

.el-main {
  /* max-width: 1200px; /* 考虑移除或调整，以便登录/注册页全宽 */
  margin: 0 auto;
  padding: 0; /* 移除内边距，让视图组件自己控制 */
}
</style> 