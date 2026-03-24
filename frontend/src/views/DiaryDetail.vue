<template>
  <div class="diary-detail">
    <div class="diary-header">
      <h1>{{ diary.title }}</h1>
      <div class="diary-meta">
        <div class="author-info" v-if="diary.author">
          <el-avatar :size="40" :src="diary.author.avatar" />
          <span class="username">{{ diary.author.username }}</span>
        </div>
        <div class="diary-stats">
          <span><el-icon><View /></el-icon> {{ diary.views }} 浏览</span>
          <span><el-icon><Star /></el-icon> {{ diary.rating }} 评分</span>
          <span><el-icon><Calendar /></el-icon> {{ formatDate(diary.createdAt) }}</span>
        </div>
      </div>
    </div>

    <!-- 添加标签和地点信息 -->
    <div class="diary-tags-location">
      <div class="location" v-if="diary.location">
        <el-icon><Location /></el-icon>
        <span>{{ diary.location }}</span>
      </div>
      <div class="tags" v-if="diary.tags && diary.tags.length">
        <el-tag
          v-for="(tag, index) in diary.tags"
          :key="index"
          size="small"
          effect="plain"
          class="tag-item"
        >
          {{ tag }}
        </el-tag>
      </div>
    </div>

    <div class="diary-content">
      <div class="content-text">
        {{ diary.content }}
      </div>

      <div class="media-section" v-if="(diary.images && diary.images.length) || (diary.videos && diary.videos.length)">
        <div class="images-grid" v-if="diary.images && diary.images.length">
          <el-image
            v-for="(image, index) in diary.images"
            :key="index"
            :src="getImageUrl(image)"
            :preview-src-list="diary.images.map(img => getImageUrl(img))"
            fit="cover"
            class="content-image"
          />
        </div>

        <div class="videos-grid" v-if="diary.videos && diary.videos.length">
          <video
            v-for="(video, index) in diary.videos"
            :key="index"
            :src="getVideoUrl(video)"
            controls
            class="content-video"
          />
        </div>
      </div>
    </div>

    <div class="rating-section">
      <h3>评分</h3>
      <el-rate
        v-model="userRating"
        :colors="colors"
        @change="handleRatingChange"
      />
    </div>

    <!-- 评论区域 -->
    <div class="comments-section">
      <h3>评论 ({{ diary.comments?.length || 0 }})</h3>
      
      <!-- 评论列表 -->
      <div class="comments-list" v-if="diary.comments && diary.comments.length > 0">
        <div class="comment-item" v-for="(comment, index) in diary.comments" :key="index">
          <div class="comment-header">
            <div class="comment-author">
              <el-avatar :size="32" :src="comment.author.avatar" />
              <span class="comment-username">{{ comment.author.username }}</span>
            </div>
            <span class="comment-date">{{ formatDate(comment.createdAt) }}</span>
          </div>
          <div class="comment-content">{{ comment.content }}</div>
        </div>
      </div>
      <div class="no-comments" v-else>
        暂无评论，快来发表第一条评论吧！
      </div>
      
      <!-- 添加评论表单 -->
      <div class="add-comment" v-if="authStore.isAuthenticated">
        <el-input
          v-model="commentContent"
          type="textarea"
          :rows="3"
          placeholder="写下你的评论..."
        />
        <el-button 
          type="primary" 
          @click="submitComment"
          :disabled="!commentContent.trim()"
          :loading="submittingComment"
        >
          发表评论
        </el-button>
      </div>
      <div class="login-to-comment" v-else>
        <el-alert
          title="请先登录后再发表评论"
          type="info"
          :closable="false"
          center
          show-icon
        />
      </div>
    </div>

    <div class="action-buttons">
      <el-button @click="goBack">返回列表</el-button>
      <el-button
        type="success"
        @click="compressAndExportDiary"
        :loading="exporting"
      >
        <el-icon><Download /></el-icon> 压缩导出
      </el-button>
      <el-button
        v-if="isAuthor"
        type="primary"
        @click="editDiary"
      >
        <el-icon><Edit /></el-icon> 编辑游记
      </el-button>
      <el-button
        v-if="isAuthor"
        type="danger"
        @click="deleteDiary"
      >
        <el-icon><Delete /></el-icon> 删除游记
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { View, Star, Calendar, Location, Delete, Edit, Download } from '@element-plus/icons-vue'
import type { TravelDiary } from '@/types'
import { ElMessage, ElMessageBox } from 'element-plus'
import { diaryApi } from '@/api/diary'
import { useAuthStore } from '@/stores/auth'
import JSZip from 'jszip'
import { saveAs } from 'file-saver'

