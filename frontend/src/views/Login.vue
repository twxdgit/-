<template>
  <div class="login-container">
    <div class="header-section">
      <button @click="goHome" class="home-button">← 返回首页</button>
      <h2>用户登录</h2>
    </div>
    <form @submit.prevent="handleLogin" class="login-form">
      <div class="form-group">
        <label for="email">邮箱:</label>
        <input type="email" id="email" v-model="email" required>
      </div>
      <div class="form-group">
        <label for="password">密码:</label>
        <input type="password" id="password" v-model="password" required>
      </div>
      <button type="submit" :disabled="isLoading" class="submit-button">
        {{ isLoading ? '登录中...' : '登录' }}
      </button>
      <p v-if="error" class="error-message">{{ error }}</p>
    </form>
    <p class="register-link">
      还没有账户? <a href="javascript:void(0)" @click="goToRegister">立即注册</a>
    </p>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
import { gsap } from 'gsap';

const email = ref('');
const password = ref('');
const isLoading = ref(false);
const error = ref<string | null>(null);

const auth = useAuthStore();
const router = useRouter();

const goHome = () => {
  router.push('/');
};

const goToRegister = () => {
  // 在跳转到注册页面前清除当前错误信息
  error.value = null;
  router.push('/register');
};

const handleLogin = async () => {
  error.value = null; // 清除之前的错误
  isLoading.value = true;
  
  try {
    const success = await auth.login({ email: email.value, password: password.value });
    if (success && auth.isAuthenticated) {
      // 登录成功
      const redirectPath = router.currentRoute.value.query.redirect as string || '/';
      router.push(redirectPath);
    } else {
      // 登录失败
      error.value = '邮箱或密码错误，请检查后重试。';
    }
  } catch (err) {
    console.error('Login failed:', err);
    error.value = '登录失败，请稍后重试。';
  } finally {
    isLoading.value = false;
  }
};

onMounted(() => {
  // 清除auth store中可能存在的注册错误信息
  auth.clearError();
  
  gsap.from(".login-container h2", { 
    duration: 0.8, 
    y: 50, 
    opacity: 0, 
    ease: "power3.out" 
  });
  // You can add more animations here for form elements if desired, similar to Register.vue
  // For example:
  // gsap.from(".login-form .form-group", { 
  //   duration: 0.8, 
  //   y: 30, 
  //   opacity: 0, 
  //   ease: "power3.out", 
  //   stagger: 0.2, 
  //   delay: 0.3 
  // });
  // gsap.from(".login-form .submit-button", {
  //   duration: 0.8,
  //   y: 30,
  //   opacity: 0,
  //   ease: "power3.out",
  //   delay: 0.7 // Adjust delay as needed
  // });
  // gsap.from(".login-container .register-link", {
  //   duration: 0.8,
  //   y: 20,
  //   opacity: 0,
  //   ease: "power3.out",
  //   delay: 0.9 // Adjust delay as needed
  // });
});
</script>

<style scoped>
.login-container {
  max-width: 400px;
  margin: 50px auto;
  padding: 30px;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  background-color: #fff;
  text-align: center;
}

h2 {
  margin-bottom: 25px;
  color: #333;
  font-weight: 600;
}

.header-section {
  position: relative;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.home-button {
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  color: #007bff;
  cursor: pointer;
  font-size: 14px;
  padding: 8px;
  border-radius: 4px;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 4px;
  z-index: 10;
}

.home-button:hover {
  background-color: #f8f9fa;
  color: #0056b3;
}

.login-form .form-group {
  margin-bottom: 20px;
  text-align: left;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  color: #555;
  font-weight: 500;
}

.form-group input {
  width: 100%;
  padding: 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  box-sizing: border-box;
  transition: border-color 0.3s;
}

.form-group input:focus {
  border-color: #007bff;
  outline: none;
}

.submit-button {
  width: 100%;
  padding: 12px;
  background-color: #007bff;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 16px;
  font-weight: 500;
  transition: background-color 0.3s;
}

.submit-button:disabled {
  background-color: #aaa;
}

.submit-button:not(:disabled):hover {
  background-color: #0056b3;
}

.error-message {
  color: red;
  margin-top: 15px;
  font-size: 0.9em;
}

.register-link {
  margin-top: 20px;
  color: #555;
}

.register-link a {
  color: #007bff;
  text-decoration: none;
  font-weight: 500;
}

.register-link a:hover {
  text-decoration: underline;
}
</style> 