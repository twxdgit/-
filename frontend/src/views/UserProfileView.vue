<template>
  <div class="user-profile">
    <h1>个人中心</h1>
    <div v-if="isLoading" class="loading">正在加载用户资料...</div>
    <div v-else class="profile-container">
      <div class="profile-header">
        <div class="avatar">
          <img :src="user?.avatarUrl || defaultAvatar" alt="用户头像" />
        </div>
        <div class="user-info">
          <h2>{{ user?.username }}</h2>
          <p>邮箱: {{ user?.email }}</p>
          <p>注册时间: {{ formatDate(user?.registrationDate) }}</p>
        </div>
      </div>
      
      <div class="stats-container">
        <h3>个人统计</h3>
        <div class="stats-grid">
          <div class="stat-item">
            <div class="stat-value">{{ userStats.ratings || 0 }}</div>
            <div class="stat-label">景点评分</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ favorites.length }}</div>
            <div class="stat-label">收藏景点</div>
          </div>
          <!-- 可以添加更多统计信息 -->
        </div>
      </div>
      
      <div v-if="favorites.length > 0" class="favorites-container">
        <h3>我的收藏</h3>
        <div class="favorites-grid">
          <div 
            v-for="favorite in favoritesWithDetails" 
            :key="favorite.attractionId"
            class="favorite-item"
            @click="viewAttraction(favorite)"
          >
            <img :src="favorite.imageUrl" alt="景点图片" />
            <div class="favorite-info">
              <h4>{{ favorite.name }}</h4>
              <div class="favorite-rating">
                <span class="star">★</span>
                <span>{{ favorite.rating }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onActivated } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
import { useFavoritesStore } from '../stores/favorites';
import { useAttractionsStore } from '../stores/attractions';
import axios from 'axios';

const router = useRouter();
const auth = useAuthStore();
const favoritesStore = useFavoritesStore();
const attractionsStore = useAttractionsStore();

const isLoading = ref(true);
const userStats = ref({ ratings: 0 });
const defaultAvatar = 'https://via.placeholder.com/150';

const user = computed(() => auth.user);

const favorites = computed(() => {
  if (!user.value) return [];
  return favoritesStore.favorites.filter(f => f.userId === user.value.id);
});

const favoritesWithDetails = computed(() => {
  return favorites.value.map(favorite => {
    const attraction = attractionsStore.getAttractionById(favorite.attractionId);
    return {
      ...favorite,
      name: attraction?.name || '未知景点',
      rating: attraction?.rating || 0,
      imageUrl: attraction?.imageUrl || 'https://via.placeholder.com/150'
    };
  });
});

onMounted(async () => {
  // 如果不是已登录状态，跳转到登录页
  if (!auth.isAuthenticated) {
    router.push('/login');
    return;
  }

  isLoading.value = true;
  // 获取用户资料
  await fetchUserProfile();
  isLoading.value = false;
});

// 每当路由变化或页面激活时刷新用户资料
onActivated(async () => {
  if (auth.isAuthenticated) {
    console.log('用户页面激活，刷新用户资料...');
    await fetchUserProfile();
  }
});

const fetchUserProfile = async () => {
  try {
    console.log('获取用户资料中...');
    // 从后端获取用户资料和统计信息
    const response = await axios.get('/api/user/profile', {
      headers: {
        Authorization: `Bearer ${auth.token}`
      }
    });

    if (response.data.success) {
      // 清除缓存，避免使用过时数据
      userStats.value = response.data.data.stats || { ratings: 0 };
      console.log('获取用户资料成功:', response.data.data);
    } else {
      console.error('获取用户资料失败:', response.data.message);
    }
  } catch (error) {
    console.error('获取用户资料出错:', error.response?.data?.message || error.message);
  }
};

const formatDate = (dateString) => {
  if (!dateString) return '未知';
  try {
    const date = new Date(dateString);
    return date.toLocaleDateString('zh-CN');
  } catch (e) {
    return dateString;
  }
};

const viewAttraction = (favorite) => {
  router.push({
    name: 'AttractionDetail',
    params: { id: favorite.attractionId }
  });
};
</script>

<style scoped>
/* ... existing styles ... */
</style> 