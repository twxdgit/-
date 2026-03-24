<template>
  <div class="travel-diary">
    <div class="diary-header">
      <h1>旅游日记</h1>
      <div class="search-section">
        <el-input
          v-model="searchQuery"
          placeholder="搜索日记标题或内容"
          class="search-input"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
          <template #append>
            <el-button @click="handleSearch">搜索</el-button>
          </template>
        </el-input>
        <el-select v-model="sortBy" placeholder="排序方式" @change="handleSort">
          <el-option label="热度排序" value="views" />
          <el-option label="评分排序" value="rating" />
          <el-option label="最新发布" value="createdAt" />
        </el-select>
        <!-- 添加 AIGC 动画生成按钮 -->
        <el-button type="success" @click="openAIGCDialog">
          <el-icon><Picture /></el-icon>
          AIGC 旅游动画
        </el-button>
      </div>
    </div>

    <div class="diary-content">
      <div class="diary-list">
        <el-card 
          v-for="diary in diaries" 
          :key="diary.id" 
          class="diary-card"
          @click="navigateToDiaryDetail(diary.id)"
        >
          <template #header>
            <div class="diary-card-header">
              <h3>{{ diary.title }}</h3>
              <div class="diary-stats">
                <span><el-icon><View /></el-icon> {{ diary.views }}</span>
                <span><el-icon><Star /></el-icon> {{ diary.rating }}</span>
              </div>
            </div>
          </template>
          <div class="diary-card-content">
            <p class="diary-preview">{{ diary.content.substring(0, 200) }}...</p>
            <div class="diary-images" v-if="diary.images && diary.images.length">
              <el-image
                v-for="(image, index) in diary.images.slice(0, 3)"
                :key="index"
                :src="getImageUrl(image)"
                :preview-src-list="diary.images.map(img => getImageUrl(img))"
                fit="cover"
                class="preview-image"
              />
            </div>
            <div class="diary-footer">
              <span class="author">
                <el-avatar :size="24" :src="diary.author.avatar" />
                {{ diary.author.username }}
              </span>
              <span class="date">{{ formatDate(diary.createdAt) }}</span>
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <el-button
      type="primary"
      class="create-diary-btn"
      @click="createNewDiary"
    >
      写游记
    </el-button>

    <!-- AIGC 动画生成对话框 -->
    <el-dialog
      v-model="aigcDialogVisible"
      title="AIGC 旅游动画生成"
      width="60%"
      destroy-on-close
    >
      <div class="aigc-container">
        <div v-if="!isGenerating && !generatedAnimation" class="upload-section">
          <h3>上传景点或学校照片</h3>
          <p class="upload-tip">上传照片后，我们将使用 AIGC 技术生成精美的旅游动画</p>
          <el-upload
            class="upload-demo"
            drag
            action="#"
            :auto-upload="false"
            :on-change="handleFileChange"
            :limit="5"
            multiple
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              拖拽文件到此处或 <em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持 jpg、png 格式图片，单张不超过 10MB
              </div>
            </template>
          </el-upload>

          <div class="preview-container" v-if="uploadedFiles.length > 0">
            <h4>已上传照片预览</h4>
            <div class="image-preview-list">
              <div v-for="(file, index) in uploadedFiles" :key="index" class="image-preview-item">
                <el-image :src="getObjectURL(file)" fit="cover" />
                <div class="image-preview-actions">
                  <el-button type="danger" size="small" circle @click="removeFile(index)">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </div>
              </div>
            </div>
          </div>

          <div class="aigc-options">
            <h4>动画风格选择</h4>
            <el-radio-group v-model="animationStyle">
              <el-radio label="realistic">写实风格</el-radio>
              <el-radio label="cartoon">卡通风格</el-radio>
              <el-radio label="watercolor">水彩风格</el-radio>
              <el-radio label="sketch">素描风格</el-radio>
            </el-radio-group>
          </div>

          <div class="dialog-footer">
            <el-button @click="aigcDialogVisible = false">取消</el-button>
            <el-button type="primary" @click="startGenerateAnimation" :disabled="uploadedFiles.length === 0">
              生成动画
            </el-button>
          </div>
        </div>

        <div v-if="isGenerating" class="generating-section">
          <el-progress type="circle" :percentage="generationProgress" />
          <p>正在生成旅游动画，请稍候...</p>
          <p class="generation-step">{{ generationStep }}</p>
        </div>

        <div v-if="generatedAnimation" class="result-section">
          <h3>动画生成完成</h3>
          <div class="animation-container">
            <video ref="animationVideo" controls autoplay loop class="animation-video">
              <source :src="generatedAnimation" type="video/mp4">
              您的浏览器不支持视频播放
            </video>
          </div>
          <div class="animation-actions">
            <el-button type="primary" @click="downloadAnimation">下载动画</el-button>
            <el-button @click="resetAIGC">重新生成</el-button>
            <el-button @click="shareAnimation">分享动画</el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Search, View, Star, Picture, UploadFilled, Delete } from '@element-plus/icons-vue'