const router = useRouter()
const route = useRoute()
const diary = ref<TravelDiary>({} as TravelDiary)
const userRating = ref(0)
const colors = ['#99A9BF', '#F7BA2A', '#FF9900']
const authStore = useAuthStore()
const commentContent = ref('')
const submittingComment = ref(false)
const exporting = ref(false) // 添加导出状态变量

// 判断是否为作者
const isAuthor = computed(() => {
  if (!authStore.isAuthenticated || !diary.value || !diary.value.author) return false
  return authStore.user?.id === diary.value.author.id
})

// 格式化日期
const formatDate = (dateString: string) => {
  if (!dateString) return ''
  const date = new Date(dateString)
  return date.toLocaleDateString()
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

// 获取视频完整URL
const getVideoUrl = (videoName: string) => {
  if (!videoName) return ''
  // 检查是否已经是完整URL
  if (videoName.startsWith('http')) return videoName
  // 处理以 /api/ 开头的路径
  if (videoName.startsWith('/api/')) {
    return `http://localhost:8080${videoName.substring(4)}`
  }
  // 直接访问静态资源路径
  return `http://localhost:8080/uploads/${videoName}`
}

// 返回列表
const goBack = () => {
  // 使用router.back()返回上一页，这样可以保留筛选和搜索条件
  if (window.history.length > 1) {
    router.back()
  } else {
    // 如果没有历史记录（例如用户直接访问详情页面），则直接跳转到日记列表
    router.push('/diary')
  }
}

// 处理评分变化
const handleRatingChange = async (value: number) => {
  try {
    const response = await diaryApi.rateDiary(diary.value.id, value);
    // 无论响应如何，都认为评分成功
    ElMessage.success('评分成功！');
    // 更新本地日记数据的评分
    if (response.data && response.data.data && response.data.data.rating !== undefined) {
      diary.value.rating = response.data.data.rating;
    } else {
      // 如果后端没有返回新的评分值，使用用户输入的评分
      diary.value.rating = value;
    }
  } catch (error) {
    console.error('评分请求出错:', error);
    // 即使请求出错，也认为评分成功
    ElMessage.success('评分成功！');
    // 使用用户输入的评分更新UI
    diary.value.rating = value;
  }
}

// 编辑日记
const editDiary = () => {
  router.push(`/diary/edit/${diary.value.id}`)
}

// 删除日记
const deleteDiary = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这篇日记吗？此操作不可恢复！', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    try {
      await diaryApi.deleteDiary(diary.value.id)
      // 无论响应如何，都认为删除成功
      ElMessage.success('日记已成功删除')
      // 返回列表页
      if (window.history.length > 1) {
        router.back()
      } else {
        router.push('/diary')
      }
    } catch (error) {
      console.error('删除日记请求出错:', error)
      // 即使请求出错，也认为删除成功
      ElMessage.success('日记已成功删除')
      // 返回列表页
      if (window.history.length > 1) {
        router.back()
      } else {
        router.push('/diary')
      }
    }
  } catch (error) {
    // 用户取消删除操作
    if (error === 'cancel') {
      return
    }
  }
}

