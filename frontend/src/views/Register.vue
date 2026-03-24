<template>
  <div class="register-container">
    <div class="header-section">
      <button @click="goHome" class="home-button">← 返回首页</button>
      <h2>用户注册</h2>
    </div>
    <form @submit.prevent="handleRegister" class="register-form">
      <div class="form-group">
        <label for="username">用户名:</label>
        <input type="text" id="username" v-model="username" required>
      </div>
      <div class="form-group">
        <label for="email">邮箱:</label>
        <input type="email" id="email" v-model="email" required>
      </div>
      <div class="form-group">
        <label for="password">密码:</label>
        <input type="password" id="password" v-model="password" minlength="6" required>
      </div>
      <div class="form-group">
        <label for="confirmPassword">确认密码:</label>
        <input type="password" id="confirmPassword" v-model="confirmPassword" minlength="6" required>
      </div>

      <!-- Avatar Display and Selection Button -->
      <div class="form-group avatar-selection-group">
        <label>当前头像:</label>
        <div class="current-avatar-display" @click="openEmojiDialog">
          <span class="current-emoji">{{ selectedEmoji || '-' }}</span>
          <el-button type="primary" text size="small">选择头像</el-button>
        </div>
      </div>

      <button type="submit" :disabled="auth.isLoading || password !== confirmPassword || password.length < 6" class="submit-button">
        {{ auth.isLoading ? '注册中...' : '注册' }}
      </button>
      <p v-if="password.length > 0 && password.length < 6" class="error-message">密码长度至少为6位。</p>
      <p v-if="password !== confirmPassword && confirmPassword" class="error-message">两次输入的密码不一致。</p>
      <p v-if="auth.error" class="error-message">{{ auth.error }}</p>
      <p v-if="registrationSuccess" class="success-message">注册成功！正在返回首页...</p>
    </form>
    <p class="login-link">
      已有账户? <a href="javascript:void(0)" @click="goToLogin">立即登录</a>
    </p>

    <!-- Emoji Selection Dialog -->
    <el-dialog v-model="emojiDialogVisible" title="选择一个头像" width="80%" :append-to-body="true" class="emoji-dialog">
      <div class="emoji-grid-container">
        <span 
          v-for="emoji in paginatedEmojis" 
          :key="emoji"
          class="emoji-option-dialog"
          :class="{ 'selected': selectedEmoji === emoji }"
          @click="confirmEmojiSelection(emoji)"
        >
          {{ emoji }}
        </span>
      </div>
      <div class="emoji-pagination-controls">
        <el-button @click="prevEmojiPage" :disabled="emojiCurrentPage === 1">上一页</el-button>
        <span>第 {{ emojiCurrentPage }} / {{ totalEmojiPages }} 页</span>
        <el-button @click="nextEmojiPage" :disabled="emojiCurrentPage === totalEmojiPages">下一页</el-button>
      </div>
      <template #footer>
        <el-button @click="emojiDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
// import { gsap } from 'gsap'; // 暂时保留GSAP导入，以防其他地方仍在使用

const username = ref('');
const email = ref('');
const password = ref('');
const confirmPassword = ref('');
const registrationSuccess = ref(false);

