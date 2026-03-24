import api from './config';

// 阿里云通义万相文生视频API接口
export const aigcApi = {
  /**
   * 创建视频生成任务
   * @param prompt 文本提示词
   * @param imageBase64 图片的Base64编码（可选）
   * @param style 动画风格
   * @returns 返回任务ID
   */
  createVideoTask: (prompt: string, imageBase64?: string, style?: string) => {
    // 构建请求参数
    const requestData: any = {
      model: 'wanx2.1-t2v-turbo', // 默认使用通义万相文生视频模型
      input: {
        prompt: prompt
      },
      parameters: {
        size: '1280*720' // 默认720P分辨率
      }
    };

    // 如果提供了图片，则使用图生视频API
    if (imageBase64) {
      requestData.model = 'wanx2.1-i2v-turbo'; // 切换为图生视频模型
      requestData.input.img_url = imageBase64;
    }

    // 根据风格调整提示词
    if (style) {
      switch (style) {
        case 'realistic':
          requestData.input.prompt += ', photorealistic style, high quality';
          break;
        case 'cartoon':
          requestData.input.prompt += ', cartoon style, animation';
          break;
        case 'watercolor':
          requestData.input.prompt += ', watercolor painting style';
          break;
        case 'sketch':
          requestData.input.prompt += ', pencil sketch style';
          break;
      }
    }

    // 调用后端API，由后端转发请求到阿里云
    return api.post('/aigc/video/create', requestData);
  },

  /**
   * 查询视频生成任务状态
   * @param taskId 任务ID
   * @returns 返回任务状态和结果
   */
  getVideoTaskStatus: (taskId: string) => {
    return api.get(`/aigc/video/status?taskId=${taskId}`);
  }
};