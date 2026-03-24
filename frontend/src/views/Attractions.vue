<template>
  <div class="travel-recommendation-page">
    <!-- 顶部功能栏 -->
    <header class="top-function-bar">
      <!-- Logo Section -->
      <div class="logo-section">
        <router-link to="/" class="logo-link">
          <span class="logo-text">Travel Path</span>
        </router-link>
      </div>

      <!-- Search and Filter Section -->
      <div class="search-and-filters">
        <div class="search-section">
          <div class="search-container">
            <input v-model="searchKeyword" type="text" placeholder="搜索景点名称、类别或关键字..." class="search-input"
              @keyup.enter="performSearch">
            <button @click="performSearch" class="search-button">
              🔍 搜索
            </button>
          </div>
        </div>
        <div class="filter-controls">
          <div class="filter-group">
            <label>类型：</label>
            <select v-model="filterType" @change="onFilterChange" class="filter-select">
              <option value="">全部</option>
              <option value="scenic">景点</option>
              <option value="school">学校</option>
            </select>
          </div>
          <div class="filter-group">
            <label>排序：</label>
            <select v-model="sortMode" @change="onSortChange" class="filter-select">
              <option value="comprehensive">综合推荐</option>
              <option value="popularity">热度优先</option>
              <option value="rating">评价优先</option>
              <option v-if="auth.isAuthenticated" value="personal">个人推荐</option>
            </select>
          </div>
          <div class="filter-group" v-if="auth.isAuthenticated">
            <button 
              @click="toggleFavorites" 
              class="favorites-button"
              :class="{ 'active': showFavorites }"
            >
              ❤️ {{ showFavorites ? '返回推荐' : '我的收藏' }}
            </button>
          </div>
        </div>
      </div>

      <!-- 用户入口 -->
      <div class="user-section">
        <template v-if="auth.isAuthenticated && auth.user">
          <router-link :to="{ name: 'UserProfile' }" class="user-button user-profile-link">
            <span v-if="isUserAvatarUrl(auth.user.avatarUrl)" class="user-avatar-icon-wrapper">
              <img :src="auth.user.avatarUrl" alt="" class="user-avatar-icon-img">
            </span>
            <span v-else-if="auth.user.avatarUrl" class="user-avatar-icon-emoji">{{ auth.user.avatarUrl }}</span>
            <span v-else class="user-avatar-icon-default">👤</span>
            {{ auth.user.username }}
          </router-link>
          <button @click="handleLogout" class="user-button logout-button">登出</button>
        </template>
        <template v-else>
          <router-link :to="{ name: 'Login', query: { redirect: '/attractions' } }" class="user-button login-register-button">
            👤 登录/注册
          </router-link>
        </template>
      </div>
    </header>

    <!-- 主要内容区 -->
    <main class="main-content">
      <!-- 查询结果展示区 -->
      <section v-if="showSearchResults" class="search-results-section">
        <div class="section-header">
          <h2>🔍 搜索结果</h2>
          <span class="result-count">共 {{ searchResults.length }} 条结果</span>
        </div>
        <div class="results-grid">
          <div v-for="attraction in paginatedSearchResults" :key="attraction.id" class="attraction-card"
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
                  <span class="rating">⭐ {{ attraction.rating.toFixed(1) }}{{ attraction.ratingCount ? `(${attraction.ratingCount}人评价)` : '(0人评价)' }}</span>
                  <span class="popularity">🔥 {{ formatPopularity(attraction.popularity) }}</span>
                </div>
                <div class="location">📍 {{ attraction.location }}</div>
              </div>
              <div class="card-tags">
                <span v-for="tag in attraction.tags.slice(0, 3)" :key="tag" class="tag">
                  {{ tag }}
                </span>
                <!-- 个人推荐理由标签 -->
                <span v-if="sortMode === 'personal' && (attraction as any).matchReasons" 
                      v-for="reason in (attraction as any).matchReasons.slice(0, 2)" 
                      :key="reason" 
                      class="recommendation-reason">
                  {{ reason }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 合并后的推荐内容区 -->
      <div class="recommendation-sections" v-else>
        <section class="recommendation-section">
          <div class="section-header">
            <span class="update-info">
              {{ showFavorites ? `❤️ 我的收藏 (${displayedRecommendations.length} 个)` : `共 ${displayedRecommendations.length} 个符合条件的目的地` }}
            </span>
          </div>
          
          <!-- 个人兴趣展示区 -->
          <div v-if="sortMode === 'personal' && auth.user" class="user-interests-section">
            <div class="interests-header">
              <span class="interests-title">🎯 基于您的兴趣推荐</span>
            </div>
            <div class="interests-tags">
              <span class="interest-tag" v-for="tag in userInterestTags" :key="tag">
                {{ tag }}
              </span>
              <span v-if="userInterestTags.length === 0" class="no-interests">
                继续浏览和收藏景点，我们将为您提供更精准的个人推荐 ✨
              </span>
            </div>
          </div>
          <div class="results-grid">
            <div v-for="attraction in paginatedRecommendations" :key="attraction.id" class="attraction-card"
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
                    <span class="rating">⭐ {{ attraction.rating.toFixed(1) }}{{ attraction.ratingCount ? `(${attraction.ratingCount}人评价)` : '(0人评价)' }}</span>
                    <span class="popularity">🔥 {{ formatPopularity(attraction.popularity) }}</span>
                  </div>
                  <div class="location">📍 {{ attraction.location }}</div>
                </div>
                <div class="card-tags">
                  <span v-for="tag in attraction.tags.slice(0, 3)" :key="tag" class="tag">
                    {{ tag }}
                  </span>
                  <!-- 个人推荐理由标签 -->
                  <span v-if="sortMode === 'personal' && (attraction as any).matchReasons" 
                        v-for="reason in (attraction as any).matchReasons.slice(0, 2)" 
                        :key="reason" 
                        class="recommendation-reason">
                    {{ reason }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </section>
      </div>

      <!-- 分页控件 -->
      <div v-if="totalPages > 1" class="pagination-controls">
        <button @click="goToFirstPage" :disabled="currentPage === 1" class="pagination-button">
          首页
        </button>
        <button @click="prevPage" :disabled="currentPage === 1" class="pagination-button">
          上一页
        </button>
        <span class="page-info">第 {{ currentPage }} 页 / 共 {{ totalPages }} 页</span>
        <button @click="nextPage" :disabled="currentPage === totalPages" class="pagination-button">
          下一页
        </button>
        <button @click="goToLastPage" :disabled="currentPage === totalPages" class="pagination-button">
          尾页
        </button>
        <div class="page-jump">
          <input v-model.number="jumpPage" type="number" min="1" :max="totalPages" placeholder="页码" @keyup.enter="jumpToPage" class="page-input" />
          <button @click="jumpToPage" class="pagination-button jump-button">跳转</button>
        </div>
      </div>
    </main>
    <!-- 底部快捷栏 -->
    <footer class="bottom-bar">
    </footer>

    <!-- 详情模态框 -->
    <AttractionDetailModal 
      v-if="selectedAttraction" 
      :visible="isModalVisible" 
      :attraction="selectedAttraction" 
      @close="closeModal" 
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, nextTick } from 'vue';
import { useAttractionsStore, type Attraction } from '@/stores/attractions';
import { useAuthStore } from '../stores/auth';
import { useFavoritesStore } from '@/stores/favorites';
import { useUserInterestsStore } from '@/stores/userInterests';
import { useRouter } from 'vue-router';
import { gsap } from 'gsap';
import AttractionDetailModal from '@/components/AttractionDetailModal.vue';

const attractionsStore = useAttractionsStore();
const auth = useAuthStore();
const favoritesStore = useFavoritesStore();
const userInterestsStore = useUserInterestsStore();
const router = useRouter();

const isUserAvatarUrl = (avatarUrl?: string): boolean => {
  if (!avatarUrl) return false;
  const commonImageExtensions = [/\".png"/i, /\".jpg"/i, /\".jpeg"/i, /\".gif"/i, /\".webp"/i, /\".svg"/i];
  const isUrl = /^(http|https)/i.test(avatarUrl) || commonImageExtensions.some(ext => ext.test(avatarUrl));
  return isUrl && avatarUrl.length > 2;
};

const searchKeyword = ref('');
const filterType = ref('');
const sortMode = ref('comprehensive');

const searchResults = ref<Attraction[]>([]);
const showSearchResults = ref(false);
const showFavorites = ref(false);

const currentPage = ref(1);
const itemsPerPage = ref(9);
const jumpPage = ref<number | null>(null);

const selectedAttraction = ref<Attraction | null>(null);
const isModalVisible = ref(false);

const allRecommendations = computed(() => {
  if (showFavorites.value && auth.user) {
    // 显示收藏列表
    const favoriteIds = favoritesStore.getUserFavoriteIds(auth.user.id);
    const favoriteAttractions = attractionsStore.attractions.filter(a => favoriteIds.includes(a.id));
    return applySorting(favoriteAttractions);
  }
  
  let recommendations = [...attractionsStore.attractions];
  if (filterType.value) {
    recommendations = recommendations.filter(a => a.type === filterType.value);
  }
  return applySorting(recommendations);
});

const displayedRecommendations = computed(() => allRecommendations.value);
const paginatedRecommendations = computed(() => {
  const start = (currentPage.value - 1) * itemsPerPage.value;
  const end = start + itemsPerPage.value;
  return displayedRecommendations.value.slice(start, end);
});

const paginatedSearchResults = computed(() => {
  const start = (currentPage.value - 1) * itemsPerPage.value;
  const end = start + itemsPerPage.value;
  return searchResults.value.slice(start, end);
});

const totalPages = computed(() => {
  if (showSearchResults.value) {
    return Math.ceil(searchResults.value.length / itemsPerPage.value);
  }
  return Math.ceil(displayedRecommendations.value.length / itemsPerPage.value);
});

const formatPopularity = (popularity: number): string => {
  if (popularity >= 10000) return `${Math.floor(popularity / 1000)}W+次浏览`;
  if (popularity >= 1000) return `${Math.floor(popularity / 100) / 10}K+次浏览`;
  return `${popularity}次浏览`;
};

const applySorting = (attractions: Attraction[]): Attraction[] => {
  // 如果是个人推荐模式且用户已登录，使用个人化推荐算法
  if (sortMode.value === 'personal' && auth.user) {
    const personalizedResults = userInterestsStore.getPersonalizedRecommendations(
      auth.user.id, 
      attractions, 
      attractions.length // 获取全部结果，后续会分页
    );
    return personalizedResults;
  }

  // 传统排序方式
  const sorted = [...attractions];
  switch (sortMode.value) {
    case 'popularity':
      return sorted.sort((a, b) => b.popularity - a.popularity);
    case 'rating':
      return sorted.sort((a, b) => b.rating - a.rating);
    case 'comprehensive':
    default:
      return sorted.sort((a, b) => {
        const scoreA = a.rating * 0.6 + (a.popularity / 1000) * 0.4;
        const scoreB = b.rating * 0.6 + (b.popularity / 1000) * 0.4;
        return scoreB - scoreA;
      });
  }
};

const resetPageAndSearch = () => {
  currentPage.value = 1;
  searchResults.value = [];
  showSearchResults.value = false;
  showFavorites.value = false;
  searchKeyword.value = '';
};

const performSearch = () => {
  if (!searchKeyword.value.trim()) {
    resetPageAndSearch();
    return;
  }
  currentPage.value = 1;
  showFavorites.value = false; // 退出收藏模式
  searchResults.value = applySorting(
    attractionsStore.attractions.filter(attraction =>
      attraction.name.toLowerCase().includes(searchKeyword.value.toLowerCase()) ||
      attraction.tags.some(tag => tag.toLowerCase().includes(searchKeyword.value.toLowerCase()))
    )
  );
  showSearchResults.value = true;
  window.scrollTo(0, 0);
};

const onFilterChange = () => {
  currentPage.value = 1;
  showFavorites.value = false; // 退出收藏模式
  window.scrollTo(0, 0);
};

const onSortChange = () => {
  currentPage.value = 1;
  window.scrollTo(0, 0);
  if (showSearchResults.value) {
    searchResults.value = applySorting(searchResults.value);
  }
};

const viewDetails = (attraction: Attraction) => {
  selectedAttraction.value = attraction;
  
  if (auth.isAuthenticated && auth.user) {
    // 记录浏览行为（用于个人兴趣分析）
    userInterestsStore.recordViewBehavior(auth.user.id, attraction.id);
    // 增加热度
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
  }, 400);
};

