package com.travelpath.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelpath.model.TravelDiary;
import com.travelpath.service.FileStorageService;
import com.travelpath.service.TravelDiaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.nio.charset.StandardCharsets;

@Service
public class TravelDiaryServiceImpl implements TravelDiaryService {

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Autowired
    private FileStorageService fileStorageService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final String SAMPLE_DIARIES_JSON_PATH = "backend/src/main/resources/static/uploads/sample_diaries.json";
    //  获取所有日记
    @Override
    public List<TravelDiary> getAllDiaries() throws IOException {
        Path filePath = getSampleDiariesFilePath();
        String jsonContent = Files.readString(filePath, StandardCharsets.UTF_8);

        Map<String, Object> data = objectMapper.readValue(jsonContent, Map.class);
        List<Map<String, Object>> diariesMap = (List<Map<String, Object>>) data.get("diaries");

        return diariesMap.stream()
                .map(this::convertToTravelDiary)
                .collect(Collectors.toList());
    }
//  搜索日记
    @Override
    public List<TravelDiary> searchDiaries(String keyword) throws IOException {
        List<TravelDiary> allDiaries = getAllDiaries();

        return allDiaries.stream()
                .filter(diary -> {
                    boolean matchTitle = diary.getTitle().contains(keyword);
                    boolean matchContent = diary.getContent().contains(keyword);
                    boolean matchLocation = diary.getLocation() != null && diary.getLocation().contains(keyword);
                    return matchTitle || matchContent || matchLocation;
                })
                .collect(Collectors.toList());
    }
//  创建日记
    @Override
    public TravelDiary createDiary(TravelDiary diary, List<MultipartFile> images, List<MultipartFile> videos) throws IOException {
        List<TravelDiary> diaries = getAllDiaries();

        int newId = diaries.stream()
                .mapToInt(TravelDiary::getId)
                .max()
                .orElse(0) + 1;

        diary.setId(newId);
        diary.setCreatedAt(LocalDateTime.now().toString());
        diary.setViews(0);
        // 不设置初始评分，保持为null
        
        // 检查是否已设置作者信息，如果没有则设置默认作者信息
        if (diary.getAuthor() == null) {
            System.out.println("作者信息为空，设置默认作者信息");
            // 从前端请求中获取当前登录用户的信息
            // 注意：这里应该从认证上下文或请求中获取当前用户信息
            // 由于当前实现限制，暂时使用默认值，实际项目中应该从认证服务获取
            TravelDiary.Author author = new TravelDiary.Author();
            author.setId(1); // 默认ID
            author.setUsername("旅行者"); // 默认用户名
            author.setAvatar("/uploads/default-avatar.jpg"); // 默认头像
            diary.setAuthor(author);
        } else {
            System.out.println("使用传入的作者信息: id=" + diary.getAuthor().getId() + ", username=" + diary.getAuthor().getUsername() + ", avatar=" + diary.getAuthor().getAvatar());
        }

        // 控制器已经处理了文件上传并将URL设置到diary对象中
        // 服务层直接使用diary对象中的images和videos字段
        // 如果控制器未能成功上传文件，diary.getImages() 或 diary.getVideos() 会是 null 或空列表，这符合预期

        // 确保如果images或videos列表为空，则将其设置为null，以保持数据一致性
        if (diary.getImages() != null && diary.getImages().isEmpty()) {
            diary.setImages(null);
        }
        if (diary.getVideos() != null && diary.getVideos().isEmpty()) {
            diary.setVideos(null);
        }

        // 添加新日记到列表
        diaries.add(diary);

        // 写回 JSON 文件
        writeDiariesToFile(diaries);

        System.out.println("Service - Returning diary. Images: " + diary.getImages() + ", Videos: " + diary.getVideos()); // 添加日志
        return diary;
    }
//  获取日记
    @Override
    public TravelDiary getDiary(Long id) throws IOException {
        List<TravelDiary> diaries = getAllDiaries();
        return diaries.stream()
                .filter(d -> d.getId() == id.intValue())
                .findFirst()
                .orElse(null);
    }
// 删除日记
    @Override
    public void deleteDiary(Long id) throws IOException {
        List<TravelDiary> diaries = getAllDiaries();
        TravelDiary diary = diaries.stream()
                .filter(d -> d.getId() == id.intValue())
                .findFirst()
                .orElseThrow(() -> new RuntimeException("日记不存在"));

        // 删除文件
        if (diary.getImages() != null) {
            for (String image : diary.getImages()) {
                fileStorageService.deleteFile(image);
            }
        }
        if (diary.getVideos() != null) {
            for (String video : diary.getVideos()) {
                fileStorageService.deleteFile(video);
            }
        }

        // 删除日记
        diaries.removeIf(d -> d.getId() == id.intValue());
        writeDiariesToFile(diaries);
    }