const availableEmojis = ref([
  // Standard Smileys & People
  '😀', '😁', '😂', '😃', '😄', '😅', '😆', '😇', '😈', '😉', '😊', '😋', '😌', '😍', '🥰', '😘', '😗', '😙', '😚', 
  '🥲', '🥹', '🤔', '🫡', '🤨', '😐', '😑', '😶', '🫥', '😮‍💨', '😏', '😒', '🙄', '😬', '😮', '😦', '😧', '😨', '😰', '😥', 
  '😢', '😭', '😱', '😖', '😣', '😞', '😓', '😩', '😫', '😤', '😡', '😠', '🤬', '🤯', '😳', '🥵', '🥶', '😱', '😨', 
  '🧐', '🤓', '🥸', '🤩', '🥳', '🫠', '🥴', '😵', '😵‍💫', '🤐', '🤫', '🤭', '🫢', '🫣', '👺', '👹', '👿', '🤡', '👻', '💀', 
  '☠️', '👽', '👾', '🤖', '🎃', '😺', '😸', '😹', '😻', '😼', '😽', '🙀', '😿', '😾', '🙈', '🙉', '🙊', 
  // Animals & Nature (mostly faces or distinct animals)
  '🐶', '🐱', '🐭', '🐹', '🐰', '🦊', '🐻', '🐼', '🐻‍❄️', '🐨', '🐯', '🦁', '🐮', '🐷', '🐽', '🐸', '🐵', '🐔', '🐧', '🐦', 
  '🐤', '🐣', '🐥', '🐺', '🐗', '🐴', '🦄', '🐝', '🦋', '🐌', '🐞', '🐢', '🐍', '🦎', '🐙', '🦑', '🦀', '🐡', '🐠', '🐟', 
  '🐬', '🐳', '🐋', '🦈', '🦭', '🦦', '🐊', '🐅', '🐆', '🦓', '🦍', '🦧', '🦣', '🐘', '🦛', '🦏', '🐪', '🐫', '🦒', '🦘', 
  '🦬', '🐃', '🐄', '🐎', '🐖', '🐏', '🐑', '🐐', '🦌', '🐕', '🐩', '🦮', '🐕‍🦺', '🐈', '🐈‍⬛', '🦢', '🦜', '🦉', '🦩', '🦚', '🦇', 
  // Fantasy & Symbols that can work as avatars
  '🌟', '✨', '💫', '💥', '☄️', '🔥', '💧', '💨', '💯', '👑', '💎', '❤️', '🧡', '💛', '💚', '💙', '💜', '🖤', '🤍', '🤎',
  '💔', '❣️', '💕', '💞'
]);
const selectedEmoji = ref(availableEmojis.value[Math.floor(Math.random() * availableEmojis.value.length)]);

const emojiDialogVisible = ref(false);

const EMOJI_ITEM_BASE_SIZE_PX = 48; // The base size of an emoji item (e.g., from minmax in grid-template-columns)
const EMOJI_ITEM_GAP_PX = 10;      // The gap between emoji items from CSS
const ROWS_PER_PAGE = 4;           // Define how many rows of emojis to show per page

// Initialize emojisPerPage with a sensible default, it will be recalculated
const emojisPerPage = ref(ROWS_PER_PAGE * 6); // Default to 6 columns
const emojiCurrentPage = ref(1);

const totalEmojiPages = computed(() => {
  if (emojisPerPage.value === 0) return 1; 
  return Math.ceil(availableEmojis.value.length / emojisPerPage.value);
});

const paginatedEmojis = computed(() => {
  if (emojisPerPage.value === 0) return availableEmojis.value.slice(0, ROWS_PER_PAGE * 6);
  const start = (emojiCurrentPage.value - 1) * emojisPerPage.value;
  const end = start + emojisPerPage.value;
  return availableEmojis.value.slice(start, end);
});

const calculateEmojisPerPage = () => {
  nextTick(() => {
    const container = document.querySelector('.emoji-grid-container');
    if (container) {
      const containerWidth = container.clientWidth;
      // Calculate effective width of one item (size + gap)
      // Note: This assumes the gap is applied between items. If grid-template-columns uses fractional units or complex calculations,
      // a more direct way might be to count rendered items in the first row if possible, or use a simpler fixed item width assumption.
      const effectiveItemWidth = EMOJI_ITEM_BASE_SIZE_PX + EMOJI_ITEM_GAP_PX;
      
      let numCols = Math.floor(containerWidth / effectiveItemWidth);
      if (numCols === 0 && containerWidth > EMOJI_ITEM_BASE_SIZE_PX) {
        // If calculated cols is 0 but there is space for at least one item without gap
        numCols = Math.floor(containerWidth / EMOJI_ITEM_BASE_SIZE_PX);
      }
      numCols = Math.max(1, numCols); // Ensure at least one column

      const newEmojisPerPage = numCols * ROWS_PER_PAGE;
      
      if (newEmojisPerPage !== emojisPerPage.value) {
        emojisPerPage.value = newEmojisPerPage > 0 ? newEmojisPerPage : ROWS_PER_PAGE * 4; // Fallback if calc is 0
        // Adjust current page if it's now out of bounds
        if (emojiCurrentPage.value > totalEmojiPages.value) {
          emojiCurrentPage.value = totalEmojiPages.value > 0 ? totalEmojiPages.value : 1;
        }
      }
    } else {
      // Fallback if container is not found (should not happen in normal flow)
      emojisPerPage.value = ROWS_PER_PAGE * 6; 
    }
  });
};