const goToFirstPage = () => {
  if (currentPage.value > 1) {
    currentPage.value = 1;
    window.scrollTo(0, 0);
  }
};

const goToLastPage = () => {
  if (currentPage.value < totalPages.value) {
    currentPage.value = totalPages.value;
    window.scrollTo(0, 0);
  }
};

const jumpToPage = () => {
  if (jumpPage.value && jumpPage.value >= 1 && jumpPage.value <= totalPages.value) {
    currentPage.value = jumpPage.value;
    window.scrollTo(0, 0);
    jumpPage.value = null;
  } else {
    if (jumpPage.value !== null) {
      alert(`请输入 1 到 ${totalPages.value} 之间的有效页码`);
    }
    jumpPage.value = null;
  }
};

const nextPage = () => {
  if (currentPage.value < totalPages.value) {
    currentPage.value++;
    window.scrollTo(0, 0);
  }
};

const prevPage = () => {
  if (currentPage.value > 1) {
    currentPage.value--;
    window.scrollTo(0, 0);
  }
};

watch(filterType, () => {
  if (!showSearchResults.value) currentPage.value = 1;
});

watch(sortMode, () => {
});

watch(searchKeyword, (newKeyword) => {
  if (!newKeyword.trim() && showSearchResults.value) {
    resetPageAndSearch();
  }
});

