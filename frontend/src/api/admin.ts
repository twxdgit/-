import axios from 'axios'

/**
 * 管理员API服务
 */
export const adminApi = {
    /**
     * 初始化演示数据
     * 创建30个用户和景点评分数据
     */
    async initializeDemoData() {
        try {
            console.log('开始调用后端数据初始化接口...');
            const response = await axios.post('/api/admin/init-data');
            console.log('数据初始化响应:', response.data);
            return response.data;
        } catch (error: any) {
            console.error('数据初始化失败:', error);
            throw new Error(error.response?.data?.message || '数据初始化失败');
        }
    },

    /**
     * 检查后端服务状态
     */
    async checkBackendStatus() {
        try {
            const response = await axios.get('/api/attractions');
            return {
                status: 'ok',
                hasData: response.data?.data?.attractions?.length > 0
            };
        } catch (error: any) {
            return {
                status: 'error',
                message: error.message
            };
        }
    }
} 