<template>
  <div class="home">
    <!-- 顶部导航栏 -->
    <header class="header">
      <div class="header-content">
        <div class="logo">
          <span>Travel Path</span>
        </div>
        <el-menu :default-active="activeIndex" class="nav-menu" mode="horizontal" @select="handleSelect">
          <el-menu-item index="/">首页</el-menu-item>
          <el-menu-item index="/attractions">旅游推荐</el-menu-item>
          <el-menu-item index="/navigation">路线规划</el-menu-item>
          <el-menu-item index="/facilities">场所查询</el-menu-item>
          <el-menu-item index="/diary">旅游日记</el-menu-item>
        </el-menu>
        <div class="user-actions">
          <el-button v-if="!isLoggedIn" type="primary" @click="handleLogin">登录/注册</el-button>
          <el-dropdown v-else>
            <span class="user-info">
              <el-avatar :size="32" :src="isUserAvatarUrl ? userAvatar : undefined">
                <span v-if="!isUserAvatarUrl && userAvatar" class="emoji-avatar-text">{{ userAvatar }}</span>
              </el-avatar>
              <span class="username">{{ username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="navigateTo('/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主视觉区域 -->
    <section class="banner">
      <el-carousel :interval="4000" type="card" height="400px">
        <el-carousel-item v-for="item in banners" :key="item.id">
          <img :src="item.image" :alt="item.title" />
          <div class="banner-content">
            <h2>{{ item.title }}</h2>
            <p>{{ item.description }}</p>
          </div>
        </el-carousel-item>
      </el-carousel>
      <div class="search-section">
        <div class="search-container">
          <div class="search-box">
            <h3 class="search-title">探索你的旅程</h3>

            <el-form class="search-form" @submit.prevent="handleSearch">
              <el-row :gutter="15">
                <el-col :span="6">
                  <el-form-item>
                    <el-select v-model="searchType" placeholder="选择搜索类型" class="search-select">
                      <el-option label="景点/学校" value="attraction">
                        <div class="search-option">
                          <el-icon>
                            <Location />
                          </el-icon>
                          <span>景点/学校</span>
                        </div>
                      </el-option>
                      <el-option label="服务设施" value="facility">
                        <div class="search-option">
                          <el-icon>
                            <Shop />
                          </el-icon>
                          <span>服务设施</span>
                        </div>
                      </el-option>
                      <el-option label="旅游日记" value="diary">
                        <div class="search-option">
                          <el-icon>
                            <Notebook />
                          </el-icon>
                          <span>旅游日记</span>
                        </div>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item>
                    <el-input v-model="searchQuery" :placeholder="getSearchPlaceholder()" class="search-input"
                      clearable>
                      <template #prefix>
                        <el-icon>
                          <Search />
                        </el-icon>
                      </template>
                    </el-input>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-button type="primary" class="search-button" @click="handleSearch" :disabled="!searchQuery.trim()">
                    搜索
                  </el-button>
                </el-col>
              </el-row>
            </el-form>
          </div>
        </div>
      </div>
    </section>

    <!-- 核心功能快捷入口 -->
    <section class="quick-access">
      <div class="access-grid">
        <div class="access-card" @click="navigateTo('/attractions')">
          <el-icon>
            <Search />
          </el-icon>
          <h3>旅游推荐</h3>
          <p>按热度/评价筛选景点/学校，发现你的专属目的地</p>
        </div>
        <div class="access-card" @click="navigateTo('/navigation')">
          <el-icon>
            <MapLocation />
          </el-icon>
          <h3>路线规划</h3>
          <p>输入起点和终点，生成最优导航路线（支持多景点规划）</p>
        </div>
        <div class="access-card" @click="navigateTo('/facilities')">
          <el-icon>
            <Location />
          </el-icon>
          <h3>场所查询</h3>
          <p>查找附近设施（卫生间/超市/美食），按距离排序</p>
        </div>
        <div class="access-card" @click="navigateTo('/diary')">
          <el-icon>
            <Notebook />
          </el-icon>
          <h3>旅游日记</h3>
          <p>记录旅程点滴，浏览他人游记</p>
        </div>
      </div>
    </section>

    <!-- 热门推荐模块 -->
    <section class="hot-recommendations">
      <div class="section-title">
        <h2>🔥 热门景点/学校</h2>
        <el-button type="text" @click="navigateTo('/attractions')">查看更多</el-button>
      </div>
      <div v-if="attractionsStore.loading" class="loading-placeholder">
        <p>正在加载热门推荐...</p>
      </div>
      <div v-else class="results-grid">
        <div v-for="attraction in hotAttractions" :key="attraction.id" class="attraction-card"
          @click="viewDetails(attraction)">
          <div class="card-image">
            <img :src="attraction.imageUrl" :alt="attraction.name" />
            <div class="card-badges">
              <span class="type-badge" :class="attraction.type">
                {{ attraction.type === 'scenic' ? '景点' : '学校' }}
              </span>
            </div>
          </div>
          <div class="card-content">
            <h3 class="card-title">{{ attraction.name }}</h3>
            <div class="card-info">
              <div class="rating-info">
                <span class="rating">⭐ {{ attraction.rating }}</span>
                <span class="popularity">🔥 {{ formatPopularity(attraction.popularity) }}</span>
              </div>
              <div class="location">📍 {{ attraction.location }}</div>
              <div class="category">🏷️ {{ attraction.category }}</div>
            </div>
            <div class="card-tags">
              <span v-for="tag in attraction.tags.slice(0, 3)" :key="tag" class="tag">
                {{ tag }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 热门日记等其他模块 -->
    <section class="other-recommendations">
      <div class="section-title">
        <h2>📚 热门旅游日记</h2>
        <el-button type="text">查看更多</el-button>
      </div>
      <el-carousel :interval="4000" height="300px">
        <el-carousel-item v-for="group in groupedDiaries" :key="group.id">
          <div class="diary-group">
            <div v-for="diary in group.items" :key="diary.id" class="diary-card"
              @click="navigateTo(`/diary/${diary.id}`)">
              <img :src="diary.cover" :alt="diary.title" />
              <div class="diary-info">
                <h3>{{ diary.title }}</h3>
                <p class="destination">{{ diary.destination }}</p>
                <div class="meta">
                  <span class="views">{{ diary.views }}次浏览</span>
                  <el-rate v-model="diary.rating" disabled />
                </div>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </section>
  </div>
  
  <AttractionDetailModal 
    v-if="selectedAttraction" 
    :visible="isModalVisible" 
    :attraction="selectedAttraction" 
    @close="closeModal" 
  />
</template>

<script setup lang="ts">
import { ref, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useAttractionsStore, type Attraction } from '../stores/attractions'
import AttractionDetailModal from '@/components/AttractionDetailModal.vue';
import {
  Search,
  MapLocation,
  Location,
  Notebook,
  Shop
} from '@element-plus/icons-vue'

// 导入banner图片
import banner1 from '@/assets/images/banners/banner1.png'
import banner2 from '@/assets/images/banners/banner2.png'
import banner3 from '@/assets/images/banners/banner3.png'

const router = useRouter()
const authStore = useAuthStore()
const attractionsStore = useAttractionsStore()

// 导航状态
const activeIndex = ref('/')
const isLoggedIn = computed(() => authStore.isAuthenticated)
const username = computed(() => authStore.user?.username || '')
const userAvatar = computed(() => authStore.user?.avatarUrl || '')

// Helper to check if avatar is a URL or Emoji
const isUserAvatarUrl = computed(() => {
  const avatar = userAvatar.value;
  if (!avatar) return false; // No avatar or empty string
  const commonImageExtensions = [/\".png"/i, /\".jpg"/i, /\".jpeg"/i, /\".gif"/i, /\".webp"/i, /\".svg"/i];
  const isUrl = /^(http|https)/i.test(avatar) || commonImageExtensions.some(ext => ext.test(avatar));
  // If it's not a URL and has a short length, assume it could be an emoji.
  // For Element Plus avatar, if it's not a URL, we want to use the slot.
  return isUrl;
});

// 搜索相关
const searchQuery = ref('')
const searchType = ref('attraction')

// 模态框相关
const selectedAttraction = ref<Attraction | null>(null);
const isModalVisible = ref(false);

const viewDetails = (attraction: Attraction) => {
  selectedAttraction.value = attraction;
  if (authStore.isAuthenticated) {
    attractionsStore.incrementPopularity(attraction.id);
  }
  nextTick(() => {
    isModalVisible.value = true;
  });
};

const closeModal = () => {
  isModalVisible.value = false;
  setTimeout(() => {
    selectedAttraction.value = null;
  }, 400); // 等待关闭动画完成
};

// 获取热门景点数据 (使用优化的Top-K算法)
// 这里展示了项目核心算法：不经过完全排序即可获得前K个最热门景点
const hotAttractions = computed(() => {
  // 调用attractions store中实现的Top-K算法
  // 该算法使用QuickSelect，时间复杂度 O(n)，避免了完全排序的 O(n log n)
  return attractionsStore.popularAttractions.slice(0, 4)
})

const formatPopularity = (popularity: number): string => {
  if (popularity >= 10000) return `${Math.floor(popularity / 1000)}W+次浏览`;
  if (popularity >= 1000) return `${Math.floor(popularity / 100) / 10}K+次浏览`;
  return `${popularity}次浏览`;
};

// 轮播图数据
const banners = [
  {
    id: 1,
    image: banner1,
    title: '🎯 发现专属于你的旅行',
    description: '根据你的兴趣和评价偏好，精准推荐最适合的景点和学校'
  },
  {
    id: 2,
    image: banner2,
    title: '🚀 一键规划完美路线',
    description: '无论单点还是多地，都能为你规划最省时省力的游览路线'
  },
  {
    id: 3,
    image: banner3,
    title: '📱 随时找到身边服务',
    description: '轻松查找附近美食、卫生间等设施，让旅途更便捷'
  }
]

// 热门景点数据
const attractions = [
  {
    id: 1,
    name: '北京大学',
    image: 'https://cube.elemecdn.com/6/94/4d3ea53c084bad6931a56d5158a48jpeg.jpeg',
    rating: 4.8,
    views: 1000
  },
  {
    id: 2,
    name: '清华大学',
    image: 'https://cube.elemecdn.com/6/94/4d3ea53c084bad6931a56d5158a48jpeg.jpeg',
    rating: 4.7,
    views: 950
  },
  {
    id: 3,
    name: '故宫博物院',
    image: 'https://cube.elemecdn.com/6/94/4d3ea53c084bad6931a56d5158a48jpeg.jpeg',
    rating: 4.9,
    views: 1500
  },
  {
    id: 4,
    name: '颐和园',
    image: 'https://cube.elemecdn.com/6/94/4d3ea53c084bad6931a56d5158a48jpeg.jpeg',
    rating: 4.6,
    views: 850
  }
]

// 热门日记数据
const diaries = [
  {
    id: 1,
    title: '清华园一日游',
    cover: 'https://cube.elemecdn.com/e/fd/0fc7d20532fdaf769a25683617711jpeg.jpeg',
    destination: '清华大学',
    views: 500,
    rating: 4.5
  },
  {
    id: 2,
    title: '北大校园漫步',
    cover: 'https://cube.elemecdn.com/e/fd/0fc7d20532fdaf769a25683617711jpeg.jpeg',
    destination: '北京大学',
    views: 450,
    rating: 4.3
  },
  {
    id: 3,
    title: '故宫探秘之旅',
    cover: 'https://cube.elemecdn.com/e/fd/0fc7d20532fdaf769a25683617711jpeg.jpeg',
    destination: '故宫博物院',
    views: 800,
    rating: 4.8
  },
  {
    id: 4,
    title: '颐和园赏荷记',
    cover: 'https://cube.elemecdn.com/e/fd/0fc7d20532fdaf769a25683617711jpeg.jpeg',
    destination: '颐和园',
    views: 350,
    rating: 4.2
  }
]

// 计算属性：分组显示景点和日记
const groupedAttractions = computed(() => {
  const groups = []
  for (let i = 0; i < attractions.length; i += 4) {
    groups.push({
      id: i / 4,
      items: attractions.slice(i, i + 4)
    })
  }
  return groups
})

const groupedDiaries = computed(() => {
  const groups = []
  for (let i = 0; i < diaries.length; i += 4) {
    groups.push({
      id: i / 4,
      items: diaries.slice(i, i + 4)
    })
  }
  return groups
})

// 方法
const handleSelect = (key: string) => {
  router.push(key)
}

const handleLogin = () => {
  router.push({ name: 'Login', query: { redirect: router.currentRoute.value.fullPath } })
}

const handleLogout = () => {
  authStore.logout()
  router.push('/')
}

const handleSearch = () => {
  if (searchQuery.value.trim()) {
    router.push({
      path: '/search',
      query: {
        q: searchQuery.value,
        type: searchType.value
      }
    })
  }
}

const handleTagClick = (tag: string) => {
  searchQuery.value = tag
  handleSearch()
}

const navigateTo = (path: string) => {
  router.push(path)
}

const getSearchPlaceholder = () => {
  switch (searchType.value) {
    case 'attraction':
      return '搜索景点、学校'
    case 'facility':
      return '搜索服务设施'
    case 'diary':
      return '搜索旅游日记'
    default:
      return '搜索景点、学校、美食或日记...'
  }
}
</script>

<style scoped>
.home {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  z-index: 1000;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  height: 60px;
  display: flex;
  align-items: center;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.logo span {
  font-size: 1.5em;
  font-weight: bold;
  color: #4CAF50;
}

.nav-menu {
  border-bottom: none;
  height: 60px;
  display: flex;
  align-items: center;
  flex: 1;
  justify-content: center;
}

.nav-menu :deep(.el-menu--horizontal) {
  border-bottom: none;
}

.nav-menu :deep(.el-menu--horizontal > .el-menu-item) {
  height: 60px;
  line-height: 60px;
  border-bottom: none !important;
}

.nav-menu :deep(.el-menu--horizontal > .el-sub-menu) {
  height: 60px;
  line-height: 60px;
  border-bottom: none !important;
}

.nav-menu :deep(.el-menu--horizontal > .el-sub-menu .el-sub-menu__title) {
  height: 60px;
  line-height: 60px;
  border-bottom: none !important;
}

.nav-menu :deep(.el-menu--horizontal > .el-menu-item.is-active) {
  border-bottom: none !important;
}

.nav-menu :deep(.el-menu--horizontal > .el-menu-item.is-active::after) {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 20px;
  height: 2px;
  background-color: #4CAF50;
}

.user-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.username {
  font-size: 0.9em;
  color: #606266;
}

.banner {
  margin-top: 60px;
  position: relative;
}

/* 轮播图样式 */
.banner :deep(.el-carousel) {
  overflow: visible;
  /* 确保卡片模式的阴影和变换效果可见 */
}

.banner :deep(.el-carousel__item) {
  /* 让Element Plus处理卡片模式的布局，减少自定义样式 */
  border-radius: 8px;
  overflow: hidden;
}

.banner :deep(.el-carousel__item img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
  display: block;
}

.banner-content {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 20px;
  background: linear-gradient(transparent, rgba(0, 0, 0, 0.7));
  color: #fff;
  z-index: 10;
  /* 提高z-index确保文字在最上层 */
}

.search-section {
  padding: 40px 20px;
  background: #f5f5f5;
}

.search-container {
  max-width: 900px;
  margin: 0 auto;
}

.search-box {
  background: #fff;
  padding: 25px;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.search-title {
  font-size: 1.5em;
  font-weight: bold;
  margin-bottom: 20px;
  color: #4CAF50;
  text-align: center;
}

.search-form {
  margin-bottom: 0;
}

.search-select {
  width: 100%;
}

.search-option {
  display: flex;
  align-items: center;
  gap: 8px;
}

.search-input {
  width: 100%;
}

.search-button {
  width: 100%;
  height: 40px;
  font-weight: bold;
  background-color: #4CAF50;
  border-color: #4CAF50;
}

.search-button:hover {
  background-color: #388E3C;
  border-color: #388E3C;
}

.quick-access {
  padding: 40px 20px 60px;
  background: #f5f5f5;
}

.access-grid {
  max-width: 1200px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.access-card {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
}

.access-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.access-card .el-icon {
  font-size: 2em;
  color: #4CAF50;
  margin-bottom: 10px;
}

.hot-recommendations {
  padding-bottom: 2rem;
}

.section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 30px;
}

.attraction-card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.08);
  cursor: pointer;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  display: flex;
  flex-direction: column;
}
.attraction-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.12);
}

.card-image {
  position: relative;
  height: 200px;
  overflow: hidden;
}
.card-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}
.attraction-card:hover .card-image img {
  transform: scale(1.05);
}