const handleLogout = () => {
  auth.logout();
  router.push('/login');
};

const toggleFavorites = () => {
  showFavorites.value = !showFavorites.value;
  showSearchResults.value = false; // 关闭搜索结果
  searchKeyword.value = ''; // 清空搜索关键字
  currentPage.value = 1; // 重置页码
  window.scrollTo(0, 0);
};

// --- GSAP Animation for Cards ---
const animateCards = () => {
  nextTick(() => {
    const cards = document.querySelectorAll('.results-grid .attraction-card');
    if (cards.length > 0) {
      gsap.fromTo(cards, 
        { opacity: 0, y: 30, scale: 0.98 }, 
        { 
          opacity: 1, 
          y: 0, 
          scale: 1,
          duration: 0.5, 
          stagger: 0.08,
          ease: 'power3.out'
        }
      );
    }
  });
};

// --- GSAP Animation for Section Headers ---
const animateSectionHeader = () => {
  nextTick(() => {
    let elementsToAnimate = [];
    if (showSearchResults.value) {
      const searchHeaderH2 = document.querySelector(".search-results-section .section-header h2");
      const searchHeaderCount = document.querySelector(".search-results-section .section-header .result-count");
      if (searchHeaderH2) elementsToAnimate.push(searchHeaderH2);
      if (searchHeaderCount) elementsToAnimate.push(searchHeaderCount);
    } else {
      const recHeaderInfo = document.querySelector(".recommendation-section .section-header .update-info");
      if (recHeaderInfo) elementsToAnimate.push(recHeaderInfo);
    }

    if (elementsToAnimate.length > 0) {
      gsap.from(elementsToAnimate, { 
        duration: 0.6, 
        y: 20, 
        opacity: 0, 
        ease: "power3.out", 
        stagger: 0.1 
      });
    }
  });
};