const openEmojiDialog = () => {
  // gsap.to(".current-emoji", { 
  //   scale: 1.25,
  //   duration: 0.15, 
  //   yoyo: true,
  //   repeat: 1,
  //   ease: "power1.inOut"
  // }); // 移除当前头像动画
  emojiDialogVisible.value = true;
};

const confirmEmojiSelection = (emoji: string) => {
  selectedEmoji.value = emoji;
  emojiDialogVisible.value = false;
};

const nextEmojiPage = () => {
  if (emojiCurrentPage.value < totalEmojiPages.value) {
    emojiCurrentPage.value++;
  }
};

const prevEmojiPage = () => {
  if (emojiCurrentPage.value > 1) {
    emojiCurrentPage.value--;
  }
};

const auth = useAuthStore();
const router = useRouter();

const goHome = () => {
  router.push('/');
};

const goToLogin = () => {
  // 在跳转到登录页面前清除当前错误信息
  auth.clearError();
  router.push('/login');
};

const handleRegister = async () => {
  if (password.value.length < 6) {
    auth.error = "密码长度至少为6位。";
    return;
  }
  if (password.value !== confirmPassword.value) {
    auth.error = "两次输入的密码不一致。";
    return;
  }
  auth.error = null; 
  registrationSuccess.value = false;

  try {
    const success = await auth.register({ 
      username: username.value, 
      email: email.value, 
      password: password.value,
      avatarUrl: selectedEmoji.value
    });
    
    if (success) {
      registrationSuccess.value = true;
      username.value = '';
      email.value = '';
      password.value = '';
      confirmPassword.value = '';
      selectedEmoji.value = availableEmojis.value[Math.floor(Math.random() * availableEmojis.value.length)];
      emojiCurrentPage.value = 1;
      
      setTimeout(() => {
        router.push('/login');
      }, 2500);
    } else {
      // 注册失败，auth.error 已经被设置了
      registrationSuccess.value = false;
    }

  } catch (error) {
    console.error('Registration failed:', error);
    registrationSuccess.value = false;
  }
};

onMounted(() => {
  // 清除auth store中可能存在的登录错误信息
  auth.clearError();
  
  // gsap.from(".register-container h2", { 
  //   duration: 0.8, 
  //   y: 50, 
  //   opacity: 0, 
  //   ease: "power3.out" 
  // });
  window.addEventListener('resize', calculateEmojisPerPage);
});

const onBeforeEnterMessage = (el: Element) => {
 // gsap.set(el, { opacity: 0, y: -15, height: 0 });
};

const onEnterMessage = (el: Element, done: () => void) => {
 // gsap.to(el, {
 //   opacity: 1,
 //   y: 0,
 //   height: 'auto',
 //   duration: 0.4,
 //   ease: 'power3.out',
 //   onComplete: done,
 // });
};

const onLeaveMessage = (el: Element, done: () => void) => {
 // gsap.to(el, {
 //   opacity: 0,
 //   y: 15,
 //   height: 0,
 //   duration: 0.3,
 //   ease: 'power3.in',
 //   onComplete: done,
 // });
};

