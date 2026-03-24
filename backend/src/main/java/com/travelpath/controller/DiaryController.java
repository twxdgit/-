package com.travelpath.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelpath.model.TravelDiary;
import com.travelpath.service.TravelDiaryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/diaries")
public class DiaryController {

    private static final Logger logger = LoggerFactory.getLogger(DiaryController.class);
    
    @Autowired
    private TravelDiaryService travelDiaryService;

    @GetMapping
    public ResponseEntity<?> getAllDiaries() {
        try {
            List<TravelDiary> diaries = travelDiaryService.getAllDiaries();
            Map<String, Object> response = new HashMap<>();
            Map<String, Object> data = new HashMap<>();
            data.put("diaries", diaries);
            response.put("success", true);
            response.put("message", "获取日记列表成功");
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            logger.error("获取日记列表失败: " + e.getMessage(), e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取日记列表失败: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchDiaries(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) List<String> tags) {

        List<TravelDiary> allDiaries;
        try {
            allDiaries = travelDiaryService.getAllDiaries();
        } catch (IOException e) {
            logger.error("获取日记列表失败: " + e.getMessage(), e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取日记列表失败: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.badRequest().body(response);
        }
        List<TravelDiary> filteredDiaries = allDiaries;

        // 按关键词筛选
        if (keyword != null && !keyword.isEmpty()) {
            filteredDiaries = filteredDiaries.stream()
                    .filter(diary -> diary.getTitle().toLowerCase().contains(keyword.toLowerCase()) ||
                            diary.getContent().toLowerCase().contains(keyword.toLowerCase()))
                    .collect(Collectors.toList());
        }

        // 按位置筛选
        if (location != null && !location.isEmpty()) {
            filteredDiaries = filteredDiaries.stream()
                    .filter(diary -> diary.getLocation().toLowerCase().contains(location.toLowerCase()))
                    .collect(Collectors.toList());
        }

        // 按标签筛选
        if (tags != null && !tags.isEmpty()) {
            filteredDiaries = filteredDiaries.stream()
                    .filter(diary -> diary.getTags() != null && diary.getTags().stream()
                            .anyMatch(tag -> tags.stream()
                                    .anyMatch(searchTag -> tag.toLowerCase().contains(searchTag.toLowerCase()))))
                    .collect(Collectors.toList());
        }

        Map<String, Object> response = new HashMap<>();
        Map<String, Object> data = new HashMap<>();
        data.put("diaries", filteredDiaries);
        response.put("success", true);
        response.put("message", "搜索日记列表成功");
        response.put("data", data);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<?> addDiary(
            @RequestParam("title") String title,
            @RequestParam("content") String content,
            @RequestParam("location") String location,
            @RequestParam("tags") String tagsJson,
            // @RequestParam(value = "images", required = false) List<MultipartFile> images, // 移除
            // @RequestParam(value = "videos", required = false) List<MultipartFile> videos, // 移除
            @RequestParam(value = "imageUrls", required = false) List<String> imageUrls,
            @RequestParam(value = "videoUrls", required = false) List<String> videoUrls,
            @RequestParam(value = "authorJson", required = false) String authorJson) {

        try {
            TravelDiary diary = new TravelDiary();
            diary.setTitle(title);
            diary.setContent(content);
            diary.setLocation(location);

            // 处理标签
            ObjectMapper mapper = new ObjectMapper();
            List<String> tags = mapper.readValue(tagsJson, List.class);
            diary.setTags(tags);

            // 处理作者信息
            if (authorJson != null && !authorJson.isEmpty()) {
                try {
                    logger.info("接收到的作者信息JSON: " + authorJson);
                    TravelDiary.Author author = mapper.readValue(authorJson, TravelDiary.Author.class);
                    logger.info("解析后的作者信息: id={}, username={}, avatar={}", author.getId(), author.getUsername(), author.getAvatar());
                    diary.setAuthor(author);
                } catch (Exception e) {
                    logger.error("解析作者信息失败: " + e.getMessage(), e);
                    // 根据业务需求，这里可以抛出异常或设置默认作者
                }
            }

            // 处理图片URL
            if (imageUrls != null && !imageUrls.isEmpty()) {
                diary.setImages(imageUrls);
                logger.info("接收到的图片URLs: " + imageUrls);
            } else {
                diary.setImages(null);
            }

            // 处理视频URL
            if (videoUrls != null && !videoUrls.isEmpty()) {
                diary.setVideos(videoUrls);
                logger.info("接收到的视频URLs: " + videoUrls);
            } else {
                diary.setVideos(null);
            }

            // 设置创建时间
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            diary.setCreatedAt(sdf.format(new Date()));

            // 初始化浏览次数和评分
            diary.setViews(0);
            diary.setRating(0.0);
            
            // 初始化评论列表
            diary.setComments(new ArrayList<>());

            // 保存日记 - 注意：images 和 videos 参数现在传递为 null，因为服务层不再使用它们
            TravelDiary savedDiary = travelDiaryService.createDiary(diary, null, null);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "日记创建成功",
                    "data", savedDiary
            ));

        } catch (Exception e) {
            logger.error("创建日记失败: " + e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "创建日记失败: " + e.getMessage()
            ));
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            // 获取文件信息
            String originalFilename = file.getOriginalFilename();
            String contentType = file.getContentType();
            long fileSize = file.getSize();
            
            logger.info("接收到文件上传请求: 文件名={}, 类型={}, 大小={}字节", originalFilename, contentType, fileSize);
            
            // 根据文件类型确定存储目录
            String type;
            if (contentType != null && contentType.startsWith("image/")) {
                type = "images";
                logger.info("识别为图片文件");
            } else if (contentType != null && contentType.startsWith("video/")) {
                type = "videos";
                logger.info("识别为视频文件: " + contentType);
                
                // 检查是否为支持的视频格式
                if (!(contentType.equals("video/mp4") || contentType.equals("video/mpeg") || contentType.equals("video/quicktime"))) {
                    logger.warn("不支持的视频格式: " + contentType);
                    return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "不支持的视频格式: " + contentType + "，仅支持MP4、MPEG和QuickTime格式"
                    ));
                }
            } else {
                logger.warn("不支持的文件类型: " + contentType);
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "不支持的文件类型: " + contentType
                ));
            }
            
            logger.info("文件将保存为: " + type);
            
            // 使用handleFileUpload方法保存文件
            String filePath = handleFileUpload(file, type);
            
            if (filePath != null) {
                logger.info("文件上传成功: " + filePath);
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "文件上传成功",
                    "data", filePath
                ));
            } else {
                logger.error("文件上传失败");
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "文件上传失败"
                ));
            }
        } catch (Exception e) {
            logger.error("文件上传失败: " + e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "文件上传失败: " + e.getMessage()
            ));
        }
    }
    
    private String handleFileUpload(MultipartFile file, String type) throws IOException {
        if (file == null || file.isEmpty()) {
            logger.error("文件为空或无效");
            throw new IOException("文件为空或无效");
        }
        
        // 使用FileStorageService来保存文件
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isEmpty()) {
            logger.error("文件名为空或无效");
            throw new IOException("文件名为空或无效");
        }
        
        String fileExtension = "";
        if (fileName.contains(".")) {
            fileExtension = fileName.substring(fileName.lastIndexOf("."));
        }
        String uniqueFileName = UUID.randomUUID().toString() + fileExtension;
        String filePath = "uploads/" + type + "/" + uniqueFileName;
        
        // 获取当前项目的资源目录路径
        String resourcePath = new File(".").getAbsolutePath();
        logger.info("当前工作目录: " + resourcePath);
        
        // 使用绝对路径确保文件保存到正确位置
        String directoryPath = "backend/src/main/resources/static/uploads/" + type;
        logger.info("使用路径: " + directoryPath);
        
        File directory = new File(directoryPath);
        logger.info("检查目录是否存在: " + directoryPath + ", 存在: " + directory.exists());
        
        if (!directory.exists()) {
            boolean created = directory.mkdirs();
            logger.info("创建目录: " + directoryPath + ", 结果: " + created);
            if (!created) {
                // 尝试创建父目录
                String parentDirPath = "backend/src/main/resources/static/uploads";
                File parentDir = new File(parentDirPath);
                if (!parentDir.exists()) {
                    boolean parentCreated = parentDir.mkdirs();
                    logger.info("创建父目录: " + parentDir.getAbsolutePath() + ", 结果: " + parentCreated);
                }
                // 再次尝试创建目标目录
                created = directory.mkdirs();
                logger.info("再次尝试创建目录: " + directoryPath + ", 结果: " + created);
                
                if (!created) {
                    logger.error("无法创建目录: " + directoryPath);
                    throw new IOException("无法创建目录: " + directoryPath);
                }
            }
        }
        
        // 检查文件大小
        long fileSize = file.getSize();
        logger.info("文件大小: " + fileSize + " 字节");
        
        // 保存文件
        Path targetLocation = Paths.get(directoryPath, uniqueFileName);
        logger.info("保存文件到: " + targetLocation.toString());
        logger.info("文件类型: " + file.getContentType() + ", 文件大小: " + fileSize + " 字节");
        
        try {
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            logger.info("文件保存成功: " + targetLocation);
            return "/api/" + filePath;
        } catch (IOException e) {
            logger.error("文件保存失败: " + e.getMessage(), e);
            throw new IOException("文件保存失败: " + e.getMessage(), e);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDiary(@PathVariable Long id) {
        try {
            travelDiaryService.deleteDiary(id);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "日记删除成功"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "日记不存在"
            ));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "删除日记失败: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getDiary(@PathVariable Long id) {
        try {
            TravelDiary diary = travelDiaryService.getDiary(id);
            if (diary != null) {
                Map<String, Object> response = new HashMap<>();
                Map<String, Object> data = new HashMap<>();
                data.put("diary", diary);
                response.put("success", true);
                response.put("message", "获取日记成功");
                response.put("data", data);
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "日记不存在");
                response.put("data", null);
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "获取日记失败: " + e.getMessage()
            ));
        }
    }

    @PostMapping("/{id}/views")
    public ResponseEntity<?> incrementViews(@PathVariable Long id) {
        try {
            TravelDiary diary = travelDiaryService.getDiary(id);
            if (diary == null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "日记不存在"
                ));
            }

            // 增加浏览次数
            diary.setViews(diary.getViews() + 1);

            // 更新日记
            List<TravelDiary> diaries = travelDiaryService.getAllDiaries();
            diaries.stream()
                .filter(d -> d.getId() == id.intValue())
                .findFirst()
                .ifPresent(d -> d.setViews(diary.getViews()));
            travelDiaryService.writeDiariesToFile(diaries);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "浏览次数增加成功"
            ));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "增加浏览次数失败：" + e.getMessage()
            ));
        }
    }
    
    @PostMapping("/{id}/rate")
    public ResponseEntity<?> rateDiary(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        try {
            double newRating = Double.parseDouble(payload.get("rating").toString());
            
            TravelDiary diary = travelDiaryService.getDiary(id);
            if (diary == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "日记不存在"
                ));
            }
            
            double calculatedRating;
            int views = diary.getViews();
            Double currentRating = diary.getRating();
            
            // 如果当前评分为null或为0，说明是第一次评分，直接使用新评分作为初始分数
            if (currentRating == null || currentRating == 0.0) {
                calculatedRating = newRating;
            } else {
                // 计算新的评分：(当前浏览人数 × 当前评分 + 新评分) ÷ (当前浏览人数 + 1)
                calculatedRating = (views * currentRating + newRating) / (views + 1);
            }
            
            // 四舍五入到一位小数
            calculatedRating = Math.round(calculatedRating * 10.0) / 10.0;
            
            // 更新日记评分
            diary.setRating(calculatedRating);
            
            // 更新日记
            List<TravelDiary> diaries = travelDiaryService.getAllDiaries();
            final double finalRating = calculatedRating; // 创建一个 final 变量用于 Lambda 表达式
            diaries.stream()
                .filter(d -> d.getId() == id.intValue())
                .findFirst()
                .ifPresent(d -> d.setRating(finalRating));
            travelDiaryService.writeDiariesToFile(diaries);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "评分成功",
                "data", diary
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "评分失败：" + e.getMessage()
            ));
        }
    }
    
    @PostMapping("/{id}/comments")
    public ResponseEntity<?> addComment(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        try {
            String content = (String) payload.get("content");
            Map<String, Object> authorMap = (Map<String, Object>) payload.get("author");
            
            if (content == null || content.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "评论内容不能为空"
                ));
            }
            
            TravelDiary diary = travelDiaryService.getDiary(id);
            if (diary == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "日记不存在"
                ));
            }
            
            // 创建新评论
            TravelDiary.Comment comment = new TravelDiary.Comment();
            comment.setContent(content);
            
            // 设置评论ID（使用当前时间戳作为简单实现）
            comment.setId((int) (System.currentTimeMillis() % Integer.MAX_VALUE));
            
            // 设置评论作者
            if (authorMap != null) {
                TravelDiary.Author author = new TravelDiary.Author();
                if (authorMap.containsKey("id") && authorMap.get("id") != null) {
                    author.setId(Integer.parseInt(authorMap.get("id").toString()));
                }
                if (authorMap.containsKey("username") && authorMap.get("username") != null) {
                    author.setUsername((String) authorMap.get("username"));
                }
                if (authorMap.containsKey("avatar") && authorMap.get("avatar") != null) {
                    author.setAvatar((String) authorMap.get("avatar"));
                }
                comment.setAuthor(author);
            }
            
            // 设置评论时间
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            comment.setCreatedAt(sdf.format(new Date()));
            
            // 添加评论到日记
            diary.addComment(comment);
            
            // 更新日记
            List<TravelDiary> diaries = travelDiaryService.getAllDiaries();
            for (TravelDiary d : diaries) {
                if (d.getId() == id.intValue()) {
                    // 确保评论列表不为null
                    if (d.getComments() == null) {
                        d.setComments(new ArrayList<>());
                    }
                    // 添加新评论
                    d.addComment(comment);
                    break;
                }
            }
            travelDiaryService.writeDiariesToFile(diaries);
            
            // 获取更新后的日记
            TravelDiary updatedDiary = travelDiaryService.getDiary(id);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "评论添加成功",
                "data", updatedDiary
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "添加评论失败：" + e.getMessage()
            ));
        }
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<?> updateDiary(
            @PathVariable Long id,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "content", required = false) String content,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "tags", required = false) String tagsJson,
            @RequestParam(value = "images", required = false) List<MultipartFile> images,
            @RequestParam(value = "videos", required = false) List<MultipartFile> videos) {
        
        try {
            TravelDiary diary = travelDiaryService.getDiary(id);
            if (diary == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "日记不存在"
                ));
            }
            
            // 更新标题
            if (title != null) {
                diary.setTitle(title);
            }
            
            // 更新内容
            if (content != null) {
                diary.setContent(content);
            }
            
            // 更新位置
            if (location != null) {
                diary.setLocation(location);
            }
            
            // 更新标签
            if (tagsJson != null) {
                ObjectMapper mapper = new ObjectMapper();
                List<String> tags = mapper.readValue(tagsJson, List.class);
                diary.setTags(tags);
            }
            
            // 更新图片
            if (images != null && !images.isEmpty()) {
                List<String> imageUrls = new ArrayList<>();
                for (MultipartFile image : images) {
                    try {
                        String imageUrl = handleFileUpload(image, "images");
                        imageUrls.add(imageUrl);
                        logger.info("图片上传成功: " + imageUrl);
                    } catch (IOException e) {
                        logger.error("图片上传失败: " + image.getOriginalFilename() + ", 错误: " + e.getMessage());
                        throw new RuntimeException("图片上传失败: " + image.getOriginalFilename() + ", 错误: " + e.getMessage(), e);
                    }
                }
                diary.setImages(imageUrls.isEmpty() ? null : imageUrls);
            }
            
            // 更新视频
            if (videos != null && !videos.isEmpty()) {
                List<String> videoUrls = new ArrayList<>();
                for (MultipartFile video : videos) {
                    try {
                        String videoUrl = handleFileUpload(video, "videos");
                        videoUrls.add(videoUrl);
                        logger.info("视频上传成功: " + videoUrl);
                    } catch (IOException e) {
                        logger.error("视频上传失败: " + video.getOriginalFilename() + ", 错误: " + e.getMessage());
                        throw new RuntimeException("视频上传失败: " + video.getOriginalFilename() + ", 错误: " + e.getMessage(), e);
                    }
                }
                diary.setVideos(videoUrls.isEmpty() ? null : videoUrls);
            }
            
            // 更新日记
            List<TravelDiary> diaries = travelDiaryService.getAllDiaries();
            final TravelDiary finalDiary = diary; // 创建一个 final 变量用于 Lambda 表达式
            diaries.stream()
                .filter(d -> d.getId() == id.intValue())
                .findFirst()
                .ifPresent(d -> {
                    d.setTitle(finalDiary.getTitle());
                    d.setContent(finalDiary.getContent());
                    d.setLocation(finalDiary.getLocation());
                    d.setTags(finalDiary.getTags());
                    if (finalDiary.getImages() != null && !finalDiary.getImages().isEmpty()) {
                        d.setImages(finalDiary.getImages());
                    }
                    if (finalDiary.getVideos() != null && !finalDiary.getVideos().isEmpty()) {
                        d.setVideos(finalDiary.getVideos());
                    }
                });
            travelDiaryService.writeDiariesToFile(diaries);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "日记更新成功",
                "data", diary
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "更新日记失败：" + e.getMessage()
            ));
        }
    }
}