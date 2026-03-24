import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface UserInfo {
    username: string
    avatar: string
    preferences: string[]
}

export const useUserStore = defineStore('user', () => {
    // 用户信息
    const userInfo = ref<UserInfo | null>(null)

    // 登录状态
    const isLoggedIn = computed(() => userInfo.value !== null)

    // 登录方法
    const login = (user: UserInfo) => {
        userInfo.value = user
    }

    // 登出方法
    const logout = () => {
        userInfo.value = null
    }

    return {
        userInfo,
        isLoggedIn,
        login,
        logout
    }
}) 