import { diaryApi } from '@/api/diary'
import type { TravelDiary } from '@/types'
import { ElMessage } from 'element-plus'

const router = useRouter()
// 从 localStorage 恢复搜索和排序条件，如果没有则使用默认值
const searchQuery = ref(localStorage.getItem('diarySearchQuery') || '')
const sortBy = ref(localStorage.getItem('diarySortBy') || 'views')
const diaries = ref<TravelDiary[]>([])

// AIGC 动画生成相关状态
const aigcDialogVisible = ref(false)
const uploadedFiles = ref<File[]>([])
const animationStyle = ref('realistic')
const isGenerating = ref(false)
const generationProgress = ref(0)
const generationStep = ref('')
const generatedAnimation = ref('')
const animationVideo = ref<HTMLVideoElement | null>(null)

// 格式化日期
const formatDate = (dateStr: string) => {
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric'
  })
}

// 获取图片完整URL
const getImageUrl = (imageName: string) => {
  if (!imageName) return ''
  // 检查是否已经是完整URL
  if (imageName.startsWith('http')) return imageName
  // 处理以 /api/ 开头的路径
  if (imageName.startsWith('/api/')) {
    return `http://localhost:8080${imageName.substring(4)}`
  }
  // 直接访问静态资源路径
  return `http://localhost:8080/uploads/${imageName}`
}

// 获取本地文件的URL
const getObjectURL = (file: File) => {
  return URL.createObjectURL(file)
}

const loading = ref(false)
const error = ref<string | null>(null)

// 加载日记列表
const loadDiaries = async () => {
  loading.value = true;
  error.value = null;

  try {
    const response = await diaryApi.getAllDiaries();
    console.log('获取到的日记数据:', response.data);

    // 检查两种可能的数据格式：1. {data: {diaries: []}} 或 2. {diaries: []}
    if (response.data && response.data.data && Array.isArray(response.data.data.diaries)) {
      // 格式1：标准格式 {data: {diaries: []}}
      diaries.value = response.data.data.diaries;
    } else if (response.data && Array.isArray(response.data.diaries)) {
      // 格式2：简化格式 {diaries: []}
      diaries.value = response.data.diaries;
    } else {
      console.error('日记数据格式不正确:', response.data);
      error.value = '日记数据格式不正确';
      ElMessage.error('日记数据格式不正确，请联系管理员');
      return;
    }
    
    // 加载完成后应用当前排序
    await nextTick();
    if (diaries.value.length > 0) {
      applySorting();
    }
  } catch (err) {
    console.error('获取日记列表失败:', err);
    error.value = '获取日记列表失败';
    ElMessage.error('无法加载日记列表，请检查网络连接');
  } finally {
    loading.value = false;
  }
};

// 应用排序逻辑，与handleSort分离
const applySorting = () => {
  if (!diaries.value || diaries.value.length === 0) return;
  
  const sorted = [...diaries.value];
  switch (sortBy.value) {
    case 'views':
      sorted.sort((a, b) => (b.views || 0) - (a.views || 0));
      break;
    case 'rating':
      sorted.sort((a, b) => (b.rating || 0) - (a.rating || 0));
      break;
    case 'createdAt':
      sorted.sort((a, b) => {
        const dateA = a.createdAt ? new Date(a.createdAt).getTime() : 0;
        const dateB = b.createdAt ? new Date(b.createdAt).getTime() : 0;
        return dateB - dateA;
      });
      break;
  }
  diaries.value = sorted;
};