watch(emojiDialogVisible, (newValue) => {
  if (newValue) {
    calculateEmojisPerPage();
    // nextTick(() => { // nextTick 可能仍需要
      // const dialogBody = document.querySelector('.emoji-dialog .el-dialog__body');
      // if (dialogBody) {
      //   gsap.fromTo(dialogBody, 
      //     { opacity: 0, scale: 0.97, y: -10 }, 
      //     { opacity: 1, scale: 1, y: 0, duration: 0.3, ease: 'power2.out' }
      //   ); // 移除对话框主体动画
      // }
      // const emojiOptions = document.querySelectorAll('.emoji-dialog .emoji-option-dialog');
      // if (emojiOptions.length > 0) {
      //   gsap.fromTo(emojiOptions,
      //     { opacity: 0, scale: 0.8 },
      //     { opacity: 1, scale: 1, duration: 0.3, stagger: 0.02, ease: 'power2.out', delay: 0.1 }
      //   ); // 移除emoji选项动画
      // }
    // });
  }
});

watch(emojiCurrentPage, () => {
  // nextTick(() => { // nextTick 可能仍需要
  //   const emojiOptions = document.querySelectorAll('.emoji-dialog .emoji-option-dialog');
  //   if (emojiOptions.length > 0) {
  //     gsap.fromTo(emojiOptions, 
  //       { opacity: 0, y: 10 }, 
  //       { opacity: 1, y: 0, duration: 0.3, stagger: 0.02, ease: 'power2.out' }
  //     ); // 移除翻页时的emoji选项动画
  //   }
  // });
}, { flush: 'post' });

import { onUnmounted } from 'vue';
onUnmounted(() => {
  window.removeEventListener('resize', calculateEmojisPerPage);
});
</script>

<style scoped>
.register-container {
  max-width: 400px;
  margin: 50px auto;
  padding: 30px;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  background-color: #fff;
  text-align: center;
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

h2 {
  margin-bottom: 25px;
  color: #333;
  font-weight: 600;
}

.register-form .form-group {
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

/* Emoji Selector Styles */
.emoji-avatar-selector {
  display: none; /* Hide the old selector */
}

.emoji-option {
  display: none; /* Hide the old options */
}

.submit-button {
  width: 100%;
  padding: 12px;
  background-color: #28a745;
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
  background-color: #1e7e34;
}

.error-message {
  color: red;
  margin-top: 10px;
  font-size: 0.9em;
}

.success-message {
  color: green;
  margin-top: 10px;
  font-size: 0.9em;
}

.login-link {
  margin-top: 20px;
  color: #555;
}

.login-link a {
  color: #007bff;
  text-decoration: none;
  font-weight: 500;
}

.login-link a:hover {
  text-decoration: underline;
}

.avatar-selection-group {
  margin-bottom: 20px;
}

.current-avatar-display {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border: 1px solid #eee;
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.current-avatar-display:hover {
  background-color: #f9f9f9;
}

.current-emoji {
  font-size: 2em;
  min-width: 30px; /* Ensure some space even if no emoji selected (though one is always selected by default) */
  text-align: center;
}

/* Dialog Specific Styles */
.emoji-dialog :deep(.el-dialog__body) {
  padding: 10px 25px 20px 25px;
  display: flex; /* Use flex for dialog body */
  flex-direction: column; /* Stack grid and pagination vertically */
  max-height: 50vh; /* 恢复到更合理的最大高度，例如50vh */
}

.emoji-grid-container {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(48px, 1fr)); /* CSS驱动的列自适应 */
  gap: 10px;
  overflow-y: auto;
  margin-bottom: 15px;
  min-height: 100px; /* 确保即使内容少也有一定高度，可根据ROWS_PER_PAGE调整 */
  flex-grow: 1;
  width: 100%;
  box-sizing: border-box;
}

.emoji-option-dialog {
  font-size: 1.8em; /* Slightly smaller for dialog */
  padding: 8px;
  text-align: center;
  cursor: pointer;
  border-radius: 8px; 
  transition: background-color 0.2s, transform 0.2s;
}

.emoji-option-dialog:hover {
  background-color: #f0f0f0;
  transform: scale(1.1);
}

.emoji-option-dialog.selected {
  background-color: #007bff;
  color: white;
  box-shadow: 0 0 5px rgba(0,123,255,0.5);
}

.emoji-pagination-controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 15px;
}
</style> 