// --- GSAP Animation for Card Hover ---
const setupCardHoverAnimations = () => {
  nextTick(() => {
      const cards = document.querySelectorAll('.attraction-card');
      cards.forEach(card => {
        const image = card.querySelector('.card-image img');
        const content = card.querySelector('.card-content');

        const tl = gsap.timeline({ paused: true });
        if (image) {
            tl.to(image, { scale: 1.08, duration: 0.3, ease: 'power2.out' }, 0);
        }
        if (content) {
            tl.to(content, { y: -8, duration: 0.3, ease: 'power2.out' }, 0);
        }

        card.addEventListener('mouseenter', () => tl.play());
        card.addEventListener('mouseleave', () => tl.reverse());
      });
  });
};

onMounted(async () => {
  window.scrollTo(0, 0);

  gsap.from(".top-function-bar", { duration: 0.7, y: -60, opacity: 0, ease: "power3.out" });
  gsap.from(".search-and-filters", { duration: 0.7, y: -40, opacity: 0, ease: "power3.out", delay: 0.2 });
  gsap.from(".main-content .recommendation-sections", { duration: 0.8, opacity: 0, y: 30, ease: "power3.out", delay: 0.4 });
  
  animateCards();
  animateSectionHeader();
  setupCardHoverAnimations();

  // 如果用户已登录，初始化收藏数据
  if (auth.isAuthenticated) {
    try {
      // 首先检查是否需要从localStorage迁移数据
      await favoritesStore.migrateFromLocalStorage();
      // 然后加载用户收藏数据
      await favoritesStore.loadFavoriteIds();
    } catch (error) {
      console.error('初始化收藏数据失败:', error);
    }
  }
});

