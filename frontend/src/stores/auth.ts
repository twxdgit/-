import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import axios from 'axios';
import type { User, LoginCredentials } from '../types/user';

// 注册信息类型
export interface RegistrationInfo {
    username: string;
    email: string;
    password: string;
    avatarUrl?: string;
}

// API响应类型
interface ApiResponse {
    success: boolean;
    token?: string;
    user?: User;
    message?: string;
}

export const useAuthStore = defineStore('auth', () => {
    // --- State ---
    const token = ref<string | null>(null);
    const user = ref<User | null>(null);
    const isAuthenticated = computed(() => !!token.value && !!user.value);
    const error = ref<string | null>(null);
    const isLoading = ref(false);

    // --- 辅助函数 ---
    const setAuth = (userData: User, authToken: string) => {
        user.value = userData;
        token.value = authToken;
        localStorage.setItem('currentUser', JSON.stringify(userData));
        localStorage.setItem('authToken', authToken);
        error.value = null;
    };

    const clearAuth = () => {
        user.value = null;
        token.value = null;
        localStorage.removeItem('currentUser');
        localStorage.removeItem('authToken');
    };

    const clearError = () => {
        error.value = null;
    };

    // --- API 基础配置 ---
    const api = axios.create({
        baseURL: 'http://localhost:8080',
        headers: {
            'Content-Type': 'application/json',
        }
    });

    // 添加请求拦截器，自动添加认证token
    api.interceptors.request.use(
        config => {
            if (token.value) {
                config.headers.Authorization = `Bearer ${token.value}`;
            }
            return config;
        },
        error => {
            return Promise.reject(error);
        }
    );

    // 添加响应拦截器，处理错误
    api.interceptors.response.use(
        response => response,
        error => {
            console.error('API调用失败:', error);

            // 如果是401错误，清除认证状态
            if (error.response?.status === 401) {
                clearAuth();
            }

            return Promise.reject(error);
        }
    );

    // --- Actions ---
    const login = async (credentials: LoginCredentials): Promise<boolean> => {
        isLoading.value = true;
        error.value = null;

        try {
            console.log('尝试登录:', credentials.email);
            const response = await api.post<ApiResponse>('/api/auth/login', credentials);
            const data = response.data;

            console.log('登录响应:', data);

            if (data.success && data.token && data.user) {
                setAuth(data.user, data.token);
                return true;
            } else {
                error.value = data.message || '登录失败，请稍后重试。';
                return false;
            }
        } catch (err: any) {
            console.error('登录错误:', err);
            const errorMessage = err.response?.data?.message || err.message || '登录失败，服务器连接错误。';
            error.value = errorMessage;
            return false;
        } finally {
            isLoading.value = false;
        }
    };

    const register = async (info: RegistrationInfo): Promise<boolean> => {
        isLoading.value = true;
        error.value = null;

        try {
            console.log('尝试注册:', info.email);
            const response = await api.post<ApiResponse>('/api/auth/register', info);
            const data = response.data;

            console.log('注册响应:', data);

            if (data.success && data.token && data.user) {
                setAuth(data.user, data.token);
                return true;
            } else {
                error.value = data.message || '注册失败，请稍后重试。';
                return false;
            }
        } catch (err: any) {
            console.error('注册错误:', err);
            const errorMessage = err.response?.data?.message || err.message || '注册失败，服务器连接错误。';
            error.value = errorMessage;
            return false;
        } finally {
            isLoading.value = false;
        }
    };

    const logout = () => {
        clearAuth();
    };

    const checkAuthStatus = () => {
        const savedToken = localStorage.getItem('authToken');
        const savedUser = localStorage.getItem('currentUser');

        if (savedToken && savedUser) {
            try {
                // 设置认证状态
                const parsedUser = JSON.parse(savedUser);
                token.value = savedToken;
                user.value = parsedUser;
                console.log('使用保存的认证信息');
                return true;
            } catch (error) {
                console.error('解析用户信息失败:', error);
                clearAuth();
                return false;
            }
        }
        return false;
    };

    // --- Initial check ---
    checkAuthStatus();

    return {
        isAuthenticated,
        user,
        token,
        error,
        isLoading,
        login,
        logout,
        register,
        clearError,
        checkAuthStatus,
    };
});