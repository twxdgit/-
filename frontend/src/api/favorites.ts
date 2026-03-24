import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api/favorites';

// 创建axios实例
const api = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    }
});

// 添加请求拦截器，自动添加认证token
api.interceptors.request.use(
    config => {
        const token = localStorage.getItem('authToken');
        if (token) {
            // Axios 类型安全的方式添加请求头
            config.headers.Authorization = `Bearer ${token}`;
            console.log('已添加认证令牌到请求头');
        } else {
            console.warn('未找到认证令牌');
        }
        return config;
    },
    error => {
        console.error('请求拦截器错误:', error);
        return Promise.reject(error);
    }
);

export interface FavoriteItem {
    id: number;
    attractionId: number;
    attractionName: string;
    attractionImageUrl: string;
    attractionPopularity: number;
    createdAt: string;
}

export interface FavoriteApiResponse {
    success: boolean;
    message?: string;
    favorites?: FavoriteItem[];
    favoriteIds?: number[];
    total?: number;
    isFavorited?: boolean;
    count?: number;
}

/**
 * 添加收藏
 */
export const addFavorite = async (attractionId: number): Promise<FavoriteApiResponse> => {
    try {
        console.log('正在发送添加收藏请求:', { attractionId });
        const token = localStorage.getItem('authToken');
        console.log('当前认证令牌:', token ? 'token存在' : 'token不存在');
        const response = await api.post('/add', { attractionId });
        console.log('添加收藏响应:', response.data);
        return response.data;
    } catch (error: any) {
        console.error('添加收藏失败:', error);
        console.log('错误详情:', {
            status: error.response?.status,
            statusText: error.response?.statusText,
            data: error.response?.data,
            message: error.message,
        });
        return {
            success: false,
            message: error.response?.data?.message || '添加收藏失败'
        };
    }
};

/**
 * 取消收藏
 */
export const removeFavorite = async (attractionId: number): Promise<FavoriteApiResponse> => {
    try {
        const response = await api.delete('/remove', { data: { attractionId } });
        return response.data;
    } catch (error: any) {
        console.error('取消收藏失败:', error);
        return {
            success: false,
            message: error.response?.data?.message || '取消收藏失败'
        };
    }
};

/**
 * 切换收藏状态
 */
export const toggleFavorite = async (attractionId: number): Promise<FavoriteApiResponse> => {
    try {
        console.log('正在发送切换收藏状态请求:', { attractionId });
        const response = await api.post('/toggle', { attractionId });
        console.log('切换收藏状态响应:', response.data);
        return response.data;
    } catch (error: any) {
        console.error('切换收藏状态失败:', error);
        console.log('错误详情:', {
            status: error.response?.status,
            statusText: error.response?.statusText,
            data: error.response?.data,
            message: error.message,
        });
        return {
            success: false,
            message: error.response?.data?.message || '操作失败'
        };
    }
};

/**
 * 检查是否已收藏
 */
export const checkFavorite = async (attractionId: number): Promise<FavoriteApiResponse> => {
    try {
        const response = await api.get(`/check/${attractionId}`);
        return response.data;
    } catch (error: any) {
        console.error('检查收藏状态失败:', error);
        return {
            success: false,
            message: error.response?.data?.message || '检查失败'
        };
    }
};

/**
 * 获取用户收藏列表
 */
export const getUserFavorites = async (): Promise<FavoriteApiResponse> => {
    try {
        const response = await api.get('/list');
        return response.data;
    } catch (error: any) {
        console.error('获取收藏列表失败:', error);
        return {
            success: false,
            message: error.response?.data?.message || '获取收藏列表失败'
        };
    }
};

/**
 * 获取用户收藏的景点ID列表
 */
export const getUserFavoriteIds = async (): Promise<FavoriteApiResponse> => {
    try {
        const response = await api.get('/ids');
        return response.data;
    } catch (error: any) {
        console.error('获取收藏ID列表失败:', error);
        return {
            success: false,
            message: error.response?.data?.message || '获取失败'
        };
    }
};

/**
 * 获取景点收藏统计
 */
export const getAttractionFavoriteCount = async (attractionId: number): Promise<FavoriteApiResponse> => {
    try {
        const response = await api.get(`/count/${attractionId}`);
        return response.data;
    } catch (error: any) {
        console.error('获取景点收藏统计失败:', error);
        return {
            success: false,
            message: error.response?.data?.message || '获取统计失败'
        };
    }
}; 