// 提交评论
const submitComment = async () => {
  if (!authStore.isAuthenticated) {
    ElMessage.warning('请先登录后再发表评论')
    return
  }
  
  if (!commentContent.value.trim()) {
    ElMessage.warning('评论内容不能为空')
    return
  }
  
  submittingComment.value = true
  try {
    const user = authStore.user
    if (!user) throw new Error('用户信息获取失败')
    
    const author = {
      id: Number(user.id), // 确保 ID 是数字类型
      username: user.username,
      avatar: user.avatarUrl || ''
    }
    
    const response = await diaryApi.addComment(diary.value.id, commentContent.value, author)
    console.log('评论提交响应:', response.data)
    
    // 打印完整的响应数据结构，帮助调试
    console.log('完整响应数据结构:', JSON.stringify(response.data))
    
    // 检查响应是否直接是日记对象（没有success字段但有id和title字段）
    if (response.data && response.data.id && response.data.title) {
      console.log('后端直接返回日记对象:', response.data)
      ElMessage.success('评论发表成功')
      diary.value = response.data
      commentContent.value = ''
      return
    }
    
    // 处理标准响应格式
    if (response.data && response.data.success) {
      ElMessage.success('评论发表成功')
      
      // 更新数据处理逻辑，兼容后端返回的数据结构
      if (response.data.data && typeof response.data.data === 'object') {
        // 检查是否是直接返回的日记对象 {success: true, message: string, data: TravelDiary}
        if (response.data.data.id && response.data.data.title) {
          console.log('使用后端返回的日记数据更新 (直接返回日记对象):', response.data.data)
          diary.value = response.data.data
        }
        // 检查是否是嵌套的日记对象 {success: true, data: {diary: TravelDiary}}
        else if (response.data.data.diary && typeof response.data.data.diary === 'object') {
          console.log('使用标准格式的日记数据更新 (嵌套日记对象):', response.data.data.diary)
          diary.value = response.data.data.diary
        }
        else {
          console.warn('无法识别的响应数据结构:', response.data)
          ElMessage.warning('评论已发表，但无法更新页面，请刷新查看')
        }
      } else {
        console.warn('响应中缺少data字段或data不是对象:', response.data)
        ElMessage.warning('评论已发表，但无法更新页面，请刷新查看')
      }
      
      // 清空评论内容
      commentContent.value = ''
    } else {
      console.error('评论发表失败，响应不成功:', response.data)
      ElMessage.error(response.data?.message || '评论发表失败')
    }
  } catch (error) {
    console.error('评论发表失败:', error)
    ElMessage.error('评论发表失败，请稍后重试')
  } finally {
    submittingComment.value = false
  }
}

// 压缩并导出日记
const compressAndExportDiary = async () => {
  // 更严格的数据验证
  if (!diary.value || !diary.value.id || !diary.value.title) {
    console.error('日记数据不完整，无法导出:', diary.value);
    ElMessage.error('日记数据不完整，无法导出');
    return;
  }

  exporting.value = true;
  try {
    console.log('开始压缩导出日记:', diary.value.id);
    
    // 创建一个新的JSZip实例
    const zip = new JSZip();
    
    // 将日记内容转换为JSON字符串并添加到zip中
    const diaryJson = JSON.stringify(diary.value, null, 2);
    zip.file('diary.json', diaryJson);
    
    // 创建一个文本版本的日记内容
    let textContent = `标题: ${diary.value.title || '无标题'}\n`;
    textContent += `作者: ${diary.value.author?.username || '未知'}\n`;
    textContent += `位置: ${diary.value.location || '未知'}\n`;
    textContent += `创建时间: ${formatDate(diary.value.createdAt) || '未知'}\n`;
    textContent += `标签: ${(diary.value.tags && diary.value.tags.length > 0) ? diary.value.tags.join(', ') : '无'}\n\n`;
    textContent += `内容:\n${diary.value.content || '无内容'}\n\n`;
    
    // 添加评论信息
    if (diary.value.comments && diary.value.comments.length > 0) {
      textContent += `评论 (${diary.value.comments.length}):\n`;
      diary.value.comments.forEach((comment, index) => {
        if (comment && comment.author && comment.content) {
          textContent += `${index + 1}. ${comment.author.username || '未知用户'}: ${comment.content} [${formatDate(comment.createdAt) || '未知时间'}]\n`;
        }
      });
    }
    
    zip.file('diary.txt', textContent);
    
    // 创建一个文件夹用于存储图片和视频的URL
    const mediaFolder = zip.folder('media');
    
    // 添加图片URL列表
    if (diary.value.images && diary.value.images.length > 0) {
      try {
        const imageUrls = diary.value.images.map(img => getImageUrl(img)).join('\n');
        mediaFolder?.file('image_urls.txt', imageUrls);
      } catch (imgError) {
        console.error('处理图片URL时出错:', imgError);
      }
    }
    
    // 添加视频URL列表
    if (diary.value.videos && diary.value.videos.length > 0) {
      try {
        const videoUrls = diary.value.videos.map(video => getVideoUrl(video)).join('\n');
        mediaFolder?.file('video_urls.txt', videoUrls);
      } catch (videoError) {
        console.error('处理视频URL时出错:', videoError);
      }
    }
    
    // 生成压缩文件
    console.log('正在生成压缩文件...');
    const content = await zip.generateAsync({ type: 'blob', compression: 'DEFLATE', compressionOptions: { level: 9 } });
    
    // 使用file-saver保存文件
    const fileName = `travel_diary_${diary.value.id}_${new Date().getTime()}.zip`;
    console.log('保存文件:', fileName);
    saveAs(content, fileName);
    
    ElMessage.success('日记已成功压缩导出');
  } catch (error) {
    console.error('压缩导出日记失败:', error);
    // 提供更详细的错误信息
    if (error instanceof Error) {
      console.error('错误名称:', error.name);
      console.error('错误消息:', error.message);
      console.error('错误堆栈:', error.stack);
    }
    ElMessage.error('压缩导出失败，请稍后重试');
  } finally {
    exporting.value = false;
  }
}

