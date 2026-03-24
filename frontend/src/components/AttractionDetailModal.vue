<template>
  <transition 
    :css="false"
    @enter="onEnter"
    @leave="onLeave"
  >
    <div v-if="visible" class="modal-overlay" @click.self="close">
      <div class="modal-container" :class="{ 'is-school': currentAttraction.type === 'school' }">
        <button class="modal-close-button" @click="close">&times;</button>
        
        <div class="modal-header" :style="{ backgroundImage: `url(${currentAttraction.imageUrl})` }">
          <div class="header-content">
            <span class="modal-type-badge" :class="currentAttraction.type">
              {{ currentAttraction.type === 'scenic' ? '景点' : '学校' }}
            </span>
            <h2 class="modal-title">{{ currentAttraction.name }}</h2>
            <div class="modal-location">📍 {{ currentAttraction.location }}</div>
          </div>
        </div>

        <div class="modal-body">
          <div class="modal-stats">
            <div class="stat-item">
              <span class="stat-icon">⭐</span>
              <span class="stat-value">{{ currentAttraction.rating.toFixed(1) }}</span>
              <span class="stat-label">评分 ({{ currentAttraction.ratingCount || 0 }}次评价)</span>
            </div>
            <div class="stat-item">
              <span class="stat-icon">🔥</span>
              <span class="stat-value">{{ formatPopularity(currentAttraction.popularity) }}</span>
              <span class="stat-label">次浏览</span>
            </div>
            <div class="stat-item">
              <span class="stat-icon">🏷️</span>
              <span class="stat-value">{{ currentAttraction.category }}</span>
              <span class="stat-label">分类</span>
            </div>
          </div>

          <div class="modal-description">
            <p>{{ currentAttraction.description || '暂无详细介绍。' }}</p>
          </div>

          <div v-if="auth.isAuthenticated" class="rating-submission">
            <h4 class="rating-title">
              <span v-if="hasUserRated">您的评分</span>
              <span v-else>为这个地方评分</span>
            </h4>
            <div class="stars" @mouseleave="resetHoverRating">
              <span 
                v-for="star in 5" 
                :key="star"
                class="star"
                :class="{ 'filled': star <= (hoverRating || currentRating) }"
                @mouseenter="hoverRating = star"
                @click="submitRating(star)"
              >
                ★
              </span>
            </div>
          </div>
          <div v-else class="rating-prompt">
            <router-link :to="{ name: 'Login', query: { redirect: $route.fullPath } }">
              登录后参与评分
            </router-link>
          </div>

          <div class="modal-tags">
            <span v-for="tag in currentAttraction.tags" :key="tag" class="tag">{{ tag }}</span>
          </div>
        </div>

        <div class="modal-footer">
          <button class="action-button primary">规划路线</button>
          <button 
            v-if="auth.isAuthenticated"
            class="action-button" 
            :class="{ 'favorited': isFavorited }"
            @click="toggleFavorite"
          >
            {{ isFavorited ? '已收藏' : '添加到收藏' }}
          </button>
          <button v-else class="action-button disabled">登录后收藏</button>
        </div>
      </div>
    </div>
  </transition>
</template>

<script setup lang="ts">
import type { Attraction } from '@/stores/attractions';
import { defineProps, defineEmits, onMounted, onUnmounted, ref, computed, watchEffect, nextTick } from 'vue';
import { gsap } from 'gsap';
import { useAttractionsStore } from '@/stores/attractions';
import { useAuthStore } from '@/stores/auth';
import { useFavoritesStore } from '@/stores/favorites';
import { useUserInterestsStore } from '@/stores/userInterests';
import axios from 'axios';
import { ElMessage } from 'element-plus';

const props = defineProps<{
  attraction: Attraction;
  visible: boolean;
}>();

const emit = defineEmits(['close']);
const attractionsStore = useAttractionsStore();
const auth = useAuthStore();
const favoritesStore = useFavoritesStore();
const userInterestsStore = useUserInterestsStore();

// 从 store 中获取最新的景点数据，而不是完全依赖传入的 prop
const currentAttraction = computed(() => {
  // 尝试从 store 中获取最新数据，如果找不到则使用传入的 prop
  const storeAttraction = attractionsStore.attractions.find(a => a.id === props.attraction.id);
  return storeAttraction || props.attraction;
});