.card-badges {
  position: absolute;
  top: 12px;
  right: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.type-badge {
  background: rgba(0, 0, 0, 0.65);
  color: white;
  padding: 6px 12px;
  border-radius: 15px;
  font-size: 0.8em;
  font-weight: 600;
}
.type-badge.scenic { background: #4caf50; }
.type-badge.school { background: #2196f3; }

.card-content {
  padding: 20px;
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.card-title {
  margin: 0 0 12px 0;
  font-size: 1.25em;
  font-weight: 600;
  color: #34495e;
}
.card-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 15px;
}
.rating-info {
  display: flex;
  gap: 12px;
  align-items: center;
}
.rating, .popularity, .location, .category {
  font-size: 0.9em;
  color: #555;
  display: flex;
  align-items: center;
  gap: 6px;
}

.card-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: auto;
}
.tag {
  background: #f0f0f0;
  color: #666;
  padding: 5px 10px;
  border-radius: 12px;
  font-size: 0.8em;
}

.hot-recommendations .loading-placeholder {
  height: 300px;
  display: flex;
  justify-content: center;
  align-items: center;
  color: #909399;
  background-color: #fafafa;
  border-radius: 4px;
}

/* 从 Attractions.vue 复制并调整的样式 */
.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 30px;
}

.attraction-card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.08);
  cursor: pointer;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  display: flex;
  flex-direction: column;
}
.attraction-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.12);
}