//  处理搜索
const handleSearch = async () => {
  try {
    // 保存搜索条件到 localStorage
    localStorage.setItem('diarySearchQuery', searchQuery.value);
    
    if (searchQuery.value.trim()) {
      loading.value = true;
      const response = await diaryApi.searchDiaries(searchQuery.value);
      console.log('搜索结果:', response.data);
      
      // 检查两种可能的数据格式：1. {data: {diaries: []}} 或 2. {diaries: []}
      if (response.data && response.data.data && Array.isArray(response.data.data.diaries)) {
        // 格式1：标准格式 {data: {diaries: []}}
        diaries.value = response.data.data.diaries;
      } else if (response.data && Array.isArray(response.data.diaries)) {
        // 格式2：简化格式 {diaries: []}
        diaries.value = response.data.diaries;
      } else {
        console.error('搜索结果数据格式不正确:', response.data);
        ElMessage.error('搜索结果数据格式不正确，请稍后重试');
        return;
      }
      
      // 搜索后应用当前排序
      await nextTick();
      if (diaries.value.length > 0) {
        applySorting();
      }
    } else {
      await loadDiaries();
    }
  } catch (error) {
    console.error('搜索失败:', error);
    ElMessage.error('搜索失败，请稍后重试');
  } finally {
    loading.value = false;
  }
};

// 处理排序
const handleSort = async () => {
  // 保存排序条件到 localStorage
  localStorage.setItem('diarySortBy', sortBy.value);
  await nextTick();
  applySorting();
};

// 导航到日记详情
const navigateToDiaryDetail = (diaryId: number) => {
  if (diaryId) {
    router.push(`/diary/${diaryId}`);
  }
}

// 创建新日记
const createNewDiary = () => {
  router.push('/diary/create');
}

// 打开 AIGC 动画生成对话框
const openAIGCDialog = () => {
  aigcDialogVisible.value = true;
}

// 处理文件上传
const handleFileChange = (file: any) => {
  // 检查文件类型
  const isImage = file.raw.type === 'image/jpeg' || file.raw.type === 'image/png';
  if (!isImage) {
    ElMessage.error('只能上传 JPG/PNG 格式的图片!');
    return false;
  }
  
  // 检查文件大小
  const isLt10M = file.raw.size / 1024 / 1024 < 10;
  if (!isLt10M) {
    ElMessage.error('图片大小不能超过 10MB!');
    return false;
  }
  
  // 添加到上传文件列表
  uploadedFiles.value.push(file.raw);
  return false; // 阻止自动上传
}

// 移除上传的文件
const removeFile = (index: number) => {
  uploadedFiles.value.splice(index, 1);
}

