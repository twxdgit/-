<template>
  <el-card class="attraction-card" shadow="hover" @click="$emit('click', attraction)">
    <template #header>
      <div class="card-header">
        <h3 class="attraction-name">{{ attraction.name }}</h3>
        <el-tag :type="attraction.type === 'scenic' ? 'success' : 'primary'" size="small">
          {{ attraction.type === 'scenic' ? '景点' : '学校' }}
        </el-tag>
      </div>
    </template>
    
    <div class="card-content">
      <div class="image-container">
        <el-image 
          :src="attraction.imageUrl" 
          :alt="attraction.name"
          fit="cover"
          class="attraction-image"
          loading="lazy"
        />
        <div class="price-badge" v-if="attraction.price && attraction.price > 0">
          ¥{{ attraction.price }}
        </div>
        <div class="price-badge free" v-else>
          免费
        </div>
      </div>
      
      <div class="info-section">
        <div class="location">
          <el-icon><LocationFilled /></el-icon>
          {{ attraction.location }}
        </div>
        
        <div class="rating-section">
          <el-rate
            v-model="attraction.rating"
            disabled
            show-score
            text-color="#ff9900"
            size="small"
          />
          <span v-if="userRating > 0" class="user-rating-indicator">
            您评价了 {{ userRating }} 星
          </span>
          <span class="popularity">热度: {{ attraction.popularity }}</span>
        </div>
        
        <p class="description">{{ attraction.description }}</p>
        
        <div class="tags">
          <el-tag
            v-for="tag in attraction.tags.slice(0, 3)"
            :key="tag"
            size="small"
            class="tag"
          >
            {{ tag }}
          </el-tag>
        </div>
        
        <div class="facilities" v-if="attraction.facilities && attraction.facilities.length > 0">
          <div class="facility-title">设施服务：</div>
          <div class="facility-list">
            <span
              v-for="facility in attraction.facilities.slice(0, 4)"
              :key="facility"
              class="facility-item"
            >
              {{ facility }}
            </span>
            <span v-if="attraction.facilities.length > 4" class="more-facilities">
              等{{ attraction.facilities.length }}项
            </span>
          </div>
        </div>
        
        <div class="time-info">
          <el-icon><Clock /></el-icon>
          开放时间: {{ attraction.openTime }}
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { LocationFilled, Clock } from '@element-plus/icons-vue'
import type { Attraction } from '@/stores/attractions'
import { useAuthStore } from '@/stores/auth'
import { computed, onMounted, ref } from 'vue'
import axios from 'axios'

interface Props {
  attraction: Attraction
}

const props = defineProps<Props>()
defineEmits<{
  click: [attraction: Attraction]
}>()

const auth = useAuthStore()
const userRating = ref(0)

// 获取用户对该景点的评分
const fetchUserRating = async () => {
  if (!auth.isAuthenticated || !auth.user) return;
  
  try {
    const response = await axios.get(`/api/attractions/${props.attraction.id}/user-rating`, {
      headers: {
        Authorization: `Bearer ${auth.token}`
      }
    });
    
    if (response.data.success && response.data.data.userRating) {
      userRating.value = response.data.data.userRating.score;
    } else {
      // 如果后端没有评分数据，尝试使用前端缓存数据
      const cachedRating = props.attraction.ratingData?.find(r => r.userId === auth.user?.id);
      userRating.value = cachedRating ? cachedRating.score : 0;
    }
  } catch (error) {
    console.error('获取用户评分失败:', error);
    // 尝试使用前端缓存数据作为备选
    const cachedRating = props.attraction.ratingData?.find(r => r.userId === auth.user?.id);
    userRating.value = cachedRating ? cachedRating.score : 0;
  }
};

onMounted(() => {
  if (auth.isAuthenticated) {
    fetchUserRating();
  }
});
</script>

<style scoped>
.attraction-card {
  cursor: pointer;
  transition: all 0.3s ease;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.attraction-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.15);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.attraction-name {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #2c3e50;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  margin-right: 12px;
}

.card-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.image-container {
  position: relative;
  margin-bottom: 16px;
}

.attraction-image {
  width: 100%;
  height: 200px;
  border-radius: 8px;
  object-fit: cover;
}

.price-badge {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(255, 107, 107, 0.9);
  color: white;
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.price-badge.free {
  background: rgba(103, 194, 58, 0.9);
}

.info-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.location {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 14px;
}

.rating-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.popularity {
  font-size: 12px;
  color: #999;
  background: #f5f5f5;
  padding: 2px 8px;
  border-radius: 10px;
}

.description {
  margin: 0;
  color: #666;
  font-size: 14px;
  line-height: 1.5;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  text-overflow: ellipsis;
}

.tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.tag {
  font-size: 12px;
}

.facilities {
  border-top: 1px solid #f0f0f0;
  padding-top: 8px;
}

.facility-title {
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}

.facility-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.facility-item {
  font-size: 11px;
  color: #666;
  background: #f8f9fa;
  padding: 2px 6px;
  border-radius: 8px;
  border: 1px solid #e9ecef;
}

.more-facilities {
  font-size: 11px;
  color: #999;
  font-style: italic;
}

.time-info {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 12px;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}

.user-rating-indicator {
  font-size: 12px;
  color: #ff9900;
  background-color: #fff8e6;
  padding: 2px 8px;
  border-radius: 10px;
  margin-right: 8px;
  border: 1px solid #ffe7ba;
}
</style> 