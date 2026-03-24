<template>
  <div class="user-profile-container" v-if="auth.isAuthenticated && auth.user">
    <h2>个人资料</h2>
    <div class="profile-card">
      <!-- 用户基本信息 -->
      <div class="profile-header">
        <div v-if="isEmojiAvatar(auth.user.avatarUrl)" class="emoji-avatar-display">
          {{ auth.user.avatarUrl }}
        </div>
        <img v-else :src="auth.user.avatarUrl || 'https://via.placeholder.com/100'" alt="User Avatar" class="avatar">
        <h3>{{ auth.user.username }}</h3>
        <p class="user-email">{{ auth.user.email }}</p>
        <p class="registration-date">{{ formatDate(auth.user.registrationDate) }} 加入</p>
      </div>

      <!-- 活动统计 -->
      <div class="stats-section">
        <h4>活动统计</h4>
        <div class="stats-grid">
          <div class="stat-item">
            <div class="stat-number">{{ profileStats.views || behaviorStats.views }}</div>
            <div class="stat-label">浏览景点</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ favoriteCount }}</div>
            <div class="stat-label">收藏景点</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ profileStats.ratings }}</div>
            <div class="stat-label">评价次数</div>
          </div>
        </div>
      </div>

      <!-- 兴趣标签 -->
      <div class="interests-section" v-if="interestTags.length > 0">
        <h4>兴趣标签</h4>
        <div class="tags-container">
          <span v-for="tag in interestTags" :key="tag" class="interest-tag">
            {{ tag }}
          </span>
        </div>
      </div>

      <!-- 最近收藏 -->
      <div class="recent-favorites" v-if="recentFavorites.length > 0">
        <h4>最近收藏</h4>
        <div class="favorites-list">
          <div v-for="favorite in recentFavorites.slice(0, 3)" :key="favorite.attractionId" class="favorite-item">
            <span class="favorite-name">{{ getAttractionName(favorite.attractionId) }}</span>
            <span class="favorite-date">{{ formatShortDate(favorite.createdAt) }}</span>
          </div>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="action-buttons">
        <button @click="handleLogout" class="logout-button">退出登录</button>
        <button @click="confirmDeleteAccount" class="delete-account-link">注销账号</button>
      </div>
    </div>
  </div>
  <div v-else class="loading-or-error">
    <p>请先 <router-link to="/login">登录</router-link> 查看用户资料。</p>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
import { useUserInterestsStore } from '../stores/userInterests';
import { useFavoritesStore } from '../stores/favorites';
import { useAttractionsStore } from '../stores/attractions';
import axios from 'axios';

const auth = useAuthStore();
const router = useRouter();
const userInterestsStore = useUserInterestsStore();
const favoritesStore = useFavoritesStore();
const attractionsStore = useAttractionsStore();

// 用户资料统计（从后端获取）
const profileStats = ref({
  ratings: 0,
  views: 0,
  favorites: 0
});

// 从后端获取用户资料和统计数据
const fetchUserProfile = async () => {
  if (!auth.user?.id || !auth.token) return;
  
  try {
    const response = await axios.get('/api/user/profile', {
      headers: {
        Authorization: `Bearer ${auth.token}`
      }
    });
    
    if (response.data.success && response.data.data) {
      const { stats } = response.data.data;
      profileStats.value = {
        ...profileStats.value,
        ...stats
      };
    }
  } catch (error) {
    console.error('获取用户资料失败:', error);
  }
};

// 用户行为统计（本地存储）
const behaviorStats = computed(() => {
  if (!auth.user?.id) return { total: 0, views: 0, favorites: 0, ratings: 0 };
  return userInterestsStore.getUserBehaviorStats(auth.user.id);
});

// 用户兴趣标签
const interestTags = computed(() => {
  if (!auth.user?.id) return [];
  return userInterestsStore.getUserInterestTags(auth.user.id);
});

// 收藏数量 - 使用后端统计数据
const favoriteCount = computed(() => {
  return profileStats.value.favorites || 0;
});

// 最近收藏 - 从后端获取
const recentFavorites = ref<{ attractionId: number; createdAt: string; [key: string]: any }[]>([]);

// 获取最近收藏数据
const fetchRecentFavorites = async () => {
  if (!auth.user?.id || !auth.token) return;
  
  try {
    await favoritesStore.loadFavorites();
    recentFavorites.value = favoritesStore.favorites.slice(0, 5);
  } catch (error) {
    console.error('获取最近收藏失败:', error);
  }
};

// 获取景点名称
const getAttractionName = (attractionId: number): string => {
  const attraction = attractionsStore.attractions.find(a => a.id === attractionId);
  return attraction?.name || `景点 #${attractionId}`;
};

const isEmojiAvatar = (avatarUrl?: string): boolean => {
  if (!avatarUrl) return false;
  const commonImageExtensions = [/".png"/i, /".jpg"/i, /".jpeg"/i, /".gif"/i, /".webp"/i, /".svg"/i];
  const isUrl = /^(http|https)/i.test(avatarUrl) || commonImageExtensions.some(ext => ext.test(avatarUrl));
  return !isUrl && avatarUrl.length <= 2;
};