const hoverRating = ref(0);
const currentRating = ref(0); // 用于驱动UI（星星显示）
const isLoadingRating = ref(false); // 是否正在加载用户评分

// 决定是否应显示"您可以修改评分"的提示
const hasUserRated = computed(() => currentRating.value > 0);

// 检查当前用户是否已收藏此景点
const isFavorited = computed(() => {
  const currentUser = auth.user;
  if (!currentUser) return false;
  return favoritesStore.isFavorited(currentUser.id, currentAttraction.value.id);
});

// 在组件可见时从后端获取用户评分
watchEffect(async () => {
  if (!props.visible || !auth.isAuthenticated || !auth.user) {
    return;
  }
  
  await fetchUserRating();
});

// 从后端获取用户评分
const fetchUserRating = async () => {
  if (!auth.isAuthenticated || !auth.user) return;
  
  try {
    isLoadingRating.value = true;
    const response = await axios.get(`/api/attractions/${currentAttraction.value.id}/user-rating`, {
      headers: {
        Authorization: `Bearer ${auth.token}`
      }
    });
    
    if (response.data.success && response.data.data.userRating) {
      const userRating = response.data.data.userRating;
      currentRating.value = userRating.score;
    } else {
      // 如果后端没有评分数据，尝试使用前端缓存数据
      const cachedRating = currentAttraction.value.ratingData?.find(r => r.userId === auth.user?.id);
      currentRating.value = cachedRating ? cachedRating.score : 0;
    }
  } catch (error) {
    console.error('获取用户评分失败:', error);
    // 尝试使用前端缓存数据作为备选
    const cachedRating = currentAttraction.value.ratingData?.find(r => r.userId === auth.user?.id);
    currentRating.value = cachedRating ? cachedRating.score : 0;
  } finally {
    isLoadingRating.value = false;
  }
};

// 刷新景点数据（获取最新的评分信息）
const refreshAttractionData = async () => {
  try {
    const response = await axios.get(`/api/attractions/${props.attraction.id}/rating`);
    
    if (response.data.success) {
      const averageRating = response.data.data.averageRating;
      const totalRatings = response.data.data.totalRatings;
      
      // 更新景点对象的评分数据
      props.attraction.rating = averageRating || 0;
      props.attraction.ratingCount = totalRatings || 0;
      
      // 更新ratingData数组以反映评分数量的变化
      // 这里我们简单地创建一个包含正确数量元素的数组来表示评分数量
      if (!props.attraction.ratingData) {
        props.attraction.ratingData = [];
      }
      
      console.log('景点评分数据已更新:', {
        attractionId: props.attraction.id,
        averageRating: averageRating,
        totalRatings: totalRatings,
        oldRating: props.attraction.rating,
        ratingCount: props.attraction.ratingCount
      });
    }
  } catch (error) {
    console.error('刷新景点评分数据失败:', error);
  }
};

const close = () => {
  emit('close');
};

const submitRating = async (score: number) => {
  const currentUser = auth.user;
  if (!currentUser) {
    showErrorMessage('请先登录后再评分');
    return;
  }
  
  try {
    // 确保用户ID类型正确（使用string类型，与前端保持一致）
    const userId = currentUser.id;
    
    if (!userId) {
      console.error('用户ID无效:', currentUser.id);
      showErrorMessage('用户ID无效，请重新登录');
      return;
    }
    
    console.log('提交评分:', {
      attractionId: currentAttraction.value.id,
      userId: userId,
      score: score,
      评分前ratingCount: currentAttraction.value.ratingCount
    });
    
    // 提交评分到后端API
    const success = await attractionsStore.addRating(currentAttraction.value.id, userId, score);
    
    if (success) {
      // 记录评分行为（用于个人兴趣分析）
      userInterestsStore.recordRatingBehavior(userId, currentAttraction.value.id, score);
      currentRating.value = score; // 更新显示的评分
      
      // 等待DOM更新
      await nextTick();
      
      // 强制触发重新获取所有景点数据，确保UI更新
      await attractionsStore.fetchAttractions();
      
      console.log('评分提交完成，数据已强制刷新', {
        新评分: currentAttraction.value.rating,
        评价人数: currentAttraction.value.ratingCount
      });
      
      // 提示成功消息
      showSuccessMessage(`评分成功! 您给 ${currentAttraction.value.name} 评了 ${score} 星`);
    } else {
      console.error('评分提交失败');
      showErrorMessage('评分提交失败，请确保您已登录并重试');
    }
  } catch (error) {
    console.error('评分提交错误:', error);
    showErrorMessage('评分提交出错，请稍后重试');
  }
};

