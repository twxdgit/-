<template>
  <div class="diary-edit">
    <div class="edit-header">
      <h1>{{ isEdit ? '编辑游记' : '写游记' }}</h1>
    </div>

    <el-form :model="diaryForm" label-position="top">
      <el-form-item label="标题">
        <el-input v-model="diaryForm.title" placeholder="请输入游记标题" />
      </el-form-item>

      <el-form-item label="内容">
        <el-input
          v-model="diaryForm.content"
          type="textarea"
          :rows="10"
          placeholder="分享你的旅行故事..."
        />
      </el-form-item>

      <!-- 添加位置输入框 -->
      <el-form-item label="位置">
        <el-input v-model="diaryForm.location" placeholder="请输入旅行地点，如：北京、上海、杭州" />
        <div class="location-suggestions">
          <span>推荐：</span>
          <el-tag 
            v-for="loc in locationSuggestions" 
            :key="loc" 
            @click="selectLocation(loc)"
            class="clickable-tag"
          >
            {{ loc }}
          </el-tag>
        </div>
      </el-form-item>

      <!-- 添加标签选择 -->
      <el-form-item label="标签">
        <el-select
          v-model="diaryForm.tags"
          multiple
          filterable
          allow-create
          default-first-option
          placeholder="选择或创建标签"
        >
          <el-option
            v-for="tag in tagSuggestions"
            :key="tag"
            :label="tag"
            :value="tag"
          />
        </el-select>
        <div class="tag-suggestions">
          <span>推荐：</span>
          <el-tag 
            v-for="tag in popularTags" 
            :key="tag" 
            @click="addTag(tag)"
            class="clickable-tag"
            :disable="diaryForm.tags.includes(tag)"
          >
            {{ tag }}
          </el-tag>
        </div>
      </el-form-item>

      <el-form-item label="图片">
        <el-upload
          action="http://localhost:8080/api/diaries/upload"
          list-type="picture-card"
          :on-preview="handlePictureCardPreview"
          :on-remove="handleRemove"
          :on-success="handleUploadSuccess"
          :before-upload="beforeUpload"
        >
          <el-icon><Plus /></el-icon>
        </el-upload>
        <el-dialog v-model="dialogVisible">
          <img w-full :src="dialogImageUrl" alt="Preview Image" />
        </el-dialog>
      </el-form-item>

      <el-form-item label="视频">
        <el-upload
          action="http://localhost:8080/api/diaries/upload"
          :on-preview="handleVideoPreview"
          :on-remove="handleRemove"
          :on-success="handleUploadSuccess"
          :before-upload="beforeVideoUpload"
          accept="video/mp4,video/mpeg,video/quicktime"
          list-type="text"
        >
          <el-button type="primary">上传视频</el-button>
          <template #tip>
            <div class="el-upload__tip">只能上传 MP4、MPEG 或 QuickTime 格式的视频文件，且不超过 100MB</div>
          </template>
        </el-upload>
      </el-form-item>

      <div class="form-actions">
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" @click="handleSubmit">发布</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import type { TravelDiary } from '@/types/index'
import { diaryApi } from '@/api/diary'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth' // 导入认证 store

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore() // 使用认证 store
const isEdit = ref(false)
const dialogVisible = ref(false)
const dialogImageUrl = ref('')

// 位置建议
const locationSuggestions = ref(['北京', '上海', '杭州', '广州', '深圳', '成都', '重庆', '西安'])

// 标签建议
const tagSuggestions = ref([
  '历史', '文化', '自然', '美食', '摄影', '城市', '乡村', '海滩', 
  '山脉', '冒险', '放松', '购物', '艺术', '建筑', '夜景', '日出', '日落'
])

// 热门标签（用于快速选择）
const popularTags = ref(['历史', '文化', '自然', '美食', '摄影'])

const diaryForm = ref({
  title: '',
  content: '',
  location: '',
  tags: [] as string[],
  images: [] as string[],
  videos: [] as string[]
})

// 选择位置
const selectLocation = (location: string) => {
  diaryForm.value.location = location
}

// 添加标签
const addTag = (tag: string) => {
  if (!diaryForm.value.tags.includes(tag)) {
    diaryForm.value.tags.push(tag)
  }
}

// 处理图片预览
const handlePictureCardPreview = (file: any) => {
  dialogImageUrl.value = file.url
  dialogVisible.value = true
}

// 处理视频预览
const handleVideoPreview = (file: any) => {
  // TODO: 实现视频预览逻辑
}