.card-image {
  position: relative;
  height: 200px;
  overflow: hidden;
}
.card-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}
.attraction-card:hover .card-image img {
  transform: scale(1.05);
}

.card-badges {
  position: absolute;
  top: 12px;
  right: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.type-badge {
  background: rgba(0, 0, 0, 0.65);
  color: white;
  padding: 6px 12px;
  border-radius: 15px;
  font-size: 0.8em;
  font-weight: 600;
}
.type-badge.scenic { background: #4caf50; }
.type-badge.school { background: #2196f3; }

.card-content {
  padding: 20px;
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.card-title {
  margin: 0 0 12px 0;
  font-size: 1.25em;
  font-weight: 600;
  color: #34495e;
}
.card-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 15px;
}
.rating-info {
  display: flex;
  gap: 12px;
  align-items: center;
}
.rating, .popularity, .location, .category {
  font-size: 0.9em;
  color: #555;
  display: flex;
  align-items: center;
  gap: 6px;
}

.card-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: auto;
}
.tag {
  background: #f0f0f0;
  color: #666;
  padding: 5px 10px;
  border-radius: 12px;
  font-size: 0.8em;
}

.emoji-avatar-text {
  font-size: 1.2em; /* Adjust size as needed for el-avatar */
  line-height: 32px; /* Center emoji in el-avatar */
}
</style>