// 显示成功消息
const showSuccessMessage = (message: string) => {
  // 使用Element Plus的消息提示
  ElMessage.success(message);
};

// 显示错误消息
const showErrorMessage = (message: string) => {
  // 使用Element Plus的消息提示
  ElMessage.error(message);
};

const resetHoverRating = () => {
  hoverRating.value = 0;
};

// 处理收藏/取消收藏
const toggleFavorite = async () => {
  const currentUser = auth.user;
  if (!currentUser) {
    showErrorMessage('请先登录后再收藏');
    return;
  }
  
  const wasOriginallyFavorited = favoritesStore.isFavorited(currentUser.id, currentAttraction.value.id);
  
  try {
    const success = await favoritesStore.toggleFavorite(currentUser.id, currentAttraction.value.id);
    
    if (success) {
      // 记录收藏行为（用于个人兴趣分析）
      const isNowFavorited = favoritesStore.isFavorited(currentUser.id, currentAttraction.value.id);
      userInterestsStore.recordFavoriteBehavior(currentUser.id, currentAttraction.value.id, isNowFavorited);
      
      const message = isNowFavorited ? '已添加到收藏' : '已取消收藏';
      showSuccessMessage(message);
      console.log(message);
    } else {
      showErrorMessage(favoritesStore.error || '操作失败，请稍后重试');
    }
  } catch (err) {
    console.error('收藏操作失败:', err);
    showErrorMessage('网络错误，请稍后重试');
  }
};

const onEnter = (el: Element, done: () => void) => {
  const overlay = el;
  const container = el.querySelector('.modal-container');
  if (!container) {
    done();
    return;
  }
  
  const tl = gsap.timeline({
    onComplete: done,
    paused: true
  });
  
  tl.fromTo(overlay, 
    { backgroundColor: 'rgba(0, 0, 0, 0)' },
    { backgroundColor: 'rgba(0, 0, 0, 0.6)', duration: 0.4, ease: 'power2.inOut' }
  )
  .fromTo(container, 
    { y: 50, scale: 0.95, opacity: 0 },
    { y: 0, scale: 1, opacity: 1, duration: 0.4, ease: 'power3.out' }, 
    "-=0.3"
  );

  tl.play();
};

const onLeave = (el: Element, done: () => void) => {
  const overlay = el;
  const container = el.querySelector('.modal-container');
    if (!container) {
    done();
    return;
  }
  
  const tl = gsap.timeline({
    onComplete: done,
    paused: true
  });
  
  tl.to(container, {
    y: 50,
    opacity: 0,
    scale: 0.95,
    duration: 0.3,
    ease: 'power2.in'
  })
  .to(overlay, {
    backgroundColor: 'rgba(0, 0, 0, 0)',
    duration: 0.3
  }, "-=0.2");

  tl.play();
};

const formatPopularity = (popularity: number): string => {
  if (popularity >= 10000) return `${(popularity / 10000).toFixed(1)} W`;
  if (popularity >= 1000) return `${(popularity / 1000).toFixed(1)} k`;
  return `${popularity}`;
};

const handleEsc = (e: KeyboardEvent) => {
  if (e.key === 'Escape') {
    close();
  }
};

onMounted(() => {
  document.addEventListener('keydown', handleEsc);
});

