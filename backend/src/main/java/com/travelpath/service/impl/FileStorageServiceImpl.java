package com.travelpath.service.impl;

import com.travelpath.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    @Value("${file.upload-dir:./uploads/}")
    private String uploadDir;

    private Path fileStorageLocation;

    @PostConstruct
    public void init() {
        try {
            System.out.println("初始化文件存储位置，配置的上传目录为: " + uploadDir);
            fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
            System.out.println("解析后的文件存储路径为: " + fileStorageLocation);
            
            // 检查目录是否存在，如果不存在则创建
            if (!Files.exists(fileStorageLocation)) {
                Files.createDirectories(fileStorageLocation);
                System.out.println("Upload directory created: " + fileStorageLocation);
            }
            // 检查目录是否可写
            if (!Files.isWritable(fileStorageLocation)) {
                throw new IOException("The upload directory is not writable: " + fileStorageLocation);
            }
            System.out.println("Upload directory is writable: " + fileStorageLocation);
            
            // 确保 images 和 videos 子目录存在
            Path imagesDir = fileStorageLocation.resolve("images");
            if (!Files.exists(imagesDir)) {
                Files.createDirectories(imagesDir);
                System.out.println("Images directory created: " + imagesDir);
            }
            
            Path videosDir = fileStorageLocation.resolve("videos");
            if (!Files.exists(videosDir)) {
                Files.createDirectories(videosDir);
                System.out.println("Videos directory created: " + videosDir);
            }
        } catch (IOException ex) {
            // 记录详细错误信息
            System.err.println("Failed to initialize file storage location: " + fileStorageLocation);
            ex.printStackTrace();
            throw new RuntimeException("Failed to initialize file storage location: " + fileStorageLocation, ex);
        }
    }

    // 添加一个公共方法来检查目录状态
    public void checkDirectoryStatus() {
        if (!Files.exists(fileStorageLocation)) {
            System.out.println("Upload directory does not exist: " + fileStorageLocation);
        } else if (!Files.isWritable(fileStorageLocation)) {
            System.out.println("Upload directory is not writable: " + fileStorageLocation);
        } else {
            System.out.println("Upload directory is ready: " + fileStorageLocation);
        }
    }
    // 实现存储文件
    @Override
    public String storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("无效的文件");
        }
        
        // 验证文件类型
        if (!isValidFileType(file)) {
            throw new RuntimeException("不支持的文件类型");
        }
        
        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename());
        if (originalFileName == null || originalFileName.isEmpty()) {
            throw new RuntimeException("无效的文件名");
        }
        
        String fileExtension = "";
        int lastDotIndex = originalFileName.lastIndexOf(".");
        if (lastDotIndex > 0) {
            fileExtension = originalFileName.substring(lastDotIndex);
        }
        
        String fileName = UUID.randomUUID().toString() + fileExtension;

        // 根据文件类型确定存储路径
        String contentType = file.getContentType();
        String relativePath = "";
        
        try {
            Path targetLocation;
            // 如果是图片，存储到 images 子文件夹
            if (contentType != null && contentType.startsWith("image/")) {
                Path imagesDir = fileStorageLocation.resolve("images");
                if (!Files.exists(imagesDir)) {
                    Files.createDirectories(imagesDir);
                    System.out.println("Images directory created: " + imagesDir);
                }
                targetLocation = imagesDir.resolve(fileName);
                relativePath = "images/" + fileName;
            } 
            // 如果是视频，存储到 videos 子文件夹
            else if (contentType != null && contentType.startsWith("video/")) {
                Path videosDir = fileStorageLocation.resolve("videos");
                if (!Files.exists(videosDir)) {
                    Files.createDirectories(videosDir);
                    System.out.println("Videos directory created: " + videosDir);
                }
                targetLocation = videosDir.resolve(fileName);
                relativePath = "videos/" + fileName;
            } 
            // 其他类型文件存储到根目录
            else {
                targetLocation = fileStorageLocation.resolve(fileName);
                relativePath = fileName;
            }

            // 将 Files.copy 的操作包裹在 try-catch 中，捕获 IOException
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("File stored successfully: " + targetLocation); // 添加日志确认文件存储成功
            return relativePath; // 返回相对路径，包含子文件夹
        } catch (IOException ex) {
            // 记录详细错误信息并抛出自定义异常
            System.err.println("Failed to store file: " + fileName);
            System.err.println("Error message: " + ex.getMessage());
            ex.printStackTrace();
            throw new RuntimeException("Failed to store file: " + fileName, ex);
        }
    }
    
    // 添加文件类型验证方法
    private boolean isValidFileType(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null) {
            return false;
        }
        
        // 转换为小写进行比较，避免大小写问题
        contentType = contentType.toLowerCase();
        
        // 允许的图片类型
        if (contentType.startsWith("image/")) {
            return contentType.equals("image/jpeg") || 
                   contentType.equals("image/png") || 
                   contentType.equals("image/gif") ||
                   contentType.equals("image/jpg");
        }
        // 允许的视频类型
        if (contentType.startsWith("video/")) {
            return contentType.equals("video/mp4") || 
                   contentType.equals("video/mpeg") || 
                   contentType.equals("video/quicktime");
        }
        return false;
    }
    // 实现删除文件
    @Override
    public void deleteFile(String fileName) {
        Path filePath = fileStorageLocation.resolve(fileName);
        
        try {
            // 将 Files.deleteIfExists 的操作包裹在 try-catch 中，捕获 IOException
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            // 记录详细错误信息并抛出自定义异常
            System.err.println("Failed to delete file: " + fileName);
            ex.printStackTrace();
            throw new RuntimeException("Failed to delete file: " + fileName, ex);
        }
    }
    // 实现加载文件为字节数组
    @Override
    public byte[] loadFileAsBytes(String fileName) {
        Path filePath = fileStorageLocation.resolve(fileName);
        
        try {
            // 将 Files.readAllBytes 的操作包裹在 try-catch 中，捕获 IOException
            return Files.readAllBytes(filePath);
        } catch (IOException ex) {
            // 记录详细错误信息并抛出自定义异常
            System.err.println("Failed to load file as bytes: " + fileName);
            ex.printStackTrace();
            throw new RuntimeException("Failed to load file as bytes: " + fileName, ex);
        }
    }
}