watch([paginatedRecommendations, paginatedSearchResults], () => {
  animateCards();
  setupCardHoverAnimations();
}, { flush: 'post' });

watch(showSearchResults, (newValue, oldValue) => {
  if (newValue !== oldValue) {
    animateSectionHeader();
  }
  if (newValue) {
    gsap.from(".main-content .search-results-section", { duration: 0.5, opacity: 0, y: 20, ease: "power3.out" });
  } else {
    gsap.from(".main-content .recommendation-sections", { duration: 0.5, opacity: 0, y: 20, ease: "power3.out" });
  }

}, { flush: 'post' });

// 获取用户兴趣标签
const userInterestTags = computed(() => {
  if (!auth.user) return [];
  return userInterestsStore.getUserInterestTags(auth.user.id);
});

// 监听用户登录状态变化
watch(() => auth.isAuthenticated, async (isAuthenticated) => {
  if (isAuthenticated) {
    try {
      // 用户登录后，初始化收藏数据
      await favoritesStore.migrateFromLocalStorage();
      await favoritesStore.loadFavoriteIds();
    } catch (error) {
      console.error('登录后初始化收藏数据失败:', error);
    }
  } else {
    // 用户退出登录时，清理收藏数据
    favoritesStore.clearUserData('');
  }
});

</script>

<style scoped>
/* 全局样式 */
.travel-recommendation-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f0f6ff 0%, #e6f7f0 100%);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, 'Open Sans', 'Helvetica Neue', sans-serif;
}

/* 顶部功能栏 */
.top-function-bar {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  padding: 15px 25px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
}

.logo-section {
  flex-shrink: 0;
}

.logo-link {
  text-decoration: none;
}

.logo-text {
  font-size: 1.8em;
  font-weight: bold;
  color: #4CAF50;
  transition: color 0.3s ease;
}
.logo-text:hover {
  color: #388E3C;
}

.search-and-filters {
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
  min-width: 0;
}

.search-section {
  width: 100%;
  max-width: 600px;
}

.search-container {
  display: flex;
  width: 100%;
  gap: 10px;
}

