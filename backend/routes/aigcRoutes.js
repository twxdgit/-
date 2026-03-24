const express = require('express');
const router = express.Router();
const axios = require('axios');
const dotenv = require('dotenv');

// 加载环境变量
dotenv.config();

// 阿里云通义万相API配置
const DASHSCOPE_API_KEY = process.env.DASHSCOPE_API_KEY;
const DASHSCOPE_API_URL = 'https://dashscope.aliyuncs.com/api/v1/services/aigc/video-generation/video-synthesis';

// 创建视频生成任务
router.post('/video/create', async (req, res) => {
  try {
    // 从请求中获取参数
    const { model, input, parameters } = req.body;

    // 验证必要参数
    if (!model || !input || !input.prompt) {
      return res.status(400).json({
        success: false,
        message: '缺少必要参数',
      });
    }

    // 调用阿里云通义万相API
    const response = await axios.post(DASHSCOPE_API_URL, {
      model,
      input,
      parameters
    }, {
      headers: {
        'Authorization': `Bearer ${DASHSCOPE_API_KEY}`,
        'Content-Type': 'application/json',
        'X-DashScope-Async': 'enable' // 启用异步处理
      }
    });

    // 返回任务ID和状态
    return res.json({
      success: true,
      data: {
        taskId: response.data.output.task_id,
        taskStatus: response.data.output.task_status
      }
    });
  } catch (error) {
    console.error('创建视频生成任务失败:', error.response?.data || error.message);
    return res.status(500).json({
      success: false,
      message: '创建视频生成任务失败',
      error: error.response?.data || error.message
    });
  }
});

// 查询视频生成任务状态
router.get('/video/status', async (req, res) => {
  try {
    const { taskId } = req.query;

    // 验证任务ID
    if (!taskId) {
      return res.status(400).json({
        success: false,
        message: '缺少任务ID'
      });
    }

    // 调用阿里云通义万相API查询任务状态
    const response = await axios.get(
      `https://dashscope.aliyuncs.com/api/v1/tasks/${taskId}`,
      {
        headers: {
          'Authorization': `Bearer ${DASHSCOPE_API_KEY}`,
          'Content-Type': 'application/json'
        }
      }
    );

    // 处理响应
    const taskData = response.data;
    const taskStatus = taskData.output?.task_status || 'UNKNOWN';

    // 返回任务状态和结果
    return res.json({
      success: true,
      data: {
        taskId: taskId,
        taskStatus: taskStatus,
        // 如果任务完成，返回视频URL
        videoUrl: taskStatus === 'SUCCEEDED' ? taskData.output?.video_url : null,
        // 如果任务失败，返回错误信息
        errorMessage: taskStatus === 'FAILED' ? taskData.output?.error_message : null
      }
    });
  } catch (error) {
    console.error('查询视频生成任务状态失败:', error.response?.data || error.message);
    return res.status(500).json({
      success: false,
      message: '查询视频生成任务状态失败',
      error: error.response?.data || error.message
    });
  }
});

module.exports = router;