const formatDate = (date: string | Date): string => {
  if (!date) return 'N/A';
  return new Date(date).toLocaleDateString('zh-CN');
};

const formatShortDate = (date: string): string => {
  return new Date(date).toLocaleDateString('zh-CN', { 
    month: 'short', 
    day: 'numeric' 
  });
};

const handleLogout = () => {
  auth.logout();
  router.push('/login');
};

const confirmDeleteAccount = async () => {
  if (window.confirm('您确定要注销您的账号吗？此操作不可恢复。')) {
    try {
      alert('暂不支持账号注销功能');
      // 如果未来实现账号注销功能，可以取消下面的注释
      // await auth.deleteAccount();
      // alert('账号已成功注销。');
      // router.push('/');
    } catch (error: any) {
      alert(`注销账号失败: ${error.message}`);
    }
  }
};

// 页面加载时获取景点数据和用户资料
onMounted(async () => {
  if (attractionsStore.attractions.length === 0) {
    await attractionsStore.fetchAttractions();
  }
  
  if (auth.isAuthenticated) {
    await fetchUserProfile();
    await fetchRecentFavorites();
  }
  
  // 设置定时刷新（每5秒刷新一次数据以保持实时性）
  const refreshInterval = setInterval(async () => {
    if (auth.isAuthenticated) {
      await fetchUserProfile();
      await fetchRecentFavorites();
    }
  }, 5000);
  
  // 组件卸载时清除定时器
  onUnmounted(() => {
    clearInterval(refreshInterval);
  });
});
</script>

<style scoped>
.user-profile-container {
  max-width: 600px;
  margin: 40px auto;
  padding: 20px;
}

h2 {
  text-align: center;
  margin-bottom: 30px;
  color: #333;
}

.profile-card {
  background-color: #fff;
  border-radius: 10px;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
  padding: 30px;
  text-align: center;
}

.profile-header .avatar {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  object-fit: cover;
  margin-bottom: 15px;
  border: 3px solid #eee;
}

.profile-header h3 {
  margin-bottom: 5px;
  font-size: 1.8em;
  color: #333;
}

.profile-header .user-email {
  color: #777;
  margin-bottom: 5px;
  font-size: 0.95em;
}

.registration-date {
  color: #999;
  font-size: 0.9em;
  margin-bottom: 20px;
}

/* 统计数据样式 */
.stats-section {
  margin: 25px 0;
  padding: 20px;
  background-color: #f8f9fa;
  border-radius: 8px;
}

.stats-section h4 {
  margin-bottom: 15px;
  color: #555;
  font-size: 1.1em;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.stat-item {
  text-align: center;
}

.stat-number {
  font-size: 2em;
  font-weight: bold;
  color: #4CAF50;
  margin-bottom: 5px;
}

.stat-label {
  color: #666;
  font-size: 0.9em;
}

/* 兴趣标签样式 */
.interests-section {
  margin: 25px 0;
  text-align: left;
}

.interests-section h4 {
  margin-bottom: 15px;
  color: #555;
  font-size: 1.1em;
}

.tags-container {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.interest-tag {
  background-color: #e3f2fd;
  color: #1976d2;
  padding: 6px 12px;
  border-radius: 16px;
  font-size: 0.85em;
  font-weight: 500;
}

/* 最近收藏样式 */
.recent-favorites {
  margin: 25px 0;
  text-align: left;
}

.recent-favorites h4 {
  margin-bottom: 15px;
  color: #555;
  font-size: 1.1em;
}

.favorites-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.favorite-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px;
  background-color: #f5f5f5;
  border-radius: 6px;
}

.favorite-name {
  color: #333;
  font-weight: 500;
}

.favorite-date {
  color: #888;
  font-size: 0.85em;
}

/* 操作按钮样式 */
.action-buttons {
  margin-top: 30px;
  display: flex;
  gap: 15px;
  justify-content: center;
}

.logout-button {
  background-color: #dc3545;
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 5px;
  cursor: pointer;
  font-size: 1em;
  transition: background-color 0.3s;
}

.logout-button:hover {
  background-color: #c82333;
}

.delete-account-link {
  background: none;
  border: 1px solid #dc3545;
  color: #dc3545;
  padding: 10px 20px;
  border-radius: 5px;
  cursor: pointer;
  font-size: 1em;
  transition: all 0.3s;
}

.delete-account-link:hover {
  background-color: #dc3545;
  color: white;
}

.loading-or-error {
  text-align: center;
  margin-top: 50px;
  color: #777;
}

.loading-or-error a {
  color: #007bff;
  text-decoration: none;
}

.loading-or-error a:hover {
  text-decoration: underline;
}

.emoji-avatar-display {
  font-size: 5em;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background-color: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 15px auto;
  border: 3px solid #eee;
  line-height: 1;
}
</style> 