.search-input {
  flex-grow: 1;
  padding: 12px 18px;
  border: 1px solid #dce0e6;
  border-radius: 25px;
  font-size: 15px;
  outline: none;
  transition: border-color 0.3s ease, box-shadow 0.3s ease;
}
.search-input:focus {
  border-color: #1abc9c;
  box-shadow: 0 0 0 3px rgba(26, 188, 156, 0.2);
}

.search-button {
  padding: 12px 22px;
  background: linear-gradient(135deg, #1abc9c, #16a085);
  color: white;
  border: none;
  border-radius: 25px;
  cursor: pointer;
  font-weight: 500;
  font-size: 15px;
  transition: all 0.3s ease;
}
.search-button:hover {
  background: linear-gradient(135deg, #16a085, #1abc9c);
  box-shadow: 0 2px 5px rgba(0,0,0,0.1);
  transform: translateY(-1px);
}

.filter-controls {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  justify-content: center;
  width: 100%;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-group label {
  font-weight: 400;
  color: #555e68;
  font-size: 14px;
}

.filter-select {
  padding: 8px 12px;
  border: 1px solid #dce0e6;
  border-radius: 6px;
  background: white;
  cursor: pointer;
  font-size: 14px;
  transition: border-color 0.3s ease;
  outline: none;
}
.filter-select:hover {
  border-color: #b0b8c1;
}
.filter-select option {
  background-color: #fff;
  color: #333;
}

.favorites-button {
  padding: 8px 16px;
  border: 1px solid #dce0e6;
  border-radius: 20px;
  background: white;
  color: #555e68;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
  outline: none;
  display: flex;
  align-items: center;
  gap: 6px;
}

.favorites-button:hover {
  border-color: #ff6b6b;
  background-color: #fff5f5;
  color: #ff6b6b;
}

.favorites-button.active {
  background-color: #ff6b6b;
  color: white;
  border-color: #ff6b6b;
}

.favorites-button.active:hover {
  background-color: #ff5252;
  border-color: #ff5252;
}

.user-section {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.user-button {
  padding: 9px 18px;
  border: 1px solid transparent;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  display: flex;
  align-items: center;
  gap: 6px;
  transition: all 0.3s ease;
}

.user-button.login-register-button {
  background-color: #1abc9c;
  color: white;
  border-color: #1abc9c;
}
.user-button.login-register-button:hover {
  background-color: #16a085;
  border-color: #16a085;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
}

.user-button.user-profile-link {
  background-color: #f0f2f5;
  color: #333e48;
  border-color: #e0e4e8;
  display: flex;
  align-items: center;
}
.user-button.user-profile-link:hover {
  background-color: #e4e8ed;
  border-color: #cdd2d8;
}

.user-button.logout-button {
  background-color: #e74c3c;
  color: white;
  border-color: #e74c3c;
}
.user-button.logout-button:hover {
  background-color: #c0392b;
  border-color: #c0392b;
}

.user-avatar-icon-wrapper {
  display: inline-block;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  overflow: hidden;
  margin-right: 6px;
  vertical-align: middle;
}
.user-avatar-icon-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.user-avatar-icon-emoji {
  margin-right: 6px;
  font-size: 1.2em;
  vertical-align: middle;
}
.user-avatar-icon-default {
  margin-right: 6px;
  vertical-align: middle;
}

.main-content {
  padding: 25px;
  max-width: 1320px;
  margin: 0 auto;
  padding-bottom: 60px;
}

@media (max-width: 1024px) {
  .top-function-bar {
    flex-direction: column;
    align-items: stretch;
    gap: 15px;
  }
  .search-and-filters {
    align-items: stretch;
    order: 2;
  }
  .search-section {
    max-width: none;
  }
  .filter-controls {
    justify-content: space-around;
  }
  .user-section {
    order: 1;
    align-self: flex-end;
  }
  .logo-section {
    order: 0;
    align-self: flex-start;
  }
}

@media (max-width: 768px) {
  .top-function-bar {
    padding: 15px;
  }
  .logo-text {
    font-size: 1.6em;
  }
  .search-and-filters {
    gap: 12px;
  }
  .search-input, .search-button, .filter-select {
    font-size: 14px;
    padding: 10px 15px; 
  }
  .search-button {
     padding: 10px 18px;
  }
  .filter-controls {
    gap: 10px;
  }
  .filter-group {
    flex-basis: calc(50% - 10px);
    font-size: 13px;
  }
  .filter-group label {
    font-size: 13px;
  }
  .user-button {
    padding: 8px 15px;
    font-size: 13px;
  }
  .user-section {
    width: 100%;
    justify-content: flex-end;
  }
   .logo-section { 
    width: 100%; 
    display: flex; 
    justify-content: center;
    margin-bottom: 10px;
  }
  .top-function-bar {
    align-items: center;
  }
  @media (max-width: 480px) {
    .filter-group {
      flex-basis: 100%;
    }
    .search-container {
        flex-direction: column;
        gap: 8px;
    }
    .search-button {
        width: 100%;
    }
  }
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 30px;
  padding: 0;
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
  width: 100%;
  padding-top: 0;
  overflow: hidden;
}
.card-image img {
  position: static;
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
  left: auto;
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
  text-transform: uppercase;
  box-shadow: 0 1px 3px rgba(0,0,0,0.2);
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
  line-height: 1.35;
}
.card-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 15px;
  font-size: unset;
  color: unset;
  flex-grow: 0;
}
.rating-info {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 0;
}
.rating, .popularity, .location {
  font-size: 0.9em;
  color: #555;
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: normal;
  margin-bottom: 0;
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

.recommendation-reason {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 5px 10px;
  border-radius: 12px;
  font-size: 0.75em;
  font-weight: 500;
  box-shadow: 0 2px 4px rgba(102, 126, 234, 0.3);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 25px;
  padding-bottom: 10px;
  border-bottom: 1px solid #eee;
}
.section-header h2 {
  margin: 0;
  font-size: 2em;
  color: #2c3e50;
  font-weight: 600;
}
.update-info,
.result-count {
  color: #7f8c8d;
  font-size: 0.95em;
}

.recommendation-section {
  background: #ffffff;
  border-radius: 16px;
  padding: 30px;
  margin-bottom: 35px;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.07);
}


.pagination-controls {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  margin-top: 40px;
  padding: 15px;
  background-color: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(5px);
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
  flex-wrap: wrap;
}
.pagination-button {
  padding: 10px 20px;
  background-color: #1e88e5;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: background-color 0.3s ease, transform 0.2s ease;
  font-size: unset;
}
.pagination-button:hover:not(:disabled) {
  background-color: #1565c0;
  transform: translateY(-1px);
}
.pagination-button:disabled {
  background-color: #e0e0e0;
  color: #9e9e9e;
  cursor: not-allowed;
}

.page-info {
  font-weight: 500;
  color: #333;
  margin: 0 5px;
}

.page-jump {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-input {
  width: 65px;
  padding: 9px;
  border-radius: 8px;
  border: 1px solid #ccc;
  text-align: center;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.page-input:focus {
  border-color: #1e88e5;
}

.page-input::-webkit-outer-spin-button,
.page-input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}
.page-input[type=number] {
  -moz-appearance: textfield;
}

.pagination-button.jump-button {
  padding: 10px 15px;
}

.bottom-bar {
  background: transparent;
  padding: 20px;
  text-align: center;
  border-top: none;
  font-size: unset;
  color: unset;
  margin-top: 0;
}

.user-interests-section {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #ffffff;
  border-radius: 12px;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.08);
}

.interests-header {
  margin-bottom: 10px;
  font-size: 1.2em;
  font-weight: 600;
  color: #2c3e50;
}

.interests-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.interest-tag {
  background: #f0f0f0;
  color: #666;
  padding: 5px 10px;
  border-radius: 12px;
  font-size: 0.8em;
}

.no-interests {
  color: #7f8c8d;
  font-size: 0.9em;
}

</style>