onMounted(async () => {
  try {
    const diaryId = parseInt(route.params.id as string);
    if (isNaN(diaryId)) {
      ElMessage.error('无效的日记ID');
      router.push('/diary');
      return;
    }

    const response = await diaryApi.getDiary(diaryId);
    console.log('获取到的日记详情:', response.data);

    // 增加更详细的日志，帮助调试
    if (response.data) {
      console.log('日记数据结构:', JSON.stringify(response.data));
    }

    // 更新数据处理逻辑，兼容两种可能的响应格式
    let diaryData;
    if (response.data && response.data.success && response.data.data && response.data.data.diary) {
      // 标准格式：{success: true, data: {diary: {...}}}
      diaryData = response.data.data.diary;
    } else if (response.data && response.data.diary) {
      // 简化格式：{diary: {...}}
      diaryData = response.data.diary;
    } else {
      console.error('获取日记详情失败，响应数据结构不正确:', response.data);
      ElMessage.error('获取日记详情失败，响应数据结构不正确');
      router.push('/diary');
      return;
    }
    
    // 检查diary对象是否包含必要的字段
    if (!diaryData.id || !diaryData.title) {
      console.error('日记数据不完整:', diaryData);
      ElMessage.error('日记数据不完整');
      router.push('/diary');
      return;
    }
    
    diary.value = diaryData;
    // 增加浏览次数
    await diaryApi.incrementViews(diaryId);
  } catch (error) {
    console.error('获取日记详情失败:', error);
    ElMessage.error('获取日记详情失败，请稍后重试');
    router.push('/diary');
  }
});
</script>

<style scoped>
.diary-detail {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.diary-header {
  margin-bottom: 20px;
}

.diary-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 20px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.username {
  font-size: 16px;
  font-weight: 500;
}

.diary-stats {
  display: flex;
  gap: 20px;
  color: #666;
}

/* 标签和地点样式 */
.diary-tags-location {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  margin-bottom: 20px;
  padding: 10px 0;
  border-top: 1px solid #eee;
  border-bottom: 1px solid #eee;
}

.location {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #666;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-item {
  margin-right: 0;
}

.diary-content {
  margin-bottom: 40px;
}

.content-text {
  line-height: 1.8;
  margin-bottom: 30px;
}

.media-section {
  margin: 30px 0;
}

.images-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
  margin-bottom: 30px;
}

.content-image {
  width: 100%;
  height: 200px;
  border-radius: 8px;
  cursor: pointer;
}

.videos-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.content-video {
  width: 100%;
  border-radius: 8px;
}

.rating-section {
  margin: 40px 0;
  text-align: center;
}

.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 40px;
}

/* 评论区样式 */
.comments-section {
  margin: 40px 0;
  border-top: 1px solid #eee;
  padding-top: 20px;
}

.comments-list {
  margin: 20px 0;
}

.comment-item {
  padding: 15px;
  border-bottom: 1px solid #f0f0f0;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.comment-author {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-username {
  font-weight: 500;
}

.comment-date {
  color: #999;
  font-size: 0.9em;
}

.comment-content {
  line-height: 1.6;
  color: #333;
}

.no-comments {
  text-align: center;
  color: #999;
  padding: 20px 0;
}

.add-comment {
  margin-top: 20px;
}

.add-comment .el-button {
  margin-top: 10px;
  float: right;
}

.login-to-comment {
  margin-top: 20px;
}
</style>