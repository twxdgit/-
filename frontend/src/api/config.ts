import axios, { AxiosResponse, AxiosError, InternalAxiosRequestConfig } from 'axios';

// 创建 axios 实例
const api = axios.create({
    baseURL: 'http://localhost:8080/api', // 修改为 8080 端口
    timeout: 10000, // 请求超时时间
    headers: {
        'Content-Type': 'application/json'
    }
});

// 请求拦截器
api.interceptors.request.use(
    (config: InternalAxiosRequestConfig) => {
        // 在发送请求之前做些什么
        const token = localStorage.getItem('authToken');
        if (token && config.headers) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error: AxiosError) => {
        // 对请求错误做些什么
        return Promise.reject(error);
    }
);

// 响应拦截器
api.interceptors.response.use(
    (response: AxiosResponse) => {
        // 对响应数据做点什么
        return response.data;
    },
    (error: AxiosError) => {
        // 对响应错误做点什么
        if (error.response) {
            switch (error.response.status) {
                case 401:
                    // 未授权，清除 token，但不自动跳转，让路由守卫处理
                    localStorage.removeItem('authToken');
                    localStorage.removeItem('currentUser');
                    // 移除自动跳转到登录页的逻辑
                    console.error('认证失败，需要重新登录');
                    break;
                case 403:
                    // 权限不足
                    console.error('权限不足');
                    break;
                case 404:
                    // 资源不存在
                    console.error('请求的资源不存在');
                    break;
                case 500:
                    // 服务器错误
                    console.error('服务器错误');
                    break;
                default:
                    console.error('发生错误:', error.response.data);
            }
        }
        return Promise.reject(error);
    }
);

export default api;