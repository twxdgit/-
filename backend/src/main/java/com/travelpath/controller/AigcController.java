package com.travelpath.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.HashMap;

/**
 * 控制器用于处理AIGC（AI生成内容）相关的请求
 * 主要用于调用阿里云通义万相API生成视频
 */
@RestController
@RequestMapping("/api/aigc")
public class AigcController {

    @Value("${dashscope.api.key:}")
    private String dashscopeApiKey;

    private final String DASHSCOPE_API_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/video-generation/video-synthesis";
    private final String DASHSCOPE_TASK_URL = "https://dashscope.aliyuncs.com/api/v1/tasks/";
    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * 创建视频生成任务
     * @param requestBody 包含模型、输入和参数的请求体
     * @return 任务ID和状态
     */
    @PostMapping("/video/create")
    public ResponseEntity<?> createVideoTask(@RequestBody Map<String, Object> requestBody) {
        try {
            // 验证API密钥是否配置
            if (dashscopeApiKey == null || dashscopeApiKey.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "API密钥未配置，请在application.properties中配置dashscope.api.key");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 验证必要参数
            if (!requestBody.containsKey("model") || !requestBody.containsKey("input")) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "缺少必要参数");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + dashscopeApiKey);
            headers.set("X-DashScope-Async", "enable"); // 启用异步处理

            // 创建请求实体
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

            // 调用阿里云通义万相API
            ResponseEntity<Map> response = restTemplate.exchange(
                    DASHSCOPE_API_URL,
                    HttpMethod.POST,
                    requestEntity,
                    Map.class
            );

            // 从响应中提取任务ID和状态
            Map<String, Object> responseBody = response.getBody();
            Map<String, Object> output = (Map<String, Object>) responseBody.get("output");
            String taskId = (String) output.get("task_id");
            String taskStatus = (String) output.get("task_status");

            // 构建响应
            Map<String, Object> result = new HashMap<>();
            Map<String, Object> data = new HashMap<>();
            data.put("taskId", taskId);
            data.put("taskStatus", taskStatus);
            result.put("success", true);
            result.put("data", data);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "创建视频生成任务失败");
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 查询视频生成任务状态
     * @param taskId 任务ID
     * @return 任务状态和结果
     */
    @GetMapping("/video/status")
    public ResponseEntity<?> getVideoTaskStatus(@RequestParam String taskId) {
        try {
            // 验证任务ID
            if (taskId == null || taskId.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "缺少任务ID");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + dashscopeApiKey);

            // 创建请求实体
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);

            // 调用阿里云通义万相API查询任务状态
            ResponseEntity<Map> response = restTemplate.exchange(
                    DASHSCOPE_TASK_URL + taskId,
                    HttpMethod.GET,
                    requestEntity,
                    Map.class
            );

            // 处理响应
            Map<String, Object> responseBody = response.getBody();
            Map<String, Object> output = (Map<String, Object>) responseBody.get("output");
            String taskStatus = (String) output.get("task_status");

            // 构建响应
            Map<String, Object> result = new HashMap<>();
            Map<String, Object> data = new HashMap<>();
            data.put("taskId", taskId);
            data.put("taskStatus", taskStatus);

            // 如果任务完成，返回视频URL
            if ("SUCCEEDED".equals(taskStatus)) {
                data.put("videoUrl", output.get("video_url"));
            }
            // 如果任务失败，返回错误信息
            else if ("FAILED".equals(taskStatus)) {
                data.put("errorMessage", output.get("error_message"));
            }

            result.put("success", true);
            result.put("data", data);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "查询视频生成任务状态失败");
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}