// 生成动画
const generateAnimation = async () => {
  if (uploadedFiles.value.length === 0) {
    ElMessage.warning('请至少上传一张照片');
    return;
  }
  
  isGenerating.value = true;
  generationProgress.value = 0;
  generationStep.value = '正在分析照片...';
  
  try {
    // 将第一张照片转换为Base64
    const file = uploadedFiles.value[0];
    const base64Image = await fileToBase64(file);
    
    // 构建提示词
    let prompt = '旅游景点视频，展示美丽的风景';
    
    // 根据风格调整提示词
    switch (animationStyle.value) {
      case 'realistic':
        prompt += '，真实风格，高清质量';
        break;
      case 'cartoon':
        prompt += '，卡通风格，动画效果';
        break;
      case 'watercolor':
        prompt += '，水彩画风格，艺术效果';
        break;
      case 'sketch':
        prompt += '，素描风格，黑白效果';
        break;
    }
    
    // 调用API创建视频生成任务
    await simulateProgress(0, 20, '正在分析照片...');
    
    const createResponse = await aigcApi.createVideoTask(prompt, base64Image, animationStyle.value);
    
    if (!createResponse.data?.data?.taskId) {
      throw new Error('创建视频任务失败');
    }
    
    const taskId = createResponse.data.data.taskId;
    await simulateProgress(20, 40, '正在提取场景特征...');
    
    // 轮询任务状态
    let taskStatus = 'PENDING';
    let videoUrl = null;
    let attempts = 0;
    const maxAttempts = 30; // 最多尝试30次，每次间隔10秒
    
    await simulateProgress(40, 60, '正在生成场景模型...');
    
    while (taskStatus !== 'SUCCEEDED' && taskStatus !== 'FAILED' && attempts < maxAttempts) {
      attempts++;
      
      // 等待10秒再查询
      await new Promise(resolve => setTimeout(resolve, 10000));
      
      // 查询任务状态
      const statusResponse = await aigcApi.getVideoTaskStatus(taskId);
      
      if (statusResponse.data?.data) {
        taskStatus = statusResponse.data.data.taskStatus;
        
        if (taskStatus === 'SUCCEEDED') {
          videoUrl = statusResponse.data.data.videoUrl;
          break;
        } else if (taskStatus === 'FAILED') {
          throw new Error(statusResponse.data.data.errorMessage || '视频生成失败');
        }
      }
      
      // 更新进度
      const progressPercentage = 60 + Math.min(attempts * 1.3, 30); // 从60%到90%
      generationProgress.value = Math.round(progressPercentage);
      generationStep.value = '正在生成视频，请耐心等待...';
    }
    
    await simulateProgress(90, 100, '正在完成最终处理...');
    
    if (!videoUrl) {
      if (attempts >= maxAttempts) {
        throw new Error('视频生成超时，请稍后再试');
      } else {
        throw new Error('获取视频URL失败');
      }
    }
    
    // 生成成功，显示结果
    generatedAnimation.value = videoUrl;
    isGenerating.value = false;
    ElMessage.success('动画生成成功！');
  } catch (error) {
    console.error('生成视频失败:', error);
    ElMessage.error(`生成视频失败: ${error.message || '未知错误'}`);
    isGenerating.value = false;
    generationProgress.value = 0;
  }
};

// 将文件转换为Base64
const fileToBase64 = (file) => {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.readAsDataURL(file);
    reader.onload = () => {
      // 移除Base64前缀（例如：data:image/jpeg;base64,）
      const base64String = reader.result.toString().split(',')[1];
      resolve(base64String);
    };
    reader.onerror = (error) => reject(error);
  });
};

// 生成动画 - 模拟模式（用于开发测试）
const generateAnimationMock = async () => {
  if (uploadedFiles.value.length === 0) {
    ElMessage.warning('请至少上传一张照片');
    return;
  }
  
  isGenerating.value = true;
  generationProgress.value = 0;
  generationStep.value = '正在分析照片...';
  
  // 模拟生成过程
  await simulateProgress(0, 20, '正在分析照片...');
  await simulateProgress(20, 40, '正在提取场景特征...');
  await simulateProgress(40, 60, '正在生成场景模型...');
  await simulateProgress(60, 80, '正在应用动画效果...');
  await simulateProgress(80, 100, '正在渲染最终动画...');
  
  // 生成完成，显示结果
  setTimeout(() => {
    // 根据选择的风格提供不同的示例视频
    let videoUrl = '';
    switch (animationStyle.value) {
      case 'realistic':
        videoUrl = 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4';
        break;
      case 'cartoon':
        videoUrl = 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4';
        break;
      case 'watercolor':
        videoUrl = 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4';
        break;
      case 'sketch':
        videoUrl = 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4';
        break;
    }
    
    generatedAnimation.value = videoUrl;
    isGenerating.value = false;
    ElMessage.success('动画生成成功！');
  }, 1000);
};

// 根据实际环境选择使用真实API还是模拟模式
const useRealApi = import.meta.env.PROD; // 生产环境使用真实API，开发环境使用模拟模式

