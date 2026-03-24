import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import type { Attraction } from './attractions';
import { useAuthStore } from './auth';
import { useFavoritesStore } from './favorites';

// ========== 用户行为数据接口 ==========
interface UserBehavior {
    userId: string;
    attractionId: number;
    action: 'view' | 'favorite' | 'rating' | 'unfavorite';
    value?: number; // 用于评分行为
    timestamp: string;
}

// ========== 用户兴趣画像接口 ==========
interface UserInterestProfile {
    userId: string;
    tagPreferences: Record<string, number>; // 标签偏好权重
    averageRating: number; // 用户平均评分
    totalInteractions: number; // 总交互次数
    lastUpdated: string;
}

// ========== 个人化推荐结果接口 ==========
interface PersonalizedAttraction extends Attraction {
    personalScore: number; // 个人化推荐分数
    matchReasons: string[]; // 推荐理由
}

export const useUserInterestsStore = defineStore('userInterests', () => {
    // ========== 状态管理 ==========
    const userBehaviors = ref<UserBehavior[]>([]);
    const userProfiles = ref<Record<string, UserInterestProfile>>({});

    // ========== 本地存储键名 ==========
    const BEHAVIORS_STORAGE_KEY = 'travel-path-user-behaviors';
    const PROFILES_STORAGE_KEY = 'travel-path-user-profiles';

    // ========== 数据持久化 ==========
    const loadData = () => {
        try {
            const behaviorData = localStorage.getItem(BEHAVIORS_STORAGE_KEY);
            const profileData = localStorage.getItem(PROFILES_STORAGE_KEY);

            if (behaviorData) {
                userBehaviors.value = JSON.parse(behaviorData);
            }
            if (profileData) {
                userProfiles.value = JSON.parse(profileData);
            }
        } catch (error) {
            console.error('加载用户兴趣数据失败:', error);
        }
    };

    const saveData = () => {
        try {
            localStorage.setItem(BEHAVIORS_STORAGE_KEY, JSON.stringify(userBehaviors.value));
            localStorage.setItem(PROFILES_STORAGE_KEY, JSON.stringify(userProfiles.value));
        } catch (error) {
            console.error('保存用户兴趣数据失败:', error);
        }
    };

    // ========== 用户行为记录 ==========

    // 记录浏览行为
    const recordViewBehavior = (userId: string, attractionId: number) => {
        // 避免短时间内重复记录同一景点的浏览
        const recentView = userBehaviors.value.find(b =>
            b.userId === userId &&
            b.attractionId === attractionId &&
            b.action === 'view' &&
            new Date().getTime() - new Date(b.timestamp).getTime() < 30000 // 30秒内不重复记录
        );

        if (!recentView) {
            userBehaviors.value.push({
                userId,
                attractionId,
                action: 'view',
                timestamp: new Date().toISOString()
            });
            saveData();
            updateUserProfile(userId);
        }
    };

    // 记录收藏行为
    const recordFavoriteBehavior = (userId: string, attractionId: number, isFavorite: boolean) => {
        userBehaviors.value.push({
            userId,
            attractionId,
            action: isFavorite ? 'favorite' : 'unfavorite',
            timestamp: new Date().toISOString()
        });
        saveData();
        updateUserProfile(userId);
    };

    // 记录评分行为
    const recordRatingBehavior = (userId: string, attractionId: number, rating: number) => {
        userBehaviors.value.push({
            userId,
            attractionId,
            action: 'rating',
            value: rating,
            timestamp: new Date().toISOString()
        });
        saveData();
        updateUserProfile(userId);
    };

    // ========== 用户兴趣画像构建 ==========

    const updateUserProfile = (userId: string) => {
        // 获取用户的所有行为数据
        const userActions = userBehaviors.value.filter(b => b.userId === userId);

        if (userActions.length === 0) {
            return;
        }

        // 初始化用户画像
        const profile: UserInterestProfile = {
            userId,
            tagPreferences: {},
            averageRating: 0,
            totalInteractions: userActions.length,
            lastUpdated: new Date().toISOString()
        };

        // 分析用户偏好（需要景点数据，这里先占位）
        // 实际计算会在getPersonalizedRecommendations中进行
        userProfiles.value[userId] = profile;
        saveData();
    };

    // ========== 核心推荐算法：基于内容的个性化推荐 ==========

    const getPersonalizedRecommendations = (
        userId: string,
        attractions: Attraction[],
        limit: number = 10
    ): PersonalizedAttraction[] => {

        // 1. 获取用户行为数据
        const userActions = userBehaviors.value.filter(b => b.userId === userId);

        if (userActions.length === 0) {
            // 新用户：返回热门推荐
            return attractions
                .map(a => ({ ...a, personalScore: a.popularity * 0.6 + a.rating * 40, matchReasons: ['热门推荐'] }))
                .sort((a, b) => b.personalScore - a.personalScore)
                .slice(0, limit);
        }

        // 2. 构建用户兴趣画像
        const interestProfile = buildUserInterestProfile(userId, userActions, attractions);

        // 3. 为每个景点计算个人化分数
        const personalizedAttractions = attractions.map(attraction => {
            const { score, reasons } = calculatePersonalScore(attraction, interestProfile, userActions);
            return {
                ...attraction,
                personalScore: score,
                matchReasons: reasons
            } as PersonalizedAttraction;
        });

        // 4. 排序并返回Top-K结果
        return personalizedAttractions
            .sort((a, b) => b.personalScore - a.personalScore)
            .slice(0, limit);
    };

    // ========== 用户兴趣画像构建算法 ==========

    const buildUserInterestProfile = (
        userId: string,
        userActions: UserBehavior[],
        attractions: Attraction[]
    ): UserInterestProfile => {

        const profile: UserInterestProfile = {
            userId,
            tagPreferences: {},
            averageRating: 0,
            totalInteractions: userActions.length,
            lastUpdated: new Date().toISOString()
        };

        let totalRating = 0;
        let ratingCount = 0;

        // 分析每个用户行为
        userActions.forEach(action => {
            const attraction = attractions.find(a => a.id === action.attractionId);
            if (!attraction) return;

            // 根据行为类型分配权重
            let weight = 0;
            switch (action.action) {
                case 'favorite':
                    weight = 3.0; // 收藏权重最高
                    break;
                case 'rating':
                    if (action.value && action.value >= 4) {
                        weight = 2.5; // 高评分权重高
                    } else if (action.value && action.value >= 3) {
                        weight = 1.0; // 中等评分权重一般
                    } else {
                        weight = -1.0; // 低评分负权重
                    }
                    totalRating += action.value || 0;
                    ratingCount++;
                    break;
                case 'view':
                    weight = 0.5; // 浏览权重较低
                    break;
                case 'unfavorite':
                    weight = -2.0; // 取消收藏负权重
                    break;
            }

            // 更新标签偏好
            attraction.tags.forEach(tag => {
                profile.tagPreferences[tag] = (profile.tagPreferences[tag] || 0) + weight;
            });
        });

        // 计算平均评分
        profile.averageRating = ratingCount > 0 ? totalRating / ratingCount : 0;

        // 规范化偏好权重（转换为0-1范围）
        normalizePreferences(profile.tagPreferences);

        return profile;
    };

    // ========== 个人化评分计算算法 ==========

    const calculatePersonalScore = (
        attraction: Attraction,
        profile: UserInterestProfile,
        userActions: UserBehavior[]
    ): { score: number; reasons: string[] } => {

        let score = 0;
        const reasons: string[] = [];

        // 1. 基础分数（热度 + 评分）
        const baseScore = attraction.popularity * 0.1 + attraction.rating * 10;
        score += baseScore * 0.4; // 基础分数占40%

        // 2. 标签匹配分数（现在是主要推荐因子）
        let tagMatchScore = 0;
        let matchedTags = 0;
        attraction.tags.forEach(tag => {
            const preference = profile.tagPreferences[tag] || 0;
            if (preference > 0) {
                tagMatchScore += preference;
                matchedTags++;
                if (preference > 0.6) {
                    reasons.push(`偏好标签: ${tag}`);
                }
            }
        });

        if (matchedTags > 0) {
            score += (tagMatchScore / attraction.tags.length) * 60; // 标签匹配占60%，成为主要因子
        }

        // 3. 避免推荐用户已经收藏或低评分的景点
        const favoritesStore = useFavoritesStore();
        if (favoritesStore.isFavorited(profile.userId, attraction.id)) {
            score *= 0.1; // 大幅降低已收藏景点的推荐分数
            reasons.unshift('已收藏');
        }

        const lowRatingAction = userActions.find(a =>
            a.attractionId === attraction.id &&
            a.action === 'rating' &&
            a.value && a.value < 3
        );
        if (lowRatingAction) {
            score *= 0.2; // 大幅降低用户低评分景点的推荐分数
        }

        // 4. 新鲜度加成（用户没有交互过的景点）
        const hasInteracted = userActions.some(a => a.attractionId === attraction.id);
        if (!hasInteracted) {
            score *= 1.1; // 轻微提升未交互景点的分数
            reasons.push('新发现');
        }

        // 确保分数非负
        score = Math.max(0, score);

        // 如果没有特殊原因，添加默认原因
        if (reasons.length === 0) {
            if (score > baseScore) {
                reasons.push('可能感兴趣');
            } else {
                reasons.push('热门推荐');
            }
        }

        return { score, reasons };
    };

    // ========== 辅助函数 ==========

    // 规范化偏好权重
    const normalizePreferences = (preferences: Record<string, number>) => {
        const values = Object.values(preferences);
        const maxValue = Math.max(...values);
        const minValue = Math.min(...values);
        const range = maxValue - minValue;

        if (range === 0) return;

        Object.keys(preferences).forEach(key => {
            preferences[key] = (preferences[key] - minValue) / range;
        });
    };

    // 获取用户兴趣标签（用于UI展示）
    const getUserInterestTags = (userId: string): string[] => {
        const profile = userProfiles.value[userId];
        if (!profile) return [];

        return Object.entries(profile.tagPreferences)
            .filter(([_, weight]) => weight > 0.5)
            .sort(([_, a], [__, b]) => b - a)
            .slice(0, 5)
            .map(([tag, _]) => tag);
    };

    // ========== 获取用户行为统计信息 ==========
    const getUserBehaviorStats = (userId: string) => {
        const userActions = userBehaviors.value.filter(b => b.userId === userId);
        const viewCount = userActions.filter(a => a.action === 'view').length;
        const favoriteCount = userActions.filter(a => a.action === 'favorite').length;
        const ratingCount = userActions.filter(a => a.action === 'rating').length;

        return {
            total: userActions.length,
            views: viewCount,
            favorites: favoriteCount,
            ratings: ratingCount
        };
    };

    // ========== 清理用户数据（注销时使用） ==========
    const clearUserData = (userId: string) => {
        // 清理用户行为数据
        userBehaviors.value = userBehaviors.value.filter(b => b.userId !== userId);

        // 清理用户兴趣画像
        if (userProfiles.value[userId]) {
            delete userProfiles.value[userId];
        }

        // 保存到localStorage
        saveData();

        // 同步本地存储状态（确保直接操作localStorage的结果也被反映在store状态中）
        loadData();
    };

    // ========== 清理所有数据（重置功能） ==========
    const clearAllData = () => {
        userBehaviors.value = [];
        userProfiles.value = {};
        localStorage.removeItem(BEHAVIORS_STORAGE_KEY);
        localStorage.removeItem(PROFILES_STORAGE_KEY);
    };

    // ========== 初始化：加载数据 ==========
    loadData();

    // ========== 导出API ==========
    return {
        // 数据记录
        recordViewBehavior,
        recordFavoriteBehavior,
        recordRatingBehavior,

        // 个性化推荐
        getPersonalizedRecommendations,

        // 用户画像查询
        getUserInterestTags,
        getUserBehaviorStats,

        // 数据管理
        clearUserData,
        clearAllData,
        loadData,
        saveData
    };
}); 