onUnmounted(() => {
  document.removeEventListener('keydown', handleEsc);
});
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.6);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.modal-container {
  width: 90%;
  max-width: 680px;
  max-height: 95vh;
  background-color: #fff;
  border-radius: 16px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.modal-close-button {
  position: absolute;
  top: 15px;
  right: 15px;
  width: 36px;
  height: 36px;
  background-color: rgba(0, 0, 0, 0.4);
  color: #fff;
  border: none;
  border-radius: 50%;
  font-size: 24px;
  line-height: 36px;
  text-align: center;
  cursor: pointer;
  transition: background-color 0.3s, transform 0.3s;
  z-index: 1010;
}
.modal-close-button:hover {
  background-color: rgba(0, 0, 0, 0.6);
  transform: rotate(90deg);
}

.modal-header {
  position: relative;
  height: 250px;
  background-size: cover;
  background-position: center;
  color: #fff;
}
.modal-header::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(to top, rgba(0,0,0,0.7) 0%, rgba(0,0,0,0) 50%);
}

.header-content {
  position: absolute;
  bottom: 20px;
  left: 25px;
  right: 25px;
}

.modal-type-badge {
  display: inline-block;
  padding: 5px 12px;
  border-radius: 15px;
  font-size: 0.8em;
  font-weight: 600;
  text-transform: uppercase;
  margin-bottom: 10px;
  background: #fff;
}
.modal-type-badge.scenic {
  color: #4caf50;
}
.modal-type-badge.school {
  color: #2196f3;
}

.modal-title {
  margin: 0;
  font-size: 2.2em;
  font-weight: 700;
  text-shadow: 0 2px 4px rgba(0,0,0,0.5);
}
.modal-location {
  font-size: 1.1em;
  font-weight: 400;
  opacity: 0.9;
}

.modal-body {
  padding: 25px;
  overflow-y: auto;
  flex-grow: 1;
}

.modal-stats {
  display: flex;
  justify-content: space-around;
  text-align: center;
  padding: 20px 0;
  background-color: #f9f9f9;
  border-radius: 12px;
  margin-bottom: 25px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}
.stat-icon {
  font-size: 1.5em;
}
.stat-value {
  font-size: 1.2em;
  font-weight: 600;
  color: #333;
  margin: 5px 0;
}
.stat-label {
  font-size: 0.8em;
  color: #777;
}

.modal-description {
  color: #555;
  line-height: 1.6;
  font-size: 1em;
  margin-bottom: 25px;
}

.rating-prompt {
  text-align: center;
  margin: 20px 0;
  padding: 20px;
  background-color: #f9f9fa;
  border-radius: 12px;
}
.rating-prompt a {
  color: #1e88e5;
  font-weight: 500;
  text-decoration: none;
  transition: color 0.3s;
}
.rating-prompt a:hover {
  color: #1565c0;
  text-decoration: underline;
}

.rating-submission {
  text-align: center;
  margin: 20px 0;
  padding: 20px;
  background-color: #f9f9fa;
  border-radius: 12px;
}
.rating-title {
  margin: 0 0 10px 0;
  font-weight: 600;
  color: #333;
}
.stars {
  cursor: pointer;
  display: inline-block;
}
.star {
  font-size: 2.5em;
  color: #ddd;
  transition: color 0.2s, transform 0.2s;
  display: inline-block;
}
.star:hover {
  transform: scale(1.1);
}
.star.filled {
  color: #ffc107;
}

.modal-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.tag {
  background-color: #eef1f4;
  color: #555e68;
  padding: 6px 12px;
  border-radius: 16px;
  font-size: 0.85em;
}

.modal-footer {
  padding: 20px 25px;
  border-top: 1px solid #eee;
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  background-color: #fcfcfc;
}

.action-button {
  padding: 10px 20px;
  border-radius: 8px;
  border: 1px solid #ddd;
  background-color: #fff;
  color: #333;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}
.action-button:hover {
  background-color: #f5f5f5;
  border-color: #ccc;
}
.action-button.primary {
  background: linear-gradient(135deg, #1abc9c, #16a085);
  color: white;
  border-color: transparent;
}
.action-button.primary:hover {
  background: linear-gradient(135deg, #16a085, #1abc9c);
  border-color: transparent;
}

.action-button.favorited {
  background-color: #ff6b6b;
  color: white;
  border-color: #ff6b6b;
}

.action-button.favorited:hover {
  background-color: #ff5252;
  border-color: #ff5252;
}

.action-button.disabled {
  background-color: #f5f5f5;
  color: #999;
  cursor: not-allowed;
  border-color: #ddd;
}

.action-button.disabled:hover {
  background-color: #f5f5f5;
  border-color: #ddd;
}
</style> 