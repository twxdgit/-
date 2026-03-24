import api from './config';
import type { TravelDiary, DiaryResponse } from '../types';


export const diaryApi = {
    // 获取所有旅游日记
    getAllDiaries: () => {
        return api.get<DiaryResponse>('/diaries');
    },

    // 获取单个旅游日记
    getDiary: (id: number) => {
        return api.get<{success: boolean; message: string; data: {diary: TravelDiary}}>(`/diaries/${id}`);
    },

    // 创建旅游日记
    createDiary: (diary: FormData) => {
        return api.post<{success: boolean; message: string; data: TravelDiary}>('/diaries', diary, {
            headers: {
                'Content-Type': 'multipart/form-data'
            }
        });
    },

    // 更新旅游日记
    updateDiary: (id: number, diary: FormData) => {
        return api.put<{success: boolean; message: string; data: TravelDiary}>(`/diaries/${id}`, diary, {
            headers: {
                'Content-Type': 'multipart/form-data'
            }
        });
    },

    // 删除旅游日记
    deleteDiary: (id: number) => {
        return api.delete(`/diaries/${id}`);
    },

    // 搜索旅游日记
    searchDiaries: (keyword: string, location?: string, tags?: string[]) => {
        let url = `/diaries/search?keyword=${encodeURIComponent(keyword || '')}`;
        if (location) {
            url += `&location=${encodeURIComponent(location)}`;
        }
        if (tags && tags.length > 0) {
            url += `&tags=${tags.map(tag => encodeURIComponent(tag)).join(',')}`;
        }
        return api.get<DiaryResponse>(url);
    },

    // 获取特定景点的旅游日记
    getDiariesBySpot: (spotId: number) => {
        return api.get<DiaryResponse>(`/diaries/spot/${spotId}`);
    },

    // 增加浏览次数
    incrementViews: (id: number) => {
        return api.post(`/diaries/${id}/views`);
    },

    // 评分
    rateDiary: (id: number, rating: number) => {
        return api.post(`/diaries/${id}/rate`, { rating });
    },
    
    // 添加评论
    addComment: (id: number, content: string, author: { id: number, username: string, avatar: string }) => {
        return api.post(`/diaries/${id}/comments`, { content, author });
    }
};