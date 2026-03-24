<template>
  <!-- No changes to template section -->
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import axios from 'axios';
import { useAuth } from '../stores/auth';

const router = useRouter();
const auth = useAuth();
const userStats = ref({ ratings: 0 });
const isLoading = ref(false);

onMounted(async () => {
  // 如果不是已登录状态，跳转到登录页
  if (!auth.isAuthenticated) {
    router.push('/login');
    return;
  }

  // 获取用户资料
  await fetchUserProfile();
});

const fetchUserProfile = async () => {
  isLoading.value = true;
  try {
    // 从后端获取用户资料和统计信息
    const response = await axios.get('/api/user/profile', {
      headers: {
        Authorization: `Bearer ${auth.token}`
      }
    });

    if (response.data.success) {
      userStats.value = response.data.data.stats || { ratings: 0 };
      console.log('获取用户资料成功:', response.data);
    } else {
      console.error('获取用户资料失败:', response.data.message);
    }
  } catch (error) {
    console.error('获取用户资料出错:', error.response?.data?.message || error.message);
  } finally {
    isLoading.value = false;
  }
};
</script>

<style>
  /* No changes to style section */
</style> 