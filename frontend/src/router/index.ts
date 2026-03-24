import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
    history: createWebHistory(),
    routes: [
        {
            path: '/',
            name: 'Home',
            component: () => import('@/views/Home.vue')
        },
        {
            path: '/attractions',
            name: 'Attractions',
            component: () => import('@/views/Attractions.vue')
        },
        {
            path: '/navigation',
            name: 'Navigation',
            component: () => import('@/views/Navigation.vue'),
            meta: { requiresAuth: true }
        },
        {
            path: '/diary',
            name: 'Diary',
            component: () => import('@/views/TravelDiary.vue'),
            meta: { requiresAuth: true }
        },
        {
            path: '/diary/create',
            name: 'DiaryCreate',
            component: () => import('@/views/DiaryEdit.vue'),
            meta: { requiresAuth: true }
        },
        {
            path: '/diary/edit/:id',
            name: 'DiaryEdit',
            component: () => import('@/views/DiaryEdit.vue'),
            meta: { requiresAuth: true }
        },
        {
            path: '/diary/:id',
            name: 'DiaryDetail',
            component: () => import('@/views/DiaryDetail.vue'),
            meta: { requiresAuth: true }
        },
        {
            path: '/login',
            name: 'Login',
            component: () => import('@/views/Login.vue'),
            meta: { guestOnly: true }
        },
        {
            path: '/register',
            name: 'Register',
            component: () => import('@/views/Register.vue'),
            meta: { guestOnly: true }
        },
        {
            path: '/profile',
            name: 'UserProfile',
            component: () => import('@/views/UserProfile.vue'),
            meta: { requiresAuth: true }
        },
        {
            path: '/facilities',
            name: 'facilities',
            component: () => import('@/views/Place_Inquiry.vue')
        },
        {
            path: '/admin',
            name: 'Admin',
            component: () => import('@/views/AdminView.vue')
        },
        {
            path: '/123',
            name: '123',
            component: () => import('@/views/123.vue')
        },
        {
            path: '/:pathMatch(.*)*',
            name: 'NotFound',
            component: () => import('@/views/NotFound.vue')
        }
    ]
})

// 路由守卫
router.beforeEach((to, from, next) => {
    const authStore = useAuthStore()
    
    // 检查认证状态
    const isAuthenticated = authStore.checkAuthStatus()

    if (to.meta.requiresAuth && !isAuthenticated) {
        // 如果需要认证但未认证，重定向到登录页
        next({ name: 'Login', query: { redirect: to.fullPath } })
    } else if (to.meta.guestOnly && isAuthenticated) {
        // 如果页面仅适用于游客但已认证，检查是否有重定向参数
        const redirectPath = to.query.redirect as string
        if (redirectPath) {
            next(redirectPath)
        } else {
            next({ name: 'Home' })
        }
    } else {
        // 其他情况正常导航
        next()
    }
})

export default router