import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import * as favoritesApi from '../api/favorites';
import type { FavoriteItem } from '../api/favorites';
import { useAuthStore } from './auth';

// 用户收藏信息 (保持向后兼容)
export interface UserFavorite {
    userId: string;
    attractionId: number;
    createdAt: string;
}

export const useFavoritesStore = defineStore('favorites', () => {
    const favorites = ref<FavoriteItem[]>([]);
    const favoriteIds = ref<number[]>([]);
    const isLoading = ref(false);
    const error = ref<string | null>(null);

    // 从后端加载收藏数据
    const loadFavorites = async () => {
        const authStore = useAuthStore();
        if (!authStore.isAuthenticated) {
            favorites.value = [];
            favoriteIds.value = [];
            return;
        }

        isLoading.value = true;
        error.value = null;

        try {
            const response = await favoritesApi.getUserFavorites();
            if (response.success && response.favorites) {
                favorites.value = response.favorites;
                favoriteIds.value = response.favorites.map(f => f.attractionId);
            } else {
                console.warn('获取收藏列表失败:', response.message);
                favorites.value = [];
                favoriteIds.value = [];
                error.value = response.message || '获取收藏列表失败';
            }
        } catch (err) {
            console.error('加载收藏数据失败:', err);
            favorites.value = [];
            favoriteIds.value = [];
            error.value = '网络错误，请稍后重试';
        } finally {
            isLoading.value = false;
        }
    };

    // 加载收藏ID列表（轻量级）
    const loadFavoriteIds = async () => {
        const authStore = useAuthStore();
        if (!authStore.isAuthenticated) {
            favoriteIds.value = [];
            return;
        }

        try {
            const response = await favoritesApi.getUserFavoriteIds();
            if (response.success && response.favoriteIds) {
                favoriteIds.value = response.favoriteIds;
            }
        } catch (err) {
            console.error('加载收藏ID列表失败:', err);
        }
    };

    // 添加收藏
    const addToFavorites = async (userId: string, attractionId: number) => {
        const authStore = useAuthStore();
        if (!authStore.isAuthenticated) {
            error.value = '请先登录';
            return false;
        }

        try {
            const response = await favoritesApi.addFavorite(attractionId);
            if (response.success) {
                // 重新加载收藏数据
                await loadFavoriteIds();
                return true;
            } else {
                error.value = response.message || '添加收藏失败';
                return false;
            }
        } catch (err) {
            console.error('添加收藏失败:', err);
            error.value = '网络错误，请稍后重试';
            return false;
        }
    };

    // 取消收藏
    const removeFromFavorites = async (userId: string, attractionId: number) => {
        const authStore = useAuthStore();
        if (!authStore.isAuthenticated) {
            error.value = '请先登录';
            return false;
        }

        try {
            const response = await favoritesApi.removeFavorite(attractionId);
            if (response.success) {
                // 重新加载收藏数据
                await loadFavoriteIds();
                return true;
            } else {
                error.value = response.message || '取消收藏失败';
                return false;
            }
        } catch (err) {
            console.error('取消收藏失败:', err);
            error.value = '网络错误，请稍后重试';
            return false;
        }
    };

    // 检查是否已收藏
    const isFavorited = (userId: string, attractionId: number) => {
        return favoriteIds.value.includes(attractionId);
    };

    // 获取用户的收藏列表 (兼容旧接口)
    const getUserFavorites = (userId: string) => {
        return favorites.value.map(f => ({
            userId,
            attractionId: f.attractionId,
            createdAt: f.createdAt
        }));
    };

    // 获取用户收藏的景点ID列表
    const getUserFavoriteIds = computed(() => {
        return (userId: string) => {
            return favoriteIds.value;
        };
    });

    // 切换收藏状态
    const toggleFavorite = async (userId: string, attractionId: number) => {
        console.log('开始切换收藏状态:', { userId, attractionId });

        const authStore = useAuthStore();
        console.log('当前认证状态:', {
            isAuthenticated: authStore.isAuthenticated,
            token: authStore.token ? '存在' : '不存在',
            user: authStore.user
        });

        if (!authStore.isAuthenticated) {
            console.error('用户未登录，无法操作收藏');
            error.value = '请先登录';
            return false;
        }

        try {
            console.log('发送切换收藏API请求...');
            const response = await favoritesApi.toggleFavorite(attractionId);
            console.log('切换收藏API响应:', response);

            if (response.success) {
                // 重新加载收藏数据
                await loadFavoriteIds();
                console.log('收藏ID列表已更新:', favoriteIds.value);
                return true;
            } else {
                error.value = response.message || '操作失败';
                console.error('切换收藏失败:', error.value);
                return false;
            }
        } catch (err) {
            console.error('切换收藏状态失败:', err);
            error.value = '网络错误，请稍后重试';
            return false;
        }
    };

    // 获取收藏统计
    const getFavoriteStats = async (attractionId: number) => {
        try {
            const response = await favoritesApi.getAttractionFavoriteCount(attractionId);
            if (response.success && response.count !== undefined) {
                return response.count;
            }
            return 0;
        } catch (err) {
            console.error('获取收藏统计失败:', err);
            return 0;
        }
    };

    // 清理特定用户的收藏数据（注销时使用）
    const clearUserData = (userId: string) => {
        favorites.value = [];
        favoriteIds.value = [];
        error.value = null;
    };

    // 清理所有收藏数据（重置功能）
    const clearAllData = () => {
        favorites.value = [];
        favoriteIds.value = [];
        error.value = null;
    };

    // 清除错误信息
    const clearError = () => {
        error.value = null;
    };

    // 数据迁移函数：从localStorage迁移数据到后端
    const migrateFromLocalStorage = async () => {
        const authStore = useAuthStore();
        if (!authStore.isAuthenticated || !authStore.user) {
            return;
        }

        try {
            const stored = localStorage.getItem('travel-path-favorites');
            if (stored) {
                const localFavorites: UserFavorite[] = JSON.parse(stored);
                const userFavorites = localFavorites.filter(f => f.userId === authStore.user!.id);

                console.log(`开始迁移 ${userFavorites.length} 个收藏记录到后端...`);

                for (const favorite of userFavorites) {
                    try {
                        await favoritesApi.addFavorite(favorite.attractionId);
                    } catch (err) {
                        console.warn(`迁移收藏 ${favorite.attractionId} 失败:`, err);
                    }
                }

                // 迁移完成后清除localStorage数据
                localStorage.removeItem('travel-path-favorites');
                console.log('收藏数据迁移完成');

                // 重新加载数据
                await loadFavorites();
            }
        } catch (err) {
            console.error('迁移收藏数据失败:', err);
        }
    };

    return {
        favorites,
        favoriteIds,
        isLoading,
        error,
        addToFavorites,
        removeFromFavorites,
        isFavorited,
        getUserFavorites,
        getUserFavoriteIds,
        toggleFavorite,
        getFavoriteStats,
        clearUserData,
        clearAllData,
        clearError,
        loadFavorites,
        loadFavoriteIds,
        migrateFromLocalStorage
    };
}); 