// 处理文件移除
const handleRemove = (file: any) => {
  const index = diaryForm.value.images.indexOf(file.url)
  if (index !== -1) {
    diaryForm.value.images.splice(index, 1)
  }
}

// 处理上传成功
const handleUploadSuccess = (response: any, file: any) => {
  // 检查响应格式
  console.log('上传响应：', response);
  
  // 从DiaryController返回的响应中获取文件路径
  let filePath;
  if (response.success && response.data) {
    // 如果是通过/api/diaries端点上传的，文件路径在response.data中
    filePath = response.data;
  } else if (response.data?.fileName) {
    // 兼容旧格式，如果有fileName字段
    filePath = response.data.fileName;
  } else {
    ElMessage.error('上传失败：未获取到文件路径');
    return;
  }
  
  console.log('上传成功，文件路径：', filePath);
  console.log('文件类型：', file.raw.type);
  
  if (file.raw.type.startsWith('image/')) {
    diaryForm.value.images.push(filePath);
    console.log('当前图片列表：', diaryForm.value.images);
  } else if (file.raw.type.startsWith('video/')) {
    diaryForm.value.videos.push(filePath);
    console.log('当前视频列表：', diaryForm.value.videos);
  }
}

// 上传前检查
const beforeUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传图片文件！')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB！')
    return false
  }
  return true
}

// 视频上传前检查
const beforeVideoUpload = (file: File) => {
  console.log('检查视频文件：', file.name, file.type);
  const isVideo = file.type.startsWith('video/')
  const isSupportedVideo = file.type === 'video/mp4' || file.type === 'video/mpeg' || file.type === 'video/quicktime'
  const isLt100M = file.size / 1024 / 1024 < 100

  if (!isVideo) {
    ElMessage.error('只能上传视频文件！')
    return false
  }
  if (!isSupportedVideo) {
    ElMessage.error('只支持 MP4、MPEG 和 QuickTime 格式的视频！')
    return false
  }
  if (!isLt100M) {
    ElMessage.error('视频大小不能超过 100MB！')
    return false
  }
  return true
}

// 取消编辑
const handleCancel = () => {
  router.back()
}

// 提交表单
const handleSubmit = async () => {
  try {
    const formData = new FormData()
    formData.append('title', diaryForm.value.title)
    formData.append('content', diaryForm.value.content)
    formData.append('location', diaryForm.value.location || '')
    
    // 处理标签 - 始终发送标签数组，即使为空
    formData.append('tags', JSON.stringify(diaryForm.value.tags || []))
    
    // 添加作者信息
    if (authStore.user) {
      const author = {
        id: 1, // 将字符串 ID 转换为整数，暂时使用固定值 1
        username: authStore.user.username,
        avatar: authStore.user.avatarUrl
      }
      console.log('添加作者信息:', author)
      formData.append('authorJson', JSON.stringify(author))
    }
    
    // 添加图片
    if (diaryForm.value.images && diaryForm.value.images.length > 0) {
      diaryForm.value.images.forEach((image) => {
        formData.append('imageUrls', image)
      })
      console.log('提交的图片列表：', diaryForm.value.images)
    }
    
    // 添加视频
    if (diaryForm.value.videos && diaryForm.value.videos.length > 0) {
      diaryForm.value.videos.forEach((video) => {
        formData.append('videoUrls', video)
      })
      console.log('提交的视频列表：', diaryForm.value.videos)
    }

    console.log('提交的表单数据：', formData)
    const response = await diaryApi.createDiary(formData)
    console.log('创建日记响应:', response)
    if (response && response.success) {
      ElMessage.success('游记发布成功！')
      router.push('/diary')
    } else {
      console.error('创建日记失败:', response)
      ElMessage.error(response?.message || '发布游记失败，请重试')
    }
  } catch (error) {
    console.error('发布游记失败:', error)
    ElMessage.error('发布游记失败，请重试')
  }
}

onMounted(() => {
  // 如果需要在组件挂载时执行其他初始化操作，可以在这里添加
})
</script>

<style scoped>
.diary-edit {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.edit-header {
  margin-bottom: 30px;
  text-align: center;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 20px;
}

.location-suggestions,
.tag-suggestions {
  margin-top: 10px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.clickable-tag {
  cursor: pointer;
  transition: all 0.3s;
}

.clickable-tag:hover {
  transform: scale(1.05);
  background-color: #ecf5ff;
}

:deep(.el-upload--picture-card) {
  width: 120px;
  height: 120px;
  line-height: 120px;
}
</style>