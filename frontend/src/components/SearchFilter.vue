<template>
  <el-card class="search-filter" shadow="never">
    <div class="filter-section">
      <!-- 搜索框 -->
      <div class="search-box">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索景点/学校名称、地点、标签..."
          size="large"
          clearable
          @input="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
      </div>

      <!-- 快速类型筛选 -->
      <div class="quick-filters">
        <el-radio-group v-model="selectedType" @change="handleTypeChange" size="small">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="scenic">景点</el-radio-button>
          <el-radio-button label="school">学校</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 过滤器和排序 -->
      <div class="filter-controls">
        <div class="filter-group">
          <el-select
            v-model="selectedCategory"
            placeholder="选择类别"
            clearable
            size="default"
            @change="handleCategoryChange"
            class="category-select"
          >
            <el-option
              v-for="category in categories"
              :key="category"
              :label="category"
              :value="category"
            />
          </el-select>
        </div>

        <div class="sort-group">
          <el-select
            v-model="sortBy"
            @change="handleSortChange"
            size="default"
            class="sort-select"
          >
            <el-option label="按热度排序" value="popularity" />
            <el-option label="按评分排序" value="rating" />
            <el-option label="按名称排序" value="name" />
          </el-select>
          
          <el-button
            :icon="sortOrder === 'desc' ? SortDown : SortUp"
            @click="toggleSortOrder"
            size="default"
            class="sort-order-btn"
          >
            {{ sortOrder === 'desc' ? '降序' : '升序' }}
          </el-button>
        </div>
      </div>

      <!-- 统计信息 -->
      <div class="stats-info">
        <el-text type="info" size="small">
          找到 {{ totalCount }} 个结果
          <span v-if="hasFilters">
            （已应用筛选条件）
          </span>
        </el-text>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { Search, SortDown, SortUp } from '@element-plus/icons-vue'

interface Props {
  categories: string[]
  totalCount: number
}

interface Emits {
  searchChange: [keyword: string]
  categoryChange: [category: string]
  typeChange: [type: string]
  sortChange: [sortBy: string, sortOrder: string]
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const searchKeyword = ref('')
const selectedCategory = ref('')
const selectedType = ref('')
const sortBy = ref('popularity')
const sortOrder = ref<'asc' | 'desc'>('desc')

// 是否有活跃的筛选条件
const hasFilters = computed(() => {
  return !!(searchKeyword.value || selectedCategory.value || selectedType.value)
})

// 处理搜索
const handleSearch = () => {
  emit('searchChange', searchKeyword.value)
}

// 处理类别变化
const handleCategoryChange = () => {
  emit('categoryChange', selectedCategory.value)
}

// 处理类型变化
const handleTypeChange = () => {
  emit('typeChange', selectedType.value)
}

// 处理排序变化
const handleSortChange = () => {
  emit('sortChange', sortBy.value, sortOrder.value)
}

// 切换排序顺序
const toggleSortOrder = () => {
  sortOrder.value = sortOrder.value === 'desc' ? 'asc' : 'desc'
  emit('sortChange', sortBy.value, sortOrder.value)
}

// 重置所有筛选条件
const resetFilters = () => {
  searchKeyword.value = ''
  selectedCategory.value = ''
  selectedType.value = ''
  sortBy.value = 'popularity'
  sortOrder.value = 'desc'
  
  emit('searchChange', '')
  emit('categoryChange', '')
  emit('typeChange', '')
  emit('sortChange', 'popularity', 'desc')
}

// 暴露重置方法
defineExpose({
  resetFilters
})
</script>

<style scoped>
.search-filter {
  margin-bottom: 24px;
  border: 1px solid #e4e7ed;
}

.filter-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.search-box {
  width: 100%;
}

.quick-filters {
  display: flex;
  align-items: center;
  justify-content: center;
}

.filter-controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 12px;
}

.sort-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-select {
  min-width: 160px;
}

.sort-select {
  min-width: 140px;
}

.sort-order-btn {
  min-width: 80px;
}

.stats-info {
  text-align: center;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .filter-controls {
    flex-direction: column;
    align-items: stretch;
  }
  
  .filter-group,
  .sort-group {
    justify-content: center;
  }
  
  .category-select,
  .sort-select {
    min-width: auto;
    flex: 1;
  }
}
</style> 