    // 从 JSON 文件中获取数据
    private Path getSampleDiariesFilePath() throws IOException {
        Path filePath = Paths.get(SAMPLE_DIARIES_JSON_PATH).toAbsolutePath().normalize();

        if (!Files.exists(filePath)) {
            throw new IOException("文件不存在: " + filePath.toString());
        }

        if (!Files.isWritable(filePath)) {
            throw new IOException("文件不可写: " + filePath.toString());
        }

        return filePath;
    }

    // 转换 Map 到 TravelDiary 对象
private TravelDiary convertToTravelDiary(Map<String, Object> diaryMap) {
    TravelDiary diary = new TravelDiary();

    diary.setId((Integer) diaryMap.get("id"));
    diary.setTitle((String) diaryMap.get("title"));
    diary.setContent((String) diaryMap.get("content"));
    diary.setLocation((String) diaryMap.get("location"));
    diary.setTags((List<String>) diaryMap.get("tags"));
    diary.setCreatedAt((String) diaryMap.get("createdAt"));
    diary.setViews((Integer) diaryMap.get("views"));
    // diary.setRating(Double.parseDouble(diaryMap.get("rating").toString()));
    Object ratingObj = diaryMap.get("rating");
    if (ratingObj != null) {
        try {
            diary.setRating(Double.parseDouble(ratingObj.toString()));
        } catch (NumberFormatException e) {
            // 处理无法解析为Double的情况，例如设置默认值或记录错误
            diary.setRating(0.0); // 或者设置为 null，如果业务逻辑允许
            System.err.println("Error parsing rating: " + ratingObj + " for diary ID: " + diaryMap.get("id"));
        }
    } else {
        diary.setRating(0.0); // 或者设置为 null
    }
    diary.setImages((List<String>) diaryMap.get("images"));
    diary.setVideos((List<String>) diaryMap.get("videos"));

    // ✅ 添加 author 的处理逻辑
    Map<String, Object> authorMap = (Map<String, Object>) diaryMap.get("author");
    if (authorMap != null) {
        TravelDiary.Author author = new TravelDiary.Author();
        author.setId((Integer) authorMap.get("id"));
        author.setUsername((String) authorMap.get("username"));
        author.setAvatar((String) authorMap.get("avatar"));
        diary.setAuthor(author);
    } else {
        // 设置默认作者
        TravelDiary.Author defaultAuthor = new TravelDiary.Author();
        defaultAuthor.setId(0);
        defaultAuthor.setUsername("匿名用户");
        defaultAuthor.setAvatar("default_avatar.jpg");
        diary.setAuthor(defaultAuthor);
    }
    
    // ✅ 添加 comments 的处理逻辑
    List<Map<String, Object>> commentsMapList = (List<Map<String, Object>>) diaryMap.get("comments");
    if (commentsMapList != null) {
        List<TravelDiary.Comment> comments = new ArrayList<>();
        for (Map<String, Object> commentMap : commentsMapList) {
            TravelDiary.Comment comment = new TravelDiary.Comment();
            comment.setId((Integer) commentMap.get("id"));
            comment.setContent((String) commentMap.get("content"));
            comment.setCreatedAt((String) commentMap.get("createdAt"));
            
            // 处理评论作者
            Map<String, Object> commentAuthorMap = (Map<String, Object>) commentMap.get("author");
            if (commentAuthorMap != null) {
                TravelDiary.Author commentAuthor = new TravelDiary.Author();
                commentAuthor.setId((Integer) commentAuthorMap.get("id"));
                commentAuthor.setUsername((String) commentAuthorMap.get("username"));
                commentAuthor.setAvatar((String) commentAuthorMap.get("avatar"));
                comment.setAuthor(commentAuthor);
            }
            
            comments.add(comment);
        }
        diary.setComments(comments);
    }

    return diary;
}
    // 写回 JSON 文件
    @Override
    public void writeDiariesToFile(List<TravelDiary> diaries) throws IOException {
        Path filePath = getSampleDiariesFilePath();

        Map<String, Object> data = new HashMap<>();
        data.put("diaries", diaries);

        String updatedJsonContent = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(data);
        Files.write(filePath, updatedJsonContent.getBytes(StandardCharsets.UTF_8));
    }
}