// 根据环境选择使用真实API还是模拟模式
const startGenerateAnimation = async () => {
  if (useRealApi) {
    await generateAnimation();
  } else {
    await generateAnimationMock();
  }
};

// 模拟进度
const simulateProgress = async (start: number, end: number, step: string) => {
  generationStep.value = step;
  return new Promise<void>((resolve) => {
    const duration = 1500; // 每个阶段持续时间
    const interval = 50; // 更新间隔
    const steps = duration / interval;
    const increment = (end - start) / steps;
    let current = start;
    const timer = setInterval(() => {
      current += increment;
      if (current >= end) {
        generationProgress.value = end;
        clearInterval(timer);
        resolve();
      } else {
        generationProgress.value = Math.round(current);
      }
    }, interval);
  });
}

// 下载动画
const downloadAnimation = () => {
  if (!generatedAnimation.value) return;
  
  // 创建一个下载链接
  const a = document.createElement('a');
  a.href = generatedAnimation.value;
  a.download = `travel-animation-${new Date().getTime()}.mp4`;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  
  ElMessage.success('动画下载已开始');
}

// 重置 AIGC 生成
const resetAIGC = () => {
  uploadedFiles.value = [];
  generatedAnimation.value = '';
  isGenerating.value = false;
  generationProgress.value = 0;
  generationStep.value = '';
}

// 分享动画
const shareAnimation = () => {
  // 实现分享功能，这里只是一个示例
  ElMessage.info('分享功能开发中...');
}

onMounted(async () => {
  console.log('TravelDiary组件已挂载，开始加载日记列表...');
  
  // 如果有保存的搜索条件，则执行搜索
  if (searchQuery.value.trim()) {
    await handleSearch();
  } else {
    // 否则加载所有日记并应用保存的排序条件
    await loadDiaries();
  }
});
</script>

<style scoped>
.travel-diary {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.diary-header {
  margin-bottom: 30px;
}

.search-section {
  display: flex;
  gap: 20px;
  margin-top: 20px;
  flex-wrap: wrap;
  align-items: center;
}

.search-input {
  width: 300px;
}

.diary-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.diary-card {
  transition: transform 0.3s;
  cursor: pointer; /* 添加鼠标指针样式 */
}

.diary-card:hover {
  transform: translateY(-5px);
}

.diary-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.diary-stats {
  display: flex;
  gap: 15px;
  color: #666;
}

.diary-preview {
  color: #666;
  margin: 10px 0;
}

.diary-images {
  display: flex;
  gap: 10px;
  margin: 10px 0;
}

.preview-image {
  width: 80px;
  height: 80px;
  border-radius: 4px;
}

.diary-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 15px;
  color: #666;
}

.author {
  display: flex;
  align-items: center;
  gap: 8px;
}

.create-diary-btn {
  position: fixed;
  bottom: 30px;
  right: 30px;
  padding: 15px 30px;
  border-radius: 25px;
}

/* AIGC 动画生成相关样式 */
.aigc-container {
  padding: 20px;
}

.upload-tip {
  color: #666;
  margin-bottom: 20px;
}

.preview-container {
  margin-top: 20px;
}

.image-preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  margin-top: 10px;
}

.image-preview-item {
  position: relative;
  width: 120px;
  height: 120px;
  border-radius: 4px;
  overflow: hidden;
}

.image-preview-item .el-image {
  width: 100%;
  height: 100%;
}

.image-preview-actions {
  position: absolute;
  top: 5px;
  right: 5px;
  z-index: 10;
}

.aigc-options {
  margin-top: 20px;
}

.dialog-footer {
  margin-top: 30px;
  text-align: right;
}

.generating-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 0;
}

.generation-step {
  margin-top: 10px;
  color: #409EFF;
  font-weight: bold;
}

.result-section {
  text-align: center;
}

.animation-container {
  margin: 20px 0;
  background-color: #f5f7fa;
  padding: 10px;
  border-radius: 4px;
}

.animation-video {
  max-width: 100%;
  max-height: 400px;
  border-radius: 4px;
}

.animation-actions {
  display: flex;
  justify-content: center;
  gap: 15px;
  margin-top: 20px;
}
</style>